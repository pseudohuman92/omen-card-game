const CARD_DATA_URL = 'assets/omen_cards.json';
const FACTIONS = {
  BLUE: { id:'parallax', name:'Parallax', full:'The Parallax Institute', colour:'#4e9bb8', theme:'Knowledge, perception and clandestine science', description:'The Parallax Institute peers behind the surface of reality. Its researchers pursue knowledge through clandestine laboratories, neural interfaces and experiments that unsettle the boundary between observer and observed. Their discoveries may illuminate the human condition — or leave humanity as little more than a subject under glass.', mood:'Clinical · Intelligent · Unsettling', approach:'Observe' },
  GREEN: { id:'strain', name:'Primordial Strain', full:'The Primordial Strain', colour:'#82914a', theme:'Survival, adaptation and biological inheritance', description:'The Primordial Strain treats survival as an unfinished process. In abandoned factories, illegal clinics and reclaimed industrial wastelands, bodies adapt through grafts, scars and accelerated regeneration. Nature does not return peacefully: it invades, consumes and rewrites the world that tried to contain it.', mood:'Visceral · Physical · Intensely alive', approach:'Adapt' },
  PURPLE: { id:'covenant', name:'Covenant', full:'The Hollow Covenant', colour:'#8660a1', theme:'Life and death as a transaction', description:'The Hollow Covenant understands that every life is bound by obligations. Its physicians, patrons and reanimators work in the shadows of abandoned hospitals and forgotten chapels, where sacrifice is currency and death is a negotiable boundary. Its horror is intimate, secretive and predatory.', mood:'Secretive · Predatory · Unsettling', approach:'Bargain' },
  RED: { id:'ash', name:'Ash', full:'The Ash Front', colour:'#b35443', theme:'Insurgency, destruction and revolution', description:'The Ash Front believes the old order cannot be repaired. Its fighters work from barricaded streets, ruined factories and improvised command centres, using scavenged equipment and urgent violence to break institutions that refuse to change. Nothing about its revolution is clean or controlled.', mood:'Violent · Urgent · Chaotic', approach:'Destroy' },
  YELLOW: { id:'aegis', name:'Aegis', full:'The Aegis Directorate', colour:'#b49a55', theme:'Order, security and technological control', description:'The Aegis Directorate offers protection through discipline, standardisation and surveillance. Fortified districts, automated factories and precision-engineered defences promise a safer future, provided every person accepts the architecture of control that makes it possible.', mood:'Disciplined · Imposing · Authoritarian', approach:'Control' }
};
const NEUTRAL = { name:'Factionless', colour:'#aaa99f' };
const state = { all:[], filtered:[], page:0, pageSize:12 };
const $ = (s,root=document)=>root.querySelector(s);
const esc = value => String(value ?? '').replace(/[&<>"']/g, c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));

function factionFor(card){
  const req = Object.keys(card.knowledgeRequirements || {});
  if (!req.length) return NEUTRAL;
  if (req.length > 1) return { name:req.map(x=>FACTIONS[x]?.name||x).join(' / '), colour:FACTIONS[req[0]]?.colour||'#aaa99f' };
  return FACTIONS[req[0]] || NEUTRAL;
}
function factionCode(card){
  const req=Object.keys(card.knowledgeRequirements||{});
  return req.length===1?req[0]:(req.length?req.join('+'):'neutral');
}
function normalise(value){return String(value??'').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'');}
function cardSearchText(card){return [card.name,...(card.supertypes||[]),...(card.types||[]),...(card.subtypes||[]),card.text,Object.keys(card.keywords||{}).join(' '),Object.keys(card.knowledgeRequirements||{}).join(' ')].join(' ');}
function renderActiveFilters(){const host=$('#active-filters');if(!host)return;host.replaceChildren();const add=(label,clear)=>{const b=document.createElement('button');b.type='button';b.textContent=label+' ×';b.setAttribute('aria-label','Remove '+label+' filter');b.addEventListener('click',()=>{clear();state.page=0;renderCards();$('#card-search').focus()});host.append(b)};for(const [id,label,def] of [['card-search','Search',''],['type-filter','Type','all'],['cost-filter','Essence','all'],['knowledge-color','Knowledge colour','all'],['knowledge-filter','Knowledge','all'],['keyword-filter','Keyword','all'],['availability-filter','Availability','deck'],['faction-match','Faction match','any']]){const el=$('#'+id);if(el&&el.value!==def)add(label+': '+(el.selectedOptions?.[0]?.textContent||el.value),()=>el.value=def)}for(const el of document.querySelectorAll('input[name=faction]:checked'))add(el.parentElement.textContent.trim(),()=>el.checked=false);}
function renderCards(){
  const q=normalise($('#card-search').value.trim());
  const type=$('#type-filter').value;
  const factions=[...document.querySelectorAll('input[name=faction]:checked')].map(o=>o.value);
  const keyword=$('#keyword-filter').value, knowledge=$('#knowledge-filter').value, availability=$('#availability-filter').value;
  const filters=['card-search','type-filter','cost-filter','keyword-filter','knowledge-filter','knowledge-color','availability-filter','sort-filter','view-filter','page-size','faction-match'];
  const url=new URL(location.href); filters.forEach(id=>url.searchParams.set(id,$('#'+id).value));url.searchParams.delete('q');url.searchParams.delete('faction');factions.forEach(v=>url.searchParams.append('faction',v));history.replaceState(null,'',url);
  $('#card-grid').classList.toggle('list-view',$('#view-filter').value==='list');
  state.pageSize=Number($('#page-size').value)||12;
  const cost=$('#cost-filter').value;
  renderActiveFilters();
  state.filtered=state.all.filter(c=>{
    if(q&&!normalise(cardSearchText(c)).includes(q))return false;
    if(type!=='all'&&![...(c.types||[]),...(c.supertypes||[])].includes(type))return false;
    const code=factionCode(c);
    if(factions.length){const actual=code.split('+');if($('#faction-match').value==='exact'?(actual.length!==factions.length||!factions.every(f=>actual.includes(f))):!factions.some(f=>actual.includes(f)))return false;}
    if(keyword!=='all'&&!Object.hasOwn(c.keywords||{},keyword)&&!new RegExp('\\b'+keyword+'\\b','i').test(c.text||''))return false;
    const color=$('#knowledge-color').value;const k=color==='all'?Object.values(c.knowledgeRequirements||{}).reduce((a,b)=>a+b,0):(c.knowledgeRequirements||{})[color]||0;if(color!=='all'&&knowledge==='all'&&!k)return false;
    if(knowledge==='4+'?k<4:knowledge!=='all'&&k!==Number(knowledge))return false;
    if(availability==='deck'&&c.generatedOnly||availability==='generated'&&!c.generatedOnly)return false;
    if(cost==='5+'&&(c.essenceCost??-1)<5)return false;
    if(cost!=='all'&&cost!=='5+'&&String(c.essenceCost)!==cost)return false;
    return true;
  }).sort((a,b)=>($('#sort-filter').value==='cost'?(a.essenceCost??Infinity)-(b.essenceCost??Infinity):0)||a.name.localeCompare(b.name));
  const pages=Math.max(1,Math.ceil(state.filtered.length/state.pageSize));
  state.page=Math.min(state.page,pages-1);
  const start=state.page*state.pageSize;
  const current=state.filtered.slice(start,start+state.pageSize);
  $('#results-count').textContent=`${state.filtered.length.toLocaleString()} RECORD${state.filtered.length===1?'':'S'} FOUND`;
  $('#page-indicator').textContent=`PAGE ${state.page+1} / ${pages}`;
  $('#prev-page').disabled=state.page===0;
  $('#next-page').disabled=state.page>=pages-1;
  $('#card-grid').innerHTML=current.length?current.map(cardMarkup).join(''):'<div class="empty-state">No cards match. Try clearing filters.</div>';
  $('#card-grid').querySelectorAll('[data-card-id]').forEach(el=>{const open=()=>openCard(state.all.find(c=>c.id===el.dataset.cardId));el.addEventListener('click',open);el.addEventListener('keydown',e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();open()}})});
}
let artManifest={};
function cardArt(card, large=false){
  const set=card.id.split('.')[0], path=`${encodeURIComponent(set)}/${encodeURIComponent(card.name)}.png`;
  return `<figure class="card-art ${large?'card-art-large':''}"><img loading="${large?'eager':'lazy'}" src="${esc(artManifest[card.id]?.[large?'detail':'thumb']||artManifest[card.id]?.detail||'assets/client/card-backs/Card%20Back.png')}" data-fallback="assets/client/card-backs/${Object.keys(card.knowledgeRequirements||{}).length===1?`Visitor%20-%20${Object.keys(card.knowledgeRequirements)[0].toLowerCase().replace(/^./,x=>x.toUpperCase())}%20Card%20Back.png`:`Card%20Back.png`}" alt="${esc(card.name)} artwork or faction card back"><figcaption>ARTWORK UNAVAILABLE</figcaption></figure>`;
}
document.addEventListener('error',event=>{
  const img=event.target;
  if(!(img instanceof HTMLImageElement)||!img.closest('.card-art'))return;
  if(img.dataset.fallback){const url=img.dataset.fallback;delete img.dataset.fallback;img.src=url;return;}if(img.dataset.remote){const url=img.dataset.remote;delete img.dataset.remote;img.src=url;return;}
  img.hidden=true;img.parentElement.classList.add('art-missing');
},true);
function rulesMarkup(value){const icons={B:'Factions/Blue',G:'Factions/Green',P:'Factions/Purple',R:'Factions/Red',Y:'Factions/Yellow',A:'Combat/Attack',H:'Combat/Health',S:'Combat/Shield'};const names={B:'Blue Knowledge',G:'Green Knowledge',P:'Purple Knowledge',R:'Red Knowledge',Y:'Yellow Knowledge',A:'Attack',H:'Health',S:'Shield'};return esc(value).replace(/\{([BGPRYAHS]|[0-9]+)\}/g,(m,k)=>{const p=icons[k]||(+k<=10?'EssenceCost/'+k:null);return p?'<img class="rule-icon" src="assets/client/card-components/Icons/'+p+'.png" alt="'+(names[k]||k+' Essence')+'">':m});}
function cardMarkup(card){
  const f=factionFor(card), cost=card.essenceCost==null?'—':card.essenceCost;
  const stats=card.printedStats;
  const statMarkup=stats?`<div class="card-stats"><span><b>ATK</b> ${esc(stats.attack)}</span><span><b>HP</b> ${esc(stats.health)}</span>${stats.shield?`<span><b>SH</b> ${esc(stats.shield)}</span>`:''}</div>`:'';
  const description=([Object.entries(card.keywords||{}).map(([k,v])=>`${k}${(v>1||['Insight','Forecast','Debt','Mobilize'].includes(k))?' '+v:''}`).join(' · '),card.text].filter(Boolean).join('\n')||'No additional rules text.');
  return `<article class="catalog-card" role="button" tabindex="0" data-card-id="${esc(card.id)}" style="--accent:${f.colour}"><div class="catalog-card-top"><span class="cost-badge">${esc(cost)}</span><span class="faction-label">${esc(f.name)}</span></div>${cardArt(card)}<h3>${esc(card.name)}</h3><div class="catalog-card-type">${esc([...(card.supertypes||[]),...(card.types||[]),...(card.subtypes||[])].join(' / '))}</div><p class="catalog-card-text">${rulesMarkup(description)}</p><p class="knowledge-preview">${esc(Object.entries(card.knowledgeRequirements||{}).map(([k,v])=>`${k} ${v}`).join(" · ")||"No Knowledge requirement")}</p><div class="card-footer"><span>${esc(card.generatedOnly?'GENERATED ONLY':'BASE SET')}</span>${statMarkup}</div></article>`;
}
let cardTrail=[];
function openCard(card,follow=false){
  if(!card)return;
  if(!follow)cardTrail=[];const u=new URL(location.href);u.searchParams.set('card',card.id);history.replaceState(null,'',u);
  const f=factionFor(card), keys=Object.entries(card.keywords||{}).map(([k,v])=>`${k}${(v>1||['Insight','Forecast','Debt','Mobilize'].includes(k))?' '+v:''}`);
  const req=Object.entries(card.knowledgeRequirements||{}).map(([k,v])=>`${k} ${v}`);
  const stats=card.printedStats;
  $('#modal-body').innerHTML=`<div class="modal-kicker" style="--accent:${f.colour}">${esc(f.name)} / ${esc(card.generatedOnly?'GENERATED ONLY':'BASE SET')}</div><h2 class="modal-title" id="modal-title">${esc(card.name)}</h2><div class="modal-sub">${esc([...(card.supertypes||[]),...(card.types||[]),...(card.subtypes||[])].join(' / '))}</div>${cardArt(card,true)}<div class="modal-rule"></div><div class="modal-facts"><div><b>${card.essenceCost==null?'—':esc(card.essenceCost)}</b><span>ESSENCE COST</span></div><div><b>${req.length?esc(req.join(' / ')):'—'}</b><span>KNOWLEDGE</span></div><div><b>${card.generatedOnly?'Generated only':'Deck card'}</b><span>AVAILABILITY</span></div></div>${stats?`<div class="modal-stats"><span><b>ATTACK</b> ${esc(stats.attack)}</span><span><b>HEALTH</b> ${esc(stats.health)}</span><span><b>SHIELD</b> ${esc(stats.shield)}</span></div>`:''}${keys.length?`<div class="modal-tags">${keys.map(k=>`<span>${esc(k)}</span>`).join('')}</div>`:''}<div class="modal-rule"></div><p class="modal-rules">${rulesMarkup(card.text||'No additional rules text.')}</p>${card.transformInto?`<p>Transforms into: <button class="transform-link" data-transform="${esc(card.transformInto)}">${esc(state.all.find(c=>c.id===card.transformInto)?.name||card.transformInto)}</button></p>`:''}`;
  if(cardTrail.length)$('#modal-body').insertAdjacentHTML('afterbegin','<button type="button" data-back-card>Back to previous card</button>');$('#modal-body').insertAdjacentHTML('beforeend','<p><a href="'+esc(location.href)+'">Permanent card link</a></p>');
  showModal();
}
function openFaction(id){
  const f=Object.values(FACTIONS).find(x=>x.id===id); if(!f)return;
  const code=Object.keys(FACTIONS).find(k=>FACTIONS[k].id===id);
  const count=state.all.filter(c=>(c.knowledgeRequirements||{})[code]).length;
  $('#modal-body').innerHTML=`<div class="modal-kicker" style="--accent:${f.colour}">FACTION DOSSIER / ${esc(f.approach.toUpperCase())}</div><h2 class="modal-title" id="modal-title">${esc(f.full)}</h2><div class="modal-sub">${esc(f.theme)}</div><div class="modal-rule"></div><p class="modal-description">${esc(f.description)}</p><div class="modal-facts"><div><b>${count.toLocaleString()}</b><span>RELATED CARDS</span></div><div><b>${esc(f.approach)}</b><span>CORE IMPULSE</span></div><div><b>${esc(f.mood.split(' · ')[0])}</b><span>ATMOSPHERE</span></div></div>`;
  showModal();
}
let previousFocus;
function showModal(){if(!$('#card-modal').classList.contains('is-open'))previousFocus=document.activeElement;const m=$('#card-modal');m.classList.add('is-open');m.setAttribute('aria-hidden','false');document.body.style.overflow='hidden';$('.modal-close').focus();}
function closeModal(){const u=new URL(location.href);u.searchParams.delete('card');history.replaceState(null,'',u);const m=$('#card-modal');m.classList.remove('is-open');m.setAttribute('aria-hidden','true');document.body.style.overflow='';if(previousFocus&&previousFocus!==document.body)previousFocus.focus();else $('#card-search')?.focus();}
async function loadCards(){
  try{const response=await fetch('assets/artwork-web.json');if(response.ok)artManifest=await response.json()}catch(e){console.warn('Artwork manifest unavailable',e)}
  try{
    const response=await fetch(CARD_DATA_URL,{cache:'no-cache'});
    if(!response.ok)throw new Error(`Card database returned ${response.status}`);
    const payload=await response.json();
    if(!Array.isArray(payload.cards))throw new Error('Card database shape was unexpected');
    state.all=payload.cards;
    if($('#stat-cards')) $('#stat-cards').textContent=state.all.length.toLocaleString();
    if(!$('#card-grid')) return;
    const types=[...new Set(state.all.flatMap(c=>[...(c.types||[]),...(c.supertypes||[])]))].sort();
    $('#type-filter').insertAdjacentHTML('beforeend',types.map(t=>`<option value="${esc(t)}">${esc(t)}</option>`).join(''));
    $('#keyword-filter').insertAdjacentHTML('beforeend',[...new Set(state.all.flatMap(c=>[...Object.keys(c.keywords||{}),...(/\bSuppress\b/i.test(c.text||'')?['Suppress']:[])]))].sort().map(k=>`<option>${esc(k)}</option>`).join(''));
    const p=new URLSearchParams(location.search);if(p.has('q')&&!p.has('card-search'))$('#card-search').value=p.get('q');for(const id of ['card-search','type-filter','cost-filter','keyword-filter','knowledge-filter','knowledge-color','availability-filter','sort-filter','view-filter','page-size','faction-match'])if(p.has(id)){const el=$('#'+id);if(el.tagName!=='SELECT'||[...el.options].some(o=>o.value===p.get(id)))el.value=p.get(id);}
    for(const o of document.querySelectorAll('input[name=faction]'))o.checked=p.getAll('faction').includes(o.value);
    renderCards();if(p.has('card')){const card=state.all.find(c=>c.id===p.get('card'));if(card)openCard(card);else $('#results-count').textContent+=' — linked card not found';}
  }catch(error){
    if(!$('#card-grid')) return;
    $('#results-count').textContent='ARCHIVE UNAVAILABLE';
    $('#card-grid').innerHTML=`<div class="empty-state">The card archive could not load. <button type="button" onclick="location.reload()">Try again</button></div>`;
  }
}
if($('#card-grid')) {
$('#card-search').addEventListener('input',()=>{state.page=0;renderCards()});
['type-filter','cost-filter','keyword-filter','knowledge-filter','knowledge-color','availability-filter','sort-filter','view-filter','page-size','faction-match'].forEach(id=>$('#'+id).addEventListener('change',()=>{state.page=0;renderCards()}));
$('#prev-page').addEventListener('click',()=>{state.page--;renderCards();$('#cards').scrollIntoView({behavior:'smooth'})});
$('#next-page').addEventListener('click',()=>{state.page++;renderCards();$('#cards').scrollIntoView({behavior:'smooth'})});
document.querySelectorAll('.faction-open').forEach(btn=>btn.addEventListener('click',()=>openFaction(btn.dataset.id)));
document.querySelectorAll('input[name=faction]').forEach(el=>el.addEventListener('change',()=>{state.page=0;renderCards()}));
$('#reset-filters').addEventListener('click',()=>{ $('#card-search').value='';for(const id of ['type-filter','cost-filter','keyword-filter','knowledge-filter','knowledge-color','availability-filter'])$('#'+id).value='all';document.querySelectorAll('input[name=faction]').forEach(el=>el.checked=false);$('#availability-filter').value='deck';$('#knowledge-color').value='all';$('#sort-filter').value='name';$('#page-size').value='12';$('#faction-match').value='any';state.page=0;renderCards()});
$('#card-modal').addEventListener('click',e=>{if(e.target.dataset.close)closeModal();if(e.target.dataset.transform){cardTrail.push(new URL(location.href).searchParams.get('card'));openCard(state.all.find(c=>c.id===e.target.dataset.transform),true)}if(e.target.hasAttribute('data-back-card'))openCard(state.all.find(c=>c.id===cardTrail.pop()),true)});
document.addEventListener('keydown',e=>{if(!$('#card-modal').classList.contains('is-open'))return;if(e.key==='Escape')closeModal();if(e.key==='Tab'){const f=[...$('#card-modal').querySelectorAll('button,a[href],input,select,[tabindex="0"]')];if(e.shiftKey&&document.activeElement===f[0]){e.preventDefault();f.at(-1).focus()}else if(!e.shiftKey&&document.activeElement===f.at(-1)){e.preventDefault();f[0].focus()}}});
}
$('#menu-toggle').addEventListener('click',()=>{const nav=$('.nav-links'),open=nav.classList.toggle('is-open');$('#menu-toggle').setAttribute('aria-expanded',String(open))});
document.querySelectorAll('.nav-links a').forEach(a=>a.addEventListener('click',()=>{$('.nav-links').classList.remove('is-open');$('#menu-toggle').setAttribute('aria-expanded','false')}));
if($('#year'))$('#year').textContent=new Date().getFullYear();
const params = new URLSearchParams(location.search); if($("#card-search") && params.has("q")) $("#card-search").value=params.get("q");
loadCards();
