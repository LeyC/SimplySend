const fs=require('fs'),path=require('path'),assert=require('assert/strict'),{spawn}=require('child_process');
const {chromium}=require('playwright-core');
const proc=spawn('java',['-cp','.'+path.delimiter+path.resolve(__dirname,'../libs/*'),'lan.nearbox.Fixture',path.resolve(__dirname,'../app/src/main/assets'),'disk'],{windowsHide:true,stdio:['pipe','pipe','inherit']});
let browser,page;
(async()=>{
 const info=(await require('events').once(proc.stdout,'data'))[0].toString().trim();
 const [url,pin,...dir]=info.split(' '),root=dir.join(' ');
 for(const folder of ['DCIM','Documents','Download','Pictures','Movies','Music','旅行计划','Documents/空文件夹'])fs.mkdirSync(path.join(root,folder));
 let total=0;
 for(const [file,length] of [['Download/周末旅行清单.txt',3110],['Documents/读书笔记.md',4862],['Documents/行程安排.pdf',16384],['Download/海边日落.jpg',510800],['Download/项目归档.zip',485600],['Download/会议记录.docx',202441],['Download/视频素材.mp4',1319000],['Music/钢琴曲.flac',410579]]){
   fs.writeFileSync(path.join(root,file),Buffer.alloc(length,65));total+=length;
 }
 browser=await chromium.launch({executablePath:process.env.CHROME,headless:true});
 page=await browser.newPage({locale:'zh-CN',viewport:{width:1540,height:930},acceptDownloads:true});
 page.setDefaultTimeout(12000);page.on('pageerror',e=>console.log('Error',e.message));page.on('dialog',d=>d.accept());
 const click=s=>page.click(s), row=(t,win=page)=>win.locator('#rows .row').filter({hasText:t});
 await page.goto(url);await page.fill('#code',pin);await click('#connect');await row('Download').waitFor();
 const past=new Date(Date.now()-400*86400000);
 fs.utimesSync(path.join(root,'Download','会议记录.docx'),past,past);
 const totals=await page.evaluate(()=>api('/analysis'));
 assert.equal(totals.bytes,total);assert.equal(totals.count,8);assert.equal(totals.children.find(x=>x[0]==='Documents')[1],21246);
 assert.equal(totals.oldCount,1);assert.equal(totals.old[0][0],'Download/会议记录.docx');
 assert(totals.empty.some(r=>r[0]==='Documents/空文件夹'));
 const bad=await page.evaluate(async()=>{
  const dir=items.find(f=>f.name==='Download');
  const headers={...idOf(dir),'X-Job':'badjobsha256check0000','X-Name':encodeURIComponent('周末旅行清单.txt'),'X-Policy':'replace','X-SHA256':btoa('x'.repeat(32)),'X-Size':3};
  await api('/begin',headers);
  try{await api('/chunk',{...headers,'X-Offset':0},'abc');return 'bad';}catch(e){return e.message;}
 });
 assert(bad.includes('SHA-256'));assert.equal(fs.statSync(path.join(root,'Download','周末旅行清单.txt')).size,3110);console.log('Recursive size and bad digest rejection before replacement passed');
 await click('#calc');await page.waitForSelector('.ring');await page.screenshot({path:'stats22.png'});await click('#closePanel');
 await row('Download').locator('.name').click();await row('周末旅行清单').waitFor();
 const run=(name)=>page.locator('#actions button').filter({hasText:name}).first().click();
 await row('周末旅行清单').locator('input').click();await run(/^复制$/);
 await click('#showTree');await page.locator('#tree .treeRow').filter({hasText:'Documents'}).locator('.branchTab').click();
 await row('行程安排').waitFor();await run(/^粘贴/);await row('周末旅行清单').waitFor();
 assert(fs.existsSync(path.join(root,'Documents','周末旅行清单.txt')));
 await page.locator('#tabs .tab').first().locator('button').first().click();await row('会议记录').waitFor();
 await click('#showQuick');console.log('Copied across tabs and returned to the source');
 await row('周末旅行清单').locator('input').click();await page.keyboard.press('Space');await page.waitForSelector('.preview pre');await click('#closePanel');
 await click('#prevDir');await row('Download').waitFor();await click('#nextDir');await row('周末旅行清单').waitFor();
 await page.reload();await row('周末旅行清单').waitFor();assert.equal(await page.locator('#tabs .tab').count(),2);
 console.log('Space preview and independent directory history passed');
 await click('#mkdir');await page.fill('#folderName','临时目录');await page.press('#folderName','Enter');await page.waitForSelector('.chosen');
 assert((await page.textContent('.chosen')).includes('临时目录'));
 await click('#transfers');await page.getByText('全部暂停',{exact:true}).click();await click('#closePanel');
 let data=['校验样本.txt','实验记录.txt','导入笔记.txt'].map(name=>({name,mimeType:'text/plain',buffer:Buffer.from('abc')}));
 await page.setInputFiles('#pick',data);await click('#transfers');await page.locator('.job').nth(2).waitFor();
 await page.locator('.job').last().getByText('优先').click();
 assert((await page.textContent('.job')).includes('导入笔记'));
 await page.getByText('全部继续',{exact:true}).click();await page.waitForFunction(()=>tasks.filter(j=>j.verified).length===3);
 await page.waitForTimeout(350);
 const sha=await page.evaluate(()=>toHex(tasks[0].checksum));
 assert.equal(sha,'ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad');
 await page.screenshot({path:'queue22.png'});
 for(const [bytes,expected] of [['abc','本地文件一致'],['bad','本地文件不一致']]){
   const chooser=page.waitForEvent('filechooser');
   await page.getByText('核对本地文件',{exact:true}).first().click();
   await (await chooser).setFiles({name:'test.txt',mimeType:'text/plain',buffer:Buffer.from(bytes)});
   await page.getByText(expected,{exact:false}).first().waitFor();
 }
 await click('#closePanel');
 console.log('Local disk comparison passed for matching and different content');
 await click('#desktop');
 const popup=page.waitForEvent('popup');
 await page.getByText('打开独立窗口',{exact:true}).click();
 const desktop=await popup;await row('校验样本',desktop).waitFor();
 assert.equal(new URL(desktop.url()).hash,'#desktop');
 await desktop.setViewportSize({width:1050,height:740});
 await desktop.waitForFunction(()=>Number(localStorage.deskW)===innerWidth&&Number(localStorage.deskH)===innerHeight);
 await desktop.close();console.log('Desktop window, session and saved dimensions passed');
 await page.route('**/receipt',async route=>route.fulfill({json:{sha:'broken'}}));
 const before=await page.evaluate(()=>tasks.length);
 await page.evaluate(()=>download(items.find(f=>f.name==='校验样本.txt').id));
 await page.waitForFunction(i=>tasks[i]?.state==='失败',before);
 assert(await page.evaluate(i=>tasks[i].failed.includes('SHA-256')&&!tasks[i].blob,before));
 await page.unroute('**/receipt');
 await click('#transfers');const saved=page.waitForEvent('download');
 await page.getByText('重试失败项',{exact:true}).click();
 assert.equal(fs.readFileSync(await (await saved).path(),'utf8'),'abc');
 await page.waitForFunction(i=>tasks[i].verified&&tasks[i].state==='完成',before);
 console.log('Damaged download receipt rejected, retry preserved contents');
 await click('#closePanel');
 const samples=await page.evaluate(()=>['#336cee','#336dee','#dd3414'].map(color=>{
  const c=document.createElement('canvas');c.width=88;c.height=80;
  const g=c.getContext('2d');g.fillStyle=color;g.fillRect(0,0,88,80);
  g.fillStyle='#eee';g.fillRect(30,12,18,41);
  return c.toDataURL().split(',')[1];
 }));
 samples.forEach((s,i)=>fs.writeFileSync(path.join(root,'Pictures','pic'+i+'.png'),Buffer.from(s,'base64')));
 const similar=await page.evaluate(async()=>{await similarPhotos();return items.map(i=>i.name).sort()});
 assert.deepEqual(similar,['pic0.png','pic1.png']);
 console.log('Old files, empty directories and similar picture groups passed');
 console.log('Queued, paused, prioritized, verified and selected new directory passed');
})().catch(async e=>{console.error(e);process.exitCode=1;if(page&&!page.isClosed())await page.screenshot({path:'v22error.png'});}).finally(async()=>{if(browser)await browser.close();proc.stdin.end('q');});

