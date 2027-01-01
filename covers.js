// 1.6.1: cover art from the audio file (ID3 / MP4) and from online tracks
const str=(b,i,n)=>String.fromCharCode(...b.subarray(i,i+n));
const u32=(b,i)=>((b[i]<<24)|(b[i+1]<<16)|(b[i+2]<<8)|b[i+3])>>>0;
const safe7=(b,i)=>(b[i]<<21)|(b[i+1]<<14)|(b[i+2]<<7)|b[i+3];
const bytes=async(f,a,n)=>new Uint8Array(await f.slice(a,a+n).arrayBuffer());
function picture(d){ // find where the JPEG or PNG starts inside the frame
 for(let i=0;i<Math.min(d.length-4,600);i++){const jpg=d[i]===255&&d[i+1]===216&&d[i+2]===255,png=d[i]===137&&d[i+1]===80&&d[i+2]===78&&d[i+3]===71;
  if(jpg||png)return new Blob([d.subarray(i)],{type:jpg?'image/jpeg':'image/png'})}}
async function id3(f){const h=await bytes(f,0,10);if(str(h,0,3)!=='ID3')return;const ver=h[3];
 let b=await bytes(f,10,safe7(h,6));if(h[5]&128&&ver<4)b=b.filter((x,i)=>!(x===0&&b[i-1]===255));
 let i=h[5]&64?(ver===4?safe7(b,0):u32(b,0)+4):0;const hl=ver===2?6:10;
 while(i+hl<b.length&&b[i]){const id=str(b,i,ver===2?3:4),n=ver===2?(b[i+3]<<16)|(b[i+4]<<8)|b[i+5]:ver===4?safe7(b,i+4):u32(b,i+4);
  if(id==='APIC'||id==='PIC'){let d=b.subarray(i+hl,i+hl+n);if(ver===4&&b[i+9]&2)d=d.filter((x,j)=>!(x===0&&d[j-1]===255));return picture(d)}i+=hl+n}}
async function mp4(f,start=0,end=f.size){for(let i=start;i+8<=end;){const h=await bytes(f,i,8),n=u32(h,0),t=str(h,4,4);if(n<8)return;
  if(t==='covr')return picture(await bytes(f,i+8,n-8));
  if(['moov','udta','meta','ilst'].includes(t))return mp4(f,i+(t==='meta'?12:8),i+n);i+=n}}
const done=new WeakSet();
const shown=t=>t?.art&&!(saver()&&/^http/.test(t.art))?`center/cover no-repeat url("${t.art.replace(/"/g,'%22')}")`:'';
function paint(el,t){if(!el)return;const bg=shown(t);if(bg){el.style.setProperty('background',bg,'important');el.classList.add('hasart')}else if(el.classList.contains('hasart')){el.style.removeProperty('background');el.classList.remove('hasart')}}
function decorate(){$$('[data-row]').forEach(r=>paint(r.querySelector('.track-cover'),byId(r.dataset.row)));
 $$('[data-play]').forEach(b=>paint(b.closest('.artwork'),byId(b.dataset.play)));
 $$('[data-q]').forEach(r=>paint(r.querySelector('.q-art'),byId(queue[+r.dataset.q])));
 const t=resultAt>=0?results[resultAt]:tracks[current];paint($('#miniArt'),t)}
let reading=false;
async function readCovers(){if(reading)return;reading=true;
 for(const t of [...tracks]){if(!t.file||t.art||done.has(t))continue;done.add(t);
  try{const h=await bytes(t.file,4,4),img=str(h,0,4)==='ftyp'?await mp4(t.file):await id3(t.file);
   if(img){t.art=URL.createObjectURL(img);decorate()}}catch{}}
 reading=false}
const refreshArt=()=>{decorate();readCovers()};
new MutationObserver(refreshArt).observe($('#viewRoot'),{childList:true,subtree:true});
new MutationObserver(decorate).observe($('#modalContent'),{childList:true,subtree:true});
const st0=startTrack;startTrack=t=>{st0(t);decorate()};
const up0=updatePlayer;updatePlayer=()=>{up0();decorate()};
audio.onplay=audio.onpause=()=>updatePlayer();
refreshArt();
