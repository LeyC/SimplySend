'use strict';
const isRight=window.parent!==window&&location.pathname==='/pane';
const hostWindow=isRight?window.parent:window;
const otherPane=()=>isRight?parent:$('rightPane').contentWindow;
const isDual=()=>isRight||!$('rightPane').hidden;
const folderSizes=new Map(),positions=new Map();
let activeTask=null,trail=[],cursor=-1,enteredOnce=false,heartbeat,installPrompt;
const pathKey=p=>JSON.stringify(p.slice(1).map(f=>f.name));
const recentKey=()=>'lastDir:'+scope+(isRight?':right':':left');
const scrollBox=()=>isDual()?document.querySelector('article'):document.scrollingElement;
function rememberPosition(){
 if(enteredOnce&&!view)positions.set(pathKey(path),{y:scrollBox().scrollTop,limit});
}
function entered(opts){
 const name=pathKey(path);
 if(opts.init){trail=[];cursor=-1;enteredOnce=false;}
 if(opts.index!=null)cursor=opts.index;
 else if(!trail[cursor]||pathKey(trail[cursor])!==name){
  trail.splice(cursor+1);trail.push(path.slice());cursor=trail.length-1;
  if(trail.length>100){trail.shift();cursor--;}
  if(!opts.init&&!opts.native)history.pushState({nb:name},'','');
 }
 if(!opts.init)localStorage[recentKey()]=name;
 $('prevDir').disabled=cursor<1;$('nextDir').disabled=cursor+1>=trail.length;
 const index=opts.select?items.findIndex(f=>f.id===opts.select):-1;
 limit=Math.max(limit,positions.get(name)?.limit||0);
 if(index>=0){selection.add(opts.select);limit=items.length;}
 enteredOnce=true;
}
function restorePosition(opts){
 const remembered=positions.get(pathKey(path));
 const y=remembered?.y||0;
 requestAnimationFrame(()=>{
  scrollBox().scrollTop=y;
  if(opts.select)$('rows').querySelector('.chosen')?.scrollIntoView({block:'center'});
 });
}
async function locate(names){
 const p=[path[0]];
 for(const n of names){
  const next=(await api('/list',idOf(p[p.length-1]))).items.find(f=>f.dir&&f.name===n);
  if(!next)throw Error('目录已移动或不可用');p.push(next);
 }
 return p;
}
function through(index){
 if(trail[index])openPath(trail[index],{index,native:true});
}
$('prevDir').onclick=()=>through(cursor-1);$('nextDir').onclick=()=>through(cursor+1);
window.addEventListener('popstate',e=>{
 if(!key)return;
 const n=e.state?.nb||'[]';
 const idx=trail.findIndex(t=>pathKey(t)===n);
 if(idx!==-1)through(idx);
});
window.addEventListener('mouseup',e=>{
 if(!key||e.button<3||e.button>4)return;e.preventDefault();
 through(cursor+(e.button===3?-1:1));
});
window.addEventListener('mousedown',e=>{if(e.button===3||e.button===4)e.preventDefault();});
document.addEventListener('keydown',e=>{
 if(!key||e.target.matches('input:not([type=checkbox]),select,textarea')||document.querySelector('dialog[open]'))return;
 if(e.code==='Space'&&selected().length===1){e.preventDefault();openItem(selected()[0]);}
 if(e.altKey&&['ArrowLeft','ArrowRight'].includes(e.key)){e.preventDefault();through(cursor+(e.key==='ArrowLeft'?-1:1));}
});
document.querySelector('article').addEventListener('dblclick',e=>{
 if(e.target.closest('button, input, .row, label, dialog, #actions, nav, #queue'))return;
 if(path.length>1)$('back').click();
});
const readSize=(name,def,min,max)=>Math.min(max,Math.max(min,Number(localStorage[name])||def));
$('thumbSize').value=readSize('thumb',180,120,300);
function thumbnails(){
 const value=$('thumbSize').value;document.body.style.setProperty('--tile',value+'px');localStorage.thumb=value;
}
$('thumbSize').oninput=thumbnails;thumbnails();
for(const [name,def,min,max] of [['size',125,80,245],['time',190,145,350]]){
 const apply=w=>document.body.style.setProperty('--col-'+name,w+'px');
 apply(readSize('col'+name,def,min,max));
 const handle=el('span','resizer');handle.title='拖动调整列宽，双击重置';
 const col=document.querySelector('[data-sort='+name+']');
 col.append(handle);
 handle.onpointerdown=e=>{
  e.preventDefault();e.stopPropagation();handle.setPointerCapture(e.pointerId);const start=e.clientX,before=readSize('col'+name,def,min,max);
  handle.onpointermove=ev=>{const w=Math.min(max,Math.max(min,before+start-ev.clientX));apply(w);localStorage['col'+name]=w;};
  handle.onlostpointercapture=()=>handle.onpointermove=null;
 };
 handle.onclick=e=>e.stopPropagation();
 handle.ondblclick=()=>{delete localStorage['col'+name];apply(def);};
}
function resetWorkspace(){
 generation++;held=false;clearInterval(heartbeat);positions.clear();enteredOnce=false;folderSizes.clear();
 if(!isRight){cancel();tasks.length=0;if(isDual())setDual(false,false);renderTasks();}
}
async function resumeWorkspace(){
 if(!key)return;
 history.scrollRestoration='manual';history.replaceState({nb:pathKey(path)},'','');
 if(localStorage.rememberDir!=='off'){
  const last=localStorage[recentKey()];
  if(last&&last!=='[]'){
   try{await openPath(await locate(JSON.parse(last)));}catch{delete localStorage[recentKey()];}
  }
 }
 if(!isRight){
  clearInterval(heartbeat);heartbeat=setInterval(()=>{if(key)api('/pulse').catch(()=>{});},20000);
  if(localStorage.dual==='yes')setDual(true);
  document.title='近传 · '+location.hostname;
 }else{document.body.classList.add('secondary');}
}
function setDual(active,persist=true){
 if(isRight)return;
 const frame=$('rightPane');
 document.body.classList.toggle('dual',active);
 frame.hidden=!active;frame.src=active?'/pane':'about:blank';
 $('split').textContent=active?'单窗口':'双窗口';$('split').classList.toggle('on',active);
 if(persist)localStorage.dual=active?'yes':'no';
 paint();
}
$('split').onclick=()=>setDual(!isDual());
function enableDrag(node,f){
 node.draggable=true;
 node.ondragstart=e=>{
   if(!selection.has(f.id)){selection.clear();selection.add(f.id);paint();}
   hostWindow.dragged={right:isRight,list:selected().map(x=>({...x,parents:x.parents||path}))};
   e.dataTransfer.effectAllowed='copyMove';e.dataTransfer.setData('application/x-nearbox','items');
 };
}
window.addEventListener('dragover',e=>{
 if(e.dataTransfer.types.includes('application/x-nearbox')){
   e.preventDefault();e.dataTransfer.dropEffect=e.shiftKey?'move':'copy';
 }
},true);
function targetWindow(){
 return {folder:current(),chain:path.slice(),writable:writable&&!view};
}
async function receiveItems(files,op){
 if(!writable||view)throw Error('请在目标窗口打开可写文件夹');
 if(files.some(f=>f.dir&&(f.id===current().id||path.some(d=>d.id===f.id))))throw Error('不能将文件夹复制或移动到自身内部');
 if(op==='move'&&files.some(f=>!f.mutable))throw Error('所选项目无法移动');
 if(!confirm((op==='copy'?'复制':'移动')+' '+files.length+' 项到「'+navLabel(path)+'」？'))return;
 await edits(files,op,{'X-Target':current().id});
 if(isDual())await otherPane().refreshAfterEdit?.();
}
async function toOther(op){
 const win=otherPane();if(!win?.receiveItems)throw Error('另一窗口尚未就绪');
 await win.receiveItems(selected().map(f=>({...f,parents:f.parents||path})),op);
}
async function refreshAfterEdit(){
 folderSizes.clear();
 if(!view)await openPath(path);
}
async function receiveDrop(e){
 const source=hostWindow.dragged;hostWindow.dragged=null;
 if(!source||source.right===isRight){toast('请拖到另一个窗口');return;}
 try{await receiveItems(source.list,e.shiftKey?'move':'copy');}catch(err){fail(err);}
}
function properties(f){
 const parts=el('div','facts');
 const location=navLabel(f.parents||path);
 for(const [k,v] of [['名称',f.name],['位置',location],['类型',f.dir?'文件夹':(f.name.includes('.')?f.name.split('.').pop().toUpperCase()+' 文件':'文件')],['大小',f.size<0?'未统计':size(f.size)+' · '+f.size.toLocaleString()+' 字节'],['修改时间',fmt(f.time)],['权限',f.mutable?'可管理':'只读或受保护']]){
  parts.append(el('span','',k),el('strong','',v));
 }
 const status=el('pre','','');
 const action=f.dir?button('统计文件夹大小',()=>analyze([...(f.parents||path),f]),'primary'):button('计算 SHA-256',async()=>{
   status.textContent='读取中…';status.textContent=toHex((await api('/hash',idOf(f))).hash);
 },'primary');
 panel('详细属性',parts,action,status);status.hidden=f.dir;
}
window.addEventListener('beforeinstallprompt',e=>{e.preventDefault();installPrompt=e;});
$('desktop').onclick=()=>{
 const actions=el('div','controls');
 if(installPrompt)actions.append(button('安装近传',async()=>{await installPrompt.prompt();installPrompt=null;},'primary'));
 actions.append(button('打开独立窗口',()=>{
   const w=readSize('deskW',1260,600,screen.availWidth),h=readSize('deskH',830,480,screen.availHeight);
   const win=window.open(location.origin+'/#desktop','NearBoxDesk','popup=yes,width='+w+',height='+h);
   if(!win)throw Error('浏览器阻止了弹窗，可使用桌面启动快捷方式');
   win.focus();$('panel').close();
 },'primary'),button('保存网页快捷方式',()=>$('shortcut').click()));
 panel('桌面模式',el('p','','独立窗口会记住上次窗口大小。浏览器可能保留地址栏。Windows 可用随安装包提供的桌面快捷方式打开无标签栏的 Chrome 应用窗口。'),actions,
 el('small','','打开独立窗口后请保留有进行中任务的原页面。网页快捷方式保存当前网址，适用于自定义地址。'));
};
if(location.hash==='#desktop'||matchMedia('(display-mode: standalone)').matches)window.addEventListener('resize',()=>{
 localStorage.deskW=innerWidth;localStorage.deskH=innerHeight;
});

