// 1.5.0: player, queue, tabs and gestures
const svg=d=>`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${d}</svg>`;
const solid=d=>`<svg viewBox="0 0 24 24" fill="currentColor">${d}</svg>`;
const PLAY=solid('<path d="M7 4l13 8-13 8z"/>'),PAUSE=solid('<path d="M6 4h4v16H6zM14 4h4v16h-4z"/>');
function setPlay(on){$('#playBtn').innerHTML=on?PAUSE:PLAY}
const ICONS={prevBtn:solid('<path d="M5 4h3v16H5zM20 4v16L9 12z"/>'),nextBtn:solid('<path d="M16 4h3v16h-3zM4 4l11 8-11 8z"/>'),
shuffleBtn:svg('<path d="M3 7h4l10 10h4M3 17h4l3-3M14 10l3-3h4M18 4l3 3-3 3M18 14l3 3-3 3"/>'),
repeatBtn:svg('<path d="M4 12V9a3 3 0 013-3h13M17 3l3 3-3 3M20 12v3a3 3 0 01-3 3H4M7 21l-3-3 3-3"/>'),
queueBtn:svg('<path d="M4 6h16M4 12h16M4 18h9"/>'),sleepBtn:svg('<path d="M20 14A8 8 0 1110 4a7 7 0 0010 10z"/>'),
likeCurrent:svg('<path d="M12 20s-8-5-8-11a4.5 4.5 0 018-2.8A4.5 4.5 0 0120 9c0 6-8 11-8 11z"/>'),
fullClose:svg('<path d="M6 9l6 6 6-6"/>')};
for(const id in ICONS)$('#'+id).innerHTML=ICONS[id];setPlay(false);

let repeatMode=0,base=[],listId=null;
const byId=id=>tracks.find(t=>t.id===id), shuffled=a=>{for(let i=a.length-1;i>0;i--){const j=Math.random()*(i+1)|0;[a[i],a[j]]=[a[j],a[i]]}return a};
const pos=()=>queue.indexOf(tracks[current]?.id);
function setContext(ids,start){base=[...ids];queue=shuffle?[start,...shuffled(ids.filter(x=>x!==start))]:[...ids]}
function playFrom(ids,id){setContext(ids,id);current=-1;playId(id)}
function toggleShuffle(){shuffle=!shuffle;$('#shuffleBtn').classList.toggle('active',shuffle);
 const id=tracks[current]?.id;if(queue.length&&id){if(shuffle){base=[...queue];queue=[id,...shuffled(queue.filter(x=>x!==id))]}else if(base.length)queue=[...base]}
 toast(shuffle?'پخش تصادفی روشن':'پخش تصادفی خاموش')}
next=function(auto){if(resultAt>=0&&results.length)return playResult((resultAt+1)%results.length);
 if(!queue.length)setContext(tracks.map(t=>t.id),tracks[current]?.id||tracks[0]?.id);
 let i=pos()+1;if(i>=queue.length){if(auto&&!repeatMode)return setPlay(false);i=0}if(queue[i]){current=-1;playId(queue[i])}};
prev=function(){if(resultAt>=0&&results.length)return playResult((resultAt-1+results.length)%results.length);
 if(audio.currentTime>3||pos()<=0){audio.currentTime=0;return}const id=queue[pos()-1];current=-1;playId(id)};
const ended=()=>{if(repeatMode===2){audio.currentTime=0;audio.play()}else next(true)};audio.onended=ended;
$('#nextBtn').onclick=()=>next();$('#prevBtn').onclick=()=>prev();$('#shuffleBtn').onclick=toggleShuffle;
$('#repeatBtn').onclick=()=>{repeatMode=(repeatMode+1)%3;repeat=repeatMode===2;const b=$('#repeatBtn');b.classList.toggle('active',repeatMode>0);b.classList.toggle('one',repeatMode===2);toast(['تکرار خاموش','تکرار صف','تکرار همین آهنگ'][repeatMode])};
if('mediaSession' in navigator){navigator.mediaSession.setActionHandler('nexttrack',()=>next());navigator.mediaSession.setActionHandler('previoustrack',()=>prev())}

const baseStart=startTrack;
startTrack=function(t){baseStart(t);const el=$('#miniArt'),i=tracks.indexOf(t);el.style.background=t.art?`center/cover url("${encodeURI(t.art)}")`:art(i);el.textContent=t.art?'':'♫'};
const baseUpdate=updatePlayer;updatePlayer=function(){const a=$('#miniArt').style.background;baseUpdate();if(tracks[current]?.art)$('#miniArt').style.background=a};
audio.addEventListener('timeupdate',()=>$('#player').style.setProperty('--p',(audio.currentTime/audio.duration*100||0)+'%'));

