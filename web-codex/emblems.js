// 24 枚手帐墨印纹章（Hobonichi + Field Notes + Risograph 双色套印）
// 纯色平铺油墨（彻底规避 objectBoundingBox 渐变让水平/垂直线条隐身的问题），
// 保留全部 24 枚原有核心几何图案，按四档稀有度搭配不同印框语义（圆戳 / 邮票虚框 / 藏书票双框 / 档案角标）。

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

/** 四档墨水色板（亮：纸上实墨；暗：黑绒纸上柔和矿彩粉墨）。 */
export function tierInk(tier, dark) {
  if (tier === 'R') return dark ? '#8bb3a1' : '#3d6355';   // 松烟墨绿
  if (tier === 'SR') return dark ? '#8fb3d6' : '#2b4d6d';  // 普鲁士蓝
  if (tier === 'SSR') return dark ? '#d9ab72' : '#8f5f2e'; // 赭石古茶
  return dark ? '#b8a6df' : '#3f3461';                     // 铁胆靛紫
}

export function sealInk(dark) {
  return dark ? '#df7f6c' : '#b44d3c'; // 朱砂套印墨
}

/**
 * 构建四档极克制的印刷印框（零粗金边、零外突圆钉、零霓虹发光）：
 * - R：单细圆戳
 * - SR：邮票式微虚线方框
 * - SSR：藏书票双细框
 * - EX：博物学档案四角裁切标 + 套印时加外圆朱印环
 */
export function buildStampFrame(tier, ink, isSil, isTrim, isOverprintPass = false) {
  if (isSil) {
    return `<circle cx="50" cy="50" r="37" fill="none" stroke="${ink}" stroke-width="1.4" stroke-dasharray="3.5 3.5" opacity="0.55"/>`;
  }
  if (isOverprintPass) {
    if (tier === 'EX') {
      return `<circle cx="50" cy="50" r="41.5" fill="none" stroke="${ink}" stroke-width="1.6" opacity="0.78"/>`;
    }
    if (tier === 'SSR') {
      return `<rect x="12" y="12" width="76" height="76" rx="4" fill="none" stroke="${ink}" stroke-width="1.4" opacity="0.65"/>`;
    }
    if (tier === 'SR') {
      return `<rect x="14" y="14" width="72" height="72" rx="4" fill="none" stroke="${ink}" stroke-width="1.3" stroke-dasharray="4 3" opacity="0.65"/>`;
    }
    return `<circle cx="50" cy="50" r="39.5" fill="none" stroke="${ink}" stroke-width="1.2" opacity="0.62"/>`;
  }

  if (tier === 'R') {
    return `<circle cx="50" cy="50" r="38" fill="none" stroke="${ink}" stroke-width="1.8" opacity="0.82"/>`;
  }
  if (tier === 'SR') {
    return `<rect x="13" y="13" width="74" height="74" rx="5" fill="none" stroke="${ink}" stroke-width="1.8" stroke-dasharray="5 3.2" opacity="0.78"/>`;
  }
  if (tier === 'SSR') {
    return `<rect x="10" y="10" width="80" height="80" rx="5" fill="none" stroke="${ink}" stroke-width="1.5" opacity="0.72"/>`
      + `<rect x="16" y="16" width="68" height="68" rx="3" fill="none" stroke="${ink}" stroke-width="1.0" opacity="0.5"/>`;
  }
  // EX：四角裁切标 + 内细圆
  return `<path d="M12,26 L12,12 L26,12 M74,12 L88,12 L88,26 M88,74 L88,88 L74,88 M26,88 L12,88 L12,74" fill="none" stroke="${ink}" stroke-width="2.1" stroke-linecap="square" opacity="0.86"/>`
    + (isTrim ? '' : `<circle cx="50" cy="50" r="36" fill="none" stroke="${ink}" stroke-width="1.0" stroke-dasharray="2.5 3" opacity="0.48"/>`);
}

