import { INK, ink, line, path, circ, oval, rect, text, g, at, turn, mirror, ring, many, star, heart, twinkle, scallop, googly, arcText, clip, clipD, prism, glitter, denim, stitch, halftone, rnd } from './kit.mjs'

const cut = s => g(s, 'filter="url(#cut)"')
const cheek = (x, y, c = '#ff9ab0') => oval(x, y, 7, 4.5, c, 'opacity=".8"')
const eyes = (x, y, gap = 13, r = 4) => oval(x - gap, y, r, r * 1.4, INK) + oval(x + gap, y, r, r * 1.4, INK)

const smell = (edge, face, inner, top, bottom, dark) => g(scallop(18, 82, 14, edge) + circ(100, 100, 78, face) + circ(100, 100, 74, 'none', `stroke="${edge}" stroke-width="2" stroke-dasharray="4 5" stroke-linecap="round"`) + inner + arcText(top, 55, true, 20, 'Titan One', dark, 'letter-spacing=".5"') + arcText(bottom, 69, false, 16, 'Titan One', dark, 'letter-spacing=".5"'), 'filter="url(#paper)"')
const face = (x, y, k = 1) => at(x, y, eyes(0, 0, 9, 3) + line('M-6 9Q0 16 6 9', 2.8) + cheek(-17, 9) + cheek(17, 9), k)
const award = (fill, rim, inner) => g(path(star(24, 92, 84), rim) + circ(100, 100, 76, fill) + circ(100, 100, 69, 'none', `stroke="${rim}" stroke-width="2.4"`) + inner, 'filter="url(#paper)"')
export const school = {
  name: 'Scratch & sniff', years: '1977–87', items: {
    'Mango sticker': smell('#f58a1f', '#fff0c2', path('M64 116C58 84 88 66 116 76Q146 88 138 118Q126 146 96 142Q68 138 64 116Z', '#ffb02e', ink(3.4)) + path('M112 78Q134 88 134 112Q122 92 104 84Z', '#ee5a35') + path('M106 76Q110 60 130 60Q128 74 108 77Z', '#4d9a3c', ink(3)) + face(98, 108), 'MANGO', 'MAGNIFICENT!', '#b8430f'),
    'Pineapple sticker': smell('#2f9e6a', '#fff6b8', path('M100 82L78 62L92 68L90 52L100 62L110 52L108 68L122 62Z', '#3f9e4d', ink(3)) + oval(100, 112, 25, 33, '#f7b92e', ink(3.4)) + line('M80 96L118 132M90 84L124 116M120 96L82 132M110 84L76 116', 1.8, '#c97d14') + face(100, 108, .9), 'SIMPLY', 'PINE-TASTIC!', '#1d6b45'),
    'Popcorn sticker': smell('#d63a2f', '#ffe9ec', [[78, 86], [94, 76], [112, 78], [124, 90], [100, 90]].map(([x, y]) => circ(x, y, 12, '#fff6d2', ink(2.6))).join('') + path('M68 96H132L124 146H76Z', '#fff', ink(3.4)) + path('M78 96H91L93 146H84Z M108 96H122L116 146H107Z', '#d63a2f') + face(100, 116, .9), 'POPPIN', 'GOOD WORK!', '#a51f1f'),
    'Banana sticker': smell('#4a7ed8', '#fff9cf', turn(8, path('M66 78Q70 126 118 134Q138 136 144 124Q104 118 86 74Q82 62 70 66Z', '#ffd93b', ink(3.4)) + path('M66 78L70 62L82 62L86 74Z', '#7a4a1e', ink(2.6)) + face(97, 108, .8)), 'TOP', 'BANANA!', '#234a96'),
    'Grape sticker': smell('#7b4fc9', '#efe4ff', [[82, 86], [102, 84], [121, 88], [91, 103], [112, 104], [101, 121], [84, 118], [120, 119], [102, 138]].map(([x, y]) => circ(x, y, 12, '#9b63e0', ink(2.8)) + circ(x - 4, y - 4, 3, '#dcc4ff')).join('') + path('M102 76Q100 60 118 58Q124 72 102 76Z', '#4d9a3c', ink(2.6)), 'GRAPE', 'THINKING!', '#4a2690'),
    'Melon sticker': smell('#ee4b6a', '#e4f8dc', path('M54 92H146Q144 142 100 144T54 92Z', '#2f9e4d', ink(3.4)) + path('M61 92H139Q136 134 100 136T61 92Z', '#d9f2c0') + path('M66 92H134Q130 128 100 130T66 92Z', '#ff5a6e') + [[78, 100], [122, 100], [88, 122], [112, 122]].map(([x, y]) => oval(x, y, 2.2, 3.6, INK)).join('') + face(100, 103, .8), 'ONE IN', 'A MELON', '#a3203f'),
    'Coffee sticker': smell('#7a4a2a', '#f8e8d2', path('M66 92H124V122Q122 142 95 142T66 122Z', '#fff', ink(3.4)) + line('M124 100Q144 98 142 114Q138 126 122 126', 5) + oval(95, 92, 29, 6, '#6b3d20', ink(3)) + line('M84 80q-6 -8 0 -15M98 80q-6 -8 0 -15M111 80q-6 -8 0 -15', 3, '#a87850') + face(95, 112, .85), 'WIDE', 'AWAKE WORK', '#5a3118'),
    'Lemon sticker': smell('#e8b800', '#f4ffd8', path('M58 110Q66 84 100 82T142 110Q150 112 142 118Q132 140 100 140T58 116Q50 112 58 110Z', '#ffe23d', ink(3.4)) + path('M106 82Q112 64 132 68Q126 82 106 82Z', '#5fae45', ink(2.8)) + face(100, 108), 'FRESH', 'SQUEEZED IDEA', '#7a6a00'),
    'Gold star': g(path(star(5, 92, 40, 100, 106), 'url(#gold)', ink(6, '#d99a22')) + ring(5, a => turn(a, line('M100 106V24', 1.6, '#a86c12') + line('M100 106V146', 1.4, '#fff4bf'), 100, 106)) + text('VERY GOOD', 100, 112, 15, 'Titan One', '#7a4708'), 'filter="url(#cut)"'),
    'Full marks': award('#fff', '#d63a2f', text('100', 94, 118, 62, 'Pacifico', '#d63a2f') + text('%', 154, 104, 26, 'Pacifico', '#d63a2f') + line('M56 134Q100 124 146 132M66 144Q104 136 136 142', 4, '#d63a2f')),
    'Neat work': award('#dff3ff', '#2f6fdb', at(100, 88, turn(38, rect(-9, -44, 18, 62, '#ffd23c', 0, ink(3)) + rect(-9, -56, 18, 13, '#ff8fb0', 3, ink(3)) + path('M-9 18L0 38L9 18Z', '#f3dcb8', ink(3)) + path('M-3.4 30L0 38L3.4 30Z', INK), 0, 0)) + text('NEAT WORK', 100, 146, 21, 'Titan One', '#1d4694')),
    'Super reader': award('#fff3c9', '#2f9e6a', path('M100 70Q76 54 46 62V118Q76 110 100 126Q124 110 154 118V62Q124 54 100 70Z', '#fff', ink(4)) + line('M100 70V126', 3.4) + many(4, i => line(`M56 ${76 + i * 10}Q76 ${70 + i * 10} 92 ${80 + i * 10}M144 ${76 + i * 10}Q124 ${70 + i * 10} 108 ${80 + i * 10}`, 2, '#8c8577')) + text('BOOKWORM', 100, 150, 20, 'Titan One', '#1d6b45')),
  }
}

