'use strict';
// Exercise the shipped file browser on an isolated origin. No LAN traffic.
const {chromium}=require('playwright'),fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict'),{pathToFileURL}=require('node:url')
const assets=path.join(__dirname,'../app/src/main/assets')
const gallery=process.env.SCREENSHOTS
const languages={'zh-TW':'zh-Hant','zh-CN':'zh-CN','en-US':'en','fr-FR':'fr','de-DE':'de','es-ES':'es','ja-JP':'ja','ko-KR':'ko'}
const check=['zh-HK','zh-MO','zh-Hant-HK','zh-Hans-TW']
for(const tag of check) languages[tag]=tag.includes('Hans')?'zh-CN':'zh-Hant'
const files=['Projects','Travel','Archive','Summer.jpg','Trip.pdf','Notes.docx','Budget.xlsx','Film.mp4']
const item=(name,i)=>({id:'f'+i,name,dir:!name.includes('.'),size:(i+1)*381234,mutable:true,time:1781773200000})
const dir=(name,entries)=>({name,items:entries.map(item),scope:'sample',writable:true,time:1781773200000})
const api={'/info':{name:'Android',device:'Android',host:'192.168.1.66:8787',alias:'jc.local:8787',publicId:'demo'},'/session':{ticket:'demo',quick:'[]'},'/pair':{key:'demo'}}
async function main(){
 const browser=await chromium.launch({executablePath:process.env.CHROME,headless:true})
 try{
  for(const [tag,locale] of Object.entries(languages)){
   const page=await browser.newPage({locale:tag,viewport:{width:1440,height:936},colorScheme:locale.startsWith('zh')?'light':'dark'})
   const errors=[];page.on('pageerror',e=>errors.push(e.message))
   page.setDefaultTimeout(5500)
   await page.route(/^https?:/,async route=>{
     const req=route.request(),u=new URL(req.url()),name=u.pathname
     if(u.hostname!=='app.test')return route.abort()
     if(name==='/list')return route.fulfill({json:req.headers()['x-id']==='root'?dir('Android',['DCIM','Documents','Download','Movies','Music','Pictures']):dir('Documents',files)})
     if(name in api||req.method()==='POST')return route.fulfill({json:api[name]||{}})
     if(name==='/'||/^\/[\w.-]+\.(js|css|png)$/.test(name))return route.fulfill({path:path.join(assets,name==='/'?'index.html':name.slice(1))})
     return route.abort()
   })
   await page.goto('https://app.test/')
   const key=locale==='zh-CN'?'light':locale==='zh-Hant'?'tw':locale
   const save=async n=>{if(gallery&&!check.includes(tag))await page.screenshot({path:path.join(gallery,'s-'+key+n+'.png'),animations:'disabled'})}
   assert.equal(await page.locator('html').getAttribute('lang'),locale,tag)
   assert.equal(await page.locator('#language option').count(),9)
   if(locale==='zh-Hant'){
    assert.match(await page.title(),/簡傳/)
    assert.equal(await page.evaluate(()=>uiText('手机文件')==='手機檔案'),true)
    assert.equal(await page.evaluate(()=>uiText.history('06-18 12:34  发送  文件夹.txt')),'06-18 12:34  發送  文件夹.txt')
    assert.match(await page.locator('link[rel=manifest]').getAttribute('href'),/zh-Hant/)
   }
   await save('pair')
   if(!check.includes(tag)){
    await page.locator('#code').fill('382617')
    await page.locator('#connect').click()
    await page.locator('#rows').getByText('Documents',{exact:true}).first().dblclick()
    if(!await page.locator('#rows').getByText('Trip.pdf').count())await page.evaluate(()=>openPath([{id:'root',name:'Android'},{id:'f1',name:'Documents'}]))
    await page.locator('#rows').getByText('Trip.pdf').first().waitFor()
    await page.locator('#showTree').click()
    await page.waitForTimeout(350)
    assert.ok(await page.locator('#tree').isVisible())
    await save('tree')
   }
   if(tag==='en-US'){
    await page.locator('#language').selectOption('zh-Hant')
    await page.waitForFunction(()=>document.documentElement.lang==='zh-Hant')
    assert.equal(await page.locator('#language').inputValue(),'zh-Hant')
    await page.reload()
    assert.equal(await page.locator('#language').inputValue(),'zh-Hant')
   }
   if(process.env.CENTER){
    await page.goto(pathToFileURL(process.env.CENTER).href)
    assert.equal(await page.locator('html').getAttribute('lang'),locale)
    if(locale==='zh-Hant')assert.match(await page.locator('body').innerText(),/裝置中心/)
    await save('computer')
   }
   assert.deepEqual(errors,[],tag)
   console.log(tag,locale,'passed')
   await page.close()
  }
 }finally{await browser.close()}
}
main().catch(e=>{console.error(e);process.exitCode=1})
