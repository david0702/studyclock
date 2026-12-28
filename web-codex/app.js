import { buildMetalDefs, buildTierFrame, buildGlyphLayers, svgDoc } from './emblems.js';

const BUNDLE_VERSION = 4;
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

function wallRamp(tier, isTrim, dark) {
  if (tier === 'EX') return ['#220e47', '#5a3a9c'];
  if (tier === 'SSR') return ['#3c2202', '#9e6b12'];
  if (tier === 'SR') return isTrim ? ['#42240c', '#9e6632'] : ['#0f224a', '#3560b0'];
  return isTrim ? ['#472f06', '#9b6f1c'] : (dark ? ['#182321', '#3b4e4b'] : ['#3c4e4a', '#6e8480']);
}

function glyphWallRamp(tier, isTrim, dark) {
  if (tier === 'EX') return ['#26144d', '#5878a8'];
  if (tier === 'SSR') return ['#422603', '#a66e10'];
  if (tier === 'SR') return ['#122758', '#416dc0'];
  return isTrim ? (dark ? ['#1e2a28', '#4c6662'] : ['#233b37', '#4e6e68']) : (dark ? ['#182220', '#3d524e'] : ['#203532', '#44635d']);
}

/** 网格里的 2.5D 金属搪瓷微浮雕徽章（不同稀有度外框与材质一眼区分）。 */
function make25DEmblem(entry, dark) {
  const wrap = el('div', 'emblem-25d');
  const isSil = entry.displayStage === 1;
  const isTrim = entry.displayStage === 3;
  const uid = nextUid('g');

  if (!isSil) {
    const sh = el('div', 'e25-shadow');
    const shF = buildTierFrame(entry.tier, isTrim, false, `${uid}s`, '#000000', true);
    const shG = buildGlyphLayers(entry.id, false, `${uid}s`, '#000000');
    setSvgFromTrusted(sh, svgDoc(shF.frame + shG.back + shG.main));
    wrap.appendChild(sh);

    const [wDark] = wallRamp(entry.tier, isTrim, dark);
    const wl = el('div', 'e25-wall');
    const wF = buildTierFrame(entry.tier, isTrim, false, `${uid}w`, wDark, true);
    setSvgFromTrusted(wl, svgDoc(wF.frame));
    wrap.appendChild(wl);
  }

  const defs = buildMetalDefs(uid, entry.tier, dark, isSil, isTrim);
  const f = buildTierFrame(entry.tier, isTrim, isSil, uid);
  const g = buildGlyphLayers(entry.id, isSil, uid);
  const combined = f.enamel + f.frame + f.ornament + g.back + g.main + (isSil ? '' : g.front);
  const div = document.createElement('div');
  setSvgFromTrusted(div, svgDoc(combined, defs));
  wrap.appendChild(div.firstChild);
  return wrap;
}