paths.stats='M3 20h18M5 16V9h3v7m3 0V4h3v12m3 0v-5h3v5';
$('calc').onclick=()=>analyze(path.slice()).catch(fail);
let currentScan=null;
async function analyze(chain){
 if(currentScan)throw Error('请等待本次统计完成');
 const dir=chain[chain.length-1],start=el('p','','正在手机上统计可访问文件…');
 const token={};currentScan=token;
 const stop=button('停止统计',async()=>{token.stop=true;await api('/scanStatus',{'X-Action':'cancel'});});
 panel('空间分析 · '+dir.name,start,stop);
 const clock=setInterval(async()=>{
  try{const d=await api('/scanStatus');start.textContent='已扫描 '+d.count.toLocaleString()+' 个文件…';}catch{}
 },1500);
 let result;
 try{result=await api('/analysis',idOf(dir));}
 catch(e){if(start.isConnected)panel('空间分析',el('p','',token.stop?'已停止统计':e.message));return;}
 finally{currentScan=null;clearInterval(clock);}
 if(token.stop)return;
 if(!result.skipped)folderSizes.set(dir.id,result.bytes);
 if(current().id===dir.id&&!view){
   const totals=new Map(result.children.map(a=>[a[0],a[1]]));
   for(const f of items)if(f.dir&&totals.has(f.name))folderSizes.set(f.id,totals.get(f.name));
 }
 draw();
 if(!start.isConnected||!$('panel').open){toast('统计完成 · '+dir.name+' · '+size(result.bytes));return;}
 const heading=el('div','statsTop'),fig=el('div','ring'),legend=el('div','statsLegend');
 const labels=['图片','视频','文档','压缩包与安装包','音频','其他'];
 const colors=['#356bff','#12ac9c','#f7ab37','#895de6','#ef6d82','#95a8c5'];
 const segments=[];let at=0;
 const total=el('div','ringTotal');total.append(el('strong','',size(result.bytes)),el('small','','文件占用'));
 fig.append(total);
 result.sizes.forEach((n,i)=>{
  const next=at+100*n/Math.max(1,result.bytes);segments.push(colors[i]+' '+at+'% '+next+'%');at=next;
  const line=el('div','cat'),dot=el('span','mark');dot.style.background=colors[i];
  line.append(dot,el('span','',labels[i]),el('small','',result.totals[i].toLocaleString()+' 项'),el('b','',size(n)));
  legend.append(line);
 });
 fig.style.background=result.bytes?'conic-gradient('+segments.join(',')+')':'#dee6f5';
 heading.append(fig,legend);
 const counts=el('p','',result.count.toLocaleString()+' 个文件 · '+result.dirs.toLocaleString()+' 个文件夹'+(result.skipped?' · '+result.skipped+' 项未能完整读取':''));
 const modes=el('div','controls tabs'),list=el('div','ranking');
 const render=(field,b)=>{
  for(const item of modes.children)item.classList.toggle('on',item===b);
  list.replaceChildren();const data=result[field];
  if(!data.length)list.append(el('p','','暂无匹配项目'));
  for(const [relative,n,t,folder] of data){
   const names=relative.split('/'),name=names.pop(),r=el('div','rank');
   const go=button(name,async()=>{
     const target=chain.slice(1).map(d=>d.name).concat(names);
     if(folder)target.push(name);
     const p=await locate(target);
     let select;
     if(!folder)select=(await api('/list',idOf(p[p.length-1]))).items.find(f=>f.name===name)?.id;
     $('panel').close();$('search').value='';await openPath(p,{select});
   },'plain');
   const info=el('div');info.append(go,el('small','',(names.join(' / ')||dir.name)+' · '+fmt(t)));
   const meter=el('progress');meter.max=Math.max(1,data[0][1]);meter.value=n;r.append(info,meter,el('b','',size(n)));list.append(r);
  }
 };
 for(const [field,label] of [['top','大文件'],['folders','大文件夹'],['old','一年未修改 · '+result.oldCount],['empty','空目录 · '+result.emptyCount]]){
  const b=button(label,()=>render(field,b));modes.append(b);
 }
 panel('空间分析 · '+dir.name,heading,counts,modes,list,el('small','','统计授权范围内可读取的文件，排除近传回收项和未完成上传。各列表最多显示 100 项。点击名称打开位置。'));
 render('top',modes.firstChild);
}
function toHex(s){return Array.from(atob(s),c=>c.charCodeAt(0).toString(16).padStart(2,'0')).join('');}
const finishHash=hasher=>btoa(String.fromCharCode(...hasher.digest()));
async function hashLocal(file,step){
 const hasher=sha256State();
 for(let offset=0;offset<file.size;offset+=4194304){
  if(step)await step(offset);
  hasher.update(new Uint8Array(await file.slice(offset,offset+4194304).arrayBuffer()));
 }
 return finishHash(hasher);
}
async function hashFile(file){
 const job=activeTask;
 if(job){job.phase='计算校验值';updateLine(job);}
 const digest=await hashLocal(file,async offset=>{await checkPause();if(job)signal(job,offset);});
 if(job){job.phase='上传中';job.loaded=0;job.started=performance.now();job.waited=0;updateLine(job);}
 return digest;
}
function compareLocal(j){
 const picker=el('input');picker.type='file';
 picker.onchange=async()=>{
   const f=picker.files[0];if(!f)return;
   j.comparing=true;j.mismatch=false;j.comparison='正在核对 '+f.name;renderTasks();
   try{
     const same=f.size===j.total&&await hashLocal(f)===j.checksum;
     j.mismatch=!same;j.comparison=f.name+(same?' · 本地文件一致':' · 本地文件不一致，请检查所选文件');
   }catch{j.mismatch=true;j.comparison='无法读取本地文件，请重新选择';}
   finally{j.comparing=false;renderTasks();}
 };
 picker.click();
}
async function checkPause(){
 while(pause&&!cancelled)await sleep(180);
 if(cancelled)throw Error('已取消');
}
const tasks=[];
let runningQueue=false,generation=0,audioContext=null,held=false;
function soundReady(){
 if(localStorage.beep==='yes'&&!isRight){
   try{audioContext??=new AudioContext();if(audioContext.state==='suspended')audioContext.resume().catch(()=>{});}catch{}
 }
}
document.addEventListener('pointerdown',soundReady);
function chime(){
 if(localStorage.beep!=='yes'||!audioContext)return;
 const oscillator=audioContext.createOscillator(),gain=audioContext.createGain(),t=audioContext.currentTime;
 oscillator.frequency.setValueAtTime(660,t);oscillator.frequency.setValueAtTime(880,t+.09);
 gain.gain.setValueAtTime(.045,t);gain.gain.exponentialRampToValueAtTime(.001,t+.34);
 oscillator.connect(gain);gain.connect(audioContext.destination);oscillator.start();oscillator.stop(t+.35);
}
const terminal=j=>['完成','失败','已取消','已跳过','浏览器接管'].includes(j.state);
function warnPending(e){
 if(activeTask||tasks.some(j=>!terminal(j))){e.preventDefault();e.returnValue=true;}
}
function resetJob(j){Object.assign(j,{state:'等待',loaded:0,phase:'等待',started:0,failed:'',paused:false});}
function updateLine(j){
 if(!j||!key)return;
 const n=j.loaded||0,rate=n*1000/Math.max(1,performance.now()-j.started-(j.waited||0));
 const pct=j.total>0?Math.min(100,Math.floor(n*100/j.total)):0;
 const label=(pause?'已暂停':j.phase)+' · '+j.name+' · '+(j.total>0?pct+'% · ':'')+size(n)+(rate&&!pause?' · '+size(rate)+'/s':'')+(rate&&j.total>n&&!pause?' · 约 '+Math.ceil((j.total-n)/rate)+' 秒':'');
 $('progress').textContent=label;
 if(j.total>0)$('meter').value=pct;else $('meter').removeAttribute('value');
 if(j.line?.isConnected)j.line.textContent=label;
 if(j.bar?.isConnected&&j.total>0)j.bar.value=pct;
}
function signal(j,n){
 j.loaded=n;if(n===j.total&&j.file)j.phase='手机校验中';
 if(!j.drawn||performance.now()-j.drawn>130||n===j.total){updateLine(j);j.drawn=performance.now();}
}
function renderTasks(){
 const count=tasks.filter(j=>!terminal(j)).length;
 if(count)window.addEventListener('beforeunload',warnPending);
 else window.removeEventListener('beforeunload',warnPending);
 $('transfers').textContent='传输中心'+(count?' · '+count:'');
 const box=$('jobList');if(!box)return;
 const limit=Number(box.dataset.limit)||100;
 box.replaceChildren();
 if(!tasks.length)box.append(el('p','','暂时没有传输任务，可直接拖放文件到目录中。'));
 const sorted=[...tasks.filter(j=>j===activeTask),...tasks.filter(j=>j!==activeTask&&!terminal(j)),...tasks.filter(j=>terminal(j)&&j!==activeTask).reverse()];
 for(const j of sorted.slice(0,limit)){
  const row=el('div','job'),info=el('div'),actions=el('div','controls');
  info.append(el('strong','',(j.file?'↑ ':'↓ ')+j.name));
  j.line=el('small','',j.state+(j.verified?' · SHA-256 一致':'')+(j.failed?' · '+j.failed:'')+(j.total>=0?' · '+size(j.total):''));
  info.append(j.line);if(j.checksum&&j.verified){const hash=el('details'),hex=el('code','',toHex(j.checksum));hash.append(el('summary','','SHA-256'),hex);info.append(hash);}
  if(j.verified&&j.checksum){
   const compare=button('核对本地文件',()=>compareLocal(j));compare.disabled=!!j.comparing;actions.append(compare);
   if(j.comparison)info.append(el('small',j.mismatch?'mismatch':'',j.comparison));
  }
  if(j.blob)actions.append(button('再次保存',()=>saveBlob(j.blob,j.name)));
  if(j===activeTask){
    j.bar=el('progress');j.bar.max=100;info.append(j.bar);
    actions.append(button(pause?'继续':'暂停',()=>freeze(!pause)),button('取消',cancel));
  }else if(!terminal(j)){
    actions.append(button(j.paused?'继续':'暂停',()=>{j.paused=!j.paused;if(!j.paused)held=false;renderTasks();pump();}),
      button('优先',()=>{tasks.splice(tasks.indexOf(j),1);tasks.unshift(j);renderTasks();}),
      button('取消',()=>{j.state='已取消';renderTasks();}));
  }else if((j.state==='失败'||j.state==='已取消')&&!j.native)actions.append(button('重试',()=>{
    resetJob(j);held=false;renderTasks();pump();
  }));
  if(j.paused)j.line.textContent='已暂停';
  row.append(info,actions);box.append(row);
 }
 if(sorted.length>limit)box.append(button('显示更多 · 还有 '+(sorted.length-limit)+' 项',()=>{box.dataset.limit=limit+100;renderTasks();}));
 if(activeTask)updateLine(activeTask);
}
function freeze(flag){
 if(activeTask){
  if(flag&&!pause)activeTask.pausedAt=performance.now();
  if(!flag&&pause)activeTask.waited=(activeTask.waited||0)+performance.now()-(activeTask.pausedAt||performance.now());
 }
 setPause(flag);renderTasks();
}
function center(){
 const actions=el('div','controls'),list=el('div');list.id='jobList';
 actions.append(button('全部暂停',()=>{held=true;for(const j of tasks)if(!terminal(j)&&j!==activeTask)j.paused=true;if(activeTask)freeze(true);renderTasks();}),
  button('全部继续',()=>{held=false;for(const j of tasks)j.paused=false;freeze(false);pump();}),
  button('重试失败项',()=>{for(const j of tasks)if(j.state==='失败'){resetJob(j);held=false;}renderTasks();pump();}),
  button('清除已结束',()=>{for(let i=tasks.length-1;i>=0;i--)if(terminal(tasks[i]))tasks.splice(i,1);renderTasks();}));
 panel('传输中心',actions,el('small','','任务按队列执行。可关闭此面板继续浏览，请保留网页和本次共享。'),list);
 renderTasks();
}
$('transfers').onclick=center;
$('pause').onclick=()=>freeze(!pause);
$('cancel').onclick=()=>{if(activeTask)cancel();else $('queue').hidden=true;};
function saveBlob(blob,name){
 const a=el('a');a.href=URL.createObjectURL(blob);a.download=name;
 document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(a.href),60000);
}
async function fetchVerified(j){
 const id=Array.from(crypto.getRandomValues(new Uint8Array(16))).join('-');
 const body=new URLSearchParams({key,id:j.ids});
 const ctrl=new AbortController();j.ctrl=ctrl;
 const response=await fetch(j.zip?'/zip':'/download',{method:'POST',headers:{'X-Job':id},body,signal:ctrl.signal});
 if(!response.ok)throw Error('下载失败，请刷新目录');
 const len=response.headers.get('Content-Length');if(len!==null)j.total=Number(len);
 const stream=response.body.getReader(),hash=sha256State(),blocks=[];
 let writer=null,stack=[],buffered=0;
 try{
  if(j.handle)writer=await j.handle.createWritable();
  while(true){
   await checkPause();const {done,value}=await stream.read();if(done)break;
   hash.update(value);signal(j,j.loaded+value.length);
   if(writer)await writer.write(value);
   else{
    stack.push(value);buffered+=value.length;
    if(buffered>=4194304){blocks.push(new Blob(stack));stack=[];buffered=0;}
   }
  }
  await checkPause();
  j.phase='校验下载';updateLine(j);
  const result=finishHash(hash);
  let receipt='';
  for(let i=0;i<8&&!receipt;i++){
   receipt=(await api('/receipt',{'X-Job':id})).sha;if(!receipt)await sleep(100);
  }
  if(!receipt||receipt!==result||(j.total>=0&&j.loaded!==j.total))throw Error('SHA-256 校验失败，已停止保存');
  await checkPause();
  j.total=j.loaded;j.checksum=result;
  if(writer){await writer.close();writer=null;}
  else{
   const blob=new Blob([...blocks,...stack],{type:j.zip?'application/zip':'application/octet-stream'});
   if(blob.size<16777216)j.blob=blob;
   saveBlob(blob,j.name);
  }
  j.verified=true;
 }finally{
  if(writer)await writer.abort().catch(()=>{});
  ctrl.abort();j.ctrl=null;
 }
}
async function pump(){
 if(runningQueue||held||!key)return;
 if(working){setTimeout(pump,400);return;}
 runningQueue=true;
 const gen=generation;
 try{
  let j;
  while(!held&&key&&gen===generation&&(j=tasks.find(x=>x.state==='等待'&&!x.paused))){
   busy=true;activeTask=j;j.state='传输中';cancelled=false;setPause(false);
   Object.assign(j,{loaded:0,verified:false,started:performance.now(),waited:0,phase:j.file?'准备上传':'下载中'});
   $('queue').hidden=false;$('pause').hidden=false;$('cancel').textContent='取消当前';$('report').replaceChildren();updateLine(j);renderTasks();
   try{
    if(j.file){
     const dest=await ensure(j.dest.id,j.parts,j.cache);
     if(!j.file.emptyDir){
      const r=await transfer(j.file,dest,n=>signal(j,n),j.mode);
      if(r.skipped)j.state='已跳过';
      else{j.verified=true;j.name=r.name;}
     }
    }else await fetchVerified(j);
    if(j.state!=='已跳过')j.state='完成';
   }catch(e){j.state=cancelled?'已取消':'失败';j.failed=cancelled?'':e.message;}
   finally{busy=false;pending=null;activeTask=null;setPause(false);}
   if(gen!==generation)break;
   if(j.file){
    folderSizes.clear();
    if(!tasks.some(t=>t.state==='等待'&&!t.paused)||!tasks.some(t=>t.state==='等待'&&t.dest?.id===j.dest.id)){
      if(current().id===j.dest.id&&!view){$('search').value='';await openPath(path);}
      if(isDual())await otherPane()?.refreshAfterEdit?.();
    }
   }
   renderTasks();
   $('pause').hidden=true;$('cancel').textContent='收起';$('meter').value=j.state==='完成'?100:0;
   $('progress').textContent=j.name+' · '+j.state+(j.verified?' · SHA-256 校验通过':'')+(j.failed?' · '+j.failed:'');
  }
 }finally{
  runningQueue=false;
  if(gen===generation&&!held&&key){if(tasks.length&&tasks.every(terminal))chime();renderTasks();}
 }
}
function enqueue(entries){
 if(!entries.length||!key)return;
 for(const j of entries){resetJob(j);j.paused=held;tasks.push(j);}
 renderTasks();pump();
}
async function upload(files){
 if(!writable){toast('请先打开可写入的目录');return;}
 const mode=policy(),dest=current(),cache=new Map();
 if(mode==='replace'&&!confirm('同名文件将被替换，原文件移至回收站。继续上传？'))return;
 const entries=files.map(file=>{
  const parts=(file.webkitRelativePath||file.name).split('/');if(!file.emptyDir)parts.pop();
  return {file,dest,cache,parts,name:file.name,total:file.size||0,mode};
 });
 hostWindow.enqueue(entries);if(isRight)toast('已加入传输中心');
}
async function download(ids,zip=false){
 const f=items.find(t=>t.id===ids)||current();
 const job={name:zip?'NearBox.zip':f.name,total:zip?-1:f.size,ids,zip};
 if((!zip&&f.size>=268435456)||zip&&secure&&localStorage.saveZip==='yes'){
  if(secure&&window.showSaveFilePicker){
   try{job.handle=await window.showSaveFilePicker({suggestedName:job.name});}
   catch(e){if(e.name==='AbortError')return;fail(e);return;}
  }else if(!zip){
   if(localStorage.nativeLarge!=='yes'){
    hostWindow.enqueue([job]);return;
   }
   nativeDownload(ids);hostWindow.nativeJob(job);return;
  }
 }
 hostWindow.enqueue([job]);if(isRight)toast('已加入传输中心');
}
function nativeJob(j){j.state='浏览器接管';j.native=true;tasks.push(j);renderTasks();}

