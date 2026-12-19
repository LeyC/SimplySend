'use strict';
const $=id=>document.getElementById(id),el=(tag,cls='',text='')=>{
  const node=document.createElement(tag);node.className=cls;node.textContent=text;return node;
};
const icon=name=>{
  const ns='http://www.w3.org/2000/svg',svg=document.createElementNS(ns,'svg'),ref=document.createElementNS(ns,'use');
  ref.setAttribute('href','#'+name);svg.append(ref);return svg;
};
let key=sessionStorage.getItem('key')||'', path=[{id:'root'}], items=[], sort='name', sign=1, pending=null, busy=false, cancelled=false, request=0;
const current=()=>path[path.length-1];
let writable=true,limit=200;
function updateControls(){
  $('upload').disabled=$('drop').disabled=!writable;
  $('upload').hidden=$('mkdir').hidden=$('drop').hidden=!writable;
  $('uploadDir').hidden=!writable;$('uploadDir').disabled=false;
}
$('shortcut').onclick=()=>{
  const link=el('a');
  const file=new Blob(['[InternetShortcut]\r\nURL='+location.origin+'/\r\n'],{type:'application/octet-stream'});
  link.href=URL.createObjectURL(file);link.download=uiText('简传.url');
  document.body.append(link);link.click();link.remove();
  setTimeout(()=>URL.revokeObjectURL(link.href),5000);
};
function reset(msg=''){
  resetWorkspace();
  $('panel').close();$('menu').hidden=true;selection.clear();clipboard=null;ticket='';scanId++;
  ++request;key='';sessionStorage.removeItem('key');items=[];path=[{id:'root'}];
  $('files').hidden=$('exit').hidden=$('online').hidden=$('queue').hidden=true;
  $('offline').hidden=$('pair').hidden=false;
  $('code').value='';$('warning').textContent=msg;
  $('code').focus();$('rows').replaceChildren();$('crumb').replaceChildren();
}
async function api(route,headers={},body=''){
  let res;
  try{res=await fetch(route,{method:'POST',headers:{'X-Key':key,'X-Id':'root',...headers},body});}
  catch{throw Error(uiText('无法连接手机，请检查 Wi-Fi 和共享状态'));}
  const result=await res.json();
  if(result.error)result.error=uiText(result.error);
  if(route==='/archiveStatus'&&result.step)result.step=uiText(result.step);
  if(route==='/history'&&result.text)result.text=uiText.history(result.text);
  if(route==='/list'&&result.storageLabel)result.name=uiText(result.name);
  if(res.status===401)reset(result.error);
  if(!res.ok)throw Error(result.error||uiText('请求失败'));
  return result;
}
$('code').oninput=e=>{
  const digits=e.target.value.replace(/\D/g,'').slice(0,6);
  e.target.value=digits.replace(/^(\d{3})(\d)/,'$1 $2');
};
$('login').onsubmit=async e=>{
  e.preventDefault();const code=$('code').value.replace(/\D/g,'');
  if(code.length!==6){$('warning').textContent=uiText('请输入 6 位数字');return;}
  $('connect').disabled=true;
  try{await pair({'X-Code':code,'X-Remember':$('remember').value});}
  catch(err){$('warning').textContent=err.message;}
  finally{$('connect').disabled=false;}
};
$('exit').onclick=async()=>{if(!(busy||working||activeTask)||confirm(uiText('将中断当前传输，确定断开吗？'))){cancel();localStorage.removeItem('trusted');try{await api('/disconnect');}catch{}reset();}};
async function openPath(next,opts={}){
  scanId++;
  rememberPosition();
  const serial=++request;
  $('err').textContent='';$('refresh').disabled=true;
  try{
    const dir=await api('/list',{'X-Id':next[next.length-1].id});
    if(serial!==request)return;
    if(current().id!==next[next.length-1].id)$('search').value='';
    path=next;Object.assign(current(),{name:dir.name,dir:true,time:dir.time,mutable:dir.writable});items=dir.items;
    writable=dir.writable!==false;limit=200;updateControls();
    $('files').hidden=$('exit').hidden=$('online').hidden=false;$('pair').hidden=$('offline').hidden=true;
    $('crumb').replaceChildren();
    path.forEach((d,i)=>{
      if(i)$('crumb').append(' / ');
      const b=el('button','',d.name);b.onclick=()=>openPath(path.slice(0,i+1));$('crumb').append(b);
    });
    showDirectory(dir);entered(opts);enteredTab(opts);draw();restorePosition(opts);
  }catch(e){
    if(serial!==request)return;
    if($('files').hidden)reset(e.message);else $('err').textContent=e.message;
  }finally{if(serial===request||!key)$('refresh').disabled=false;}
}
function size(n){
  if(n<0)return '—';
  let u=0;while(n>=1024&&u<4){n/=1024;u++;}
  return (u?n.toFixed(1):n)+' '+['B','KB','MB','GB','TB'][u];
}
const byName=new Intl.Collator(uiText.locale,{numeric:true,sensitivity:'base'});
const date=new Intl.DateTimeFormat(uiText.locale,{year:'numeric',month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',hour12:false});
document.querySelectorAll('[data-sort]').forEach(b=>b.onclick=()=>{
  sign=sort===b.dataset.sort?-sign:1;sort=b.dataset.sort;
  document.querySelectorAll('[data-sort]').forEach(x=>x.firstChild.textContent=({name:uiText('名称'),size:uiText('大小'),time:uiText('修改时间')})[x.dataset.sort]+(x===b?(sign===1?' ↑':' ↓'):''));
  draw();
});
$('refresh').onclick=()=>{folderSizes.clear();invalidateTree();return openPath(path);};
$('more').onclick=()=>{limit+=200;draw();};
$('search').oninput=()=>{limit=200;draw();};
function nativeDownload(id,zipped=false){
  const form=el('form');form.method='post';form.action=zipped?'/zip':'/download';
  for(const [k,v] of Object.entries({key,id})){
    const input=el('input');input.type='hidden';input.name=k;input.value=v;form.append(input);
  }
  document.body.append(form);form.submit();form.remove();
}
$('mkdir').onclick=()=>{$('folderName').value='';$('dialog').showModal();};
$('dismiss').onclick=()=>$('dialog').close();
$('folderForm').onsubmit=async e=>{
  e.preventDefault();const name=$('folderName').value.trim();if(!name)return;
  $('dialog').close();
  try{const folder=await api('/mkdir',{'X-Id':current().id,'X-Name':encodeURIComponent(name)});beginUndo('mkdir');if(folder.undo)undoBatch.push({token:folder.undo});$('search').value='';await openPath(path,{select:folder.id});}
  catch(err){$('err').textContent=err.message;}
};

