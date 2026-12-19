'use strict';

let info=null;
function jsonRead(k,d){try{return JSON.parse(localStorage.getItem(k)??'null')??d;}catch{return d;}}
function inputField(value='',hint=''){
 const t=el('input');t.value=value;t.placeholder=hint;t.autocomplete='off';return t;
}
function address(raw){
 if(!raw?.trim())return '';
 const u=new URL((raw.includes('://')?'':'http://')+raw.trim());
 if(!/^https?:$/.test(u.protocol)||u.username||u.password||u.search||u.hash||u.pathname!=='/'||
 !/^([a-z0-9][a-z0-9-]*\.local|localhost|(?:192\.168|172\.(?:1[6-9]|2[0-9]|3[01])|10\.\d+|127\.0)\.\d+\.\d+)$/.test(u.hostname))throw Error(uiText('请填写 .local 或局域网 IPv4 地址和端口'));
 return u.origin;
}
const seedDevices=()=>[{label:'手机',url:'http://jc.local:8787',kind:'手机'},{label:'平板',url:'http://pad.local:8888',kind:'平板'}];
function deviceLabel(d){return !d.custom&&!d.id?uiText(d.label):d.label;}
function getDevices(){
 let a=jsonRead('nbDevices',seedDevices());
 if(!Array.isArray(a))a=[];
 return a.filter(d=>{try{return address(d.url)&&(!d.backup||address(d.backup));}catch{return false;}}).slice(0,60);
}
function saveDevices(list){localStorage.nbDevices=JSON.stringify(list);}
function rememberDevice(){
 const list=getDevices(),main=location.protocol+'//'+(info.alias||info.host),ip=location.protocol+'//'+info.host;
 let d=list.find(it=>it.id===info.publicId);
 if(!d)d=list.find(it=>!it.id&&(it.url===main||it.url===ip));
 if(!d){d={label:info.device||location.hostname,kind:/pad|平板/i.test(info.device)?'平板':'手机'};list.push(d);}
 if(!d.custom&&info.device)d.label=info.device;
 Object.assign(d,{id:info.publicId,url:main,backup:main===ip?'':ip});
 saveDevices(list);
 $('deviceTitle').textContent=d.label;
 document.querySelector('.connected').textContent=(info.readonly?uiText('只读 · '):'')+d.label;
 document.body.classList.toggle('readonly',!!info.readonly);
}
function editDevice(i=-1){
 const list=getDevices(),v=list[i]||{};
 const name=inputField(deviceLabel(v),uiText('设备名称')),primary=inputField(v.url,uiText('例如 pad.local:8888')),ip=inputField(v.backup,uiText('例如 192.168.1.20:8888'));
 const type=el('select');for(const text of ['手机','平板','其他'])type.add(new Option(uiText(text),text));
 type.value=v.kind||'手机';
 const fields=el('div','deviceFields');
 for(const [title,input]of [[uiText('显示名称'),name],[uiText('设备图标'),type],[uiText('主网址'),primary],[uiText('备用网址（选填）'),ip]])fields.append(el('b','',title),input);
 const actions=el('div','controls');
 actions.append(button(uiText('保存设备'),()=>{
   const label=name.value.trim().slice(0,40),url=address(primary.value),backup=address(ip.value);
   if(!url||!label)throw Error(uiText('请填写设备名称和主网址'));
   if(list.some((x,n)=>n!==i&&x.url===url))throw Error(uiText('主网址与其他设备重复，请先修改局域网名称'));
   const d={label,url,backup,kind:type.value,id:url===v.url?v.id:undefined,custom:true};
   if(i<0)list.push(d);else list[i]=d;
   saveDevices(list);deviceCenter();
 },'primary'),button(uiText('返回'),deviceCenter));
 if(i>=0)actions.append(button(uiText('移除入口'),()=>{if(confirm(uiText('仅移除此入口？'))){list.splice(i,1);saveDevices(list);deviceCenter();}},'danger'));
 panel(i<0?uiText('添加设备'):uiText('编辑设备'),fields,actions);
}
let stopCenter=()=>{};
async function centerRequest(url,signal,ticket){
 const ctrl=new AbortController(),abort=()=>ctrl.abort();
 if(signal.aborted)return null;
 signal.addEventListener('abort',abort,{once:true});
 const timeout=setTimeout(abort,4000);
 try{
  const options={signal:ctrl.signal,credentials:'omit',referrerPolicy:'no-referrer',cache:'no-store',redirect:'error'};
  if(ticket){options.method='POST';options.body=ticket;}
  const res=await fetch(address(url)+(ticket?'/presence/confirm':'/presence'),options);
  if(!res.ok)return {error:'HTTP '+res.status};
  const data=await res.json();
  if(ticket)return {confirmed:data.confirmed===true};
  if(data.nearbox===3&&typeof data.id==='string'&&data.id)return {id:data.id,check:data.check};
  return {error:uiText('未识别')};
 }catch(e){return {error:location.protocol==='https:'&&url.startsWith('http:')?uiText('浏览器可能限制 HTTP'):e.name==='AbortError'?uiText('连接超时'):uiText('无法验证')};}
 finally{clearTimeout(timeout);signal.removeEventListener('abort',abort);}
}
// Only test the displayed entries. Pause in hidden tabs and discard stale replies on edits.
function watchCenter(cards,tests){
 let timer,cycle,round=0;
 function suspend(){clearTimeout(timer);cycle?.abort();}
 function dispose(){
  suspend();observer.disconnect();if(stopCenter===dispose)stopCenter=()=>{};
  document.removeEventListener('visibilitychange',resume);
  window.removeEventListener('pagehide',suspend);window.removeEventListener('pageshow',resume);
 }
 async function run(){
  if(!cards.isConnected||document.hidden||!tests.length)return;
  const {signal}=cycle=new AbortController();
  try{
   const pending=await Promise.all(tests.map(test=>test(signal)));
   if(!signal.aborted&&cards.isConnected&&!document.hidden){
    const wait=pending.some(Boolean)?[1400,2200,3500,5500,10000][Math.min(round++,4)]:15000;
    timer=setTimeout(run,wait);
   }
  }catch(e){if(!signal.aborted)fail(e);}
 }
 function resume(event){
  if(event.type==='pageshow'&&!event.persisted)return;
  suspend();round=0;run();
 }
 const observer=new MutationObserver(()=>{if(!cards.isConnected)dispose();});
 observer.observe($('panelBody'),{childList:true});
 document.addEventListener('visibilitychange',resume);
 window.addEventListener('pagehide',suspend);window.addEventListener('pageshow',resume);
 stopCenter=dispose;run();
}
function deviceCenter(){
 stopCenter();
 const tests=[];
 const list=getDevices(),cards=el('div','deviceCards'),bar=el('div','controls');
 bar.append(button(uiText('＋ 添加设备'),()=>editDevice(),'primary'),button(uiText('重新诊断'),deviceCenter));
 if(info)bar.append(button(uiText('本机连接详情'),()=>{
   panel(uiText('连接诊断'),el('p','',uiText('设备 · ')+info.device),el('p','',uiText('主网址 · ')+(info.alias||uiText('未注册，使用备用地址'))),el('p','',uiText('数字地址 · ')+info.host),el('p','',uiText('权限 · ')+(info.readonly?uiText('只读'):uiText('读写'))+'   /   '+(secure?'HTTPS':'HTTP')),button(uiText('返回设备列表'),deviceCenter));
 }));
 const live=el('div','centerLive');live.append(el('i'),el('strong','',uiText('联动检测')),el('span','',uiText('保持此页打开，手机开启共享后将自动确认连接。')));
 panel(uiText('我的设备'),live,bar,cards,el('small','',uiText('仅检查列表中的简传地址。主网址异常时请核对备用地址、Wi-Fi 和代理例外。浏览器拦截、证书未确认或旧版设备也可能导致无法验证。入口保存在当前浏览器的本网址下。')));
 if(!list.length)cards.append(el('p','',uiText('添加第一台设备后即可测试连接。')));
 for(const [i,d] of list.entries()){
  const row=el('div','deviceCard'),symbol=el('div','deviceSymbol '+(d.kind==='平板'?'tablet':''));symbol.append(el('i'));
  const title=el('div','deviceCopy'),status=el('span','statePill',uiText('检测中')),primary=el('small','',d.url),backup=el('small','',d.backup||''),hint=el('small','note');
  const h=el('div','inline');h.append(el('strong','',deviceLabel(d)),status);title.append(h,primary,backup,hint);
  const action=el('div','controls');
  const open=(link)=>{const a=el('a');a.href=address(link)+'/';a.rel='noopener noreferrer';a.target='_blank';a.click();};
  const go=button(uiText('打开'),()=>open(d.url)),secondary=button(uiText('用备用地址打开'),()=>open(d.backup));
  action.append(go);if(d.backup)action.append(secondary);action.append(button(uiText('编辑'),()=>editDevice(i),'plain'));
  row.append(symbol,title,action);cards.append(row);
  const receipt=el('small','receipt');
  receipt.hidden=true;title.append(receipt);
  tests.push(async signal=>{
   const valid=()=>cards.isConnected&&!signal.aborted&&!document.hidden;
   const different=r=>!!(r?.id&&d.id&&r.id!==d.id);
   const label=r=>!r?'':r.error||(different(r)?uiText('设备已变化'):uiText('可访问'));
   async function probe(url,line){
    if(!url)return null;
    const r=await centerRequest(url,signal);
    if(valid())line.textContent=url+'   ·   '+label(r);
    return r;
   }
   const [a,b]=await Promise.all([probe(d.url,primary),probe(d.backup,backup)]);
   if(!valid())return false;
   const wrong=!!(a?.id&&b?.id&&a.id!==b.id);
   const current=info&&d.id===info.publicId;
   go.disabled=false;go.textContent=uiText('打开');secondary.disabled=false;
   hint.textContent='';status.classList.remove('live');
   if(wrong||different(a)||different(b)){
    receipt.hidden=true;
    status.textContent=uiText('地址冲突');hint.textContent=uiText('地址指向了不同设备，请核对平板和手机名称。');
    go.disabled=different(a)||wrong&&!d.id;secondary.disabled=different(b)||wrong&&!d.id;
    return false;
   }
   if(!a?.id&&!b?.id){
    receipt.hidden=true;status.textContent=uiText('未连通');hint.textContent=uiText('请检查共享状态和端口。');
    return true;
   }
   status.textContent=current?uiText('当前设备'):a?.id?uiText('在线'):uiText('备用可用');
   status.classList.add('live');
   if(!a?.id)hint.textContent=uiText('主网址不可达，请用备用地址，检查名称是否重复。');
   if(!d.id&&a?.id&&(!d.backup||b?.id===a.id)){
    d.id=a.id;
    const saved=getDevices(),entry=saved.find(x=>x.url===d.url&&x.backup===d.backup);
    if(entry&&!entry.id){entry.id=a.id;saveDevices(saved);}
   }
   if(current&&a?.id===info.publicId){go.textContent=uiText('已连接');go.disabled=true;}
   async function confirmRoute(url,r){
    if(!r?.id||!r.check||!/^[\w-]{32}$/.test(r.check)||!valid())return false;
    return (await centerRequest(url,signal,r.check))?.confirmed===true;
   }
   const [main,ip]=await Promise.all([confirmRoute(d.url,a),confirmRoute(d.backup,b)]);
   if(!valid())return false;
   receipt.hidden=!a?.check&&!b?.check;
   receipt.classList.toggle('pending',!main&&!ip);
   receipt.textContent=uiText(main&&ip?'✓ 双端已确认 · 两个地址':main?'✓ 双端已确认 · 主网址':ip?'✓ 双端已确认 · 备用地址':'等待手机确认');
   return !a?.id||(!receipt.hidden&&!main&&!ip);
  });
 }
 watchCenter(cards,tests);
}

