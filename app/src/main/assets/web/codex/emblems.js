// 24 枚图鉴纹章的三层 SVG 定义（back / main / front），供真 CSS 3D 浮雕堆叠使用。
// 所有字符串均为静态受信任几何模板，不含任何用户输入。

function spark4(cx, cy, r, fill) {
  const d = `M${cx},${cy - r} Q${cx},${cy} ${cx + r},${cy} Q${cx},${cy} ${cx},${cy + r} Q${cx},${cy} ${cx - r},${cy} Q${cx},${cy} ${cx},${cy - r} Z`;
  return `<path d="${d}" fill="${fill}"/>`;
}

export function buildEmblemLayers(id, isSil, isTrim, colors) {
  const main = colors.main;
  const sub = colors.sub;
  const gold = colors.gold;

  let back = '';
  let hero = '';
  let front = '';

  if (isTrim) {
    const ringCol = colors.isEx ? main : gold;
    back += `<circle cx="50" cy="50" r="45.5" fill="none" stroke="${ringCol}" stroke-width="3.2"/>`;
    for (let k = 0; k < 4; k++) {
      const a = (k * Math.PI) / 2;
      const x1 = (50 + Math.cos(a) * 41.5).toFixed(2);
      const y1 = (50 + Math.sin(a) * 41.5).toFixed(2);
      const x2 = (50 + Math.cos(a) * 48.5).toFixed(2);
      const y2 = (50 + Math.sin(a) * 48.5).toFixed(2);
      back += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${gold}" stroke-width="3.6" stroke-linecap="round"/>`;
    }
  } else if (!isSil && !colors.isOverride) {
    back += `<circle cx="50" cy="50" r="38" fill="none" stroke="${sub}" stroke-opacity="0.28" stroke-width="1.8"/>`;
  }

  switch (id) {
    case 'dawn':
      hero = `<line x1="20" y1="62" x2="80" y2="62" stroke="${main}" stroke-width="5.2" stroke-linecap="round"/>`
        + `<path d="M30,62 A20,20 0 0 1 70,62 Z" fill="${main}"/>`;
      if (!isSil) {
        front = `<line x1="50" y1="21" x2="50" y2="33" stroke="${sub}" stroke-width="4" stroke-linecap="round"/>`
          + `<line x1="29" y1="33" x2="36" y2="41" stroke="${sub}" stroke-width="4" stroke-linecap="round"/>`
          + `<line x1="71" y1="33" x2="64" y2="41" stroke="${sub}" stroke-width="4" stroke-linecap="round"/>`;
      }
      break;
    case 'noon':
      for (let k = 0; k < 8; k++) {
        if (isSil && k % 2 !== 0) continue;
        const a = (k * Math.PI) / 4;
        const outer = k % 2 === 0 ? 31 : 24;
        const x1 = (50 + Math.cos(a) * 18).toFixed(2);
        const y1 = (50 + Math.sin(a) * 18).toFixed(2);
        const x2 = (50 + Math.cos(a) * outer).toFixed(2);
        const y2 = (50 + Math.sin(a) * outer).toFixed(2);
        back += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${k % 2 === 0 ? main : sub}" stroke-width="4.2" stroke-linecap="round"/>`;
      }
      hero = `<circle cx="50" cy="50" r="12.5" fill="${main}"/>`;
      if (!isSil) front = `<circle cx="50" cy="50" r="4.5" fill="${gold}"/>`;
      break;
    case 'dusk':
      if (!isSil) {
        back += `<line x1="26" y1="65" x2="74" y2="65" stroke="${sub}" stroke-width="3.6" stroke-linecap="round"/>`
          + `<line x1="37" y1="75" x2="63" y2="75" stroke="${sub}" stroke-width="3" stroke-linecap="round"/>`;
      }
      hero = `<path d="M28,52 A22,22 0 0 0 72,52 Z" fill="${main}"/>`
        + `<line x1="19" y1="52" x2="81" y2="52" stroke="${main}" stroke-width="5.2" stroke-linecap="round"/>`;
      break;
    case 'late_night':
      hero = `<path d="M60,20 C30,22 18,52 32,72 C46,88 74,84 80,64 C54,70 38,54 42,36 C46,26 52,22 60,20 Z" fill="${main}"/>`;
      if (!isSil) front = spark4(68, 35, 8.5, sub);
      break;
    case 'before_dawn':
      back += `<circle cx="50" cy="50" r="27" fill="none" stroke="${main}" stroke-width="4.5"/>`;
      hero = spark4(50, 48, 14, main);
      if (!isSil) {
        front = `<circle cx="32" cy="34" r="3.4" fill="${gold}"/>`
          + `<circle cx="68" cy="66" r="2.6" fill="${sub}"/>`;
      }
      break;
    case 'cross_midnight':
      back += `<circle cx="40" cy="50" r="17.5" fill="none" stroke="${main}" stroke-width="5.4"/>`;
      hero = `<circle cx="60" cy="50" r="17.5" fill="none" stroke="${sub}" stroke-width="5.4"/>`;
      if (!isSil) front = spark4(50, 50, 11.5, main);
      break;
    case 'ignite':
      hero = `<path d="M50,20 L78,72 L50,58 L22,72 Z" fill="${main}"/>`;
      if (!isSil) front = spark4(50, 44, 4.8, gold);
      break;
    case 'focus':
      if (!isSil) {
        back += `<line x1="50" y1="16" x2="50" y2="30" stroke="${sub}" stroke-width="4.2" stroke-linecap="round"/>`
          + `<line x1="50" y1="70" x2="50" y2="84" stroke="${sub}" stroke-width="4.2" stroke-linecap="round"/>`
          + `<line x1="16" y1="50" x2="30" y2="50" stroke="${sub}" stroke-width="4.2" stroke-linecap="round"/>`
          + `<line x1="70" y1="50" x2="84" y2="50" stroke="${sub}" stroke-width="4.2" stroke-linecap="round"/>`;
      }
      hero = `<circle cx="50" cy="50" r="23" fill="none" stroke="${main}" stroke-width="5.4"/>`;
      front = `<circle cx="50" cy="50" r="7.5" fill="${main}"/>`;
      break;
    case 'immersion':
      back += `<path d="M77.7,66 A32,32 0 0 1 22.3,66" fill="none" stroke="${main}" stroke-width="5.4" stroke-linecap="round"/>`
        + `<path d="M22.3,34 A32,32 0 0 1 77.7,34" fill="none" stroke="${main}" stroke-width="5.4" stroke-linecap="round"/>`;
      hero = `<circle cx="50" cy="50" r="17" fill="none" stroke="${sub}" stroke-width="5"/>`;
      front = `<circle cx="50" cy="50" r="7.5" fill="${main}"/>`;
      break;
    case 'deep_flow':
      hero = `<path d="M50,50 C30,24 14,36 18,54 C22,72 40,66 50,50 C60,34 78,28 82,46 C86,64 70,76 50,50 Z" fill="none" stroke="${main}" stroke-width="5.8" stroke-linecap="round" stroke-linejoin="round"/>`;
      if (!isSil) {
        front = `<circle cx="32" cy="50" r="4.8" fill="${sub}"/>`
          + `<circle cx="68" cy="50" r="4.8" fill="${gold}"/>`;
      }
      break;
    case 'tide':
      back += `<path d="M18,34 C34,22 44,46 58,34 C68,26 76,40 82,34" fill="none" stroke="${sub}" stroke-width="4.8" stroke-linecap="round"/>`
        + `<path d="M18,66 C34,54 44,78 58,66 C68,58 76,72 82,66" fill="none" stroke="${sub}" stroke-width="4.8" stroke-linecap="round"/>`;
      hero = `<path d="M18,50 C34,38 44,62 58,50 C68,42 76,56 82,50" fill="none" stroke="${main}" stroke-width="5.2" stroke-linecap="round"/>`;
      break;
    case 'polar_day':
      for (let k = 0; k < 12; k++) {
        const a = (k * Math.PI) / 6;
        const inner = k % 2 === 0 ? 18 : 21;
        const outer = k % 2 === 0 ? 35 : 29;
        const x1 = (50 + Math.cos(a) * inner).toFixed(2);
        const y1 = (50 + Math.sin(a) * inner).toFixed(2);
        const x2 = (50 + Math.cos(a) * outer).toFixed(2);
        const y2 = (50 + Math.sin(a) * outer).toFixed(2);
        back += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${k % 2 === 0 ? main : sub}" stroke-width="4" stroke-linecap="round"/>`;
      }
      hero = `<circle cx="50" cy="50" r="13.5" fill="${main}"/>`;
      if (!isSil) front = spark4(50, 50, 8, gold);
      break;
    case 'tagged':
      hero = `<path d="M24,22 L76,22 L76,78 L50,62 L24,78 Z" fill="none" stroke="${main}" stroke-width="5.4" stroke-linejoin="round"/>`;
      if (!isSil) front = `<circle cx="50" cy="40" r="4.8" fill="${sub}"/>`;
      break;
    case 'spectrum': {
      const hs = [30, 52, 68, 46, 36];
      hs.forEach((hPct, i) => {
        const x = 24 + i * 13;
        const hh = hPct * 0.78;
        const line = `<line x1="${x}" y1="${(50 - hh / 2).toFixed(1)}" x2="${x}" y2="${(50 + hh / 2).toFixed(1)}" stroke="${i === 2 ? main : sub}" stroke-width="6" stroke-linecap="round"/>`;
        if (i === 2) hero += line;
        else if (i === 1 || i === 3) front += line;
        else back += line;
      });
      break;
    }
    case 'vigil':
      hero = `<path d="M50,18 L82,50 L50,82 L18,50 Z" fill="none" stroke="${main}" stroke-width="5.4" stroke-linejoin="round"/>`;
      front = `<circle cx="50" cy="50" r="8.5" fill="${isSil ? main : sub}"/>`;
      break;
    case 'candor':
      back += `<circle cx="50" cy="50" r="24.5" fill="none" stroke="${sub}" stroke-opacity="${colors.isOverride ? 1 : 0.4}" stroke-width="4"/>`;
      hero = `<path d="M50,50 L28.5,32 A28,28 0 1 1 60,76 Z" fill="${main}"/>`;
      break;
    case 'seal':
      back += `<rect x="22" y="22" width="56" height="56" rx="8" fill="none" stroke="${main}" stroke-width="5.2"/>`;
      hero = `<path d="M34,51 L46,63 L68,38" fill="none" stroke="${main}" stroke-width="5.8" stroke-linecap="round" stroke-linejoin="round"/>`;
      break;
    case 'unbroken':
      back += `<circle cx="28" cy="50" r="10.5" fill="none" stroke="${sub}" stroke-width="5"/>`
        + `<circle cx="72" cy="50" r="10.5" fill="none" stroke="${sub}" stroke-width="5"/>`;
      hero = `<circle cx="50" cy="50" r="11.5" fill="none" stroke="${main}" stroke-width="5.6"/>`;
      if (!isSil) front = `<line x1="36" y1="50" x2="64" y2="50" stroke="${main}" stroke-width="4.4" stroke-linecap="round"/>`;
      break;
    case 'h10':
      hero = `<rect x="30" y="20" width="40" height="60" rx="6" fill="none" stroke="${main}" stroke-width="5.4"/>`;
      front = `<line x1="40" y1="50" x2="60" y2="50" stroke="${main}" stroke-width="5.4" stroke-linecap="round"/>`;
      break;
    case 'h30':
      hero = `<rect x="26" y="18" width="48" height="64" rx="6" fill="none" stroke="${main}" stroke-width="5.4"/>`;
      front = `<line x1="36" y1="36" x2="64" y2="36" stroke="${sub}" stroke-width="4.8" stroke-linecap="round"/>`
        + `<line x1="36" y1="50" x2="64" y2="50" stroke="${main}" stroke-width="4.8" stroke-linecap="round"/>`
        + `<line x1="36" y1="64" x2="64" y2="64" stroke="${sub}" stroke-width="4.8" stroke-linecap="round"/>`;
      break;
    case 'h100': {
      const pts = [];
      for (let k = 0; k < 6; k++) {
        const a = (k * Math.PI) / 3 - Math.PI / 6;
        pts.push(`${(50 + Math.cos(a) * 28).toFixed(1)},${(50 + Math.sin(a) * 28).toFixed(1)}`);
      }
      hero = `<polygon points="${pts.join(' ')}" fill="none" stroke="${main}" stroke-width="5.8" stroke-linejoin="round"/>`;
      front = spark4(50, 50, 14, isSil ? main : gold);
      break;
    }
    case 'both_ends':
      back += `<path d="M39,80 A32,32 0 0 1 39,20" fill="none" stroke="${sub}" stroke-width="5.6" stroke-linecap="round"/>`;
      hero = `<path d="M61,20 A32,32 0 0 1 61,80" fill="none" stroke="${main}" stroke-width="5.6" stroke-linecap="round"/>`;
      front = `<circle cx="50" cy="50" r="5.5" fill="${main}"/>`;
      break;
    case 'weekend_glow':
      hero = `<rect x="28" y="28" width="44" height="44" rx="6" transform="rotate(45 50 50)" fill="none" stroke="${main}" stroke-width="5.5"/>`;
      if (!isSil) {
        front = `<rect x="37" y="37" width="26" height="26" rx="4" transform="rotate(45 50 50)" fill="${sub}" fill-opacity="${colors.isOverride ? 1 : 0.45}"/>`;
      }
      break;
    default: // complete_index
      back += `<circle cx="50" cy="50" r="29.5" fill="none" stroke="${main}" stroke-width="4.5"/>`;
      if (!isSil) back += `<g transform="rotate(45 50 50)">${spark4(50, 50, 15, sub)}</g>`;
      hero = spark4(50, 50, 24.5, main);
      if (!isSil) front = spark4(50, 50, 9.5, colors.isOverride ? main : '#ffffff');
      break;
  }

  return { back, main: hero, front };
}

export function svgDoc(innerMarkup) {
  return `<svg viewBox="0 0 100 100" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">${innerMarkup}</svg>`;
}
