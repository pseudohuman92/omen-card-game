/* OMEN — Interactive Faction Showcase, Card Gallery, Modal & Lore Filters */

const CARD_DATA_URL = 'assets/omen_cards.json';
const NEUTRAL_CARD_BACK = 'assets/client/card-backs/Card%20Back.png';

const FACTIONS = {
  BLUE: {
    id: 'parallax',
    code: 'BLUE',
    name: 'Parallax',
    full: 'The Parallax Institute',
    colour: '#4e9bb8',
    verb: 'Observes',
    motto: 'Record what cannot agree.',
    palette: '6500K clinical cyan-steel · reticle glass',
    mechanics: 'Insight · Forecast · Card Draw · Knowledge Scaling',
    description:
      'Clandestine observatories, teaching hospitals, and neural-optics archives measuring real anomalies that refuse ordinary physics. Parallax promises clarity and mastery of the unknown — at the cost of turning human lives into experimental subjects.',
    signatures: ['base.ParallaxEntity', 'base.AbsoluteUnderstanding', 'base.ExperimentalBreakthrough']
  },
  GREEN: {
    id: 'strain',
    code: 'GREEN',
    name: 'Primordial Strain',
    full: 'The Primordial Strain',
    colour: '#82914a',
    verb: 'Adapts',
    motto: 'No body is owed to anyone.',
    palette: 'Overcast mossy olive · wet concrete & sutures',
    mechanics: 'Adapt · Harvest · Transform · Regenerate · Killer',
    description:
      'Flooded factories, canal-margin Nests, and mutual-aid clinics where chimeric biology and visceral mutation shelter people whose bodies have become evidence against them. Survival rewrites the flesh — and threatens to erase familiar human boundaries.',
    signatures: ['base.AlphaPredator', 'base.FleshboundColossus', 'base.Bonebreaker']
  },
  PURPLE: {
    id: 'covenant',
    code: 'PURPLE',
    name: 'Hollow Covenant',
    full: 'The Hollow Covenant',
    colour: '#8e68aa',
    verb: 'Bargains',
    motto: 'A promise survives its speaker.',
    palette: 'Tenebristic obsidian · amethyst smoke & crimson wax',
    mechanics: 'Deadly · Drain · Debt · Forecast · Death Triggers',
    description:
      'Subterranean record vaults, disused mortuaries, and candlelit chapels where necromancy, vampiric bloodlines, and demonic pacts are bound in duplicate ledgers. Life and death are negotiable obligations — and every contract collects its due.',
    signatures: ['base.Assassin', 'base.InfernalContract', 'base.EternalSpawn']
  },
  RED: {
    id: 'ash',
    code: 'RED',
    name: 'Ash Front',
    full: 'The Ash Front',
    colour: '#c25542',
    verb: 'Destroys',
    motto: 'Nothing built above us without us.',
    palette: 'Backlit combustion · scorched rust & sodium flare',
    mechanics: 'Blitz · Direct Damage · Attack Triggers · Debt',
    description:
      'Barricaded manufacturing quarters, cooperative machine shops, and kitbashed strike cells refusing imposed helplessness. Ash fights with scavenged armour, volatile alchemical-industrial munitions, and urgent collective defiance.',
    signatures: ['base.BlitzRobbers', 'base.DeploymentTruck', 'base.HitTeam']
  },
  YELLOW: {
    id: 'aegis',
    code: 'YELLOW',
    name: 'Aegis Directorate',
    full: 'The Aegis Directorate',
    colour: '#c4a34f',
    verb: 'Controls',
    motto: 'Continuity is care.',
    palette: 'Hazard amber-gold · brushed steel & hexagonal barriers',
    mechanics: 'Shield · Mobilize · Command · Suppress · Retaliate',
    description:
      'A private, transnational security, containment, and defense consortium operating contracted municipal shield grids, private checkpoints, and orbital R&D facilities. Aegis sells continuity of ordinary life — in exchange for permanent registration and control.',
    signatures: ['base.AegisCommander', 'base.OptimalPrimo', 'base.Drone']
  }
};

