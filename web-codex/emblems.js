// 24 枚图鉴纹章 + 四档完全不同结构的实体材质框体（R / SR / SSR / EX）
// 使用多段金属/搪瓷/全息 SVG 线性与径向渐变，告别扁平单色。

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

function starPoly(cx, cy, rOut, rIn, points, rotDeg = -90) {
  const pts = [];
  for (let i = 0; i < points * 2; i++) {
    const r = i % 2 === 0 ? rOut : rIn;
    const a = ((rotDeg + (i * 180) / points) * Math.PI) / 180;
    pts.push(`${(cx + Math.cos(a) * r).toFixed(2)},${(cy + Math.sin(a) * r).toFixed(2)}`);
  }
  return pts.join(' ');
}

/** 为每个 SVG 实例生成唯一 gradient defs，彻底避免同页 id 冲突。 */
export function buildMetalDefs(uid, tier, dark, isSil, isTrim) {
  if (isSil) {
    const a = dark ? '#6e7b78' : '#7b8784';
    const b = dark ? '#495351' : '#a0aba8';
    return `<defs>
      <linearGradient id="m_${uid}" x1="15%" y1="10%" x2="85%" y2="90%">
        <stop offset="0%" stop-color="${b}"/><stop offset="100%" stop-color="${a}"/>
      </linearGradient>
      <linearGradient id="s_${uid}" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="${a}"/><stop offset="100%" stop-color="${b}"/>
      </linearGradient>
      <linearGradient id="g_${uid}" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="${a}"/><stop offset="100%" stop-color="${b}"/>
      </linearGradient>
      <linearGradient id="f_${uid}" x1="0%" y1="0%" x2="100%" y2="100%">
        <stop offset="0%" stop-color="${a}"/><stop offset="100%" stop-color="${b}"/>
      </linearGradient>
    </defs>`;
  }

  // 四档专属多段真实金属/搪瓷/全息渐变
  let mainStops;
  let subStops;
  let frameStops;
  let gemStops;

  if (tier === 'R') {
    // R：阳极氧化拉丝银青（克制素雅；镀层配暖金边框）
    mainStops = dark
      ? `<stop offset="0%" stop-color="#e9f4f2"/><stop offset="30%" stop-color="#b0d2cd"/><stop offset="65%" stop-color="#6c948f"/><stop offset="100%" stop-color="#3c5a56"/>`
      : `<stop offset="0%" stop-color="#6b9992"/><stop offset="32%" stop-color="#416b64"/><stop offset="72%" stop-color="#264a44"/><stop offset="100%" stop-color="#17322e"/>`;
    subStops = dark
      ? `<stop offset="0%" stop-color="#c6dad7"/><stop offset="55%" stop-color="#799993"/><stop offset="100%" stop-color="#465e5a"/>`
      : `<stop offset="0%" stop-color="#8fb5ae"/><stop offset="60%" stop-color="#567b74"/><stop offset="100%" stop-color="#324d49"/>`;
    frameStops = isTrim
      ? `<stop offset="0%" stop-color="#fff6d6"/><stop offset="26%" stop-color="#ecc76e"/><stop offset="60%" stop-color="#b8841f"/><stop offset="100%" stop-color="#6d4a0e"/>`
      : (dark
        ? `<stop offset="0%" stop-color="#dae6e4"/><stop offset="40%" stop-color="#849b97"/><stop offset="100%" stop-color="#3c4b49"/>`
        : `<stop offset="0%" stop-color="#a2b8b4"/><stop offset="45%" stop-color="#607672"/><stop offset="100%" stop-color="#31413e"/>`);
    gemStops = `<stop offset="0%" stop-color="#ffffff"/><stop offset="45%" stop-color="#f3d689"/><stop offset="100%" stop-color="#a8761c"/>`;
  } else if (tier === 'SR') {
    // SR：深海蓝宝石烤蓝搪瓷底 + 亮银镀铬/玫瑰金浮雕（亮暗模式均高对比珠宝感）
    mainStops = `<stop offset="0%" stop-color="#f7fbff"/><stop offset="24%" stop-color="#c2dcff"/><stop offset="56%" stop-color="#6aa1ff"/><stop offset="86%" stop-color="#3464c9"/><stop offset="100%" stop-color="#a8cbff"/>`;
    subStops = `<stop offset="0%" stop-color="#e3f0ff"/><stop offset="48%" stop-color="#78aaff"/><stop offset="100%" stop-color="#3c67bf"/>`;
    frameStops = isTrim
      ? `<stop offset="0%" stop-color="#fff2de"/><stop offset="24%" stop-color="#f3bc82"/><stop offset="54%" stop-color="#bf7c42"/><stop offset="82%" stop-color="#f8d8af"/><stop offset="100%" stop-color="#77441b"/>`
      : `<stop offset="0%" stop-color="#f2f7ff"/><stop offset="28%" stop-color="#a7cbff"/><stop offset="60%" stop-color="#4575cf"/><stop offset="86%" stop-color="#cfe2ff"/><stop offset="100%" stop-color="#1e3c7a"/>`;
    gemStops = `<stop offset="0%" stop-color="#ffffff"/><stop offset="32%" stop-color="#b2e0ff"/><stop offset="72%" stop-color="#2e72f0"/><stop offset="100%" stop-color="#102c78"/>`;
  } else if (tier === 'SSR') {
    // SSR：深胡桃黑曜搪瓷底 + 24K 鎏金高反差金属浮雕（圣物徽章质感）
    mainStops = `<stop offset="0%" stop-color="#fffbe6"/><stop offset="20%" stop-color="#ffe694"/><stop offset="46%" stop-color="#e8b038"/><stop offset="74%" stop-color="#a96c0b"/><stop offset="92%" stop-color="#ffd978"/><stop offset="100%" stop-color="#fff2c2"/>`;
    subStops = `<stop offset="0%" stop-color="#fff4c4"/><stop offset="38%" stop-color="#f2c154"/><stop offset="78%" stop-color="#9e640b"/><stop offset="100%" stop-color="#ffde8a"/>`;
    frameStops = isTrim
      ? `<stop offset="0%" stop-color="#ffffff"/><stop offset="18%" stop-color="#ffeda3"/><stop offset="44%" stop-color="#dea124"/><stop offset="70%" stop-color="#8b5204"/><stop offset="88%" stop-color="#fff6cc"/><stop offset="100%" stop-color="#99620a"/>`
      : `<stop offset="0%" stop-color="#fff3c4"/><stop offset="28%" stop-color="#eab846"/><stop offset="62%" stop-color="#a16609"/><stop offset="88%" stop-color="#ffdf8e"/><stop offset="100%" stop-color="#5b3500"/>`;
    gemStops = `<stop offset="0%" stop-color="#ffffff"/><stop offset="28%" stop-color="#ffea9c"/><stop offset="66%" stop-color="#eb7d1c"/><stop offset="100%" stop-color="#7a2600"/>`;
  } else {
    // EX：深空星云黑曜底 + 钛虹全息棱镜金属（一眼孤品！）
    mainStops = `<stop offset="0%" stop-color="#ffffff"/><stop offset="22%" stop-color="#a3f7ff"/><stop offset="48%" stop-color="#e2c2ff"/><stop offset="74%" stop-color="#7bf2df"/><stop offset="100%" stop-color="#ffd1ff"/>`;
    subStops = `<stop offset="0%" stop-color="#c4fff9"/><stop offset="45%" stop-color="#5ed5e8"/><stop offset="100%" stop-color="#a86df2"/>`;
    frameStops = `<stop offset="0%" stop-color="#ff99c8"/><stop offset="22%" stop-color="#fcf6bd"/><stop offset="46%" stop-color="#72efdd"/><stop offset="70%" stop-color="#a0c4ff"/><stop offset="100%" stop-color="#d084ff"/>`;
    gemStops = `<stop offset="0%" stop-color="#ffffff"/><stop offset="28%" stop-color="#b2fff9"/><stop offset="62%" stop-color="#c98bff"/><stop offset="100%" stop-color="#3b0764"/>`;
  }

  return `<defs>
    <linearGradient id="m_${uid}" gradientUnits="userSpaceOnUse" x1="12" y1="6" x2="88" y2="94">${mainStops}</linearGradient>
    <linearGradient id="s_${uid}" gradientUnits="userSpaceOnUse" x1="8" y1="90" x2="92" y2="10">${subStops}</linearGradient>
    <linearGradient id="f_${uid}" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="100" y2="100">${frameStops}</linearGradient>
    <radialGradient id="g_${uid}" cx="35%" cy="30%" r="70%">${gemStops}</radialGradient>
    <radialGradient id="enamel_${uid}" cx="42%" cy="28%" r="74%">
      ${tier === 'EX'
        ? `<stop offset="0%" stop-color="#452773"/><stop offset="46%" stop-color="#191130"/><stop offset="82%" stop-color="#0b0818"/><stop offset="100%" stop-color="#04020a"/>`
        : tier === 'SSR'
          ? `<stop offset="0%" stop-color="#694610"/><stop offset="48%" stop-color="#2b1b06"/><stop offset="84%" stop-color="#160d03"/><stop offset="100%" stop-color="#0a0601"/>`
          : tier === 'SR'
            ? `<stop offset="0%" stop-color="#2850a8"/><stop offset="48%" stop-color="#122657"/><stop offset="84%" stop-color="#091533"/><stop offset="100%" stop-color="#050b1c"/>`
            : `<stop offset="0%" stop-color="${dark ? '#2b3a37' : '#f7faf9'}"/><stop offset="68%" stop-color="${dark ? '#161f1e' : '#e2eae7'}"/><stop offset="100%" stop-color="${dark ? '#0c1211' : '#cad6d3'}"/>`
      }
    </radialGradient>
  </defs>`;
}

