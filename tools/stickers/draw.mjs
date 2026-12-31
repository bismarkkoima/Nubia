// Draws the flat sticker packs from code: signs, letters, pixels and paper. tools/stickers3d renders the others.
// No picture, photo or existing sticker is used as a source.
//   npm install playwright, and @fontsource/<name> for each name in FONTS below
//   node draw.mjs <folder with node_modules> ../../app/src/main/assets/stickers [sheet.png]
import { createRequire } from 'node:module'
import { readFileSync, writeFileSync, mkdirSync, rmSync, readdirSync } from 'node:fs'
import { join, resolve } from 'node:path'
import { defs } from './kit.mjs'
import { packs } from './packs.mjs'

const [modules, out, sheet] = process.argv.slice(2)
const FONTS = { shrikhand: 'Shrikhand', monoton: 'Monoton', 'press-start-2p': 'Press Start 2P', pacifico: 'Pacifico', bungee: 'Bungee', 'titan-one': 'Titan One', bangers: 'Bangers', orbitron: 'Orbitron:900', chango: 'Chango', 'abril-fatface': 'Abril Fatface', rye: 'Rye', 'alfa-slab-one': 'Alfa Slab One', righteous: 'Righteous', lobster: 'Lobster', anton: 'Anton', limelight: 'Limelight', vt323: 'VT323', fredoka: 'Fredoka:700' }
const SIZE = 640

const css = Object.entries(FONTS).map(([dir, spec]) => {
  const [name, weight = '400'] = spec.split(':')
  const data = readFileSync(join(resolve(modules), 'node_modules/@fontsource', dir, 'files', `${dir}-latin-${weight}-normal.woff2`)).toString('base64')
  return `@font-face{font-family:"${name}";src:url(data:font/woff2;base64,${data})}`
}).join('')

const slug = s => s.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '')
const jobs = [], index = []
for (const p of packs()) {
  const dir = slug(p.name)
  index.push(`# ${p.name}\t${p.years}`)
  for (const [label, svg] of Object.entries(p.items)) {
    const id = `${dir}/${p.key ? p.key(label) : slug(label)}`
    index.push(`${id}\t${label}`)
    jobs.push({ id, svg })
  }
}
if (new Set(jobs.map(j => j.id)).size !== jobs.length) throw new Error('two stickers share an id')

const { chromium } = createRequire(import.meta.url)('playwright')
const browser = await chromium.launch()
// Packs from tools/stickers3d stay in front; only the ones drawn here are replaced.
const mine = new Set(index.filter(l => l.startsWith('# ')).map(l => l.split('\t')[0]))
let kept = []
try { let keep = false; for (const l of readFileSync(join(out, 'index.txt'), 'utf8').split('\n').filter(Boolean)) { if (l.startsWith('# ')) keep = !mine.has(l.split('\t')[0]); if (keep) kept.push(l) } } catch { /* the first run */ }
for (const p of packs()) rmSync(join(out, slug(p.name)), { recursive: true, force: true })
const results = {}
await Promise.all(Array.from({ length: 3 }, async (_, w) => {
  const page = await browser.newPage({ viewport: { width: SIZE, height: SIZE } })
  await page.setContent(`<style>${css}body{margin:0;background:transparent}</style><div id="b"></div>`)
  await page.evaluate(names => Promise.all(names.map(n => document.fonts.load(`20px "${n}"`, 'Aa1'))), Object.values(FONTS).map(n => n.split(':')[0]))
  for (let i = w; i < jobs.length; i += 3) {
    const { id, svg } = jobs[i]
    await page.evaluate(s => { document.getElementById('b').innerHTML = s }, `<svg xmlns="http://www.w3.org/2000/svg" width="${SIZE}" height="${SIZE}" viewBox="-9 -9 218 218">${defs}${svg}</svg>`)
    const png = (await page.screenshot({ omitBackground: true })).toString('base64')
    // Trim the empty edge, then store as WebP.
    const r = await page.evaluate(async b64 => {
      const im = new Image(); im.src = 'data:image/png;base64,' + b64; await im.decode()
      const c = new OffscreenCanvas(im.width, im.height), x = c.getContext('2d'); x.drawImage(im, 0, 0)
      const d = x.getImageData(0, 0, c.width, c.height).data
      let l = c.width, t = c.height, r = 0, b = 0
      for (let j = 0; j < c.height; j++) for (let i = 0; i < c.width; i++) if (d[(j * c.width + i) * 4 + 3] > 6) { l = Math.min(l, i); r = Math.max(r, i + 1); t = Math.min(t, j); b = Math.max(b, j + 1) }
      const touches = l === 0 || t === 0 || r === c.width || b === c.height
      const o = new OffscreenCanvas(r - l, b - t); o.getContext('2d').drawImage(im, -l, -t)
      const a = new Uint8Array(await (await o.convertToBlob({ type: 'image/webp', quality: .84 })).arrayBuffer())
      let s = ''; for (const v of a) s += String.fromCharCode(v)
      return { data: btoa(s), touches }
    }, png)
    if (r.touches) console.log('touches the edge:', id)
    mkdirSync(join(out, id, '..'), { recursive: true })
    writeFileSync(join(out, id + '.webp'), Buffer.from(r.data, 'base64'))
    results[id] = r.data
  }
}))
writeFileSync(join(out, 'index.txt'), [...kept, ...index].join('\n') + '\n')

if (sheet) {
  const only = process.env.PACKS?.split(',')
  const page = await browser.newPage({ viewport: { width: 1560, height: 800 } })
  await page.setContent('<style>body{margin:0;background:#8d93a0;font:16px sans-serif}div{display:flex;flex-wrap:wrap}h3{margin:6px;width:100%}img{width:120px;height:120px;object-fit:contain;margin:5px}</style>' +
    index.map(l => l.startsWith('# ') ? { h: l } : l.split('\t')[0]).reduce((a, x) => { if (x.h) a.push([x.h]); else a.at(-1).push(x); return a }, []).filter(p => !only || only.includes(slug(p[0].slice(2).split('\t')[0])))
      .map(p => `<div><h3>${p[0]}</h3>${p.slice(1).map(i => `<img src="data:image/webp;base64,${results[i]}">`).join('')}</div>`).join(''))
  await page.screenshot({ path: sheet, fullPage: true })
}
await browser.close()
console.log(jobs.length, 'stickers')
