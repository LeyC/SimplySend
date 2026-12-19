'use strict';
const running=new Set();
const parallel=()=>Math.max(1,Math.min(8,parseInt(localStorage.parallel,10)||3));
function parallelBox(){
 const row=el('label','inline',uiText('并发传输数')),ctrl=el('select');ctrl.className='parallel';
 for(let n=1;n<=8;n++)ctrl.add(new Option(uiText.count(n,' 个任务')+({1:uiText(' · 稳定'),3:uiText(' · 均衡'),5:uiText(' · 高速')}[n]||''),n));
 ctrl.value=parallel();
 ctrl.onchange=()=>{localStorage.parallel=ctrl.value;hostWindow.pump();};
 row.append(ctrl);return row;
}
async function reviewUploads(files,dest,mode){
 const listing=await api('/list',idOf(dest));
 if(!listing.writable)throw Error(uiText('当前目录不可写'));
 const required=files.reduce((n,f)=>n+(f.size||0),0);
 if(listing.total&&required>listing.free)throw Error(uiText('可用空间不足。需要 ')+size(required)+uiText('，剩余 ')+size(listing.free));
 if(mode!=='replace')return true;
 const names=new Map(listing.items.map(i=>[i.name.toLowerCase(),i]));
 const hits=files.filter(f=>!f.webkitRelativePath&&names.has(f.name.toLowerCase()));
 if(!hits.length&&!files.some(f=>f.webkitRelativePath))return true;
 const list=el('div','conflicts');
 for(const f of hits.slice(0,100)){
  const old=names.get(f.name.toLowerCase()),r=el('div','conflict');
  r.append(el('b','',f.name),el('div','',uiText('手机原件 · ')+size(old.size)+' · '+fmt(old.time)),el('div','',uiText('电脑新版 · ')+size(f.size)+' · '+fmt(f.lastModified)));list.append(r);
 }
 return new Promise(resolve=>{
   const close=()=>resolve(false);
   const ok=button(uiText('确认替换'),()=>{$('panel').removeEventListener('close',close);$('panel').close();resolve(true);},'primary');
   panel(uiText('同名文件处理'),el('p','',uiText('发现 ')+uiText.count(hits.length,' 个同名文件。已选择替换模式，包含子目录内的同名文件。旧版移入回收站。')),list,ok);
   $('panel').addEventListener('close',close,{once:true});
 });
}
function freezeJob(j,flag,silent=false){
 if(flag&&!j.paused){j.pausedAt=performance.now();j.paused=true;j.xhr?.abort();}
 else if(!flag&&j.paused){
  held=false;j.paused=false;j.waited=(j.waited||0)+performance.now()-(j.pausedAt||performance.now());
 }
 if(!silent){renderTasks();pump();}
}
function killJob(j){j.cancelled=true;j.paused=false;j.xhr?.abort();j.ctrl?.abort();}
function cancel(){cancelled=true;pause=false;pending?.abort();for(const j of running)killJob(j);}
function sendBlock(dir,id,blob,offset,progress,j,last){
 return new Promise((resolve,reject)=>{
  const x=new XMLHttpRequest();if(j)j.xhr=x;else pending=x;
  x.open('POST','/chunk');x.responseType='json';x.timeout=last?600000:180000;
  for(const [k,v] of Object.entries({'X-Key':key,'X-Id':dir,'X-Job':id,'X-Offset':offset}))x.setRequestHeader(k,v);
  x.upload.onprogress=e=>progress(offset+e.loaded);
  x.onload=()=>x.status===200&&x.response?resolve(x.response):reject(Error(uiText(x.response?.error)||uiText('上传未完成')));
  x.onerror=x.ontimeout=x.onabort=()=>reject(Error(uiText('传输中断')));x.send(blob);
 });
}
async function transfer(file,dir,progress,mode,j,guard){
 const id=Array.from(crypto.getRandomValues(new Uint8Array(16)),n=>n.toString(16).padStart(2,'0')).join('');
 const checksum=await hashFile(file,j);
 const h={'X-Id':dir,'X-Job':id,'X-Name':encodeURIComponent(file.name),'X-Size':file.size,'X-Policy':mode,'X-SHA256':checksum};
 if(guard){
  if(guard.source!==checksum)throw Error(uiText('同步时文件发生变化，已跳过'));
  h['X-Sync-Base']=guard.dest||'new';
 }
 if(j)j.checksum=checksum;
 let info,attempt=0;
 try{
  for(;;){
   await checkPause(j);
   try{
    if(!info)info=await api('/begin',h);
    if(info.done)return info;
    await checkPause(j);
    const offset=info.offset,chunk=file.slice(offset,offset+4194304);
    if(j)j.phase=uiText('上传中');
    info=await sendBlock(dir,id,chunk,offset,progress,j,offset+chunk.size===file.size);
    attempt=0;
    if(info.done)return info;
   }catch(e){
    info=null;
    if(j?j.cancelled||j.paused:cancelled||pause)continue;
    if(!key||![uiText('传输中断'),uiText('无法连接手机，请检查 Wi-Fi 和共享状态')].includes(e.message))throw e;
    if(++attempt>3){
      if(!j)throw e;
      j.phase=uiText('等待网络恢复');freezeJob(j,true);attempt=0;
      toast(uiText('连接中断，恢复网络后请点继续'));continue;
    }
    if(j){j.phase=uiText('等待重试 ')+attempt+'/3';updateLine(j);}
    await sleep(800*attempt);
   }finally{if(j)j.xhr=null;else pending=null;}
  }
 }finally{
  if(!info?.done&&key)try{await api('/abort',{'X-Id':dir,'X-Job':id});}catch{}
 }
}
function readyToStart(t){
 if(t.state!==uiText('等待')||t.paused)return false;
 if(!t.file)return true;
 const dest=JSON.stringify([t.dest.id,t.parts,t.file.name]).toLowerCase();
 return ![...running].some(r=>r.file&&JSON.stringify([r.dest.id,r.parts,r.file.name]).toLowerCase()===dest);
}
function pump(){
 if(held||!key||isRight)return;
 if(working){clearTimeout(pump.delay);pump.delay=setTimeout(pump,300);return;}
 let j;
 while(running.size<parallel()&&(j=tasks.find(readyToStart))){
  running.add(j);busy=true;activeTask||=j;
  Object.assign(j,{state:uiText('传输中'),loaded:0,verified:false,started:performance.now(),waited:0,phase:j.file?uiText('准备上传'):uiText('下载中')});
  $('queue').hidden=false;$('pause').hidden=false;$('cancel').textContent=uiText('取消当前');$('report').replaceChildren();
  executeTransfer(j,generation);
 }
 renderTasks();
}
async function executeTransfer(j,gen){
 try{
  if(j.file){
   const dest=await ensure(j.dest.id,j.parts,j.cache);
   await checkPause(j);
   if(!j.file.emptyDir){
    const r=await transfer(j.file,dest,n=>signal(j,n),j.mode,j);
    if(r.skipped)j.state=uiText('已跳过');else{j.verified=true;j.name=r.name;}
   }
  }else await fetchVerified(j);
  if(j.state!==uiText('已跳过'))j.state=uiText('完成');
 }catch(e){j.state=j.cancelled?uiText('已取消'):uiText('失败');j.failed=j.cancelled?'':e.message;}
 finally{
  running.delete(j);activeTask=running.values().next().value||null;busy=running.size>0;
 }
 if(gen!==generation)return;
 if(j.state===uiText('完成'))try{recordTransfer(j);}catch{}
 if(j.file)folderSizes.clear();
 pump();
 if(!busy){
  $('pause').hidden=true;$('cancel').textContent=uiText('收起');$('meter').value=j.state===uiText('完成')?100:0;
  const ok=tasks.filter(t=>t.state===uiText('完成')).length,failed=tasks.filter(t=>t.state===uiText('失败')).length;
  $('progress').textContent=uiText('完成 ')+uiText.count(ok,' 项')+(failed?uiText(' · 失败 ')+uiText.count(failed,' 项'):'')+'  ·  '+j.name+' · '+j.state+(j.verified?uiText(' · SHA-256 一致'):'')+(j.failed?' · '+j.failed:'');
  if(tasks.every(terminal)){
   chime();
   if(localStorage.notice==='yes'&&window.Notification?.permission==='granted'){
    try{new Notification(uiText('简传 · 传输已结束'),{body:uiText('完成 ')+uiText.count(ok,' 项，失败 ')+uiText.count(failed,' 项'),icon:document.querySelector('.brandIcon').src});}catch{}
   }
  }
  if(tasks.some(t=>t.file)){
   if(!view&&tasks.some(t=>t.dest?.id===current().id))await openPath(path);
   if(isDual())await otherPane()?.refreshAfterEdit?.();
  }
 }
}
