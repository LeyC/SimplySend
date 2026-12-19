'use strict';
let ticket='',scope='',view='',clipboard=null,anchor=-1,visible=[],scanId=0,roots=[],toastTimeout,grid=localStorage.grid==='1',pause=false,working=false;
const selection=new Set(),secure=location.protocol==='https:';
const photo=f=>!f.dir&&/\.(jpe?g|png|gif|bmp|webp|avif)$/i.test(f.name);
const fmt=t=>t?date.format(t):'—';
const navLabel=p=>p.map(d=>d.name).join(' / ');
const idOf=f=>({'X-Id':f.id});
const policy=()=>localStorage.policy||'keep';
const selected=()=>visible.filter(f=>selection.has(f.id));
function toast(msg){
 const t=$('toast');($('panel').open?$('panel'):document.body).append(t);
 clearTimeout(toastTimeout);t.textContent=msg;t.hidden=false;toastTimeout=setTimeout(()=>t.hidden=true,3800);
}
function fail(err){toast(err.message||String(err));}
function button(text,fn,cls=''){
 const b=el('button',cls,text);b.onclick=async e=>{try{await fn(e);}catch(err){fail(err);}};return b;
}
function panel(title,...nodes){
 $('panelTitle').textContent=title;$('panelBody').replaceChildren(...nodes);
 if(!$('panel').open)$('panel').showModal();
}
$('closePanel').onclick=()=>$('panel').close();
$('panel').onclose=()=>{$('panelBody').replaceChildren();};
const paths={
 home:'M3 10l9-7 9 7v10H3z M9 20v-7h6v7',
 image:'M3 4h18v16H3z M3 17l6-6 4 4 3-3 5 5 M16 8h.1',
 bin:'M3 6h18M9 6V3h6v3M5 6l1 15h12l1-15M10 10v7m4-7v7',
 star:'M12 2l3 7 7 1-5 5 1 7-6-4-6 4 1-7-5-5 7-1z',
 folder:'M2 5h8l2 3h10v11H2z',text:'M3 4h18v13H9l-5 4v-4H3zM7 9h10M7 13h6',
 clock:'M3 12a9 9 0 1 0 9-9 9 9 0 0 0-9 9M12 7v5l4 2',
 copy:'M8 8h12v13H8z M4 16H3V3h12v2',sync:'M4 8h16l-4-4 M20 16H4l4 4',
 settings:'M3 7h5m4 0h9M3 17h9m4 0h5 M8 5h4v4H8zM12 15h4v4h-4z',
 file:'M6 3h8l4 4v14H6zM9 12h6M9 16h6',video:'M3 5h13v14H3z M16 10l5-3v10l-5-3'
};
function side(target,title,symbol,fn,active=false){
 const b=button(title,fn,active?'active':'');const ns='http://www.w3.org/2000/svg',svg=document.createElementNS(ns,'svg'),p=document.createElementNS(ns,'path');
 svg.setAttribute('viewBox','0 0 24 24');p.setAttribute('d',paths[symbol]);svg.append(p);b.prepend(svg);b.title=title;$(target).append(b);return b;
}