const NEUTRAL = { name: 'Factionless', colour: '#a8a69d', rim: '#a8a69d' };
const state = { all: [], filtered: [], page: 0, pageSize: 24 };
let artManifest = {};
let cardTrail = [];
let previousFocus = null;

const $ = (selector, root = document) => root.querySelector(selector);
const esc = value =>
  String(value ?? '').replace(/[&<>"']/g, ch => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[ch]));

function factionFor(card) {
  const req = Object.keys(card.knowledgeRequirements || {});
  if (!req.length) return NEUTRAL;
  if (req.length > 1) {
    const c1 = FACTIONS[req[0]]?.colour || NEUTRAL.colour;
    const c2 = FACTIONS[req[1]]?.colour || NEUTRAL.colour;
    return {
      name: req.map(code => FACTIONS[code]?.name || code).join(' / '),
      colour: c1,
      rim: `linear-gradient(90deg, ${c1} 50%, ${c2} 50%)`
    };
  }
  const f = FACTIONS[req[0]] || NEUTRAL;
  return { name: f.name, colour: f.colour, rim: f.colour };
}

function factionCode(card) {
  const req = Object.keys(card.knowledgeRequirements || {});
  return req.length === 1 ? req[0] : req.length ? req.join('+') : 'neutral';
}

function normalise(value) {
  return String(value ?? '')
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '');
}

function cardSearchText(card) {
  return [
    card.name,
    ...(card.supertypes || []),
    ...(card.types || []),
    ...(card.subtypes || []),
    card.text,
    Object.keys(card.keywords || {}).join(' '),
    Object.keys(card.knowledgeRequirements || {}).join(' ')
  ].join(' ');
}

function cardArtUrls(card, large = false) {
  const set = card.id.split('.')[0];
  const pngPath = `assets/card-images/${encodeURIComponent(set)}/${encodeURIComponent(card.name)}.png`;
  const webpPath = artManifest[card.id]?.[large ? 'detail' : 'thumb'] || artManifest[card.id]?.detail;
  return {
    primary: webpPath || pngPath,
    secondary: webpPath ? pngPath : NEUTRAL_CARD_BACK,
    fallback: NEUTRAL_CARD_BACK
  };
}

function cardArt(card, large = false) {
  const urls = cardArtUrls(card, large);
  return `<figure class="card-art ${large ? 'card-art-large' : ''}">
    <img loading="${large ? 'eager' : 'lazy'}" src="${esc(urls.primary)}" data-secondary="${esc(urls.secondary)}" data-fallback="${esc(urls.fallback)}" alt="${esc(card.name)} card illustration">
    <figcaption>ARTWORK UNAVAILABLE</figcaption>
  </figure>`;
}

document.addEventListener(
  'error',
  event => {
    const img = event.target;
    if (!(img instanceof HTMLImageElement)) return;
    if (img.dataset.secondary) {
      const next = img.dataset.secondary;
      delete img.dataset.secondary;
      if (img.getAttribute('src') !== next) {
        img.src = next;
        return;
      }
    }
    if (img.dataset.fallback) {
      const next = img.dataset.fallback;
      delete img.dataset.fallback;
      if (img.getAttribute('src') !== next) {
        img.src = next;
        return;
      }
    }
    if (img.closest('.card-art')) {
      img.hidden = true;
      img.parentElement.classList.add('art-missing');
    }
  },
  true
);

function rulesMarkup(value) {
  const icons = {
    B: 'Factions/Blue',
    G: 'Factions/Green',
    P: 'Factions/Purple',
    R: 'Factions/Red',
    Y: 'Factions/Yellow',
    A: 'Combat/Attack',
    H: 'Combat/Health',
    S: 'Combat/Shield'
  };
  const names = {
    B: 'Blue Knowledge',
    G: 'Green Knowledge',
    P: 'Purple Knowledge',
    R: 'Red Knowledge',
    Y: 'Yellow Knowledge',
    A: 'Attack',
    H: 'Health',
    S: 'Shield'
  };
  return esc(value).replace(/\{([BGPRYAHS]|[0-9]+)\}/g, (match, key) => {
    const path = icons[key] || (+key <= 10 ? `EssenceCost/${key}` : null);
    return path
      ? `<img class="rule-icon" src="assets/client/card-components/Icons/${path}.png" alt="${names[key] || `${key} Essence`}">`
      : match;
  });
}

function formatKeywords(card) {
  return Object.entries(card.keywords || {}).map(
    ([key, val]) => `${key}${val > 1 || ['Insight', 'Forecast', 'Debt', 'Mobilize', 'Command'].includes(key) ? ` ${val}` : ''}`
  );
}

function cardMarkup(card) {
  const f = factionFor(card);
  const cost = card.essenceCost == null ? '—' : card.essenceCost;
  const stats = card.printedStats;
  const statMarkup = stats
    ? `<div class="card-stats"><span><b>ATK</b> ${esc(stats.attack)}</span><span><b>HP</b> ${esc(stats.health)}</span>${stats.shield ? `<span><b>SH</b> ${esc(stats.shield)}</span>` : ''}</div>`
    : '';
  const kwLine = formatKeywords(card).join(' · ');
  const description = [kwLine, card.text].filter(Boolean).join('\n') || 'No additional rules text.';
  const reqText = Object.entries(card.knowledgeRequirements || {})
    .map(([k, v]) => `${k[0]}${v}`)
    .join(' ');

  return `<article class="catalog-card" role="button" tabindex="0" data-card-id="${esc(card.id)}" style="--accent:${f.colour};--rim:${f.rim}">
    <div class="catalog-card-top">
      <span class="cost-badge" title="Essence cost">${esc(cost)}</span>
      <span class="faction-label">${esc(f.name)}</span>
    </div>
    ${cardArt(card)}
    <div class="catalog-card-body">
      <h3>${esc(card.name)}</h3>
      <div class="catalog-card-type">${esc([...(card.supertypes || []), ...(card.types || []), ...(card.subtypes || [])].join(' / '))}</div>
      <p class="catalog-card-text">${rulesMarkup(description)}</p>
      <div class="card-footer">
        <span>${esc(card.generatedOnly ? 'GENERATED' : reqText || 'NEUTRAL')}</span>
        ${statMarkup}
      </div>
    </div>
  </article>`;
}

function renderActiveFilters() {
  const host = $('#active-filters');
  if (!host) return;
  host.replaceChildren();
  const add = (label, clear) => {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.textContent = `${label} ×`;
    btn.setAttribute('aria-label', `Remove ${label} filter`);
    btn.addEventListener('click', () => {
      clear();
      state.page = 0;
      renderCards();
      $('#card-search')?.focus();
    });
    host.append(btn);
  };

  for (const [id, label, def] of [
    ['card-search', 'Search', ''],
    ['set-filter', 'Set', 'all'],
    ['faction-match', 'Faction mode', 'any'],
    ['type-filter', 'Type', 'all'],
    ['cost-filter', 'Essence', 'all'],
    ['keyword-filter', 'Keyword', 'all'],
    ['knowledge-color', 'Knowledge colour', 'all'],
    ['knowledge-filter', 'Knowledge', 'all'],
    ['availability-filter', 'Availability', 'deck']
  ]) {
    const el = $('#' + id);
    if (el && el.value !== def) {
      add(`${label}: ${el.selectedOptions?.[0]?.textContent || el.value}`, () => {
        el.value = def;
      });
    }
  }

  for (const el of document.querySelectorAll('input[name=faction]:checked')) {
    add(el.parentElement.textContent.trim(), () => {
      el.checked = false;
    });
  }
}

function renderCards() {
  if (!$('#card-grid')) return;
  const q = normalise($('#card-search').value.trim());
  const setFilter = $('#set-filter') ? $('#set-filter').value : 'all';
  const type = $('#type-filter').value;
  const factions = [...document.querySelectorAll('input[name=faction]:checked')].map(o => o.value);
  const factionMatch = $('#faction-match').value;
  const keyword = $('#keyword-filter').value;
  const knowledge = $('#knowledge-filter').value;
  const color = $('#knowledge-color').value;
  const availability = $('#availability-filter').value;
  const cost = $('#cost-filter').value;

  const filterIds = [
    'card-search',
    'set-filter',
    'type-filter',
    'cost-filter',
    'keyword-filter',
    'knowledge-filter',
    'knowledge-color',
    'availability-filter',
    'sort-filter',
    'view-filter',
    'page-size',
    'faction-match'
  ];
  const url = new URL(location.href);
  filterIds.forEach(id => {
    const el = $('#' + id);
    if (el) url.searchParams.set(id, el.value);
  });
  url.searchParams.delete('q');
  url.searchParams.delete('faction');
  factions.forEach(v => url.searchParams.append('faction', v));
  history.replaceState(null, '', url);

  $('#card-grid').classList.toggle('list-view', $('#view-filter').value === 'list');
  state.pageSize = Number($('#page-size').value) || 24;
  renderActiveFilters();

  state.filtered = state.all
    .filter(c => {
      if (q && !normalise(cardSearchText(c)).includes(q)) return false;
      const cardSet = (c.set || (c.id || '').split('.')[0] || 'base').toLowerCase();
      if (setFilter !== 'all' && cardSet !== setFilter) return false;
      if (type !== 'all' && ![...(c.types || []), ...(c.supertypes || [])].includes(type)) return false;

      const reqKeys = Object.keys(c.knowledgeRequirements || {});
      const actual = factionCode(c).split('+');
      if (factionMatch === 'hybrid') {
        if (reqKeys.length < 2) return false;
        if (factions.length) {
          const pickedColors = factions.filter(f => f !== 'neutral');
          if (pickedColors.length === 1 && !pickedColors.every(f => reqKeys.includes(f))) return false;
          if (pickedColors.length >= 2 && (reqKeys.length !== pickedColors.length || !pickedColors.every(f => reqKeys.includes(f)))) return false;
        }
      } else if (factions.length) {
        if (factionMatch === 'exact') {
          if (actual.length !== factions.length || !factions.every(f => actual.includes(f))) return false;
        } else if (!factions.some(f => actual.includes(f))) {
          return false;
        }
      }

      if (keyword !== 'all' && !Object.hasOwn(c.keywords || {}, keyword) && !new RegExp(`\\b${keyword}\\b`, 'i').test(c.text || '')) {
        return false;
      }

      const k = color === 'all' ? Object.values(c.knowledgeRequirements || {}).reduce((a, b) => a + b, 0) : (c.knowledgeRequirements || {})[color] || 0;
      if (color !== 'all' && knowledge === 'all' && !k) return false;
      if (knowledge === '4+' ? k < 4 : knowledge !== 'all' && k !== Number(knowledge)) return false;
      if ((availability === 'deck' && c.generatedOnly) || (availability === 'generated' && !c.generatedOnly)) return false;
      if (cost === '5+' && (c.essenceCost ?? -1) < 5) return false;
      if (cost !== 'all' && cost !== '5+' && String(c.essenceCost) !== cost) return false;
      return true;
    })
    .sort((a, b) => ($('#sort-filter').value === 'cost' ? (a.essenceCost ?? Infinity) - (b.essenceCost ?? Infinity) : 0) || a.name.localeCompare(b.name));

  const pages = Math.max(1, Math.ceil(state.filtered.length / state.pageSize));
  state.page = Math.min(state.page, pages - 1);
  const start = state.page * state.pageSize;
  const current = state.filtered.slice(start, start + state.pageSize);

  $('#results-count').textContent = `${state.filtered.length.toLocaleString()} RECORD${state.filtered.length === 1 ? '' : 'S'} FOUND`;
  $('#page-indicator').textContent = `PAGE ${state.page + 1} / ${pages}`;
  $('#prev-page').disabled = state.page === 0;
  $('#next-page').disabled = state.page >= pages - 1;

  $('#card-grid').innerHTML = current.length
    ? current.map(cardMarkup).join('')
    : '<div class="empty-state">No cards match. Try clearing filters.</div>';

  $('#card-grid')
    .querySelectorAll('[data-card-id]')
    .forEach(el => {
      const open = () => openCard(state.all.find(c => c.id === el.dataset.cardId));
      el.addEventListener('click', open);
      el.addEventListener('keydown', e => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          open();
        }
      });
    });
}

