import { tierInk, sealInk, buildStampFrame, buildStampGlyph, buildCompleteSingleInkGlyph, svgDoc } from './emblems.js';

const BUNDLE_VERSION = 6;
const bridge = window.StudyClockBridge || null;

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
  ledgerIndex: document.getElementById('ledger-index'),
  ledgerTrimmed: document.getElementById('ledger-trimmed'),
  ledgerHours: document.getElementById('ledger-hours'),
  stampMatrix: document.getElementById('stamp-matrix'),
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

function shortDate(text) {
  if (!text) return '';
  const m = String(text).match(/(\d+)\D+(\d+)/);
  if (m) return `${m[1].padStart(2, '0')}.${m[2].padStart(2, '0')}`;
  return String(text);
}

/** 网格里的平铺墨印 / 朱蓝双色套印（零实心底盘圆饼）。 */
function makeGridStamp(entry, dark) {
  const wrap = el('div', 'stamp-art');
  // 网格略收紧尺寸时也避免单层过淡
  const isSil = entry.displayStage === 1;
  const isTrim = entry.displayStage === 3;
  const primaryCol = isSil ? (dark ? '#8d8578' : '#8d8374') : tierInk(entry.tier, dark);
  const overCol = sealInk(dark);

  const pDiv = document.createElement('div');
  const pFrame = buildStampFrame(entry.tier, primaryCol, isSil, isTrim, false);
  const pGlyph = isTrim
    ? buildStampGlyph(entry.id, primaryCol, 'primary')
    : buildCompleteSingleInkGlyph(entry.id, primaryCol, isSil);
  setSvgFromTrusted(pDiv, svgDoc(pFrame + pGlyph));
  const pSvg = pDiv.firstChild;
  pSvg.setAttribute('class', 'ink-primary');
  wrap.appendChild(pSvg);

  if (isTrim) {
    const sDiv = document.createElement('div');
    const sFrame = buildStampFrame(entry.tier, overCol, false, true, true);
    const sGlyph = buildStampGlyph(entry.id, overCol, 'overprint');
    setSvgFromTrusted(sDiv, svgDoc(sFrame + sGlyph));
    const sSvg = sDiv.firstChild;
    sSvg.setAttribute('class', 'ink-overprint');
    wrap.appendChild(sSvg);
  }

  return wrap;
}

/** 详情检视卡里的大尺寸藏书票墨印（支持拖动双色墨印错版视差）。 */
function makeDetailStamp(entry, dark) {
  const stage = dom.emblemStage;
  stage.textContent = '';

  if (entry.displayStage === 0) {
    stage.appendChild(el('div', 'locked-ring', entry.hidden ? '—' : '+'));
    return;
  }

  // 网格略收紧尺寸时也避免单层过淡
  const isSil = entry.displayStage === 1;
  const isTrim = entry.displayStage === 3;
  const primaryCol = isSil ? (dark ? '#8d8578' : '#8d8374') : tierInk(entry.tier, dark);
  const overCol = sealInk(dark);

  const pDiv = document.createElement('div');
  const pFrame = buildStampFrame(entry.tier, primaryCol, isSil, isTrim, false);
  const pGlyph = isTrim
    ? buildStampGlyph(entry.id, primaryCol, 'primary')
    : buildCompleteSingleInkGlyph(entry.id, primaryCol, isSil);
  setSvgFromTrusted(pDiv, svgDoc(pFrame + pGlyph));
  const pSvg = pDiv.firstChild;
  pSvg.setAttribute('class', 'det-primary');
  stage.appendChild(pSvg);

  if (isTrim) {
    const sDiv = document.createElement('div');
    const sFrame = buildStampFrame(entry.tier, overCol, false, true, true);
    const sGlyph = buildStampGlyph(entry.id, overCol, 'overprint');
    setSvgFromTrusted(sDiv, svgDoc(sFrame + sGlyph));
    const sSvg = sDiv.firstChild;
    sSvg.setAttribute('class', 'det-overprint');
    stage.appendChild(sSvg);
  }
}

