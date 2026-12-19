const fs=require('fs'),path=require('path');
const out=process.argv[2];
const labels=[
 ['安卓中文','简传 · 青瓷绿','在首页右上角点「中 / EN」可选择跟随系统、简体中文或 English。图中使用示例地址和配对码。','robo/phone1'],
 ['安卓英文','Simply Send · English','选择 English 后，分享界面、流量统计和使用提示都会使用英文。','robo/en-phone1'],
 ['安卓深色','简传 · 深色外观','点击右上角的月亮或太阳切换外观，语言设置独立保存。','robo/phone2'],
 ['备份保护','备份与同步','选择单独的电脑目录。增量备份先校验临时副本，替换前保留旧版。','tests/backup311'],
 ['同步冲突','双向同步 · 发现冲突','两个不同的电脑文件夹都叫「资料」。第二个文件夹出现同名不同内容的文件时，双方原件都保留。','tests/conflict311'],
 ['回收站恢复','重建回收站','本例找回 4 项，其中 2 项无法确认原名，需要手动命名还原。','tests/recovery311'],
 ['电脑中文','简传 · 文件管理','右上角地球图标旁可以切换语言。切换前请等传输和压缩任务结束。','tests/pc3'],
 ['电脑英文','Simply Send · File manager','中文设备名和文件名保持原样，英文界面保留原有功能。','tests/pc31-en'],
 ['中文配对','连接你的手机','打开设备显示的网址。首次使用时，网页默认跟随浏览器语言。','tests/pair31-zh'],
 ['英文配对','Connect to your device','配对前也可以选择语言。','tests/pair31-en'],
 ['设备中心','我的设备','这是独立设备中心的示例，图中的设备与在线状态均为模拟数据。','tests/standalone3'],
 ['英文设备中心','My devices','通过右上角的语言菜单切换到英文。','tests/center31-en']
];
const images=labels.map(([l,t,n,file])=>{
 const b=fs.readFileSync(file+'.png');
 if(!b.slice(1,4).equals(Buffer.from('PNG')))throw Error(file);
 return [l,t,n,'data:image/png;base64,'+b.toString('base64')];
});
const html='<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>简传 3.1.1 · 双端预览</title><style>'+
'*{box-sizing:border-box}body{background:#f1f5fb;margin:0;font:15px/1.6 "Segoe UI","Microsoft YaHei",sans-serif;color:#152a48}header{background:white;border-bottom:1px solid #dce6f3}main,header>div{width:min(1280px,94vw);margin:auto}header>div{height:72px;display:flex;gap:12px;align-items:center;font-size:22px;font-weight:700}header span{font-size:13px;color:#285be8;background:#edf3ff;border-radius:6px;padding:2px 7px}small{margin-left:auto;color:#597391;font-size:13px;font-weight:500}nav{display:flex;gap:8px;margin:24px 0;overflow:auto;padding-bottom:6px}button{padding:9px 16px;border-radius:12px;border:1px solid #d8e2ef;color:#203657;background:white;cursor:pointer;font:inherit;white-space:nowrap}button:hover,button.on{background:#285be8;color:white;border-color:#285be8}h2{margin:0;font-size:22px}p{margin:4px 0 16px;color:#52698a}figure{max-height:calc(100vh - 280px);min-height:350px;margin:0 0 24px;overflow:auto;text-align:center;border-radius:19px;padding:16px;background:#e4edf9;border:1px solid #d9e3f1}#screen{display:block;width:100%;margin:auto;border-radius:13px;cursor:zoom-in;box-shadow:0 4px 18px #11387817}#screen.phone{max-width:418px}#screen.actual{width:auto;max-width:none;cursor:zoom-out}#zoom{float:right;font-size:13px}footer{text-align:center;color:#647792;font-size:13px;margin-bottom:26px}@media(max-width:650px){small{font-size:11px}figure{padding:6px}header>div{font-size:18px}h2{font-size:17px}p{font-size:14px}nav{margin:14px 0}}'+
'</style></head><body><header><div><img width="38" style="border-radius:9px" src="data:image/png;base64,'+fs.readFileSync(path.join(__dirname,'../app/src/main/assets/celadon.png')).toString('base64')+'">简传 <span>3.1.1</span><small>双端界面预览 · 示例数据</small></div></header><main><nav></nav><button id="zoom">查看原图</button><h2></h2><p></p><figure><img id="screen"></figure><footer>点选标签或按左右方向键切换 · 本页仅展示截图，不连接设备</footer></main><script>'+
'const pages='+JSON.stringify(images)+';const el=q=>document.querySelector(q),pic=el("#screen");let index=0;function show(i){index=i;const [l,t,n,img]=pages[i];pic.src=img;pic.alt=t;pic.className=i<=2?"phone":"";el("#zoom").textContent="查看原图";el("h2").textContent=t;el("p").textContent=n;el("figure").scrollTo(0,0);document.querySelectorAll("nav button").forEach((b,j)=>b.classList.toggle("on",j===i));el("nav button.on").scrollIntoView({block:"nearest",inline:"nearest"})}pages.forEach(([l],i)=>{let b=document.createElement("button");b.textContent=l;b.onclick=()=>show(i);el("nav").append(b)});el("#zoom").onclick=pic.onclick=()=>el("#zoom").textContent=pic.classList.toggle("actual")?"适合窗口":"查看原图";onkeydown=e=>{if(e.key==="ArrowLeft"||e.key==="ArrowRight")show((index+(e.key==="ArrowLeft"?-1:1)+pages.length)%pages.length)};show(0);</script></body></html>';
fs.writeFileSync(out,html);

