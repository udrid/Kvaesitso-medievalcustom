// Builds the Home textures: a seamless greyscale leather tile (PNG) and wax.html with the four greyscale seals.
// node assets/make.js, then assets/wax.ps1 photographs the seals. The app tints both with the chosen colours.
const fs = require('fs'), path = require('path'), zlib = require('zlib');
const res = path.resolve(__dirname, '../../../app/ui/src/main/res/drawable-nodpi/');
const N = 512;
let seed = 21; const rnd = () => (seed = (seed * 1103515245 + 12345) & 0x7fffffff) / 0x7fffffff;
const noise = P => { const g = Array.from({ length: P * P }, () => { const a = rnd() * 6.2832; return [Math.cos(a), Math.sin(a)]; });
  const f = t => t * t * t * (t * (t * 6 - 15) + 10);
  return (x, y) => { const u = x / N * P, v = y / N * P, i = Math.floor(u), j = Math.floor(v), a = u - i, b = v - j;
    const d = (p, q) => { const k = g[((j + q) % P) * P + (i + p) % P]; return k[0] * (a - p) + k[1] * (b - q); };
    const m = (s, t, w) => s + (t - s) * w; return m(m(d(0, 0), d(1, 0), f(a)), m(d(0, 1), d(1, 1), f(a)), f(b)); }; };
const o = [[64, 1], [128, .5], [32, .35]].map(([p, w]) => [noise(p), w]);
const H = new Float64Array(N * N);
for (let y = 0; y < N; y++) for (let x = 0; x < N; x++) H[y * N + x] = -o.reduce((s, [f, w]) => s + Math.abs(f(x, y)) * w, 0);
const h = (x, y) => H[((y + N) % N) * N + (x + N) % N];
const raw = Buffer.alloc(N * (N + 1));
for (let y = 0; y < N; y++) { raw[y * (N + 1)] = 0; for (let x = 0; x < N; x++) {
  const gx = (h(x + 1, y) - h(x - 1, y)) * 2.6, gy = (h(x, y + 1) - h(x, y - 1)) * 2.6, l = Math.hypot(gx, gy, 1);
  const lit = (gx * .35 + gy * .5 + .79) / l; // light from above
  raw[y * (N + 1) + 1 + x] = Math.max(40, Math.min(255, 255 * (lit * .82 + .17) * (1 + h(x, y) * .25))) | 0; } }
const T = Array.from({ length: 256 }, (_, n) => { for (let k = 0; k < 8; k++) n = n & 1 ? 0xedb88320 ^ (n >>> 1) : n >>> 1; return n >>> 0; });
const crc = b => { let c = 0xffffffff; for (const x of b) c = T[(c ^ x) & 255] ^ (c >>> 8); return (c ^ 0xffffffff) >>> 0; };
const chunk = (t, d) => { const b = Buffer.concat([Buffer.from(t), d]), l = Buffer.alloc(4), c = Buffer.alloc(4); l.writeUInt32BE(d.length); c.writeUInt32BE(crc(b)); return Buffer.concat([l, b, c]); };
const ih = Buffer.alloc(13); ih.writeUInt32BE(N, 0); ih.writeUInt32BE(N, 4); ih[8] = 8; ih[9] = 0;
fs.writeFileSync(res + '/medieval_leather.png', Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', ih), chunk('IDAT', zlib.deflateSync(raw, { level: 9 })), chunk('IEND', Buffer.alloc(0))]));
const { wax } = require('../mock/lib');
// the seals without their icons (the app draws those)
const seals = [0, 1, 2, 3].map(() => wax('phone', 58).replace(/<div style="position:absolute;inset:0;display:flex[\s\S]*$/, '</div>'));
fs.writeFileSync(__dirname + '/wax.html', `<body style="margin:0;background:transparent"><div style="display:flex;filter:grayscale(1) brightness(2.6)">${seals.map(s => `<div style="width:66px;height:66px;padding:2px 4px 6px;box-sizing:border-box">${s}</div>`).join('')}</div>`);
