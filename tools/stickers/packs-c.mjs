import { INK, ink, line, path, circ, oval, rect, text, g, at, turn, mirror, ring, many, star, heart, twinkle, googly, arcText, clip, clipD, glitter, halftone, scallop, rnd } from './kit.mjs'

const cut = s => g(s, 'filter="url(#cut)"')
const drop = s => g(s, 'filter="url(#drop)"')
const paper = s => g(s, 'filter="url(#paper)"')
const bars = (x, y, h, w = 60) => { let s = '', p = 0; while (p < w) { const a = 1 + rnd() * 2.6; s += rect(x + p, y, a, h, INK); p += a + 1.2 + rnd() * 2.4 } return s }
const torn = (x, y, w, h, fill, step = 5) => { let d = `M${x} ${y}H${x + w}`; for (let i = y + step; i < y + h; i += step) d += `L${x + w - 3 * ((i / step) % 2 | 0)} ${i}`; d += `V${y + h}H${x}`; for (let i = y + h - step; i > y; i -= step) d += `L${x + 3 * ((i / step) % 2 | 0)} ${i}`; return path(d + 'Z', fill) }

export const shop = {
  name: 'Shop labels', years: '1975–2005', items: {
    'Price gun tag': turn(-9, paper(torn(14, 58, 172, 88, '#ff9a62') + line('M22 84H178', 1.4, '#7a2c10') + text('BARGAIN BIN', 100, 78, 17, 'Anton', '#7a2c10') + text('KSh 50/-', 100, 128, 42, 'VT323', '#2b1a4a', 'stroke="#2b1a4a" stroke-width="1.2"'))),
    'Half price burst': paper(path(star(18, 94, 76), '#e2233c') + path(star(18, 82, 67), 'none', ink(2.4, '#ffe04a')) + turn(-10, text('HALF', 100, 96, 52, 'Anton', '#fff') + text('PRICE', 100, 140, 42, 'Anton', '#ffe04a'))),
    'Fruit label': drop(oval(100, 100, 92, 66, '#1c4fa8') + oval(100, 100, 85, 59, 'none', ink(3, '#ffd23c')) + arcText('SUNNY HILL', 60, true, 20, 'Alfa Slab One', '#ffd23c', '', 100, 118) + at(100, 104, path('M-20 6C-24 -14 0 -26 16 -14Q30 2 16 16Q-6 28 -20 6Z', '#ff9a2c', ink(2.6)) + path('M8 -16Q12 -30 28 -28Q24 -16 8 -16Z', '#5fc04a', ink(2.2))) + text('MANGOES', 100, 144, 16, 'Alfa Slab One', '#fff')),
    'Banana boat label': drop(circ(100, 100, 86, '#ffd93b') + circ(100, 100, 78, 'none', ink(4, '#1f7a3f')) + path('M44 92Q60 140 120 134Q150 128 158 96Q130 120 96 116T44 92Z', '#fff7c2', ink(4, '#1f7a3f')) + line('M100 116V52', 5, '#1f7a3f') + path('M104 54Q140 72 142 104Q124 108 104 104Z', '#ee4b4b', ink(3, '#1f7a3f')) + text('LAMU GOLD', 100, 164, 17, 'Righteous', '#1f7a3f')),
    'Fragile': paper(rect(12, 34, 176, 132, '#e2233c', 5) + rect(20, 42, 160, 116, 'none', 3, ink(3, '#fff')) + path('M40 60H78Q78 92 62 98V122H74V130H44V122H56V98Q40 92 40 60Z', '#fff') + line('M66 60l-8 12l8 6l-6 12', 3, '#e2233c') + text('FRAGILE', 130, 96, 26, 'Anton', '#fff') + text('THIS WAY UP', 131, 116, 13, 'Anton', '#fff') + [112, 146].map(x => path(`M${x} 146V134H${x - 7}L${x + 3} 122L${x + 13} 134H${x + 6}V146Z`, '#fff')).join('')),
    'Name badge': paper(rect(10, 36, 180, 128, '#1f7a5f', 13) + text('HABARI', 100, 68, 30, 'Anton', '#fff', 'letter-spacing="3"') + text('my name is', 100, 84, 13, 'Fredoka', '#fff') + rect(10, 92, 180, 52, '#fff') + text('???', 100, 134, 42, 'Pacifico', '#22307e')),
    'Air mail': paper(rect(8, 60, 184, 82, '#fff8e6', 3) + many(21, i => path(`M${8 + i * 9} 60h5l-4 8h-5ZM${8 + i * 9} 134h5l-4 8h-5Z`, i % 2 ? '#d63a2f' : '#2f55c8')) + text('AIR MAIL', 100, 104, 31, 'Righteous', '#2f55c8') + text('PAR AVION · KWA NDEGE', 100, 124, 12, 'Fredoka', '#d63a2f')),
    'Barcode': paper(rect(28, 38, 144, 124, '#fff', 3) + g(bars(42, 52, 78, 116)) + text('0 197 520 10', 100, 151, 22, 'VT323', INK)),
    'Rental label': paper(rect(14, 30, 172, 140, '#ffe04a', 4) + rect(14, 30, 172, 32, '#1b1815', 4) + text('MOVIE NIGHT RENTALS', 100, 52, 16, 'Anton', '#ffe04a', 'letter-spacing="1"') + text('BE KIND', 100, 100, 34, 'Anton', '#e2233c') + text('REWIND THE TAPE', 100, 124, 20, 'Anton', INK) + line('M30 138H170M30 154H170', 1.6) + text('due back: friday', 82, 151, 15, 'VT323', '#2f55c8')),
    'Quality seal': drop(ring(20, a => turn(a, path('M90 100L100 6L110 100Z', 'url(#gold)', ink(1, '#a86c12')))) + circ(100, 100, 72, 'url(#gold)', ink(2, '#a86c12')) + circ(100, 100, 62, 'none', `stroke="#7a4708" stroke-width="1.8" stroke-dasharray="2 4"`) + arcText('100% ORIGINAL', 48, true, 15, 'Alfa Slab One', '#6b3d06', '', 100, 104) + path(star(5, 24, 10, 100, 104), '#fff4bf', ink(2.4, '#7a4708')) + arcText('SINCE FOREVER', 60, false, 12.5, 'Alfa Slab One', '#6b3d06', '', 100, 96)),
    'Sticky tape': g(torn(6, 76, 188, 48, 'rgba(255,214,120,.72)') + many(9, i => rect(14 + i * 21, 76, 5, 48, 'rgba(255,255,255,.28)')) + many(14, () => circ(12 + rnd() * 176, 80 + rnd() * 40, 1 + rnd() * 2.4, 'rgba(255,255,255,.35)')), 'transform="rotate(-7 100 100)"'),
    'New flash': paper(turn(-8, path('M18 66L156 46L188 92L166 142L30 156L44 108Z', '#23b5a0', ink(3)) + text('NEW!', 106, 124, 58, 'Titan One', '#fff', ink(9)) + text('NEW!', 106, 124, 58, 'Titan One', '#ffe04a'))),
  }
}

