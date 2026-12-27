import { buildEmblemLayers, svgDoc } from './emblems.js';

const BUNDLE_VERSION = 3;
const bridge = window.StudyClockBridge || null;

// 全局错误上报：触发 Kotlin 启动看门狗自动回滚
window.addEventListener('error', (ev) => {
  bridge?.reportError(String(ev.message || 'unknown error'));
});
window.addEventListener('unhandledrejection', (ev) => {
  bridge?.reportError(String(ev.reason || 'unhandled rejection'));
});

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

function tierColors(tier, isSil, dark) {
  const gold = dark ? '#f0d284' : '#b8841b';
  if (isSil) {
    const sil = dark ? '#616d6b' : '#838f8c';
    return { main: sil, sub: sil, gold, isEx: false, isOverride: false };
  }
  switch (tier) {
    case 'SR':
      return { main: dark ? '#8db5ff' : '#2e5db0', sub: dark ? '#5778c7' : '#6b8fd1', gold, isEx: false, isOverride: false };
    case 'SSR':
      return { main: dark ? '#eac773' : '#9d6e10', sub: dark ? '#b88a2e' : '#c99b38', gold, isEx: false, isOverride: false };
    case 'EX':
      return { main: dark ? '#d6b4ff' : '#6b3fb5', sub: dark ? '#7ce8e0' : '#2a9d99', gold, isEx: true, isOverride: false };
    default:
      return { main: dark ? '#8fb4af' : '#3e6b64', sub: dark ? '#5d7a76' : '#74968f', gold, isEx: false, isOverride: false };
  }
}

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

function make25DEmblem(entry, dark) {
  const wrap = el('div', 'emblem-25d');
  const isSil = entry.displayStage === 1;
  const isTrim = entry.displayStage === 3;
  const cols = tierColors(entry.tier, isSil, dark);
  const layers = buildEmblemLayers(entry.id, isSil, isTrim, cols);

  if (!isSil) {
    const sh = el('div', 'e25-shadow');
    const shCols = { main: '#000000', sub: '#000000', gold: '#000000', isEx: false, isOverride: true };
    const shLayers = buildEmblemLayers(entry.id, false, false, shCols);
    setSvgFromTrusted(sh, svgDoc(shLayers.main));
    wrap.appendChild(sh);
  }
  const svgContainer = document.createElement('div');
  setSvgFromTrusted(svgContainer, svgDoc(layers.back + layers.main + (isSil ? '' : layers.front)));
  wrap.appendChild(svgContainer.firstChild);
  return wrap;
}