let tabs=[],tabIndex=0,restoring=false,undoBatch=[];
const area=k=>'nb3:'+scope+':'+k;
const tabKey=()=>area('tabsL');
const recent=k=>jsonRead(area(k),[]);
function prependRecent(k,a,max=32){
 const data=recent(k).filter(x=>!same(x,a));data.unshift(a);localStorage[area(k)]=JSON.stringify(data.slice(0,max));
}
function drawTabs(){
 const root=$('tabs');root.replaceChildren();
 for(const [index,t] of tabs.entries()){
  const row=el('div','tab'+(index===tabIndex?' current':''));
  const b=button(t.names.at(-1)||uiText('根目录'),()=>switchTab(index),'plain');
  b.title=t.names.join(' / ')||uiText('根目录');
  row.append(b);
  if(tabs.length>1){const x=button('×',()=>closeTab(index),'plain');x.title=uiText('关闭标签');row.append(x);}
  row.onauxclick=e=>{if(e.button===1)closeTab(index);};
  row.draggable=true;
  row.ondragstart=e=>{e.stopPropagation();e.dataTransfer.setData('application/x-nb-tab',String(index));};
  row.ondragover=e=>{if(e.dataTransfer.types.includes('application/x-nb-tab'))e.preventDefault();};
  row.ondrop=e=>{
   if(!e.dataTransfer.types.includes('application/x-nb-tab'))return;e.stopPropagation();e.preventDefault();
   const from=Number(e.dataTransfer.getData('application/x-nb-tab')),active=tabs[tabIndex];
   if(!tabs[from])return;tabs.splice(index,0,tabs.splice(from,1)[0]);tabIndex=tabs.indexOf(active);drawTabs();
  };
  root.append(row);
 }
 const add=button('＋ '+uiText('新建标签'),()=>newTab([]),'addTab');add.title=uiText('新建标签 · Alt+T');
 const more=button('•••',viewMenu,'plain');more.title=uiText('列表与显示设置');
 const end=el('div','tabEnd');end.append(add,more);root.append(end);
 const currentTab=root.querySelector('.current');
 if(currentTab)requestAnimationFrame(()=>{
   if(!currentTab.isConnected)return;
   const a=currentTab.getBoundingClientRect(),b=root.getBoundingClientRect();
   if(a.left<b.left)root.scrollLeft+=a.left-b.left;
   else if(a.right>b.right-end.offsetWidth)root.scrollLeft+=a.right-b.right+end.offsetWidth+5;
 });
 if(localStorage.rememberDir==='off')localStorage.removeItem(tabKey());
 if(!restoring&&tabs.length&&localStorage.rememberDir!=='off')localStorage[tabKey()]=JSON.stringify({index:tabIndex,paths:tabs.map(t=>t.names)});
}
function enteredTab(opts){
 if(opts.init)return;
 if(!tabs.length)tabs.push({names:route()});
 tabs[tabIndex].names=route();drawTabs();
 if(path.length>1&&!view)prependRecent('recent',route());
}
async function initTabs(){
 restoring=true;
 const data=localStorage.rememberDir==='off'?null:jsonRead(tabKey(),null);
 tabs=(data?.paths||[]).filter(Array.isArray).slice(0,24).map(names=>({names}));
 if(!tabs.length)tabs=[{names:route()}];
 tabIndex=Math.max(0,Math.min(tabs.length-1,data?.index||0));
 if(!same(route(),tabs[tabIndex].names)){
  try{await openPath(await locate(tabs[tabIndex].names),{init:true});}
  catch{tabs[tabIndex].names=route();}
 }
 restoring=false;drawTabs();
}
function rememberTab(){
 if(!tabs[tabIndex])return;
 rememberPosition();Object.assign(tabs[tabIndex],{trail,cursor,query:$('search').value,y:scrollBox().scrollTop});
}
async function switchTab(index,save=true){
 if(!tabs[index])return;
 if(save)rememberTab();
 const tab=tabs[index];let p;
 try{p=await locate(tab.names);}catch{toast(uiText('标签目录不可用，已回到根目录'));p=[path[0]];}
 tabIndex=index;trail=tab.trail||[];cursor=tab.cursor??-1;
 await openPath(p,{native:true});
 $('search').value=tab.query||'';draw();
 requestAnimationFrame(()=>{scrollBox().scrollTop=tab.y||0;});
}
async function newTab(names){
 if(tabs.length>=24){toast(uiText('最多打开 24 个标签'));return;}
 tabs.push({names});return switchTab(tabs.length-1);
}
async function closeTab(i=tabIndex){
 if(tabs.length<2)return;
 if(i===tabIndex)rememberTab();
 tabs.splice(i,1);
 if(i===tabIndex)await switchTab(Math.min(i,tabs.length-1),false);
 else{if(i<tabIndex)tabIndex--;drawTabs();}
}
// Lazily fetch only expanded branches. Each share owns its own folder IDs.
const expanded=new Set(['root']),branches=new Map();
let treeEpoch=0;
function invalidateTree(){
 treeEpoch++;branches.clear();
}
function resetTree(){
 invalidateTree();expanded.clear();expanded.add('root');
 $('tree').replaceChildren();
}
function treeMode(show){
 $('showTree').setAttribute('aria-pressed',String(show));
 $('showQuick').setAttribute('aria-pressed',String(!show));
 $('quickSide').hidden=show;$('treeSide').hidden=!show;
 document.querySelector('aside').scrollTop=0;
 if(show)revealTree();else treeEpoch++;
}
$('showQuick').onclick=()=>treeMode(false);
$('showTree').onclick=()=>treeMode(true);
$('reloadTree').onclick=()=>{invalidateTree();revealTree();};
$('collapseTree').onclick=()=>{expanded.clear();expanded.add('root');drawTree();};
function cacheBranch(id,children){
 branches.set(id,children.filter(f=>f.dir).sort((a,b)=>byName.compare(a.name,b.name)));
}
function syncTree(dir){
 cacheBranch(current().id,dir.items);
 if(!$('treeSide').hidden)revealTree();
}
function revealTree(){
 for(const d of path)expanded.add(d.id);
 drawTree(true);
}
function drawTree(follow=false){
 if($('treeSide').hidden||!key)return;
 const epoch=++treeEpoch,tree=$('tree');
 const jump=node=>{
   if(!follow||node.dataset.folder!==current().id)return;
   requestAnimationFrame(()=>{
     if(!node.isConnected)return;
     const frame=tree.getBoundingClientRect(),box=node.getBoundingClientRect();
     if(box.top<frame.top||box.bottom>frame.bottom)tree.scrollTop+=(box.top-frame.top)-frame.height/2;
   });
 };
 function branch(target,chain){
  const dir=chain.at(-1),open=expanded.has(dir.id),here=dir.id===current().id;
  const item=el('div','treeRow'+(here?' selected':''));
  item.dataset.folder=dir.id;
  item.style.setProperty('--depth',Math.min(chain.length-1,6));
  const toggle=button(open?'⌄':'›',()=>{
    if(open)expanded.delete(dir.id);else expanded.add(dir.id);
    drawTree();
    const replacement=Array.from(tree.querySelectorAll('.treeRow')).find(r=>r.dataset.folder===dir.id);
    replacement?.firstChild.focus({preventScroll:true});
  },'toggleBranch');
  toggle.setAttribute('aria-expanded',String(open));
  toggle.title=uiText(open?'收起目录':'展开目录')+' · '+dir.name;
  toggle.setAttribute('aria-label',toggle.title);
  const names=chain.slice(1).map(f=>f.name);
  const visit=button('',e=>e.ctrlKey||e.metaKey?newTab(names):openPath(chain.slice()),'visitFolder');
  visit.append(icon('folder'),el('span','',dir.name));visit.title=navLabel(chain);
  if(here)visit.setAttribute('aria-current','location');
  visit.onauxclick=e=>{if(e.button===1){e.preventDefault();newTab(names).catch(fail);}};
  const add=button('＋',()=>newTab(names),'branchTab');
  add.title=uiText('在新标签中打开')+' · '+dir.name;add.setAttribute('aria-label',add.title);
  item.append(toggle,visit,add);target.append(item);jump(item);
  if(!open)return;
  const appendChildren=(parent,children)=>{
   let n=0;
   for(const f of children){
    if(localStorage.hidden!=='yes'&&f.name.startsWith('.')&&!path.some(d=>d.id===f.id))continue;
    if(chain.some(d=>d.id===f.id))continue;
    branch(parent,[...chain,f]);n++;
   }
   if(!n)parent.append(el('small','treeHint',uiText('没有子目录')));
  };
  if(branches.has(dir.id)){appendChildren(target,branches.get(dir.id));return;}
  const pending=el('div','treeHint',uiText('加载目录中…'));target.append(pending);
  api('/list',idOf(dir)).then(data=>{
   if(epoch!==treeEpoch||!pending.isConnected)return;
   cacheBranch(dir.id,data.items);
   const child=document.createDocumentFragment();
   appendChildren(child,branches.get(dir.id));pending.replaceWith(child);
  }).catch(e=>{
   if(epoch!==treeEpoch||!pending.isConnected)return;
   const retry=button(uiText('重试加载目录'),()=>drawTree());
   retry.title=e.message;pending.replaceChildren(retry);
  });
 }
 const nodes=document.createDocumentFragment();
 branch(nodes,[path[0]]);
 tree.replaceChildren(nodes);
}
function archiveFile(f){return f&&!f.dir&&/\.(zip|7z)$/i.test(f.name);}
function listExtras(list){
 if(list.length===1&&archiveFile(list[0]))$('actions').append(button(uiText('查看压缩包'),()=>archiveDialog(list,'list')));
 if(!view&&writable)$('actions').append(button(uiText('压缩为 ZIP'),()=>archiveDialog(list,'create')));
}
function archiveDialog(files,mode){
 const base=files.length===1?files[0].name.replace(/\.(zip|7z)$/i,''):uiText('归档');
 const folder=files[0].parents?.at(-1)||current(),make=mode==='create';
 const name=inputField(base+(make?'.zip':'')),password=inputField('',uiText('未加密时留空'));
 password.type='password';password.autocomplete='new-password';password.maxLength=128;
 const form=el('div','deviceFields');form.append(el('b','',make?uiText('ZIP 文件名'):uiText('解压目录名')),name,el('b','',uiText('密码')),password);
 const entries=el('div','entries'),actions=el('div','controls'),status=el('p','');
 const note=el('small','',make?uiText('将在当前设备创建 ZIP，输入密码会启用 AES 加密。'):uiText('打开清单后可勾选文件，未勾选时解压全部。始终新建目录，重名时停止。'));
 if(!secure)note.textContent+=uiText(' 当前使用 HTTP，压缩包密码会以明文传输。');
 const picked=new Set();
 const run=async op=>{
  if(working||busy)throw Error(uiText('请等待当前任务结束'));
  const target=name.value.trim(),pass=password.value;
  if(!target&&op!=='list')throw Error(uiText('请输入名称'));
  const stop=button(uiText('停止任务'),()=>api('/archiveStatus',{'X-Action':'cancel'}));
  working=true;paint();actions.hidden=true;status.textContent=uiText('正在处理…');status.after(stop);
  const timer=setInterval(async()=>{
   try{const r=await api('/archiveStatus');if(r.step)status.textContent=r.step+' · '+uiText.count(r.count,' 项 · ')+size(r.bytes);}catch{}
  },500);
  try{
   const result=await api('/archives',{...idOf(folder),'X-Op':op,'X-Name':encodeURIComponent(target),'X-Password':encodeURIComponent(pass)},files.map(x=>x.id).join(',')+'\n'+[...picked].join(','));
   if(op==='list'){
    picked.clear();entries.replaceChildren();
    status.textContent=uiText('共 ')+uiText.count(result.count,' 项')+(result.count>2000?uiText(' · 仅预览前 2000 项'):'');
    for(const [file,bytes,dir,i] of result.items){
     const row=el('label','inline'),cb=el('input');cb.type='checkbox';cb.disabled=dir;
     cb.onchange=()=>{if(cb.checked)picked.add(i);else picked.delete(i);unpack.textContent=picked.size?uiText('解压所选 · ')+picked.size:uiText('全部解压');};
     row.append(cb,el('span','',file),el('small','',dir?uiText('目录'):size(bytes)));entries.append(row);
    }
   }else{
    password.value='';if(status.isConnected)$('panel').close();await refreshAfterEdit();toast(uiText('已保存到 ')+result.name);
   }
  }catch(e){status.textContent=e.message;fail(e);}
  finally{clearInterval(timer);stop.remove();actions.hidden=false;working=false;paint();}
 };
 const unpack=button(uiText('全部解压'),()=>run('extract'),'primary');
 if(make)actions.append(button(uiText('创建压缩包'),()=>run('create'),'primary'));
 else{
  actions.append(button(uiText('读取清单'),()=>run('list')));
  if(!info?.readonly)actions.append(unpack);
 }
 panel(make?uiText('压缩 ')+uiText.count(files.length,' 个项目'):files[0].name,form,note,actions,status,entries);
 if(!make)run('list').catch(fail);
}
function beginUndo(op){undoBatch=[];undoBatch.op=op;}
async function undoLast(){
 if(!undoBatch.length)throw Error(uiText('当前窗口暂无可撤销操作'));
 if(working||busy)throw Error(uiText('请等待操作完成'));
 if(!confirm(uiText('撤销最近的 ')+uiText.count(undoBatch.length,' 项操作？复制的副本和新建的空目录会移入回收站。')))return;
 working=true;
 try{
  while(undoBatch.length){
   const item=undoBatch.at(-1);await api('/undo',{'X-Undo':item.token});undoBatch.pop();
   if(item.after)await relocateLinks(item.after,item.before);
  }
  toast(uiText('已撤销'));
 }finally{working=false;await refreshAfterEdit();}
}

