const fs=require('fs');
const pages=[
 ['on','开启共享','用浏览器打开手机文件夹','手机和电脑连上同一可信 Wi-Fi。开启共享后，在浏览器输入手机上的网址和配对码。图中地址和配对码仅作示例。'],
 ['notice','后台提醒','通知关闭后，回到桌面仍在共享','点提醒可打开系统通知设置。传输完成后回到简传，点「停止共享」。从最近任务划掉简传会中断传输。'],
 ['guide','首次授权','找不到内部存储？','Android 8 至 10 首次选择目录时会显示这份引导。按提示打开内部存储，再选择希望分享的文件夹。'],
 ['scope','网页记录','网页仅显示当前共享范围的记录','切换共享目录后，网页不会带出上个目录的记录。清空只影响当前范围内的记录，已传输的文件会保留。'],
 ['history','手机记录','在手机上管理全部传输记录','手机保留各个共享范围最近的 100 条记录。可点按带箭头的文件打开，也可在确认后清空本机全部记录。'],
 ['files','收藏文件夹','管理收藏文件夹','左侧顶部保留“快捷访问”。在“收藏文件夹”下方点击“管理收藏文件夹”，即可新增、排序或调整入口。'],
 ['off','未开启','开启共享','深色模式下，开启共享按钮使用柔和的蓝色。开启后，原位显示停止共享按钮。'],
 ['language','语言选择','七种语言，独立切换','手机、网页和独立设备中心默认跟随各自系统。点按右上角的语言菜单，可单独切换显示语言。'],
 ['tree','目录树','左侧展开目录，右侧浏览文件','点击左上角切换快捷访问和目录树。点箭头展开文件夹，点名称进入，点右侧的加号可在新标签中打开。'],
 ['computer','电脑设备中心','电脑和手机互相确认','把设备中心保存在电脑上，填好常用网址并保持页面可见。开启共享后，它会检测列表中的地址，并将结果回传手机。'],
 ['facts','属性与大小','打开属性，自动统计大小','名称、位置、权限、修改时间与文件大小显示在同一页。下方还可查看各类文件占用、大文件和空目录。'],
 ['apk','安装授权','从传输记录安装 APK','首次点开 APK 时，简传会引导你到系统设置授权。返回后由系统显示安装确认，每次安装都由你决定。'],
 ['pull','下拉刷新','在手机首页下拉后松手','回到首页顶部，下拉至出现“松开刷新”。刷新会重新显示共享状态、设备数和流量数据，保留当前连接与配对码。'],
 ['ready','求助入口','电脑连接不上？','开启共享后，从配对码下面进入排查。若没能启动，也可以从首页的连接诊断进入。'],
 ['proxy','电脑代理','出现空响应或 502','手机无法确定电脑的代理设置。按电脑实际情况选择，也可以选“不确定”。'],
 ['advice','TUN 模式','保留代理，先试数字网址','完整网址随当前共享更新。电脑代理接管了域名解析时，可以先用数字地址对比。'],
 ['auto','自动提示','检测到的情况直接显示','示例中手机开启了 VPN，端口也发生变化。设备中心验证过数字地址，简传会直接提示优先试用。'],
 ['checking','首页自检','正在验证共享首页','手机读取自己提供的网页，检查当前端口和页面能否正常响应。'],
 ['preparing','准备短网址','数字地址可以先用','共享卡片会显示当前进度。短网址仍在检查时，可以先用数字地址和配对码访问。'],
 ['fallback','数字地址备用','短网址暂不可用','如果 9 秒内未完成发布，手机会提示改用数字地址。短网址恢复后将自动显示。'],
 ['linked','连接诊断','检查联动状态','设备中心的确认结果保留 45 秒。关闭设备中心后，手机仍可独立共享文件。'],
 ['settings','共享设置','自定义网址','局域网名和端口可以分别随机生成或手动填写。'],
 ['wifi','可信 Wi-Fi','管理可信网络','支持手动添加、编辑和删除网络。'],
 ['help','检测结果','先看手机，再看电脑','简传会尝试打开自己的共享页面，显示网络类型和近期回执。点选电脑上的症状，继续缩小范围。'],
 ['traffic','流量统计','查看收发用量','按日、按月和累计查看传输用量。'],
 ['devices','已配对设备','管理文件访问权限','设备中心的网络检测与文件配对相互独立。'],
 ['notes','文本中转','发送文字','按消息可复制文本。'],
 ['stop','停止确认','避免中断传输','正在传输文件时，应用会先提示再停止共享。']
];
const pc={scope:'scopeHistory400',files:'files400',tree:'tree400',facts:'facts400',computer:'center400'};
const pictures={};
for(const mode of ['light','dark','en','fr','de','es','ja','ko'])for(const [key] of pages){
 const localPc=['light','dark','en'].includes(mode)?pc:{files:'desktop400',tree:'langTree400',facts:'langFacts400',computer:'langCenter400'};
 pictures[mode+key]=fs.readFileSync(key==='scope'?'../tests/scopeHistory400-'+(mode==='dark'?'zh-CN':mode)+'.png':pc[key]?'../tests/'+localPc[key]+'-'+mode+'.png':'ui400-'+mode+'-'+key+'.png','base64');
}
const brand=fs.readFileSync('../NearBox/app/src/main/assets/celadon.png','base64');
const html=`<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>简传 4.0.0 · 双端界面预览</title><style>
*{box-sizing:border-box}body{margin:0;background:#f2f6fb;color:#152d48;font:15px/1.65 "Segoe UI","Microsoft YaHei",sans-serif}
main{width:min(1150px,92%);margin:auto;display:grid;align-items:center;gap:6%;grid-template-columns:minmax(328px,398px) 1fr;min-height:100vh;padding:30px 0}
header,.modes,.journey,footer,nav{display:flex;gap:8px;align-items:center}header img{border-radius:13px;width:46px}header strong{font-size:23px;margin:0 4px}header span{color:#2153d7;background:#e3ecff;font-weight:700;font-size:13px;padding:3px 10px;border-radius:10px}
h1{font-size:26px;line-height:1.4;letter-spacing:-.03em;margin:12px 0 7px}p{margin:0;color:#536981;min-height:75px}
button,select{font:inherit;border:none;cursor:pointer;color:inherit;background:white;border-radius:12px;padding:9px 14px;font-weight:600}
button:hover,select:hover{box-shadow:inset 0 0 0 1px #8ba9ed}button:focus-visible,select:focus-visible{outline:2px solid #3971d9}
button[aria-pressed=true]{background:#275ae6;color:white}
.modes{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));background:#e3ebf6;padding:4px;border-radius:14px;margin:24px 0;gap:4px}
.modes button{background:transparent;font-size:13px;flex:1;padding:7px 0;color:#51627b}
.modes button[aria-pressed=true]{background:white;color:#154ac6;box-shadow:0 1px 4px #354c7012}
small{color:#147260;font-weight:700;letter-spacing:.05em}
nav{display:grid;grid-template-columns:1fr 1fr;margin:16px 0 8px}
nav button{text-align:left;font-size:14px;padding:11px 13px}nav b{font:600 12px 'Segoe UI',sans-serif;opacity:.7;margin-right:9px}
select{width:100%;font-size:14px;padding:11px 10px;border:1px solid #dce4ef}
footer{margin-top:17px;justify-content:space-between;color:#596d82;font-size:12px}footer button{padding:3px 10px;font-size:18px}
figure{margin:0;min-width:0;display:grid;place-items:center;position:relative}
#screen{max-height:min(90vh,920px);max-width:100%;display:block;box-shadow:0 23px 62px #19345328;outline:6px solid #1b2b40;border-radius:32px}
.pc #screen{outline:1px solid #d2ddea;border-radius:12px;width:100%;cursor:zoom-in}
main.pc{width:min(1540px,93%);gap:4%;grid-template-columns:minmax(330px,365px) 1fr}
dialog{padding:0;background:#f2f6fb;border:none;border-radius:14px}dialog::backdrop{background:#152d48cc}
dialog img{display:block;width:min(94vw,1500px);max-height:93vh;object-fit:contain;cursor:zoom-out}
@media(max-width:830px){main,main.pc{grid-template-columns:1fr;gap:28px;width:min(92%,580px);padding:22px 0 32px}.modes{margin:14px 0}h1{font-size:22px}p{min-height:0;font-size:14px}nav{margin:12px 0 7px;gap:6px}nav button{padding:9px 8px}footer{margin-top:9px}#screen{max-width:94%;max-height:77vh}.pc #screen{max-width:100%}}
</style></head><body><main><section><header><img src="data:image/png;base64,${brand}" alt=""><strong>简传</strong><span>4.0.0</span></header>
<div class="modes"></div><small id="meta"></small><h1></h1><p></p><nav></nav><select aria-label="更多界面"></select><footer><span>离线预览 · 示例数据 · 不会开启共享</span><div class="journey"><button aria-label="上一页">←</button><button aria-label="下一页">→</button></div></footer></section>
<figure><img id="screen" alt=""></figure></main><dialog><img alt="放大查看电脑界面"></dialog>
<script>
const pc=${JSON.stringify(pc)},pages=${JSON.stringify(pages)},pictures=${JSON.stringify(pictures)};
const $=s=>document.querySelector(s),pick=$('select'),screenPhoto=$('#screen'),dialog=$('dialog');
let mode='dark',index=1;
function button(box,label,on){const b=document.createElement('button');b.textContent=label;b.onclick=on;$(box).append(b);return b}
const modes=[['light','中文浅色'],['dark','中文深色'],['en','English'],['fr','Français'],['de','Deutsch'],['es','Español'],['ja','日本語'],['ko','한국어']].map(([key,title])=>[key,button('.modes',title,()=>{mode=key;paint()})]);
const links=pages.slice(0,6).map(([,label],i)=>{const btn=button('nav',label,()=>go(i)),n=document.createElement('b');n.textContent=String(i+1).padStart(2,'0');btn.prepend(n);return btn});
pick.add(new Option('更多界面…',''));
pages.forEach(([,label],i)=>{if(i>=6)pick.add(new Option(label,i))});
pick.onchange=()=>{if(pick.value)go(+pick.value);else paint()};
function go(i){index=(i+pages.length)%pages.length;history.replaceState(null,'','#'+pages[index][0]);paint()}
function paint(){
 const [key,label,title,caption]=pages[index],desktop=Object.hasOwn(pc,key);
 $('main').classList.toggle('pc',desktop);
 $('#meta').textContent=desktop?'电脑端  /  点击界面放大':'安卓端  /  '+label;
 $('h1').textContent=title;$('p').textContent=caption;
 screenPhoto.alt=label;screenPhoto.src='data:image/png;base64,'+pictures[mode+key];
 pick.value=index>=6?index:'';
 links.forEach((b,i)=>b.setAttribute('aria-pressed',i===index));
 modes.forEach(([k,b])=>b.setAttribute('aria-pressed',k===mode));
}
screenPhoto.tabIndex=0;screenPhoto.onkeydown=e=>{if(e.key==='Enter')screenPhoto.click()};screenPhoto.onclick=()=>{if(Object.hasOwn(pc,pages[index][0])){$('dialog img').src=screenPhoto.src;dialog.showModal()}};
dialog.onclick=()=>dialog.close();
$('.journey button').onclick=()=>go(index-1);$('.journey button:last-child').onclick=()=>go(index+1);
document.onkeydown=e=>{if(dialog.open||e.target===pick)return;if(e.key==='ArrowRight')go(index+1);if(e.key==='ArrowLeft')go(index-1)};
function init(){const i=pages.findIndex(([key])=>location.hash==='#'+key);index=i<0?0:i;paint()}
window.onhashchange=init;init()
</script></body></html>`;
fs.writeFileSync(process.argv[2],html);
