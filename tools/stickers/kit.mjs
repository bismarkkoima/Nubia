// Shapes and materials that the sticker packs are drawn with. Everything is on a 200 x 200 board.
let seed = 1
export const reseed = n => { seed = n }
export const rnd = () => { seed = (seed * 1664525 + 1013904223) % 4294967296; return seed / 4294967296 }
const f = n => +n.toFixed(2)

export const INK = '#1b1815'
export const ink = (w = 4, c = INK) => `stroke="${c}" stroke-width="${w}" stroke-linejoin="round" stroke-linecap="round"`
export const line = (d, w = 4, c = INK, x = '') => `<path d="${d}" fill="none" ${ink(w, c)} ${x}/>`
export const path = (d, fill, x = '') => `<path d="${d}" fill="${fill}" ${x}/>`
export const circ = (x, y, r, fill, e = '') => `<circle cx="${f(x)}" cy="${f(y)}" r="${f(r)}" fill="${fill}" ${e}/>`
export const oval = (x, y, rx, ry, fill, e = '') => `<ellipse cx="${x}" cy="${y}" rx="${rx}" ry="${ry}" fill="${fill}" ${e}/>`
export const rect = (x, y, w, h, fill, r = 0, e = '') => `<rect x="${f(x)}" y="${f(y)}" width="${f(w)}" height="${f(h)}" rx="${r}" fill="${fill}" ${e}/>`
export const text = (s, x, y, size, font, fill, e = '') =>
  `<text x="${x}" y="${y}" font-size="${size}" font-family="${font}" fill="${fill}" text-anchor="middle" ${e}>${String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;')}</text>`
export const g = (s, x = '') => `<g ${x}>${s}</g>`
export const at = (x, y, s, k = 1, r = 0) => `<g transform="translate(${f(x)} ${f(y)}) rotate(${f(r)}) scale(${k})">${s}</g>`
export const turn = (r, s, x = 100, y = 100) => `<g transform="rotate(${f(r)} ${x} ${y})">${s}</g>`
export const mirror = s => s + `<g transform="translate(200 0) scale(-1 1)">${s}</g>`
export const ring = (n, fn) => Array.from({ length: n }, (_, i) => fn(i * 360 / n, i)).join('')
export const many = (n, fn) => Array.from({ length: n }, (_, i) => fn(i)).join('')

export const star = (n = 5, R = 80, r = 38, x = 100, y = 100, a0 = -90) =>
  'M' + Array.from({ length: n * 2 }, (_, i) => { const a = (a0 + i * 180 / n) * Math.PI / 180, q = i % 2 ? r : R; return f(x + q * Math.cos(a)) + ' ' + f(y + q * Math.sin(a)) }).join('L') + 'Z'
export const heart = (k = 1, x = 100, y = 100) => {
  const p = [[0, 70], [-30, 42, -82, 12, -82, -28], [-82, -72, -22, -84, 0, -40], [22, -84, 82, -72, 82, -28], [82, 12, 30, 42, 0, 70]]
  return p.map((c, i) => (i ? 'C' : 'M') + c.map((v, j) => f(v * k + (j % 2 ? y : x))).join(' ')).join('') + 'Z'
}
export const twinkle = (x, y, r, fill = '#fff') => path(`M${x} ${y - r}Q${x} ${y} ${x + r} ${y}Q${x} ${y} ${x} ${y + r}Q${x} ${y} ${x - r} ${y}Q${x} ${y} ${x} ${y - r}Z`, fill)
export const scallop = (n, R, d, fill, x = 100, y = 100) => ring(n, a => circ(x + R * Math.cos(a * Math.PI / 180), y + R * Math.sin(a * Math.PI / 180), d, fill)) + circ(x, y, R, fill)
export const googly = (x, y, r = 9, dx = 2, dy = 2) => circ(x, y, r, '#fff', ink(1.5, '#777')) + circ(x + dx, y + dy, r * .55, '#111') + circ(x + dx - r * .2, y + dy - r * .25, r * .15, '#fff')
export const arcText = (s, R, up, size, font, fill, e = '', x = 100, y = 100) => {
  const id = 'arc' + (up ? 'u' : 'd') + R
  const d = up ? `M${x - R} ${y}A${R} ${R} 0 0 1 ${x + R} ${y}` : `M${x - R} ${y}A${R} ${R} 0 0 0 ${x + R} ${y}`
  return `<path id="${id}" d="${d}" fill="none"/><text font-size="${size}" font-family="${font}" fill="${fill}" text-anchor="middle" ${e}><textPath href="#${id}" startOffset="50%">${s}</textPath></text>`
}

