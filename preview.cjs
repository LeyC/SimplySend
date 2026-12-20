// Build a network-free gallery from local, sample-only screenshots. Node.js, no packages.
// node preview.cjs <capture-directory> <output.html>
const fs=require('node:fs'),path=require('node:path')
const [, ,folder,target]=process.argv
if(!target||!folder)throw new Error('Specify the screenshot folder and output HTML')
const locales={
 zh:['简体中文','简传','开启共享','浏览器配对','电脑文件管理','传输记录','文本中转','流量统计','语言选择','设备中心','离线预览。地址、配对码和文件均为示例，不会开启共享。'],
 'zh-Hant':['繁體中文','簡傳','開啟共用','瀏覽器配對','電腦檔案管理','傳輸紀錄','文字中轉','流量統計','語言選擇','裝置中心','離線預覽。網址、配對碼與檔案皆為範例，不會開啟共用。'],
 en:['English','SimplySend','Share a folder','Pair in a browser','Desktop files','Transfer history','Shared text','Data usage','Languages','Device Center','Offline preview with sample addresses, codes and files. Sharing stays off.'],
 fr:['Français','SimplySend','Partager un dossier','Associer le navigateur','Fichiers sur ordinateur','Transferts','Texte partagé','Trafic réseau','Langues','Appareils','Aperçu hors ligne. Les adresses, codes et fichiers sont fictifs. Le partage reste désactivé.'],
 de:['Deutsch','SimplySend','Ordner freigeben','Browser koppeln','Dateien am PC','Verlauf','Text teilen','Datenverbrauch','Sprachen','Geräte','Offline-Vorschau mit Beispieldaten. Es wird keine Freigabe gestartet.'],
 es:['Español','SimplySend','Compartir carpeta','Vincular navegador','Archivos en el PC','Transferencias','Compartir texto','Uso de datos','Idiomas','Dispositivos','Vista sin conexión. Las direcciones, los códigos y los archivos son ejemplos. No se comparten datos.'],
 ja:['日本語','SimplySend','共有を開始','ブラウザでペアリング','パソコンでファイル管理','転送履歴','テキスト共有','通信量','言語','デバイスセンター','オフラインのプレビューです。アドレス、コード、ファイルはサンプルで、共有は開始されません。'],
 ko:['한국어','SimplySend','공유 시작','브라우저 페어링','PC 파일 관리','전송 기록','텍스트 공유','데이터 사용량','언어','기기 센터','오프라인 미리 보기입니다. 주소, 코드, 파일은 예시이며 공유는 시작되지 않습니다.']
}
const panels=['on','pair','tree','history','notes','traffic','language','computer']
const images={}
for(const tag in locales){
 const variant=({zh:'light','zh-Hant':'tw'})[tag]||tag
 images[tag]=panels.map(panel=>{
   const buf=fs.readFileSync(path.join(folder,'s-'+variant+panel+'.png'))
   if(buf.toString('ascii',1,4)!=='PNG')throw new Error('Invalid PNG '+panel)
   return 'data:image/png;base64,'+buf.toString('base64')
 })
}
function gallery(labels,pictures){
 const id=s=>document.getElementById(s),menu=id('menu'),bar=id('bar'),screen=id('screen')
 const tag=(navigator.language||'en').toLowerCase()
 let language=/^zh-(hant|tw|hk|mo)(-|$)/.test(tag)?'zh-Hant':tag.split('-')[0]
 if(!Object.hasOwn(labels,language))language='en'
 let index=0
 for(const key in labels) menu.add(new Option(labels[key][0],key))
 menu.value=language
 function show(n){
   index=(n+8)%8
   const copy=labels[language]
   document.documentElement.lang=language==='zh'?'zh-CN':language
   document.title=id('name').textContent=copy[1]+'  4.0.1'
   id('note').textContent=copy[10]
   screen.src=pictures[language][index];screen.alt=copy[index+2]
   id('count').textContent=(index+1)+' / 8'
   Array.from(bar.children).forEach((button,i)=>{
     button.textContent=copy[i+2];button.setAttribute('aria-pressed',i===index)
   })
 }
 for(let i=0;i<8;i++){
   const btn=document.createElement('button')
   btn.onclick=()=>show(i);bar.append(btn)
 }
 menu.onchange=()=>{language=menu.value;show(index)}
 id('prev').onclick=()=>show(index-1)
 id('next').onclick=()=>show(index+1)
 document.addEventListener('keydown',event=>{
   if(event.target===menu||id('zoom').open)return
   if(event.key==='ArrowRight')show(index+1)
   if(event.key==='ArrowLeft')show(index-1)
 })
 id('expand').onclick=()=>{id('large').src=screen.src;id('large').alt=screen.alt;id('zoom').showModal()}
 id('zoom').onclick=()=>id('zoom').close()
 show(0)
}
const html=`<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta http-equiv="Content-Security-Policy" content="default-src 'none'; img-src data:; script-src 'unsafe-inline'; style-src 'unsafe-inline'"><title>SimplySend 4.0.1</title>
<style>
*{box-sizing:border-box}body{margin:0;background:radial-gradient(circle at 70% 30%,#d8eaff,transparent 65%),#f5f8fc;color:#132e58;font:16px/1.65 system-ui,sans-serif}
main{width:min(1400px,94vw);margin:auto;display:grid;grid-template-columns:320px 1fr;gap:3vw;align-items:center;min-height:100dvh;padding:24px 0}
header,footer{display:flex;align-items:center;gap:16px}header img{width:48px;border-radius:13px}strong{font-size:24px;letter-spacing:-.5px}
button,select{font:inherit;color:inherit;cursor:pointer;background:#fff;border:1px solid #dae5f5;border-radius:14px;padding:10px 16px;text-align:left}
button:hover{background:#dceaff}button[aria-pressed=true]{color:white;background:#2355e4}select{margin:24px 0 12px;width:100%}
nav{display:grid;grid-template-columns:1fr 1fr;gap:8px}footer{justify-content:center}p{font-size:14px;color:#465d81}
#expand{background:none;border:0;padding:0;display:block;cursor:zoom-in;justify-self:center}
#screen{display:block;max-height:90dvh;max-width:100%;border-radius:18px;box-shadow:0 18px 70px #14316933}
dialog{padding:0;border:0;max-width:98vw;max-height:98dvh;cursor:zoom-out;border-radius:16px}dialog::backdrop{background:#071638df}#large{display:block;max-width:100%}
@media(max-width:860px){main{display:flex;flex-direction:column;width:94%;gap:16px}aside{width:100%}nav{grid-template-columns:repeat(2,1fr)}button,select{font-size:14px;padding:6px 10px}#screen{max-height:66dvh}}
</style></head><body><main><aside><header><img alt="" src="data:image/png;base64,${fs.readFileSync(path.join(__dirname,'app/src/main/assets/celadon.png'),'base64')}"><strong id="name"></strong></header><select id="menu" aria-label="Language"></select><nav id="bar"></nav><p id="note"></p><footer><button id="prev">←</button><span id="count" aria-live="polite"></span><button id="next">→</button></footer></aside><button id="expand"><img id="screen" alt=""></button></main><dialog id="zoom"><img id="large" alt=""></dialog>
<script>(${gallery})(${JSON.stringify(locales)},${JSON.stringify(images)})</script></body></html>`
fs.writeFileSync(target,html)
