const fs=require('fs'),path=require('path');
const out=process.argv[2];
const labels=[
 ['电脑端','多标签文件管理','用鼠标中键打开目录，左右窗口可以分别保存多组标签。','tests/pc3'],
 ['安卓端','共享与实时速度','点击速度曲线查看每日记录。此图由 Android 界面代码渲染，展示示例地址和配对码。','robo/phone1'],
 ['深色外观','安卓深色模式','点右上角的外观按钮切换，也可到共享设置选择跟随系统。','robo/phone2'],
 ['设备管理','多设备与连接诊断','电脑端分别检查主网址和备用网址。图中设备、地址和在线状态均为演示数据。','tests/devices3'],
 ['传输中心','并发任务','可设 1 至 8 个任务，默认 3 个。个别文件可单独暂停和取消。','tests/transfer3'],
 ['压缩包','在设备上整理归档','打开 ZIP 或 7Z 可查看清单、按需解压。新建 ZIP 可以设置密码。','tests/archives3'],
 ['独立入口','本地设备中心','把随附的设备中心 HTML 保存在电脑上，浏览器打开后可独立选择要连接的设备。','tests/standalone3'],
 ['双窗口','双窗口浏览','每侧可单独调整标签、历史位置和目标目录。','tests/dual22']
];
const images=labels.map(([l,t,n,file])=>{
 const b=fs.readFileSync(file+'.png');
 if(!b.slice(1,4).equals(Buffer.from('PNG')))throw Error(file);
 return [l,t,n,'data:image/png;base64,'+b.toString('base64')];
});
const html='<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>近传 3.0 · 双端预览</title><style>'+
'*{box-sizing:border-box}body{background:#f1f5fb;margin:0;font:15px/1.6 "Segoe UI","Microsoft YaHei",sans-serif;color:#152a48}header{background:white;border-bottom:1px solid #dce6f3}main,header>div{width:min(1280px,94vw);margin:auto}header>div{height:72px;display:flex;gap:12px;align-items:center;font-size:22px;font-weight:700}header span{font-size:13px;color:#285be8;background:#edf3ff;border-radius:6px;padding:2px 7px}small{margin-left:auto;color:#597391;font-size:13px;font-weight:500}nav{display:flex;gap:8px;margin:24px 0;overflow:auto;padding-bottom:6px}button{padding:9px 16px;border-radius:12px;border:1px solid #d8e2ef;color:#203657;background:white;cursor:pointer;font:inherit;white-space:nowrap}button:hover,button.on{background:#285be8;color:white;border-color:#285be8}h2{margin:0;font-size:22px}p{margin:4px 0 16px;color:#52698a}figure{max-height:calc(100vh - 280px);min-height:350px;margin:0 0 24px;overflow:auto;text-align:center;border-radius:19px;padding:16px;background:#e4edf9;border:1px solid #d9e3f1}#screen{display:block;width:100%;margin:auto;border-radius:13px;cursor:zoom-in;box-shadow:0 4px 18px #11387817}#screen.phone{max-width:418px}#screen.actual{width:auto;max-width:none;cursor:zoom-out}#zoom{float:right;font-size:13px}footer{text-align:center;color:#647792;font-size:13px;margin-bottom:26px}@media(max-width:650px){small{font-size:11px}figure{padding:6px}header>div{font-size:18px}h2{font-size:17px}p{font-size:14px}nav{margin:14px 0}}'+
'</style></head><body><header><div><img width="38" src="data:image/svg+xml;base64,'+fs.readFileSync(path.join(__dirname,'../app/src/main/assets/nearbox.svg')).toString('base64')+'">近传 <span>3.0</span><small>双端界面预览 · 示例数据</small></div></header><main><nav></nav><button id="zoom">查看原图</button><h2></h2><p></p><figure><img id="screen"></figure><footer>点选标签或按左右方向键切换 · 本页仅展示截图，不连接设备</footer></main><script>'+
'const pages='+JSON.stringify(images)+';const el=q=>document.querySelector(q),pic=el("#screen");let index=0;function show(i){index=i;const [l,t,n,img]=pages[i];pic.src=img;pic.alt=t;pic.className=i===1||i===2?"phone":"";el("#zoom").textContent="查看原图";el("h2").textContent=t;el("p").textContent=n;el("figure").scrollTo(0,0);document.querySelectorAll("nav button").forEach((b,j)=>b.classList.toggle("on",j===i));el("nav button.on").scrollIntoView({block:"nearest",inline:"nearest"})}pages.forEach(([l],i)=>{let b=document.createElement("button");b.textContent=l;b.onclick=()=>show(i);el("nav").append(b)});el("#zoom").onclick=pic.onclick=()=>el("#zoom").textContent=pic.classList.toggle("actual")?"适合窗口":"查看原图";onkeydown=e=>{if(e.key==="ArrowLeft"||e.key==="ArrowRight")show((index+(e.key==="ArrowLeft"?-1:1)+pages.length)%pages.length)};show(0);</script></body></html>';
fs.writeFileSync(out,html);