const foil = (d, hue, over = '', cell = 10) => g(path(d, INK, ink(9)) + prism(d, hue, cell) + over, 'filter="url(#cut)"')
const plate = (hue, inner, cell = 10) => { const d = 'M30 14H170Q186 14 186 30V170Q186 186 170 186H30Q14 186 14 170V30Q14 14 30 14Z'; return g(prism(d, hue, cell) + path(d, 'none', ink(5)) + inner, 'filter="url(#cut)"') }
export const prisms = {
  name: 'Prism foil', years: '1982–92', items: {
    'Prism heart': foil(heart(.98), 300),
    'Prism star': foil(star(5, 88, 40, 100, 106), 40),
    'Prism bolt': foil('M118 10L42 112H88L70 190L160 78H108Z', 180),
    'Prism gem': foil('M52 34H148L186 80L100 182L14 80Z', 150, line('M14 80H186M52 34L68 80L100 182L132 80L148 34M68 80L100 34L132 80', 4)),
    'Prism moon': foil('M136 22A84 84 0 1 0 176 136A68 68 0 1 1 136 22Z', 200, path(star(5, 22, 10, 150, 80), '#fff36b', ink(4))),
    'Prism eye': plate(20, ring(16, a => turn(a, path('M96 44L100 18L104 44Z', '#fff36b', ink(2)))) + path('M24 100Q100 30 176 100Q100 170 24 100Z', '#fff', ink(6)) + circ(100, 100, 34, '#23b5d3', ink(5)) + ring(18, a => turn(a, line('M100 70V80', 2.6, '#0a5570'))) + circ(100, 100, 16, INK) + circ(110, 90, 6, '#fff')),
    'Prism palms': plate(280, circ(100, 96, 56, '#ff5f6d', ink(5)) + [104, 116, 130].map((y, i) => rect(40, y, 120, 4 + i * 2, INK)).join('') + path('M14 150Q100 132 186 150V170Q186 186 170 186H30Q14 186 14 170Z', '#1b1464', ink(4)) + [[62, 70, 1], [142, 84, -.85]].map(([x, y, k]) => path(`M${x - 4 * k} 160Q${x - 12 * k} 110 ${x} ${y}L${x + 5 * k} ${y}Q${x - 2 * k} 110 ${x + 6 * k} 160Z`, INK) + ring(7, a => at(x, y, path('M0 0Q16 -18 40 -2Q18 -6 0 0', INK, ink(2)), 1, a))).join('')),
    'Prism rocket': foil('M100 8Q142 48 136 112L164 140V170L128 152H72L36 170V140L64 112Q58 48 100 8Z', 60, circ(100, 72, 19, '#dff6ff', ink(5)) + path('M86 156H114L100 194Z', '#ff8a2c', ink(4)) + line('M66 112H134', 4)),
    'Prism lion': plate(100, ring(16, a => turn(a, path('M84 60Q100 6 116 60Z', '#f08a24', ink(3)), 100, 104)) + circ(100, 104, 48, '#ffcf52', ink(5)) + path('M70 92Q80 84 90 92Q80 100 70 92ZM110 92Q120 84 130 92Q120 100 110 92Z', '#fff', ink(3)) + circ(81, 92, 3.6, INK) + circ(119, 92, 3.6, INK) + path('M90 108H110L100 120Z', INK) + line('M100 118V126Q90 138 80 128M100 126Q110 138 120 128', 4) + line('M66 114L46 110M66 120L48 124M134 114L154 110M134 120L152 124', 2.4)),
    'Prism dolphin': plate(210, path('M20 150Q50 138 74 150T126 150T180 148V170Q180 184 168 184H32Q18 184 20 168Z', '#1b4fb8', ink(4)) + path('M34 132C36 70 96 28 150 54Q170 58 178 72Q164 78 150 76Q146 96 126 90Q122 84 126 78C96 74 72 96 64 124Q78 126 82 142Q60 138 50 138Q40 150 24 150Q24 138 34 132ZM96 44Q100 24 118 20Q116 36 122 44Z', '#5b7fe0', ink(5)) + path('M150 76C110 66 78 88 66 122Q62 104 80 84Q110 58 150 66Z', '#dfe9ff') + circ(146, 62, 3.4, INK)),
    'Prism cobra': plate(330, path('M100 26C142 26 158 66 146 96C138 118 122 120 122 138Q124 150 150 150Q170 152 168 168Q164 178 140 178H62Q36 178 36 162Q40 148 64 150Q80 150 78 138C78 120 62 118 54 96C42 66 58 26 100 26Z', '#2f9e4d', ink(5)) + path('M100 56C120 60 126 84 114 110V138Q112 150 100 152Q88 150 86 138V110C74 84 80 60 100 56Z', '#ffe07a', ink(3)) + [76, 90, 104, 118, 132].map(y => line(`M86 ${y}H114`, 2.4)).join('') + path('M78 42L92 50L80 54ZM122 42L108 50L120 54Z', '#ff3b30', ink(2)) + line('M100 60V72M100 72l-7 9M100 72l7 9', 3, '#ff3b30')),
    'Prism crown': foil('M22 62L62 104L100 36L138 104L178 62L162 164H38Z', 30, circ(22, 56, 11, '#ff4fa0', ink(4)) + circ(178, 56, 11, '#ff4fa0', ink(4)) + circ(100, 28, 13, '#ff4fa0', ink(4)) + rect(38, 142, 124, 22, '#fff36b', 0, ink(5)) + [62, 100, 138].map(x => path(`M${x} 145L${x + 9} 153L${x} 161L${x - 9} 153Z`, '#23b5d3', ink(2.4))).join('')),
  }
}