/**
 * 构建四档**几何轮廓截然不同**的专属外框与搪瓷内盘！
 * 返回 { enamel, frame, ornament }，便于放入不同 3D Z 层。
 */
export function buildTierFrame(tier, isTrim, isSil, uid, overrideCol = null, forWall = false) {
  const fStroke = overrideCol || `url(#f_${uid})`;
  const gFill = overrideCol || `url(#g_${uid})`;
  const eFill = overrideCol || `url(#enamel_${uid})`;
  const hiStroke = overrideCol || 'rgba(255,255,255,0.42)';

  if (isSil) {
    return {
      enamel: '',
      frame: `<circle cx="50" cy="50" r="41" fill="none" stroke="${fStroke}" stroke-opacity="0.32" stroke-width="1.6" stroke-dasharray="4 4"/>`,
      ornament: '',
    };
  }

  if (tier === 'R') {
    // R：简洁车床倒角圆环（镀层加四向滚花耳钉）
    const enamel = `<circle cx="50" cy="50" r="40" fill="${eFill}"/>`
      + (overrideCol ? '' : `<circle cx="50" cy="50" r="35.5" fill="none" stroke="${hiStroke}" stroke-opacity="0.32" stroke-width="0.9"/><path d="M18,46 A32,32 0 0 1 56,18" fill="none" stroke="#ffffff" stroke-opacity="0.22" stroke-width="1.2" stroke-linecap="round"/>`);
    let frame = `<circle cx="50" cy="50" r="42" fill="none" stroke="${fStroke}" stroke-width="${isTrim ? '3.4' : '2.4'}"/>`;
    let ornament = '';
    if (isTrim) {
      for (let k = 0; k < 4; k++) {
        const a = (k * Math.PI) / 2;
        const x1 = (50 + Math.cos(a) * 38.5).toFixed(2);
        const y1 = (50 + Math.sin(a) * 38.5).toFixed(2);
        const x2 = (50 + Math.cos(a) * 46.5).toFixed(2);
        const y2 = (50 + Math.sin(a) * 46.5).toFixed(2);
        ornament += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${fStroke}" stroke-width="4.2" stroke-linecap="round"/>`;
      }
      ornament += `<circle cx="50" cy="50" r="37.8" fill="none" stroke="${fStroke}" stroke-opacity="0.55" stroke-width="1"/>`;
    }
    return { enamel, frame, ornament };
  }

  if (tier === 'SR') {
    // SR：切角八边形蓝宝石表壳 + 深海烤蓝车床刻纹内盘
    const octOuter = regularPoly(50, 50, 44.5, 8, 22.5);
    const octInner = regularPoly(50, 50, 39.5, 8, 22.5);
    const enamel = `<polygon points="${octOuter}" fill="${eFill}"/>`
      + (overrideCol ? '' : `<polygon points="${octInner}" fill="none" stroke="rgba(165,212,255,0.28)" stroke-width="0.9"/><circle cx="50" cy="50" r="32" fill="none" stroke="rgba(165,212,255,0.16)" stroke-width="0.7" stroke-dasharray="2 3"/><path d="M22,42 A31,31 0 0 1 56,20" fill="none" stroke="#ffffff" stroke-opacity="0.24" stroke-width="1.2" stroke-linecap="round"/>`);
    let frame = `<polygon points="${octOuter}" fill="none" stroke="${fStroke}" stroke-width="${isTrim ? '3.8' : '3.0'}" stroke-linejoin="round"/>`
      + (overrideCol || forWall ? '' : `<polygon points="${octInner}" fill="none" stroke="${hiStroke}" stroke-opacity="0.52" stroke-width="1"/>`);
    let ornament = '';
    for (let k = 0; k < 8; k++) {
      const a = (k * Math.PI) / 4;
      const r1 = k % 2 === 0 ? 35 : 36.8;
      const x1 = (50 + Math.cos(a) * r1).toFixed(2);
      const y1 = (50 + Math.sin(a) * r1).toFixed(2);
      const x2 = (50 + Math.cos(a) * 41.5).toFixed(2);
      const y2 = (50 + Math.sin(a) * 41.5).toFixed(2);
      ornament += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${fStroke}" stroke-width="${k % 2 === 0 ? '2.5' : '1.4'}" stroke-linecap="round"/>`;
    }
    if (isTrim) {
      for (let k = 0; k < 4; k++) {
        const a = (k * Math.PI) / 2;
        const cx = (50 + Math.cos(a) * 45).toFixed(2);
        const cy = (50 + Math.sin(a) * 45).toFixed(2);
        ornament += `<circle cx="${cx}" cy="${cy}" r="3.4" fill="${gFill}"/>`;
      }
    }
    return { enamel, frame, ornament };
  }

  if (tier === 'SSR') {
    // SSR：八芒星盘皇冠 + 12 道铣削刻度 + 深胡桃黑曜内盘 + 四角菱形宝石爪
    const crownPts = starPoly(50, 50, 47.5, 40.5, 8, -90);
    const enamel = `<circle cx="50" cy="50" r="39.8" fill="${eFill}"/>`
      + (overrideCol ? '' : `<circle cx="50" cy="50" r="35" fill="none" stroke="rgba(255,224,130,0.36)" stroke-width="0.9" stroke-dasharray="2 3"/><circle cx="50" cy="50" r="30.5" fill="none" stroke="rgba(255,224,130,0.16)" stroke-width="0.7"/><path d="M19,44 A32,32 0 0 1 56,19" fill="none" stroke="#fff3c4" stroke-opacity="0.28" stroke-width="1.3" stroke-linecap="round"/>`);
    let frame = `<polygon points="${crownPts}" fill="none" stroke="${fStroke}" stroke-width="${isTrim ? '3.5' : '2.9'}" stroke-linejoin="round"/>`
      + `<circle cx="50" cy="50" r="39.5" fill="none" stroke="${fStroke}" stroke-width="2.5"/>`;
    let ornament = '';
    for (let k = 0; k < 12; k++) {
      const a = (k * Math.PI) / 6;
      const r1 = k % 3 === 0 ? 33 : 35.8;
      const x1 = (50 + Math.cos(a) * r1).toFixed(2);
      const y1 = (50 + Math.sin(a) * r1).toFixed(2);
      const x2 = (50 + Math.cos(a) * 39).toFixed(2);
      const y2 = (50 + Math.sin(a) * 39).toFixed(2);
      ornament += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${fStroke}" stroke-width="${k % 3 === 0 ? '2.5' : '1.3'}" stroke-linecap="round"/>`;
    }
    for (let k = 0; k < 4; k++) {
      const a = (k * Math.PI) / 2;
      const cx = 50 + Math.cos(a) * 44.8;
      const cy = 50 + Math.sin(a) * 44.8;
      ornament += spark4(cx.toFixed(2), cy.toFixed(2), isTrim ? 5.8 : 4.4, gFill);
    }
    if (isTrim && !forWall) {
      frame += `<circle cx="50" cy="50" r="46" fill="none" stroke="${fStroke}" stroke-opacity="0.58" stroke-width="1" stroke-dasharray="6 4"/>`;
    }
    return { enamel, frame, ornament };
  }

  // EX：六边棱镜外笼 + 错位虹彩双轨道断弧 + 对角棱晶尖锥（一眼孤品！）
  const hexOuter = regularPoly(50, 50, 46.5, 6, 30);
  const hexInner = regularPoly(50, 50, 39.5, 6, 0);
  const enamel = `<polygon points="${hexOuter}" fill="${eFill}"/>`
    + (overrideCol ? '' : `<polygon points="${hexInner}" fill="none" stroke="rgba(163,247,255,0.28)" stroke-width="0.9"/><circle cx="50" cy="50" r="30.5" fill="none" stroke="rgba(216,180,254,0.18)" stroke-width="0.8" stroke-dasharray="3 3"/><path d="M22,38 A31,31 0 0 1 56,19" fill="none" stroke="#a3f7ff" stroke-opacity="0.28" stroke-width="1.3" stroke-linecap="round"/>`);
  let frame = `<polygon points="${hexOuter}" fill="none" stroke="${fStroke}" stroke-width="${isTrim ? '3.5' : '2.9'}" stroke-linejoin="round"/>`
    + `<path d="M12,28 A44,44 0 0 1 72,11" fill="none" stroke="${fStroke}" stroke-width="2.3" stroke-linecap="round"/>`
    + `<path d="M88,72 A44,44 0 0 1 28,89" fill="none" stroke="${fStroke}" stroke-width="2.3" stroke-linecap="round"/>`;
  let ornament = `<polygon points="${hexInner}" fill="none" stroke="${fStroke}" stroke-opacity="0.78" stroke-width="1.6" stroke-linejoin="round"/>`;
  for (let k = 0; k < 6; k++) {
    const a = ((30 + k * 60) * Math.PI) / 180;
    const cx = (50 + Math.cos(a) * 46.5).toFixed(2);
    const cy = (50 + Math.sin(a) * 46.5).toFixed(2);
    ornament += spark4(cx, cy, k % 2 === 0 ? 5.0 : 3.5, gFill);
  }
  return { enamel, frame, ornament };
}

