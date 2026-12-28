// 24 枚图鉴纹章 + 极简雕币材质系统（Quiet Instrument · 纸墨仪器）
// 参考 Apple Fitness 雕币光影、Nomos 腕表细圈与印刷工艺（盲压 / 雾银 / 香槟金箔 / 黑曜釉面）。
// 零外突耳钉、零尖角星冠、零虹彩描边；全部稀有度仅凭材质质感、同心细线与光影层次区分。

function spark4(cx, cy, r, fill, extra = '') {
  const x = Number(cx);
  const y = Number(cy);
  const rv = Number(r);
  const f = (n) => n.toFixed(2);
  const d = `M${f(x)},${f(y - rv)} Q${f(x)},${f(y)} ${f(x + rv)},${f(y)} Q${f(x)},${f(y)} ${f(x)},${f(y + rv)} Q${f(x)},${f(y)} ${f(x - rv)},${f(y)} Q${f(x)},${f(y)} ${f(x)},${f(y - rv)} Z`;
  return `<path d="${d}" fill="${fill}"${extra}/>`;
}

function regularPoly(cx, cy, r, sides, rotDeg = 0) {
  const pts = [];
  for (let i = 0; i < sides; i++) {
    const a = ((rotDeg + (i * 360) / sides) * Math.PI) / 180;
    pts.push(`${(cx + Math.cos(a) * r).toFixed(2)},${(cy + Math.sin(a) * r).toFixed(2)}`);
  }
  return pts.join(' ');
}

/**
 * 为每个 SVG 实例生成唯一 gradient defs。
 * 注意：m_ / s_ / f_ 必须使用 gradientUnits="userSpaceOnUse"，否则纯水平或纯垂直 <line>
 * 因 objectBoundingBox 面积为 0 而在 SVG 中彻底隐身。
 */