let shortcuts=null;
const route=()=>path.slice(1).map(e=>e.name);
const same=(a,b)=>JSON.stringify(a)===JSON.stringify(b);
const matches=(a,b)=>a.length>=b.length&&b.every((n,i)=>a[i]===n);
const indexFor=names=>shortcuts.findIndex(q=>same(q.names,names));
const shortcutLabel=names=>names[names.length-1];
function defaults(){
 const links=[];
 for(const [name,title] of Object.entries({DCIM:'相机',Download:'下载',Pictures:'图片',Documents:'文档目录',Music:'音乐',Movies:'影片'})){
  if(roots.some(f=>f.dir&&f.name===name))links.push({names:[name],title});
 }
 return links;
}
function parseLinks(raw){
 if(!raw)return null;
 try{
  const links=JSON.parse(raw);
  if(Array.isArray(links))return links.filter(q=>q&&typeof q.title==='string'&&q.title.trim()&&Array.isArray(q.names)&&q.names.length&&q.names.every(n=>typeof n==='string'&&n.length));
 }catch{}
 return null;
}
function loadLinks(){
 if(shortcuts!==null)return;
 shortcuts=defaults();
 try{
  const old=JSON.parse(localStorage.getItem('stars'+scope)||'[]');
  for(const names of old)if(Array.isArray(names)&&names.length&&names.every(n=>typeof n==='string'&&n)&&indexFor(names)<0)
    shortcuts.push({names,title:shortcutLabel(names)});
 }catch{}
}
function starState(){
 const pinned=indexFor(route())>=0;
 $('star').textContent=pinned?'★':'☆';$('star').title=pinned?'从快捷访问移除':'添加到快捷访问';
}
let saving=false;
async function saveLinks(links){
 if(saving)throw Error('请等待当前修改保存');
 saving=true;
 try{
  await api('/quick',{},JSON.stringify(links));shortcuts=links;
  starState();sidebar();
 }finally{saving=false;}
}
async function pin(names){
 const i=indexFor(names),links=shortcuts.slice();
 if(i<0)links.push({names,title:shortcutLabel(names)});else links.splice(i,1);
 await saveLinks(links);toast(i<0?'已添加到快捷访问':'已移除快捷入口，原文件夹保留');
}
async function follow(q){
 const p=[path[0]];
 for(const n of q.names){
  const d=await api('/list',idOf(p[p.length-1]));
  const found=d.items.find(f=>f.dir&&f.name===n);
  if(!found){manageLinks(q);return;}
  p.push(found);
 }
 await openPath(p);
}
async function pickLink(p=[path[0]],index=-1){
 const d=await api('/list',idOf(p[p.length-1]));
 const list=el('div','dirList'),bar=el('div','controls');
 const filter=el('input');filter.type='search';filter.placeholder='筛选子文件夹';
 const dirs=d.items.filter(f=>f.dir).sort((a,b)=>byName.compare(a.name,b.name));
 function paintPicker(){
  list.replaceChildren();
  for(const f of dirs){
   if(!f.name.toLowerCase().includes(filter.value.toLowerCase()))continue;
   const b=button(f.name,()=>pickLink([...p,f],index));b.prepend(icon('folder'));list.append(b);
  }
  if(!list.childElementCount)list.append(el('p','',dirs.length?'没有匹配项':'没有下一级文件夹，可以选择当前文件夹'));
 }
 filter.oninput=paintPicker;paintPicker();
 bar.append(button('返回管理',()=>manageLinks()));
 if(p.length>1){
  bar.append(button('上一级',()=>pickLink(p.slice(0,-1),index)));
  bar.append(button('选择当前文件夹',async()=>{
   const names=p.slice(1).map(f=>f.name),already=indexFor(names);
   if(already>=0&&already!==index)throw Error('该文件夹已经在快捷访问中');
   const links=shortcuts.slice(),old=links[index];
   const title=old&&old.title!==shortcutLabel(old.names)?old.title:shortcutLabel(names);
   links[index<0?links.length:index]={title,names};await saveLinks(links);manageLinks();
  },'primary'));
 }
 panel(index<0?'选择快捷文件夹':'更换目标文件夹',el('strong','trail',navLabel(p)),bar,filter,list);
}
function manageLinks(missing){
 const list=el('div','binList'),bar=el('div','controls');
 bar.append(button('添加文件夹',()=>pickLink(),'primary'));
 if(path.length>1&&!view&&indexFor(route())<0)bar.append(button('添加当前目录',async()=>{await pin(route());manageLinks();}));
 bar.append(button('恢复默认',async()=>{
  if(!confirm('用当前可用的常用目录替换所有快捷入口？不会删除手机文件。'))return;
  roots=(await api('/list')).items;await saveLinks(defaults());manageLinks();
 }));
 shortcuts.forEach((q,i)=>{
  const row=el('div','line quickLine'),info=el('div','',q.title);
  info.append(el('small','',q.names.join(' / ')));
  if(q===missing)info.append(el('small','bad','路径已失效，请更换目录或移除此入口'));
  row.append(info);
  const commit=async links=>{await saveLinks(links);manageLinks();};
  for(const [label,delta] of [['↑',-1],['↓',1]]){
   const b=button(label,async()=>{
    const links=shortcuts.slice();links.splice(i,1);links.splice(i+delta,0,q);await commit(links);
   });
   b.title=delta===-1?'上移':'下移';b.disabled=i+delta<0||i+delta>=shortcuts.length;row.append(b);
  }
  row.append(button('改名',async()=>{
   const title=prompt('快捷名称（不会修改手机文件夹名）',q.title)?.trim();
   if(!title||title===q.title)return;
   if(title.length>64)throw Error('快捷名称最多 64 个字符');
   const links=shortcuts.slice();links[i]={...q,title};await commit(links);
  }),button('更换目录',()=>pickLink([path[0]],i)),button('移除',()=>commit(shortcuts.filter((_,j)=>j!==i)),'danger'));
  list.append(row);
 });
 if(!shortcuts.length)list.append(el('p','','尚无快捷入口，点击「添加文件夹」选择。'));
 panel('管理快捷访问',el('p','','保存在手机上，同一共享范围的配对电脑共用。改名和移除只影响快捷入口。'),bar,list);
 if(missing)list.querySelector('.bad')?.scrollIntoView({block:'nearest'});
}
$('manageQuick').onclick=()=>manageLinks();
async function relocateLinks(before,after){
 if(!shortcuts.some(q=>matches(q.names,before)))return;
 const shifted=shortcuts.map(q=>{
  if(!matches(q.names,before))return q;
  const names=after.concat(q.names.slice(before.length));
  return {names,title:q.title===shortcutLabel(q.names)?shortcutLabel(names):q.title};
 });
 await saveLinks(shifted.filter((q,i,a)=>a.findIndex(x=>same(x.names,q.names))===i));
}

