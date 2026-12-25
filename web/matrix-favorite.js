'use strict';
/* INSFAV favorites adapter: keeps the existing renderer, AMOLED layout and bridge. */
(()=>{
 const baseEvent=window.nativeEvent;
 let snapshot=null,users=new Set(),favoriteOnly=false,viewerUser='',viewerToken='',hold=null,refreshQueued=false;
 const request=(command,data)=>{if(window.Android?.request)window.Android.request(JSON.stringify({command,...data}));};
 try{
  const bridge=window.Android?.request;
  if(typeof bridge==='function')window.Android.request=raw=>{try{const value=JSON.parse(raw);if(value.command==='view-remote'){viewerUser=value.user;viewerToken=value.token;}else if(value.command==='view-closed'){viewerToken='';}}catch(_){}return bridge.call(window.Android,raw);};
 }catch(_){}
 const currentUser=()=>{const match=document.getElementById('viewer-caption')?.textContent.match(/^@([a-z0-9._]+)/i);return match?match[1].toLowerCase():viewerUser;};
 const update=()=>{
  const filter=document.getElementById('favorites-filter');
  if(filter){filter.classList.toggle('active',favoriteOnly);filter.setAttribute('aria-pressed',String(favoriteOnly));}
  for(const avatar of document.querySelectorAll('.matrix-row .avatar'))avatar.classList.toggle('is-favorite',users.has(avatar.dataset.user));
  const name=currentUser(),viewer=document.getElementById('viewer-favorite');
  if(viewer){const active=!!name&&users.has(name);viewer.classList.toggle('selected',active);viewer.setAttribute('aria-pressed',String(active));viewer.setAttribute('aria-label',active?'Remove from favorites':'Add to favorites');}
 };
 const filteredSnapshot=()=>{
  if(!snapshot?.raw)return null;
  try{
   const parsed=InsfavCore.parseDocument(snapshot.raw);
   const groups=parsed.collections.map(group=>({...group,items:group.items.filter(item=>users.has(InsfavCore.normalize(item.pageId)))})).filter(group=>group.items.length);
   const raw=Array.isArray(parsed.original)?JSON.stringify(groups):JSON.stringify({...parsed.original,favorite_page_pref:groups});
   return {...snapshot,raw,favoriteUsers:[...users]};
  }catch(_){return null;}
 };
 const showCurrent=()=>{
  if(!snapshot)return;
  const data=favoriteOnly?filteredSnapshot():{...snapshot,favoriteUsers:[...users]};
  if(data)baseEvent('bootstrap',data);
  update();
 };
 window.nativeEvent=(event,data)=>{
  if((event==='bootstrap'||event==='imported')&&data){snapshot={...data};users=new Set(data.favoriteUsers||[]);}
  else if(event==='favorites'&&data){users=new Set(data.users||[]);if(snapshot)snapshot={...snapshot,favoriteUsers:[...users]};}
  const result=baseEvent(event,data);
  if(event==='bootstrap'||event==='imported'||event==='favorites'){
   if(favoriteOnly&&(event==='bootstrap'||event==='favorites'||event==='imported'))showCurrent();
   else update();
  }
  return result;
 };
 const nav=document.querySelector('.nav-container');
 if(nav&&!document.getElementById('favorites-filter')){
  const button=document.createElement('button');button.id='favorites-filter';button.className='favorite-filter-btn';button.type='button';button.setAttribute('aria-label','Favorite accounts');button.setAttribute('aria-pressed','false');
  button.innerHTML='<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21l7.78-7.55 1.06-1.06a5.5 5.5 0 0 0 0-7.78Z"/></svg>';
  button.addEventListener('click',()=>{favoriteOnly=!favoriteOnly;showCurrent();});
  nav.insertBefore(button,nav.querySelector('.search-box'));
 }
 const viewer=document.getElementById('viewer');
 if(viewer&&!document.getElementById('viewer-favorite')){
  const button=document.createElement('button');button.id='viewer-favorite';button.type='button';button.setAttribute('aria-label','Add to favorites');button.setAttribute('aria-pressed','false');
  button.innerHTML='<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21l7.78-7.55 1.06-1.06a5.5 5.5 0 0 0 0-7.78Z"/></svg>';
  button.addEventListener('click',()=>{const user=currentUser();if(user)request('favorite-set',{user,favorite:!users.has(user),token:viewerToken});});
  viewer.append(button);
 }
 const scheduleUpdate=()=>{if(refreshQueued)return;refreshQueued=true;requestAnimationFrame(()=>{refreshQueued=false;update();});};
 new MutationObserver(scheduleUpdate).observe(document.getElementById('list'),{childList:true,subtree:true});
 if(viewer)new MutationObserver(()=>{if(!viewer.hidden){viewerUser=currentUser();scheduleUpdate();}}).observe(viewer,{attributes:true,attributeFilter:['hidden']});
 const cancel=()=>{if(!hold)return;clearTimeout(hold.timer);hold.button._favoriteTriggered=false;hold=null;};
 document.addEventListener('pointerdown',event=>{
  const button=event.target.closest?.('.matrix-row .avatar');if(!button)return;
  cancel();if(event.pointerType==='mouse'&&event.button!==0)return;
  const user=button.dataset.user;if(!user)return;
  button._favoriteTriggered=false;
  const active={button,user,pointerId:event.pointerId,x:event.clientX,y:event.clientY,timer:0};
  active.timer=setTimeout(()=>{
   if(!button.isConnected||hold!==active)return;
   button._favoriteTriggered=true;button.classList.remove('favorite-confirm');void button.offsetWidth;button.classList.add('favorite-confirm');
   request('favorite-add-matrix',{user});setTimeout(()=>button.classList.remove('favorite-confirm'),850);
  },1000);hold=active;
 },true);
 document.addEventListener('pointermove',event=>{if(hold&&hold.pointerId===event.pointerId&&Math.hypot(event.clientX-hold.x,event.clientY-hold.y)>18)cancel();},true);
 document.addEventListener('pointerup',event=>{if(hold&&hold.pointerId===event.pointerId){clearTimeout(hold.timer);hold=null;}},true);
 document.addEventListener('pointercancel',event=>{if(hold&&hold.pointerId===event.pointerId)cancel();},true);
 document.addEventListener('click',event=>{const button=event.target.closest?.('.matrix-row .avatar');if(button?._favoriteTriggered){event.preventDefault();event.stopImmediatePropagation();button._favoriteTriggered=false;}},true);
 update();
})();
