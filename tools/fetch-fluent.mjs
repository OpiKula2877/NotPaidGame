// Downloads the images listed in art/fluent.txt (Microsoft Fluent Emoji, MIT licence).
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const art = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../art');
const list = fs.readFileSync(path.join(art, 'fluent.txt'), 'utf8').split(/\r?\n/)
  .filter((l) => l.includes('=') && !l.startsWith('#')).map((l) => l.split('='));
const queue = list.filter(([alias]) => !fs.existsSync(path.join(art, 'fluent', alias + '.svg')));
async function worker() {
  for (let job; (job = queue.shift());) {
    const [alias, folder] = job;
    const file = folder.toLowerCase().replaceAll(' ', '_');
    const url = `https://cdn.jsdelivr.net/gh/microsoft/fluentui-emoji@main/assets/${encodeURIComponent(folder)}/Color/${file}_color.svg`;
    const r = await fetch(url, { signal: AbortSignal.timeout(20000) }).catch(() => null);
    if (r?.ok) fs.writeFileSync(path.join(art, 'fluent', alias + '.svg'), Buffer.from(await r.arrayBuffer()));
    else console.log('missing', alias, folder, r?.status);
  }
}
await Promise.all(Array.from({ length: 10 }, worker));