function make3DEmblem(entry, dark) {
  const stage = dom.emblemStage;
  stage.textContent = '';

  if (entry.displayStage === 0) {
    const ring = el('div', 'locked-ring', entry.hidden ? '—' : '?');
    stage.appendChild(ring);
    return;
  }

  const isSil = entry.displayStage === 1;
  const isTrim = entry.displayStage === 3;
  const cols = tierColors(entry.tier, isSil, dark);
  const layers = buildEmblemLayers(entry.id, isSil, isTrim, cols);
  const edgeCol = isTrim ? (dark ? '#7a5d22' : '#795c24') : (dark ? '#233130' : '#4a5a56');
  const coreEdgeCol = dark ? '#1f282a' : '#43514e';

  // Plane 0: recessed chamber dial
  const chamber = el('div', 'emb-layer emb-chamber');
  const tickColor = isTrim ? cols.gold : cols.sec;
  let ticks = '';
  if (!isSil) {
    for (let k = 0; k < 24; k++) {
      const a = (k * Math.PI) / 12;
      const r1 = k % 6 === 0 ? 35 : 39;
      const x1 = (50 + Math.cos(a) * r1).toFixed(1);
      const y1 = (50 + Math.sin(a) * r1).toFixed(1);
      const x2 = (50 + Math.cos(a) * 42).toFixed(1);
      const y2 = (50 + Math.sin(a) * 42).toFixed(1);
      ticks += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${tickColor}" stroke-opacity="${k % 6 === 0 ? 0.34 : 0.16}" stroke-width="${k % 6 === 0 ? 1.6 : 1}"/>`;
    }
  }
  const chSvg = svgDoc(
    `<defs><radialGradient id="cg"><stop offset="0%" stop-color="${tickColor}" stop-opacity="${isSil ? 0.08 : 0.20}"/><stop offset="100%" stop-color="${tickColor}" stop-opacity="0"/></radialGradient></defs>`
    + `<circle cx="50" cy="50" r="46" fill="url(#cg)"/>`
    + `<circle cx="50" cy="50" r="43" fill="none" stroke="${tickColor}" stroke-opacity="0.22" stroke-width="1"/>`
    + ticks
  );
  setSvgFromTrusted(chamber, chSvg);
  stage.appendChild(chamber);

  // Plane 1: cast shadow
  const shCols = { main: '#000', sub: '#000', gold: '#000', isEx: false, isOverride: true };
  const shL = buildEmblemLayers(entry.id, isSil, isTrim, shCols);
  const shDiv = el('div', 'emb-layer emb-shadow');
  setSvgFromTrusted(shDiv, svgDoc(shL.back + shL.main));
  stage.appendChild(shDiv);

  // Plane 2: extruded outer rim walls
  const wallCols = { main: edgeCol, sub: edgeCol, gold: edgeCol, isEx: false, isOverride: true };
  const wallL = buildEmblemLayers(entry.id, isSil, isTrim, wallCols);
  ['emb-wall-1', 'emb-wall-2', 'emb-wall-3'].forEach((cls) => {
    const d = el('div', `emb-layer ${cls}`);
    setSvgFromTrusted(d, svgDoc(wallL.back));
    stage.appendChild(d);
  });

  // Plane 3: outer rim face
  const backDiv = el('div', 'emb-layer emb-back');
  setSvgFromTrusted(backDiv, svgDoc(layers.back));
  stage.appendChild(backDiv);

  // Plane 4: extruded hero relief walls + face
  const mainWallCols = { main: coreEdgeCol, sub: coreEdgeCol, gold: coreEdgeCol, isEx: false, isOverride: true };
  const mainWallL = buildEmblemLayers(entry.id, isSil, false, mainWallCols);
  ['emb-main-wall-1', 'emb-main-wall-2', 'emb-main-wall-3'].forEach((cls) => {
    const d = el('div', `emb-layer ${cls}`);
    setSvgFromTrusted(d, svgDoc(mainWallL.main));
    stage.appendChild(d);
  });
  const mainDiv = el('div', 'emb-layer emb-main');
  setSvgFromTrusted(mainDiv, svgDoc(layers.main));
  stage.appendChild(mainDiv);

  // Plane 5: floating front core + sparkle motes
  if (!isSil && layers.front) {
    const fSh = el('div', 'emb-layer emb-front-shadow');
    setSvgFromTrusted(fSh, svgDoc(shL.front));
    stage.appendChild(fSh);
    const fDiv = el('div', 'emb-layer emb-front');
    setSvgFromTrusted(fDiv, svgDoc(layers.front));
    stage.appendChild(fDiv);
  }
  if (!isSil && (isTrim || entry.tier === 'SSR' || entry.tier === 'EX')) {
    const mDiv = el('div', 'emb-layer emb-motes');
    const mc = dark ? (entry.tier === 'EX' ? '#7ce8e0' : '#ffffff') : (entry.tier === 'EX' ? '#8b5cf6' : '#f5b942');
    const dotCol = dark ? '#ffffff' : '#ffffff';
    const motes = `<path d="M16,20 Q16,24 20,24 Q16,24 16,28 Q16,24 12,24 Q16,24 16,20Z" fill="${mc}" opacity="0.92"/>`
      + `<path d="M84,18 Q84,21 87,21 Q84,21 84,24 Q84,21 81,21 Q84,21 84,18Z" fill="${cols.gold}" opacity="0.9"/>`
      + `<circle cx="80" cy="79" r="1.9" fill="${dark ? '#ffffff' : cols.gold}" opacity="0.8"/>`
      + `<circle cx="21" cy="74" r="1.6" fill="${mc}" opacity="0.75"/>`;
    setSvgFromTrusted(mDiv, svgDoc(motes));
    stage.appendChild(mDiv);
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
  if (entry.displayStage === 3 || (entry.displayStage === 2 && entry.tier !== 'R')) btn.classList.add('has-shimmer');

  const ic = el('div', 'pinned-icon');
  ic.appendChild(make25DEmblem(entry, data.isDark));
  btn.appendChild(ic);

  const body = el('div', 'pinned-body');
  const row = el('div', 'pinned-title-row');
  row.appendChild(el('span', 'mono pinned-no', `No.${entry.number}`));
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
      hdr.appendChild(el('span', 'set-badge all-trimmed', 'ALL TRIMMED'));
    } else if (s.allCollected) {
      hdr.appendChild(el('span', 'set-badge complete', 'COMPLETE'));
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
      if (entry.displayStage === 3 || (entry.displayStage === 2 && (entry.tier === 'SSR' || entry.tier === 'EX'))) {
        tile.classList.add('has-shimmer');
      }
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
      const shownName = entry.displayStage === 0 && entry.hidden ? '未现' : entry.name;
      bottom.appendChild(el('span', 'tile-name', shownName));
      if (entry.displayStage === 1 || entry.displayStage === 2) {
        const bar = el('div', 'tile-bar');
        const fill = document.createElement('i');
        fill.style.width = `${Math.round(entry.progress * 100)}%`;
        bar.appendChild(fill);
        bottom.appendChild(bar);
      } else if (entry.displayStage === 3) {
        bottom.appendChild(el('span', 'tile-trim-label', '镀层'));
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
    const msgMap = { 1: '已初遇 新轮廓显影', 2: '已收录至档案', 3: '已升级镀层闪卡' };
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

  // 三阶轨道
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

function resetTilt(withSpring = true) {
  state.drag.rx = 0;
  state.drag.ry = 0;
  dom.slab.classList.toggle('is-springing', withSpring);
  dom.slab.style.setProperty('--rx', '0deg');
  dom.slab.style.setProperty('--ry', '0deg');
  dom.slab.style.setProperty('--rscale', '1');
  dom.slab.style.setProperty('--sx', '50%');
  dom.slab.style.setProperty('--sy', '50%');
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
    // 立即按新阶段渲染，避免闪烁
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

// 3D 拖拽倾斜手势（pointer capture 保证移出卡片依然丝滑）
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
  dom.slab.style.setProperty('--rx', `${state.drag.rx.toFixed(2)}deg`);
  dom.slab.style.setProperty('--ry', `${state.drag.ry.toFixed(2)}deg`);
  dom.slab.style.setProperty('--sx', `${(50 + state.drag.ry * 2.0).toFixed(1)}%`);
  dom.slab.style.setProperty('--sy', `${(50 - state.drag.rx * 2.0).toFixed(1)}%`);
});

function endDrag() {
  if (!state.drag.active) return;
  state.drag.active = false;
  state.drag.pointerId = null;
  resetTilt(true);
}
dom.slabFace.addEventListener('pointerup', endDrag);
dom.slabFace.addEventListener('pointercancel', endDrag);

// 点击空白处 light dismiss（兼容旧版 WebView）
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

// 暴露给 Kotlin 的数据推送入口
window.__codexReceiveState = (rawJson) => {
  try {
    state.data = typeof rawJson === 'string' ? JSON.parse(rawJson) : rawJson;
    renderAll(state.data);
  } catch (e) {
    bridge?.reportError(`state parse: ${e.message}`);
  }
};

// 初始化：从 Kotlin 拉取首帧并回报启动成功（解除看门狗）
(function init() {
  if (bridge && typeof bridge.getStateJson === 'function') {
    window.__codexReceiveState(bridge.getStateJson());
    bridge.markReady(BUNDLE_VERSION);
  }
})();
