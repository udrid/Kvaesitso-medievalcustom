// Shared pieces for the T26 Home drawings. Uses the launcher's real orb pictures, fonts and weekday art.
const fs = require('fs'), path = require('path');
const root = path.resolve(__dirname, '../../..'), res = root + '/app/ui/src/main/res/';
const url = p => 'file:///' + p.replace(/\\/g, '/');
const hdr = fs.readFileSync(root + '/docs/design/T4-header.html', 'utf8');
const a = hdr.indexOf("var G='#c9a55a'"), b = hdr.indexOf('var DAYS=[');
const art = new Function(hdr.slice(a, b) + ';return {medallion:medallion,rule:rule};')();
const orbImg = n => url(res + 'drawable-nodpi/medieval_orb_' + n + '.webp');

const I = {
  x: '<path d="M3 14c3-1 5-3 6-6 2 1 4 1 6 0l5 3-4 1c0 4-3 7-8 7H6l2-3-5-2z"/>',
  discord: '<path d="M6 7h9v10a3 3 0 0 1-3 3H9a3 3 0 0 1-3-3V7z"/><path d="M15 9h2a2 2 0 0 1 0 5h-2"/>',
  youtube: '<circle cx="12" cy="12" r="9"/><path d="M10 8.5l5 3.5-5 3.5z"/>',
  msg: '<path d="M4 6h16v12H4z"/><path d="M4 7l8 6 8-6"/>',
  phone: '<path d="M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a1 1 0 0 1-1 1A15 15 0 0 1 4 5a1 1 0 0 1 1-1z"/>',
  cam: '<path d="M3 8h4l2-3h6l2 3h4v11H3z"/><circle cx="12" cy="13" r="3.5"/>',
  road: '<circle cx="12" cy="12" r="9"/><path d="M15.5 8.5l-2 5-5 2 2-5z"/>',
  smith: '<path d="M12 3v18M7 8h10M9 21h6"/>',
  quill: '<path d="M20 4c-9 0-14 5-14 12l-2 4 4-2c7 0 12-5 12-14z"/><path d="M8 16c3-4 6-7 9-9"/>',
};
const ic = (k, s, c, w = 1.6) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="${c}" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round">${I[k]}</svg>`;
const at = (x, y, w, h, s, css = '') => `<div style="position:absolute;left:${x}px;top:${y}px;${w ? `width:${w}px;` : ''}${h ? `height:${h}px;` : ''}${css}">${s}</div>`;

