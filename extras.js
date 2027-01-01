// 1.6.0: network guard, smart mix, play stats, resume
const live=new Set(),rawFetch=window.fetch.bind(window);let used=0,netTimer;
const size=n=>n>1048576?(n/1048576).toFixed(1)+' MB':Math.round(n/1024)+' KB';
const saver=()=>localStorage.getItem('mb-saver')==='1';
document.body.insertAdjacentHTML('beforeend','<div id="net" hidden><span id="netText"></span><button id="netStop">قطع</button></div>');
function netShow(text){$('#netText').textContent=text;$('#net').hidden=false}
function netHide(){if(!live.size){clearInterval(netTimer);$('#net').hidden=true}}
// every fetch to another site: visible, cancellable, aborted after 15s without data
window.fetch=async(u,o={})=>{if(new URL(u,location.href).origin===location.origin)return rawFetch(u,o);
 const c=new AbortController();let got=0,last=Date.now();const start=last;live.add(c);clearInterval(netTimer);
 netTimer=setInterval(()=>{if([...live].length)netShow(`در حال دریافت · ${size(got)} · ${size(got/Math.max(1,(Date.now()-start)/1000))}/s`);if(Date.now()-last>15000){c.abort();toast('شبکه جواب نداد؛ درخواست قطع شد')}},1000);
 netShow('در حال اتصال…');
 try{const r=await rawFetch(u,{...o,signal:c.signal});const parts=[];
  if(r.body){const rd=r.body.getReader();for(;;){const{done,value}=await rd.read();if(done)break;parts.push(value);got+=value.length;used+=value.length;last=Date.now()}}
  return new Response(parts.length?new Blob(parts,{type:r.headers.get('content-type')||''}):null,{status:r.status,headers:r.headers})}
 finally{live.delete(c);netHide()}};
let searchNo=0;
const cancelNet=()=>{searchNo++;live.forEach(c=>c.abort())};
$('#netStop').onclick=()=>{cancelNet();if(/^https?:/.test(audio.getAttribute('src')||'')){audio.pause();audio.removeAttribute('src');audio.load()}stopYT();clearTimeout(stuck);$('#net').hidden=true;const l=$('#onlineResults .loading-line');if(l)l.textContent='جست‌وجو لغو شد';toast('دریافت اینترنت قطع شد')};
searchOnline=async function(){const q=$('#searchInput')?.value.trim();if(!q)return toast('نام آهنگ یا خواننده را وارد کن');
 cancelNet();const no=searchNo;lastQuery=q;results=[];resultAt=-1;$('#onlineResults').innerHTML='<div class="loading-line">در حال جست‌وجو…</div>';
 const limit=setTimeout(()=>{if(no===searchNo)live.forEach(c=>c.abort())},12000);
 try{const found=await SOURCES[source](encodeURIComponent(q));if(no!==searchNo)return;results=found.map(r=>({...r,id:uid(),album:'آنلاین',kind:'online'}));showResults()}
 catch(e){const out=$('#onlineResults');if(no===searchNo&&out)out.innerHTML=`<p class="error-note">${e.message==='nokey'?'کلید YouTube وارد نشده':'جست‌وجو ناموفق یا خیلی کند بود. دوباره بزن یا منبع دیگری انتخاب کن.'}</p>`}
 finally{clearTimeout(limit)}};
// streaming: tell the person when it is buffering or stuck
let stuck;
audio.addEventListener('waiting',()=>{if(!/^https?:/.test(audio.src))return;netShow('در حال بافر…');clearTimeout(stuck);stuck=setTimeout(()=>netShow('پخش آنلاین گیر کرده است'),10000)});
['playing','pause','emptied','error'].forEach(n=>audio.addEventListener(n,()=>{clearTimeout(stuck);netHide()}));
const yt=playYT;playYT=t=>{if(saver()&&!confirm('YouTube ویدیو هم دریافت می‌کند و حجم زیادی مصرف می‌کند. پخش شود؟'))return;yt(t)};
if(saver())audio.preload='none';

const stats=JSON.parse(localStorage.getItem('mb-stats')||'{}');
const st=id=>stats[id]||(stats[id]={p:0,s:0,last:0}),saveStats=()=>localStorage.setItem('mb-stats',JSON.stringify(stats));
let heardId=null,counted=false;
audio.addEventListener('timeupdate',()=>{const t=tracks[current];if(!t||resultAt>=0)return;
 if(t.id!==heardId){heardId=t.id;counted=false}
 if(!counted&&audio.currentTime>Math.min(30,(audio.duration||60)/2)){counted=true;st(t.id).p++;st(t.id).last=Date.now();saveStats()}
 if(audio.currentTime>1)localStorage.setItem('mb-last',JSON.stringify({id:t.id,at:audio.currentTime}))});
const nx=next;next=auto=>{const t=tracks[current];if(!auto&&t&&!counted&&audio.currentTime>2){st(t.id).s++;saveStats()}nx(auto)};
$('#nextBtn').onclick=()=>next();