export function buildCoinDefs(uid, tier, dark, isSil, isTrim) {
  if (isSil) {
    const a = dark ? '#4b4944' : '#b2ada4';
    const b = dark ? '#34322e' : '#c9c4bb';
    return `<defs>
      <linearGradient id="m_${uid}" gradientUnits="userSpaceOnUse" x1="15" y1="12" x2="85" y2="88">
        <stop offset="0%" stop-color="${b}"/><stop offset="100%" stop-color="${a}"/>
      </linearGradient>
      <linearGradient id="s_${uid}" gradientUnits="userSpaceOnUse" x1="15" y1="88" x2="85" y2="12">
        <stop offset="0%" stop-color="${a}"/><stop offset="100%" stop-color="${b}"/>
      </linearGradient>
      <linearGradient id="f_${uid}" gradientUnits="userSpaceOnUse" x1="10" y1="10" x2="90" y2="90">
        <stop offset="0%" stop-color="${b}"/><stop offset="100%" stop-color="${a}"/>
      </linearGradient>
      <radialGradient id="g_${uid}" cx="35%" cy="30%" r="70%">
        <stop offset="0%" stop-color="${b}"/><stop offset="100%" stop-color="${a}"/>
      </radialGradient>
      <radialGradient id="coin_${uid}" cx="38%" cy="28%" r="72%">
        <stop offset="0%" stop-color="${dark ? '#21201d' : '#f1eee8'}"/><stop offset="100%" stop-color="${dark ? '#171614' : '#e6e2da'}"/>
      </radialGradient>
    </defs>`;
  }

  let mainStops;
  let subStops;
  let rimStops;
  let gemStops;
  let coinStops;

  if (tier === 'R') {
    // R：素纸盲压 / 哑光陶瓷（零炫光，静谧克制）
    coinStops = dark
      ? `<stop offset="0%" stop-color="#2a2925"/><stop offset="68%" stop-color="#1e1d1a"/><stop offset="100%" stop-color="#161513"/>`
      : `<stop offset="0%" stop-color="#f0ede7"/><stop offset="65%" stop-color="#e7e3db"/><stop offset="100%" stop-color="#dcd7cd"/>`;
    mainStops = dark
      ? `<stop offset="0%" stop-color="#c9c5bc"/><stop offset="52%" stop-color="#9b978e"/><stop offset="100%" stop-color="#6c6860"/>`
      : `<stop offset="0%" stop-color="#58544e"/><stop offset="55%" stop-color="#3a3733"/><stop offset="100%" stop-color="#23211e"/>`;
    subStops = dark
      ? `<stop offset="0%" stop-color="#9d9990"/><stop offset="100%" stop-color="#5f5b54"/>`
      : `<stop offset="0%" stop-color="#847f77"/><stop offset="100%" stop-color="#56524c"/>`;
    rimStops = isTrim
      ? (dark
        ? `<stop offset="0%" stop-color="#e9d39c"/><stop offset="50%" stop-color="#c7a968"/><stop offset="100%" stop-color="#876d38"/>`
        : `<stop offset="0%" stop-color="#ccb074"/><stop offset="52%" stop-color="#9e8042"/><stop offset="100%" stop-color="#765c29"/>`)
      : (dark
        ? `<stop offset="0%" stop-color="#3d3b36"/><stop offset="100%" stop-color="#21201d"/>`
        : `<stop offset="0%" stop-color="#d8d3c9"/><stop offset="100%" stop-color="#c1bbb0"/>`);
    gemStops = isTrim
      ? `<stop offset="0%" stop-color="#f7ecd0"/><stop offset="55%" stop-color="#c4a562"/><stop offset="100%" stop-color="#886d34"/>`
      : (dark
        ? `<stop offset="0%" stop-color="#dad6cd"/><stop offset="100%" stop-color="#858077"/>`
        : `<stop offset="0%" stop-color="#6b675f"/><stop offset="100%" stop-color="#302e2a"/>`);
  } else if (tier === 'SR') {
    // SR：阳极拉丝雾银 / 冷石板蓝灰（Apple Watch 铝银/雾蓝质感）
    coinStops = dark
      ? `<stop offset="0%" stop-color="#3d4650"/><stop offset="58%" stop-color="#242b33"/><stop offset="100%" stop-color="#181c22"/>`
      : `<stop offset="0%" stop-color="#f2f5f7"/><stop offset="58%" stop-color="#dfe6ec"/><stop offset="100%" stop-color="#c9d3dc"/>`;
    mainStops = dark
      ? `<stop offset="0%" stop-color="#f1f5f9"/><stop offset="35%" stop-color="#c8d5e2"/><stop offset="72%" stop-color="#899eb4"/><stop offset="100%" stop-color="#62788f"/>`
      : `<stop offset="0%" stop-color="#4e6882"/><stop offset="38%" stop-color="#324a62"/><stop offset="78%" stop-color="#1f3142"/><stop offset="100%" stop-color="#142230"/>`;
    subStops = dark
      ? `<stop offset="0%" stop-color="#cedae6"/><stop offset="100%" stop-color="#768ba2"/>`
      : `<stop offset="0%" stop-color="#7c96b0"/><stop offset="100%" stop-color="#49627b"/>`;
    rimStops = isTrim
      ? (dark
        ? `<stop offset="0%" stop-color="#f3e7ca"/><stop offset="40%" stop-color="#cfd5db"/><stop offset="75%" stop-color="#cbb074"/><stop offset="100%" stop-color="#7d683b"/>`
        : `<stop offset="0%" stop-color="#e3eaf0"/><stop offset="44%" stop-color="#9fb0c0"/><stop offset="78%" stop-color="#a88b4e"/><stop offset="100%" stop-color="#6c7d8e"/>`)
      : (dark
        ? `<stop offset="0%" stop-color="#c7d3de"/><stop offset="48%" stop-color="#6b7e91"/><stop offset="100%" stop-color="#2f3a46"/>`
        : `<stop offset="0%" stop-color="#ffffff"/><stop offset="48%" stop-color="#b4c2ce"/><stop offset="100%" stop-color="#7e91a3"/>`);
    gemStops = dark
      ? `<stop offset="0%" stop-color="#ffffff"/><stop offset="48%" stop-color="#b8d0e8"/><stop offset="100%" stop-color="#5a7694"/>`
      : `<stop offset="0%" stop-color="#8eb0d1"/><stop offset="55%" stop-color="#395775"/><stop offset="100%" stop-color="#1b2d40"/>`;
  } else if (tier === 'SSR') {
    // SSR：哑光香槟金箔 / Nomos 腕表双细圈（低饱和温润古金，绝非刺眼亮黄）
    coinStops = dark
      ? `<stop offset="0%" stop-color="#473a22"/><stop offset="54%" stop-color="#282012"/><stop offset="100%" stop-color="#18130a"/>`
      : `<stop offset="0%" stop-color="#f9f2e3"/><stop offset="58%" stop-color="#ece0c4"/><stop offset="100%" stop-color="#dac8a0"/>`;
    mainStops = dark
      ? `<stop offset="0%" stop-color="#fbf1d6"/><stop offset="30%" stop-color="#e3c98d"/><stop offset="68%" stop-color="#b99754"/><stop offset="100%" stop-color="#e8d09a"/>`
      : `<stop offset="0%" stop-color="#9e7f3e"/><stop offset="36%" stop-color="#7a5f27"/><stop offset="76%" stop-color="#544018"/><stop offset="100%" stop-color="#3c2d0f"/>`;
    subStops = dark
      ? `<stop offset="0%" stop-color="#f2dfb3"/><stop offset="100%" stop-color="#9b7c3e"/>`
      : `<stop offset="0%" stop-color="#bda062"/><stop offset="100%" stop-color="#7a602a"/>`;
    rimStops = dark
      ? `<stop offset="0%" stop-color="#fff4d8"/><stop offset="34%" stop-color="#d7bc7e"/><stop offset="70%" stop-color="#8f7239"/><stop offset="100%" stop-color="#ebd4a2"/>`
      : `<stop offset="0%" stop-color="#e2cc98"/><stop offset="38%" stop-color="#b39352"/><stop offset="74%" stop-color="#7c622c"/><stop offset="100%" stop-color="#c9ad70"/>`;
    gemStops = dark
      ? `<stop offset="0%" stop-color="#fff9eb"/><stop offset="46%" stop-color="#e5ca8c"/><stop offset="100%" stop-color="#8c6d31"/>`
      : `<stop offset="0%" stop-color="#e8d39f"/><stop offset="50%" stop-color="#9c7b38"/><stop offset="100%" stop-color="#564116"/>`;
  } else {
    // EX：釉面黑曜与珍珠母（唯一深邃玻璃质感圆盘，零霓虹彩框）
    coinStops = dark
      ? `<stop offset="0%" stop-color="#34363d"/><stop offset="48%" stop-color="#1b1c20"/><stop offset="86%" stop-color="#0f0f12"/><stop offset="100%" stop-color="#09090b"/>`
      : `<stop offset="0%" stop-color="#3c3d42"/><stop offset="48%" stop-color="#202124"/><stop offset="86%" stop-color="#121214"/><stop offset="100%" stop-color="#0b0b0c"/>`;
    mainStops = `<stop offset="0%" stop-color="#ffffff"/><stop offset="28%" stop-color="#e4e6ec"/><stop offset="58%" stop-color="#d5dce0"/><stop offset="82%" stop-color="#ebe4ec"/><stop offset="100%" stop-color="#b9bec9"/>`;
    subStops = `<stop offset="0%" stop-color="#d4d8e0"/><stop offset="52%" stop-color="#9ea6b2"/><stop offset="100%" stop-color="#7a8290"/>`;
    rimStops = isTrim
      ? `<stop offset="0%" stop-color="#f7f2e6"/><stop offset="32%" stop-color="#cfd3da"/><stop offset="68%" stop-color="#c9b382"/><stop offset="100%" stop-color="#696c75"/>`
      : `<stop offset="0%" stop-color="#b8bcc6"/><stop offset="46%" stop-color="#5e616a"/><stop offset="100%" stop-color="#2f3138"/>`;
    gemStops = `<stop offset="0%" stop-color="#ffffff"/><stop offset="44%" stop-color="#e7e3ef"/><stop offset="100%" stop-color="#7b808c"/>`;
  }

  return `<defs>
    <linearGradient id="m_${uid}" gradientUnits="userSpaceOnUse" x1="16" y1="10" x2="84" y2="90">${mainStops}</linearGradient>
    <linearGradient id="s_${uid}" gradientUnits="userSpaceOnUse" x1="14" y1="88" x2="86" y2="12">${subStops}</linearGradient>
    <linearGradient id="f_${uid}" gradientUnits="userSpaceOnUse" x1="8" y1="8" x2="92" y2="92">${rimStops}</linearGradient>
    <radialGradient id="g_${uid}" cx="35%" cy="30%" r="70%">${gemStops}</radialGradient>
    <radialGradient id="coin_${uid}" cx="34%" cy="26%" r="74%">${coinStops}</radialGradient>
  </defs>`;
}