function openCard(card, follow = false) {
  const modal = $('#card-modal');
  if (!card || !modal) return;
  if (!follow) cardTrail = [];

  if ($('#card-grid')) {
    const u = new URL(location.href);
    u.searchParams.set('card', card.id);
    history.replaceState(null, '', u);
  }

  const f = factionFor(card);
  const keys = formatKeywords(card);
  const req = Object.entries(card.knowledgeRequirements || {}).map(([k, v]) => `${k} ${v}`);
  const stats = card.printedStats;
  const transformTarget = card.transformInto ? state.all.find(c => c.id === card.transformInto) : null;
  const transformSource = state.all.find(c => c.transformInto === card.id) || null;

  const panel = modal.querySelector('.modal-panel');
  if (panel) panel.style.setProperty('--accent', f.colour);

  const transformBar = transformTarget
    ? `<div class="modal-transform-bar">
        <span>Transforms into:</span>
        <button type="button" class="transform-link" data-transform="${esc(transformTarget.id)}">View ${esc(transformTarget.name)} ⇄</button>
      </div>`
    : transformSource
      ? `<div class="modal-transform-bar">
          <span>Transformed form of:</span>
          <button type="button" class="transform-link" data-transform="${esc(transformSource.id)}">View ${esc(transformSource.name)} ⇄</button>
        </div>`
      : '';

  const permHref = `cards.html?card=${encodeURIComponent(card.id)}`;

  $('#modal-body').innerHTML = `<div class="modal-grid">
    <div>${cardArt(card, true)}</div>
    <div>
      <div class="modal-kicker" style="--accent:${f.colour}">${esc(f.name)} / ${esc(card.generatedOnly ? 'GENERATED ONLY' : 'BASE SET')}</div>
      <h2 class="modal-title" id="modal-title">${esc(card.name)}</h2>
      <div class="modal-sub">${esc([...(card.supertypes || []), ...(card.types || []), ...(card.subtypes || [])].join(' / '))}</div>
      <div class="modal-rule"></div>
      <div class="modal-facts">
        <div><b>${card.essenceCost == null ? '—' : esc(card.essenceCost)}</b><span>ESSENCE COST</span></div>
        <div><b>${req.length ? esc(req.join(' / ')) : '—'}</b><span>KNOWLEDGE</span></div>
        <div><b>${card.generatedOnly ? 'Generated' : 'Deck card'}</b><span>AVAILABILITY</span></div>
      </div>
      ${stats ? `<div class="modal-stats"><span><b>ATTACK</b> ${esc(stats.attack)}</span><span><b>HEALTH</b> ${esc(stats.health)}</span><span><b>SHIELD</b> ${esc(stats.shield)}</span></div>` : ''}
      ${keys.length ? `<div class="modal-tags">${keys.map(k => `<span>${esc(k)}</span>`).join('')}</div>` : ''}
      <div class="modal-rule"></div>
      <p class="modal-rules">${rulesMarkup(card.text || 'No additional rules text.')}</p>
      ${transformBar}
      <div class="modal-footer-links">
        ${cardTrail.length ? '<button type="button" data-back-card>← Back to previous card</button>' : ''}
        <a href="${esc(permHref)}">Permanent card link ↗</a>
      </div>
    </div>
  </div>`;

  showModal();
}

