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

 for(const folder of ['DCIM/Camera','Download','Documents/旅行手记/照片','Documents/旅行手记/原片','Documents/工作文档','Music','Pictures/Screenshots','Movies','Pictures/海边日落','Documents/.private','Books'])fs.mkdirSync(path.join(root,folder),{recursive:true});
 const files=[['旅行手记/照片/夏日.jpg',2364746],['旅行手记/照片/月色.jpg',1732230],['旅行手记/花园.mp4',6289381],['旅行手记/计划.pdf',124185],['旅行手记/声音.m4a',1867148],['旅行手记/备份.zip',965389],['旅行手记/路线.gpx',35603],['工作文档/草稿.txt',1024],['周末阅读清单.md',6821],['会议记录.docx',92630],['海边日落.jpg',3562381],['收支记录.xlsx',138764],['产品手册.pdf',2871938]];
 for(const [name,n] of files)fs.writeFileSync(path.join(root,'Documents',name),Buffer.alloc(n,65));
 const total=files.filter(([n])=>n.startsWith('旅行手记/')).reduce((s,f)=>s+f[1],0);
 p=await browser.newPage({locale:'zh-CN',colorScheme:'light',viewport:{width:1440,height:940}});watch(p);
 const click=q=>p.locator(q).first().click();
 const shot=name=>p.screenshot({path:name+'.png',animations:'disabled'});
 const checkNight=dark=>p.waitForFunction(d=>document.body.classList.contains('night')===d,dark);
 const row=name=>p.locator('#rows .row').filter({hasText:name});
 const branch=name=>p.locator('.treeRow').filter({hasText:name});
 const waitDir=name=>p.waitForFunction(n=>current().name===n,name);
 await p.goto(url);
 assert(!await p.isVisible('#exit'));
 assert.equal(await p.getAttribute('[data-mode=auto]','aria-pressed'),'true');
 await p.emulateMedia({colorScheme:'dark'});await checkNight(true);
 await click('[data-mode=light]');await checkNight(false);await p.reload();await checkNight(false);
 await p.evaluate(()=>localStorage.setItem('dual','yes'));
 await p.fill('#code',pin);await click('#connect');await p.waitForSelector('#tabs .current');
 assert.equal(await p.locator('#rightPane,#split').count(),0);
 await row('DCIM').locator('.name').click({button:'middle'});await waitDir('DCIM');
 await click('.addTab');await row('Documents').locator('.name').click();await waitDir('Documents');
 assert.equal(await p.locator('.tab').count(),3);
 for(const id of ['prevDir','nextDir','back','star'])assert((await p.innerText('#'+id)).length>1);
 await click('#prevDir');await waitDir('内部存储');await click('#nextDir');await waitDir('Documents');
 await click('#showTree');await branch('工作文档').waitFor();
 assert.equal(await p.isVisible('#quickSide'),false);assert.equal(await p.locator('dialog[open]').count(),0);
 await branch('旅行手记').locator('.toggleBranch').click();await branch('照片').waitFor();
 await branch('照片').locator('.visitFolder').click();await waitDir('照片');
 await click('#back');await waitDir('旅行手记');await click('#back');await waitDir('Documents');
 await click('#showQuick');await click('#showTree');await branch('原片').waitFor();
 await click('#collapseTree');assert(!await branch('照片').count());
 await click('#reloadTree');await branch('旅行手记').waitFor();
 await branch('旅行手记').locator('.toggleBranch').click();await branch('照片').waitFor();
 assert(!await branch('.private').count());
 console.log('System theme, manual override, tabs, navigation, tree expansion, selection and collapse OK');
 for(const [mode,locale] of [['light','zh'],['dark','zh'],['en','en']]){
   if(mode==='en'){
     await change('en');await p.waitForSelector('#tabs .tab');await waitDir('Documents');
     await click('#showTree');await branch('旅行手记').locator('.toggleBranch').click();await branch('原片').waitFor();
     assert.match(await p.innerText('#showTree'),/Folder tree/);
   }
   await click('[data-mode='+(mode==='light'?'light':'dark')+']');
   await checkNight(mode!=='light');
   await click('#showQuick');await p.mouse.move(0,0);
   assert.equal(await p.innerText('#showQuick'),locale==='zh'?'快捷访问':'Quick access');
   assert.equal(await p.innerText('#quickSide .group:nth-of-type(3)'),locale==='zh'?'收藏文件夹':'Favorite folders');
   assert.equal(await p.innerText('#manageQuick'),locale==='zh'?'管理收藏文件夹':'Manage favorites');
   await shot('files400-'+mode);
   await click('#showTree');await p.mouse.move(0,0);await shot('tree400-'+mode);
   await row('旅行手记').locator('.bytes').click();await p.waitForSelector('#panel .ring');
   assert((await p.innerText('.propertySize')).includes(total.toLocaleString('en-US')));
   assert.match(await p.innerText('.facts'),/旅行手记/);assert.equal(await p.locator('#panel .cat').count(),6);
   await p.mouse.move(0,0);await shot('facts400-'+mode);await click('#closePanel');
   await row('旅行手记').locator('.name').click({button:'right'});
   const label=locale==='zh'?'属性与大小':'Properties and size';
   assert.equal(await p.locator('#menu').getByText(label,{exact:true}).count(),1);
   await p.locator('#menu').getByText(label,{exact:true}).click();await p.waitForSelector('#panel .ring');await click('#closePanel');
   await p.locator('#actions button').last().click();
   for(const width of [1440,1366,1280,1251,1151,1101,1100,840,640,601,600,375,320]){
    await p.setViewportSize({width,height:840});
    const dims=await p.evaluate(()=>[innerWidth,document.documentElement.scrollWidth]);
    assert(dims[1]<=dims[0]+1,'Narrow screen overflow '+mode+' '+dims);
    const pos=await p.evaluate(()=>{
      const bar=document.querySelector('header .bar').getBoundingClientRect(),b=document.getElementById('exit').getBoundingClientRect();
      return [bar.right-b.right,bar.height];
    });
    if(Math.abs(pos[0])>2||width>1100&&pos[1]>86){console.log('Header',mode,width,pos);await shot('header-'+mode+width);}
    assert(Math.abs(pos[0])<2,'Disconnect must be at far right '+width);
   }
   await p.setViewportSize({width:1440,height:940});
 }
 console.log('Verified properties, recursive bytes, menus and web previews');
 await click('[data-mode=auto]');await p.emulateMedia({colorScheme:'light'});await checkNight(false);
 await p.route('**/analysis',r=>r.fulfill({status:409,json:{error:'Test scan unavailable'}}),{times:1});
 await row('工作文档').locator('.bytes').click();await p.getByText('Test scan unavailable').waitFor();
 assert.match(await p.innerText('.facts'),/工作文档/);
 await p.getByText('Recalculate',{exact:true}).click();await p.waitForSelector('#panel .ring');
 assert.match(await p.innerText('.propertySize'),/1,024/);await click('#closePanel');
 await row('会议记录').locator('.name').click({button:'right'});
 await p.locator('#menu').getByText('Properties',{exact:true}).click();
 assert.match(await p.innerText('.facts'),/92,630/);assert.equal(await p.locator('#panel .ring').count(),0);await click('#closePanel');
 await p.locator('#actions button').last().click();
 console.log('Scan retry and separate regular file properties passed');
 await row('工作文档').locator('.name').click();await row('草稿.txt').locator('input').click();
 await p.locator('#actions').getByText('Move',{exact:true}).click();
 await p.locator('#tabs .tab').nth(1).locator('button').first().click();await waitDir('DCIM');
 p.once('dialog',d=>d.accept());await p.locator('#actions').getByText(/Paste/).click();await row('草稿.txt').waitFor();
 assert(fs.existsSync(path.join(root,'DCIM','草稿.txt'))&&!fs.existsSync(path.join(root,'Documents','工作文档','草稿.txt')));
 assert.deepEqual(errors,[]);console.log('Cross-tab move verified on disk');
 await p.evaluate(()=>{working=true});
 p.once('dialog',d=>d.dismiss());await click('#exit');assert(await p.isVisible('#files'));
 await p.evaluate(()=>{working=false});await click('#exit');await p.waitForSelector('#pair');assert(!await p.isVisible('#exit'));
 console.log('Disconnect stays at right, confirms interruptions and disappears after logout');
 await p.goto(pathToFileURL(path.resolve('简传-设备中心.html')).href);
 await p.emulateMedia({colorScheme:'dark'});await checkNight(true);await click('[data-mode=light]');await checkNight(false);
 await p.reload();await checkNight(false);assert.deepEqual(errors,[]);
 console.log('Standalone Device Center switching and saved mode OK');
})().catch(async e=>{console.error(e);if(p)await p.screenshot({path:'v34-error.png'});process.exitCode=1}).finally(async()=>{if(srv&&srv.exitCode===null)srv.stdin.end('q');if(browser)await browser.close()});