/**
 * 构建极简纯圆雕币底座：
 * - R：哑光压印圆盘（镀层仅加一条极细香槟金内圈）
 * - SR：单圈纤细倒角铝银边
 * - SSR：Nomos 式同心双细圈香槟金表盘
 * - EX：无彩框黑曜釉面圆盘 + 顶部曲率玻璃柔光弧
 */
export function buildCoinBase(tier, isTrim, isSil, uid, overrideCol = null) {
  const fStroke = overrideCol || `url(#f_${uid})`;
  const cFill = overrideCol || `url(#coin_${uid})`;

  if (isSil) {
    return {
      disc: `<circle cx="50" cy="50" r="40" fill="${cFill}"/>`,
      rim: `<circle cx="50" cy="50" r="40" fill="none" stroke="${fStroke}" stroke-opacity="0.32" stroke-width="0.9" stroke-dasharray="2.5 3.5"/>`,
      bezel: '',
    };
  }

  const disc = `<circle cx="50" cy="50" r="41" fill="${cFill}"/>`;
  if (overrideCol) {
    return {
      disc,
      rim: `<circle cx="50" cy="50" r="41" fill="${overrideCol}"/>`,
      bezel: '',
    };
  }

  if (tier === 'R') {
    const rim = isTrim
      ? `<circle cx="50" cy="50" r="40.6" fill="none" stroke="${fStroke}" stroke-width="1.35"/>`
      : `<circle cx="50" cy="50" r="40.8" fill="none" stroke="${fStroke}" stroke-width="0.75"/>`;
    const bezel = isTrim
      ? `<circle cx="50" cy="50" r="36.8" fill="none" stroke="${fStroke}" stroke-opacity="0.38" stroke-width="0.65"/>`
      : '';
    return { disc, rim, bezel };
  }

  if (tier === 'SR') {
    const rim = `<circle cx="50" cy="50" r="40.6" fill="none" stroke="${fStroke}" stroke-width="${isTrim ? '1.8' : '1.35'}"/>`;
    const bezel = `<circle cx="50" cy="50" r="36.5" fill="none" stroke="${fStroke}" stroke-opacity="0.42" stroke-width="0.65"/>`
      + `<path d="M22,38 A30,30 0 0 1 56,19" fill="none" stroke="#ffffff" stroke-opacity="0.32" stroke-width="1.1" stroke-linecap="round"/>`;
    return { disc, rim, bezel };
  }

  if (tier === 'SSR') {
    const rim = `<circle cx="50" cy="50" r="40.6" fill="none" stroke="${fStroke}" stroke-width="${isTrim ? '2.0' : '1.5'}"/>`;
    // Nomos 腕表风格：干净同心双细圈 + 4 个极克制的 0.9px 微刻度点
    let bezel = `<circle cx="50" cy="50" r="35.8" fill="none" stroke="${fStroke}" stroke-opacity="0.72" stroke-width="0.85"/>`
      + `<circle cx="50" cy="50" r="33.2" fill="none" stroke="${fStroke}" stroke-opacity="0.28" stroke-width="0.55"/>`
      + `<path d="M21,39 A31,31 0 0 1 58,19" fill="none" stroke="#fff9e8" stroke-opacity="0.32" stroke-width="1.1" stroke-linecap="round"/>`;
    for (let k = 0; k < 4; k++) {
      const a = (k * Math.PI) / 2;
      const cx = (50 + Math.cos(a) * 38.2).toFixed(2);
      const cy = (50 + Math.sin(a) * 38.2).toFixed(2);
      bezel += `<circle cx="${cx}" cy="${cy}" r="0.95" fill="${fStroke}" opacity="0.82"/>`;
    }
    return { disc, rim, bezel };
  }

  // EX：黑曜釉面圆盘，克制玻璃弧光，无彩框
  const rim = `<circle cx="50" cy="50" r="40.6" fill="none" stroke="${fStroke}" stroke-width="${isTrim ? '1.6' : '1.05'}"/>`;
  const bezel = `<circle cx="50" cy="50" r="36.2" fill="none" stroke="#ffffff" stroke-opacity="0.16" stroke-width="0.65"/>`
    + `<path d="M19,43 A32,32 0 0 1 59,17" fill="none" stroke="#ffffff" stroke-opacity="0.34" stroke-width="1.4" stroke-linecap="round"/>`
    + `<path d="M77,64 A32,32 0 0 1 46,81" fill="none" stroke="#ffffff" stroke-opacity="0.11" stroke-width="0.9" stroke-linecap="round"/>`;
  return { disc, rim, bezel };
}