function sidebar(){
 for(const id of ['places','quick','utilities'])$(id).replaceChildren();
 side('places','手机文件','home',()=>openPath([path[0]]),!view);
 side('places','相册','image',()=>scan('相册',photo),view==='相册');
 side('places','视频','video',()=>scan('视频',f=>!f.dir&&/\.(mp4|mov|webm|mkv|avi|m4v)$/i.test(f.name)),view==='视频');
 side('places','文档','file',()=>scan('文档',f=>!f.dir&&/\.(pdf|txt|md|csv|docx?|pptx?|xlsx?)$/i.test(f.name)),view==='文档');
 for(const q of shortcuts)side('quick',q.title,'folder',()=>follow(q),!view&&same(q.names,route())).title=q.names.join(' / ');
 if(!shortcuts.length)$('quick').append(el('small','hint','打开目录后点 ☆ 添加'));
 side('utilities','文本中转','text',texts);
 side('utilities','备份与同步','sync',backup);
 side('utilities','重复文件','copy',()=>scan('重复文件',f=>!f.dir&&f.size>0,true),view==='重复文件');
 side('utilities','回收站','bin',trashPanel);
 side('utilities','传输记录','clock',historyPanel);
 side('utilities','偏好与连接','settings',preferences);
}
function showDirectory(dir){
 scope=dir.scope;view='';selection.clear();anchor=-1;
 if(path.length===1)roots=items;
 $('title').textContent='手机文件';$('search').placeholder='筛选当前目录';
 $('back').disabled=path.length===1;$('star').hidden=path.length===1;
 loadLinks();starState();
 $('capacity').hidden=!dir.total;
 if(dir.total){$('usage').value=100-100*dir.free/dir.total;$('space').textContent=size(dir.free)+' 可用 / '+size(dir.total);}
 sidebar();
}
$('back').onclick=()=>openPath(path.slice(0,Math.max(1,path.length-1)));
$('star').onclick=()=>pin(route()).catch(fail);
function viewURL(f,thumb=false){return (thumb?'/thumb/':'/view/')+ticket+'/'+f.id;}
function openItem(f){
 if(f.dir)return openPath([...(f.parents||path),f]);
 preview(f);
}
function preview(f){
 const u=viewURL(f),box=el('div','preview'),bar=el('div','controls');
 let media;
 if(photo(f)){
   media=el('img');media.alt=f.name;media.src=u;
   const photos=visible.filter(photo),i=photos.indexOf(f);
   if(photos.length>1)for(const [label,d] of [['上一张',-1],['下一张',1]])bar.append(button(label,()=>preview(photos[(i+d+photos.length)%photos.length])));
   media.onload=()=>info.textContent=media.naturalWidth+' × '+media.naturalHeight+'  ·  '+size(f.size)+'  ·  '+fmt(f.time);
 }else if(/\.(mp4|mov|webm|ogg|mp3|wav|m4a|flac)$/i.test(f.name)){
   media=el(/\.(mp3|wav|m4a|flac)$/i.test(f.name)?'audio':'video');media.controls=true;media.src=u;
 }else if(/\.(txt|md|csv|log|json|xml|ini|js|java|py|html|css|yaml|yml|srt)$/i.test(f.name)){
   media=el('pre','','读取中…');
   const loadText=target=>fetch(u,{headers:{Range:'bytes=0-1048575'}}).then(r=>r.text()).then(t=>target.textContent=t+(f.size>1048576?'\n… 仅显示前 1 MB':'')).catch(fail);
   loadText(media);
 }else if(/\.pdf$/i.test(f.name)){
   media=el('iframe');media.title=f.name;
   if(f.size<=100*1024*1024){
     fetch(u).then(r=>r.blob()).then(blob=>{
       if(!media.isConnected)return;
       const src=URL.createObjectURL(blob);media.src=src;
       $('panel').addEventListener('close',()=>URL.revokeObjectURL(src),{once:true});
     }).catch(fail);
   }else media=el('p','','PDF 超过 100 MB，请下载后查看');
 }else media=el('p','','这个格式暂不支持在线预览，请下载后查看。');
 media.onerror=()=>toast('预览失败，请下载查看');
 const info=el('small','',size(f.size)+'  ·  '+fmt(f.time));
 bar.append(button('下载',()=>download(f.id),'primary'));
 if(f.parents)bar.append(button('所在目录',()=>{$('panel').close();return openPath(f.parents);}));
 box.append(media);panel(f.name,box,info,bar);
}
function choose(f,i,e){
 if(e.shiftKey&&anchor>=0){for(const x of visible.slice(Math.min(anchor,i),Math.max(anchor,i)+1))selection.add(x.id);}
 else if(selection.has(f.id))selection.delete(f.id);else selection.add(f.id);
 anchor=i;paint();
}
function paint(){
 for(const row of $('rows').querySelectorAll('.row')){
   const on=selection.has(row.dataset.id);row.classList.toggle('chosen',on);row.querySelector('input').checked=on;
 }
 const list=selected(),n=list.length;
 $('all').checked=!!n&&n===visible.length;$('all').indeterminate=!!n&&n<visible.length;
 $('actions').hidden=!n&&!clipboard&&!working;$('actions').replaceChildren();
 if(working){$('actions').append(el('strong','','任务执行中…'));return;}
 if(n){
   $('actions').append(el('strong','','已选 '+n+' 项'),button('下载',batchDownload),button('复制',()=>stash('copy')));
   if(list.every(f=>f.mutable)){
     $('actions').append(button('移动',()=>stash('move')));
     if(n===1)$('actions').append(button('重命名',rename));
     $('actions').append(button('移入回收站',remove,'danger'));
   }
   $('actions').append(button('取消选择',()=>{selection.clear();paint();}));
 }
 if(clipboard)$('actions').append(button('粘贴 '+clipboard.files.length+' 项',paste,'primary'),button('取消粘贴',()=>{clipboard=null;paint();}));
}
function batchDownload(){
 const list=selected();
 if(list.length===1&&!list[0].dir)download(list[0].id);
 else if(list.length)download(list.map(x=>x.id).join(','),true);
}
function stash(op){
 const files=selected();if(!files.length||op==='move'&&files.some(f=>!f.mutable))return;
 clipboard={op,files:files.map(f=>({...f,parents:f.parents||path}))};selection.clear();paint();toast('打开目标目录后点击粘贴');
}
async function edits(files,op,args={}){
 if(working||busy)throw Error('请等待当前任务结束');
 working=true;paint();let done=0;
 try{
  for(const f of files){
   await api('/'+op,{...idOf(f),...args});done++;
   if(f.dir&&(op==='rename'||op==='move')){
    const before=(f.parents||path).slice(1).map(d=>d.name).concat(f.name);
    const after=op==='move'?route().concat(f.name):before.slice(0,-1).concat(decodeURIComponent(args['X-Name']));
    await relocateLinks(before,after);
   }
  }
  toast('已完成 '+done+' 项');
 }catch(e){throw Error('已完成 '+done+'/'+files.length+' 项。'+e.message);}
 finally{working=false;await openPath(path);}
}
async function paste(){
 if(!clipboard)return;if(!writable)throw Error('请选择可写入目录');
 const {files,op}=clipboard;
 if(op==='move'&&!confirm('移动 '+files.length+' 项到「'+current().name+'」？'))return;
 clipboard=null;await edits(files,op,{'X-Target':current().id});
}
async function rename(){
 const list=selected();if(list.length!==1||!list[0].mutable)return;
 const n=prompt('输入新名称',list[0].name)?.trim();
 if(n&&n!==list[0].name)await edits(list,'rename',{'X-Name':encodeURIComponent(n)});
}
async function remove(){
 const list=selected();if(!list.length||list.some(f=>!f.mutable))return;
 if(confirm('将所选 '+list.length+' 项移入手机回收站？可在原位置还原。'))await edits(list,'trash');
}
function moreMenu(f,e){
 e.preventDefault();e.stopPropagation();
 if(!selection.has(f.id)){selection.clear();selection.add(f.id);paint();}
 const m=$('menu');m.replaceChildren(button(f.dir?'打开目录':'预览',()=>openItem(f)));
 if(f.dir){
  const names=(f.parents||path).slice(1).map(d=>d.name).concat(f.name);
  m.append(button(indexFor(names)<0?'添加到快捷访问':'移出快捷访问',()=>pin(names)));
 }
 if(f.parents)m.append(button('所在目录',()=>openPath(f.parents)));
 for(const b of $('actions').querySelectorAll('button'))m.append(button(b.textContent,()=>b.click()));
 m.hidden=false;m.style.left=Math.max(0,Math.min(e.clientX,innerWidth-170))+'px';m.style.top=Math.max(0,Math.min(e.clientY,innerHeight-m.offsetHeight-8))+'px';
}
document.addEventListener('click',()=>$('menu').hidden=true);
document.addEventListener('scroll',()=>$('menu').hidden=true,true);
function draw(){
 const q=$('search').value.trim().toLowerCase(), rows=document.createDocumentFragment();
 visible=items.filter(e=>e.name.toLowerCase().includes(q));
 if(view==='相册')visible.sort((a,b)=>b.time-a.time);
 else if(view!=='重复文件')visible.sort((a,b)=>Number(b.dir)-Number(a.dir)||sign*(sort==='name'?byName.compare(a.name,b.name):a[sort]-b[sort]));
 $('count').textContent=visible.length+' 个项目'+(writable||view?'':' · 请选择目录');
 $('more').hidden=visible.length<=limit;
 const gallery=grid||view==='相册';
 $('layout').textContent=gallery?'列表':'缩略图';$('rows').classList.toggle('grid',gallery);
 if(!visible.length)rows.append(el('div','empty',q||view?'没有找到匹配的项目':'文件夹为空，拖入文件开始传输'));
 let month='',group=0;
 for(const [i,f] of visible.slice(0,limit).entries()){
   if(view==='相册'&&month!==fmt(f.time).slice(0,7)){month=fmt(f.time).slice(0,7);rows.append(el('strong','month',month));}
   if(view==='重复文件'&&group!==f.group){group=f.group;rows.append(el('strong','month','相同内容 · 第 '+group+' 组'));}
   const row=el('div','row'),check=el('input'),name=el('button','name plain');check.type='checkbox';row.dataset.id=f.id;
   check.setAttribute('aria-label','选择 '+f.name);check.onclick=e=>{e.stopPropagation();choose(f,i,e);};
   if(f.dir)name.append(icon('folder'));
   else if(gallery&&photo(f)){
     const img=el('img');img.loading='lazy';img.src=viewURL(f,true);img.alt='';name.append(img);
   }else{
     const ext=(f.name.match(/\.([a-z0-9]{1,6})$/i)||['','FILE'])[1].toUpperCase();
     name.append(el('span','file '+(photo(f)?'pic':/^(PDF|PPTX|ZIP)$/.test(ext)?'doc':''),ext.slice(0,4)));
   }
   const caption=el('span','caption',f.name);name.append(caption);name.title=f.name;
   if(f.parents)caption.append(el('small','',navLabel(f.parents)));
   name.onclick=e=>{e.stopPropagation();if(e.shiftKey||e.ctrlKey||e.metaKey)choose(f,i,e);else openItem(f);};
   row.oncontextmenu=e=>moreMenu(f,e);row.onclick=e=>choose(f,i,e);row.ondblclick=()=>openItem(f);
   const controls=el('div','rowButtons');
   const get=button('',e=>{e.stopPropagation();download(f.id,f.dir);},'plain');get.title='下载 '+f.name;get.append(icon('down'));
   const dots=button('•••',e=>moreMenu(f,e),'plain');dots.title='更多操作';
   controls.append(get,dots);
   row.append(check,name,el('span','bytes',f.dir?'—':size(f.size)),el('span','when',fmt(f.time)),controls);rows.append(row);
 }
 $('rows').replaceChildren(rows);paint();
}
$('all').onchange=()=>{selection.clear();if($('all').checked)for(const f of visible)selection.add(f.id);paint();};
let drag=null;
$('rows').addEventListener('pointerdown',e=>{
 if(e.button!==0||e.pointerType!=='mouse'||e.target.closest('button,input'))return;
 drag={x:e.clientX,y:e.clientY,extra:e.ctrlKey?[...selection]:[]};
});
window.addEventListener('pointermove',e=>{
 if(!drag)return;
 const x=Math.min(e.clientX,drag.x),y=Math.min(e.clientY,drag.y),w=Math.abs(e.clientX-drag.x),h=Math.abs(e.clientY-drag.y);
 if(!drag.started&&w+h<6)return;
 drag.started=true;const r=$('rubber');r.hidden=false;
 Object.assign(r.style,{left:x+'px',top:y+'px',width:w+'px',height:h+'px'});
 selection.clear();drag.extra.forEach(id=>selection.add(id));
 for(const row of $('rows').querySelectorAll('.row')){
  const box=row.getBoundingClientRect();
  if(box.right>=x&&box.left<=x+w&&box.bottom>=y&&box.top<=y+h)selection.add(row.dataset.id);
 }
 paint();
});
function endBox(){
 if(drag?.started){
  const suppress=e=>{e.preventDefault();e.stopImmediatePropagation();};
  document.addEventListener('click',suppress,true);setTimeout(()=>document.removeEventListener('click',suppress,true),0);
 }
 drag=null;$('rubber').hidden=true;
}
window.addEventListener('pointerup',endBox);window.addEventListener('blur',endBox);window.addEventListener('pointercancel',endBox);
$('layout').onclick=()=>{if(view==='相册'){view='照片';grid=false;}else grid=!grid;localStorage.grid=grid?'1':'0';draw();};
$('search').oninput=()=>{selection.clear();anchor=-1;limit=200;draw();};
document.addEventListener('keydown',e=>{
 if($('panel').open&&['ArrowLeft','ArrowRight'].includes(e.key)&&$('panelBody').querySelector('.preview img')&&$('panelBody').querySelectorAll('button').length>1){
  $('panelBody').querySelectorAll('button')[e.key==='ArrowLeft'?0:1]?.click();return;
 }
 if($('files').hidden||document.querySelector('dialog[open]')||e.target.matches('input,textarea,select'))return;
 if(e.key==='Escape'){$('menu').hidden=true;selection.clear();paint();return;}
 const ctrl=e.ctrlKey||e.metaKey;
 const fn=ctrl?({a:()=>{$('all').checked=true;$('all').onchange();},c:()=>stash('copy'),x:()=>stash('move'),v:paste})[e.key.toLowerCase()]:({F2:rename,Delete:remove,Backspace:()=>$('back').click()})[e.key];
 if(fn){e.preventDefault();Promise.resolve(fn()).catch(fail);}
});