/** The orb at cx,cy with ring radius R; o holds the ring's metal, lettering and halo. */
function orb(cx, cy, R, o) {
  const r = R * 62 / 86, band = R * 74.2 / 86, fs = R * 12 / 86;
  const ph = ['NOSCE TE IPSUM', 'SAPERE AUDE', 'LUX ET VERITAS'];
  const arc = i => {
    const c = -90 + 120 * i, half = 51, rad = d => d * Math.PI / 180, low = Math.sin(rad(c)) > 0.01;
    const rr = low ? band + fs * .36 : band - fs * .36, s = low ? c + half : c - half, e = low ? c - half : c + half;
    const P = d => `${(rr * Math.cos(rad(d))).toFixed(2)} ${(rr * Math.sin(rad(d))).toFixed(2)}`;
    return `<path id="${o.id}a${i}" d="M${P(s)}A${rr} ${rr} 0 0 ${low ? 0 : 1} ${P(e)}" fill="none"/>`;
  };
  const len = 2 * Math.PI * band * 102 / 360;
  const txt = (c, dy) => ph.map((t, i) => `<text transform="translate(0 ${dy})" font-family="Cinzel" font-weight="700" font-size="${fs}" fill="${c}"><textPath href="#${o.id}a${i}" startOffset="1.5%" textLength="${len * .95}" lengthAdjust="spacing">${t}</textPath></text>`).join('');
  const cross = [-30, 90, 210].map(d => `<g transform="rotate(${d}) translate(${band} 0)"><path d="M0 0L-1.7-4.3H1.7ZM0 0L-1.7 4.3H1.7ZM0 0L-4.3-1.7V1.7ZM0 0L4.3-1.7V1.7Z" fill="${o.ink}"/></g>`).join('');
  const img = n => `<img src="${orbImg(n)}" style="position:absolute;inset:0;width:100%;height:100%;${n == 'glass' ? 'mix-blend-mode:screen' : ''}">`;
  return at(cx - R - 70, cy - R - 70, 2 * R + 140, 2 * R + 140, '', `border-radius:50%;background:${o.halo};mix-blend-mode:${o.blend || 'screen'}`) +
    at(cx - R - 6, cy - R - 6, 2 * R + 12, 2 * R + 12, `<svg width="100%" height="100%" viewBox="${-R - 6} ${-R - 6} ${2 * R + 12} ${2 * R + 12}" style="overflow:visible;display:block"><defs>${[0, 1, 2].map(arc).join('')}
 <linearGradient id="${o.id}m" x1="0" y1="0" x2=".7" y2="1"><stop offset="0" stop-color="${o.m1}"/><stop offset=".45" stop-color="${o.m2}"/><stop offset="1" stop-color="${o.m3}"/></linearGradient></defs>
 <circle r="${(R + r) / 2}" fill="none" stroke="${o.band}" stroke-width="${R - r}"/>
 <circle r="${R}" fill="none" stroke="url(#${o.id}m)" stroke-width="2.6"/><circle r="${R - 4}" fill="none" stroke="${o.m3}" stroke-width=".7"/>
 ${o.ticks ? Array.from({ length: 72 }, (_, i) => `<path d="M${R + 1.5} 0H${R + (i % 6 ? 4 : 6.5)}" transform="rotate(${i * 5})" stroke="${o.m2}" stroke-width=".9"/>`).join('') : ''}
 ${txt(o.lo, .9)}${txt(o.ink, 0)}${cross}</svg>`) +
    at(cx - r, cy - r, 2 * r, 2 * r, img('smoke') + img('glass') + img('setting'), `border-radius:50%;overflow:hidden;isolation:isolate;box-shadow:${o.shadow || '0 6px 18px rgba(0,0,0,.7)'}`);
}

const waxPath = 'M30 2.5c6 0 8 3 13 5s9 4 10.5 10 4 7 4 14-3 9-5 14-6 9-12 10-9 3.5-15 2.5-10-3-14-8-7-9-7-15 2-9 5-14 6-9 10-11 6-7.5 10.5-7.5z';
let wid = 0;
/** A pressed wax seal: the light comes from the orb above it. */
function wax(k, s) {
  const n = 'w' + (++wid) + 'x' + Math.random().toString(36).slice(2, 6);
  return `<div style="position:relative;width:${s}px;height:${s}px"><svg width="${s}" height="${s}" viewBox="0 0 60 60" style="position:absolute;inset:0;overflow:visible;filter:drop-shadow(0 3px 4px rgba(0,0,0,.6))"><defs>
 <radialGradient id="${n}" cx=".42" cy=".2" r=".95"><stop offset="0" stop-color="#a8302a"/><stop offset=".5" stop-color="#701813"/><stop offset="1" stop-color="#330907"/></radialGradient>
 <linearGradient id="${n}d" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2a0705"/><stop offset=".35" stop-color="#58120e"/><stop offset="1" stop-color="#7c1d17"/></linearGradient>
 <filter id="${n}f" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur in="SourceAlpha" stdDeviation="2.4" result="b"/><feTurbulence type="fractalNoise" baseFrequency=".09" numOctaves="2" seed="${(wid % 4) * 3 + 2}" result="t"/><feColorMatrix in="t" values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 .5 0 0 0 0" result="ta"/><feComposite in="b" in2="ta" operator="arithmetic" k2="1" k3=".22" result="h"/><feSpecularLighting in="h" surfaceScale="4.5" specularConstant=".5" specularExponent="30" lighting-color="#ff9a6c" result="s"><feDistantLight azimuth="262" elevation="42"/></feSpecularLighting><feComposite in="s" in2="SourceAlpha" operator="in" result="s2"/><feMerge><feMergeNode in="SourceGraphic"/><feMergeNode in="s2"/></feMerge></filter></defs>
 <path d="${waxPath}" fill="url(#${n})" filter="url(#${n}f)"/><circle cx="30" cy="30.5" r="19.5" fill="url(#${n}d)"/><path d="M11 33a19.5 19.5 0 0 0 38 0" fill="none" stroke="#e8836a" stroke-opacity=".5" stroke-width="1"/><path d="M11.5 26a19.5 19.5 0 0 1 37 0" fill="none" stroke="#160302" stroke-opacity=".8" stroke-width="1.6"/><circle cx="30" cy="30.5" r="16.5" fill="none" stroke="#d98a6a" stroke-opacity=".35" stroke-width=".7" stroke-dasharray=".5 2.2" stroke-linecap="round"/></svg>
 <div style="position:absolute;inset:0;display:flex;align-items:center;justify-content:center;filter:drop-shadow(0 1px 0 #2a0604)">${ic(k, s * .42, '#f6dfbd', 1.7)}</div></div>`;
}
const dock = (x0, step, y, s, ink, shadow = '') => [['phone', 'Herald'], ['cam', 'Portrait'], ['road', 'Road'], ['smith', 'Smithy']].map((d, i) => at(x0 + i * step, y, 74, 90, `<div style="display:flex;justify-content:center">${wax(d[0], s)}</div><div style="text-align:center;font-size:15.5px;line-height:1;margin-top:4px;color:${ink};${shadow}">${d[1]}</div>`)).join('');