function showQueue(){const now=pos();modal(`<h3>صف پخش</h3><div class="q">${queue.map((id,i)=>{const t=byId(id);return t&&i>=now?`<div class="q-row ${i===now?'on':''}" data-q="${i}"><span class="q-art" style="background:${art(tracks.indexOf(t))}">♫</span><span class="q-name"><b>${safe(t.title)}</b><small>${safe(t.artist)}</small></span>${i===now?'':'<button data-up>↑</button><button data-del>×</button>'}</div>`:''}).join('')||'<p>صف خالی است.</p>'}</div><div class="modal-actions"><button class="secondary-btn" id="qClear">پاک‌کردن بعدی‌ها</button></div>`);
 $$('[data-q]').forEach(r=>r.onclick=e=>{const i=+r.dataset.q;if(e.target.closest('[data-del]'))queue.splice(i,1);else if(e.target.closest('[data-up]')){if(i>now+1)[queue[i-1],queue[i]]=[queue[i],queue[i-1]]}else{current=-1;playId(queue[i])}showQueue()});
 $('#qClear').onclick=()=>{queue.splice(now+1);showQueue()}}
$('#queueBtn').onclick=showQueue;

// tapping a row queues the list it belongs to
$('#viewRoot').addEventListener('click',e=>{const r=e.target.closest('[data-row]');if(!r||e.target.closest('[data-act]'))return;const id=r.dataset.row;if(tracks[current]?.id!==id)setContext($$('#viewRoot [data-row]').map(x=>x.dataset.row),id)},true);

const baseOpen=openPlaylist;openPlaylist=function(id){listId=id;baseOpen(id);addPlayAll()};
const baseRender=render;render=function(){if(activeView==='playlist'&&playlists.some(p=>p.id===listId))return openPlaylist(listId);baseRender();
 if(activeView==='library'){$('#viewRoot .page-sub').insertAdjacentHTML('afterend',`<div class="chips">${playlists.map(p=>`<button data-pl="${p.id}">${safe(p.name)}</button>`).join('')}<button id="chipNew">＋ پلی‌لیست</button></div>`);$$('[data-pl]').forEach(b=>b.onclick=()=>openPlaylist(b.dataset.pl));$('#chipNew').onclick=newPlaylist}
 addPlayAll();$$('.tabbar button').forEach(b=>b.classList.toggle('on',b.dataset.tab===activeView))};
function addPlayAll(){if(!['library','favorites'].includes(activeView))return;const ids=$$('#viewRoot [data-row]').map(x=>x.dataset.row);if(!ids.length)return;
 $('#viewRoot .track-list').insertAdjacentHTML('beforebegin','<div class="toolbar"><button class="primary-btn" id="allPlay">پخش همه</button><button class="secondary-btn" id="allMix">پخش تصادفی</button></div>');
 $('#allPlay').onclick=()=>playFrom(ids,ids[0]);$('#allMix').onclick=()=>{if(!shuffle)toggleShuffle();playFrom(ids,ids[Math.random()*ids.length|0])}}

const TABS=[['home','⌂','خانه'],['search','⌕','جست‌وجو'],['library','▤','کتابخانه'],['favorites','♡','علاقه‌ها'],['settings','⚙','تنظیمات']];
document.body.insertAdjacentHTML('beforeend',`<nav class="tabbar">${TABS.map(([v,i,n])=>`<button data-tab="${v}"><i>${i}</i>${n}</button>`).join('')}</nav>`);
$$('.tabbar button').forEach(b=>b.onclick=()=>navigate(b.dataset.tab));
$('.top-logo').insertAdjacentHTML('beforeend',`<small>v${APP_VERSION}</small>`);
$('#player').insertAdjacentHTML('beforeend',`<small class="full-ver">MusicBox v${APP_VERSION}</small>`);

const openFull=()=>$('#player').classList.add('full'),closeFull=()=>$('#player').classList.remove('full');
$('.now-playing').addEventListener('click',e=>{if(!e.target.closest('button'))setTimeout(openFull)});
function swipe(el,fn){let x,y,t;el.addEventListener('touchstart',e=>{t=e.target;x=e.touches[0].clientX;y=e.touches[0].clientY},{passive:true});
 el.addEventListener('touchend',e=>{if(t.closest('input,select,.cards-grid,.chips'))return;const dx=e.changedTouches[0].clientX-x,dy=e.changedTouches[0].clientY-y;if(Math.max(Math.abs(dx),Math.abs(dy))>60)fn(dx,dy)},{passive:true})}
swipe($('.main-content'),(dx,dy)=>{if(Math.abs(dx)<Math.abs(dy)*1.5)return;const i=TABS.findIndex(x=>x[0]===activeView),n=TABS[i+(dx>0?1:-1)];if(i>=0&&n)navigate(n[0])});
swipe($('#player'),(dx,dy)=>{if(Math.abs(dy)>Math.abs(dx)){dy<0?openFull():closeFull()}else dx<0?next():prev()});
render();