async function scan(title,test,dupes=false){
 const serial=++scanId;++request;$('refresh').disabled=false;
 const todo=[[path[0]]],found=[];let visited=0,skip=0,partial=false;
 $('err').replaceChildren();const status=el('span','','正在读取目录…');
 $('err').append(status,button('停止扫描',()=>openPath(path),'plain'));
 try{
  while(todo.length&&serial===scanId){
   const parents=todo.pop(),last=parents[parents.length-1];
   let rows;
   try{rows=(await api('/list',idOf(last))).items;}catch(e){if(!key||!visited)throw e;skip++;continue;}
   if(serial!==scanId)return;
   for(const f of rows){
     if(test(f)){f.parents=parents;found.push(f);}
     if(f.dir&&parents.length<80)todo.push([...parents,f]);
   }
   status.textContent='扫描 '+(++visited)+' 个目录 · 已找到 '+found.length+' 项';
   if(found.length>60000||visited>=10000){partial=true;break;}
  }
  if(serial!==scanId)return;
  if(dupes){
    const sizes=new Map(),hashes=new Map();
    for(const f of found)sizes.set(f.size,1+(sizes.get(f.size)||0));
    const candidates=found.filter(f=>sizes.get(f.size)>1);
    for(const [i,f] of candidates.entries()){
      if(serial!==scanId)return;
      status.textContent='比对内容 '+(i+1)+' / '+candidates.length;
      try{const {hash}=await api('/hash',idOf(f));if(!hashes.has(hash))hashes.set(hash,[]);hashes.get(hash).push(f);}catch{skip++;}
    }
    found.length=0;let group=0;
    for(const files of hashes.values())if(files.length>1){group++;for(const f of files){f.group=group;found.push(f);}}
  }
  if(serial!==scanId)return;
  items=found;view=title;limit=200;selection.clear();anchor=-1;writable=false;updateControls();$('search').value='';
  $('title').textContent=title;$('star').hidden=true;$('back').disabled=false;
  $('crumb').replaceChildren(button('返回 '+current().name,()=>openPath(path)));
  $('err').textContent=(partial?'已达到本次扫描上限，结果可能不完整。':'')+(skip?'有 '+skip+' 项无法读取':'');
  sidebar();draw();
 }catch(e){if(serial===scanId)$('err').textContent=e.message;}
}
$('deep').onclick=()=>{
 const q=($('search').value.trim()||prompt('搜索共享范围内的文件或文件夹','')||'').trim();
 if(q)scan('搜索 · '+q,f=>f.name.toLowerCase().includes(q.toLowerCase()));
};