/** 24 枚核心几何图案（保持用户认可的形状，升级为金属渐变着色）。 */
export function buildGlyphLayers(id, isSil, uid, overrideCol = null) {
  const main = overrideCol || `url(#m_${uid})`;
  const sub = overrideCol || `url(#s_${uid})`;
  const gem = overrideCol || `url(#g_${uid})`;

  let back = '';
  let hero = '';
  let front = '';

  switch (id) {
    case 'dawn':
      hero = `<line x1="22" y1="61" x2="78" y2="61" stroke="${main}" stroke-width="5.2" stroke-linecap="round"/>`
        + `<path d="M31,61 A19,19 0 0 1 69,61 Z" fill="${main}"/>`;
      if (!isSil) {
        front = `<line x1="50" y1="24" x2="50" y2="34" stroke="${gem}" stroke-width="4" stroke-linecap="round"/>`
          + `<line x1="31" y1="35" x2="37" y2="42" stroke="${sub}" stroke-width="3.6" stroke-linecap="round"/>`
          + `<line x1="69" y1="35" x2="63" y2="42" stroke="${sub}" stroke-width="3.6" stroke-linecap="round"/>`;
      }
      break;
    case 'noon':
      for (let k = 0; k < 8; k++) {
        if (isSil && k % 2 !== 0) continue;
        const a = (k * Math.PI) / 4;
        const outer = k % 2 === 0 ? 29 : 23;
        const x1 = (50 + Math.cos(a) * 16.5).toFixed(2);
        const y1 = (50 + Math.sin(a) * 16.5).toFixed(2);
        const x2 = (50 + Math.cos(a) * outer).toFixed(2);
        const y2 = (50 + Math.sin(a) * outer).toFixed(2);
        back += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${k % 2 === 0 ? main : sub}" stroke-width="4" stroke-linecap="round"/>`;
      }
      hero = `<circle cx="50" cy="50" r="12" fill="${main}"/>`;
      if (!isSil) front = `<circle cx="50" cy="50" r="4.8" fill="${gem}"/>`;
      break;
    case 'dusk':
      if (!isSil) {
        back += `<line x1="28" y1="64" x2="72" y2="64" stroke="${sub}" stroke-width="3.4" stroke-linecap="round"/>`
          + `<line x1="38" y1="73" x2="62" y2="73" stroke="${sub}" stroke-width="2.8" stroke-linecap="round"/>`;
      }
      hero = `<path d="M29,51 A21,21 0 0 0 71,51 Z" fill="${main}"/>`
        + `<line x1="22" y1="51" x2="78" y2="51" stroke="${main}" stroke-width="5" stroke-linecap="round"/>`;
      break;
    case 'late_night':
      hero = `<path d="M60,22 C32,24 20,52 33,70 C46,85 72,82 78,63 C54,68 39,53 43,37 C46,28 52,24 60,22 Z" fill="${main}"/>`;
      if (!isSil) front = spark4(67, 36, 8.8, gem);
      break;
    case 'before_dawn':
      back += `<circle cx="50" cy="50" r="25" fill="none" stroke="${main}" stroke-width="4.2"/>`;
      hero = spark4(50, 48, 14.5, main);
      if (!isSil) {
        front = spark4(50, 48, 6.2, gem)
          + `<circle cx="33" cy="35" r="3" fill="${gem}"/>`
          + `<circle cx="67" cy="65" r="2.4" fill="${sub}"/>`;
      }
      break;
    case 'cross_midnight':
      back += `<circle cx="40.5" cy="50" r="16.5" fill="none" stroke="${main}" stroke-width="5.6"/>`;
      hero = `<circle cx="59.5" cy="50" r="16.5" fill="none" stroke="${sub}" stroke-width="5.6"/>`;
      if (!isSil) front = spark4(50, 50, 12, gem);
      break;
    case 'ignite':
      hero = `<path d="M50,21 L76,70 L50,57 L24,70 Z" fill="${main}"/>`;
      if (!isSil) front = spark4(50, 45, 5.2, gem);
      break;
    case 'focus':
      if (!isSil) {
        back += `<line x1="50" y1="20" x2="50" y2="32" stroke="${sub}" stroke-width="3.8" stroke-linecap="round"/>`
          + `<line x1="50" y1="68" x2="50" y2="80" stroke="${sub}" stroke-width="3.8" stroke-linecap="round"/>`
          + `<line x1="20" y1="50" x2="32" y2="50" stroke="${sub}" stroke-width="3.8" stroke-linecap="round"/>`
          + `<line x1="68" y1="50" x2="80" y2="50" stroke="${sub}" stroke-width="3.8" stroke-linecap="round"/>`;
      }
      hero = `<circle cx="50" cy="50" r="21.5" fill="none" stroke="${main}" stroke-width="5.2"/>`;
      front = `<circle cx="50" cy="50" r="7.2" fill="${gem}"/>`;
      break;
    case 'immersion':
      back += `<path d="M74,64 A28,28 0 0 1 26,64" fill="none" stroke="${main}" stroke-width="5.2" stroke-linecap="round"/>`
        + `<path d="M26,36 A28,28 0 0 1 74,36" fill="none" stroke="${main}" stroke-width="5.2" stroke-linecap="round"/>`;
      hero = `<circle cx="50" cy="50" r="16" fill="none" stroke="${sub}" stroke-width="4.8"/>`;
      front = `<circle cx="50" cy="50" r="7.2" fill="${gem}"/>`;
      break;
    case 'deep_flow':
      hero = `<path d="M50,50 C31,26 16,37 20,54 C24,70 40,65 50,50 C60,35 76,30 80,46 C84,63 69,74 50,50 Z" fill="none" stroke="${main}" stroke-width="5.8" stroke-linecap="round" stroke-linejoin="round"/>`;
      if (!isSil) {
        front = `<circle cx="32.5" cy="50" r="4.8" fill="${sub}"/>`
          + `<circle cx="67.5" cy="50" r="4.8" fill="${gem}"/>`;
      }
      break;
    case 'tide':
      back += `<path d="M22,36 C36,26 45,46 58,36 C67,29 74,41 78,36" fill="none" stroke="${sub}" stroke-width="4.4" stroke-linecap="round"/>`
        + `<path d="M22,64 C36,54 45,74 58,64 C67,57 74,69 78,64" fill="none" stroke="${sub}" stroke-width="4.4" stroke-linecap="round"/>`;
      hero = `<path d="M22,50 C36,40 45,60 58,50 C67,43 74,55 78,50" fill="none" stroke="${main}" stroke-width="5.2" stroke-linecap="round"/>`;
      break;
    case 'polar_day':
      for (let k = 0; k < 12; k++) {
        const a = (k * Math.PI) / 6;
        const inner = k % 2 === 0 ? 17 : 19.5;
        const outer = k % 2 === 0 ? 33 : 27;
        const x1 = (50 + Math.cos(a) * inner).toFixed(2);
        const y1 = (50 + Math.sin(a) * inner).toFixed(2);
        const x2 = (50 + Math.cos(a) * outer).toFixed(2);
        const y2 = (50 + Math.sin(a) * outer).toFixed(2);
        back += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${k % 2 === 0 ? main : sub}" stroke-width="3.8" stroke-linecap="round"/>`;
      }
      hero = `<circle cx="50" cy="50" r="13" fill="${main}"/>`;
      if (!isSil) front = spark4(50, 50, 8.2, gem);
      break;
    case 'tagged':
      hero = `<path d="M27,24 L73,24 L73,75 L50,60 L27,75 Z" fill="${overrideCol ? main : 'none'}" fill-opacity="${overrideCol ? 1 : 0}" stroke="${main}" stroke-width="5.4" stroke-linejoin="round"/>`;
      if (!isSil) front = `<circle cx="50" cy="40" r="4.8" fill="${gem}"/>`;
      break;
    case 'spectrum': {
      const hs = [26, 48, 64, 42, 32];
      hs.forEach((hPct, i) => {
        const x = 26 + i * 12;
        const hh = hPct * 0.78;
        const line = `<line x1="${x}" y1="${(50 - hh / 2).toFixed(1)}" x2="${x}" y2="${(50 + hh / 2).toFixed(1)}" stroke="${i === 2 ? main : (i === 1 || i === 3 ? gem : sub)}" stroke-width="5.8" stroke-linecap="round"/>`;
        if (i === 2) hero += line;
        else if (i === 1 || i === 3) front += line;
        else back += line;
      });
      break;
    }
    case 'vigil':
      hero = `<path d="M50,21 L79,50 L50,79 L21,50 Z" fill="none" stroke="${main}" stroke-width="5.2" stroke-linejoin="round"/>`;
      front = `<circle cx="50" cy="50" r="8.5" fill="${isSil ? main : gem}"/>`;
      break;
    case 'candor':
      back += `<circle cx="50" cy="50" r="22.5" fill="none" stroke="${sub}" stroke-opacity="${overrideCol ? 1 : 0.48}" stroke-width="3.6"/>`;
      hero = `<path d="M50,50 L30,33.5 A26,26 0 1 1 59.5,74 Z" fill="${main}"/>`;
      break;
    case 'seal':
      back += `<rect x="25" y="25" width="50" height="50" rx="8" fill="none" stroke="${main}" stroke-width="4.8"/>`;
      hero = `<path d="M35,51 L46,62 L66,39" fill="none" stroke="${gem}" stroke-width="5.8" stroke-linecap="round" stroke-linejoin="round"/>`;
      break;
    case 'unbroken':
      back += `<circle cx="30" cy="50" r="9.5" fill="none" stroke="${sub}" stroke-width="4.8"/>`
        + `<circle cx="70" cy="50" r="9.5" fill="none" stroke="${sub}" stroke-width="4.8"/>`;
      hero = `<circle cx="50" cy="50" r="11" fill="none" stroke="${main}" stroke-width="5.4"/>`;
      if (!isSil) front = `<line x1="37" y1="50" x2="63" y2="50" stroke="${gem}" stroke-width="4.2" stroke-linecap="round"/>`;
      break;
    case 'h10':
      hero = `<rect x="32" y="22" width="36" height="56" rx="6" fill="none" stroke="${main}" stroke-width="5"/>`;
      front = `<line x1="41" y1="50" x2="59" y2="50" stroke="${gem}" stroke-width="5.2" stroke-linecap="round"/>`;
      break;
    case 'h30':
      hero = `<rect x="28" y="20" width="44" height="60" rx="6" fill="none" stroke="${main}" stroke-width="5"/>`;
      front = `<line x1="37" y1="37" x2="63" y2="37" stroke="${sub}" stroke-width="4.4" stroke-linecap="round"/>`
        + `<line x1="37" y1="50" x2="63" y2="50" stroke="${gem}" stroke-width="4.6" stroke-linecap="round"/>`
        + `<line x1="37" y1="63" x2="63" y2="63" stroke="${sub}" stroke-width="4.4" stroke-linecap="round"/>`;
      break;
    case 'h100': {
      const hex = regularPoly(50, 50, 26, 6, -30);
      hero = `<polygon points="${hex}" fill="none" stroke="${main}" stroke-width="5.6" stroke-linejoin="round"/>`;
      front = spark4(50, 50, 14, isSil ? main : gem);
      break;
    }
    case 'both_ends':
      back += `<path d="M39.5,77 A29,29 0 0 1 39.5,23" fill="none" stroke="${sub}" stroke-width="5.4" stroke-linecap="round"/>`;
      hero = `<path d="M60.5,23 A29,29 0 0 1 60.5,77" fill="none" stroke="${main}" stroke-width="5.4" stroke-linecap="round"/>`;
      front = spark4(50, 50, 7.2, gem);
      break;
    case 'weekend_glow':
      hero = `<rect x="30" y="30" width="40" height="40" rx="6" transform="rotate(45 50 50)" fill="none" stroke="${main}" stroke-width="5.2"/>`;
      if (!isSil) {
        front = `<rect x="38.5" y="38.5" width="23" height="23" rx="4" transform="rotate(45 50 50)" fill="${gem}"/>`;
      }
      break;
    default:
      back += `<circle cx="50" cy="50" r="27" fill="none" stroke="${main}" stroke-width="4.4"/>`;
      if (!isSil) back += `<g transform="rotate(45 50 50)">${spark4(50, 50, 15.5, sub)}</g>`;
      hero = spark4(50, 50, 24.5, main);
      if (!isSil) front = spark4(50, 50, 9.6, gem);
      break;
  }

  return { back, main: hero, front };
}

export function svgDoc(innerMarkup, defs = '') {
  return `<svg viewBox="0 0 100 100" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">${defs}${innerMarkup}</svg>`;
}
