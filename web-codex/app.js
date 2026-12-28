import { buildCoinDefs, buildCoinBase, buildGlyphLayers, svgDoc } from './emblems.js';

const BUNDLE_VERSION = 5;
const bridge = window.StudyClockBridge || null;

window.addEventListener('error', (ev) => {
  bridge?.reportError(String(ev.message || 'unknown error'));
});
window.addEventListener('unhandledrejection', (ev) => {
  bridge?.reportError(String(ev.reason || 'unhandled rejection'));
});

let uidSeq = 0;
function nextUid(prefix) {
  uidSeq += 1;
  return `${prefix}${uidSeq}`;
}

const state = {
  data: null,
  inspectingId: null,
  revealedStage: null,
  drag: { active: false, pointerId: null, lastX: 0, lastY: 0, rx: 0, ry: 0 },
};

const dom = {
  trimmedPill: document.getElementById('trimmed-pill'),
  totalCount: document.getElementById('total-count'),
  progressBar: document.getElementById('total-progress-bar'),
  progressFill: document.getElementById('total-progress-fill'),
  pinned: document.getElementById('pinned-container'),
  sets: document.getElementById('sets-container'),
  bundleMeta: document.getElementById('bundle-meta'),
  btnHotUpdate: document.getElementById('btn-hot-update'),
  dialog: document.getElementById('detail-dialog'),
  scrim: document.getElementById('dialog-scrim'),
  slab: document.getElementById('slab'),
  slabFace: document.getElementById('slab-face'),
  revealFlash: document.getElementById('reveal-flash'),
  cardNo: document.getElementById('card-no'),
  cardTier: document.getElementById('card-tier'),
  revealBanner: document.getElementById('reveal-banner'),
  emblemStage: document.getElementById('emblem-stage'),
  cardName: document.getElementById('card-name'),
  cardSub: document.getElementById('card-sub'),
  cardNote: document.getElementById('card-note'),
  stageTrack: document.getElementById('stage-track'),
  cardProgress: document.getElementById('card-progress-text'),
  cardDate: document.getElementById('card-date'),
  cardTip: document.getElementById('card-tip'),
  btnPin: document.getElementById('btn-pin'),
  btnClose: document.getElementById('btn-close'),
  liveStatus: document.getElementById('live-status'),
};

function el(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined && text !== null) node.textContent = text;
  return node;
}

function setSvgFromTrusted(container, svgString) {
  const doc = new DOMParser().parseFromString(svgString, 'image/svg+xml');
  if (doc.documentElement) {
    container.appendChild(document.importNode(doc.documentElement, true));
  }
}