async function trashPanel(){
 const rows=await api('/bin'),list=el('div','binList'),bar=el('div','controls binControls'),checked=new Set();
 const summary=el('p','','永久删除无法撤销。删除文件夹时，其中的所有文件和子目录也会一并删除。');
 const all=el('input');all.type='checkbox';all.id='binAll';
 const label=el('label','','全选');label.htmlFor='binAll';label.prepend(all);
 const chosen=button('删除所选',()=>purge(rows.filter(f=>checked.has(f.id))),'danger');chosen.disabled=true;
 bar.append(label,chosen,button('清空回收站',()=>purge(rows,true),'permanent'));
 function update(){
  chosen.disabled=checked.size===0;chosen.textContent='删除所选'+(checked.size?' ('+checked.size+')':'');
  all.checked=checked.size===rows.length;all.indeterminate=!!checked.size&&!all.checked;
 }
 all.onchange=()=>{
  checked.clear();if(all.checked)for(const f of rows)checked.add(f.id);
  for(const c of list.querySelectorAll('input'))c.checked=all.checked;update();
 };
 async function purge(files,clear=false){
  if(!files.length||working||busy)throw Error('请等待当前任务结束');
  const dirs=files.filter(f=>f.dir).length;
  const question=clear?'清空本共享范围回收站中的全部 '+files.length+' 项？':
    files.length===1?'永久删除「'+files[0].name+'」？':'永久删除选中的 '+files.length+' 项？';
  if(!confirm(question+(dirs?'\n包含 '+dirs+' 个文件夹，其全部内容将被删除。':'')+'\n此操作无法撤销。'))return;
  const failures=[];let n=0;
  working=true;
  for(const b of $('panelBody').querySelectorAll('button,input'))b.disabled=true;
  try{
   for(const f of files){
    summary.textContent='正在永久删除 '+(++n)+' / '+files.length+' · '+f.name;
    try{await api('/purge',{'X-Item':f.id,'X-Confirm':'permanent'});}
    catch(e){failures.push(f.name);if(!key)break;}
   }
  }finally{working=false;}
  if(!key)return;
  const stillOpen=summary.isConnected&&$('panel').open;
  if(!view)await openPath(path);
  if(stillOpen)await trashPanel();
  toast(failures.length?'未能完全删除 '+failures.length+' 项，请检查权限后重试':'已永久删除 '+files.length+' 项');
 }
 for(const f of rows){
  const r=el('div','line trashLine'),info=el('div','',f.name);
  const check=el('input');check.type='checkbox';check.setAttribute('aria-label','选择 '+f.name);
  check.onchange=()=>{if(check.checked)checked.add(f.id);else checked.delete(f.id);update();};
  info.append(el('small','',fmt(f.time)+(f.dir?' · 文件夹':' · '+size(f.size))),el('small','','原位置 · '+f.parent.replace(/^primary:/,'内部存储 / ')));
  const restore=button('还原',async()=>{await api('/restore',{'X-Item':f.id});await openPath(path);await trashPanel();});
  r.append(check,info,restore,button('彻底删除',()=>purge([f]),'danger'));list.append(r);
 }
 if(!rows.length){summary.textContent='回收站是空的';bar.hidden=true;}
 panel('回收站 · '+rows.length,summary,bar,list);
}