const leaf = (x, y, r, k = 1, c = '#5f8a4a', c2 = '#3f6a33') => at(x, y, path('M0 0C10 -24 40 -30 58 -18C46 4 20 14 0 0Z', c) + line('M0 0Q28 -8 54 -17', 1.8, c2) + line('M18 -5l6 -11M30 -9l8 -9M22 -6l12 5M34 -10l10 2', 1.1, c2), k, r)
const petal = (n, rx, ry, d, fill, vein, x = 100, y = 100, a0 = 0) => ring(n, a => at(x, y, oval(0, -d, rx, ry, fill, `stroke="${vein}" stroke-width=".9"`) + line(`M0 ${-d + ry * .8}V${-d - ry * .7}M${-rx * .25} ${-d + ry * .7}Q${-rx * .6} ${-d} ${-rx * .4} ${-d - ry * .5}M${rx * .25} ${-d + ry * .7}Q${rx * .6} ${-d} ${rx * .4} ${-d - ry * .5}`, .8, vein, 'opacity=".55"'), 1, a + a0))
const soft = s => g(g(s, 'filter="url(#soft)"'), 'filter="url(#drop)"')
const rose = (x, y, k, c) => at(x, y, [[44, 0], [38, 30], [32, 60], [26, 12], [20, 50], [14, 20]].map(([r, a], i) => ring(5, b => at(0, 0, circ(0, -r * .5, r * .56, `hsl(${c} ${68 - i * 2}% ${80 - i * 6}%)`, `stroke="hsl(${c} 50% ${62 - i * 5}%)" stroke-width="1"`), 1, b + a))).join('') + circ(0, 0, 6, `hsl(${c} 60% 42%)`), k)
export const garden = {
  name: 'Pressed flowers', years: '1980–2005', items: {
    'Garden rose': soft(leaf(136, 124, 20, 1) + leaf(64, 136, 150, .95) + leaf(62, 66, 205, .9) + rose(100, 98, 1.25, 345)),
    'Cream rose': soft(leaf(130, 134, 45, 1) + leaf(58, 108, 180, .9) + rose(102, 96, 1.2, 36)),
    'Hibiscus': soft(petal(5, 27, 42, 46, '#ee3f5e', '#a81a3a') + circ(100, 100, 16, '#8a1230') + line('M100 100Q122 78 128 44', 6, '#ffd9a0') + many(12, i => circ(119 + (i % 3) * 5, 44 + i * 2.8, 3, '#ffc83c'))),
    'White daisy': soft(petal(16, 8.5, 32, 56, '#fffdf4', '#cfc6a8') + circ(100, 100, 25, '#f3b51f') + many(60, () => { const a = rnd() * 6.3, r = 23 * Math.sqrt(rnd()); return circ(100 + r * Math.cos(a), 100 + r * Math.sin(a), 1.7, rnd() > .5 ? '#c97d14' : '#ffd860') })),
    'Lucky clover': soft(line('M100 100Q112 150 138 184', 7, '#4a8a3a') + ring(4, a => at(100, 96, path('M0 0C-44 -14 -48 -62 -22 -70Q-6 -74 0 -58Q6 -74 22 -70C48 -62 44 -14 0 0Z', '#5fae45', ink(1.6, '#3d7a2c')) + line('M0 -6V-54', 1.6, '#c4eba0') + line('M-24 -48Q0 -20 24 -48', 5, '#a9dc7f', 'opacity=".6"'), 1, a + 45))),
    'Fern': soft(line('M52 186Q86 110 152 18', 4, '#4a7a3a') + many(15, i => { const t = i / 15, x = 58 + t * 88, y = 172 - t * 146, k = 1.05 - t * .8; return leaf(x, y, 12 - t * 12, k * .92, '#6f9e52') + leaf(x, y, 232 + t * 14, k * .92, '#7bab5c') })),
    'Lavender': soft([[100, 0], [78, -14], [124, 14]].map(([x, r]) => turn(r, line(`M${x} 190V60`, 3.4, '#6a8a5a') + many(9, i => [-1, 0, 1].map(s => oval(x + s * (3 + i * .9), 26 + i * 12 + rnd() * 6, 3.6 + i * .35, 6 + rnd() * 2, s ? '#9a7be0' : '#b79cf2', 'stroke="#6a4fb0" stroke-width=".8"')).join('')), 100, 190)).join('')),
    'Sunflower': soft(petal(18, 11, 31, 62, '#ffc22c', '#c97d14') + petal(18, 9, 26, 54, '#ffd65c', '#c97d14', 100, 100, 10) + circ(100, 100, 37, '#5a3216') + many(170, i => { const a = i * 2.39996, r = 2.7 * Math.sqrt(i); return circ(100 + r * Math.cos(a), 100 + r * Math.sin(a), 1.5, i % 3 ? '#8a5226' : '#c98a3c') })),
    'Bird of paradise': soft(path('M14 128Q70 104 132 116Q80 142 14 128Z', '#4f8a4a', ink(1.4, '#2f5a30')) + path('M30 122Q80 108 130 116', 'none', ink(3, '#d9485e')) + [[-12, 88], [14, 92], [40, 84], [66, 70]].map(([a, l]) => at(110, 114, path(`M0 0Q-15 ${-l * .5} 0 ${-l}Q15 ${-l * .5} 0 0Z`, '#ff8f1f', ink(1.4, '#c05a0a')) + line(`M0 -8V${-l * .8}`, 1.2, '#ffd08a'), 1, a)).join('') + at(110, 114, path('M0 0Q-9 -30 4 -72Q14 -34 6 0Z', '#3457d8', ink(1.4, '#1c2f90')), 1, 78) + line('M112 116Q130 150 120 192', 8, '#5f9a52')),
    'Hydrangea bits': soft([[60, 66, 0, '#f4a9c4'], [138, 58, 20, '#a9b8f4'], [100, 128, 40, '#d8b0f0'], [42, 142, 10, '#f3e3b0'], [162, 134, 30, '#f4a9c4']].map(([x, y, r, c]) => at(x, y, ring(4, a => at(0, 0, path('M0 0C-22 -8 -20 -32 0 -32S22 -8 0 0Z', c, ink(1, '#8a6f9a')) + line('M0 -4V-24', .9, '#8a6f9a'), 1, a)) + circ(0, 0, 4, '#fff3b0', ink(1, '#8a6f9a')), 1, r)).join('')),
    'Acacia': soft(path('M94 190C98 150 92 126 66 96L72 92C88 106 96 112 100 122C104 104 122 98 134 84L139 89C122 106 108 128 110 190Z', '#5a3a22') + [[62, 80, 50, 17], [138, 72, 50, 18], [100, 54, 58, 18]].map(([x, y, a, b]) => oval(x, y, a, b, '#5c8a3a') + many(26, () => oval(x + (rnd() - .5) * a * 1.8, y + (rnd() - .5) * b * 1.2, 7, 4, ['#7bab4a', '#4a7430', '#93c05a'][Math.floor(rnd() * 3)]))).join('') + line('M60 191H146', 3, '#a8843a')),
    'Aloe': soft([-62, 62, -42, 42, -22, 22, 0].map((a, i) => at(100, 164, path(`M-15 0Q-14 ${-80 - i * 6} 0 ${-112 - i * 6}Q14 ${-80 - i * 6} 15 0Z`, i % 2 ? '#6fae7a' : '#5c9c6c', ink(1.4, '#33684a')) + many(6, k => line(`M${-13 + k} ${-18 - k * 14}l-4 -3M${13 - k} ${-18 - k * 14}l4 -3`, 1.8, '#f0e0a0')), 1, a)).join('') + path('M58 156H142L132 192H68Z', '#c8683a', ink(1.6, '#8a3f1c')) + rect(52, 148, 96, 14, '#d97b4a', 3, ink(1.6, '#8a3f1c'))),
  }
}

