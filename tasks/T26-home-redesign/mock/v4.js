// 3b. Bound Book, calmer: same leather, brass corners and jewel orb; one inlaid page instead of four framed plates,
// no diamond, ticks, studs or dials. Text on leather sits on a darker burnished area.
const L = require('./lib'), { at, ic } = L;
const ink = '#f6ead0', sub = '#d6c298', gold = '#e6c379', o = { ink, sub, gold };
const defs = `<linearGradient id="br" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fbe3a4"/><stop offset=".3" stop-color="#c0934a"/><stop offset=".62" stop-color="#6d4b1d"/><stop offset="1" stop-color="#d8ae60"/></linearGradient><filter id="rel" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur in="SourceAlpha" stdDeviation=".8" result="b"/><feSpecularLighting in="b" surfaceScale="2.5" specularConstant=".6" specularExponent="16" lighting-color="#ffe9b8" result="s"><feDistantLight azimuth="235" elevation="40"/></feSpecularLighting><feComposite in="s" in2="SourceAlpha" operator="in" result="s2"/><feMerge><feMergeNode in="SourceGraphic"/><feMergeNode in="s2"/></feMerge></filter><radialGradient id="bf" cx=".5" cy=".3" r=".8"><stop offset="0" stop-color="#7a1f16"/><stop offset="1" stop-color="#260806"/></radialGradient>`;
const leather = (h, cy) => `<svg width="390" height="${h}" style="position:absolute;inset:0"><filter id="lea" x="0" y="0" width="100%" height="100%" color-interpolation-filters="sRGB"><feTurbulence type="turbulence" baseFrequency=".34 .38" numOctaves="3" seed="21" result="a"/><feColorMatrix in="a" values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 -1.5 -.5 0 0 1" result="h"/><feDiffuseLighting in="h" surfaceScale="1.15" diffuseConstant="1.1" lighting-color="#8c3323"><fePointLight x="195" y="${cy}" z="230"/></feDiffuseLighting></filter><rect width="390" height="${h}" filter="url(#lea)"/></svg>`;
const corner = (x, y, sx, sy) => `<g transform="translate(${x} ${y}) scale(${sx} ${sy})"><path d="M0 0H62C59 8 52 9 47 8C49 15 43 20 36 18C37 25 31 31 24 29C26 35 22 41 17 41C19 47 15 55 0 62Z" fill="url(#br)" filter="url(#rel)"/><path d="M9 9C20 8 29 11 31 17C32 22 26 24 23 21M9 9C8 20 11 29 17 31C22 32 24 26 21 23" fill="none" stroke="#3a2408" stroke-width="1.6" stroke-linecap="round"/></g>`;
const boss = (k, l, x, y, b) => at(x, y, 66, 92, `<svg width="66" height="66" viewBox="0 0 70 70" style="display:block;filter:drop-shadow(0 4px 5px rgba(0,0,0,.75));overflow:visible"><circle cx="35" cy="35" r="30" fill="url(#br)" filter="url(#rel)"/><circle cx="35" cy="35" r="26.5" fill="url(#bf)" stroke="#2a1806" stroke-width="1.6"/></svg><div style="position:absolute;left:0;top:18px;width:66px;display:flex;justify-content:center">${ic(k, 30, '#fff0cc', 1.7)}</div>${L.badge(b, -1, -2)}<div style="text-align:center;font-size:16.5px;line-height:1;margin:5px -8px 0;color:${ink};text-shadow:0 1px 3px #000,0 0 6px #000">${l}</div>`);
const vit = (n, v, x) => at(x, 459, 86, 20, `<span style="font-size:16.5px;color:${sub}">${n}</span><span class="c" style="font-size:16px;color:${ink};margin-left:7px">${v}</span>`, 'white-space:nowrap;line-height:1.1;text-shadow:0 1px 3px #000');
const head = (t, y) => at(36, y, 318, 22, `<span style="font-family:Cook;font-size:22px;line-height:1;color:${gold}">${t}</span>`);
const orbO = { id: 'o4', halo: 'radial-gradient(circle,rgba(255,120,50,.46) 0%,rgba(225,90,35,.22) 48%,rgba(190,70,30,0) 70%)', m1: '#fbe3a4', m2: '#c0934a', m3: '#7a5722', ink: '#ecca82', lo: '#000', band: 'rgba(14,6,4,.8)', shadow: '0 8px 20px #000' };
const home = () => leather(844, 322) +
  at(0, 0, 390, 844, '', 'background:radial-gradient(330px 430px at 195px 322px,rgba(40,8,4,.12) 0%,rgba(24,7,4,.58) 55%,rgba(12,5,3,.86) 100%)') +
  `<svg width="390" height="844" style="position:absolute;inset:0"><defs>${defs}</defs><rect x="9" y="31" width="372" height="804" fill="none" stroke="#0a0302" stroke-opacity=".7" stroke-width="3"/><rect x="9" y="31" width="372" height="804" fill="none" stroke="#c99a4e" stroke-opacity=".75" stroke-width="1.1"/>
 <rect x="20" y="500" width="350" height="232" fill="#0b0605" fill-opacity=".72"/><path d="M20 501.5H370" stroke="#000" stroke-opacity=".7" stroke-width="3"/><rect x="20" y="500" width="350" height="232" fill="none" stroke="#b98c42" stroke-opacity=".6" stroke-width="1"/>
 ${corner(6, 28, .55, .55)}${corner(384, 28, -.55, .55)}${corner(6, 838, .55, -.55)}${corner(384, 838, -.55, -.55)}</svg>` +
  L.header({ cap: '#ff7c66 0%,#cc4030 40%,#7e1c13 70%,#bd4030 100%', capEdge: '#f0cd80', capSh: '#170504', ink, sub }) +
  L.treasury(28, 146, 334, o) +
  L.orb(195, 326, 104, orbO) +
  boss('x', 'X', 20, 220) + boss('discord', 'Discord', 304, 220, 3) + boss('youtube', 'YouTube', 20, 340) + boss('msg', 'Messages', 304, 340, 2) +
  vit('Vigor', '45', 28) + vit('Stores', '75', 113) + vit('Wits', '31', 207) + vit('Heat', '91°', 287) +
  head("Today's ledger", 511) + L.ledger(36, 537, 318, 25, o) +
  L.command(36, 592, 318, 40, o) +
  `<svg width="390" height="844" style="position:absolute;inset:0;pointer-events:none"><path d="M36 592H354M36 633H354" stroke="#b98c42" stroke-opacity=".35"/></svg>` +
  head('Dispatches', 645) + L.dispatches(36, 671, 318, 25, o) +
  L.dock(23, 90, 739, 58, ink, 'text-shadow:0 1px 3px #000');
