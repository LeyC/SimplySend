const fs=require('fs'),path=require('path'),assert=require('assert/strict'),{spawn}=require('child_process');
const {chromium}=require('playwright-core'),{once}=require('events');
const cp='.'+path.delimiter+path.resolve(__dirname,'../libs/*'),assets=path.resolve(__dirname,'../app/src/main/assets');
let browser,srv,p,root,phone;
const errors=[];
async function start(readonly=false){
 srv=spawn('java',['-Dnearbox.readonly='+readonly,'-cp',cp,'lan.nearbox.Fixture',assets,'disk','tls'],{windowsHide:true,stdio:['pipe','pipe','inherit']});
 const [url,pin,...dir]=(await once(srv.stdout,'data'))[0].toString().trim().split(' ');
 root=path.resolve(dir.join(' '));phone=path.join(root,'Download');
 fs.mkdirSync(phone);
 p=await browser.newPage({locale:'zh-CN',ignoreHTTPSErrors:true,viewport:{width:1440,height:960}});
 p.setDefaultTimeout(8000);
 p.on('pageerror',e=>errors.push(e.message));p.on('dialog',d=>d.accept(d.type()==='prompt'?'找回的文档.txt':undefined));
 await p.goto(url);await p.fill('#code',pin);await p.click('#connect');await p.waitForSelector('#rows .row');
}
async function end(){
 if(p)await p.close();p=null;
 if(srv&&srv.exitCode===null){const exit=once(srv,'exit');srv.stdin.end('\n');await exit;}
 srv=null;
}
async function test(){
 browser=await chromium.launch({executablePath:process.env.CHROME,headless:true});
 await start();
 const live=path.join(phone,'记录.txt');
 fs.writeFileSync(live,'original');
 await p.locator('#rows .row').filter({hasText:'Download'}).locator('.name').click();
 await p.getByText('记录.txt',{exact:true}).first().waitFor();
 await p.evaluate(async()=>{
  const base=await navigator.storage.getDirectory();
  window.pcs={};
  for(const part of ['A','B']){
   const dir=await base.getDirectoryHandle(part,{create:true});
   pcs[part]=await dir.getDirectoryHandle('资料',{create:true});
  }
  window.putFile=async(part,data)=>{
   const out=await (await pcs[part].getFileHandle('记录.txt',{create:true})).createWritable();
   await out.write(data);await out.close();
  };
  window.snapFiles=async(part)=>{
   const contents={};
   for await(const [name,h] of pcs[part].entries())contents[name]=await (await h.getFile()).text();
   return contents;
  };
  backup();
 });
 await p.screenshot({path:'backup311.png'});await p.click('#closePanel');
 const sync=(two=true,part='A')=>p.evaluate(async ([mode,dir])=>{
  await runSync(path.slice(),pcs[dir],mode);return $('panelBody').innerText;
 },[two,part]);
 const read=(part='A')=>p.evaluate(part=>snapFiles(part),part);
 const put=(data,part='A')=>p.evaluate(([part,data])=>putFile(part,data),[part,data]);
 assert.match(await sync(false),/下载 1/);
 await put('independent copy','B');
 // B has the same last component as A. A name-only baseline would overwrite the phone here.
 assert.match(await sync(true,'B'),/同名内容冲突/);
 assert.equal(fs.readFileSync(live,'utf8'),'original');
 assert.deepEqual(await read('B'),{'记录.txt':'independent copy'});
 await p.screenshot({path:'conflict311.png'});
 await put('A changed');
 assert.match(await sync(),/上传 1/);
 assert.equal(fs.readFileSync(live,'utf8'),'A changed');
 console.log('Independent same-name directories, conflict handling and one-sided sync OK');
 fs.writeFileSync(live,'second phone version');
 const route='**/view/**';
 await p.route(route,r=>r.fulfill({status:200,body:'a corrupt stream'}));
 assert.match(await sync(false),/临时副本校验失败/);
 await p.unroute(route);
 assert.deepEqual(await read(),{'记录.txt':'A changed'});
 await p.route(route,r=>r.abort());
 assert.match(await sync(false),/冲突或失败 1/);await p.unroute(route);
 assert.deepEqual(await read(),{'记录.txt':'A changed'});
 // Disconnect after the first stream chunk, then stop a second task mid-stream.
 for(const stop of [false,true]){
  const report=await p.evaluate(async stopped=>{
   const actual=window.fetch;
   window.fetch=(route,opts)=>{
    if(!String(route).startsWith('/view/'))return actual(route,opts);
    let sent=false;
    return Promise.resolve(new Response(new ReadableStream({
     pull(controller){
      if(!sent){sent=true;controller.enqueue(new Uint8Array(128*1024));return;}
      if(stopped){$('panelBody').querySelector('button').click();controller.close();}
      else controller.error(new TypeError('simulated disconnect'));
     }
    })));
   };
   try{await runSync(path.slice(),pcs.A,false);return $('panelBody').innerText;}
   finally{window.fetch=actual;}
  },stop);
  assert.match(report,stop?/已停止/:/传输中断/);
  assert.deepEqual(await read(),{'记录.txt':'A changed'});
 }
 await p.route(route,async r=>{await put('edited while downloading');await r.continue();});
 assert.match(await sync(false),/同步时文件发生变化/);await p.unroute(route);
 assert.deepEqual(await read(),{'记录.txt':'edited while downloading'});
 assert.match(await sync(false),/下载 1/);
 const snapshot=await read(),prior=Object.keys(snapshot).find(s=>s.startsWith('NB-Previous-'));
 assert.equal(snapshot[prior],'edited while downloading');assert.equal(snapshot['记录.txt'],'second phone version');
 assert.equal(Object.keys(snapshot).length,2);
 await put('pending upload');
 await p.route('**/chunk',async r=>{fs.writeFileSync(live,'phone edited during upload');await r.continue();});
 assert.match(await sync(),/同步时文件发生变化/);await p.unroute('**/chunk');
 assert.equal(fs.readFileSync(live,'utf8'),'phone edited during upload');
 assert.equal((await read())['记录.txt'],'pending upload');
 assert(!fs.existsSync(path.join(phone,prior)));
 console.log('Bad SHA-256, network failure, concurrent local and phone edits, previous copy and cleanup OK');
 await p.click('#closePanel');
 const folder=path.join(root,'Documents');fs.mkdirSync(folder);
 fs.writeFileSync(path.join(folder,'原始文档.txt'),'original bytes');
 fs.mkdirSync(path.join(folder,'旅行照片'));fs.writeFileSync(path.join(folder,'旅行照片','图片.jpg'),'image data');
 fs.writeFileSync(path.join(folder,'校验损坏.txt'),'damaged metadata');
 const ids=await p.evaluate(async()=>{
  const d=(await api('/list')).items.find(f=>f.name==='Documents');
  const list=(await api('/list',idOf(d))).items;
  for(const f of list)await api('/trash',idOf(f));
  const assertHidden=(await api('/list',idOf(d))).items.length;
  return [(await api('/bin')).filter(t=>t.parent.includes('Documents')),assertHidden];
 });
 assert.equal(ids[0].length,3);assert.equal(ids[1],0);
 const corrupt=ids[0].find(t=>t.name==='校验损坏.txt').id;
 fs.appendFileSync(path.join(folder,'NBTrash-meta-'+corrupt+'.txt'),'broken');
 assert.equal(fs.readdirSync(folder).length,6);
 await end();await start();
 const dest=path.join(root,'Documents');fs.cpSync(folder,dest,{recursive:true});
 const orphan='Z'.repeat(32);
 fs.writeFileSync(path.join(dest,'NBTrash-'+orphan),'legacy payload');
 fs.writeFileSync(path.join(dest,'原始文档.txt'),'newer document');
 fs.writeFileSync(path.join(root,'Android','data','NBTrash-'+'Q'.repeat(32)),'outside scope');
 await p.locator('#utilities').getByText('回收站',{exact:true}).click();
 await p.getByText('回收站是空的',{exact:true}).waitFor();
 await p.getByText('重建回收站',{exact:true}).click();
 await p.getByText(/新增记录 4/).waitFor();
 await p.screenshot({path:'recovery311.png'});
 const items=await p.evaluate(()=>api('/bin'));
 assert.equal(items.length,4);assert(items.every(t=>t.recovered));assert.equal(items.filter(t=>t.unknown).length,2);
 assert(items.find(t=>t.id===corrupt).unknown);
 assert.deepEqual(await p.evaluate(()=>api('/rebuildTrash')),{added:0,unknown:0,missed:0});
 const call=(uri,id,headers={})=>p.evaluate(async ([uri,id,headers])=>(await fetch(uri,{method:'POST',headers:{'X-Id':'root','X-Key':key,'X-Item':id,...headers},body:''})).status,[uri,id,headers]);
 assert.notEqual(await call('/purge',orphan,{'X-Confirm':'permanent'}),200);
 assert.notEqual(await call('/restore',orphan),200);
 assert.notEqual(await call('/restore',orphan,{'X-Name':encodeURIComponent('../x.txt')}),200);
 const original=items.find(t=>t.name==='原始文档.txt');
 assert.equal(await call('/restore',original.id),409);
 await p.locator('.trashLine').filter({hasText:'原始文档.txt'}).getByText('还原',{exact:true}).click();
 await p.getByText('回收站 · 3',{exact:true}).waitFor();
 assert.equal(fs.readFileSync(path.join(dest,'原始文档.txt'),'utf8'),'newer document');
 assert.equal(fs.readFileSync(path.join(dest,'找回的文档.txt'),'utf8'),'original bytes');
 assert(!fs.existsSync(path.join(dest,'NBTrash-meta-'+original.id+'.txt')));
 const photos=items.find(t=>t.name==='旅行照片');
 assert.equal(await call('/restore',photos.id),200);
 assert.equal(fs.readFileSync(path.join(dest,'旅行照片','图片.jpg'),'utf8'),'image data');
 assert.equal(await call('/restore',orphan,{'X-Name':'legacy.txt'}),200);
 assert.equal(fs.readFileSync(path.join(dest,'legacy.txt'),'utf8'),'legacy payload');
 await p.click('#closePanel');
 await Promise.all([p.waitForEvent('load'),p.selectOption('#language','en')]);
 await p.locator('#utilities').getByText('Trash',{exact:true}).click();
 await p.getByText('Rebuild trash',{exact:true}).waitFor();
 await p.getByText('Restore as…',{exact:true}).waitFor();
 assert.doesNotMatch(await p.innerText('#panelBody'),/重建回收站|命名还原|删除所选/);
 await end();await start(true);
 assert.equal(await call('/rebuildTrash',''),403);
 assert.deepEqual(errors,[]);
 console.log('Fresh install scan, deduplication, damaged metadata, lost names, collision rename, folder recovery, scope and read-only checks OK');
}
test().catch(e=>{console.error(e);process.exitCode=1;}).finally(async()=>{await end();await browser?.close();});