async function historyPanel(){
 const {text}=await api('/history');
 panel('传输记录',el('pre','',text||'暂无记录'),button('清空记录',async()=>{if(confirm('清空手机上的操作记录？')){await api('/history',{'X-Action':'clear'});await historyPanel();}}));
}
async function texts(){
 const data=await api('/notes'),area=el('textarea'),list=el('div','binList'),bar=el('div','controls');
 area.maxLength=16000;area.placeholder='输入或粘贴内容，再到手机的「文本中转」查看';
 for(const t of data){
  const line=el('div','line');
  line.append(el('pre','',t),button('复制',async()=>{
    if(navigator.clipboard)await navigator.clipboard.writeText(t);
    else {area.value=t;area.select();if(!document.execCommand('copy'))throw Error('请按 Ctrl+C 复制选中文字');}
    toast('已复制');
  }));list.append(line);
 }
 bar.append(button('发送到手机',async()=>{if(area.value.trim()){await api('/notes',{},area.value);await texts();}},'primary'),
 button('刷新',texts),button('清空',async()=>{if(confirm('清空本次共享的全部文字？')){await api('/notes',{'X-Action':'clear'});await texts();}}));
 panel('文本中转',el('p','','本次共享的所有配对设备可见，停止共享后清空。'),area,bar,list);
}
function preferences(){
 const theme=el('select'),mode=el('select');
 for(const [s,v] of [['跟随系统','auto'],['浅色','light'],['深色','dark']])theme.add(new Option(s,v));
 for(const [s,v] of [['保留两份','keep'],['跳过同名文件','skip'],['替换并将原文件移入回收站','replace']])mode.add(new Option(s,v));
 theme.value=localStorage.theme||'auto';mode.value=policy();
 theme.onchange=()=>{localStorage.theme=theme.value;document.body.dataset.theme=theme.value;};
 mode.onchange=()=>localStorage.policy=mode.value;
 panel('偏好与连接',el('b','','界面主题'),theme,el('b','','同名上传策略'),mode,
 el('p','',location.origin+' · '+(secure?'HTTPS 加密传输':'HTTP 明文传输')),
 el('p','','连接异常时可换用手机显示的数字地址。若遇到 502，请在代理例外中加入当前 .local 域名。'),
 el('p','','快捷键　Ctrl+A 全选，Ctrl+C / X 复制或移动，Ctrl+V 粘贴，F2 重命名，Delete 移入回收站。'),
 button('在此设备忘记免配对凭据',()=>{localStorage.removeItem('trusted');toast('已清除此浏览器的免配对凭据');}));
}
document.body.dataset.theme=localStorage.theme||'auto';
if(secure){$('remember').hidden=false;$('foot').textContent='HTTPS 加密传输 · 请核对手机证书指纹 · 使用后请停止共享';}
async function connect(){
 const session=await api('/session');ticket=session.ticket;shortcuts=parseLinks(session.quick);
 await openPath([{id:'root'}]);
}
async function pair(h){
 const result=await api('/pair',h);key=result.key;
 if(result.grant)localStorage.trusted=result.grant;
 sessionStorage.key=key;await connect();
}
async function boot(){
 try{
  if(key){try{await connect();return;}catch{reset();}}
  if(secure&&localStorage.trusted)await pair({'X-Trusted':localStorage.trusted});
 }catch{localStorage.removeItem('trusted');reset('请重新输入配对码');}
}