// artists come from the title too: local files have no real artist tag
function artistsOf(t){const own=/فایل محلی|نامشخص/.test(t.artist||'')?'':t.artist||'';
 const m=t.title.split(/\s[–—-]\s/),feat=(t.title.match(/(?:feat\.?|ft\.?)\s+([^)\]]+)/i)||[])[1]||'';
 return [...new Set([own,m.length>1?m[0]:'',feat].join(',').toLowerCase().split(/\s*(?:,|&|\band\b|\bfeat\.?\s|\bft\.?\s|،)\s*/).map(x=>x.replace(/[()\[\]]/g,'').trim()).filter(x=>x.length>1))]}
function buildMix(seed){const fav=new Set(state.favorites),info=new Map(tracks.map(t=>[t.id,artistsOf(t)]));
 // artists that appear together on a song are treated as related
 const near=new Set(seed?info.get(seed.id):[]);const core=new Set(near);info.forEach(a=>{if(a.some(x=>core.has(x)))a.forEach(x=>near.add(x))});
 const liked=new Set();tracks.forEach(t=>{if(fav.has(t.id)||st(t.id).p>2)info.get(t.id).forEach(a=>liked.add(a))});
 const pool=tracks.map(t=>{const s=st(t.id),a=info.get(t.id);let v=Math.random()*2+Math.min(s.p,10)*.4-Math.min(s.s,5)*.8+(fav.has(t.id)?2:0)+(a.some(x=>liked.has(x))?1.5:0);
  if(seed){v+=a.filter(x=>core.has(x)).length*6+(a.some(x=>near.has(x))?3:0)+(t.genre&&t.genre===seed.genre?3:0)+(t===seed?100:0)}
  if(Date.now()-s.last<36e5&&t!==seed)v-=3;return{t,v,a:a[0]||t.id}}).sort((x,y)=>y.v-x.v);
 const out=[],count={},titles=new Set();let prev;
 while(out.length<25&&pool.length){let i=pool.findIndex(x=>x.a!==prev&&(count[x.a]||0)<4);if(i<0)i=0;const x=pool.splice(i,1)[0],k=x.t.title.toLowerCase();if(titles.has(k))continue;titles.add(k);out.push(x.t.id);count[x.a]=(count[x.a]||0)+1;prev=x.a}
 return out}
function saveMix(name,ids){if(!ids.length)return toast('هنوز آهنگ کافی نیست');let p=playlists.find(x=>x.name===name);if(!p){p={id:uid(),name,ids};playlists.push(p)}p.ids=ids;persist();closeModal();openPlaylist(p.id)}
createSmartPlaylist=function(){if(tracks.length<2)return toast('حداقل دو آهنگ اضافه کن');
 modal('<h3>میکس هوشمند</h3><div class="mixes"><button data-mix="now">شبیه آهنگ فعلی</button><button data-mix="me">مخصوص سلیقهٔ من</button><button data-mix="top">بیشترین پخش</button><button data-mix="new">کمتر شنیده‌شده</button></div>');
 $$('[data-mix]').forEach(b=>b.onclick=()=>{const k=b.dataset.mix,seed=tracks[current];if(k==='now'&&!seed)return toast('اول یک آهنگ پخش کن');
  const ids=k==='now'?buildMix(seed):k==='me'?buildMix():[...tracks].filter(t=>k==='top'?st(t.id).p:true).sort((a,b)=>k==='top'?st(b.id).p-st(a.id).p:st(a.id).p-st(b.id).p||Math.random()-.5).slice(0,25).map(t=>t.id);
  saveMix(k==='now'?'رادیو · '+seed.title:b.textContent,ids)})};

const rr=render;render=function(){rr();if(activeView!=='settings')return;
 $('.settings-grid').insertAdjacentHTML('afterbegin',`<div class="setting-card"><b>حالت کم‌مصرف</b><p>کاور آنلاین نشان داده نمی‌شود و قبل از YouTube می‌پرسد. دریافت جست‌وجو و دانلود در این اجرا: ${size(used)}</p><button id="saverBtn">${saver()?'روشن':'خاموش'}</button></div>`);
 $('#saverBtn').onclick=()=>{localStorage.setItem('mb-saver',saver()?'0':'1');document.body.classList.toggle('saver',saver());audio.preload=saver()?'none':'metadata';render()}};
document.body.classList.toggle('saver',saver());

let resumed=false;const wait=setInterval(()=>{if(resumed)return;const l=JSON.parse(localStorage.getItem('mb-last')||'null'),i=tracks.findIndex(t=>t.id===l?.id);
 if(current>=0)resumed=true;else if(i>=0&&!tracks[i].vid){resumed=true;current=i;audio.preload=saver()?'none':'metadata';audio.src=via(tracks[i].url);audio.addEventListener('loadedmetadata',()=>audio.currentTime=l.at,{once:true});$('#nowTitle').textContent=tracks[i].title;updatePlayer();$('#nowArtist').textContent=tracks[i].artist}
 if(resumed)clearInterval(wait)},500);setTimeout(()=>clearInterval(wait),8000);
render();