function lerpHex(hexA, hexB, t) {
  const a = parseInt(hexA.slice(1), 16);
  const b = parseInt(hexB.slice(1), 16);
  const r = Math.round(((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
  const g = Math.round(((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
  const bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
  return `#${((1 << 24) + (r << 16) + (g << 8) + bl).toString(16).slice(1)}`;
}

/** 雕币侧壁渐变色带（深 -> 浅，模拟柔和 CNC 金属倒角）。 */
function coinEdgeRamp(tier, isTrim, dark) {
  if (tier === 'EX') return ['#0b0b0e', '#4c4f58'];
  if (tier === 'SSR') return dark ? ['#21190c', '#8f743e'] : ['#9c8452', '#d7c396'];
  if (tier === 'SR') return dark ? ['#1b2128', '#68798a'] : ['#8b9cad', '#c8d3dc'];
  return isTrim
    ? (dark ? ['#3d3118', '#9e8249'] : ['#9d8759', '#cfc09e'])
    : (dark ? ['#181715', '#3d3b36'] : ['#beb9ae', '#dedad2']);
}

function glyphEdgeRamp(tier, dark) {
  if (tier === 'EX') return ['#5f646e', '#bfc4ce'];
  if (tier === 'SSR') return dark ? ['#4d3d1d', '#b89858'] : ['#3d2e11', '#85692d'];
  if (tier === 'SR') return dark ? ['#394a5c', '#8fa3b8'] : ['#182838', '#4a647e'];
  return dark ? ['#3e3c37', '#7f7a71'] : ['#24221f', '#58544d'];
}

/** 网格里的极简 2.5D 雕币（柔和落影 + 轻薄侧边 + 哑光/雾银/香槟金/黑曜币面）。 */
function make25DEmblem(entry, dark) {
  const wrap = el('div', 'emblem-25d');
  const isSil = entry.displayStage === 1;
  const isTrim = entry.displayStage === 3;
  const uid = nextUid('g');

  if (!isSil) {
    const sh = el('div', 'e25-shadow');
    setSvgFromTrusted(sh, svgDoc(`<circle cx="50" cy="50" r="41" fill="#000000"/>`));
    wrap.appendChild(sh);

    if (entry.tier !== 'R' || isTrim) {
      const [edgeDark] = coinEdgeRamp(entry.tier, isTrim, dark);
      const depth = el('div', 'e25-rim-depth');
      setSvgFromTrusted(depth, svgDoc(`<circle cx="50" cy="50" r="41" fill="${edgeDark}"/>`));
      wrap.appendChild(depth);
    }
  }

  const defs = buildCoinDefs(uid, entry.tier, dark, isSil, isTrim);
  const c = buildCoinBase(entry.tier, isTrim, isSil, uid);
  const g = buildGlyphLayers(entry.id, isSil, uid);
  const combined = c.disc + c.bezel + c.rim + g.back + g.main + (isSil ? '' : g.front);
  const div = document.createElement('div');
  setSvgFromTrusted(div, svgDoc(combined, defs));
  wrap.appendChild(div.firstChild);
  return wrap;
}

/** 详情展牌里的真 3D 雕币（紧贴金属厚边 + 柔和落影 + 曲率玻璃 + EX 倾斜珍珠母微虹彩）。 */
function make3DEmblem(entry, dark) {
  const stage = dom.emblemStage;
  stage.textContent = '';

  if (entry.displayStage === 0) {
    stage.appendChild(el('div', 'locked-ring', entry.hidden ? '—' : '?'));
    return;
  }

  const isSil = entry.displayStage === 1;
  const isTrim = entry.displayStage === 3;
  const tier = entry.tier;
  const uid = nextUid('d');
  const defs = buildCoinDefs(uid, tier, dark, isSil, isTrim);
  const c = buildCoinBase(tier, isTrim, isSil, uid);
  const g = buildGlyphLayers(entry.id, isSil, uid);
  const [ce0, ce1] = coinEdgeRamp(tier, isTrim, dark);
  const [ge0, ge1] = glyphEdgeRamp(tier, dark);

  // 单一共享 defs SVG，避免同页重复 gradient id
  const defsWrap = document.createElement('div');
  defsWrap.className = 'emb-defs-holder';
  setSvgFromTrusted(defsWrap, `<svg width="0" height="0" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">${defs}</svg>`);
  stage.appendChild(defsWrap.firstChild);

  // 1) 柔和接地落影（随手指倾角漂移）
  const shDiv = el('div', 'emb-layer emb-shadow');
  setSvgFromTrusted(shDiv, svgDoc(`<circle cx="50" cy="50" r="41" fill="#000000"/>`));
  stage.appendChild(shDiv);

  // 2) CNC 雕币侧壁（1.5px 紧密渐暗步进）
  if (!isSil) {
    const zSteps = tier === 'EX' ? [3, 4.5, 6, 7.5, 9, 10.5] : tier === 'SSR' ? [4.5, 6, 7.5, 9, 10.5] : tier === 'SR' ? [6, 7.5, 9, 10.5] : [8.5, 10.5];
    zSteps.forEach((z, idx) => {
      const t = zSteps.length > 1 ? idx / (zSteps.length - 1) : 1;
      const col = lerpHex(ce0, ce1, t);
      const d = el('div', 'emb-layer emb-wall');
      d.style.transform = `translateZ(${z}px)`;
      setSvgFromTrusted(d, svgDoc(`<circle cx="50" cy="50" r="41" fill="${col}"/>`));
      stage.appendChild(d);
    });
  }

  // 3) 雕币顶面（哑光盲压 / 雾银 / 香槟金双细圈 / 黑曜釉面）
  const faceDiv = el('div', 'emb-layer emb-coin-face');
  setSvgFromTrusted(faceDiv, svgDoc(c.disc + c.bezel + c.rim));
  stage.appendChild(faceDiv);

  // 4) 浮雕柔影（紧贴币面，不悬空）
  if (!isSil) {
    const shG = buildGlyphLayers(entry.id, false, `${uid}sh`, '#000000');
    const gsDiv = el('div', 'emb-layer emb-glyph-shadow');
    setSvgFromTrusted(gsDiv, svgDoc(shG.back + shG.main + shG.front));
    stage.appendChild(gsDiv);
  }

  // 5) 浮雕厚边（克制 2–4 层紧贴侧壁）
  if (!isSil) {
    const gSteps = tier === 'R' ? [14.5, 17, 19.5] : [14, 15.8, 17.6, 19.4];
    gSteps.forEach((z, idx) => {
      const t = gSteps.length > 1 ? idx / (gSteps.length - 1) : 1;
      const col = lerpHex(ge0, ge1, t);
      const wg = buildGlyphLayers(entry.id, false, `${uid}gw${idx}`, col);
      const d = el('div', 'emb-layer emb-glyph-wall');
      d.style.transform = `translateZ(${z}px)`;
      setSvgFromTrusted(d, svgDoc(wg.back + wg.main));
      stage.appendChild(d);
    });
  }

  // 6) 浮雕金属顶面
  const gDiv = el('div', 'emb-layer emb-glyph-main');
  if (isSil) gDiv.style.transform = 'translateZ(15px)';
  setSvgFromTrusted(gDiv, svgDoc(g.back + g.main));
  stage.appendChild(gDiv);

  // 7) 中心微凸星核
  if (!isSil && g.front) {
    const fg = el('div', 'emb-layer emb-front');
    setSvgFromTrusted(fg, svgDoc(g.front));
    stage.appendChild(fg);
  }

  // 8) 柔和玻璃穹顶光斑（SR / SSR / EX）
  if (!isSil && tier !== 'R') {
    stage.appendChild(el('div', 'emb-layer emb-crystal'));
  }

  // 9) EX 专属极克制珍珠母虹彩（静止时透明，仅随手指倾斜浮现）
  if (!isSil && tier === 'EX') {
    stage.appendChild(el('div', 'emb-layer emb-pearl'));
  }
}

function renderPinned(data) {
  dom.pinned.textContent = '';
  if (!data.pinnedId) return;
  const entry = data.entries.find((e) => e.id === data.pinnedId && e.displayStage >= 1);
  if (!entry) return;

  const btn = el('button', 'pinned-strip');
  btn.type = 'button';
  btn.dataset.tier = entry.tier;
  if (entry.displayStage === 3) btn.classList.add('is-trimmed');

  const ic = el('div', 'pinned-icon');
  ic.appendChild(make25DEmblem(entry, data.isDark));
  btn.appendChild(ic);

  const body = el('div', 'pinned-body');
  const row = el('div', 'pinned-title-row');
  row.appendChild(el('span', 'mono pinned-no', `NO.${entry.number}`));
  row.appendChild(el('span', '', entry.name));
  row.appendChild(el('span', 'mono pinned-tier', entry.tier + (entry.displayStage === 3 ? ' 镀层' : '')));
  body.appendChild(row);
  body.appendChild(el('div', 'pinned-metric', entry.bestMetric));
  btn.appendChild(body);
  btn.appendChild(el('span', 'pinned-tag', '展柜'));

  btn.addEventListener('click', () => openDetail(entry.id));
  dom.pinned.appendChild(btn);
}

function renderSets(data) {
  dom.sets.textContent = '';
  data.sets.forEach((s) => {
    const sec = el('section', 'set-section');
    const hdr = el('div', 'set-header');
    hdr.appendChild(el('span', `set-code${s.allCollected ? ' done' : ''}`, s.code));
    hdr.appendChild(el('h2', 'set-title', s.title));
    if (s.allTrimmed) {
      hdr.appendChild(el('span', 'set-badge all-trimmed', '全镀层'));
    } else if (s.allCollected) {
      hdr.appendChild(el('span', 'set-badge complete', '已收齐'));
    } else {
      hdr.appendChild(el('span', 'set-count', `${s.collectedCount} / ${s.totalCount}`));
    }
    sec.appendChild(hdr);

    const grid = el('div', 'tile-grid');
    data.entries.filter((e) => e.setKey === s.key).forEach((entry) => {
      const tile = el('button', 'tile');
      tile.type = 'button';
      tile.dataset.stage = String(entry.displayStage);
      tile.dataset.tier = entry.tier;
      if (entry.hasPendingReveal) tile.classList.add('is-pending');
      tile.setAttribute(
        'aria-label',
        `图鉴 ${entry.number} ${entry.displayStage === 0 && entry.hidden ? '隐藏条目' : entry.name}，${entry.hasPendingReveal ? '待登记' : entry.stageLabel}`
      );

      const top = el('div', 'tile-top');
      top.appendChild(el('span', 'tile-no', entry.number));
      if (entry.hasPendingReveal) {
        top.appendChild(el('span', 'pending-dot'));
      } else if (entry.displayStage >= 2) {
        top.appendChild(el('span', 'tile-tier', entry.tier));
      }
      tile.appendChild(top);

      const embWrap = el('div', 'tile-emblem-wrap');
      if (entry.displayStage === 0) {
        embWrap.appendChild(el('span', 'tile-empty-glyph', entry.hidden && !entry.hasPendingReveal ? '—' : '○'));
      } else {
        embWrap.appendChild(make25DEmblem(entry, data.isDark));
      }
      tile.appendChild(embWrap);

      const bottom = el('div', 'tile-bottom');
      bottom.appendChild(el('span', 'tile-name', entry.displayStage === 0 && entry.hidden ? '未现' : entry.name));
      if (entry.displayStage === 1 || entry.displayStage === 2) {
        const bar = el('div', 'tile-bar');
        const fill = document.createElement('i');
        fill.style.width = `${Math.round(entry.progress * 100)}%`;
        bar.appendChild(fill);
        bottom.appendChild(bar);
      } else if (entry.displayStage === 3) {
        bottom.appendChild(el('span', 'tile-trim-dot'));
      }
      tile.appendChild(bottom);

      tile.addEventListener('click', () => openDetail(entry.id));
      grid.appendChild(tile);
    });
    sec.appendChild(grid);
    dom.sets.appendChild(sec);
  });
}

function renderAll(data) {
  if (!data || !data.ready) return;
  document.documentElement.dataset.theme = data.isDark ? 'dark' : 'light';
  const collected = String(data.totalCollected).padStart(2, '0');
  dom.totalCount.textContent = `${collected} / ${data.totalCount}`;
  if (data.totalTrimmed > 0) {
    dom.trimmedPill.textContent = `镀层 ${data.totalTrimmed}`;
    dom.trimmedPill.hidden = false;
  } else {
    dom.trimmedPill.hidden = true;
  }
  dom.progressBar.setAttribute('aria-valuemax', String(data.totalCount));
  dom.progressBar.setAttribute('aria-valuenow', String(data.totalCollected));
  dom.progressFill.style.width = `${Math.round((data.totalCollected / Math.max(1, data.totalCount)) * 100)}%`;

  const srcText = data.bundleSource === 'hot' ? '热更新' : '内置';
  dom.bundleMeta.textContent = `图鉴 v${data.bundleVersion || BUNDLE_VERSION} (${srcText})`;

  renderPinned(data);
  renderSets(data);

  if (state.inspectingId && dom.dialog.open) {
    const entry = data.entries.find((e) => e.id === state.inspectingId);
    if (entry) populateDetail(entry, data.isDark);
  }
}

function populateDetail(entry, dark) {
  dom.slab.dataset.stage = String(entry.displayStage);
  dom.slab.dataset.tier = entry.tier;
  dom.cardNo.textContent = `NO.${entry.number} | ${entry.setTitle}`;
  dom.cardTier.textContent = `${entry.tier} ${entry.displayStage === 3 ? '镀层' : entry.tierLabel}`;

  if (state.revealedStage) {
    const msgMap = { 1: '已初遇 轮廓显影', 2: '已收录至档案', 3: '已刻下镀层' };
    dom.revealBanner.textContent = msgMap[state.revealedStage] || '';
    dom.revealBanner.hidden = false;
  } else {
    dom.revealBanner.hidden = true;
  }

  make3DEmblem(entry, dark);

  dom.cardName.textContent = entry.displayStage === 0 && entry.hidden ? '未现孤品' : entry.name;
  dom.cardSub.textContent = entry.displayStage > 0 && entry.bestMetric
    ? `${entry.stageLabel} | ${entry.bestMetric}`
    : entry.stageLabel;
  dom.cardNote.textContent = entry.displayStage === 0
    ? (entry.hidden ? '线索未显。保持真实的学习与记录，它会在恰当的一刻出现。' : entry.clue)
    : entry.displayStage === 1
      ? entry.seenNote
      : entry.displayStage === 2
        ? entry.fullNote
        : entry.trimNote;

  dom.stageTrack.textContent = '';
  const nodes = [
    { label: '初遇', req: `${entry.seenTarget}${entry.unit}`, ok: entry.displayStage >= 1 },
    { label: '收录', req: `${entry.collectTarget}${entry.unit}`, ok: entry.displayStage >= 2 },
    { label: '镀层', req: `${entry.trimTarget}${entry.unit}`, ok: entry.displayStage >= 3 },
  ];
  nodes.forEach((n, idx) => {
    if (idx > 0) dom.stageTrack.appendChild(el('span', `stage-line${n.ok ? ' reached' : ''}`));
    const node = el('div', `stage-node${n.ok ? ' reached' : ''}`);
    node.appendChild(el('span', 'stage-dot'));
    node.appendChild(el('span', '', n.label));
    node.appendChild(el('span', 'stage-req', n.req));
    dom.stageTrack.appendChild(node);
  });

  if (entry.displayStage < 3) {
    const nextReq = entry.displayStage === 0 ? entry.seenTarget : entry.displayStage === 1 ? entry.collectTarget : entry.trimTarget;
    dom.cardProgress.textContent = `当前 ${entry.current} / ${nextReq} ${entry.unit}`;
    dom.cardProgress.hidden = false;
  } else {
    dom.cardProgress.hidden = true;
  }

  if (entry.displayStage > 0 && entry.firstDateText) {
    dom.cardDate.textContent = `首次印记 ${entry.firstDateText}`;
    dom.cardDate.hidden = false;
  } else {
    dom.cardDate.hidden = true;
  }

  dom.cardTip.hidden = entry.displayStage < 2;
  dom.btnPin.hidden = entry.displayStage === 0;
  dom.btnPin.textContent = entry.pinned ? '撤下展柜' : '置顶展柜';
  dom.btnClose.textContent = state.revealedStage ? '收妥' : '关闭';
}

function applyTiltVars(rx, ry) {
  const mag = Math.min(1, Math.hypot(rx, ry) / 18);
  dom.slab.style.setProperty('--rx', `${rx.toFixed(2)}deg`);
  dom.slab.style.setProperty('--ry', `${ry.toFixed(2)}deg`);
  dom.slab.style.setProperty('--sx', `${(40 + ry * 2.2).toFixed(1)}%`);
  dom.slab.style.setProperty('--sy', `${(34 - rx * 2.2).toFixed(1)}%`);
  dom.slab.style.setProperty('--holo-ang', `${(130 + ry * 2.6 - rx * 1.4).toFixed(1)}deg`);
  dom.slab.style.setProperty('--shx', `${(-ry * 0.55).toFixed(2)}px`);
  dom.slab.style.setProperty('--shy', `${(rx * 0.45 + 8).toFixed(2)}px`);
  dom.slab.style.setProperty('--pearl-op', (mag * 0.65).toFixed(2));
}

function resetTilt(withSpring = true) {
  state.drag.rx = 0;
  state.drag.ry = 0;
  dom.slab.classList.toggle('is-springing', withSpring);
  applyTiltVars(0, 0);
}

function openDetail(id) {
  if (!state.data) return;
  const entry = state.data.entries.find((e) => e.id === id);
  if (!entry) return;
  state.inspectingId = id;

  if (entry.hasPendingReveal) {
    state.revealedStage = entry.liveStage;
    bridge?.haptic('reveal');
    bridge?.acknowledge(id);
    dom.liveStatus.textContent = `${entry.name} 已更新状态`;
    populateDetail({ ...entry, displayStage: entry.liveStage, hasPendingReveal: false }, state.data.isDark);
    dom.revealFlash.classList.remove('is-flashing');
    void dom.revealFlash.offsetWidth;
    dom.revealFlash.classList.add('is-flashing');
  } else {
    state.revealedStage = null;
    bridge?.haptic('tick');
    populateDetail(entry, state.data.isDark);
  }

  resetTilt(false);
  if (!dom.dialog.open) dom.dialog.showModal();
}

function closeDetail() {
  state.inspectingId = null;
  state.revealedStage = null;
  if (dom.dialog.open) dom.dialog.close();
}

dom.slabFace.addEventListener('pointerdown', (ev) => {
  state.drag.active = true;
  state.drag.pointerId = ev.pointerId;
  state.drag.lastX = ev.clientX;
  state.drag.lastY = ev.clientY;
  dom.slab.classList.remove('is-springing');
  dom.slabFace.setPointerCapture?.(ev.pointerId);
});

dom.slabFace.addEventListener('pointermove', (ev) => {
  if (!state.drag.active || ev.pointerId !== state.drag.pointerId) return;
  const dx = ev.clientX - state.drag.lastX;
  const dy = ev.clientY - state.drag.lastY;
  state.drag.lastX = ev.clientX;
  state.drag.lastY = ev.clientY;
  state.drag.ry = Math.max(-22, Math.min(22, state.drag.ry + dx * 0.14));
  state.drag.rx = Math.max(-18, Math.min(18, state.drag.rx - dy * 0.14));
  applyTiltVars(state.drag.rx, state.drag.ry);
});

function endDrag() {
  if (!state.drag.active) return;
  state.drag.active = false;
  state.drag.pointerId = null;
  resetTilt(true);
}
dom.slabFace.addEventListener('pointerup', endDrag);
dom.slabFace.addEventListener('pointercancel', endDrag);

dom.scrim.addEventListener('click', (ev) => {
  if (ev.target === dom.scrim) closeDetail();
});
dom.btnClose.addEventListener('click', closeDetail);
dom.btnPin.addEventListener('click', () => {
  if (state.inspectingId) {
    bridge?.haptic('confirm');
    bridge?.togglePin(state.inspectingId);
  }
});
dom.btnHotUpdate.addEventListener('click', () => {
  bridge?.haptic('tick');
  bridge?.requestHotUpdate();
});

window.__codexReceiveState = (rawJson) => {
  try {
    state.data = typeof rawJson === 'string' ? JSON.parse(rawJson) : rawJson;
    renderAll(state.data);
  } catch (e) {
    bridge?.reportError(`state parse: ${e.message}`);
  }
};

(function init() {
  if (bridge && typeof bridge.getStateJson === 'function') {
    window.__codexReceiveState(bridge.getStateJson());
    bridge.markReady(BUNDLE_VERSION);
  }
})();