/** 详情展牌里的真多层无缝 3D 浮雕纹章（12 层渐暗挤出侧壁 + 玻璃穹顶 + EX 棱镜色散）。 */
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
  const defs = buildMetalDefs(uid, tier, dark, isSil, isTrim);
  const f = buildTierFrame(tier, isTrim, isSil, uid);
  const g = buildGlyphLayers(entry.id, isSil, uid);
  const cCol = isSil ? (dark ? '#5a6663' : '#85918e') : (tier === 'EX' ? '#8b5cf6' : tier === 'SSR' ? '#e8b33c' : tier === 'SR' ? '#4a88f0' : '#6f9690');
  const [fw0, fw1] = wallRamp(tier, isTrim, dark);
  const [gw0, gw1] = glyphWallRamp(tier, isTrim, dark);

  // 单一共享 defs SVG，彻底避免同页重复 gradient id
  const defsWrap = document.createElement('div');
  defsWrap.className = 'emb-defs-holder';
  setSvgFromTrusted(defsWrap, `<svg width="0" height="0" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">${defs}</svg>`);
  stage.appendChild(defsWrap.firstChild);

  // 1) 深凹精密表盘内腔（translateZ(-10px)）
  const chamber = el('div', 'emb-layer emb-chamber');
  let ticks = '';
  if (!isSil) {
    for (let k = 0; k < 24; k++) {
      const a = (k * Math.PI) / 12;
      const r1 = k % 6 === 0 ? 37 : 41;
      ticks += `<line x1="${(50 + Math.cos(a) * r1).toFixed(1)}" y1="${(50 + Math.sin(a) * r1).toFixed(1)}" x2="${(50 + Math.cos(a) * 44).toFixed(1)}" y2="${(50 + Math.sin(a) * 44).toFixed(1)}" stroke="${cCol}" stroke-opacity="${k % 6 === 0 ? 0.36 : 0.16}" stroke-width="${k % 6 === 0 ? 1.5 : 1}"/>`;
    }
  }
  const chDefs = `<defs><radialGradient id="ch_${uid}"><stop offset="0%" stop-color="${cCol}" stop-opacity="${isSil ? 0.08 : 0.24}"/><stop offset="100%" stop-color="${cCol}" stop-opacity="0"/></radialGradient></defs>`;
  setSvgFromTrusted(chamber, svgDoc(`<circle cx="50" cy="50" r="48" fill="url(#ch_${uid})"/>${ticks}`, chDefs));
  stage.appendChild(chamber);

  // 2) SR / SSR / EX 专属缓缓旋转的放射日冕 / 星轨底纹
  if (!isSil && tier !== 'R') {
    const burst = el('div', 'emb-layer emb-sunburst');
    const rayCount = tier === 'EX' ? 12 : tier === 'SSR' ? 16 : 12;
    let rays = '';
    for (let i = 0; i < rayCount; i++) {
      const a = (i * 2 * Math.PI) / rayCount;
      const x2 = (50 + Math.cos(a) * 49).toFixed(1);
      const y2 = (50 + Math.sin(a) * 49).toFixed(1);
      rays += `<line x1="50" y1="50" x2="${x2}" y2="${y2}" stroke="${cCol}" stroke-opacity="${tier === 'SSR' ? 0.30 : 0.22}" stroke-width="${tier === 'SSR' ? 2.6 : 1.2}"/>`;
    }
    setSvgFromTrusted(burst, svgDoc(rays));
    stage.appendChild(burst);
  }

  // 3) 接地柔化投影（随倾角反向漂移）
  const shF = buildTierFrame(tier, isTrim, isSil, `${uid}sh`, '#000000', true);
  const shG = buildGlyphLayers(entry.id, isSil, `${uid}sh`, '#000000');
  const shDiv = el('div', 'emb-layer emb-shadow');
  setSvgFromTrusted(shDiv, svgDoc(shF.frame + shF.ornament + shG.back + shG.main));
  stage.appendChild(shDiv);

  // 4) 搪瓷内底盘（translateZ(6px)）
  if (!isSil && f.enamel) {
    const eDiv = el('div', 'emb-layer emb-enamel');
    setSvgFromTrusted(eDiv, svgDoc(f.enamel));
    stage.appendChild(eDiv);
  }

  // 5) 专属外框金属无缝渐暗挤出侧壁（2px 紧密步进 + 深浅金属明暗过渡）
  const frameDepths = tier === 'EX' ? [8, 10, 12, 14, 16, 18] : tier === 'SSR' ? [8, 10, 12, 14, 16, 18] : tier === 'SR' ? [10, 12.5, 15, 17.5] : [12, 14.5, 17];
  frameDepths.forEach((z, idx) => {
    const t = frameDepths.length > 1 ? idx / (frameDepths.length - 1) : 1;
    const col = lerpHex(fw0, fw1, t);
    const wf = buildTierFrame(tier, isTrim, isSil, `${uid}fw${idx}`, col, true);
    const d = el('div', 'emb-layer emb-frame-wall');
    d.style.transform = `translateZ(${z}px)`;
    setSvgFromTrusted(d, svgDoc(wf.frame));
    stage.appendChild(d);
  });

  // 6) 专属外框金属顶面与刻饰层
  const fDiv = el('div', 'emb-layer emb-frame');
  setSvgFromTrusted(fDiv, svgDoc(f.frame));
  stage.appendChild(fDiv);

  if (!isSil && f.ornament) {
    const oDiv = el('div', 'emb-layer emb-ornament');
    setSvgFromTrusted(oDiv, svgDoc(f.ornament));
    stage.appendChild(oDiv);
  }

  // 7) EX 专属光棱色散重影（青/品红光学分离）
  if (!isSil && tier === 'EX') {
    const pc = el('div', 'emb-layer emb-prism-c');
    const gc = buildGlyphLayers(entry.id, false, `${uid}pc`, dark ? '#5eead4' : '#22d3ee');
    setSvgFromTrusted(pc, svgDoc(gc.back + gc.main));
    stage.appendChild(pc);

    const pm = el('div', 'emb-layer emb-prism-m');
    const gm = buildGlyphLayers(entry.id, false, `${uid}pm`, dark ? '#f472b6' : '#e879f9');
    setSvgFromTrusted(pm, svgDoc(gm.back + gm.main));
    stage.appendChild(pm);
  }

  // 8) 主体纹章紧密渐暗挤出金属侧壁（6 层 2px 步进，无台阶感）
  const glyphDepths = [28, 30, 32, 34, 36, 38];
  glyphDepths.forEach((z, idx) => {
    const t = idx / (glyphDepths.length - 1);
    const col = lerpHex(gw0, gw1, t);
    const wg = buildGlyphLayers(entry.id, isSil, `${uid}gw${idx}`, col);
    const d = el('div', 'emb-layer emb-glyph-wall');
    d.style.transform = `translateZ(${z}px)`;
    setSvgFromTrusted(d, svgDoc(wg.back + wg.main));
    stage.appendChild(d);
  });

  // 9) 主体纹章多段金属渐变顶面 + 顶缘高光倒角
  const gDiv = el('div', 'emb-layer emb-glyph-main');
  setSvgFromTrusted(gDiv, svgDoc(g.back + g.main));
  stage.appendChild(gDiv);

  if (!isSil) {
    const bv = el('div', 'emb-layer emb-glyph-bevel');
    const bg = buildGlyphLayers(entry.id, false, `${uid}bv`, '#ffffff');
    setSvgFromTrusted(bv, svgDoc(bg.main));
    stage.appendChild(bv);
  }

  // 10) 最前景悬浮宝石星核/内瞳 + 投影
  if (!isSil && g.front) {
    const fs = el('div', 'emb-layer emb-front-shadow');
    setSvgFromTrusted(fs, svgDoc(shG.front));
    stage.appendChild(fs);

    const fg = el('div', 'emb-layer emb-front');
    setSvgFromTrusted(fg, svgDoc(g.front));
    stage.appendChild(fg);
  }

  // 11) SR / SSR / EX 按几何框型裁剪的曲率玻璃穹顶反光
  if (!isSil && tier !== 'R') {
    const dome = el('div', 'emb-layer emb-glass-dome');
    dome.dataset.tier = tier;
    stage.appendChild(dome);
  }

  // 12) SSR 金粉微尘 / EX 全息棱晶碎屑（悬浮于最前 translateZ(68px)）
  if (!isSil && (isTrim || tier === 'SSR' || tier === 'EX')) {
    const mDiv = el('div', 'emb-layer emb-motes');
    const p1 = tier === 'EX' ? (dark ? '#7ce8e0' : '#7c3aed') : (dark ? '#fff3bf' : '#d99616');
    const p2 = tier === 'EX' ? (dark ? '#f9a8d4' : '#0d9488') : (dark ? '#ffd43b' : '#b87609');
    const motes =
      `<path d="M10,16 Q10,20 14,20 Q10,20 10,24 Q10,20 6,20 Q10,20 10,16Z" fill="${p1}" opacity="0.92"/>`
      + `<path d="M88,16 Q88,19.5 91.5,19.5 Q88,19.5 88,23 Q88,19.5 84.5,19.5 Q88,19.5 88,16Z" fill="${p2}" opacity="0.9"/>`
      + `<circle cx="88" cy="79" r="2" fill="${p1}" opacity="0.82"/>`
      + `<circle cx="13" cy="78" r="1.7" fill="${p2}" opacity="0.78"/>`
      + (tier === 'EX' ? `<polygon points="82,48 86,51 82,54 78,51" fill="${dark ? '#7ce8e0' : '#0ea5a4'}" opacity="0.88"/>` : '');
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
      if (entry.displayStage === 3 || (entry.displayStage === 2 && (entry.tier === 'SR' || entry.tier === 'SSR' || entry.tier === 'EX'))) {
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
      bottom.appendChild(el('span', 'tile-name', entry.displayStage === 0 && entry.hidden ? '未现' : entry.name));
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
  dom.slab.style.setProperty('--rx', `${rx.toFixed(2)}deg`);
  dom.slab.style.setProperty('--ry', `${ry.toFixed(2)}deg`);
  dom.slab.style.setProperty('--sx', `${(50 + ry * 2.2).toFixed(1)}%`);
  dom.slab.style.setProperty('--sy', `${(50 - rx * 2.2).toFixed(1)}%`);
  dom.slab.style.setProperty('--holo-ang', `${(125 + ry * 2.4 - rx * 1.6).toFixed(1)}deg`);
  dom.slab.style.setProperty('--shx', `${(-ry * 0.65 + 2).toFixed(2)}px`);
  dom.slab.style.setProperty('--shy', `${(rx * 0.55 + 9).toFixed(2)}px`);
  dom.slab.style.setProperty('--prx', `${(-ry * 0.22).toFixed(2)}px`);
  dom.slab.style.setProperty('--pry', `${(rx * 0.16).toFixed(2)}px`);
}

function resetTilt(withSpring = true) {
  state.drag.rx = 0;
  state.drag.ry = 0;
  dom.slab.classList.toggle('is-springing', withSpring);
  dom.slab.style.setProperty('--rscale', '1');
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
  state.drag.ry = Math.max(-24, Math.min(24, state.drag.ry + dx * 0.15));
  state.drag.rx = Math.max(-20, Math.min(20, state.drag.rx - dy * 0.15));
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