function showModal() {
  const modal = $('#card-modal');
  if (!modal) return;
  if (!modal.classList.contains('is-open')) previousFocus = document.activeElement;
  modal.classList.add('is-open');
  modal.setAttribute('aria-hidden', 'false');
  document.body.style.overflow = 'hidden';
  modal.querySelector('.modal-close')?.focus();
}

function closeModal() {
  const modal = $('#card-modal');
  if (!modal) return;
  if ($('#card-grid')) {
    const u = new URL(location.href);
    u.searchParams.delete('card');
    history.replaceState(null, '', u);
  }
  modal.classList.remove('is-open');
  modal.setAttribute('aria-hidden', 'true');
  document.body.style.overflow = '';
  if (previousFocus && previousFocus !== document.body) previousFocus.focus();
  else $('#card-search')?.focus();
}

/* Interactive 5-Faction Showcase (index.html) */
function renderFactionShowcase(code) {
  const stage = $('#faction-stage');
  const faction = FACTIONS[code];
  if (!stage || !faction) return;

  stage.style.setProperty('--accent', faction.colour);
  document.querySelectorAll('.faction-tab').forEach(btn => {
    const active = btn.dataset.factionCode === code;
    btn.setAttribute('aria-selected', String(active));
  });

  const sigMarkup = faction.signatures
    .map(cardId => {
      const card = state.all.find(c => c.id === cardId);
      const name = card?.name || cardId.split('.')[1];
      const urls = card
        ? cardArtUrls(card, false)
        : { primary: `assets/card-images/base/${encodeURIComponent(name)}.png`, secondary: NEUTRAL_CARD_BACK, fallback: NEUTRAL_CARD_BACK };
      const kw = card ? formatKeywords(card).slice(0, 2).join(' · ') : '';
      return `<button type="button" class="sig-card" data-open-card="${esc(cardId)}" style="--accent:${faction.colour}">
        <img loading="lazy" src="${esc(urls.primary)}" data-secondary="${esc(urls.secondary)}" data-fallback="${esc(urls.fallback)}" alt="${esc(name)} card illustration">
        <div class="sig-card-meta">
          <strong>${esc(name)}</strong>
          <span>${esc(kw || (card?.types || []).join(' / ') || 'Signature card')}</span>
        </div>
      </button>`;
    })
    .join('');

  stage.innerHTML = `<div class="faction-stage-info">
      <div class="faction-stage-kicker">${esc(faction.code)} / CORE VERB: ${esc(faction.verb.toUpperCase())}</div>
      <h3>${esc(faction.full)}</h3>
      <p class="faction-stage-motto">“${esc(faction.motto)}”</p>
      <p class="faction-stage-desc">${esc(faction.description)}</p>
      <div class="faction-meta-row">
        <span class="faction-meta-chip"><b>Visual:</b> ${esc(faction.palette)}</span>
        <span class="faction-meta-chip"><b>Playstyle:</b> ${esc(faction.mechanics)}</span>
      </div>
      <div class="faction-stage-actions">
        <a class="button button-primary" href="factions.html#${esc(faction.id)}">Read dossier ↗</a>
        <a class="button button-quiet" href="cards.html?faction=${esc(faction.code)}#cards">Browse ${esc(faction.name)} cards</a>
      </div>
    </div>
    <div class="faction-signature-grid" aria-label="${esc(faction.full)} signature cards">${sigMarkup}</div>`;

  stage.querySelectorAll('[data-open-card]').forEach(btn => {
    btn.addEventListener('click', () => {
      const card = state.all.find(c => c.id === btn.dataset.openCard);
      if (card) openCard(card);
      else location.href = `cards.html?card=${encodeURIComponent(btn.dataset.openCard)}`;
    });
  });
}

