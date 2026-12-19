'use strict';
let ticket='',scope='',view='',clipboard=null,anchor=-1,visible=[],scanId=0,roots=[],toastTimeout,grid=localStorage.grid==='1',pause=false,working=false;
const selection=new Set(),secure=location.protocol==='https:';
const photo=f=>!f.dir&&/\.(jpe?g|png|gif|bmp|webp|avif)$/i.test(f.name);
const monthFormatter=new Intl.DateTimeFormat(uiText.locale,{year:'numeric',month:'long'});
const albumMonth=t=>t?monthFormatter.format(t):'—';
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
const presetNames={DCIM:'相机',Download:'下载',Pictures:'图片',Documents:'文档目录',Music:'音乐',Movies:'影片'};
function quickName(q){
 const title=q.names.length===1?presetNames[q.names[0]]:null;
 return !q.custom&&typeof title==='string'&&q.title===title?uiText(title):q.title;
}
const route=()=>path.slice(1).map(e=>e.name);
const same=(a,b)=>JSON.stringify(a)===JSON.stringify(b);
const matches=(a,b)=>a.length>=b.length&&b.every((n,i)=>a[i]===n);
const indexFor=names=>shortcuts.findIndex(q=>same(q.names,names));
const shortcutLabel=names=>names[names.length-1];
function defaults(){
 const links=[];
 for(const [name,title] of Object.entries(presetNames)){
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
 $('star').textContent=pinned?'★':'☆';$('star').title=pinned?uiText('从快捷访问移除'):uiText('添加到快捷访问');
}
let saving=false;
async function saveLinks(links){
 if(saving)throw Error(uiText('请等待当前修改保存'));
 saving=true;
 try{
  await api('/quick',{},JSON.stringify(links));shortcuts=links;
  starState();sidebar();
 }finally{saving=false;}
}
async function pin(names){
 const i=indexFor(names),links=shortcuts.slice();
 if(i<0)links.push({names,title:shortcutLabel(names)});else links.splice(i,1);
 await saveLinks(links);toast(i<0?uiText('已添加到快捷访问'):uiText('已移除快捷入口，原文件夹保留'));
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
 const loading=el('p','',uiText('正在打开目录…'));panel(uiText('快捷访问'),loading);
 const d=await api('/list',idOf(p[p.length-1]));
 if(!loading.isConnected||!$('panel').open)return;
 const list=el('div','dirList'),bar=el('div','controls');
 const filter=el('input');filter.type='search';filter.placeholder=uiText('筛选子文件夹');
 const dirs=d.items.filter(f=>f.dir).sort((a,b)=>byName.compare(a.name,b.name));
 function paintPicker(){
  list.replaceChildren();
  for(const f of dirs){
   if(!f.name.toLowerCase().includes(filter.value.toLowerCase()))continue;
   const b=button(f.name,()=>pickLink([...p,f],index));b.prepend(icon('folder'));list.append(b);
  }
  if(!list.childElementCount)list.append(el('p','',dirs.length?uiText('没有匹配项'):uiText('没有下一级文件夹，可以选择当前文件夹')));
 }
 filter.oninput=paintPicker;paintPicker();
 bar.append(button(uiText('返回管理'),()=>manageLinks()));
 if(p.length>1){
  bar.append(button(uiText('上一级'),()=>pickLink(p.slice(0,-1),index)));
  bar.append(button(uiText('选择当前文件夹'),async()=>{
   const names=p.slice(1).map(f=>f.name),already=indexFor(names);
   if(already>=0&&already!==index)throw Error(uiText('该文件夹已经在快捷访问中'));
   const links=shortcuts.slice(),old=links[index];
   const title=old&&old.title!==shortcutLabel(old.names)?old.title:shortcutLabel(names);
   links[index<0?links.length:index]={title,names};await saveLinks(links);manageLinks();
  },'primary'));
 }
 panel(index<0?uiText('选择快捷文件夹'):uiText('更换目标文件夹'),el('strong','trail',navLabel(p)),bar,filter,list);
}
function manageLinks(missing){
 const list=el('div','binList'),bar=el('div','controls');
 bar.append(button(uiText('添加文件夹'),()=>pickLink(),'primary'));
 if(path.length>1&&!view&&indexFor(route())<0)bar.append(button(uiText('添加当前目录'),async()=>{await pin(route());manageLinks();}));
 bar.append(button(uiText('恢复默认'),async()=>{
  if(!confirm(uiText('用当前可用的常用目录替换所有快捷入口？不会删除手机文件。')))return;
  roots=(await api('/list')).items;await saveLinks(defaults());manageLinks();
 }));
 shortcuts.forEach((q,i)=>{
  const row=el('div','line quickLine'),info=el('div','',quickName(q));
  info.append(el('small','',q.names.join(' / ')));
  if(q===missing)info.append(el('small','bad',uiText('路径已失效，请更换目录或移除此入口')));
  row.append(info);
  const commit=async links=>{await saveLinks(links);manageLinks();};
  for(const [label,delta] of [['↑',-1],['↓',1]]){
   const b=button(label,async()=>{
    const links=shortcuts.slice();links.splice(i,1);links.splice(i+delta,0,q);await commit(links);
   });
   b.title=delta===-1?uiText('上移'):uiText('下移');b.disabled=i+delta<0||i+delta>=shortcuts.length;row.append(b);
  }
  row.append(button(uiText('改名'),async()=>{
   const title=prompt(uiText('快捷名称（不会修改手机文件夹名）'),quickName(q))?.trim();
   if(!title||title===quickName(q))return;
   if(title.length>64)throw Error(uiText('快捷名称最多 64 个字符'));
   const links=shortcuts.slice();links[i]={...q,title,custom:true};await commit(links);
  }),button(uiText('更换目录'),()=>pickLink([path[0]],i)),button(uiText('移除'),()=>commit(shortcuts.filter((_,j)=>j!==i)),'danger'));
  list.append(row);
 });
 if(!shortcuts.length)list.append(el('p','',uiText('尚无快捷入口，点击「添加文件夹」选择。')));
 panel(uiText('管理快捷访问'),el('p','',uiText('保存在手机上，同一共享范围的配对电脑共用。改名和移除只影响快捷入口。')),bar,list);
 if(missing)list.querySelector('.bad')?.scrollIntoView({block:'nearest'});
}
$('manageQuick').onclick=()=>manageLinks();
async function relocateLinks(before,after){
 if(!shortcuts.some(q=>matches(q.names,before)))return;
 const shifted=shortcuts.map(q=>{
  if(!matches(q.names,before))return q;
  const names=after.concat(q.names.slice(before.length));
  return {names,custom:q.custom,title:q.title===shortcutLabel(q.names)?shortcutLabel(names):q.title};
 });
 await saveLinks(shifted.filter((q,i,a)=>a.findIndex(x=>same(x.names,q.names))===i));
}

function sidebar(){
 for(const id of ['places','quick','utilities'])$(id).replaceChildren();
 side('places',uiText('手机文件'),'home',()=>openPath([path[0]]),!view);
 side('places',uiText('最近与收藏'),'clock',()=>library());
 side('places',uiText('空间分析'),'stats',()=>analyze([path[0]]));
 side('places',uiText('相册'),'image',()=>scan(uiText('相册'),photo),view===uiText('相册'));
 side('places',uiText('视频'),'video',()=>scan(uiText('视频'),f=>!f.dir&&/\.(mp4|mov|webm|mkv|avi|m4v)$/i.test(f.name)),view===uiText('视频'));
 side('places',uiText('文档'),'file',()=>scan(uiText('文档'),f=>!f.dir&&/\.(pdf|txt|md|csv|docx?|pptx?|xlsx?)$/i.test(f.name)),view===uiText('文档'));
 for(const q of shortcuts)side('quick',quickName(q),'folder',()=>follow(q),!view&&same(q.names,route())).title=q.names.join(' / ');
 if(!shortcuts.length)$('quick').append(el('small','hint',uiText('打开目录后点 ☆ 添加')));
 side('utilities',uiText('文本中转'),'text',texts);
 if(!info?.readonly)side('utilities',uiText('备份与同步'),'sync',backup);
 side('utilities',uiText('重复文件'),'copy',()=>scan(uiText('重复文件'),f=>!f.dir&&f.size>0,true),view===uiText('重复文件'));
 side('utilities',uiText('相似图片'),'image',similarPhotos);
 if(!info?.readonly)side('utilities',uiText('回收站'),'bin',trashPanel);
 side('utilities',uiText('传输记录'),'clock',historyPanel);
 side('utilities',uiText('偏好与连接'),'settings',preferences);
}
function showDirectory(dir){
 scope=dir.scope;view='';selection.clear();anchor=-1;
 if(path.length===1)roots=items;
 $('title').textContent=uiText('手机文件');$('search').placeholder=uiText('筛选当前目录');
 $('back').disabled=path.length===1;$('star').hidden=path.length===1;
 loadLinks();starState();
 $('capacity').hidden=!dir.total;
 if(dir.total){$('usage').value=100-100*dir.free/dir.total;$('space').textContent=size(dir.free)+uiText(' 可用 / ')+size(dir.total);}
 sidebar();
}
$('back').onclick=()=>openPath(path.slice(0,Math.max(1,path.length-1)));
$('star').onclick=()=>pin(route()).catch(fail);
function viewURL(f,thumb=false){return (thumb?'/thumb/':'/view/')+ticket+'/'+f.id;}
function openItem(f){
 if(f.dir)return openPath([...(f.parents||path),f]);
 if(archiveFile(f))return archiveDialog([f],"list");
 preview(f);
}
function preview(f){
 const u=viewURL(f),box=el('div','preview'),bar=el('div','controls');
 let media;
 if(photo(f)){
   media=el('img');media.alt=f.name;media.src=u;
   const photos=visible.filter(photo),i=photos.indexOf(f);
   if(photos.length>1)for(const [label,d] of [[uiText('上一张'),-1],[uiText('下一张'),1]])bar.append(button(label,()=>preview(photos[(i+d+photos.length)%photos.length])));
   media.onload=()=>info.textContent=media.naturalWidth+' × '+media.naturalHeight+'  ·  '+size(f.size)+'  ·  '+fmt(f.time);
 }else if(/\.(mp4|mov|webm|ogg|mp3|wav|m4a|flac)$/i.test(f.name)){
   media=el(/\.(mp3|wav|m4a|flac)$/i.test(f.name)?'audio':'video');media.controls=true;media.src=u;
 }else if(/\.(txt|md|csv|log|json|xml|ini|js|java|py|html|css|yaml|yml|srt)$/i.test(f.name)){
   media=el('pre','',uiText('读取中…'));
   const loadText=target=>fetch(u,{headers:{Range:'bytes=0-1048575'}}).then(r=>r.text()).then(t=>target.textContent=t+(f.size>1048576?uiText('\n… 仅显示前 1 MB'):'')).catch(fail);
   loadText(media);
 }else if(/\.pdf$/i.test(f.name)){
   media=el('iframe');media.title=f.name;
   if(f.size<=100*1024*1024){
     fetch(u).then(r=>r.blob()).then(blob=>{
       if(!media.isConnected)return;
       const src=URL.createObjectURL(blob);media.src=src;
       $('panel').addEventListener('close',()=>URL.revokeObjectURL(src),{once:true});
     }).catch(fail);
   }else media=el('p','',uiText('PDF 超过 100 MB，请下载后查看'));
 }else media=el('p','',uiText('这个格式暂不支持在线预览，请下载后查看。'));
 media.onerror=()=>toast(uiText('预览失败，请下载查看'));
 const info=el('small','',size(f.size)+'  ·  '+fmt(f.time));
 bar.append(button(uiText('下载'),()=>download(f.id),'primary'));
 if(f.parents)bar.append(button(uiText('所在目录'),()=>{$('panel').close();return openPath(f.parents);}));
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
 if(working){$('actions').append(el('strong','',uiText('任务执行中…')));return;}
 if(n){
   listExtras(list);
   if(n===1)$('actions').append(button(uiText('属性'),()=>properties(list[0])));
   if(isDual()&&!info?.readonly)$('actions').append(button(isRight?uiText('复制到左侧'):uiText('复制到右侧'),()=>toOther('copy')),button(isRight?uiText('移动到左侧'):uiText('移动到右侧'),()=>toOther('move')));
   $('actions').append(el('strong','',uiText('已选 ')+uiText.count(n,' 项')),button(uiText('下载'),batchDownload),...(info?.readonly?[]:[button(uiText('复制'),()=>stash('copy'))]));
   if(list.every(f=>f.mutable)){
     $('actions').append(button(uiText('移动'),()=>stash('move')));
     if(n===1)$('actions').append(button(uiText('重命名'),rename));
     $('actions').append(button(uiText('移入回收站'),remove,'danger'));
   }
   $('actions').append(button(uiText('取消选择'),()=>{selection.clear();paint();}));
 }
 if(clipboard)$('actions').append(button(uiText('粘贴 ')+uiText.count(clipboard.files.length,' 项'),paste,'primary'),button(uiText('取消粘贴'),()=>{clipboard=null;paint();}));
}
function batchDownload(){
 const list=selected();
 if(list.length===1&&!list[0].dir)download(list[0].id);
 else if(list.length)download(list.map(x=>x.id).join(','),true);
}
function stash(op){
 if(info?.readonly)return;
 const files=selected();if(!files.length||op==='move'&&files.some(f=>!f.mutable))return;
 clipboard={op,files:files.map(f=>({...f,parents:f.parents||path}))};selection.clear();paint();toast(uiText('打开目标目录后点击粘贴'));
}
async function edits(files,op,args={}){
 if(working||busy)throw Error(uiText('请等待当前任务结束'));
 folderSizes.clear();
 beginUndo(op);working=true;paint();let done=0;
 try{
  for(const f of files){
   const result=await api('/'+op,{...idOf(f),...args});done++;
   const action={token:result.undo};if(result.undo)undoBatch.push(action);
   if(f.dir&&(op==='rename'||op==='move')){
    const before=(f.parents||path).slice(1).map(d=>d.name).concat(f.name);
    const after=op==='move'?route().concat(f.name):before.slice(0,-1).concat(decodeURIComponent(args['X-Name']));
    Object.assign(action,{before,after});await relocateLinks(before,after);
   }
  }
  toast(uiText('已完成 ')+uiText.count(done,' 项'));
 }catch(e){throw Error(uiText('已完成 ')+done+'/'+uiText.count(files.length,' 项。')+e.message);}
 finally{working=false;await openPath(path);}
}
async function paste(){
 if(!clipboard)return;if(!writable)throw Error(uiText('请选择可写入目录'));
 const {files,op}=clipboard;
 if(op==='move'&&!confirm(uiText('移动 ')+uiText.count(files.length,' 项到「')+current().name+uiText('」？')))return;
 clipboard=null;await edits(files,op,{'X-Target':current().id});
}
async function rename(){
 const list=selected();if(list.length!==1||!list[0].mutable)return;
 const n=prompt(uiText('输入新名称'),list[0].name)?.trim();
 if(n&&n!==list[0].name)await edits(list,'rename',{'X-Name':encodeURIComponent(n)});
}
async function remove(){
 const list=selected();if(!list.length||list.some(f=>!f.mutable))return;
 if(confirm(uiText('将所选 ')+uiText.count(list.length,' 项移入手机回收站？可在原位置还原。')))await edits(list,'trash');
}
function moreMenu(f,e){
 e.preventDefault();e.stopPropagation();
 if(!selection.has(f.id)){selection.clear();selection.add(f.id);paint();}
 const m=$('menu');m.replaceChildren(button(f.dir?uiText('打开目录'):uiText('预览'),()=>openItem(f)));
 fileMenu(m,f);
 if(f.dir)m.append(button(uiText('统计大小'),()=>analyze([...(f.parents||path),f])));
 if(f.dir&&!info?.readonly){
  const names=(f.parents||path).slice(1).map(d=>d.name).concat(f.name);
  m.append(button(indexFor(names)<0?uiText('添加到快捷访问'):uiText('移出快捷访问'),()=>pin(names)));
 }
 if(f.parents)m.append(button(uiText('所在目录'),()=>openPath(f.parents)));
 for(const b of $('actions').querySelectorAll('button'))m.append(button(b.textContent,()=>b.click()));
 m.hidden=false;m.style.left=Math.max(0,Math.min(e.clientX,innerWidth-170))+'px';m.style.top=Math.max(0,Math.min(e.clientY,innerHeight-m.offsetHeight-8))+'px';
}
document.addEventListener('click',()=>$('menu').hidden=true);
document.addEventListener('scroll',()=>$('menu').hidden=true,true);
function draw(){
 const q=$('search').value.trim().toLowerCase(), rows=document.createDocumentFragment();
 for(const f of items)if(f.dir)f.size=folderSizes.get(f.id)??-1;
 visible=items.filter(e=>(localStorage.hidden==='yes'||!e.name.startsWith('.'))&&e.name.toLowerCase().includes(q));
 if(view===uiText('相册'))visible.sort((a,b)=>b.time-a.time);
 else if(view!==uiText('重复文件')&&view!==uiText('相似图片'))visible.sort((a,b)=>Number(b.dir)-Number(a.dir)||sign*(sort==='name'?byName.compare(a.name,b.name):a[sort]-b[sort]));
 $('count').textContent=uiText.count(visible.length,' 个项目')+(writable||view?'':uiText(' · 请选择目录'));
 $('more').hidden=visible.length<=limit;
 const gallery=grid||view===uiText('相册')||view===uiText('相似图片');
 if(view===uiText('重复文件'))$('count').textContent+=uiText(' · 副本占用 ')+size(visible.reduce((sum,f,i)=>sum+(i&&visible[i-1].group===f.group?f.size:0),0));
 $('thumbSize').hidden=!gallery;$('calc').hidden=!!view;
 $('layout').textContent=gallery?uiText('列表'):uiText('缩略图');$('rows').classList.toggle('grid',gallery);
 if(!visible.length)rows.append(el('div','empty',q||view?uiText('没有找到匹配的项目'):uiText('文件夹为空，拖入文件开始传输')));
 let month='',group=0;
 for(const [i,f] of visible.slice(0,limit).entries()){
   if(view===uiText('相册')&&month!==albumMonth(f.time)){month=albumMonth(f.time);rows.append(el('strong','month',month));}
   if(view===uiText('重复文件')&&group!==f.group){group=f.group;rows.append(el('strong','month',uiText('相同内容 · 第 ')+group+uiText(' 组')));}
   if(view===uiText('相似图片')&&group!==f.group){group=f.group;rows.append(el('strong','month',uiText('疑似相似 · 第 ')+group+uiText(' 组，操作前请核对')));}
   const row=el('div','row'),check=el('input'),name=el('button','name plain');check.type='checkbox';row.dataset.id=f.id;
   check.setAttribute('aria-label',uiText('选择 ')+f.name);check.onclick=e=>{e.stopPropagation();choose(f,i,e);};
   if(f.dir)decorate(f,name);
   else if(gallery&&photo(f)){
     const img=el('img');img.loading='lazy';img.src=viewURL(f,true);img.alt='';name.append(img);
   }else{
     const ext=(f.name.match(/\.([a-z0-9]{1,6})$/i)||['','FILE'])[1].toUpperCase();
     name.append(el('span','file '+(photo(f)?'pic':/^(PDF|PPTX|ZIP)$/.test(ext)?'doc':''),ext.slice(0,4)));
   }
   const caption=el('span','caption',f.name);name.append(caption);name.title=f.name;
   if(f.parents)caption.append(el('small','',navLabel(f.parents)));
   name.onclick=e=>{e.stopPropagation();if(e.shiftKey||e.ctrlKey||e.metaKey)choose(f,i,e);else openItem(f);};
   if(f.dir)name.onmousedown=e=>{if(e.button===1){e.preventDefault();e.stopPropagation();newTab(metaPath(f)).catch(fail);}};
   row.oncontextmenu=e=>moreMenu(f,e);row.onclick=e=>choose(f,i,e);row.ondblclick=()=>openItem(f);
   const controls=el('div','rowButtons');
   const get=button('',e=>{e.stopPropagation();download(f.id,f.dir);},'plain');get.title=uiText('下载 ')+f.name;get.append(icon('down'));
   const dots=button('•••',e=>moreMenu(f,e),'plain');dots.title=uiText('更多操作');
   controls.append(get,dots);
   const amount=el(f.dir?'button':'span',f.dir?'bytes plain':'bytes',f.dir&&f.size<0?uiText('计算'):size(f.size));
   if(f.dir)amount.onclick=e=>{e.stopPropagation();analyze([...(f.parents||path),f]).catch(fail);};
   enableDrag(name,f);
   row.append(check,name,amount,el('span','when',fmt(f.time)),controls);rows.append(row);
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
$('layout').onclick=()=>{if(view===uiText('相册')){view=uiText('照片');grid=false;}else grid=!grid;localStorage.grid=grid?'1':'0';draw();};
$('search').oninput=()=>{selection.clear();anchor=-1;limit=200;draw();};
document.addEventListener('keydown',e=>{
 if($('panel').open&&['ArrowLeft','ArrowRight'].includes(e.key)&&$('panelBody').querySelector('.preview img')&&$('panelBody').querySelectorAll('button').length>1){
  $('panelBody').querySelectorAll('button')[e.key==='ArrowLeft'?0:1]?.click();return;
 }
 if($('files').hidden||document.querySelector('dialog[open]')||e.target.matches('input:not([type=checkbox]),textarea,select'))return;
 if(e.key==='Escape'){$('menu').hidden=true;selection.clear();paint();return;}
 const ctrl=e.ctrlKey||e.metaKey;
 const fn=ctrl?({a:()=>{$('all').checked=true;$('all').onchange();},c:()=>stash('copy'),x:()=>stash('move'),v:paste})[e.key.toLowerCase()]:({F2:rename,Delete:remove,Backspace:()=>$('back').click()})[e.key];
 if(fn){e.preventDefault();Promise.resolve(fn()).catch(fail);}
});

async function scan(title,test,dupes=false){
 const serial=++scanId;++request;$('refresh').disabled=false;
 const todo=[[path[0]]],found=[];let visited=0,skip=0,partial=false;
 $('err').replaceChildren();const status=el('span','',uiText('正在读取目录…'));
 $('err').append(status,button(uiText('停止扫描'),()=>openPath(path),'plain'));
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
   status.textContent=uiText('扫描 ')+(++visited)+uiText(' 个目录 · 已找到 ')+uiText.count(found.length,' 项');
   if(found.length>60000||visited>=10000){partial=true;break;}
  }
  if(serial!==scanId)return;
  if(dupes){
    const sizes=new Map(),hashes=new Map();
    for(const f of found)sizes.set(f.size,1+(sizes.get(f.size)||0));
    const candidates=found.filter(f=>sizes.get(f.size)>1);
    for(const [i,f] of candidates.entries()){
      if(serial!==scanId)return;
      status.textContent=uiText('比对内容 ')+(i+1)+' / '+candidates.length;
      try{const {hash}=await api('/hash',idOf(f));if(!hashes.has(hash))hashes.set(hash,[]);hashes.get(hash).push(f);}catch{skip++;}
    }
    found.length=0;let group=0;
    for(const files of hashes.values())if(files.length>1){group++;for(const f of files){f.group=group;found.push(f);}}
  }
  if(serial!==scanId)return;
  if(title===uiText('相似图片')){partial=partial||found.length>1500;await groupPhotos(found,status,serial);}
  if(serial!==scanId)return;
  items=found;view=title;limit=200;selection.clear();anchor=-1;writable=false;updateControls();$('search').value='';
  $('title').textContent=title;$('star').hidden=true;$('back').disabled=false;
  $('crumb').replaceChildren(button(uiText('返回 ')+current().name,()=>openPath(path)));
  $('err').textContent=(partial?uiText('已达到本次扫描上限，结果可能不完整。'):'')+(skip?uiText('有 ')+skip+uiText(' 项无法读取'):'');
  sidebar();draw();
 }catch(e){if(serial===scanId)$('err').textContent=e.message;}
}
$('deep').onclick=()=>{
 const q=($('search').value.trim()||prompt(uiText('搜索共享范围内的文件或文件夹'),'')||'').trim();
 if(q)scan(uiText('搜索 · ')+q,f=>f.name.toLowerCase().includes(q.toLowerCase()));
};

async function trashPanel(){
 const rows=await api('/bin'),list=el('div','binList'),bar=el('div','controls binControls'),checked=new Set();
 const summary=el('p','',uiText('永久删除无法撤销。删除文件夹时，其中的所有文件和子目录也会一并删除。'));
 const all=el('input');all.type='checkbox';all.id='binAll';
 const label=el('label','',uiText('全选'));label.htmlFor='binAll';label.prepend(all);
 const chosen=button(uiText('删除所选'),()=>purge(rows.filter(f=>checked.has(f.id))),'danger');chosen.disabled=true;
 bar.append(label,chosen,button(uiText('清空回收站'),()=>purge(rows,true),'permanent'));
 function update(){
  chosen.disabled=checked.size===0;chosen.textContent=uiText('删除所选')+(checked.size?' ('+checked.size+')':'');
  all.checked=checked.size===rows.length;all.indeterminate=!!checked.size&&!all.checked;
 }
 all.onchange=()=>{
  checked.clear();if(all.checked)for(const f of rows)checked.add(f.id);
  for(const c of list.querySelectorAll('input'))c.checked=all.checked;update();
 };
 async function purge(files,clear=false){
  if(!files.length||working||busy)throw Error(uiText('请等待当前任务结束'));
  const dirs=files.filter(f=>f.dir).length;
  const question=clear?uiText('清空本共享范围回收站中的全部 ')+uiText.count(files.length,' 项？'):
    files.length===1?uiText('永久删除「')+files[0].name+uiText('」？'):uiText('永久删除选中的 ')+uiText.count(files.length,' 项？');
  if(!confirm(question+(dirs?uiText('\n包含 ')+uiText.count(dirs,' 个文件夹，其全部内容将被删除。'):'')+uiText('\n此操作无法撤销。')))return;
  const failures=[];let n=0;
  working=true;
  for(const b of $('panelBody').querySelectorAll('button,input'))b.disabled=true;
  try{
   for(const f of files){
    summary.textContent=uiText('正在永久删除 ')+(++n)+' / '+files.length+' · '+f.name;
    try{await api('/purge',{'X-Item':f.id,'X-Confirm':'permanent'});}
    catch(e){failures.push(f.name);if(!key)break;}
   }
  }finally{working=false;}
  if(!key)return;
  const stillOpen=summary.isConnected&&$('panel').open;
  if(!view)await openPath(path);
  if(stillOpen)await trashPanel();
  toast(failures.length?uiText('未能完全删除 ')+uiText.count(failures.length,' 项，请检查权限后重试'):uiText('已永久删除 ')+uiText.count(files.length,' 项'));
 }
 for(const f of rows){
  const r=el('div','line trashLine'),info=el('div','',f.name);
  const check=el('input');check.type='checkbox';check.setAttribute('aria-label',uiText('选择 ')+f.name);
  check.onchange=()=>{if(check.checked)checked.add(f.id);else checked.delete(f.id);update();};
  info.append(el('small','',fmt(f.time)+(f.dir?uiText(' · 文件夹'):' · '+size(f.size))),el('small','',uiText('原位置 · ')+f.parent.replace(/^primary:/,uiText('内部存储 / '))));
  const restore=button(uiText('还原'),async()=>{await api('/restore',{'X-Item':f.id});await refreshAfterEdit();await trashPanel();});
  r.append(check,info,restore,button(uiText('彻底删除'),()=>purge([f]),'danger'));list.append(r);
 }
 if(!rows.length){summary.textContent=uiText('回收站是空的');bar.hidden=true;}
 panel(uiText('回收站 · ')+rows.length,summary,bar,list);
}

async function historyPanel(){
 const {text}=await api('/history');
 if(info?.readonly)return panel(uiText('传输记录'),el('pre','',text||uiText('暂无记录')));
 panel(uiText('传输记录'),el('pre','',text||uiText('暂无记录')),button(uiText('清空记录'),async()=>{if(confirm(uiText('清空手机上的操作记录？'))){await api('/history',{'X-Action':'clear'});await historyPanel();}}));
}
async function texts(){
 const data=await api('/notes'),area=el('textarea'),list=el('div','binList'),bar=el('div','controls');
 area.maxLength=16000;area.placeholder=uiText('输入或粘贴内容，再到手机的「文本中转」查看');
 for(const t of data){
  const line=el('div','line');
  line.append(el('pre','',t),button(uiText('复制'),async()=>{
    if(navigator.clipboard)await navigator.clipboard.writeText(t);
    else {area.value=t;area.select();if(!document.execCommand('copy'))throw Error(uiText('请按 Ctrl+C 复制选中文字'));}
    toast(uiText('已复制'));
  }));list.append(line);
 }
 bar.append(button(uiText('发送到手机'),async()=>{if(area.value.trim()){await api('/notes',{},area.value);await texts();}},'primary'),
 button(uiText('刷新'),texts),button(uiText('清空'),async()=>{if(confirm(uiText('清空本次共享的全部文字？'))){await api('/notes',{'X-Action':'clear'});await texts();}}));
 if(info?.readonly){bar.replaceChildren(button(uiText('刷新'),texts));area.readOnly=true;area.placeholder=uiText('只读共享');}
 panel(uiText('文本中转'),el('p','',uiText('本次共享的所有配对设备可见，停止共享后清空。')),area,bar,list);
}
function preferences(){
 const theme=el('select'),mode=el('select');
 for(const [s,v] of [[uiText('跟随系统'),'auto'],[uiText('浅色'),'light'],[uiText('深色'),'dark']])theme.add(new Option(s,v));
 for(const [s,v] of [[uiText('保留两份'),'keep'],[uiText('跳过同名文件'),'skip'],[uiText('替换并将原文件移入回收站'),'replace']])mode.add(new Option(s,v));
 theme.value=localStorage.theme||'auto';mode.value=policy();
 theme.onchange=()=>{localStorage.theme=theme.value;document.body.dataset.theme=theme.value;applyOptions();};
 mode.onchange=()=>localStorage.policy=mode.value;
 panel(uiText('偏好与连接'),el('b','',uiText('界面主题')),theme,el('b','',uiText('同名上传策略')),mode,extraPreferences(),
 el('p','',location.origin+' · '+(secure?uiText('HTTPS 加密传输'):uiText('HTTP 明文传输'))),
 el('p','',uiText('连接异常时可换用手机显示的数字地址。若遇到 502，请在代理例外中加入当前 .local 域名。')),
 el('p','',uiText('快捷键　Ctrl+A 全选，Ctrl+C / X 复制或移动，Ctrl+V 粘贴，F2 重命名，Delete 移入回收站。')),
 button(uiText('在此设备忘记免配对凭据'),()=>{localStorage.removeItem('trusted');toast(uiText('已清除此浏览器的免配对凭据'));}));
}
document.body.dataset.theme=localStorage.theme||'auto';
if(secure){$('remember').hidden=false;$('foot').textContent=uiText('HTTPS 加密传输 · 请核对手机证书指纹 · 使用后请停止共享');}
async function connect(){
 info=await api("/info");rememberDevice();
 const session=await api('/session');ticket=session.ticket;shortcuts=parseLinks(session.quick);
 await openPath([{id:'root'}],{init:true});
 await resumeWorkspace();await initTabs();
}
async function pair(h){
 const result=await api('/pair',h);key=result.key;
 if(result.grant)localStorage.trusted=result.grant;
 sessionStorage.setItem('key',key);await connect();
}
async function boot(){
 try{
  if(key){try{await connect();return;}catch{reset();}}
  if(secure&&localStorage.trusted)await pair({'X-Trusted':localStorage.trusted});
 }catch{localStorage.removeItem('trusted');reset(uiText('请重新输入配对码'));}
}

const sleep=ms=>new Promise(r=>setTimeout(r,ms));
async function ensure(dir,names,cache){
 for(const name of names){
  const k=dir+'\n'+name;
  if(!cache.has(k)){
   const base=dir;
   cache.set(k,(async()=>{
   const list=await api('/list',{'X-Id':base});
   const found=list.items.find(f=>f.name===name);
   if(found&&!found.dir)throw Error(uiText('目标文件名与目录重名'));
   const target=found||await api('/mkdir',{'X-Id':base,'X-Name':encodeURIComponent(name)});
   return target.id;
   })());
  }
  try{dir=await cache.get(k);}catch(e){cache.delete(k);throw e;}
 }
 return dir;
}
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
window.ondragover=e=>{e.preventDefault();if(key&&writable)document.body.classList.add('drag');};
window.ondragleave=e=>{if(!e.relatedTarget)document.body.classList.remove('drag');};
window.ondrop=async e=>{
 e.preventDefault();document.body.classList.remove('drag');
 try{
  if(e.dataTransfer.types.includes('application/x-nearbox')){await receiveDrop(e);return;}
  const roots=[...e.dataTransfer.items].map(i=>i.webkitGetAsEntry?.()).filter(Boolean),files=[];
  if(roots.some(d=>d.isDirectory)){for(const item of roots)await extract(item,'',files);}
  else files.push(...e.dataTransfer.files);
  await upload(files);
 }catch{toast(uiText('无法读取拖入内容，请使用上传按钮'));}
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
 if(view||!writable||path.length<2){toast(uiText('先打开一个具体的可写文件夹，再选择备份与同步'));return;}
 const start=path.slice();
 const msg=el('p','',uiText('手机目录：')+navLabel(path)+uiText('。请选择专用的电脑文件夹。不会同步删除操作。'));
 const options=el('div','controls');
 const backupZip=button(uiText('下载当前目录 ZIP'),()=>download(current().id,true));
 if(secure&&window.showDirectoryPicker&&crypto.subtle){
  for(const [title,two] of [[uiText('增量备份到电脑'),false],[uiText('双向同步'),true]])options.append(button(title,async()=>{
    if(working||busy)throw Error(uiText('已有任务运行中'));
    let target;
    try{target=await window.showDirectoryPicker({mode:'readwrite'});}catch{return;}
    if(!confirm(title+uiText('：手机「')+navLabel(start)+uiText('」与电脑「')+target.name+uiText('」。')+
       (two?uiText('双方缺少的文件将补齐。首次同名不同内容及双方同时修改的文件会跳过。'):uiText('同名有变化时，电脑旧版将保存在同目录。'))+uiText('确认开始？')))return;
    await runSync(start,target,two);
  },two?'':'primary'));
 }else options.append(el('p','',uiText('增量备份和双向同步需要 HTTPS 及支持目录读写的电脑浏览器。请在手机共享设置启用 HTTPS，核对指纹后使用 Chrome。')));
 options.append(backupZip);
 panel(uiText('备份与同步'),msg,el('p','',uiText('按内容比对，保留已替换的旧版。请勿选择电脑的磁盘根目录或有无关文件的目录。仅支持手动启动。')),options);
}
async function runSync(start,target,two){
 working=true;cancelled=false;pause=false;paint();
 const prefix='sync:'+JSON.stringify([scope,start.slice(1).map(e=>e.name),target.name])+':';
 const status=el('strong'),errors=el('pre'),stop=button(uiText('停止任务'),()=>{cancelled=true;});
 panel(two?uiText('双向同步'):uiText('增量备份'),status,errors,stop);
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
   status.textContent=uiText('已下载 ')+down+uiText(' · 已上传 ')+up+uiText(' · 正在比对 ')+pathName;
   try{
    const r=phone.get(name),l=pc.get(name);
    if(r&&l&&r.dir!==(l.kind==='directory'))throw Error(uiText('目录和文件重名'));
    if(r?.dir||l?.kind==='directory'){
     const d=r||await api('/mkdir',{...idOf(remote),'X-Name':encodeURIComponent(name)});
     await visit(d,l||await local.getDirectoryHandle(name,{create:true}),pathName+'/');continue;
    }
    const mark=prefix+pathName,base=localStorage.getItem(mark);
    const file=l?await l.getFile():null;
    const a=r?(await api('/signature',idOf(r))).hash:null,b=file?await signature(file):null;
    if(cancelled)return;
    if(a===b){skip++;localStorage.setItem(mark,a);continue;}
    if(two&&a&&b&&a!==base&&b!==base)throw Error(uiText('同名内容冲突，保留两边原件'));
    if(!r||(two&&b&&a===base)){
      const result=await transfer(file,remote.id,()=>{},r?'replace':'skip');
      if(result.skipped||result.name!==name)throw Error(uiText('目标已变化'));
      up++;localStorage.setItem(mark,b);
    }else{
      if(l){
        const prev=await local.getFileHandle('NB-Previous-'+Date.now()+'-'+name,{create:true});
        await file.stream().pipeTo(await prev.createWritable());
      }else{
        try{await local.getFileHandle(name);throw Error(uiText('目标存在大小写冲突'));}catch(e){if(e.name!=='NotFoundError')throw e;}
      }
      const res=await fetch(viewURL(r));if(!res.ok)throw Error(uiText('无法读取手机文件'));
      const dest=l||await local.getFileHandle(name,{create:true});
      await res.body.pipeTo(await dest.createWritable());
      if(await signature(await dest.getFile())!==a)throw Error(uiText('文件校验失败，请重新备份'));
      down++;localStorage.setItem(mark,a);
    }
   }catch(e){failed++;errors.textContent+=pathName+' · '+e.message+'\n';}
  }
 }
 try{await visit(start[start.length-1],target,'');}
 catch(e){errors.textContent+=e.message;failed++;}
 finally{
  working=false;stop.remove();status.textContent=(cancelled?uiText('已停止'):uiText('已结束'))+uiText(' · 下载 ')+down+uiText(' · 上传 ')+up+uiText(' · 相同 ')+skip+uiText(' · 冲突或失败 ')+failed;
  folderSizes.clear();toast(status.textContent);await openPath(start);
 }
}
const night=matchMedia('(prefers-color-scheme:dark)');
function themeChanged(){document.body.classList.toggle('night',document.body.dataset.theme==='auto'&&night.matches);if(typeof applyOptions==='function')applyOptions();}
themeChanged();night.onchange=themeChanged;
new MutationObserver(themeChanged).observe(document.body,{attributes:true,attributeFilter:['data-theme']});