function renderLedger(data) {
  const yearNode = document.getElementById('archive-year');
  if (yearNode) yearNode.textContent = `ARCHIVE ${new Date().getFullYear()}`;
  const collected = String(data.totalCollected).padStart(2, '0');
  dom.ledgerIndex.textContent = `${collected}/${data.totalCount}`;
  dom.ledgerTrimmed.textContent = String(data.totalTrimmed);

  const hEntry = data.entries.find((e) => e.id === 'h100') || data.entries.find((e) => e.id === 'h30');
  dom.ledgerHours.textContent = hEntry ? `${hEntry.current}h` : '—';

  dom.stampMatrix.textContent = '';
  data.entries.forEach((entry) => {
    const dot = el('span', 'matrix-dot');
    dot.dataset.s = String(entry.displayStage);
    dot.dataset.tier = entry.tier;
    dom.stampMatrix.appendChild(dot);
  });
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
  ic.appendChild(makeGridStamp(entry, data.isDark));
  btn.appendChild(ic);

  const body = el('div', 'pinned-body');
  const row = el('div', 'pinned-title-row');
  row.appendChild(el('span', 'mono pinned-no', `NO.${entry.number}`));
  row.appendChild(el('span', '', entry.name));
  row.appendChild(el('span', 'mono pinned-tier', entry.tier + (entry.displayStage === 3 ? ' 套印' : '')));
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
    hdr.appendChild(el('span', `set-code${s.allCollected ? ' done' : ''}`, `${s.code} /`));
    hdr.appendChild(el('h2', 'set-title', s.title));
    if (s.allTrimmed) {
      hdr.appendChild(el('span', 'set-badge all-trimmed', '全套印'));
    } else if (s.allCollected) {
      hdr.appendChild(el('span', 'set-badge complete', '已集齐'));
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
        `印记 ${entry.number} ${entry.displayStage === 0 && entry.hidden ? '隐藏条目' : entry.name}，${entry.hasPendingReveal ? '待落印' : entry.stageLabel}`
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
        embWrap.appendChild(el('span', 'tile-empty-glyph', entry.hidden && !entry.hasPendingReveal ? '—' : '+'));
      } else {
        embWrap.appendChild(makeGridStamp(entry, data.isDark));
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
      } else if (entry.displayStage === 3 && entry.firstDateText) {
        bottom.appendChild(el('span', 'tile-date', shortDate(entry.firstDateText)));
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
  const yearNode = document.getElementById('archive-year');
  if (yearNode) yearNode.textContent = `ARCHIVE ${new Date().getFullYear()}`;
  const collected = String(data.totalCollected).padStart(2, '0');
  dom.totalCount.textContent = `${collected} / ${data.totalCount}`;
  if (data.totalTrimmed > 0) {
    dom.trimmedPill.textContent = `套印 ${data.totalTrimmed}`;
    dom.trimmedPill.hidden = false;
  } else {
    dom.trimmedPill.hidden = true;
  }
  dom.progressBar.setAttribute('aria-valuemax', String(data.totalCount));
  dom.progressBar.setAttribute('aria-valuenow', String(data.totalCollected));
  dom.progressFill.style.width = `${Math.round((data.totalCollected / Math.max(1, data.totalCount)) * 100)}%`;

  const srcText = data.bundleSource === 'hot' ? '热更新' : '内置';
  dom.bundleMeta.textContent = `印记 v${data.bundleVersion || BUNDLE_VERSION} (${srcText})`;

  renderLedger(data);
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
  dom.cardTier.textContent = entry.displayStage === 3 ? `${entry.tier} 双色套印` : `${entry.tier} ${entry.tierLabel}`;

  if (state.revealedStage) {
    const msgMap = { 1: '已初遇 显出铅影', 2: '已落单色墨印', 3: '已加盖朱砂套印' };
    dom.revealBanner.textContent = msgMap[state.revealedStage] || '';
    dom.revealBanner.hidden = false;
  } else {
    dom.revealBanner.hidden = true;
  }

  makeDetailStamp(entry, dark);

  dom.cardName.textContent = entry.displayStage === 0 && entry.hidden ? '未现印记' : entry.name;
  dom.cardSub.textContent = entry.displayStage > 0 && entry.bestMetric
    ? `${entry.displayStage === 3 ? '双色套印' : entry.stageLabel} | ${entry.bestMetric}`
    : entry.stageLabel;
  dom.cardNote.textContent = entry.displayStage === 0
    ? (entry.hidden ? '尚未显影。保持真实的学习与记录，它会在恰当的一刻落印。' : entry.clue)
    : entry.displayStage === 1
      ? entry.seenNote
      : entry.displayStage === 2
        ? entry.fullNote
        : entry.trimNote;

  dom.stageTrack.textContent = '';
  const nodes = [
    { label: '初遇', req: `${entry.seenTarget}${entry.unit}`, ok: entry.displayStage >= 1 },
    { label: '单印', req: `${entry.collectTarget}${entry.unit}`, ok: entry.displayStage >= 2 },
    { label: '套印', req: `${entry.trimTarget}${entry.unit}`, ok: entry.displayStage >= 3 },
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
    dom.cardDate.textContent = `首次落印 ${entry.firstDateText}`;
    dom.cardDate.hidden = false;
  } else {
    dom.cardDate.hidden = true;
  }

  dom.cardTip.hidden = entry.displayStage < 3;
  dom.btnPin.hidden = entry.displayStage === 0;
  dom.btnPin.textContent = entry.pinned ? '撤下展柜' : '置顶展柜';
  dom.btnClose.textContent = state.revealedStage ? '收妥' : '关闭';
}

function applyTiltVars(rx, ry) {
  dom.slab.style.setProperty('--rx', `${rx.toFixed(2)}deg`);
  dom.slab.style.setProperty('--ry', `${ry.toFixed(2)}deg`);
  dom.slab.style.setProperty('--sx', `${(40 + ry * 2.2).toFixed(1)}%`);
  dom.slab.style.setProperty('--sy', `${(32 - rx * 2.2).toFixed(1)}%`);
  // 真实 Risograph 双色套版微错位交互
  dom.slab.style.setProperty('--ox1', `${(-0.8 - ry * 0.14).toFixed(2)}px`);
  dom.slab.style.setProperty('--oy1', `${(-0.5 + rx * 0.12).toFixed(2)}px`);
  dom.slab.style.setProperty('--ox2', `${(1.1 + ry * 0.18).toFixed(2)}px`);
  dom.slab.style.setProperty('--oy2', `${(0.8 - rx * 0.16).toFixed(2)}px`);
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
    dom.liveStatus.textContent = `${entry.name} 已落印`;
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
  state.drag.ry = Math.max(-18, Math.min(18, state.drag.ry + dx * 0.14));
  state.drag.rx = Math.max(-16, Math.min(16, state.drag.rx - dy * 0.14));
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