function setPause(value){
 pause=value;$('pause').textContent=pause?'继续':'暂停';
 if(pause&&pending)pending.abort();
}
function cancel(){cancelled=true;setPause(false);pending?.abort();}
function sendBlock(dir,id,blob,offset,progress){
 return new Promise((resolve,reject)=>{
  const x=pending=new XMLHttpRequest();x.open('POST','/chunk');x.responseType='json';x.timeout=120000;
  for(const [k,v] of Object.entries({'X-Key':key,'X-Id':dir,'X-Job':id,'X-Offset':offset}))x.setRequestHeader(k,v);
  x.upload.onprogress=e=>progress(offset+e.loaded);
  x.onload=()=>x.status===200&&x.response?resolve(x.response):reject(Error(x.response?.error||'上传未完成'));
  x.onerror=x.ontimeout=x.onabort=()=>reject(Error('传输中断'));x.send(blob);
 });
}
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
async function transfer(file,dir,progress,mode){
 const id=Array.from(crypto.getRandomValues(new Uint8Array(16)),n=>n.toString(16).padStart(2,'0')).join('');
 const h={'X-Id':dir,'X-Job':id,'X-Name':encodeURIComponent(file.name),'X-Size':file.size,'X-Policy':mode};
 let info,attempt=0;
 try{
  while(!cancelled){
   if(pause){await sleep(240);continue;}
   try{
    if(!info)info=await api('/begin',h);
    if(info.done)return info;
    if(pause||cancelled)continue;
    const offset=info.offset;
    info=await sendBlock(dir,id,file.slice(offset,offset+4194304),offset,progress);
    pending=null;attempt=0;
    if(info.done)return info;
   }catch(e){
    info=null;pending=null;
    if(cancelled||pause)continue;
    if(!key)throw e;
    if(++attempt>3){
      if(!e.message.includes('传输中断')&&!e.message.includes('无法连接手机'))throw e;
      setPause(true);attempt=0;
      $('progress').textContent='连接中断 · 恢复网络后点继续，请勿关闭页面';
      continue;
    }
    $('progress').textContent='等待重试 '+attempt+'/3 · '+file.name;
    await sleep(800*attempt);
   }
  }
  throw Error('已取消');
 }finally{
  pending=null;
  if(!info?.done)try{await api('/abort',{'X-Id':dir,'X-Job':id});}catch{}
 }
}
async function ensure(dir,names,cache){
 for(const name of names){
  const k=dir+'\n'+name;
  if(!cache.has(k)){
   const list=await api('/list',{'X-Id':dir});
   const found=list.items.find(f=>f.name===name);
   if(found&&!found.dir)throw Error('目标文件名与目录重名');
   const target=found||await api('/mkdir',{'X-Id':dir,'X-Name':encodeURIComponent(name)});
   cache.set(k,target.id);
  }
  dir=cache.get(k);
 }
 return dir;
}
async function upload(files){
 if(!files.length||busy||working||!key)return;
 if(!writable){toast('请先打开可写入的目录');return;}
 const mode=policy();
 if(mode==='replace'&&!confirm('同名文件将被替换，原文件移至回收站。继续上传？'))return;
 const dir=current(),cache=new Map(),total=files.reduce((s,f)=>s+(f.size||0),0);
 let done=0,ok=0,skipped=0;
 busy=true;cancelled=false;setPause(false);updateControls();
 $('pause').hidden=false;$('queue').hidden=false;$('cancel').textContent='取消上传';$('report').replaceChildren();
 for(const [i,f] of files.entries()){
  if(cancelled)break;
  const parts=(f.webkitRelativePath||f.name).split('/');if(!f.emptyDir)parts.pop();
  let start=performance.now();
  const progress=n=>{
   const speed=n*1000/Math.max(1,performance.now()-start);
   const percent=total?Math.floor((done+n)*100/total):0;
   $('meter').value=percent;
   $('progress').textContent=(i+1)+'/'+files.length+' · '+f.name+' · '+percent+'% · '+size(done+n)+' / '+size(total)+(speed?' · '+size(speed)+'/s · 剩余约 '+Math.ceil(Math.max(0,total-done-n)/speed)+' 秒':'');
  };
  progress(0);
  try{
   const target=await ensure(dir.id,parts,cache);
   if(!f.emptyDir){
    const r=await transfer(f,target,progress,mode);
    if(r.skipped){skipped++;$('report').append(el('div','','已跳过 '+f.name));}
    else if(r.name!==f.name)$('report').append(el('div','',f.name+' → '+r.name));
   }
   ok++;
  }catch(e){$('report').append(el('div','bad',f.name+' · '+e.message));}
  done+=f.size||0;
 }
 busy=false;updateControls();$('pause').hidden=true;
 $('progress').textContent=(cancelled?'已取消':'传输结束')+' · '+dir.name+' · 完成 '+ok+'/'+files.length+' · 跳过 '+skipped;
 $('cancel').textContent='收起';if(!cancelled)$('meter').value=100;
 if(key&&current().id===dir.id&&!view){$('search').value='';await openPath(path);}
}
$('pause').onclick=()=>setPause(!pause);
$('cancel').onclick=()=>{if(busy)cancel();else $('queue').hidden=true;};
$('upload').onclick=$('drop').onclick=()=>$('pick').click();
$('uploadDir').onclick=()=>$('dirPick').click();
for(const id of ['pick','dirPick'])$(id).onchange=e=>{upload([...e.target.files]).catch(fail);e.target.value='';};
async function extract(entry,base,files){
 if(entry.isFile){
  const f=await new Promise((a,b)=>entry.file(a,b));
  Object.defineProperty(f,'webkitRelativePath',{value:base+f.name});files.push(f);
 }else if(entry.isDirectory){
  const rd=entry.createReader();let n=0;
  while(true){
   const chunk=await new Promise((a,b)=>rd.readEntries(a,b));if(!chunk.length)break;
   n+=chunk.length;for(const item of chunk)await extract(item,base+entry.name+'/',files);
  }
  if(!n)files.push({name:entry.name,webkitRelativePath:base+entry.name,emptyDir:true,size:0});
 }
}
window.ondragover=e=>{e.preventDefault();if(key&&!busy&&writable)document.body.classList.add('drag');};
window.ondragleave=e=>{if(!e.relatedTarget)document.body.classList.remove('drag');};
window.ondrop=async e=>{
 e.preventDefault();document.body.classList.remove('drag');
 try{
  const roots=[...e.dataTransfer.items].map(i=>i.webkitGetAsEntry?.()).filter(Boolean),files=[];
  if(roots.some(d=>d.isDirectory)){for(const item of roots)await extract(item,'',files);}
  else files.push(...e.dataTransfer.files);
  await upload(files);
 }catch{toast('无法读取拖入内容，请使用上传按钮');}
};
window.onbeforeunload=e=>{if(busy||working){e.preventDefault();e.returnValue=true;}};