function initLoreFilters() {
  const buttons = document.querySelectorAll('.lore-filter-btn[data-faction-filter]');
  if (!buttons.length) return;
  const cards = document.querySelectorAll('.character-card[data-faction]');
  buttons.forEach(btn => {
    btn.addEventListener('click', () => {
      const target = btn.dataset.factionFilter;
      buttons.forEach(b => b.setAttribute('aria-pressed', String(b === btn)));
      cards.forEach(card => {
        card.hidden = target !== 'all' && card.dataset.faction !== target;
      });
    });
  });
}

async function loadCards() {
  try {
    const response = await fetch('assets/artwork-web.json');
    if (response.ok) artManifest = await response.json();
  } catch (e) {
    console.warn('Artwork manifest unavailable', e);
  }

  try {
    const response = await fetch(CARD_DATA_URL, { cache: 'no-cache' });
    if (!response.ok) throw new Error(`Card database returned ${response.status}`);
    const payload = await response.json();
    if (!Array.isArray(payload.cards)) throw new Error('Card database shape was unexpected');
    state.all = payload.cards;

    document.querySelectorAll('[data-card-count], #stat-cards').forEach(el => {
      el.textContent = state.all.length.toLocaleString();
    });

    if ($('#faction-stage')) {
      const activeBtn = $('.faction-tab[aria-selected="true"]');
      renderFactionShowcase(activeBtn?.dataset.factionCode || 'BLUE');
    }

    document.querySelectorAll('.hero-fan [data-open-card]').forEach(btn => {
      btn.addEventListener('click', () => {
        const card = state.all.find(c => c.id === btn.dataset.openCard);
        if (card) openCard(card);
        else location.href = `cards.html?card=${encodeURIComponent(btn.dataset.openCard)}`;
      });
    });

    if (!$('#card-grid')) return;

    const types = [...new Set(state.all.flatMap(c => [...(c.types || []), ...(c.supertypes || [])]))].sort();
    $('#type-filter').insertAdjacentHTML('beforeend', types.map(t => `<option value="${esc(t)}">${esc(t)}</option>`).join(''));

    const keywords = [
      ...new Set(state.all.flatMap(c => [...Object.keys(c.keywords || {}), ...(/\bSuppress\b/i.test(c.text || '') ? ['Suppress'] : [])]))
    ].sort();
    $('#keyword-filter').insertAdjacentHTML('beforeend', keywords.map(k => `<option value="${esc(k)}">${esc(k)}</option>`).join(''));

    const p = new URLSearchParams(location.search);
    if (p.has('q') && !p.has('card-search')) $('#card-search').value = p.get('q');
    for (const id of [
      'card-search',
      'set-filter',
      'type-filter',
      'cost-filter',
      'keyword-filter',
      'knowledge-filter',
      'knowledge-color',
      'availability-filter',
      'sort-filter',
      'view-filter',
      'page-size',
      'faction-match'
    ]) {
      if (p.has(id)) {
        const el = $('#' + id);
        if (el && (el.tagName !== 'SELECT' || [...el.options].some(o => o.value === p.get(id)))) {
          el.value = p.get(id);
        }
      }
    }
    for (const o of document.querySelectorAll('input[name=faction]')) {
      o.checked = p.getAll('faction').includes(o.value);
    }

    renderCards();
    if (p.has('card')) {
      const card = state.all.find(c => c.id === p.get('card'));
      if (card) openCard(card);
      else $('#results-count').textContent += ' — linked card not found';
    }
  } catch (error) {
    if ($('#faction-stage')) renderFactionShowcase('BLUE');
    if (!$('#card-grid')) return;
    $('#results-count').textContent = 'ARCHIVE UNAVAILABLE';
    $('#card-grid').innerHTML = `<div class="empty-state">The card archive could not load. <button type="button" class="button button-quiet" onclick="location.reload()">Try again</button></div>`;
  }
}