let cid = 0;
const coin = (x, y) => { const n = 'co' + (++cid) + Math.random().toString(36).slice(2, 6); return at(x, y, 46, 46, `<svg width="46" height="46" viewBox="0 0 46 46" style="filter:drop-shadow(0 2px 3px rgba(0,0,0,.6))"><defs><radialGradient id="${n}" cx=".42" cy=".28" r=".95"><stop offset="0" stop-color="#fdebb8"/><stop offset=".48" stop-color="#c4923e"/><stop offset="1" stop-color="#5f4116"/></radialGradient></defs><circle cx="23" cy="23" r="21.5" fill="url(#${n})" stroke="#8a6224" stroke-width="1"/><circle cx="23" cy="23" r="17" fill="none" stroke="#4a300c" stroke-width="1.3" stroke-dasharray=".1 3" stroke-linecap="round"/><path d="M23 13.5v19M16.5 18h13M16.5 28h13" stroke="#f9e2a4" stroke-width="2.2" stroke-linecap="round" transform="translate(.6 .9)" opacity=".6"/><path d="M23 13.5v19M16.5 18h13M16.5 28h13" stroke="#3c2608" stroke-width="2.2" stroke-linecap="round"/></svg>`); };
/** Total (hidden until the coin is tapped) and the next bill. */
const treasury = (x, y, w, o) => coin(x, y) +
  at(x + 58, y + 2, 120, 44, `<div style="font-size:15.5px;line-height:1;color:${o.sub}">In hand</div><div class="c" style="font-size:25px;line-height:1;margin-top:6px;color:${o.ink};letter-spacing:.12em">••••</div>`) +
  at(x + w - 170, y + 2, 170, 44, `<div style="font-size:15.5px;line-height:1;color:${o.sub}">Next due, Friday</div><div style="font-size:22px;line-height:1;margin-top:6px;color:${o.ink};white-space:nowrap">Lantern oil <span class="c" style="font-size:18px;color:${o.gold}">~$12</span></div>`, 'text-align:right');
const badge = (n, r = -4, t = -5) => n ? `<div class="c" style="position:absolute;right:${r}px;top:${t}px;min-width:22px;height:22px;border-radius:11px;background:#b02c20;color:#fff3dc;font-size:13px;display:flex;align-items:center;justify-content:center;box-shadow:0 1px 4px rgba(0,0,0,.8)">${n}</div>` : '';