const badge = (bg, inner, edge = ['#fff', '#555']) => drop(rect(4, 66, 192, 68, edge[1]) + rect(4, 66, 189, 65, edge[0]) + rect(8, 70, 184, 60, bg) + inner)
export const web = {
  name: 'Old web', years: '1996–2010', items: {
    'Under construction': cut(path('M100 14L190 176H10Z', '#ffcf1f', ink(10)) + circ(106, 70, 9, INK) + line('M104 84L92 116L112 134L106 160M92 116L70 124L62 158', 9) + line('M100 90L126 104L142 88', 7) + line('M118 130L150 82', 4) + path('M122 160Q138 130 156 160Z', INK)),
    'Best viewed badge': badge('#22307e', text('BEST VIEWED', 116, 92, 21, 'VT323', '#fff') + text('with your eyes', 116, 114, 20, 'VT323', '#ffe04a') + oval(36, 100, 18, 11, '#fff', ink(2)) + circ(36, 100, 7, '#23b5d3', ink(2)) + circ(36, 100, 2.6, INK)),
    'Hit counter': badge('#111', '0042195'.split('').map((d, i) => rect(14 + i * 25, 76, 22, 36, '#2a0d0d') + text(d, 25 + i * 25, 108, 40, 'VT323', '#ff4a3c')).join('') + text('visitors since 1998', 100, 126, 15, 'VT323', '#bbb')),
    'Guestbook': badge('#ff8fc0', text('sign my', 74, 94, 24, 'VT323', '#5c0a3a') + text('guestbook!', 74, 117, 27, 'VT323', '#fff') + turn(35, rect(154, 74, 11, 40, '#ffe04a', 0, ink(2)) + path('M154 114L159.5 126L165 114Z', '#f3dcb8', ink(2)), 160, 98)),
    'Away message': cut(path('M22 28H178Q190 28 190 40V126Q190 138 178 138H92L56 176V138H22Q10 138 10 126V40Q10 28 22 28Z', '#fff36b', ink()) + text('brb', 100, 86, 50, 'Fredoka', '#22307e') + text('gone 4 chai', 100, 118, 25, 'VT323', '#d63a2f')),
    'Checker heart': cut(clipD(heart(.98), rect(0, 0, 200, 200, '#ff3d8f') + many(200, i => { const x = i % 14, y = Math.floor(i / 14); return (x + y) % 2 ? rect(x * 15, y * 15, 15, 15, '#141418') : '' })) + path(heart(.98), 'none', ink(5, '#141418'))),
    'Scene skull': cut(path('M100 30C152 30 172 66 168 100C166 120 154 126 148 132V158H52V132C46 126 34 120 32 100C28 66 48 30 100 30Z', '#fff', ink()) + path(heart(.24, 70, 98), '#ff3d8f') + path(heart(.24, 130, 98), '#ff3d8f') + path('M100 112L93 126H107Z', INK) + line('M72 140V158M86 140V158M100 140V158M114 140V158M128 140V158', 3.4) + g(path('M120 44C108 14 82 14 80 32C80 48 100 54 120 46ZM122 44C136 16 162 20 162 38C160 54 140 56 122 46Z', '#ff3d8f', ink(3.4)) + circ(121, 44, 8, '#ff3d8f', ink(3.4)))),
    'Glitter name': drop(turn(-6, text('xoxo', 100, 126, 86, 'Pacifico', '#fff', ink(16, '#fff')) + `<clipPath id="xo"><text x="100" y="126" font-size="86" font-family="Pacifico" text-anchor="middle">xoxo</text></clipPath><g clip-path="url(#xo)">${glitter('M0 0H200V200H0Z', 312, 90, 58, 30)}</g>`)) + twinkle(176, 58, 16) + twinkle(28, 148, 12),
    'Loading bar': drop(rect(6, 56, 188, 88, '#cfc8ba') + line('M6 144V56H194', 3, '#fff') + line('M194 56V144H6', 3, '#3a352e') + rect(11, 61, 178, 20, '#22307e') + text('please wait...', 62, 77, 18, 'VT323', '#fff') + rect(18, 92, 164, 22, '#fff', 0, ink(2, '#8c8577')) + many(10, i => rect(22 + i * 11.4, 95, 9, 16, '#22307e')) + text('72% cooler', 100, 135, 20, 'VT323', INK)),
    'Fatal error': drop(rect(6, 46, 188, 108, '#cfc8ba') + line('M6 154V46H194', 3, '#fff') + line('M194 46V154H6', 3, '#3a352e') + rect(11, 51, 178, 20, '#22307e') + text('Oops', 34, 67, 19, 'VT323', '#fff') + circ(36, 100, 17, '#e2233c', ink(2)) + line('M29 93L43 107M43 93L29 107', 5, '#fff') + text('Too much style.', 122, 97, 20, 'VT323', INK) + text('Continue?', 122, 113, 20, 'VT323', INK) + rect(70, 124, 60, 22, '#cfc8ba', 0, ink(2, '#3a352e')) + text('OK', 100, 141, 20, 'VT323', INK)),
    'Spinning mail': cut(rect(24, 62, 152, 104, '#fff', 6, ink()) + line('M26 66L100 126L174 66M28 162L82 112M172 162L118 112', 4) + circ(160, 58, 30, '#e2233c', ink()) + text('@', 160, 69, 34, 'Fredoka', '#fff')),
    'Star rating': cut(many(5, i => path(star(5, 21, 9.5, 22 + i * 39, 100), i < 4 ? 'url(#gold)' : '#cfd3de', ink(3, '#7a4708'))) + text('5000 ppl like this', 100, 140, 24, 'VT323', '#22307e')),
  }
}

