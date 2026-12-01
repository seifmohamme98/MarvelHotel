'use strict';
// Marvel Hotel: web UI served by the Java app (com.marvelhotel.api.ApiServer).
// All data lives in the Java backend (SQLite) and is reached through the REST API.
const $ = id => document.getElementById(id);
const escapeHTML = value => String(value).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const today = () => { const d = new Date(); return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`; };
const addDays = (date, n) => { const d = new Date(`${date}T12:00:00Z`); d.setUTCDate(d.getUTCDate()+n); return d.toISOString().slice(0,10); };
const money = n => new Intl.NumberFormat('en-EG',{style:'currency',currency:'EGP',maximumFractionDigits:0}).format(n);
const uid = prefix => `${prefix}-${Date.now().toString(36)}-${crypto.getRandomValues(new Uint32Array(2)).join('')}`;
class HotelError extends Error {}
class Room {
  constructor(id,name,type,price,capacity,theme,description,available=true){Object.assign(this,{id,name,type,price,capacity,theme,description,available});}
}
class User {
  constructor(id,name,email,passwordHash,salt,role='guest'){Object.assign(this,{id,name,email,passwordHash,salt,role});}
}
class Booking {
  constructor(id,userId,roomId,roomName,checkIn,checkOut,guests,nightlyRate,nights){Object.assign(this,{id,userId,roomId,roomName,checkIn,checkOut,guests,nightlyRate,nights,total:nightlyRate*nights,status:'confirmed',createdAt:new Date().toISOString()});}
}
const themes = {
 iron:{accent:'#80382f',symbol:'#a6eaff',icon:'△',label:'SIGNATURE SUITE',beds:'1 king bed',size:'42 m²',alt:'Iron Man-inspired king suite with red armor panels, brushed gold and a cyan arc reactor',name:'Iron Man'},
 captain:{accent:'#224d83',symbol:'#edf2ff',icon:'★',label:'DELUXE TWIN',beds:'2 twin beds',size:'32 m²',alt:'Captain America-inspired twin bedroom with a shield centerpiece and navy, red and white bedding',name:'Captain America'},
 thor:{accent:'#523a88',symbol:'#d1c3ff',icon:'ϟ',label:'FAMILY SUITE',beds:'King + sofa bed',size:'55 m²',alt:'Thor-inspired Nordic suite with lightning wall inlays and a hammer display',name:'Thor'},
 hulk:{accent:'#305a3c',symbol:'#a6f27e',icon:'H',label:'STANDARD QUEEN',beds:'1 queen bed',size:'26 m²',alt:'Hulk-inspired queen room with green upholstery, purple accents and a stone fist relief',name:'Hulk'},
 widow:{accent:'#713447',symbol:'#ff8498',icon:'⧗',label:'DELUXE KING',beds:'1 king bed',size:'34 m²',alt:'Black Widow-inspired bedroom with graphite walls, red textiles and an hourglass centerpiece',name:'Black Widow'},
 panther:{accent:'#45306f',symbol:'#ceabff',icon:'♢',label:'EXECUTIVE SUITE',beds:'King + extra bed',size:'48 m²',alt:'Black Panther-inspired suite with violet lighting, geometric textiles and a silver panther sculpture',name:'Black Panther'},
 spider:{accent:'#a71d38',symbol:'#ff627a',icon:'🕷',label:'SKYLINE KING',beds:'1 king bed',size:'38 m²',alt:'Spider-Man-inspired king room with a red and blue feature wall, spider emblem and silver web geometry',name:'Spider-Man'}
};
function seedRooms(){return [
new Room('R101','Stark Tower Suite','Suite',3200,2,'iron','Armor-red panels, brushed gold and a glowing arc-reactor centerpiece bring Stark style to a comfortable king suite.'),
new Room('R102','Captain\'s Quarters','Deluxe',2400,2,'captain','A statement shield, navy upholstery and red-white-blue details give this twin room its all-American identity.'),
new Room('R103','Asgard Sky Suite','Suite',3800,4,'thor','Nordic carved wood, electric-blue lightning and a hammer display create an Asgard-inspired family retreat.'),
new Room('R104','Gamma Garden Room','Standard',1600,2,'hulk','Forest-green upholstery, purple accents and a sculpted stone fist give this calm queen room a little Gamma power.'),
new Room('R105','Widow\'s Hideout','Deluxe',2200,2,'widow','Graphite panels, a scarlet hourglass and rich red textiles turn this comfortable room into a sleek spy hideout.'),
new Room('R106','Wakanda Royal Room','Suite',3500,3,'panther','Violet kinetic lighting, a silver panther centerpiece and geometric textiles bring Wakanda-inspired luxury to your stay.'),
new Room('R107','Friendly Neighborhood Suite','Suite',2900,2,'spider','Crimson and midnight blue, silver web geometry and a skyline view. A grown-up Spider-Man escape with a king bed.')];}
async function passwordHash(password,salt){
  if(!crypto.subtle) throw new HotelError('This browser does not support local demo sign-in. Open the page in a recent Chrome, Edge or Firefox.');
  const key = await crypto.subtle.importKey('raw',new TextEncoder().encode(password),'PBKDF2',false,['deriveBits']);
  const bits = await crypto.subtle.deriveBits({name:'PBKDF2',salt:new TextEncoder().encode(salt),iterations:60000,hash:'SHA-256'},key,256);
  return Array.from(new Uint8Array(bits),x=>x.toString(16).padStart(2,'0')).join('');
}
class HotelStore {
  constructor(){this.key='marvel-hotel-v1';this.persistent=true;this.fallback=false;this.data=null;this.token=null;}
  // The Java backend is the source of truth; this object is a read-through cache.
  async api(path,options={}){
    const headers={'Content-Type':'application/json',...(options.headers||{})};
    if(this.token)headers['X-Auth-Token']=this.token;
    const res=await fetch('/api'+path,{...options,headers});
    const body=await res.json().catch(()=>({}));
    if(!res.ok)throw new HotelError(body.error||`Request failed (${res.status}).`);
    return body;
  }
  siteRoom(r){const seed=seedRooms().find(x=>x.id===r.id);return {id:r.id,name:r.name,type:r.type,price:r.pricePerNight,capacity:r.capacity,theme:r.theme||'captain',description:seed?seed.description:'A comfortable guest room with Wi-Fi, air conditioning and a private ensuite.',available:r.available};}
  siteBooking(b){return {id:b.id,userId:b.guestEmail,roomId:b.roomId,roomName:b.roomName,checkIn:b.checkIn,checkOut:b.checkOut,guests:b.guests,nightlyRate:b.nights?Math.round(b.totalPrice/b.nights):b.totalPrice,nights:b.nights,total:b.totalPrice,status:String(b.status).toLowerCase(),createdAt:b.createdAt||null};}
  async load(){
    const body=await this.api('/rooms');
    this.data={version:1,heroInteriorsRevision:2,rooms:body.rooms.map(r=>this.siteRoom(r)),bookings:[],users:[]};
  }
  async refreshRooms(){const body=await this.api('/rooms');this.data.rooms=body.rooms.map(r=>this.siteRoom(r));}
  async refreshBookings(){if(!this.token){this.data.bookings=[];return;}const body=await this.api('/bookings');this.data.bookings=body.bookings.map(b=>this.siteBooking(b));this.data.users=this.data.bookings.map(b=>({id:b.userId,name:b.userId,email:b.userId,role:'guest'}));}
  save(){/* the server persists every change; nothing to do locally */}
}
class HotelService {
  constructor(store){this.store=store;this.currentUser=null;}
  dates(checkIn,checkOut,guests){
    const valid=d=>/^\d{4}-\d{2}-\d{2}$/.test(d)&&!isNaN(new Date(`${d}T00:00:00Z`))&&new Date(`${d}T00:00:00Z`).toISOString().slice(0,10)===d;
    if(!valid(checkIn)||!valid(checkOut))throw new HotelError('Choose valid check-in and check-out dates.');
    if(checkIn<today())throw new HotelError('Check-in cannot be in the past.');
    const nights=(Date.parse(`${checkOut}T00:00:00Z`)-Date.parse(`${checkIn}T00:00:00Z`))/86400000;
    if(nights<1)throw new HotelError('Check-out must be after check-in.');
    if(nights>365)throw new HotelError('A demo stay can be no longer than 365 nights.');
    if(!Number.isInteger(guests)||guests<1||guests>4)throw new HotelError('Choose between 1 and 4 guests.');return nights;
  }
  available(room,checkIn,checkOut,guests){return room.available&&room.capacity>=guests&&!this.store.data.bookings.some(b=>b.roomId===room.id&&b.status==='confirmed'&&checkIn<b.checkOut&&checkOut>b.checkIn);}
  search(checkIn,checkOut,guests){this.dates(checkIn,checkOut,guests);return this.store.data.rooms.filter(r=>this.available(r,checkIn,checkOut,guests));}
  async login(email,password){const body=await this.store.api('/auth/login',{method:'POST',body:JSON.stringify({email:email.trim().toLowerCase(),password})});this.store.token=body.token;const u={id:body.user.email,name:body.user.name,email:body.user.email,role:body.user.role==='ADMIN'?'admin':'guest'};this.currentUser=u;try{sessionStorage.setItem('marvel-hotel-token',body.token);sessionStorage.setItem('marvel-hotel-user',JSON.stringify(u));}catch(e){}await this.store.refreshBookings();return u;}
  async register(name,email,password){name=name.trim();email=email.trim().toLowerCase();await this.store.api('/auth/register',{method:'POST',body:JSON.stringify({name,email,password})});return this.login(email,password);}
  logout(){this.currentUser=null;this.store.token=null;if(this.store.data)this.store.data.bookings=[];try{sessionStorage.removeItem('marvel-hotel-token');sessionStorage.removeItem('marvel-hotel-user');}catch(e){}}
  async book(roomId,checkIn,checkOut,guests){if(!this.currentUser)throw new HotelError('Sign in to reserve a room.');this.dates(checkIn,checkOut,guests);const body=await this.store.api('/bookings',{method:'POST',body:JSON.stringify({roomId,checkIn,checkOut,guests})});await this.store.refreshRooms();await this.store.refreshBookings();return this.store.siteBooking(body.booking);}
  async cancel(id){await this.store.api('/bookings/'+encodeURIComponent(id),{method:'DELETE'});await this.store.refreshRooms();await this.store.refreshBookings();return this.store.data.bookings.find(b=>b.id===id);}
  requireAdmin(){if(this.currentUser?.role!=='admin')throw new HotelError('Administrator access is required.');}
  async updateRoom(id,price,capacity,available){this.requireAdmin();this.validateRoom('Valid room',price,capacity);await this.store.api('/rooms/'+encodeURIComponent(id),{method:'PATCH',body:JSON.stringify({price,capacity,available})});await this.store.refreshRooms();return this.store.data.rooms.find(r=>r.id===id);}
  validateRoom(name,price,capacity){if(name.trim().length<2||name.trim().length>60)throw new HotelError('Use a room name between 2 and 60 characters.');if(!Number.isInteger(price)||price<1||price>100000)throw new HotelError('Rate must be a whole amount from 1 to 100,000 EGP.');if(!Number.isInteger(capacity)||capacity<1||capacity>4)throw new HotelError('Capacity must be a whole number from 1 to 4.');}
  async addRoom(name,type,price,capacity){this.requireAdmin();this.validateRoom(name,price,capacity);const body=await this.store.api('/rooms',{method:'POST',body:JSON.stringify({name:name.trim(),type,price,capacity,hero:'captain'})});await this.store.refreshRooms();return this.store.siteRoom(body.room);}
}
const store=new HotelStore(),service=new HotelService(store);
let filter='All',searched=false,searchResults=null,registerMode=false,pendingRoom=null,pendingCancel=null,noticeTimer,currentView='explore';
function showNotice(message,bad=false){clearTimeout(noticeTimer);$('notice').textContent=message;$('notice').classList.toggle('bad',bad);$('notice').hidden=false;noticeTimer=setTimeout(()=>$('notice').hidden=true,7000);}
function handleError(e){console.error(e);showNotice(e instanceof HotelError?e.message:'Something went wrong. Please reload the page and try again.',true);}
function criteria(){return {checkIn:$('checkIn').value,checkOut:$('checkOut').value,guests:Number($('guests').value)};}
function renderRooms(){
  if($('heroPickerHint'))$('heroPickerHint').textContent='Select a hero to find their room. Dates and guest capacity still apply.';
  document.querySelectorAll('[data-hero]').forEach(b=>{b.classList.remove('chosen');b.setAttribute('aria-pressed','false');});
  let rooms=store.data.rooms.filter(r=>r.available);const c=criteria();
  if(searched){rooms=(searchResults||[]);$('resultSummary').textContent=`${rooms.length} room${rooms.length===1?'':'s'} available · ${c.checkIn} to ${c.checkOut} · ${c.guests} guest${c.guests===1?'':'s'}`;}else $('resultSummary').textContent='Choose your dates to see availability.';
  rooms=rooms.filter(r=>filter==='All'||r.type===filter);
  $('roomGrid').innerHTML=rooms.map(r=>{const t=themes[r.theme]||themes.captain;return `<article class="room-card" data-room="${escapeHTML(r.id)}" data-theme="${escapeHTML(r.theme)}" style="--hero-color:${t.symbol};--hero-accent:${t.accent}"><div class="room-photo"><img loading="eager" src="assets/${escapeHTML(r.theme)}.jpg" alt="${escapeHTML(t.alt)}"><span class="room-badge">${t.label}</span><span class="hero-name">${escapeHTML(t.name.toUpperCase())}</span></div><div class="card-body"><div class="hero-room-id" style="--hero-color:${t.symbol}"><span aria-hidden="true">${t.icon}</span><small>${escapeHTML(t.name.toUpperCase())}</small></div><p class="eyebrow gold">${escapeHTML(r.type.toUpperCase())}</p><h3>${escapeHTML(r.name)}</h3><p>${escapeHTML(r.description)}</p><div class="amenities"><span>Up to ${r.capacity} guests</span>${/^R10[1-7]$/.test(r.id)?`<span>${t.size}</span><span>${t.beds}</span>`:"<span>Room concept</span>"}<span>Wi-Fi · Ensuite · A/C</span></div><div class="card-footer"><div class="price">${money(r.price)}<small>PER ROOM / NIGHT</small></div><button class="outline book-button" data-book="${escapeHTML(r.id)}">Choose room ↗</button></div></div></article>`;}).join('')||'<div class="empty">No rooms match these dates, guests and room type. Try another search.</div>';
}
function updateAccount(){const u=service.currentUser;$('welcome').textContent=u?`Hi, ${u.name.split(' ')[0]}`:'';$('authButton').hidden=!!u;$('logoutButton').hidden=!u;$('adminNav').hidden=u?.role!=='admin';}
function switchView(view){if(view==='admin'&&service.currentUser?.role!=='admin'){showNotice('Sign in as the demo administrator to manage rooms.',true);return;}currentView=view;for(const v of ['explore','bookings','admin'])$(v+'View').hidden=v!==view;document.querySelectorAll('[data-view]').forEach(b=>b.classList.toggle('active',b.dataset.view===view));if(view==='bookings')renderBookings();if(view==='admin')renderAdmin();window.scrollTo(0,0);}
function bookingHTML(b,all=false){const owner=store.data.users.find(u=>u.id===b.userId);return `<article class="booking-card"><div class="section-top"><div><span class="status ${b.status==='cancelled'?'cancelled':''}">${b.status.toUpperCase()}</span><h3>${escapeHTML(b.roomName)}</h3><small class="muted">${escapeHTML(b.id)}</small>${all?`<p class="muted">${escapeHTML(owner?.name||'Unknown user')} · ${escapeHTML(owner?.email||'')}</p>`:''}</div>${!all&&b.status==='confirmed'?`<button class="outline" data-cancel="${escapeHTML(b.id)}">Cancel reservation</button>`:''}</div><div class="booking-info"><div>Check-in<strong>${escapeHTML(b.checkIn)}</strong></div><div>Check-out<strong>${escapeHTML(b.checkOut)}</strong></div><div>Guests / nights<strong>${b.guests} guests · ${b.nights} nights</strong></div><div>Booked total<strong>${money(b.total)}</strong></div></div></article>`;}
function renderBookings(){if(!service.currentUser){$('bookingList').innerHTML='<div class="empty"><p>Sign in to see your reservations.</p><button class="primary" id="bookingSignIn">Sign in</button></div>';return;}const b=store.data.bookings.filter(b=>b.userId===service.currentUser.id).slice().reverse();$('bookingList').innerHTML=b.map(b=>bookingHTML(b)).join('')||'<div class="empty">No reservations yet. Explore the rooms to plan your stay.</div>';}
function renderAdmin(){service.requireAdmin();$('adminRooms').innerHTML=store.data.rooms.map(r=>`<form class="admin-room" data-edit-room="${escapeHTML(r.id)}"><div><h3>${escapeHTML(r.name)}</h3><small>${escapeHTML(r.type)} · ${r.available?'Open for bookings':'Unavailable'}</small></div><label>Rate (EGP)<input name="price" type="number" min="1" max="100000" step="1" value="${r.price}" required></label><label>Capacity<input name="capacity" type="number" min="1" max="4" step="1" value="${r.capacity}" required></label><button class="outline" type="submit">Save</button><button class="outline" type="button" data-toggle-room="${escapeHTML(r.id)}">${r.available?'Mark unavailable':'Reopen room'}</button></form>`).join('');$('allBookings').innerHTML=store.data.bookings.slice().reverse().map(b=>bookingHTML(b,true)).join('')||'<div class="empty">No reservations recorded.</div>';}
function openAuth(){registerMode=false;renderAuth();$('authDialog').showModal();}
function renderAuth(){$('authForm').reset();$('nameLabel').hidden=!registerMode;$('userName').required=registerMode;$('authTitle').textContent=registerMode?'Create your hotel account.':'Welcome back.';$('authSubmit').textContent=registerMode?'Create account':'Sign in';$('toggleAuth').textContent=registerMode?'Already have an account? Sign in':'New here? Create an account';$('userPassword').autocomplete=registerMode?'new-password':'current-password';$('authError').textContent='';}
function openReservation(id){if(!service.currentUser){pendingRoom=id;openAuth();showNotice('Sign in first, then confirm your reservation.');return;}const c=criteria();const nights=service.dates(c.checkIn,c.checkOut,c.guests);const r=store.data.rooms.find(r=>r.id===id);if(!r||!service.available(r,c.checkIn,c.checkOut,c.guests))throw new HotelError('That room is unavailable for these dates or guests.');pendingRoom=id;$('reserveTitle').textContent=r.name;$('reserveDetails').innerHTML=[['Check-in',c.checkIn],['Check-out',c.checkOut],['Your team',`${c.guests} guests`],['Room rate',`${money(r.price)} × ${nights} nights`],['Total (no extra demo fees)',money(r.price*nights)]].map(([a,b])=>`<div class="summary-line"><span>${escapeHTML(a)}</span><span>${escapeHTML(b)}</span></div>`).join('');$('reserveError').textContent='';$('bookingDialog').showModal();}
async function init(){
  $('checkIn').value=today();$('checkOut').value=addDays(today(),1);$('checkIn').min=today();$('checkOut').min=addDays(today(),1);
  await store.load();try{const t=sessionStorage.getItem('marvel-hotel-token');const u=sessionStorage.getItem('marvel-hotel-user');if(t&&u){store.token=t;service.currentUser=JSON.parse(u);await store.refreshBookings();}}catch(e){}
  updateAccount();renderRooms();
  if(store.fallback)showNotice('Browser storage is unavailable or contains unreadable data. This session is temporary; stored data was not overwritten.',true);
  $('searchForm').addEventListener('submit',async e=>{e.preventDefault();try{const c=criteria();service.dates(c.checkIn,c.checkOut,c.guests);const body=await store.api(`/rooms?checkIn=${c.checkIn}&checkOut=${c.checkOut}&guests=${c.guests}`);searchResults=body.rooms.map(r=>store.siteRoom(r));searched=true;renderRooms();$('rooms').scrollIntoView({behavior:'smooth'});}catch(err){handleError(err);}});
  for(const id of ['checkIn','checkOut','guests'])$(id).addEventListener('change',()=>{searched=false;if(id==='checkIn'&&$('checkIn').value){$('checkOut').min=addDays($('checkIn').value,1);if($('checkOut').value<=$('checkIn').value)$('checkOut').value=addDays($('checkIn').value,1);}renderRooms();});
  document.querySelectorAll('[data-filter]').forEach(b=>b.addEventListener('click',()=>{filter=b.dataset.filter;document.querySelectorAll('[data-filter]').forEach(x=>{x.classList.toggle('selected',x===b);x.setAttribute('aria-pressed',String(x===b));});try{renderRooms();}catch(e){handleError(e);}}));
  document.querySelectorAll('[data-view]').forEach(b=>b.addEventListener('click',()=>switchView(b.dataset.view)));
  document.querySelectorAll('.brand').forEach(a=>a.addEventListener('click',e=>{e.preventDefault();switchView('explore');}));
  document.querySelectorAll('[data-close]').forEach(b=>b.addEventListener('click',()=>$(b.dataset.close).close()));
  $('authButton').addEventListener('click',()=>{pendingRoom=null;openAuth();});
  $('bookingList').addEventListener('click',e=>{if(e.target.closest('#bookingSignIn'))openAuth();const b=e.target.closest('[data-cancel]');if(b){pendingCancel=b.dataset.cancel;const booking=store.data.bookings.find(x=>x.id===pendingCancel);$('cancelDetails').textContent=`${booking.roomName} · ${booking.checkIn} to ${booking.checkOut}`;$('cancelDialog').showModal();}});
  $('logoutButton').addEventListener('click',()=>{service.logout();pendingRoom=null;updateAccount();switchView('explore');showNotice('You have signed out.');});
  $('toggleAuth').addEventListener('click',()=>{registerMode=!registerMode;renderAuth();});
  $('authForm').addEventListener('submit',async e=>{e.preventDefault();$('authError').textContent='';$('authSubmit').disabled=true;try{if(registerMode)await service.register($('userName').value,$('userEmail').value,$('userPassword').value);else await service.login($('userEmail').value,$('userPassword').value);$('authDialog').close();updateAccount();if(currentView==='bookings')renderBookings();showNotice(`Welcome, ${service.currentUser.name}.`);if(pendingRoom)openReservation(pendingRoom);}catch(err){$('authError').textContent=err.message;}finally{$('authSubmit').disabled=false;}});
  $('roomGrid').addEventListener('click',e=>{const b=e.target.closest('[data-book]');if(b)try{openReservation(b.dataset.book);}catch(err){handleError(err);}});
  $('confirmBooking').addEventListener('click',async ()=>{const button=$('confirmBooking');button.disabled=true;try{const c=criteria();const b=await service.book(pendingRoom,c.checkIn,c.checkOut,c.guests);pendingRoom=null;$('bookingDialog').close();renderRooms();switchView('bookings');showNotice(`Reservation confirmed. Total ${money(b.total)}.`);}catch(err){$('reserveError').textContent=err.message;}finally{button.disabled=false;}});
  $('confirmCancel').addEventListener('click',async ()=>{try{await service.cancel(pendingCancel);$('cancelDialog').close();pendingCancel=null;renderBookings();renderRooms();showNotice('Reservation cancelled. The room is available again.');}catch(err){handleError(err);}});
  $('adminRooms').addEventListener('submit',async e=>{e.preventDefault();try{const form=e.target;const r=store.data.rooms.find(r=>r.id===form.dataset.editRoom);await service.updateRoom(r.id,Number(form.elements.price.value),Number(form.elements.capacity.value),r.available);renderAdmin();renderRooms();showNotice('Room updated. Existing booking prices are unchanged.');}catch(err){handleError(err);}});
  $('adminRooms').addEventListener('click',async e=>{const b=e.target.closest('[data-toggle-room]');if(b)try{const r=store.data.rooms.find(r=>r.id===b.dataset.toggleRoom);await service.updateRoom(r.id,r.price,r.capacity,!r.available);renderAdmin();renderRooms();showNotice('Room availability updated. Existing reservations are kept.');}catch(err){handleError(err);}});
  $('roomForm').addEventListener('submit',async e=>{e.preventDefault();try{await service.addRoom($('roomName').value,$('roomType').value,Number($('roomPrice').value),Number($('roomCapacity').value));$('roomForm').reset();renderAdmin();renderRooms();showNotice('New room added.');}catch(err){handleError(err);}});
  $('exportButton').addEventListener('click',()=>{try{service.requireAdmin();const blob=new Blob([JSON.stringify(store.data.bookings,null,2)],{type:'application/json'});const a=document.createElement('a');const url=URL.createObjectURL(blob);a.href=url;a.download='marvel-hotel-reservations.json';a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);showNotice('Reservation export downloaded.');}catch(e){handleError(e);}});
  document.querySelectorAll('[data-hero]').forEach(button=>button.addEventListener('click',()=>{
    filter='All';document.querySelectorAll('[data-filter]').forEach(b=>{const selected=b.dataset.filter==='All';b.classList.toggle('selected',selected);b.setAttribute('aria-pressed',String(selected));});
    try{renderRooms();const room=document.querySelector(`.room-card[data-theme="${button.dataset.hero}"]`);document.querySelectorAll('[data-hero]').forEach(b=>{b.classList.toggle('chosen',b===button);b.setAttribute('aria-pressed',String(b===button));});
      if(room){room.classList.add('hero-highlight');room.scrollIntoView({behavior:matchMedia('(prefers-reduced-motion: reduce)').matches?'instant':'smooth',block:'center'});$('heroPickerHint').textContent=`${themes[button.dataset.hero].name}: ${room.querySelector('h3').textContent}.`;setTimeout(()=>room.classList.remove('hero-highlight'),5000);}
      else{$('heroPickerHint').textContent=`${themes[button.dataset.hero].name}'s room is not available for this search. Try different dates or fewer guests.`;showNotice($('heroPickerHint').textContent);}
    }catch(e){handleError(e);}
  }));
  $('fanSecret').addEventListener('click',()=>{const open=$('secretMessage').hidden;$('secretMessage').hidden=!open;$('fanSecret').setAttribute('aria-expanded',String(open));});
  $('assembleButton').addEventListener('click',()=>{switchView('explore');$('rooms').scrollIntoView({behavior:matchMedia('(prefers-reduced-motion: reduce)').matches?'instant':'smooth'});});
  window.addEventListener('storage',e=>{if(e.key===store.key)showNotice('Hotel data changed in another tab. Reload before making changes. Use one tab at a time for this local demo.',true);});
}
init().catch(e=>{console.error(e);$('roomGrid').innerHTML='<div class="empty">Could not reach the hotel server. Start the Java app with run-api (run-api.sh / run-api.bat) and reload this page.</div>';showNotice(e.message,true);});

(function(){
  const root=document.documentElement,btn=document.getElementById('themeToggle');
  if(!btn)return;
  const meta=document.querySelector('meta[name="theme-color"]');
  const apply=t=>{root.dataset.theme=t;btn.setAttribute('aria-checked',String(t==='dark'));btn.title=t==='dark'?'Switch to light mode':'Switch to dark mode';if(meta)meta.content=t==='light'?'#f6f2ea':'#0a1020';};
  apply(root.dataset.theme==='dark'?'dark':'light');
  btn.addEventListener('click',()=>{const t=root.dataset.theme==='light'?'dark':'light';apply(t);try{localStorage.setItem('marvel-hotel-theme',t)}catch(e){}});
})();
