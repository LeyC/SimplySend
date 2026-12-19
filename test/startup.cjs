// Run against the Java fixture and the standalone HTML in test-run. The host mapping stays in the test browser.
const {chromium}=require('playwright-core'),{spawn}=require('child_process'),{once}=require('events'),assert=require('assert/strict'),path=require('path'),{pathToFileURL}=require('url');
const assets=path.resolve(__dirname,'../app/src/main/assets'),cp='.'+path.delimiter+path.resolve(__dirname,'../libs/*');
let srv,browser;
(async()=>{
 const errors=[];
 srv=spawn('java',['-cp',cp,'lan.nearbox.Fixture',assets,'disk'],{windowsHide:true,stdio:['pipe','pipe','inherit']});
 const [url]=(await once(srv.stdout,'data'))[0].toString().trim().split(' ');
 const main='http://jc.local:'+new URL(url).port;
 browser=await chromium.launch({executablePath:process.env.CHROME,headless:true,args:['--host-resolver-rules=MAP jc.local 127.0.0.1']});
 const p=await browser.newPage({locale:'zh-CN',viewport:{width:1280,height:835}});p.setDefaultTimeout(11000);
 p.on('pageerror',e=>errors.push(e.message));
 p.on('response',async r=>{if(r.url().includes('/presence')&&r.status()!==200)console.log('presence',r.url(),r.status())});
 const first=await p.goto(main);
 assert.equal(first.status(),200);assert.equal(first.headers()['cache-control'],'no-store');
 const timing=()=>p.evaluate(()=>performance.getEntriesByType('resource').filter(r=>r.name.includes('?v=')).map(r=>[r.name,r.transferSize]));
 const cold=await timing();assert(cold.length>9);
 const icon=await p.locator('.brandIcon').evaluate(i=>i.currentSrc);
 assert.match(icon,/celadon.png\?v=/);assert.match((await p.request.get(icon.replace(main,url))).headers()['cache-control'],/immutable/);
 const second=await p.goto(main);assert.equal(second.headers()['cache-control'],'no-store');
 const warm=await timing();
 const urls=entries=>Array.from(new Set(entries.map(([url])=>new URL(url).pathname))).sort();
 console.log('Cold and warm entries',cold.length,warm.length,urls(warm).join(','));
 assert.deepEqual(urls(warm),urls(cold));assert(warm.every(r=>!r[1]),JSON.stringify(warm));
 console.log('Static cache',cold.length,'resources, bytes on first and second navigation',cold.reduce((a,x)=>a+x[1],0),warm.reduce((a,x)=>a+x[1],0));
 await p.evaluate(([main,url])=>{saveDevices([{label:'Android',url:main,kind:'手机',backup:url}]);deviceCenter()},[main,url]);
 await p.locator('.receipt').filter({hasText:'两个地址'}).waitFor();
 await p.click('#closePanel');
 console.log('Embedded center round trip on both routes OK');
 const standalone=pathToFileURL(path.resolve('简传-设备中心.html')).href;
 await p.addInitScript(([main,url])=>{if(location.protocol==='file:')localStorage.nbDevices=JSON.stringify([{label:'Android',url:main,kind:'手机',backup:url}])},[main,url]);
 await p.goto(standalone);
 await p.locator('.receipt').filter({hasText:'两个地址'}).waitFor();
 assert.deepEqual(errors,[]);console.log('Standalone browser to server receipts over IP and mapped .local OK');
 let confirmed=0,booting=true;
 await p.route('**/presence',async r=>{
  if(booting&&r.request().url().includes('.local'))return r.abort();
  await r.fulfill({json:{nearbox:3,id:'demo',check:'x'.repeat(32)},headers:{'Access-Control-Allow-Origin':'*'}})
 });
 await p.route('**/presence/confirm',async r=>{
   assert.equal(r.request().method(),'POST');confirmed++;
   await r.fulfill({json:{confirmed:true},headers:{'Access-Control-Allow-Origin':'*'}})
 });
 await p.evaluate(()=>{saveDevices([{label:'Android',url:'http://jc.local:8787',kind:'手机',backup:'http://192.168.1.66:8787'},{label:'平板',url:'http://pad.local:8888',kind:'平板',backup:'http://192.168.1.21:8888'}]);deviceCenter()});
 await p.locator('.receipt').first().filter({hasText:'备用地址'}).waitFor();booting=false;
 await p.locator('.receipt').first().filter({hasText:'两个地址'}).waitFor();
 console.log('Automatic recovery while open, no refresh');
 if(process.env.PREVIEW){
  for(const [theme,language] of [['light','zh'],['dark','zh'],['dark','en']]){
   await p.emulateMedia({colorScheme:theme});
   await p.evaluate(([theme,language])=>{document.body.dataset.theme=theme;localStorage.setItem('simplySend.language',language)},[theme,language]);
   if(language==='en'){
    await p.reload();
    await p.evaluate(()=>{saveDevices([{label:'Android',url:'http://jc.local:8787',kind:'手机',backup:'http://192.168.1.66:8787'},{label:'Tablet',url:'http://pad.local:8888',kind:'平板',backup:'http://192.168.1.21:8888'}]);deviceCenter()});
    await p.locator('.receipt').first().filter({hasText:'Confirmed'}).waitFor();
   }
   await p.screenshot({path:'center320-'+(language==='en'?'en':theme)+'.png',fullPage:true});
  }
 }
 await p.setViewportSize({width:370,height:800});
 assert(await p.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),'narrow width');
 await p.evaluate(()=>editDevice(0));const end=confirmed;await p.waitForTimeout(1700);assert.equal(confirmed,end);
 assert.deepEqual(errors,[]);
})().catch(async e=>{console.error(e);process.exitCode=1}).finally(async()=>{if(srv&&srv.exitCode===null)srv.stdin.end('q');if(browser)await browser.close()});