const M = { r: '#e2233c', g: '#1f8a4a', y: '#ffd23c', k: '#17141c', b: '#23a5e8' }
const strip = (top, bottom, fill, edge, font = 'Bungee', s1 = 34, s2 = 34) => cut(path('M10 50H190L182 100L190 150H10L18 100Z', fill, ink(5, edge)) + text(top, 100, 95, s1, font, '#fff', ink(9)) + text(top, 100, 95, s1, font, M.y) + text(bottom, 100, 134, s2, font, '#fff', ink(9)) + text(bottom, 100, 134, s2, font, '#fff'))
export const matatu = {
  name: 'Matatu', years: '1985–2010', items: {
    'Matatu': cut(path('M10 60Q12 38 36 38H150Q170 38 176 62L188 98V148H10Z', M.b, ink()) + path('M10 104L60 84L52 104L104 82L96 104L188 88V122L110 126L118 110L66 130L72 112L10 136Z', '#ff3fa4', ink(3)) + rect(10, 138, 178, 10, M.y, 0, ink(3)) + [24, 62, 100].map(x => rect(x, 48, 31, 28, '#17243a', 4, ink(3)) + line(`M${x + 6} 70L${x + 16} 52`, 3, '#7fd0ff')).join('') + path('M140 48H154Q162 50 166 64L172 78H140Z', '#17243a', ink(3)) + rect(30, 26, 84, 12, '#8a93a8', 3, ink(3)) + [48, 150].map(x => circ(x, 150, 20, '#222', ink()) + circ(x, 150, 11, '#e9edf5') + path(star(5, 9, 4, x, 150), '#8a93a8')).join('') + circ(183, 112, 6, '#fff6b0', ink(3))),
    'Pole pole': strip('POLE', 'POLE', M.g, M.y),
    'No hurry': strip('HAKUNA', 'HARAKA', '#5b2fd0', '#ff3fa4', 'Bungee', 32, 32),
    'Twende': cut(turn(-8, path('M4 74L150 60L142 40L198 92L152 142L156 122L10 136L26 104Z', M.r, ink(5)) + text('TWENDE!', 94, 112, 37, 'Bangers', M.y, ink(7)) + text('TWENDE!', 94, 112, 37, 'Bangers', M.y))),
    'Ride of fame': cut(path(star(5, 94, 44, 100, 106), M.k, ink(4, M.y)) + path(star(5, 80, 37, 100, 106), 'none', ink(3, M.r)) + text('BIG', 100, 104, 32, 'Bungee', M.y) + text('TINGZ', 100, 126, 21, 'Bungee', '#fff')),
    'Shield and spears': cut(line('M40 20L160 184M160 20L40 184', 6, '#8a5a34') + [[40, 20, -36], [160, 20, 36]].map(([x, y, r]) => at(x, y, path('M0 -14Q10 0 0 22Q-10 0 0 -14Z', '#cfd6e4', ink(3)), 1, r)).join('') + path('M100 22C146 44 146 156 100 180C54 156 54 44 100 22Z', M.r, ink()) + path('M100 22C116 60 116 142 100 180C84 142 84 60 100 22Z', M.k) + mirror(path('M66 70Q80 100 66 132Q58 100 66 70Z', '#fff')) + oval(100, 101, 8, 26, '#fff')),
    'Boom speaker': cut(rect(40, 12, 120, 176, M.k, 10, ink(4, '#ff3fa4')) + circ(100, 124, 48, '#3a3546', ink(4, M.y)) + circ(100, 124, 34, '#17141c') + circ(100, 124, 15, '#ff3fa4') + circ(100, 46, 24, '#3a3546', ink(4, M.y)) + circ(100, 46, 9, '#ff3fa4') + mirror(line('M26 78Q8 100 26 124M34 90Q24 100 34 112', 5, M.b))),
    'Horn please': cut(path('M22 88H64L138 40V160L64 112H22Z', M.y, ink()) + oval(138, 100, 14, 60, '#f08a24', ink()) + circ(20, 100, 15, M.r, ink()) + line('M162 74L186 60M166 100H194M162 126L186 140', 7, M.b)),
    'City skyline': cut(circ(100, 100, 88, 'url(#dusk)', ink()) + clip('<circle cx="100" cy="100" r="86"/>', path('M0 150V118H22V96H42V122H56V78H74V60Q84 50 94 60V122H104V88H112L122 40L132 88H138V112H152V92H172V120H200V200H0Z', M.k) + many(40, () => rect(6 + rnd() * 186, 124 + rnd() * 26, 3.4, 4.4, '#ffd95a')) + rect(0, 158, 200, 50, '#2f2a52') + many(6, i => rect(14 + i * 32, 172, 18, 4, '#ffe04a')))),
    'Express arrow': cut(['#ff3fa4', M.y, M.b].map((c, i) => path(`M${14 + i * 46} 48H${58 + i * 46}L${100 + i * 46} 100L${58 + i * 46} 152H${14 + i * 46}L${56 + i * 46} 100Z`, c, ink(4))).join('')),
    'Lion of the road': cut(ring(14, a => turn(a, path('M80 66Q100 -2 120 66Z', M.r, ink(3)), 100, 100)) + ring(14, a => turn(a + 13, path('M86 66Q100 18 114 66Z', M.y, ink(2.4)), 100, 100)) + circ(100, 100, 50, '#f0a03c', ink()) + rect(56, 82, 88, 22, M.k, 7, ink(3)) + line('M66 99L78 86M112 99L124 86', 5, M.b) + path('M90 112H110L100 122Z', INK) + line('M100 120V128Q88 140 78 130M100 128Q112 140 122 130', 4)),
    'Blessed': cut(mirror(path('M92 96C70 40 20 34 6 52Q28 58 30 66Q12 66 10 76Q34 78 40 86Q26 88 26 96Q58 96 70 108Q84 118 92 110Z', '#fff', ink(3.4, '#22307e'))) + path(heart(.44, 100, 98), M.r, ink()) + text('BLESSED', 100, 164, 33, 'Rye', M.y, ink(7)) + text('BLESSED', 100, 164, 33, 'Rye', M.y)),
  }
}