let clips = 0
export const clip = (shape, s) => { const id = 'c' + clips++; return `<clipPath id="${id}">${shape}</clipPath><g clip-path="url(#${id})">${s}</g>` }
export const clipD = (d, s) => clip(`<path d="${d}"/>`, s)

/** Foil broken into small facets, whose colour drifts across the sticker as it did on vending-machine prisms. */
export const prism = (d, hue = 0, cell = 10, sat = 85) => {
  let s = ''
  for (let y = 0; y < 200; y += cell) for (let x = 0; x < 200; x += cell) {
    const c = k => `hsl(${f((hue + x * 1.5 + y * 1.1 + k * 26 + rnd() * 24) % 360)} ${sat}% ${f(56 + k * 9 + rnd() * 14)}%)`
    const m = `${x + cell / 2} ${y + cell / 2}`, a = `${x} ${y}`, b = `${x + cell} ${y}`, e = `${x + cell} ${y + cell}`, h = `${x} ${y + cell}`
    s += [[a, b, 2], [b, e, 0], [e, h, -1], [h, a, 1]].map(([p, q, k]) => { const v = c(k); return `<path d="M${p}L${q}L${m}Z" fill="${v}" stroke="${v}" stroke-width=".4"/>` }).join('')
  }
  return clipD(d, s + `<path d="M-20 60L60 -20L110 -20L-20 110Z" fill="#fff" opacity=".28"/><path d="M90 220L220 90L220 110L110 220Z" fill="#fff" opacity=".22"/>`)
}
export const glitter = (d, h, s = 85, l = 55, spread = 14) => clipD(d, rect(0, 0, 200, 200, `hsl(${h} ${s}% ${l - 12}%)`) + many(5200, () => {
  const v = rnd()
  return `<rect x="${f(rnd() * 200)}" y="${f(rnd() * 200)}" width="2.6" height="2.6" transform="rotate(${f(rnd() * 20)})" fill="${v > .95 ? '#fff' : `hsl(${f(h + (rnd() - .5) * spread * 2)} ${s}% ${f(l - 24 + rnd() * 48)}%)`}"/>`
}))
export const denim = (d, tone = 0) => clipD(d, rect(0, 0, 200, 200, `hsl(213 42% ${46 + tone}%)`) +
  many(170, i => `<path d="M${i * 2.4 - 200} 200L${i * 2.4} 0" stroke="hsl(212 45% ${f(58 + tone + rnd() * 16)}%)" stroke-width=".9"/>`) +
  many(130, i => `<path d="M${i * 1.6} 0V200" stroke="hsl(216 50% 24%)" stroke-width=".5" opacity=".35"/>`) + `<rect width="200" height="200" filter="url(#mottle)" opacity=".5"/>`)
export const stitch = (d, c = '#e9b35a', w = 2.4) => `<path d="${d}" fill="none" stroke="${c}" stroke-width="${w}" stroke-dasharray="7 4" stroke-linecap="round"/>`
export const halftone = (d, c, step = 7) => clipD(d, many(900, i => { const x = (i % 30) * step + (Math.floor(i / 30) % 2) * step / 2, y = Math.floor(i / 30) * step; return circ(x, y, Math.max(.2, step * .5 * (y / 200)), c) }))