function metaPath(f){return (f.parents||path).slice(1).map(x=>x.name).concat(f.name);}
function recordTransfer(j){
 const names=j.file?[...(j.location||[]),...j.parts,...(j.file.emptyDir?[]:[j.name])]:j.location;
 prependRecent('transfers',{time:Date.now(),name:j.name,up:!!j.file,location:names,dir:!!j.file?.emptyDir},100);
}
async function navigateRecord(names,dir){
 if(!Array.isArray(names))return;
 const p=await locate(dir?names:names.slice(0,-1));
 const target=dir?null:(await api('/list',idOf(p.at(-1)))).items.find(x=>x.name===names.at(-1));
 if(!dir&&!target)throw Error(uiText('文件已移走或不再可见'));
 $('panel').close();$('search').value='';await openPath(p,{select:target?.id});
}
function library(k='recent'){
 const switches=el('div','controls'),rows=el('div','entries');
 const values=recent(k);
 for(const [id,text]of [['recent',uiText('最近目录')],['favorites',uiText('收藏文件')],['transfers',uiText('最近传输')]])switches.append(button(text,()=>library(id),id===k?'primary':''));
 if(!values.length)rows.append(el('p','',uiText('暂无记录')));
 values.forEach((r,i)=>{
  const link=k==='transfers'?r.location:r,box=el('div','inline');
  const label=k==='transfers'?(r.up?uiText('↑ 上传  '):uiText('↓ 下载  '))+r.name:link.at(-1);
  const open=button(label,()=>navigateRecord(link,k==='recent'||r.dir),'plain');open.disabled=!link;
  const title=el('div');title.append(open,el('small','',(k==='transfers'?fmt(r.time)+'    ':'')+(link?.join(' / ')||'')));
  box.append(title,button(uiText('移除'),()=>{values.splice(i,1);localStorage[area(k)]=JSON.stringify(values);library(k);},'plain'));rows.append(box);
 });
 panel(uiText('最近与收藏'),switches,rows,button(uiText('清空当前列表'),()=>{if(confirm(uiText('清空当前列表？原文件保留。'))){localStorage.removeItem(area(k));library(k);}}));
}
function folderAppearance(f){
 const colors=[uiText('默认'),uiText('橙黄'),uiText('蓝色'),uiText('青绿'),uiText('莓红'),uiText('紫色')];
 const line=el('div','controls'),name=area('color:'+JSON.stringify(metaPath(f)));
 for(const [i,c]of colors.entries())line.append(button(c,()=>{localStorage[name]=String(i);$('panel').close();draw();}));
 const icons=el('div','controls');
 for(const [i,c]of [uiText('文件夹'),uiText('相册'),uiText('收藏'),uiText('文档'),uiText('视频')].entries())icons.append(button(c,()=>{localStorage[name+':icon']=String(i);$('panel').close();draw();}));
 panel(uiText('文件夹外观 · ')+f.name,el('b','',uiText('颜色')),line,el('b','',uiText('图标')),icons);
}
function decorate(f,name){
 const areaName=area('color:'+JSON.stringify(metaPath(f)));
 const color=Number(localStorage[areaName]||0);
 const id=Number(localStorage[areaName+':icon']||0);
 if(id){
  const ns='http://www.w3.org/2000/svg',svg=document.createElementNS(ns,'svg'),p=document.createElementNS(ns,'path');
  svg.setAttribute('viewBox','0 0 24 24');p.setAttribute('d',paths[['','image','star','file','video'][id]]||paths.file);svg.append(p);svg.classList.add('altIcon');name.append(svg);
 }else name.append(icon('folder'));
 if(color)name.firstChild.style.filter='hue-rotate('+[0,0,178,123,300,225][color]+'deg)';
}
async function copyLocation(f){
 const text=navLabel([...(f.parents||path),f]).replaceAll(' / ','/');
 try{await navigator.clipboard.writeText(text);toast(uiText('已复制路径'));}
 catch{const a=el('textarea');a.value=text;panel(uiText('复制共享路径'),a,el('small','',uiText('按 Ctrl+C 复制')));a.focus();a.select();}
}
function fileMenu(m,f){
 if(f.dir)m.append(button(uiText('在新标签打开'),()=>newTab(metaPath(f))),button(uiText('文件夹颜色与图标'),()=>folderAppearance(f)));
 else{
  const names=metaPath(f),index=recent('favorites').findIndex(x=>same(x,names));
  m.append(button(index<0?uiText('收藏文件'):uiText('取消收藏'),()=>{
   if(index<0)prependRecent('favorites',names,300);else{const a=recent('favorites');a.splice(index,1);localStorage[area('favorites')]=JSON.stringify(a);}
   toast(index<0?uiText('已收藏'):uiText('已取消收藏'));
  }));
 }
 m.append(button(uiText('复制路径'),()=>copyLocation(f)));
}
function optionBox(k,label,def=false){
 const row=el('label','inline'),cb=el('input');cb.type='checkbox';cb.checked=def?localStorage[k]!=='no':localStorage[k]==='yes';
 cb.onchange=()=>{localStorage[k]=cb.checked?'yes':'no';applyOptions();draw();if(k==='hidden')drawTree();};
 row.append(cb,document.createTextNode(label));return row;
}
function viewMenu(){
 panel(uiText('列表与显示'),optionBox('hidden',uiText('显示隐藏文件（以点开头）')),optionBox('sizes',uiText('显示大小列'),true),optionBox('dates',uiText('显示修改时间列'),true),
 el('small','',uiText('浏览器可能保留 Ctrl+T、Ctrl+W 和 Ctrl+Tab。可用 Alt+T 新建标签，Alt+W 关闭，Alt+] 切换。')),
 button(uiText('撤销上一次操作 · Ctrl+Z'),async()=>{$('panel').close();await undoLast();}),button(uiText('最近与收藏'),()=>library()),button(uiText('偏好与连接'),preferences));
}
function applyOptions(){
 for(const k of ['sizes','dates'])document.body.classList.toggle('no'+k,localStorage[k]==='no');
 const c=localStorage.accent;
 if(['#285be8','#007e6b','#7145cf','#b34649'].includes(c)){
  document.body.style.setProperty('--blue',c);
  if(!document.body.classList.contains('night')&&document.body.dataset.theme!=='dark')document.body.style.setProperty('--accent',c);
  else document.body.style.removeProperty('--accent');
 }
}
const prefKeys=['theme','accent','beep','parallel','grid','colsize','coltime','thumb','sizes','dates','hidden','rememberDir','saveZip'];
function customPrefs(){
 const group=el('div','controls'),c=el('select');
 for(const [key,value]of [['#285be8',uiText('海蓝')],['#007e6b',uiText('松绿')],['#7145cf',uiText('紫罗兰')],['#b34649',uiText('赤陶')]])c.add(new Option(value,key));
 c.value=localStorage.accent||'#285be8';c.onchange=()=>{localStorage.accent=c.value;applyOptions();};
 const notices=button(localStorage.notice==='yes'?uiText('关闭桌面通知'):uiText('开启桌面通知'),async()=>{
  if(localStorage.notice==='yes'){localStorage.notice='no';preferences();return;}
  if(!window.Notification||!isSecureContext)throw Error(uiText('当前网址不支持桌面通知，请使用可信 HTTPS 地址'));
  if(await Notification.requestPermission()==='granted'){localStorage.notice='yes';preferences();}else toast(uiText('未授权桌面通知'));
 });
 group.append(c,notices,button(uiText('导出偏好'),()=>{
  const settings=Object.fromEntries(prefKeys.map(k=>[k,localStorage.getItem(k)]));
  saveBlob(new Blob([JSON.stringify({version:3,settings,devices:getDevices()},null,2)],{type:'application/json'}),'SimplySend-browser.json');
 }),button(uiText('导入偏好'),()=>{
   const input=el('input');input.type='file';input.accept='.json';
   input.onchange=async()=>{
    try{
     if(input.files[0].size>256000)throw Error();
     const d=JSON.parse(await input.files[0].text());
     if(d.version!==3||!d.settings||!Array.isArray(d.devices)||d.devices.length>60)throw Error();
     const valid=d.devices.every(v=>typeof v.label==='string'&&address(v.url)&&(!v.backup||address(v.backup)));
     if(!valid)throw Error();
     if(busy||working){toast(uiText('请先完成传输'));return;}
     if(!confirm(uiText('将替换浏览器显示偏好和设备地址，不包含配对凭据。请确认文件来自自己。')))return;
     for(const k of prefKeys)if(typeof d.settings[k]==='string'&&d.settings[k].length<50)localStorage[k]=d.settings[k];
     saveDevices(d.devices);appearance.sync();drawTree();toast(uiText('已导入，刷新网页后全部生效'));
    }catch{toast(uiText('无法导入这个文件'));}
   };input.click();
 }));
 return group;
}
document.addEventListener('keydown',e=>{
 if(!key||e.target.matches('input:not([type=checkbox]),textarea,select')||document.querySelector('dialog[open]'))return;
 let fn;
 if(e.ctrlKey||e.metaKey)fn={z:undoLast,t:()=>newTab([]),w:()=>closeTab(),tab:()=>switchTab((tabIndex+1)%tabs.length)}[e.key.toLowerCase()];
 else if(e.altKey)fn={t:()=>newTab([]),w:()=>closeTab(),']':()=>switchTab((tabIndex+1)%tabs.length)}[e.key.toLowerCase()];
 if(fn){e.preventDefault();Promise.resolve().then(fn).catch(fail);}
});
window.addEventListener('storage',e=>{if(prefKeys.includes(e.key)&&e.key!=='theme'){applyOptions();if(key){draw();if(e.key==='hidden')drawTree();}}});
$('devices').onclick=$('otherDevices').onclick=deviceCenter;
window.languageBusy=()=>busy||working||saving||!!currentScan||tasks.some(j=>!terminal(j)||j.comparing);
applyOptions();
boot();