// The keyboard, as a page of the same book. Rows 54 px tall (big targets), ivory letters, oxblood Enter.
const kb = () => {
  const Y = 498, key = (x, y, w, t, c = {}) => at(x, y, w, 52, `<span style="font-size:${c.fs || 27}px;color:${c.col || '#fbf2dc'};line-height:1;font-family:${c.ff || 'Fell'}">${t}</span>`, `display:flex;align-items:center;justify-content:center;background:${c.bg || 'linear-gradient(#34201a,#22130f)'};box-shadow:0 2px 0 #050202,inset 0 1px 0 rgba(255,222,160,.22);border-radius:3px`);
  const row = (s, y, x0, w, g) => [...s].map((ch, i) => key(x0 + i * (w + g), y, w, ch)).join('');
  const hint = (s, y, x0, w, g) => [...s].map((ch, i) => at(x0 + i * (w + g) + w - 10, y + 3, 0, 0, `<span style="font-size:11px;color:${gold}">${ch}</span>`)).join('');
  const D = { bg: 'linear-gradient(#4a2e17,#2e1b0d)', col: gold }, sv = (d, s = 24) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" style="display:block">${d}</svg>`;
  const bub = (x, y, w, t, me) => at(x, y, w, 0, t, `padding:11px 16px;font:17px/1.3 Segoe UI,sans-serif;color:#e6e6e6;background:${me ? '#3b4a63' : '#2b2c2f'};border-radius:20px`);
  return at(0, 0, 390, 844, '', 'background:#18191b') + `<svg width="0" height="0"><defs>${defs}</defs></svg>` +
    at(24, 46, 340, 30, '<span style="font:22px Segoe UI,sans-serif;color:#e6e6e6">Any app</span>') +
    bub(20, 104, 262, 'You still coming by Saturday?') + bub(120, 168, 250, 'Yeah, probably around noon.', 1) + bub(20, 232, 208, 'Perfect, see you then.') +
    at(20, 434, 350, 46, '<span style="font:17px Segoe UI,sans-serif;color:#e6e6e6">Sounds good, I\'ll bring the</span><span style="width:2px;height:20px;background:#e6c379;margin-left:3px"></span>', 'display:flex;align-items:center;padding:0 18px;background:#2b2c2f;border-radius:23px') +
    `<div style="position:absolute;left:0;top:${Y - 8}px;width:390px;height:${852 - Y}px;overflow:hidden">${leather(392, 120)}</div>` +
    at(0, Y - 8, 390, 400, '', 'background:linear-gradient(rgba(10,4,3,.5),rgba(10,4,3,.62));border-top:1.5px solid #c0934a') +
    at(18, Y + 5, 28, 28, sv('<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5.5 11a6.5 6.5 0 0 0 13 0M12 17.500V21"/>', 27), `color:${gold}`) +
    ['food', 'cooler', 'truck'].map((t, i) => at(70 + i * 104, Y, 104, 38, `<span style="font-size:20px;color:${i == 1 ? gold : ink}">${t}</span>`, `display:flex;align-items:center;justify-content:center;${i ? 'border-left:1px solid rgba(201,154,78,.35)' : ''}`)).join('') +
    row('qwertyuiop', Y + 46, 6, 34.2, 4) + hint('1234567890', Y + 46, 6, 34.2, 4) +
    row('asdfghjkl', Y + 107, 25, 34.2, 4) +
    key(6, Y + 168, 50, sv('<path d="M12 4l8 9h-4.500v7h-7v-7H4z"/>'), D) + row('zxcvbnm', Y + 168, 63.2, 34.2, 4) + key(334, Y + 168, 50, sv('<path d="M9 6h11v12H9l-6-6z"/><path d="M12 10l4 4M16 10l-4 4"/>'), D) +
    key(6, Y + 229, 50, '123', { ...D, fs: 17 }) + key(60, Y + 229, 38, ',') + key(102, Y + 229, 186, '<span style="font-size:15px;letter-spacing:.06em;color:#d6c298">English</span>') + key(292, Y + 229, 38, '.') +
    key(334, Y + 229, 50, sv('<path d="M20 5v7a3 3 0 0 1-3 3H5M9 11l-4 4 4 4"/>'), { bg: 'linear-gradient(#a12c20,#661610)', col: '#ffeccb' }) +
    at(0, 816, 390, 4, '<div style="width:120px;height:4px;border-radius:2px;background:#d6c298;margin:0 auto"></div>');
};
module.exports = home; module.exports.kb = kb;