/** The weekday header that is on the phone now, slightly larger. */
function header(o) {
  const map = s => o.map ? s.replace(/#[0-9a-f]{6}/g, h => o.map[h] || h) : s;
  return at(24, 38, 0, 0, `<span style="display:inline-block;font-family:UnifrakturMaguntia;font-size:74px;line-height:1;color:transparent;background:linear-gradient(168deg,${o.cap});-webkit-background-clip:text;-webkit-text-stroke:1.4px ${o.capEdge};paint-order:stroke fill;filter:drop-shadow(1px 2px 0 ${o.capSh})">W</span>`, 'white-space:nowrap') +
    at(105, 48, 0, 0, `<span style="font-family:UnifrakturMaguntia;font-size:32px;line-height:1;color:${o.ink}">ednesday</span>`) +
    at(106, 89, 0, 0, `<span style="font-size:17px;line-height:1;color:${o.sub};white-space:nowrap">16th December</span>`) +
    at(230, 44, 76, 61, map(art.medallion('mercury'))) +
    at(290, 44, 78, 0, `<div style="font-size:31px;line-height:1;color:${o.ink}">8:20</div><div style="font-size:16px;line-height:1;margin-top:8px;color:${o.sub};white-space:nowrap">41° Clear</div>`, 'text-align:right') +
    at(22, 116, 346, 14, map(art.rule('mercury')));
}
const LED = [['Sun', 'Market day'], ['Mon', 'Candles due, $5']];
const DIS = [['Claude', 'Three designs are ready.', '8:19'], ['Discord', 'Three new messages', '8:02']];
const tex = (id, f) => `<svg width="390" height="844" style="position:absolute;inset:0"><filter id="${id}" x="0" y="0" width="100%" height="100%" color-interpolation-filters="sRGB">${f}</filter><rect width="390" height="844" filter="url(#${id})"/></svg>`;
const ledger = (x, y, w, dy, o) => LED.map((r, i) => at(x, y + i * dy, w, 24, `<span style="width:52px;font-size:19px;color:${o.gold}">${r[0]}</span><span style="font-size:19px;color:${o.ink}">${r[1]}</span>`, 'display:flex;align-items:baseline;line-height:1.1')).join('');
const dispatches = (x, y, w, dy, o) => DIS.map((r, i) => at(x, y + i * dy, w, 24, `<span style="font-size:18px;color:${o.gold};width:72px">${r[0]}</span><span style="font-size:18px;color:${o.ink};flex:1;white-space:nowrap">${r[1]}</span><span style="font-size:15px;color:${o.sub}">${r[2]}</span>`, 'display:flex;align-items:baseline;line-height:1.1')).join('');
const command = (x, y, w, h, o, css = '') => at(x, y, w, h, `${ic('quill', 21, o.gold, 1.7)}<span style="font-size:19px;font-style:italic;color:${o.sub};margin-left:12px">Command the Oracle…</span>`, 'display:flex;align-items:center;' + css);

const FONT = `@font-face{font-family:Cinzel;src:url("${url(res + 'font/cinzel_variable.ttf')}");font-weight:400 900}
@font-face{font-family:Fell;src:url("${url(res + 'font/imfellenglish_regular.ttf')}")}
@font-face{font-family:Fell;src:url("${url(res + 'font/imfellenglish_italic.ttf')}");font-style:italic}
@font-face{font-family:Cook;src:url("${url(res + 'font/unifrakturcook_bold.ttf')}");font-weight:700}
@font-face{font-family:UnifrakturMaguntia;src:url("${url(res + 'font/unifrakturmaguntia_book.ttf')}")}
*{box-sizing:border-box}body{margin:0;background:#050403}.s{position:relative;width:390px;height:844px;overflow:hidden;font-family:Fell,serif}
.c{font-family:Cinzel,serif;font-weight:700}.med{width:100%;height:100%;display:block}.rule{display:block}`;
module.exports = { ic, at, orb, wax, dock, coin, treasury, badge, header, tex, ledger, dispatches, command, FONT };
