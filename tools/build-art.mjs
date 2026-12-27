// Converts the drawings in art/ and tools/*.mjs to WebP sprites for the app.
// Run: cd tools && npm install && npm run art
import sharp from 'sharp';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { heads, headWithoutFace, characterSprites } from './characters.mjs';
import { props } from './props.mjs';
import { backgrounds } from './backgrounds.mjs';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const out = path.join(root, 'app/src/main/res/drawable-nodpi');
const only = process.argv[2]; // optional name filter for quick iterations
fs.mkdirSync(out, { recursive: true });
if (!only) for (const f of fs.readdirSync(out)) if (f.endsWith('.webp')) fs.unlinkSync(path.join(out, f));

const svg = (p) => fs.readFileSync(path.join(root, 'art', p), 'utf8');
const raster = (text, w) => {
  const declared = Number(/width="([\d.]+)"/.exec(text)[1]);
  return sharp(Buffer.from(text), { density: Math.min(2400, Math.max(20, (72 * w) / declared)), limitInputPixels: false }).resize({ width: Math.round(w) });
};
const jobs = [];
const add = (name, make, quality = 88) => {
  if (only && !new RegExp(only).test(name)) return;
  jobs.push(async () => (await make()).webp({ quality, alphaQuality: 95 }).toFile(path.join(out, name + '.webp')));
};

async function scene({ body, defs = '', decor = [] }, text) {
  const k = 1.1;
  const source = text ?? `<svg xmlns="http://www.w3.org/2000/svg" viewBox="-400 -200 2400 1400" width="2400" height="1400"><defs>${defs}</defs>${body}</svg>`;
  const base = await raster(source, 2400 * k).png().toBuffer();
  const layers = await Promise.all(decor.filter((d) => d[3] >= 1).map(async ([n, x, y, s, flip]) => {
    let img = sharp(await raster(svg(`fluent/${n}.svg`), s * k).png().toBuffer());
    if (flip) img = img.flop();
    return { input: await img.png().toBuffer(), left: Math.round((x + 400) * k), top: Math.round((y + 200) * k) };
  }));
  return sharp(base).composite(layers).removeAlpha();
}

const kitchenDecor = [['teapot', 130, 212, 120], ['honey', 262, 218, 112], ['plant', 385, 196, 134], ['pot', 215, 470, 150],
  ['tulip', 1130, 350, 100], ['tree', 1330, 240, 150], ['plant', -190, 455, 160], ['teapot', 1650, 480, 140]];
add('bg_kitchen', () => scene({ decor: kitchenDecor }, svg('own/kitchen.svg')));
for (const [n, b] of Object.entries(backgrounds)) add(`bg_${n}`, () => scene(b));

for (const [n, ranges] of Object.entries(heads)) add(`head_${n}`, () => raster(headWithoutFace(svg(`fluent/${n}.svg`), ranges), 900));
for (const [n, [s, w]] of Object.entries(characterSprites())) add(n, () => raster(s, w));
add('tail_fox', () => raster(svg('own/tail.svg'), 480));
add('hat_chef', () => raster(svg('own/hat.svg'), 480));
add('kitchen_table', () => raster(svg('own/table.svg'), 2400 * 1.1));
add('plate', () => raster(svg('own/plate.svg'), 600));
for (const [n, [s, w]] of Object.entries(props)) add(`p_${n}`, () => raster(s, w));

for (const f of fs.readdirSync(path.join(root, 'art/fluent')).filter((f) => f.endsWith('.svg'))) {
  const n = f.slice(0, -4);
  add(`i_${n}`, () => raster(svg(`fluent/${f}`), 420), 85);
}
add('ic_fox', async () => sharp({ create: { width: 432, height: 432, channels: 4, background: '#0000' } })
  .composite([{ input: await raster(svg('fluent/fox.svg'), 250).png().toBuffer() }]));

await Promise.all(Array.from({ length: 6 }, async () => { for (let j; (j = jobs.shift());) await j(); }));
const files = fs.readdirSync(out);
console.log(files.length, 'sprites,', Math.round(files.reduce((s, f) => s + fs.statSync(path.join(out, f)).size, 0) / 1024), 'kB');
