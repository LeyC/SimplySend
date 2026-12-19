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

 const languages=[
  ['zh-CN','zh-CN','快捷访问','管理收藏文件夹'],['en-US','en','Quick access','Manage favorites'],
  ['fr-FR','fr','Accès rapide','Gérer les favoris'],['de-DE','de','Schnellzugriff','Favoriten verwalten'],
  ['es-MX','es','Acceso rápido','Gestionar favoritos'],['ja-JP','ja','クイックアクセス','お気に入りを管理'],
  ['ko-KR','ko','빠른 접근','즐겨찾기 관리']
 ];
 const dirName='Café · 旅 · 한글';
 for(const folder of ['DCIM','Download','Documents/'+dirName,'Music','Pictures','Movies'])fs.mkdirSync(path.join(root,folder),{recursive:true});
 const files=['Résumé.pdf','旅行.jpg','주말 메모.txt','Sommer.mp4','Planificación.xlsx'];
 for(const [i,f] of files.entries())fs.writeFileSync(path.join(root,'Documents',f),Buffer.alloc(6873+i*3671));
 fs.writeFileSync(path.join(root,'Documents',dirName,'Test.txt'),'hello');
 const widthIssues=[];
 for (const [region,lang,quick,manage] of languages) {
  console.log('Checking '+region);
  p=await browser.newPage({locale:region,colorScheme:'dark',viewport:{width:1440,height:940}});watch(p);
  const click=q=>p.locator(q).first().click();
  const row=name=>p.locator('#rows .row').filter({hasText:name});
  const screenshot=n=>p.screenshot({path:n+'400-'+lang+'.png',animations:'disabled'});
  const htmlLang=()=>p.getAttribute('html','lang');
  const system=async()=>{
    assert.equal(await p.inputValue('#language'),'system');assert.equal(await htmlLang(),lang);
    assert.equal(await p.locator('#language option').count(),8);
  };
  await p.goto(url);await system();
  assert(await p.locator('body.night').count());
  const manifest=await (await p.request.get(await p.locator('link[rel="manifest"]').evaluate(n=>n.href))).json();
  assert.equal(manifest.lang,lang.split('-')[0]);
  await screenshot('pair');
  await p.fill('#code','12');await click('#connect');assert((await p.innerText('#warning')).length>0);
  await p.fill('#code',pin);await click('#connect');await p.waitForSelector('#tabs .current');
  await row('Documents').locator('.name').click();await row(dirName).waitFor();
  await click('#showTree');await p.waitForSelector('#tree .selected');await click('#showQuick');
  assert.equal(await p.innerText('#showQuick'),quick);assert.equal(await p.innerText('#manageQuick'),manage);
  await p.mouse.move(0,0);await screenshot('desktop');
  await click('#showTree');await p.waitForSelector('#tree .selected');await p.mouse.move(0,0);await screenshot('langTree');await click('#showQuick');
  await click('#manageQuick');assert.equal(await p.innerText('#panelTitle'),manage);await click('#closePanel');
  await row(dirName).locator('.bytes').click();await p.waitForSelector('#panel .ring');assert((await p.innerText('.facts')).includes(dirName));await p.mouse.move(0,0);await screenshot('langFacts');await click('#closePanel');
  await click('#transfers');await p.waitForSelector('#panel[open]');await click('#closePanel');
  for(const explicit of [false,true]){
   if(explicit){await change(lang.split('-')[0]);await p.waitForSelector('#tabs .tab');assert.equal(await htmlLang(),lang);}
   for(const width of [1440,1366,1301,1280,1150,1101,1100,840,601,600,375,320]){
    await p.setViewportSize({width,height:860});
    const dims=await p.evaluate(()=>{
      const bar=document.querySelector('header .bar').getBoundingClientRect(),b=document.getElementById('exit').getBoundingClientRect();
      return [document.documentElement.scrollWidth-innerWidth,Math.round(bar.right-b.right),Array.from(document.querySelectorAll('#online button,#manageQuick,.sideModes button,.tools button, .navActions button')).filter(n=>n.clientWidth>0&&n.scrollWidth-n.clientWidth>2).map(n=>n.id)];
    });
    if(dims[0]>1||Math.abs(dims[1])>2||dims[2].length){widthIssues.push([lang,width,...dims]);await screenshot('size'+width);}
  }
  }
  await p.setViewportSize({width:1440,height:940});
  const name='下载_'+lang+'.txt',buffer=Buffer.from('Simply Send · '+region+' · '+dirName);
  await p.setInputFiles('#pick',{name,mimeType:'text/plain',buffer});
  await p.waitForFunction(()=>tasks.some(j=>j.verified)&&!window.languageBusy());
  assert.deepEqual(fs.readFileSync(path.join(root,'Documents',name)),buffer);
  await row(name).waitFor();
  const ok=await p.evaluate(async name=>{
   const f=items.find(f=>f.name===name);
   const res=await fetch('/download',{method:'POST',body:new URLSearchParams({key,id:f.id})});
   return [res.status,await res.text()];
  },name);
  assert.deepEqual(ok,[200,buffer.toString()]);
  await p.evaluate(()=>historyPanel());await p.waitForSelector('#panelBody pre');
  assert((await p.innerText('#panelBody pre')).includes(name));
  const clear=p.locator('#panelBody button').last();
  assert((await clear.innerText()).length>0);
  if(lang!=='zh-CN')assert(!/[清空记录]/.test(await clear.innerText()));
  await screenshot('scopeHistory');
  if(lang==='zh-CN'){
   await p.emulateMedia({colorScheme:'light'});
   await p.screenshot({path:'scopeHistory400-light.png',animations:'disabled'});
   await p.emulateMedia({colorScheme:'dark'});
  }
  p.once('dialog',d=>d.dismiss());await clear.click();
  assert((await p.innerText('#panelBody pre')).includes(name));
  p.once('dialog',d=>d.accept());await clear.click();
  await p.waitForFunction(n=>!document.querySelector('#panelBody pre')?.innerText.includes(n),name);
  assert.equal((await p.evaluate(()=>api('/history'))).text,'');
  await click('#closePanel');
  fs.unlinkSync(path.join(root,'Documents',name));
  assert((await p.evaluate(()=>uiText.history('12-11 14:06  接收  简传.txt'))).endsWith('  简传.txt'));
  await change(lang==='fr'?'ja':'fr');await p.waitForSelector('#tabs .tab');assert.equal(await htmlLang(),lang==='fr'?'ja':'fr');
  await p.reload();assert.equal(await htmlLang(),lang==='fr'?'ja':'fr');
  await change('system');await system();await p.waitForSelector('#tabs .tab');await click('#exit');await p.waitForSelector('#pair');
  await p.goto(pathToFileURL(path.resolve('简传-设备中心.html')).href);await system();
  await p.setViewportSize({width:1280,height:840});await p.mouse.move(0,0);await screenshot('langCenter');
  await click('#panelBody button.primary');await p.waitForSelector('.deviceFields');
  assert.equal(await p.locator('.deviceFields select option').count(),3);
  assert.match(await p.locator('.deviceFields input').nth(1).getAttribute('placeholder'),/pad\.local:8888/);
  await screenshot('editDevice');await change('en');assert.equal(await htmlLang(),'en');await change('system');await system();
  await p.close();p=null;assert.deepEqual(errors,[]);
 }
 assert.deepEqual(widthIssues,[]);
 console.log('All seven locales passed on file manager and standalone Device Center');
})().catch(async e=>{console.error(e);if(p)await p.screenshot({path:'v35-error.png'});process.exitCode=1}).finally(async()=>{if(srv&&srv.exitCode===null)srv.stdin.end('q');if(browser)await browser.close()});