/* Event Wiring */
if ($('#faction-stage')) {
  document.querySelectorAll('.faction-tab').forEach(btn => {
    btn.addEventListener('click', () => renderFactionShowcase(btn.dataset.factionCode));
  });
}

if ($('#card-grid')) {
  $('#card-search').addEventListener('input', () => {
    state.page = 0;
    renderCards();
  });
  [
    'set-filter',
    'type-filter',
    'cost-filter',
    'keyword-filter',
    'knowledge-filter',
    'knowledge-color',
    'availability-filter',
    'sort-filter',
    'view-filter',
    'page-size',
    'faction-match'
  ].forEach(id => {
    const el = $('#' + id);
    if (el) {
      el.addEventListener('change', () => {
        state.page = 0;
        renderCards();
      });
    }
  });
  $('#prev-page').addEventListener('click', () => {
    state.page--;
    renderCards();
    $('#cards').scrollIntoView({ behavior: 'smooth' });
  });
  $('#next-page').addEventListener('click', () => {
    state.page++;
    renderCards();
    $('#cards').scrollIntoView({ behavior: 'smooth' });
  });
  document.querySelectorAll('input[name=faction]').forEach(el =>
    el.addEventListener('change', () => {
      state.page = 0;
      renderCards();
    })
  );
  $('#reset-filters').addEventListener('click', () => {
    $('#card-search').value = '';
    for (const id of ['set-filter', 'type-filter', 'cost-filter', 'keyword-filter', 'knowledge-filter', 'knowledge-color']) {
      const el = $('#' + id);
      if (el) el.value = 'all';
    }
    document.querySelectorAll('input[name=faction]').forEach(el => {
      el.checked = false;
    });
    $('#availability-filter').value = 'deck';
    $('#sort-filter').value = 'name';
    $('#page-size').value = '24';
    $('#view-filter').value = 'gallery';
    $('#faction-match').value = 'any';
    state.page = 0;
    renderCards();
  });
}

