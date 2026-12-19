const path=require('path'),fs=require('fs');
const pages=[
 ['off','未开启','开启共享','手机和电脑连上同一 Wi‑Fi，开启共享。电脑浏览器输入手机上的网址和配对码，即可浏览文件、拖放互传。'],
 ['on','共享中','停止共享','开启后，停止按钮保持在原位。网址、配对码和实时速度显示在下方。'],
 ['history','传输记录','点文件，选打开方式','新记录会打开安卓的应用选择器。没有保存文件位置的旧记录会提示你手动选择原文件。'],
 ['settings','共享设置','预览随机网址','局域网名和端口可以分别随机生成或手动填写。确认下方网址后，点击保存。'],
 ['wifi','可信 Wi-Fi','管理可信网络','可手动添加、编辑或删除名称。点击保存后生效，无需连接到列表里的网络。'],
 ['traffic','流量统计','收发流量一览','分别汇总今日、本月和累计用量，并按日期列出收发明细。'],
 ['language','语言切换','跟随系统或手动选择','蓝色选中行显示当前语言设置。'],
 ['diagnostics','连接诊断','检查连接状态','分区查看设备、网络和共享状态。'],
 ['devices','设备管理','配对会话','可断开单个会话，或清除本共享范围内的免配对授权。'],
 ['notes','文本中转','中转文字','点按消息可复制，也可发送或清空。'],
 ['stop','停止确认','保护正在传输的文件','有传输任务时，系统会提示中断风险并等待确认。']
];
const pictures={};
for(const theme of ['light','dark','en'])for(const [page] of pages){
const key=theme+'-'+page;pictures[key]=fs.readFileSync('ui313-'+key+'.png','base64');
}
const logo=fs.readFileSync('launcher31.png','base64');
const markup=`<!doctype html><html lang="zh-CN"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>简传 3.1.3 · 安卓端预览</title>
<style>
*{box-sizing:border-box}body{margin:0;background:#f1f5fb;color:#172742;font:15px/1.65 "Microsoft YaHei",sans-serif}main{max-width:1020px;margin:auto;display:grid;grid-template-columns:1fr 1fr;gap:5%;min-height:100vh;align-items:center;padding:22px 4%}
header,.modes{display:flex;align-items:center;gap:10px}header img{width:48px;border-radius:14px}strong{font-size:22px}small{color:#2355db;background:#e0ebff;padding:1px 10px;border-radius:20px;font-weight:700}
nav{display:grid;grid-template-columns:1fr 1fr;gap:9px}button{font:inherit;border:none;color:inherit;background:white;border-radius:14px;padding:11px 8px;cursor:pointer;font-weight:600}button:hover{outline:2px solid #a9c7f6}button[aria-pressed=true]{background:#285be8;color:white}
.modes{padding:5px;background:#e4ebf6;border-radius:15px;margin:26px 0 18px;gap:3px}.modes button{flex:1;background:transparent;padding:6px;font-size:14px}.modes button[aria-pressed=true]{background:white;color:#2456d8}
h1{font-size:26px;margin:25px 0 4px}p{color:#566883;min-height:54px;margin:6px 0 10px}footer{font-size:13px;color:#617591;border-top:1px solid #d7e3f4;padding:15px 0}figure{margin:0;display:grid;place-items:center}
#phone{display:block;max-width:100%;max-height:91vh;border-radius:31px;box-shadow:0 10px 44px #14356e25;outline:6px solid #1a2b40}
@media(max-width:670px){main{display:flex;flex-direction:column;gap:24px;max-width:490px;padding-top:16px}figure{width:100%;order:2}#phone{max-height:78vh}h1{font-size:20px;margin:10px 0 0}button{font-size:13px;padding:7px}p{font-size:14px;min-height:0}.modes{margin:12px 0}.modes button{font-size:12px}nav{grid-template-columns:repeat(3,1fr)}footer{padding:4px 0;font-size:11px}}
</style>
<main><section><header><img alt="" src="data:image/png;base64,${logo}"><strong>简传</strong><small>3.1.3</small></header>
<div class="modes"></div><nav></nav><h1></h1><p></p><footer>安卓界面预览 · 使用模拟数据<br>可点选页面或按左右方向键切换。预览不会启动共享。</footer></section>
<figure><img id="phone" alt="安卓界面"></figure></main>
<script>
const pages=${JSON.stringify(pages)},images=${JSON.stringify(pictures)};
const $=s=>document.querySelector(s);let index=0,mode='light';
function btn(box,title,fn){const b=document.createElement('button');b.textContent=title;b.onclick=fn;$(box).append(b);return b;}
const tabs=pages.map(([k,name],i)=>btn('nav',name,()=>show(i)));
const variants=[['light','浅色'],['dark','深色'],['en','英文小屏']].map(([k,name])=>[k,btn('.modes',name,()=>{mode=k;show(index)})]);
function show(i){index=(i+pages.length)%pages.length;const [k,title,t,d]=pages[index];$('#phone').src='data:image/png;base64,'+images[mode+'-'+k];$('#phone').alt=title;$('h1').textContent=t;$('p').textContent=d;tabs.forEach((b,j)=>b.setAttribute('aria-pressed',j===index));variants.forEach(([key,b])=>b.setAttribute('aria-pressed',key===mode))}
window.onkeydown=e=>{if(e.key==='ArrowRight'||e.key==='ArrowLeft')show(index+(e.key==='ArrowRight'?1:-1))};show(0)
</script></html>`;
fs.writeFileSync(process.argv[2],markup);