async function signature(file){
 const parts=new Uint8Array(Math.ceil(file.size/4194304)*32);
 for(let offset=0;offset<file.size;offset+=4194304){
  parts.set(new Uint8Array(await crypto.subtle.digest('SHA-256',await file.slice(offset,offset+4194304).arrayBuffer())),offset/4194304*32);
 }
 return btoa(String.fromCharCode(...new Uint8Array(await crypto.subtle.digest('SHA-256',parts))));
}
function backup(){
 if(view||!writable||path.length<2){toast('先打开一个具体的可写文件夹，再选择备份与同步');return;}
 const start=path.slice();
 const msg=el('p','','手机目录：'+navLabel(path)+'。请选择专用的电脑文件夹。不会同步删除操作。');
 const options=el('div','controls');
 const backupZip=button('下载当前目录 ZIP',()=>download(current().id,true));
 if(secure&&window.showDirectoryPicker&&crypto.subtle){
  for(const [title,two] of [['增量备份到电脑',false],['双向同步',true]])options.append(button(title,async()=>{
    if(working||busy)throw Error('已有任务运行中');
    let target;
    try{target=await window.showDirectoryPicker({mode:'readwrite'});}catch{return;}
    if(!confirm(title+'：手机「'+navLabel(start)+'」与电脑「'+target.name+'」。'+
       (two?'双方缺少的文件将补齐。首次同名不同内容及双方同时修改的文件会跳过。':'同名有变化时，电脑旧版将保存在同目录。')+'确认开始？'))return;
    await runSync(start,target,two);
  },two?'':'primary'));
 }else options.append(el('p','','增量备份和双向同步需要 HTTPS 及支持目录读写的电脑浏览器。请在手机共享设置启用 HTTPS，核对指纹后使用 Chrome。'));
 options.append(backupZip);
 panel('备份与同步',msg,el('p','','按内容比对，保留已替换的旧版。请勿选择电脑的磁盘根目录或有无关文件的目录。仅支持手动启动。'),options);
}
async function runSync(start,target,two){
 working=true;cancelled=false;pause=false;paint();
 const prefix='sync:'+JSON.stringify([scope,start.slice(1).map(e=>e.name),target.name])+':';
 const status=el('strong'),errors=el('pre'),stop=button('停止任务',()=>{cancelled=true;});
 panel(two?'双向同步':'增量备份',status,errors,stop);
 let down=0,up=0,skip=0,failed=0;
 async function visit(remote,local,rel){
  if(cancelled)return;
  const folder=await api('/list',idOf(remote));
  const phone=new Map(folder.items.map(f=>[f.name,f])),pc=new Map();
  for await(const [name,handle] of local.entries())if(!name.startsWith('NB-Previous-'))pc.set(name,handle);
  const names=[...new Set([...phone.keys(),...(two?[...pc.keys()]:[])])];
  for(const name of names){
   if(cancelled)return;
   const pathName=rel+name;
   status.textContent='已下载 '+down+' · 已上传 '+up+' · 正在比对 '+pathName;
   try{
    const r=phone.get(name),l=pc.get(name);
    if(r&&l&&r.dir!==(l.kind==='directory'))throw Error('目录和文件重名');
    if(r?.dir||l?.kind==='directory'){
     const d=r||await api('/mkdir',{...idOf(remote),'X-Name':encodeURIComponent(name)});
     await visit(d,l||await local.getDirectoryHandle(name,{create:true}),pathName+'/');continue;
    }
    const mark=prefix+pathName,base=localStorage.getItem(mark);
    const file=l?await l.getFile():null;
    const a=r?(await api('/signature',idOf(r))).hash:null,b=file?await signature(file):null;
    if(cancelled)return;
    if(a===b){skip++;localStorage.setItem(mark,a);continue;}
    if(two&&a&&b&&a!==base&&b!==base)throw Error('同名内容冲突，保留两边原件');
    if(!r||(two&&b&&a===base)){
      const result=await transfer(file,remote.id,()=>{},r?'replace':'skip');
      if(result.skipped||result.name!==name)throw Error('目标已变化');
      up++;localStorage.setItem(mark,b);
    }else{
      if(l){
        const prev=await local.getFileHandle('NB-Previous-'+Date.now()+'-'+name,{create:true});
        await file.stream().pipeTo(await prev.createWritable());
      }else{
        try{await local.getFileHandle(name);throw Error('目标存在大小写冲突');}catch(e){if(e.name!=='NotFoundError')throw e;}
      }
      const res=await fetch(viewURL(r));if(!res.ok)throw Error('无法读取手机文件');
      const dest=l||await local.getFileHandle(name,{create:true});
      await res.body.pipeTo(await dest.createWritable());
      if(await signature(await dest.getFile())!==a)throw Error('文件校验失败，请重新备份');
      down++;localStorage.setItem(mark,a);
    }
   }catch(e){failed++;errors.textContent+=pathName+' · '+e.message+'\n';}
  }
 }
 try{await visit(start[start.length-1],target,'');}
 catch(e){errors.textContent+=e.message;failed++;}
 finally{
  working=false;stop.remove();status.textContent=(cancelled?'已停止':'已结束')+' · 下载 '+down+' · 上传 '+up+' · 相同 '+skip+' · 冲突或失败 '+failed;
  toast(status.textContent);await openPath(start);
 }
}
boot();
const night=matchMedia('(prefers-color-scheme:dark)');
function themeChanged(){document.body.classList.toggle('night',document.body.dataset.theme==='auto'&&night.matches);}
themeChanged();night.onchange=themeChanged;
new MutationObserver(themeChanged).observe(document.body,{attributes:true,attributeFilter:['data-theme']});