const FACES = ['Abril Fatface', 'Anton', 'Alfa Slab One', 'Rye', 'Lobster', 'Chango', 'Limelight', 'Shrikhand', 'Righteous', 'Bangers', 'Bungee']
const SETS = [['#e2563f', '#f3e3b8'], ['#fff6df', '#22554f'], ['#22307e', '#f4b8c4'], ['#1b1815', '#f0b63f'], ['#fff', '#b8324a'], ['#7a2c50', '#cfe3d4'], ['#f6d34a', '#2a2a33'], ['#0f6f7a', '#f7efe0'], ['#fff6df', '#e07a2f'], ['#1b1815', '#e9e4d8']]
const scrap = () => { const n = 9, p = Array.from({ length: n }, (_, i) => { const a = (i * 360 / n + rnd() * 16) / 57.3, r = 80 + rnd() * 16, sq = 1 / Math.max(Math.abs(Math.cos(a)), Math.abs(Math.sin(a))); return `${(100 + r * Math.min(sq, 1.16) * Math.cos(a) * .92).toFixed(1)} ${(100 + r * Math.min(sq, 1.16) * Math.sin(a) * .92).toFixed(1)}` }); return 'M' + p.join('L') + 'Z' }
const letters = [...'ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!?&']
const names = { '!': 'bang', '?': 'question', '&': 'and' }
const key = (l => { const c = l.at(-1); return names[c] || c.toLowerCase() })
export const cutouts = {
  name: 'Cut-out letters', years: '1976–2004', key,
  items: Object.fromEntries(letters.map((c, i) => {
    const [fg, bg] = SETS[(i * 7) % SETS.length], font = FACES[(i * 4 + (i / 11 | 0)) % FACES.length], d = scrap(), size = font === 'Anton' ? 128 : 118
    const deco = i % 3 === 0 ? halftone(d, fg, 8) : i % 3 === 1 ? clipD(d, many(24, k => rect(0, k * 10, 200, 3, fg))) : ''
    const l = text(c, 100, 100 + size * .36, size, font, fg)
    return ['Cut-out ' + c, paper(path(d, '#fffdf6', ink(6, '#fffdf6')) + path(d, bg) + (deco ? g(deco, 'opacity=".16"') : '') + turn(rnd() * 14 - 7, text(c, 105, 105 + size * .36, size, font, i % 2 ? 'rgba(0,0,0,.28)' : 'rgba(255,255,255,.35)') + l))]
  })),
}

