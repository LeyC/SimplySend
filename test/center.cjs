const {chromium}=require('playwright-core'),path=require('path'),{pathToFileURL}=require('url'),assert=require('assert/strict');
(async()=>{
 const b=await chromium.launch({executablePath:process.env.CHROME,headless:true});
 try{
  const p=await b.newPage({locale:'zh-CN',viewport:{width:1240,height:820}});
  p.setDefaultTimeout(8000);let errors=[];p.on('pageerror',e=>{errors.push(e);console.error(e.message)});
  await p.route('**/presence',r=>r.fulfill({json:{nearbox:3,id:new URL(r.request().url()).hostname},headers:{'access-control-allow-origin':'*'}}));
  await p.goto(pathToFileURL(path.resolve('简传-设备中心.html')).toString());
  await p.locator('.statePill.live').nth(1).waitFor();
  await p.screenshot({path:'standalone3.png'});
  await p.getByText('＋ 添加设备').click();
  await p.locator('.deviceFields input').first().fill('演示设备');
  await p.locator('.deviceFields input').nth(1).fill('test.local:8999');
  await p.getByText('保存设备').click();await p.reload();await p.getByText('演示设备').waitFor();
  assert.equal(errors.length,0);console.log('Offline HTML shortcuts, diagnostics and saved devices OK');
 }finally{await b.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});