/** 24 枚核心几何图案（完整保留原有识别形状，精修至雕币和谐比例）。 */
export function buildGlyphLayers(id, isSil, uid, overrideCol = null) {
  const main = overrideCol || `url(#m_${uid})`;
  const sub = overrideCol || `url(#s_${uid})`;
  const gem = overrideCol || `url(#g_${uid})`;

  let back = '';
  let hero = '';
  let front = '';

  switch (id) {
    case 'dawn':
      hero = `<line x1="25" y1="60" x2="75" y2="60" stroke="${main}" stroke-width="4.2" stroke-linecap="round"/>`
        + `<path d="M33,60 A17,17 0 0 1 67,60 Z" fill="${main}"/>`;
      if (!isSil) {
        front = `<line x1="50" y1="27" x2="50" y2="35" stroke="${gem}" stroke-width="3.2" stroke-linecap="round"/>`
          + `<line x1="33" y1="36" x2="38.5" y2="42" stroke="${sub}" stroke-width="3" stroke-linecap="round"/>`
          + `<line x1="67" y1="36" x2="61.5" y2="42" stroke="${sub}" stroke-width="3" stroke-linecap="round"/>`;
      }
      break;
    case 'noon':
      for (let k = 0; k < 8; k++) {
        if (isSil && k % 2 !== 0) continue;
        const a = (k * Math.PI) / 4;
        const outer = k % 2 === 0 ? 27.5 : 22;
        const x1 = (50 + Math.cos(a) * 16).toFixed(2);
        const y1 = (50 + Math.sin(a) * 16).toFixed(2);
        const x2 = (50 + Math.cos(a) * outer).toFixed(2);
        const y2 = (50 + Math.sin(a) * outer).toFixed(2);
        back += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${k % 2 === 0 ? main : sub}" stroke-width="3.2" stroke-linecap="round"/>`;
      }
      hero = `<circle cx="50" cy="50" r="10.8" fill="${main}"/>`;
      if (!isSil) front = `<circle cx="50" cy="50" r="4" fill="${gem}"/>`;
      break;
    case 'dusk':
      if (!isSil) {
        back += `<line x1="30" y1="62.5" x2="70" y2="62.5" stroke="${sub}" stroke-width="2.8" stroke-linecap="round"/>`
          + `<line x1="39" y1="70.5" x2="61" y2="70.5" stroke="${sub}" stroke-width="2.4" stroke-linecap="round"/>`;
      }
      hero = `<path d="M31,51 A19,19 0 0 0 69,51 Z" fill="${main}"/>`
        + `<line x1="25" y1="51" x2="75" y2="51" stroke="${main}" stroke-width="4.2" stroke-linecap="round"/>`;
      break;
    case 'late_night':
      hero = `<path d="M58.5,24.5 C34,26.5 23.5,51.5 35,67.5 C46.5,80.5 69.5,78 75,61 C53.5,65.5 40.5,52 44,38 C46.5,30 51.5,26.5 58.5,24.5 Z" fill="${main}"/>`;
      if (!isSil) front = spark4(65, 37, 7.6, gem);
      break;
    case 'before_dawn':
      back += `<circle cx="50" cy="50" r="22.5" fill="none" stroke="${main}" stroke-width="3.4"/>`;
      hero = spark4(50, 49, 13, main);
      if (!isSil) {
        front = spark4(50, 49, 5.4, gem)
          + `<circle cx="35" cy="36.5" r="2.4" fill="${gem}"/>`
          + `<circle cx="65" cy="63.5" r="2" fill="${sub}"/>`;
      }
      break;
    case 'cross_midnight':
      back += `<circle cx="41.5" cy="50" r="14.5" fill="none" stroke="${main}" stroke-width="4.6"/>`;
      hero = `<circle cx="58.5" cy="50" r="14.5" fill="none" stroke="${sub}" stroke-width="4.6"/>`;
      if (!isSil) front = spark4(50, 50, 10.2, gem);
      break;
    case 'ignite':
      hero = `<path d="M50,24 L73,67 L50,55.5 L27,67 Z" fill="${main}"/>`;
      if (!isSil) front = spark4(50, 45.5, 4.4, gem);
      break;
    case 'focus':
      if (!isSil) {
        back += `<line x1="50" y1="23" x2="50" y2="33" stroke="${sub}" stroke-width="3.2" stroke-linecap="round"/>`
          + `<line x1="50" y1="67" x2="50" y2="77" stroke="${sub}" stroke-width="3.2" stroke-linecap="round"/>`
          + `<line x1="23" y1="50" x2="33" y2="50" stroke="${sub}" stroke-width="3.2" stroke-linecap="round"/>`
          + `<line x1="67" y1="50" x2="77" y2="50" stroke="${sub}" stroke-width="3.2" stroke-linecap="round"/>`;
      }
      hero = `<circle cx="50" cy="50" r="19.5" fill="none" stroke="${main}" stroke-width="4.2"/>`;
      front = `<circle cx="50" cy="50" r="6" fill="${gem}"/>`;
      break;
    case 'immersion':
      back += `<path d="M71.5,62.5 A25,25 0 0 1 28.5,62.5" fill="none" stroke="${main}" stroke-width="4.2" stroke-linecap="round"/>`
        + `<path d="M28.5,37.5 A25,25 0 0 1 71.5,37.5" fill="none" stroke="${main}" stroke-width="4.2" stroke-linecap="round"/>`;
      hero = `<circle cx="50" cy="50" r="14.5" fill="none" stroke="${sub}" stroke-width="4"/>`;
      front = `<circle cx="50" cy="50" r="6" fill="${gem}"/>`;
      break;
    case 'deep_flow':
      hero = `<path d="M50,50 C33,28.5 19.5,38.5 23,53.5 C26.5,68 41,63 50,50 C59,37 73.5,32 77,46.5 C80.5,61.5 67,71.5 50,50 Z" fill="none" stroke="${main}" stroke-width="4.8" stroke-linecap="round" stroke-linejoin="round"/>`;
      if (!isSil) {
        front = `<circle cx="34" cy="50" r="4" fill="${sub}"/>`
          + `<circle cx="66" cy="50" r="4" fill="${gem}"/>`;
      }
      break;
    case 'tide':
      back += `<path d="M25,37.5 C37.5,28.5 45.5,46.5 57.5,37.5 C65.5,31.5 71.5,42 75,37.5" fill="none" stroke="${sub}" stroke-width="3.6" stroke-linecap="round"/>`
        + `<path d="M25,62.5 C37.5,53.5 45.5,71.5 57.5,62.5 C65.5,56.5 71.5,67 75,62.5" fill="none" stroke="${sub}" stroke-width="3.6" stroke-linecap="round"/>`;
      hero = `<path d="M25,50 C37.5,41 45.5,59 57.5,50 C65.5,44 71.5,54.5 75,50" fill="none" stroke="${main}" stroke-width="4.4" stroke-linecap="round"/>`;
      break;
    case 'polar_day':
      for (let k = 0; k < 12; k++) {
        const a = (k * Math.PI) / 6;
        const inner = k % 2 === 0 ? 15.5 : 17.5;
        const outer = k % 2 === 0 ? 29.5 : 24.5;
        const x1 = (50 + Math.cos(a) * inner).toFixed(2);
        const y1 = (50 + Math.sin(a) * inner).toFixed(2);
        const x2 = (50 + Math.cos(a) * outer).toFixed(2);
        const y2 = (50 + Math.sin(a) * outer).toFixed(2);
        back += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${k % 2 === 0 ? main : sub}" stroke-width="3.1" stroke-linecap="round"/>`;
      }
      hero = `<circle cx="50" cy="50" r="11.5" fill="${main}"/>`;
      if (!isSil) front = spark4(50, 50, 7, gem);
      break;
    case 'tagged':
      hero = `<path d="M30,27 L70,27 L70,72 L50,58.5 L30,72 Z" fill="${overrideCol ? main : 'none'}" fill-opacity="${overrideCol ? 1 : 0}" stroke="${main}" stroke-width="4.4" stroke-linejoin="round"/>`;
      if (!isSil) front = `<circle cx="50" cy="41.5" r="4" fill="${gem}"/>`;
      break;
    case 'spectrum': {
      const hs = [24, 44, 58, 38, 28];
      hs.forEach((hPct, i) => {
        const x = 29 + i * 10.5;
        const hh = hPct * 0.74;
        const line = `<line x1="${x}" y1="${(50 - hh / 2).toFixed(1)}" x2="${x}" y2="${(50 + hh / 2).toFixed(1)}" stroke="${i === 2 ? main : (i === 1 || i === 3 ? gem : sub)}" stroke-width="4.6" stroke-linecap="round"/>`;
        if (i === 2) hero += line;
        else if (i === 1 || i === 3) front += line;
        else back += line;
      });
      break;
    }
    case 'vigil':
      hero = `<path d="M50,24.5 L75.5,50 L50,75.5 L24.5,50 Z" fill="none" stroke="${main}" stroke-width="4.3" stroke-linejoin="round"/>`;
      front = `<circle cx="50" cy="50" r="7.2" fill="${isSil ? main : gem}"/>`;
      break;
    case 'candor':
      back += `<circle cx="50" cy="50" r="20.5" fill="none" stroke="${sub}" stroke-opacity="${overrideCol ? 1 : 0.45}" stroke-width="3"/>`;
      hero = `<path d="M50,50 L32,35 A23.5,23.5 0 1 1 58.5,72 Z" fill="${main}"/>`;
      break;
    case 'seal':
      back += `<rect x="28" y="28" width="44" height="44" rx="7" fill="none" stroke="${main}" stroke-width="4"/>`;
      hero = `<path d="M36.5,50.5 L46,60 L64,40" fill="none" stroke="${gem}" stroke-width="4.8" stroke-linecap="round" stroke-linejoin="round"/>`;
      break;
    case 'unbroken':
      back += `<circle cx="32.5" cy="50" r="8.2" fill="none" stroke="${sub}" stroke-width="4"/>`
        + `<circle cx="67.5" cy="50" r="8.2" fill="none" stroke="${sub}" stroke-width="4"/>`;
      hero = `<circle cx="50" cy="50" r="9.6" fill="none" stroke="${main}" stroke-width="4.5"/>`;
      if (!isSil) front = `<line x1="38.5" y1="50" x2="61.5" y2="50" stroke="${gem}" stroke-width="3.6" stroke-linecap="round"/>`;
      break;
    case 'h10':
      hero = `<rect x="34.5" y="25" width="31" height="50" rx="5.5" fill="none" stroke="${main}" stroke-width="4.2"/>`;
      front = `<line x1="42" y1="50" x2="58" y2="50" stroke="${gem}" stroke-width="4.4" stroke-linecap="round"/>`;
      break;
    case 'h30':
      hero = `<rect x="31" y="23" width="38" height="54" rx="5.5" fill="none" stroke="${main}" stroke-width="4.2"/>`;
      front = `<line x1="39" y1="38.5" x2="61" y2="38.5" stroke="${sub}" stroke-width="3.6" stroke-linecap="round"/>`
        + `<line x1="39" y1="50" x2="61" y2="50" stroke="${gem}" stroke-width="3.9" stroke-linecap="round"/>`
        + `<line x1="39" y1="61.5" x2="61" y2="61.5" stroke="${sub}" stroke-width="3.6" stroke-linecap="round"/>`;
      break;
    case 'h100': {
      const hex = regularPoly(50, 50, 23, 6, -30);
      hero = `<polygon points="${hex}" fill="none" stroke="${main}" stroke-width="4.6" stroke-linejoin="round"/>`;
      front = spark4(50, 50, 12, isSil ? main : gem);
      break;
    }
    case 'both_ends':
      back += `<path d="M40.5,73.5 A25.5,25.5 0 0 1 40.5,26.5" fill="none" stroke="${sub}" stroke-width="4.4" stroke-linecap="round"/>`;
      hero = `<path d="M59.5,26.5 A25.5,25.5 0 0 1 59.5,73.5" fill="none" stroke="${main}" stroke-width="4.4" stroke-linecap="round"/>`;
      front = spark4(50, 50, 6.2, gem);
      break;
    case 'weekend_glow':
      hero = `<rect x="32.5" y="32.5" width="35" height="35" rx="5.5" transform="rotate(45 50 50)" fill="none" stroke="${main}" stroke-width="4.4"/>`;
      if (!isSil) {
        front = `<rect x="40" y="40" width="20" height="20" rx="3.5" transform="rotate(45 50 50)" fill="${gem}"/>`;
      }
      break;
    default:
      back += `<circle cx="50" cy="50" r="24" fill="none" stroke="${main}" stroke-width="3.8"/>`;
      if (!isSil) back += `<g transform="rotate(45 50 50)">${spark4(50, 50, 13.5, sub)}</g>`;
      hero = spark4(50, 50, 21.5, main);
      if (!isSil) front = spark4(50, 50, 8.2, gem);
      break;
  }

  return { back, main: hero, front };
}

export function svgDoc(innerMarkup, defs = '') {
  return `<svg viewBox="0 0 100 100" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">${defs}${innerMarkup}</svg>`;
}