if ($('#card-modal')) {
  $('#card-modal').addEventListener('click', e => {
    if (e.target.dataset.close) closeModal();
    if (e.target.dataset.transform) {
      const currentTitle = $('#modal-title')?.textContent;
      const currentCard = state.all.find(c => c.name === currentTitle);
      if (currentCard) cardTrail.push(currentCard.id);
      openCard(
        state.all.find(c => c.id === e.target.dataset.transform),
        true
      );
    }
    if (e.target.hasAttribute('data-back-card')) {
      openCard(
        state.all.find(c => c.id === cardTrail.pop()),
        true
      );
    }
  });

  document.addEventListener('keydown', e => {
    if (!$('#card-modal').classList.contains('is-open')) return;
    if (e.key === 'Escape') closeModal();
    if (e.key === 'Tab') {
      const focusables = [...$('#card-modal').querySelectorAll('button,a[href],input,select,[tabindex="0"]')];
      if (!focusables.length) return;
      if (e.shiftKey && document.activeElement === focusables[0]) {
        e.preventDefault();
        focusables.at(-1).focus();
      } else if (!e.shiftKey && document.activeElement === focusables.at(-1)) {
        e.preventDefault();
        focusables[0].focus();
      }
    }
  });
}

const menuToggle = $('#menu-toggle');
if (menuToggle) {
  menuToggle.addEventListener('click', () => {
    const nav = $('.nav-links');
    const open = nav.classList.toggle('is-open');
    menuToggle.setAttribute('aria-expanded', String(open));
  });
}

document.querySelectorAll('.nav-links a').forEach(a =>
  a.addEventListener('click', () => {
    $('.nav-links')?.classList.remove('is-open');
    menuToggle?.setAttribute('aria-expanded', 'false');
  })
);

if ($('#year')) $('#year').textContent = new Date().getFullYear();

initLoreFilters();
loadCards();