/** Reads a picture made of characters. With [half], the right side mirrors the left. */
export const pixels = (rows, colors, half = false) => {
  const full = rows.map(r => half ? r + [...r].reverse().join('') : r)
  const w = Math.max(...full.map(r => r.length)), n = Math.max(w, full.length), c = Math.floor(192 / n), ox = (200 - w * c) / 2, oy = (200 - full.length * c) / 2
  let s = ''
  full.forEach((r, y) => [...r].forEach((k, x) => { if (colors[k]) s += `<rect x="${ox + x * c}" y="${oy + y * c}" width="${c + .15}" height="${c + .15}" fill="${colors[k]}" shape-rendering="crispEdges"/>` }))
  return s
}

const F = (id, body) => `<filter id="${id}" filterUnits="userSpaceOnUse" x="-10" y="-10" width="220" height="220" color-interpolation-filters="sRGB">${body}</filter>`
const shadow = (from, o = .38) => `<feGaussianBlur in="${from}" stdDeviation="1.5" result="sb"/><feOffset in="sb" dy="1.6" result="so"/><feFlood flood-color="#000" flood-opacity="${o}"/><feComposite in2="so" operator="in" result="sh"/>`
const grow = (sd, k) => `<feGaussianBlur in="SourceAlpha" stdDeviation="${sd}"/><feComponentTransfer result="big"><feFuncA type="linear" slope="16" intercept="${k}"/></feComponentTransfer>`
const linear = (id, stops, x = 'x1="0" y1="0" x2="0" y2="1"') => `<linearGradient id="${id}" ${x}>${stops.map(([o, c]) => `<stop offset="${o}" stop-color="${c}"/>`).join('')}</linearGradient>`