const BEAD = ['#ff9cc2', '#8fd0ff', '#ffe07a', '#b9a5ff', '#9fe6b8', '#ffb98a']
const bead = (c, inner) => g(g(path('M100 12C160 12 188 44 188 100S160 188 100 188S12 156 12 100S40 12 100 12Z', c), 'filter="url(#soft)"') + path('M34 78Q42 36 92 28Q58 46 48 86Z', '#fff', 'opacity=".55"') + oval(144, 156, 18, 6, '#fff', 'opacity=".4" transform="rotate(-35 144 156)"') + oval(100, 100, 62, 62, '#fff', 'opacity=".78"') + inner, 'filter="url(#drop)"')
export const beads = {
  name: 'Letter beads', years: '1988–2003', key,
  items: { ...Object.fromEntries([...'ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'].map((c, i) => ['Bead ' + c, bead(BEAD[i % 6], text(c, 100, 132, 88, 'Fredoka', '#2b2640'))])) },
}
export const beadShapes = [['Bead heart', bead('#ff9cc2', path(heart(.5, 100, 104), '#ff3d7a'))], ['Bead star', bead('#8fd0ff', path(star(5, 44, 20, 100, 104), '#ffb81f'))], ['Bead flower', bead('#b9a5ff', ring(6, a => turn(a, circ(100, 76, 15, '#ff7db8'))) + circ(100, 100, 13, '#ffe066'))]]
