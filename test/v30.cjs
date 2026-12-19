const fs=require('fs'),path=require('path'),assert=require('assert/strict'),{spawn,execFileSync}=require('child_process');
const {chromium}=require('playwright-core'),cp='.'+path.delimiter+path.resolve(__dirname,'../libs/*');
let browser,page,srv;const errors=[];
async function fixture(ro=false){
 srv=spawn('java',['-Dnearbox.readonly='+ro,'-cp',cp,'lan.nearbox.Fixture',path.resolve(__dirname,'../app/src/main/assets'),'disk'],{windowsHide:true,stdio:['pipe','pipe','inherit']});
 const line=(await require('events').once(srv.stdout,'data'))[0].toString().trim();
 const [url,pin,...dir]=line.split(' '),root=dir.join(' ');
 for(const n of ['Documents','DCIM','Download','Movies','Pictures','Music','工作资料','相机备份','Documents/旅行相册','相机备份/十二月'])fs.mkdirSync(path.join(root,n));
 for(const [file,n]of [['年末计划.docx',62150],['城市漫步.jpg',4051910],['会议纪要.pdf',869301],['露营清单.xlsx',42364],['旅行短片.mp4',6750424],['读书笔记.md',38764],['旅行相册/周末游记.txt',7603],['.test',5]])fs.writeFileSync(path.join(root,'Documents',file),Buffer.alloc(n,65));
 page=await browser.newPage({locale:'zh-CN',viewport:{width:1520,height:1000},acceptDownloads:true});page.setDefaultTimeout(20000);
 page.on('pageerror',e=>{errors.push(e);console.error(e)});page.on('dialog',d=>d.accept());
 page.on('console',m=>{if(m.type()==='error')console.log(m.text())});await page.goto(url);await page.fill('#code',pin);await page.click('#connect');await page.waitForSelector('#tabs .tab');
 return root;
}
async function close(){
 if(page&&!page.isClosed())await page.close();
 if(srv&&srv.exitCode===null){srv.stdin.end('q');await require('events').once(srv,'exit');}
}
const click=s=>page.click(s),row=s=>page.locator('#rows .row').filter({hasText:s}),button=t=>page.locator('#panelBody').getByRole('button',{name:t,exact:true});
const api=(route,h={},body='')=>page.evaluate(([r,h,b])=>api(r,h,b),[route,h,body]);
(async()=>{
 browser=await chromium.launch({executablePath:process.env.CHROME,headless:true});
 const root=await fixture();const docs=path.join(root,'Documents');
 const checkFile=async name=>row(name).locator('input').click();
 await row('DCIM').locator('.name').click({button:'middle'});await page.locator('#tabs .tab').nth(1).waitFor();console.log('new tab visible');
 await click('#tabs .tab button');await row('Download').locator('.name').click({button:'middle'});await page.locator('#tabs .tab').nth(2).waitFor();
 await click('#tabs .tab button');await row('Documents').locator('.name').click();await row('露营清单').waitFor();
 await page.reload();await row('年末计划').waitFor();assert.equal(await page.locator('#tabs .tab').count(),3);
 await page.screenshot({path:'pc3.png'});
 await page.keyboard.press('Alt+]');await page.waitForFunction(()=>current().name==='DCIM');
 await click('#tabs .tab button');await row('露营清单').waitFor();
 await page.getByText('目录树',{exact:true}).click();await page.locator('#tree .selected').filter({hasText:'Documents'}).waitFor();assert(!await page.isVisible('#panel'));await click('#showQuick');
 await page.locator('#tabs [title="列表与显示设置"]').click();
 await page.locator('#panelBody label').first().locator('input').check();await click('#closePanel');await row('.test').waitFor();
 console.log('Tabs, middle click, restored paths, keyboard, tree and hidden items OK');
 await page.route('http://pad.local:8888/presence',r=>r.fulfill({json:{nearbox:3,id:'tablet'},headers:{'access-control-allow-origin':'*'}}));
 await page.route('http://jc.local:8787/presence',r=>r.fulfill({json:{nearbox:3,id:'local-fixture'},headers:{'access-control-allow-origin':'*'}}));
 await page.evaluate(()=>{const data=getDevices();data[0].backup=location.origin;saveDevices(data);});
 await click('#devices');await page.locator('.deviceCard').filter({hasText:'pad.local:8888'}).getByText('在线',{exact:true}).waitFor();
 await page.waitForFunction(()=>!document.querySelector('.deviceCards').innerText.includes('检测中'));
 await page.screenshot({path:'devices3.png'});
 await page.evaluate(()=>{let d=getDevices();d[1].backup=location.origin;saveDevices(d);deviceCenter();});
 await page.locator('.deviceCard').filter({hasText:'pad.local:8888'}).getByText('地址冲突',{exact:true}).waitFor();await click('#closePanel');
 console.log('Primary / fallback different-device warning verified');
 await click('#mkdir');await page.fill('#folderName','测试目录');await page.press('#folderName','Enter');await row('测试目录').waitFor();
 await page.keyboard.press('Control+z');await row('测试目录').waitFor({state:'detached'});assert(!fs.existsSync(path.join(docs,'测试目录')));
 await checkFile('读书笔记');await page.keyboard.press('Delete');await row('读书笔记').waitFor({state:'detached'});
 await page.keyboard.press('Control+z');await row('读书笔记').waitFor();assert(fs.existsSync(path.join(docs,'读书笔记.md')));
 console.log('Undo folder creation and trash OK');
 await checkFile('旅行相册');await checkFile('读书笔记');
 await page.locator('#actions').getByText('压缩为 ZIP').click();await page.locator('.deviceFields input').first().fill('资料.zip');
 await page.locator('input[type=password]').fill('test-pass');await button('创建压缩包').click();
 await row('资料.zip').locator('.name').click();
 await page.locator('.entries label').first().waitFor();
 await page.locator('.deviceFields input').first().fill('解压输出');
 await page.locator('input[type=password]').fill('test-pass');await page.screenshot({path:'archives3.png'});
 await button('全部解压').click();await row('解压输出').waitFor();
 assert(fs.readFileSync(path.join(docs,'解压输出/读书笔记.md')).equals(fs.readFileSync(path.join(docs,'读书笔记.md'))));
 assert.equal(fs.statSync(path.join(docs,'解压输出/旅行相册/周末游记.txt')).size,7603);
 execFileSync('java',['-cp',cp,'lan.nearbox.ArchiveSamples',docs],{windowsHide:true});
 await click('#refresh');await row('示例.7z').waitFor();
 const run=(name,op,target,pick='',pw='')=>page.evaluate(([name,op,target,pick,pw])=>api('/archives',{...idOf(current()),'X-Op':op,'X-Name':encodeURIComponent(target),'X-Password':pw},items.find(f=>f.name===name).id+'\n'+pick),[name,op,target,pick,pw]);
 await assert.rejects(run('资料.zip','extract','错误密码','','bad'));
 await assert.rejects(run('invalid.zip','extract','无效路径'));assert(!fs.existsSync(path.join(docs,'other.txt')));
 const list=await run('示例.7z','list','');assert.equal(list.count,2);
 await run('示例.7z','extract','部分','1');
 assert.equal(fs.readFileSync(path.join(docs,'部分/嵌套/二.txt'),'utf8'),'二.txt');
 assert(!fs.existsSync(path.join(docs,'部分/嵌套/一.txt')));
 assert(!fs.readdirSync(docs).some(n=>n.startsWith('NBPart-')));
 console.log('AES ZIP roundtrip, wrong password cleanup, safe paths, real 7Z selective extraction OK');
 await click('#transfers');await page.selectOption('.parallel','3');await click('#closePanel');
 let inflight=0,peak=0;
 await page.route('**/chunk',async r=>{inflight++;peak=Math.max(peak,inflight);await new Promise(ok=>setTimeout(ok,600));inflight--;await r.continue();});
 const batch=['会议录音.mp3','整理笔记.txt','数据汇总.xlsx','影像归档.zip','照片备份.jpg'].map((name,i)=>({name,mimeType:'application/octet-stream',buffer:Buffer.alloc(1400000,i)}));
 await page.setInputFiles('#pick',batch);await page.waitForFunction(()=>running.size===3);
 await click('#transfers');await page.waitForFunction(()=>[...running].some(j=>j.loaded>0)||tasks.some(j=>j.verified));
 await page.screenshot({path:'transfer3.png'});
 await page.waitForFunction(()=>tasks.length===5&&tasks.every(terminal));assert.equal(peak,3);
 for(const file of batch)assert(fs.readFileSync(path.join(docs,file.name)).equals(file.buffer));
 console.log('Observed actual simultaneous uploads',peak,' / queue verified');
 await close();
 const dir=await fixture(true);
 const l=await api('/list');assert(!l.writable&&l.items.every(x=>!x.mutable));
 const entry=l.items.find(f=>f.name==='Documents');
 for(const route of ['upload','mkdir','trash','rename','purge','restore','undo','copy','move','begin','chunk','archives','quick']){
  await assert.rejects(api('/'+route,{'X-Id':entry.id,'X-Name':'blocked','X-Op':'create'}),/只读/);
 }
 assert(!fs.existsSync(path.join(dir,'Documents','blocked')));
 assert(await page.locator('#upload').isHidden());
 const read=await api('/list',{'X-Id':entry.id});assert(read.items.length);
 assert.equal(errors.length,0);
 console.log('Read-only server rejected 13 mutation routes and allowed browsing');
})().catch(async e=>{console.error(e);process.exitCode=1;if(page&&!page.isClosed()){console.error((await page.innerText('body')).slice(-450));await page.screenshot({path:'v30error.png'});}}).finally(async()=>{await close();if(browser)await browser.close()});