/**
 * 构建 24 枚纯墨几何图案（无底盘圆饼，直接落印在方格纸上）。
 * 当 mode='ghost' 时呈现极浅铅笔淡影；'primary' 为主墨；'overprint' 为朱砂副版（仅画核心强调笔触以形成清爽双色叠印）。
 */
export function buildStampGlyph(id, ink, mode = 'primary') {
  const isSil = mode === 'ghost';
  const isSub = mode === 'overprint';
  const dash = isSil ? ' stroke-dasharray="3 2.8"' : '';
  const sw = isSub ? 0.92 : 1.0;

  let out = '';

  switch (id) {
    case 'dawn':
      if (!isSub) {
        out += `<line x1="25" y1="60" x2="75" y2="60" stroke="${ink}" stroke-width="4.2" stroke-linecap="round"${dash}/>`
          + `<path d="M33,60 A17,17 0 0 1 67,60 Z" fill="${isSil ? 'none' : ink}" stroke="${isSil ? ink : 'none'}" stroke-width="2"${dash}/>`;
      } else {
        out += `<line x1="50" y1="26" x2="50" y2="35" stroke="${ink}" stroke-width="3.6" stroke-linecap="round"/>`
          + `<line x1="33" y1="36" x2="38.5" y2="42" stroke="${ink}" stroke-width="3.2" stroke-linecap="round"/>`
          + `<line x1="67" y1="36" x2="61.5" y2="42" stroke="${ink}" stroke-width="3.2" stroke-linecap="round"/>`;
      }
      break;
    case 'noon':
      if (!isSub) {
        for (let k = 0; k < 8; k++) {
          if (isSil && k % 2 !== 0) continue;
          const a = (k * Math.PI) / 4;
          const outer = k % 2 === 0 ? 29 : 23.5;
          out += `<line x1="${(50 + Math.cos(a) * 16.5).toFixed(2)}" y1="${(50 + Math.sin(a) * 16.5).toFixed(2)}" x2="${(50 + Math.cos(a) * outer).toFixed(2)}" y2="${(50 + Math.sin(a) * outer).toFixed(2)}" stroke="${ink}" stroke-width="3.2" stroke-linecap="round"${dash}/>`;
        }
        out += `<circle cx="50" cy="50" r="10.5" fill="${isSil ? 'none' : ink}" stroke="${isSil ? ink : 'none'}" stroke-width="2"${dash}/>`;
      } else {
        out += `<circle cx="50" cy="50" r="14.5" fill="none" stroke="${ink}" stroke-width="2"/>`
          + `<circle cx="50" cy="50" r="4.6" fill="${ink}"/>`;
      }
      break;
    case 'dusk':
      if (!isSub) {
        out += `<path d="M31,51 A19,19 0 0 0 69,51 Z" fill="${isSil ? 'none' : ink}" stroke="${isSil ? ink : 'none'}" stroke-width="2"${dash}/>`
          + `<line x1="25" y1="51" x2="75" y2="51" stroke="${ink}" stroke-width="4.2" stroke-linecap="round"${dash}/>`;
      } else {
        out += `<line x1="30" y1="62" x2="70" y2="62" stroke="${ink}" stroke-width="3" stroke-linecap="round"/>`
          + `<line x1="39" y1="70" x2="61" y2="70" stroke="${ink}" stroke-width="2.4" stroke-linecap="round"/>`;
      }
      break;
    case 'late_night':
      if (!isSub) {
        out += `<path d="M58.5,24.5 C34,26.5 23.5,51.5 35,67.5 C46.5,80.5 69.5,78 75,61 C53.5,65.5 40.5,52 44,38 C46.5,30 51.5,26.5 58.5,24.5 Z" fill="${isSil ? 'none' : ink}" stroke="${isSil ? ink : 'none'}" stroke-width="2"${dash}/>`;
      } else {
        out += spark4(65, 37, 8, ink);
      }
      break;
    case 'before_dawn':
      if (!isSub) {
        out += `<circle cx="50" cy="50" r="22.5" fill="none" stroke="${ink}" stroke-width="3.2"${dash}/>`
          + spark4(50, 49, 12.5, isSil ? 'none' : ink, isSil ? ` stroke="${ink}" stroke-width="1.8"${dash}` : '');
      } else {
        out += spark4(50, 49, 6.2, ink)
          + `<circle cx="35" cy="36.5" r="2.6" fill="${ink}"/>`
          + `<circle cx="65" cy="63.5" r="2.1" fill="${ink}"/>`;
      }
      break;
    case 'cross_midnight':
      // 双色套印代表作：左环主墨（铁胆靛紫）、右环朱砂叠印！
      if (!isSub) {
        out += `<circle cx="41.5" cy="50" r="14.5" fill="none" stroke="${ink}" stroke-width="4.6"${dash}/>`;
        if (isSil) {
          out += `<circle cx="58.5" cy="50" r="14.5" fill="none" stroke="${ink}" stroke-width="2.6"${dash}/>`;
        }
      } else {
        out += `<circle cx="58.5" cy="50" r="14.5" fill="none" stroke="${ink}" stroke-width="4.6"/>`
          + spark4(50, 50, 7.2, ink);
      }
      break;
    case 'ignite':
      if (!isSub) {
        out += `<path d="M50,24 L73,67 L50,55.5 L27,67 Z" fill="${isSil ? 'none' : ink}" stroke="${isSil ? ink : 'none'}" stroke-width="2"${dash}/>`;
      } else {
        out += spark4(50, 46, 5.2, ink);
      }
      break;
    case 'focus':
      if (!isSub) {
        out += `<circle cx="50" cy="50" r="19.5" fill="none" stroke="${ink}" stroke-width="4"${dash}/>`;
        if (!isSil) out += `<circle cx="50" cy="50" r="6" fill="${ink}"/>`;
      } else {
        out += `<line x1="50" y1="22" x2="50" y2="33" stroke="${ink}" stroke-width="3.2" stroke-linecap="round"/>`
          + `<line x1="50" y1="67" x2="50" y2="78" stroke="${ink}" stroke-width="3.2" stroke-linecap="round"/>`
          + `<line x1="22" y1="50" x2="33" y2="50" stroke="${ink}" stroke-width="3.2" stroke-linecap="round"/>`
          + `<line x1="67" y1="50" x2="78" y2="50" stroke="${ink}" stroke-width="3.2" stroke-linecap="round"/>`
          + `<circle cx="50" cy="50" r="5.5" fill="${ink}"/>`;
      }
      break;
    case 'immersion':
      if (!isSub) {
        out += `<path d="M71.5,62.5 A25,25 0 0 1 28.5,62.5" fill="none" stroke="${ink}" stroke-width="4.2" stroke-linecap="round"${dash}/>`
          + `<path d="M28.5,37.5 A25,25 0 0 1 71.5,37.5" fill="none" stroke="${ink}" stroke-width="4.2" stroke-linecap="round"${dash}/>`;
      } else {
        out += `<circle cx="50" cy="50" r="14.5" fill="none" stroke="${ink}" stroke-width="3.8"/>`
          + `<circle cx="50" cy="50" r="5.2" fill="${ink}"/>`;
      }
      break;
    case 'deep_flow':
      if (!isSub) {
        out += `<path d="M50,50 C33,28.5 19.5,38.5 23,53.5 C26.5,68 41,63 50,50 C59,37 73.5,32 77,46.5 C80.5,61.5 67,71.5 50,50 Z" fill="none" stroke="${ink}" stroke-width="${(4.6 * sw).toFixed(1)}" stroke-linecap="round" stroke-linejoin="round"${dash}/>`;
      } else {
        out += `<circle cx="34" cy="50" r="4.6" fill="${ink}"/>`
          + `<circle cx="66" cy="50" r="4.6" fill="${ink}"/>`;
      }
      break;
    case 'tide':
      if (!isSub) {
        out += `<path d="M25,38 C37.5,29 45.5,47 57.5,38 C65.5,32 71.5,42 75,38" fill="none" stroke="${ink}" stroke-width="3.5" stroke-linecap="round"${dash}/>`
          + `<path d="M25,62 C37.5,53 45.5,71 57.5,62 C65.5,56 71.5,66 75,62" fill="none" stroke="${ink}" stroke-width="3.5" stroke-linecap="round"${dash}/>`;
      } else {
        out += `<path d="M25,50 C37.5,41 45.5,59 57.5,50 C65.5,44 71.5,54 75,50" fill="none" stroke="${ink}" stroke-width="4.2" stroke-linecap="round"/>`;
      }
      break;
    case 'polar_day':
      if (!isSub) {
        for (let k = 0; k < 12; k++) {
          const a = (k * Math.PI) / 6;
          const inner = k % 2 === 0 ? 15.5 : 17.5;
          const outer = k % 2 === 0 ? 29.5 : 24.5;
          out += `<line x1="${(50 + Math.cos(a) * inner).toFixed(2)}" y1="${(50 + Math.sin(a) * inner).toFixed(2)}" x2="${(50 + Math.cos(a) * outer).toFixed(2)}" y2="${(50 + Math.sin(a) * outer).toFixed(2)}" stroke="${ink}" stroke-width="2.9" stroke-linecap="round"${dash}/>`;
        }
      } else {
        out += `<circle cx="50" cy="50" r="12" fill="none" stroke="${ink}" stroke-width="2.4"/>`
          + spark4(50, 50, 7.6, ink);
      }
      break;
    case 'tagged':
      if (!isSub) {
        out += `<path d="M30,27 L70,27 L70,72 L50,58.5 L30,72 Z" fill="none" stroke="${ink}" stroke-width="4.2" stroke-linejoin="round"${dash}/>`;
      } else {
        out += `<circle cx="50" cy="41.5" r="4.6" fill="${ink}"/>`;
      }
      break;
    case 'spectrum': {
      const hs = [24, 44, 58, 38, 28];
      hs.forEach((hPct, i) => {
        const x = 29 + i * 10.5;
        const hh = hPct * 0.74;
        const isAccent = i === 1 || i === 3;
        if ((!isSub && !isAccent) || (isSub && isAccent) || isSil) {
          out += `<line x1="${x}" y1="${(50 - hh / 2).toFixed(1)}" x2="${x}" y2="${(50 + hh / 2).toFixed(1)}" stroke="${ink}" stroke-width="4.4" stroke-linecap="round"${dash}/>`;
        }
      });
      break;
    }
    case 'vigil':
      if (!isSub) {
        out += `<path d="M50,24.5 L75.5,50 L50,75.5 L24.5,50 Z" fill="none" stroke="${ink}" stroke-width="4.2" stroke-linejoin="round"${dash}/>`;
      } else {
        out += `<circle cx="50" cy="50" r="7.5" fill="${ink}"/>`;
      }
      break;
    case 'candor':
      if (!isSub) {
        out += `<circle cx="50" cy="50" r="20.5" fill="none" stroke="${ink}" stroke-width="2.8" opacity="${isSil ? 0.65 : 0.48}"${dash}/>`
          + `<path d="M50,50 L32,35 A23.5,23.5 0 1 1 58.5,72 Z" fill="${isSil ? 'none' : ink}" stroke="${isSil ? ink : 'none'}" stroke-width="2"${dash}/>`;
      } else {
        out += `<path d="M50,50 L32,35 A23.5,23.5 0 0 0 58.5,72 Z" fill="none" stroke="${ink}" stroke-width="2.4"/>`;
      }
      break;
    case 'seal':
      if (!isSub) {
        out += `<rect x="28" y="28" width="44" height="44" rx="6" fill="none" stroke="${ink}" stroke-width="3.8"${dash}/>`;
      } else {
        out += `<path d="M36.5,50.5 L46,60 L64,40" fill="none" stroke="${ink}" stroke-width="4.8" stroke-linecap="round" stroke-linejoin="round"/>`;
      }
      break;
    case 'unbroken':
      if (!isSub) {
        out += `<circle cx="32.5" cy="50" r="8.2" fill="none" stroke="${ink}" stroke-width="3.8"${dash}/>`
          + `<circle cx="67.5" cy="50" r="8.2" fill="none" stroke="${ink}" stroke-width="3.8"${dash}/>`
          + `<circle cx="50" cy="50" r="9.6" fill="none" stroke="${ink}" stroke-width="4.2"${dash}/>`;
      } else {
        out += `<line x1="36" y1="50" x2="64" y2="50" stroke="${ink}" stroke-width="3.6" stroke-linecap="round"/>`;
      }
      break;
    case 'h10':
      if (!isSub) {
        out += `<rect x="34.5" y="25" width="31" height="50" rx="5" fill="none" stroke="${ink}" stroke-width="4"${dash}/>`;
      } else {
        out += `<line x1="41" y1="50" x2="59" y2="50" stroke="${ink}" stroke-width="4.4" stroke-linecap="round"/>`;
      }
      break;
    case 'h30':
      if (!isSub) {
        out += `<rect x="31" y="23" width="38" height="54" rx="5" fill="none" stroke="${ink}" stroke-width="4"${dash}/>`;
      } else {
        out += `<line x1="39" y1="38.5" x2="61" y2="38.5" stroke="${ink}" stroke-width="3.6" stroke-linecap="round"/>`
          + `<line x1="39" y1="50" x2="61" y2="50" stroke="${ink}" stroke-width="3.9" stroke-linecap="round"/>`
          + `<line x1="39" y1="61.5" x2="61" y2="61.5" stroke="${ink}" stroke-width="3.6" stroke-linecap="round"/>`;
      }
      break;
    case 'h100': {
      const hex = regularPoly(50, 50, 23, 6, -30);
      if (!isSub) {
        out += `<polygon points="${hex}" fill="none" stroke="${ink}" stroke-width="4.4" stroke-linejoin="round"${dash}/>`;
      } else {
        out += spark4(50, 50, 11.5, ink);
      }
      break;
    }
    case 'both_ends':
      if (!isSub) {
        out += `<path d="M40.5,73.5 A25.5,25.5 0 0 1 40.5,26.5" fill="none" stroke="${ink}" stroke-width="4.2" stroke-linecap="round"${dash}/>`
          + `<path d="M59.5,26.5 A25.5,25.5 0 0 1 59.5,73.5" fill="none" stroke="${ink}" stroke-width="4.2" stroke-linecap="round"${dash}/>`;
      } else {
        out += spark4(50, 50, 6.8, ink);
      }
      break;
    case 'weekend_glow':
      if (!isSub) {
        out += `<rect x="32.5" y="32.5" width="35" height="35" rx="5" transform="rotate(45 50 50)" fill="none" stroke="${ink}" stroke-width="4.2"${dash}/>`;
      } else {
        out += `<rect x="40" y="40" width="20" height="20" rx="3" transform="rotate(45 50 50)" fill="${ink}"/>`;
      }
      break;
    default:
      if (!isSub) {
        out += `<circle cx="50" cy="50" r="24" fill="none" stroke="${ink}" stroke-width="3.6"${dash}/>`
          + `<g transform="rotate(45 50 50)">${spark4(50, 50, 13, isSil ? 'none' : ink, isSil ? ` stroke="${ink}" stroke-width="1.6"${dash}` : '')}</g>`;
      } else {
        out += spark4(50, 50, 11, ink);
      }
      break;
  }

  return out;
}

/** 仅用于单色非镀层时补充原本归属副版的关键线条，确保每个图形完整。 */
export function buildCompleteSingleInkGlyph(id, ink, isSil) {
  return buildStampGlyph(id, ink, isSil ? 'ghost' : 'primary')
    + (isSil ? '' : buildStampGlyph(id, ink, 'overprint'));
}

export function svgDoc(innerMarkup) {
  return `<svg viewBox="0 0 100 100" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">${innerMarkup}</svg>`;
}
