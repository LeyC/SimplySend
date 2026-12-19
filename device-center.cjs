const fs=require('fs'),path=require('path');
const read=name=>fs.readFileSync(path.join(__dirname,'app/src/main/assets',name),'utf8');
const devices=read('hub.js').split('let tabs=')[0];
const template='<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><link rel="icon" href="data:image/png;base64,'+fs.readFileSync(path.join(__dirname,'app/src/main/assets/celadon.png')).toString('base64')+'"><title>简传 · 我的设备</title><style>'+read('style.css')+read('tools.css')+read('hub.css')+read('language.css')+
'main.wrap{max-width:870px;padding:0 20px;margin:48px auto}#panelBody{gap:22px}#panelBody .deviceFields input{padding:12px}#panelBody .controls{display:flex;flex-wrap:wrap;gap:8px}#panelBody small{line-height:1.8}.brandIcon{width:40px;height:40px}h1{font-size:27px}#offline{font-size:14px}#toast{position:fixed;bottom:30px;max-width:90%}</style></head><body><header><div class="wrap bar"><div class="logo"><img class="brandIcon" src="data:image/png;base64,'+
fs.readFileSync(path.join(__dirname,'app/src/main/assets/celadon.png')).toString('base64')+'">简传 <span class="version">3.1.1</span></div><span id="offline">局域网设备中心</span><label class="language-control"><svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><circle cx="12" cy="12" r="9.25"/><ellipse cx="12" cy="12" rx="4" ry="9.25"/><path d="M3 12H21"/></svg><select id="language" aria-label="语言"></select></label></div></header><main class="wrap"><h1 id="panelTitle"></h1><div id="panelBody"></div><div id="toast" hidden></div></main><script>'+
read('language.js')+'\n'+read('app.js').split('const icon=')[0]+
"let hide;function fail(e){$('toast').textContent=e.message;$('toast').hidden=false;clearTimeout(hide);hide=setTimeout(()=>$('toast').hidden=true,4000)}"+
"function panel(t,...els){$('panelTitle').textContent=t;$('panelBody').replaceChildren(...els)}"+
read('tools.js').slice(read('tools.js').indexOf('function button('),read('tools.js').indexOf('function panel('))+
devices+"document.body.dataset.theme=matchMedia('(prefers-color-scheme:dark)').matches?'dark':'light';deviceCenter();</script></body></html>";
fs.writeFileSync(process.argv[2],template);