export const defs = `<defs>
${F('mottle', '<feTurbulence type="fractalNoise" baseFrequency=".09" numOctaves="4" seed="4"/><feColorMatrix values="0 0 0 0 .1  0 0 0 0 .15  0 0 0 0 .3  1.6 0 0 0 -.65"/>')}
${F('cut', grow(2.6, -1.3) + shadow('big') + '<feFlood flood-color="#fffdf8"/><feComposite in2="big" operator="in" result="w"/><feMerge><feMergeNode in="sh"/><feMergeNode in="w"/><feMergeNode in="SourceGraphic"/></feMerge>')}
${F('drop', shadow('SourceAlpha') + '<feMerge><feMergeNode in="sh"/><feMergeNode in="SourceGraphic"/></feMerge>')}
${F('worn', '<feTurbulence type="fractalNoise" baseFrequency=".32" numOctaves="3" seed="8"/><feColorMatrix values="0 0 0 0 0 0 0 0 0 0 0 0 0 0 0 9 0 0 0 -2.2" result="n"/><feComposite in="SourceGraphic" in2="n" operator="in"/>')}
${F('paper', '<feTurbulence type="fractalNoise" baseFrequency=".5" numOctaves="4" seed="3" result="n"/><feDiffuseLighting in="n" surfaceScale=".6" diffuseConstant="1.2" lighting-color="#fff" result="l"><feDistantLight azimuth="230" elevation="58"/></feDiffuseLighting><feBlend in="SourceGraphic" in2="l" mode="multiply"/><feComposite in2="SourceGraphic" operator="in" result="p"/>' + shadow('SourceAlpha') + '<feMerge><feMergeNode in="sh"/><feMergeNode in="p"/></feMerge>')}
${F('puffy', '<feGaussianBlur in="SourceAlpha" stdDeviation="6" result="h"/><feDiffuseLighting in="h" surfaceScale="13" diffuseConstant="1.22" lighting-color="#fff" result="d"><feDistantLight azimuth="235" elevation="56"/></feDiffuseLighting><feBlend in="SourceGraphic" in2="d" mode="multiply" result="m"/><feSpecularLighting in="h" surfaceScale="10" specularConstant=".85" specularExponent="30" lighting-color="#fff" result="sp"><feDistantLight azimuth="235" elevation="48"/></feSpecularLighting><feComposite in="sp" in2="m" operator="arithmetic" k2=".85" k3="1"/><feComposite in2="SourceAlpha" operator="in" result="p"/>' + shadow('SourceAlpha', .5) + '<feMerge><feMergeNode in="sh"/><feMergeNode in="p"/></feMerge>')}
${F('soft', '<feGaussianBlur in="SourceAlpha" stdDeviation="2.2" result="h"/><feSpecularLighting in="h" surfaceScale="4" specularConstant=".7" specularExponent="22" lighting-color="#fff" result="sp"><feDistantLight azimuth="235" elevation="50"/></feSpecularLighting><feComposite in="sp" in2="SourceGraphic" operator="arithmetic" k2=".7" k3="1"/><feComposite in2="SourceAlpha" operator="in"/>')}
${F('chrome', '<feGaussianBlur in="SourceAlpha" stdDeviation="8" result="h"/><feDiffuseLighting in="h" surfaceScale="24" diffuseConstant="1.05" lighting-color="#fff" result="d"><feDistantLight azimuth="262" elevation="42"/></feDiffuseLighting><feGaussianBlur in="d" stdDeviation=".9"/><feComponentTransfer><feFuncR type="table" tableValues=".1 .3 .8 .96 .5 .8 1 .92 1"/><feFuncG type="table" tableValues=".12 .34 .84 .97 .54 .84 1 .94 1"/><feFuncB type="table" tableValues=".2 .5 .95 1 .68 .93 1 1 1"/></feComponentTransfer><feComposite in2="SourceAlpha" operator="in" result="c"/><feBlend in="SourceGraphic" in2="c" mode="multiply"/><feComposite in2="SourceAlpha" operator="in" result="p"/>' + shadow('SourceAlpha', .5) + '<feMerge><feMergeNode in="sh"/><feMergeNode in="p"/></feMerge>')}
${F('neon', '<feGaussianBlur in="SourceGraphic" stdDeviation="5" result="b"/><feMerge><feMergeNode in="b"/><feMergeNode in="b"/><feMergeNode in="SourceGraphic"/></feMerge>')}
${linear('gold', [[0, '#fff3b0'], [.35, '#f0b63f'], [.55, '#b97a17'], [.7, '#f6cf66'], [1, '#9a5f10']])}
${linear('steel', [[0, '#fdfdff'], [.45, '#aab3c5'], [.52, '#5f6a80'], [.6, '#c6cede'], [1, '#eef1f8']])}
${linear('dusk', [[0, '#3c1d6e'], [.45, '#d8407c'], [.75, '#ff8a3c'], [1, '#ffd95a']])}
${linear('screen', [[0, '#8fe0ff'], [1, '#2f6fdb']])}
${linear('beige', [[0, '#f3ead6'], [1, '#c9bb9b']])}
${linear('sky', [[0, '#ffffff'], [.3, '#c3d3ee'], [.48, '#6f83ab'], [.52, '#f8fbff'], [.75, '#a9b8d6'], [1, '#eef3ff']], 'gradientUnits="userSpaceOnUse" x1="60" y1="10" x2="100" y2="190"')}
${linear('chromeText', [[0, '#fff'], [.42, '#9fb4dc'], [.5, '#4a5c8a'], [.54, '#fff'], [1, '#b9c8e8']], 'gradientUnits="userSpaceOnUse" x1="0" y1="74" x2="0" y2="118"')}
${linear('aqua', [[0, '#e8fbff'], [.48, '#7fd4fb'], [.52, '#2aa3ee'], [1, '#8fecff']])}
${linear('pink', [[0, '#ffe3f1'], [.48, '#ff9ccb'], [.52, '#f0509f'], [1, '#ffb7dc']])}
${linear('lime', [[0, '#f6ffd9'], [.48, '#bdf060'], [.52, '#7cc71c'], [1, '#d9ff8a']])}
</defs>`