function extraPreferences(){
 const group=el('div','extra');
 for(const [field,label,def] of [['rememberDir','恢复上次浏览的目录',true],['beep','传输完成时播放提示音',false],['nativeLarge','HTTP 下 256 MB 以上文件交给浏览器下载（不自动校验）',false],['saveZip','HTTPS 下载 ZIP 时先选择保存位置以减少内存占用',false]]){
   const row=el('label'),cb=el('input');cb.type='checkbox';cb.checked=def?localStorage[field]!=='off':localStorage[field]==='yes';
   cb.onchange=()=>{localStorage[field]=cb.checked?'yes':'off';if(field==='beep'&&cb.checked){soundReady();chime();}};
   row.append(cb,document.createTextNode(label));group.append(row);
 }
 group.append(el('small','','空格预览 · 双击空白返回上级 · 拖动表头分隔线调整列宽 · 双窗拖放默认复制，按住 Shift 移动。'));
 return group;
}
function similarPhotos(){return scan('相似图片',photo);}
async function groupPhotos(files,status,serial){
 const canvas=document.createElement('canvas');canvas.width=9;canvas.height=8;
 const ctx=canvas.getContext('2d',{willReadFrequently:true}),groups=[];
 const sample=files.slice(0,1500);
 function similar(a,b){
  if(Math.abs(a.r/b.r-1)>.12||Math.abs(a.c-b.c)>95)return false;
  let diff=0,delta=0;
  for(let i=0;i<64;i++){if(a.h[i]!==b.h[i])diff++;delta+=Math.abs(a.p[i]-b.p[i]);}
  return diff<=7&&delta<64*22;
 }
 for(const [i,f] of sample.entries()){
  if(serial!==scanId)return;
  status.textContent='比对图片缩略图 '+(i+1)+' / '+sample.length;
  try{
   const img=new Image();img.src=viewURL(f,true);await img.decode();
   ctx.clearRect(0,0,9,8);ctx.drawImage(img,0,0,9,8);
   const data=ctx.getImageData(0,0,9,8).data,s={h:[],p:[],c:0,r:img.naturalWidth/img.naturalHeight};
   for(let j=0;j<72;j++){
    const k=j*4,v=(data[k]+2*data[k+1]+data[k+2])/4;
    s.c+=(data[k]-data[k+2])/72;s.p.push(v);
    if(j%9)s.h.push(v>s.p[j-1]);
   }
   const found=groups.find(g=>similar(s,g.s));
   if(found)found.files.push(f);else groups.push({s,files:[f]});
  }catch{}
 }
 files.length=0;let no=0;
 for(const group of groups)if(group.files.length>1){no++;for(const f of group.files){f.group=no;files.push(f);}}
}
if(isRight)document.body.classList.add('secondary');
boot();

