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
  $('upload').disabled=$('drop').disabled=busy||!writable;
  $('upload').hidden=$('mkdir').hidden=$('drop').hidden=!writable;
}
$('shortcut').onclick=()=>{
  const link=el('a');
  const file=new Blob(['[InternetShortcut]\r\nURL='+location.origin+'/\r\n'],{type:'application/octet-stream'});
  link.href=URL.createObjectURL(file);link.download='近传.url';
  document.body.append(link);link.click();link.remove();
  setTimeout(()=>URL.revokeObjectURL(link.href),5000);
};
function reset(msg=''){
  ++request;key='';sessionStorage.removeItem('key');items=[];path=[{id:'root'}];
  $('files').hidden=$('online').hidden=$('queue').hidden=true;
  $('offline').hidden=$('pair').hidden=false;
  $('code').value='';$('warning').textContent=msg;
  $('code').focus();$('rows').replaceChildren();$('crumb').replaceChildren();
}
async function api(route,headers={}){
  let res;
  try{res=await fetch(route,{method:'POST',headers:{'X-Key':key,...headers},body:''});}
  catch{throw Error('无法连接手机，请检查 Wi-Fi 和共享状态');}
  const result=await res.json();
  if(res.status===401)reset(result.error);
  if(!res.ok)throw Error(result.error||'请求失败');
  return result;
}
$('code').oninput=e=>{
  const digits=e.target.value.replace(/\D/g,'').slice(0,6);
  e.target.value=digits.replace(/^(\d{3})(\d)/,'$1 $2');
};
$('login').onsubmit=async e=>{
  e.preventDefault();const code=$('code').value.replace(/\D/g,'');
  if(code.length!==6){$('warning').textContent='请输入 6 位数字';return;}
  $('connect').disabled=true;
  try{key=(await api('/pair',{'X-Code':code})).key;sessionStorage.setItem('key',key);await openPath(path);}
  catch(err){$('warning').textContent=err.message;}
  finally{$('connect').disabled=false;}
};
$('exit').onclick=()=>{if(!busy||confirm('将中断当前上传，确定断开吗？')){cancel();reset();}};
async function openPath(next){
  const serial=++request;
  $('err').textContent='';$('refresh').disabled=true;
  try{
    const dir=await api('/list',{'X-Id':next[next.length-1].id});
    if(serial!==request)return;
    if(current().id!==next[next.length-1].id)$('search').value='';
    path=next;current().name=dir.name;items=dir.items;
    writable=dir.writable!==false;limit=200;updateControls();
    $('files').hidden=$('online').hidden=false;$('pair').hidden=$('offline').hidden=true;
    $('crumb').replaceChildren();
    path.forEach((d,i)=>{
      if(i)$('crumb').append(' / ');
      const b=el('button','',d.name);b.onclick=()=>openPath(path.slice(0,i+1));$('crumb').append(b);
    });
    draw();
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
const byName=new Intl.Collator('zh-CN',{numeric:true,sensitivity:'base'});
const date=new Intl.DateTimeFormat('zh-CN',{year:'numeric',month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',hour12:false});
function draw(){
  const q=$('search').value.trim().toLowerCase(), rows=document.createDocumentFragment();
  const result=items.filter(e=>e.name.toLowerCase().includes(q));
  result.sort((a,b)=>Number(b.dir)-Number(a.dir)||sign*(sort==='name'?byName.compare(a.name,b.name):a[sort]-b[sort]));
  $('count').textContent=result.length+' 个项目'+(writable?'':' · 请选择可写入的目录');
  $('more').hidden=result.length<=limit;
  if(!result.length)rows.append(el('div','empty',q?'未找到匹配的文件':'文件夹是空的，拖入文件开始传输'));
  for(const f of result.slice(0,limit)){
    const row=el('div','row'),name=el(f.dir?'button':'div','name'+(f.dir?' plain':''));
    if(f.dir){
      name.append(icon('folder'));name.onclick=()=>openPath([...path,f]);
    }else{
      const ext=(f.name.match(/\.([a-z0-9]{1,6})$/i)||['','FILE'])[1].toUpperCase();
      name.append(el('span','file '+(/^(JPG|PNG|JPEG|HEIC|WEBP|GIF)$/.test(ext)?'pic':/^(PDF|PPTX|ZIP)$/.test(ext)?'doc':''),ext.slice(0,4)));
    }
    name.append(el('span','',f.name));
    const action=el('button','plain',f.dir?'打开':'下载');
    action.title=(f.dir?'打开 ':'下载 ')+f.name;
    if(!f.dir)action.prepend(icon('down'));
    action.onclick=()=>f.dir?name.click():download(f.id);
    row.append(name,el('span','',f.dir?'—':size(f.size)),el('span','',f.time?date.format(f.time):'—'),action);
    rows.append(row);
  }
  $('rows').replaceChildren(rows);
}
document.querySelectorAll('[data-sort]').forEach(b=>b.onclick=()=>{
  sign=sort===b.dataset.sort?-sign:1;sort=b.dataset.sort;
  document.querySelectorAll('[data-sort]').forEach(x=>x.textContent=({name:'名称',size:'大小',time:'修改时间'})[x.dataset.sort]+(x===b?(sign===1?' ↑':' ↓'):''));
  draw();
});
$('refresh').onclick=()=>openPath(path);
$('more').onclick=()=>{limit+=200;draw();};
$('search').oninput=()=>{limit=200;draw();};
function download(id){
  const form=el('form');form.method='post';form.action='/download';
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
  try{await api('/mkdir',{'X-Id':current().id,'X-Name':encodeURIComponent(name)});$('search').value='';await openPath(path);}
  catch(err){$('err').textContent=err.message;}
};
function send(file,dir,progress){
  return new Promise((resolve,reject)=>{
    const x=pending=new XMLHttpRequest();
    x.open('POST','/upload');x.responseType='json';
    x.setRequestHeader('X-Key',key);x.setRequestHeader('X-Id',dir);
    x.setRequestHeader('X-Name',encodeURIComponent(file.name));x.setRequestHeader('Content-Type','application/octet-stream');
    x.upload.onprogress=e=>progress(e.loaded);
    x.onload=()=>{
      if(x.status===401){cancelled=true;reset('请重新配对');}
      if(x.status===200&&x.response)resolve(x.response.name);else reject(Error(x.response?.error||'上传失败'));
    };
    x.onerror=()=>reject(Error('传输中断，请检查手机连接和文件名'));
    x.onabort=()=>reject(Error('已取消'));x.send(file);
  });
}
function cancel(){cancelled=true;pending?.abort();}
async function upload(files){
  if(!files.length||busy||!key)return;
  if(!writable){$('err').textContent='请先打开可写入的存储目录';return;}
  busy=true;cancelled=false;
  const dir=current(),total=files.reduce((s,f)=>s+f.size,0);
  let done=0,ok=0;
  $('queue').hidden=false;$('upload').disabled=$('drop').disabled=true;
  $('cancel').textContent='取消上传';$('report').replaceChildren();
  for(const [i,f] of files.entries()){
    if(cancelled)break;
    const progress=n=>{
      const percent=total?Math.floor((done+n)*100/total):0;
      $('meter').value=percent;
      $('progress').textContent='上传到 '+dir.name+' · '+(i+1)+'/'+files.length+' · '+f.name+'  '+percent+'%';
    };
    progress(0);
    try{
      const actual=await send(f,dir.id,progress);ok++;
      if(actual!==f.name)$('report').append(el('div','',f.name+' → '+actual));
    }catch(e){$('report').append(el('div','bad',f.name+' · '+e.message));}
    done+=f.size;pending=null;
  }
  busy=false;updateControls();
  $('progress').textContent=(cancelled?'已取消':'传输结束')+' · '+dir.name+' · 成功 '+ok+'/'+files.length;
  $('cancel').textContent='收起';if(!cancelled)$('meter').value=100;
  if(key&&current().id===dir.id){$('search').value='';await openPath(path);}
}
$('cancel').onclick=()=>{if(busy)cancel();else $('queue').hidden=true;};
$('upload').onclick=$('drop').onclick=()=>$('pick').click();
$('pick').onchange=e=>{upload([...e.target.files]);e.target.value='';};
window.ondragover=e=>{e.preventDefault();if(key&&!busy&&writable)document.body.classList.add('drag');};
window.ondragleave=e=>{if(!e.relatedTarget)document.body.classList.remove('drag');};
window.ondrop=e=>{
  e.preventDefault();document.body.classList.remove('drag');
  if([...e.dataTransfer.items].some(i=>i.webkitGetAsEntry?.()?.isDirectory)){
    $('err').textContent='请选择文件上传，暂不支持直接拖入整个文件夹';return;
  }
  upload([...e.dataTransfer.files]);
};
window.onbeforeunload=e=>{if(busy){e.preventDefault();e.returnValue=true;}};
if(key)openPath(path);
