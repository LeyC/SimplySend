const {chromium}=require('playwright-core'),{spawn}=require('child_process'),{once}=require('events'),assert=require('assert/strict'),fs=require('fs'),path=require('path'),{pathToFileURL}=require('url');
const assets=path.resolve(__dirname,'../app/src/main/assets'), cp='.'+path.delimiter+path.resolve(__dirname,'../libs/*');
let browser,p,srv;const errors=[];
async function change(v){
 await Promise.all([p.waitForEvent('load'),p.selectOption('#language',v)]);
 assert.equal(await p.inputValue('#language'),v);
}
function watch(tab){tab.setDefaultTimeout(7000);tab.on('pageerror',e=>errors.push(e.message));}
(async()=>{
 browser=await chromium.launch({executablePath:process.env.CHROME,headless:true});
 srv=spawn('java',['-cp',cp,'lan.nearbox.Fixture',assets,'disk'],{windowsHide:true,stdio:['pipe','pipe','inherit']});
 const [url,pin,...dir]=(await once(srv.stdout,'data'))[0].toString().trim().split(' '),root=dir.join(' ');
 for(const n of ['DCIM','Download','Documents','Music','Pictures','Movies','Documents/上传文件'])fs.mkdirSync(path.join(root,n));
 for(const f of ['Report.pdf','Weekend.jpg','Travel notes.md','Star map.png','Team meeting.docx','Summary.xlsx','Family.mp4'])fs.writeFileSync(path.join(root,'Documents',f),Buffer.alloc(62570*f.length));
 p=await browser.newPage({locale:'en-US',viewport:{width:1440,height:990}});watch(p);
 await p.goto(url);assert.equal(await p.inputValue('#language'),'system');
 assert.equal(await p.title(),'Simply Send · File manager');
 assert.equal(await p.locator('html').getAttribute('lang'),'en');
 assert.equal((await p.locator('.brandIcon').evaluate(i=>i.naturalWidth)),192);
 assert.equal((await (await p.request.get(url+'/manifest-en.webmanifest')).json()).name,'Simply Send');
 await p.screenshot({path:'pair31-en.png'});
 await p.fill('#code',pin==='999999'?'000000':'999999');await p.click('#connect');
 await p.getByText(/Incorrect code/).waitFor();
 await p.fill('#code',pin);await p.click('#connect');await p.waitForSelector('#tabs .tab');
 await p.getByText('Internal storage',{exact:true}).first().waitFor();
 await p.locator('#rows .row').filter({hasText:'Documents'}).locator('.name').click();
 await p.locator('#rows').getByText('上传文件',{exact:true}).waitFor();
 await p.screenshot({path:'pc31-en.png'});
 await p.click('#transfers');assert.equal(await p.innerText('#panelTitle'),'Transfers');await p.click('#closePanel');
 await p.click('#showTree');await p.waitForSelector('#tree .selected');await p.click('#showQuick');
 assert.equal(await p.innerText('#prevDir'),'Back');assert.match(await p.innerText('.addTab'),/New tab/);
 await p.route('**/chunk',async route=>{await new Promise(r=>setTimeout(r,1050));await route.continue()});
 await p.setInputFiles('#pick',{name:'下载.txt',mimeType:'text/plain',buffer:Buffer.from('Simply Send')});
 await p.waitForFunction(()=>running.size>0);
 const dialog=p.waitForEvent('dialog');const operation=p.selectOption('#language','zh');
 const msg=await dialog;assert.match(msg.message(),/Finish or cancel/);await msg.accept();await operation;
 await p.waitForFunction(()=>tasks.some(j=>j.verified&&j.state==='Done'));
 assert.equal(fs.readFileSync(path.join(root,'Documents','下载.txt'),'utf8'),'Simply Send');
 await p.waitForFunction(()=>!window.languageBusy());
 await change('zh');await p.locator('#tabs .tab').first().waitFor();assert.equal(await p.innerText('#upload'),'上传文件');
 await p.locator('#rows').getByText('下载.txt',{exact:true}).waitFor();
 await p.reload();assert.equal(await p.inputValue('#language'),'zh');await p.locator('#tabs .tab').first().waitFor();
 await change('system');await p.locator('#tabs .tab').first().waitFor();assert.equal(await p.innerText('#upload'),'Upload files');
 await p.locator('#rows').getByText('下载.txt',{exact:true}).waitFor();
 await p.locator('#utilities').getByText('Transfer log').click();
 await p.waitForSelector('#panelBody pre');assert.match(await p.innerText('#panelBody'),/Received  下载\.txt/);
 await p.click('#closePanel');
 for(const title of ['Shared text','Trash','Preferences','Backup & sync']) {
  await p.locator('#utilities').getByText(title,{exact:true}).click();await p.waitForSelector('#panel[open]');
  assert((await p.innerText('#panelTitle')).startsWith(title));
  await p.click('#closePanel');
 }
 await p.close();
 p=await browser.newPage({locale:'zh-CN',viewport:{width:1290,height:850}});watch(p);await p.goto(url);
 assert.equal(await p.inputValue('#language'),'system');assert.equal(await p.title(),'简传 · 手机文件管理');
 await p.screenshot({path:'pair31-zh.png'});await change('en');assert.equal(await p.title(),'Simply Send · File manager');
 await p.reload();assert.equal(await p.inputValue('#language'),'en');
 await p.route('**/presence',r=>r.fulfill({json:{nearbox:3,id:new URL(r.request().url()).hostname},headers:{'access-control-allow-origin':'*'}}));
 await p.goto(pathToFileURL(path.resolve('简传-设备中心.html')).href);await p.waitForSelector('.deviceCard');
 if(await p.inputValue('#language')!=='en')await change('en');
 await p.locator('.statePill.live').nth(1).waitFor();
 assert.equal(await p.innerText('#panelTitle'),'My devices');await p.screenshot({path:'center31-en.png'});
 await change('system');assert.equal(await p.innerText('#panelTitle'),'我的设备');
 assert.deepEqual(errors,[]);console.log('Web language, title, manifest, pairing, transfer guard, localized errors, Unicode paths, session reload and offline center OK');
})().catch(async e=>{console.error(e,errors);if(p&&!p.isClosed()){console.log((await p.innerText('body')).slice(0,1100));await p.screenshot({path:'v31error.png'})}process.exitCode=1;}).finally(async()=>{if(srv&&srv.exitCode===null)srv.stdin.end('q');if(browser)await browser.close()});


