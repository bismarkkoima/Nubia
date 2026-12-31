import { INK, ink, line, path, circ, oval, rect, text, g, at, turn, mirror, ring, many, star, heart, twinkle, clip, clipD, glitter, denim, stitch, halftone, pixels, rnd } from './kit.mjs'

const cut = s => g(s, 'filter="url(#cut)"')
const drop = s => g(s, 'filter="url(#drop)"')
const chrome = s => g(s, 'filter="url(#chrome)"')

function pixelsAt(x, y, c, rows, color, dx = 0) { return rows.map((r, j) => [...r].map((k, i) => k === '#' ? rect(x + dx + i * c, y + j * c, c + .1, c + .1, color) : '').join('')).join('') }

const px = (rows, colors, half) => drop(pixels(rows, { '#': '#1b1815', w: '#ffffff', ...colors }, half))
export const pixel = {
  name: 'Pixels', years: '1985–99', items: {
    'Pixel heart': px(['..####.', '.#rrrr#', '#rwwrrr', '#rwrrrr', '#rrrrrr', '#rrrrrr', '#drrrrr', '.#drrrr', '..#drrr', '...#drr', '....#dr', '.....#d', '......#'].map(r => r), { r: '#ff3d5e', d: '#b81f3f' }, true),
    'Pixel cherries': px(['.......####.', '......#gggg#', '.....#ggg##.', '....#k##k...', '...#k#..#k..', '..#k#....k#.', '.###....###.', '#rrr#..#rrr#', '#rwrr##rwrr#', '#rrrr##rrrr#', '#drr#..#drr#', '.###....###.'], { g: '#4fc04a', k: '#7a4a1e', r: '#ee2f3f', d: '#a81a30' }),
    'Pixel star': px(['......#', '.....#y', '.....#y', '....#yy', '#####yy', '#yyyyyy', '.#wyyyy', '..#wyyy', '..#yyyy', '..#yyyy', '.#yyyoo', '.#yoo##', '#oo##..', '###....'], { y: '#ffd93b', o: '#ee9a1f' }, true),
    'Pixel coin': px(['...####', '..#yyyy', '.#ywyyy', '#ywyyyo', '#ywyyoo', '#yyyooo', '#yyoooo', '#yyyooo', '#yyyyoo', '#yyyyyo', '#oyyyyy', '.#oyyyy', '..#oooo', '...####'], { y: '#ffd23c', o: '#d98a14' }, true),
    'Pixel sword': px(['...........###', '..........#sw#', '.........#sws#', '........#sws#.', '.......#sws#..', '......#sws#...', '.##..#sws#....', '.#o##sws#.....', '..#o#ss#......', '...#oo#.......', '..#k#oo#......', '.#k#.#o#......', '#yk#..##......', '###...........'], { s: '#a9c4e8', o: '#e8a92c', k: '#8a4a2a', y: '#ff4f5e' }),
    'Pixel potion': px(['....###', '....#kk', '....#kk', '...####', '....#gw', '....#gg', '...#ggg', '..#gwgg', '.#gwggg', '#pppppp', '#ppwppp', '#pppppw', '#dppppp', '.#ddddd', '..#####'], { k: '#b87a42', g: '#cfeef4', p: '#b14fe0', d: '#7a2ba8' }, true),
    'Pixel cat': px(['.##.....', '#oo#....', '#opo#...', '#oppo###', '#ooooooo', '#ooooooo', '#oo##ooo', '#oow#ooo', '#oo##oop', '#pooooo#', '#ooooo#o', '.#oooooo', '..######'], { o: '#f59a3c', p: '#ffb5c5' }, true),
    'Pixel hourglass': px(['#######', '#bbbbbb', '#######', '.#wwwww', '.#wsyss', '.#wwsss', '..#wwss', '...#wws', '....#ws', '...#wws', '..#wwws', '.#wwwss', '.#wssss', '#######', '#bbbbbb', '#######'], { b: '#8f6fd0', s: '#f3c04a', y: '#ffe9a0' }, true),
    'Pixel pointer': px(['....##......', '...#ww#.....', '...#ww#.....', '...#ww#.....', '...#ww###...', '...#ww#ww###', '.###ww#ww#ww#', '#ww#wwwwwwww#', '#wwwwwwwwwww#', '.#wwwwwwwwww#', '..#wwwwwwwww#', '...#wwwwwww#.', '...#########.', '...#nnnnnnn#.', '...#########.'], { n: '#22307e' }),
    'Pixel flower': px(['....###', '...#ppp', '.###ppp', '#pp#ppp', '#pppp##', '#ppp#yy', '.##p#yy', '#ppp#yy', '#pppp##', '#pp#ppp', '.###ppp', '...#ppp', '....###', '..##.#g', '.#gg##g', '..#gggg', '...##gg', '.....#g'], { p: '#ff86bd', y: '#ffd93b', g: '#4fc04a' }, true),
    'Pixel visitor': px(['......##', '....##bb', '...#bbwb', '...#bbbb', '..######', '##gggggg', '#gyggygg', '##gggggg', '..######', '....#k#.', '...#kk#k', '..#kkkkk', '..######'], { g: '#9aa9c9', b: '#7fe8ff', y: '#ffd93b', k: '#c9ff8a' }, true),
    'Pixel crown': px(['#......#', '#y#...#y', '#yy#.#yy', '#yyy#yyy', '#ywyyyyy', '#yyyyyyr', '#yyryyyr', '#yyyyyyy', '########', '#oooobbo', '########'], { y: '#ffd23c', o: '#ee9a1f', r: '#ff3d5e', b: '#3f9be8' }, true),
  }
}

export const neon = {
  name: 'Neon', years: '1988–97', items: {
    'Squiggle party': cut(path('M22 22H178V178H22Z', '#18b7b0') + clip('<rect x="22" y="22" width="156" height="156"/>', [[40, 50, 0], [110, 130, 40], [130, 40, -30]].map(([x, y, r]) => at(x, y, line('M0 0l12 -12l12 12l12 -12l12 12', 7, '#ff3fa4'), 1, r)).join('') + path('M50 92L92 104L58 134Z', '#ffe93b') + circ(140, 96, 21, '#ff8a2c') + circ(140, 96, 21, 'none', ink(4)) + many(26, i => at(rnd() * 200, rnd() * 200, line('M0 0h8', 4.4, i % 2 ? INK : '#fff'), 1, rnd() * 180)) + path('M54 88L96 100L62 130Z', 'none', ink(3.4)))),
    'Alien': cut(path('M100 12C160 12 178 62 162 104C150 142 122 186 100 186S50 142 38 104C22 62 40 12 100 12Z', '#8cff3f', ink()) + mirror(path('M48 84C64 78 88 96 92 122C70 126 48 110 48 84Z', '#141414')) + mirror(oval(64, 95, 5, 8, '#fff', 'transform="rotate(-35 64 95)"')) + line('M92 158q8 5 16 0', 3.6) + path('M62 40Q76 22 100 22', 'none', ink(5, '#d9ffb8'))),
    'Yin yang': cut(circ(100, 100, 86, '#ff3fa4', ink()) + path('M100 14A86 86 0 0 1 100 186A43 43 0 0 1 100 100A43 43 0 0 0 100 14Z', '#2b1a6e') + circ(100, 57, 13, '#2b1a6e') + circ(100, 143, 13, '#ff3fa4') + circ(100, 100, 86, 'none', ink())),
    'Eight ball': cut(circ(100, 100, 86, '#141418', ink()) + path('M36 60Q58 24 104 22Q64 40 44 72Z', '#fff', 'opacity=".35"') + circ(100, 92, 40, '#fff') + text('8', 100, 116, 66, 'Anton', '#141418')),
    'Rad': cut(turn(-8, path('M4 100L34 82L18 52L56 58L62 22L94 46L120 12L134 48L176 32L166 70L198 84L168 108L190 142L146 138L132 180L102 150L66 184L58 142L16 154L34 118Z', '#ffe93b', ink()) + text('RAD!', 104, 122, 66, 'Bangers', '#23c9d8', ink(16)) + text('RAD!', 100, 118, 66, 'Bangers', '#ff3fa4', ink(3)))),
    'Check wave': cut(clipD('M14 60C60 20 100 96 186 44V140C100 190 60 110 14 156Z', rect(0, 0, 200, 200, '#fff') + many(11 * 11, i => { const x = i % 11, y = Math.floor(i / 11); return (x + y) % 2 ? '' : path(`M${x * 18} ${y * 18 + 14 * Math.sin(x * .7)}l18 ${14 * (Math.sin((x + 1) * .7) - Math.sin(x * .7))}v18l-18 ${-14 * (Math.sin((x + 1) * .7) - Math.sin(x * .7))}Z`, '#141418') })) + path('M14 60C60 20 100 96 186 44V140C100 190 60 110 14 156Z', 'none', ink(6, '#39e05a'))),
    'Surf wave': cut(circ(100, 100, 86, '#ff8a2c', ink()) + circ(66, 66, 27, '#ffe93b') + clip('<circle cx="100" cy="100" r="84"/>', path('M0 150C40 150 56 120 78 88C104 50 160 48 172 84C150 72 128 84 130 106C134 134 170 136 200 126V200H0Z', '#1577e0', ink()) + path('M172 84C150 72 128 84 130 106C120 90 126 66 150 62Q168 64 172 84Z', '#fff', ink(3)) + line('M12 172Q60 170 92 128M60 186Q100 176 118 142M120 186Q130 172 128 154', 5, '#7fe0ff'))),
    'Lava lamp': cut(path('M76 30H124L138 128H62Z', '#ff4fd0', ink()) + clip('<path d="M76 30H124L138 128H62Z"/>', path('M62 128V108Q86 92 104 112T140 104V130Z', '#ffe93b') + oval(98, 80, 15, 19, '#ffe93b') + circ(112, 50, 8, '#ffe93b') + circ(86, 46, 5, '#ffe93b')) + path('M80 10H120L124 30H76Z', '#8a93a8', ink()) + path('M60 128H140L124 154L148 190H52L76 154Z', '#8a93a8', ink()) + line('M84 40L78 100', 5, '#ffc4f0')),
    'Cool shades': cut(path('M10 70H190L186 86Q180 132 140 132Q110 130 104 92H96Q90 130 60 132Q20 132 14 86Z', '#ff3fa4', ink()) + path('M26 82H86Q82 120 58 120T26 82Z', '#1b1464', ink(3)) + path('M114 82H174Q168 120 142 120T114 82Z', '#1b1464', ink(3)) + many(2, i => at(i * 88, 0, line('M36 90L52 112M48 88L62 108', 5, '#23e0e8')))),
    'Neon sign': g(rect(8, 44, 184, 112, '#17142b', 14, ink(4, '#2f2a52')) + g(text('open late', 100, 112, 40, 'Pacifico', '#ffd9f0', 'stroke="#ff3fa4" stroke-width="2.4"') + line('M34 132H166', 4, '#54f2ff') + path(star(5, 11, 5, 164, 66), 'none', ink(3, '#ffe93b')), 'filter="url(#neon)"'), 'filter="url(#drop)"'),
    'Splat': cut(path('M100 20C116 20 112 48 126 50S158 26 168 42S140 70 150 82S192 84 188 102S150 104 146 118S170 156 152 164S124 138 112 144S112 188 96 186S88 146 76 142S42 170 30 154S58 124 52 112S10 106 14 88S56 88 58 76S30 44 46 32S76 60 86 52S86 20 100 20Z', '#39e05a', ink()) + oval(84, 76, 14, 7, '#c9ffd2', 'transform="rotate(-25 84 76)"') + circ(172, 142, 8, '#39e05a', ink()) + circ(30, 52, 6, '#39e05a', ink())),
    'Spinning top': cut(path('M100 12V44', 'none', ink(12, '#ffe93b')) + path('M22 84Q100 20 178 84Q150 134 112 162L100 190L88 162Q50 134 22 84Z', '#7a3fe0', ink()) + path('M22 84Q100 126 178 84Q172 96 163 106Q100 142 37 106Q28 96 22 84Z', '#23e0e8', ink(3)) + path('M55 126Q100 150 145 126L128 146Q100 160 72 146Z', '#ff8a2c', ink(3)) + oval(74, 70, 20, 8, '#c6a5ff', 'transform="rotate(-18 74 70)"')),
  }
}

const HK = heart(.98)
const patches = (n, c, r = 14) => many(n, () => { const x = rnd() * 200, y = rnd() * 200; return path('M' + Array.from({ length: 7 }, (_, i) => { const a = i * 51.4 / 57.3, q = r * (.6 + rnd() * .7); return (x + q * Math.cos(a)).toFixed(1) + ' ' + (y + q * Math.sin(a)).toFixed(1) }).join('L') + 'Z', c, ink(5, c)) })
const giraffe = many(64, i => { const x = (i % 8) * 27 + (Math.floor(i / 8) % 2) * 13 - 8, y = Math.floor(i / 8) * 26 - 4; return path('M' + Array.from({ length: 6 }, (_, k) => { const a = k * 60 / 57.3, q = 10.5 + rnd() * 2.4; return (x + q * Math.cos(a)).toFixed(1) + ' ' + (y + q * Math.sin(a)).toFixed(1) }).join('L') + 'Z', '#9c4f22', ink(3, '#9c4f22')) })
const bow = (fill, dark) => mirror(path('M100 88C70 40 18 36 14 62C8 96 22 122 40 122C66 122 86 108 100 102Z', fill, ink(4, dark)) + path('M94 104C80 130 62 150 46 178L66 172L78 188C92 160 100 130 102 106Z', fill, ink(4, dark)) + line('M92 92Q64 80 40 74M92 98Q66 100 44 104', 3, dark)) + rect(82, 78, 36, 34, fill, 11, ink(4, dark))
export const cute = {
  name: 'Photo booth', years: '1995–2006', items: {
    'Giraffe heart': drop(clipD(HK, rect(0, 0, 200, 200, '#ffe0a3') + giraffe)),
    'Zebra heart': drop(clipD(HK, rect(0, 0, 200, 200, '#fff') + mirror(many(11, i => path(`M-6 ${i * 20 - 22}Q40 ${i * 20 - 18} 98 ${i * 20 + 14}Q50 ${i * 20 - 2} -6 ${i * 20 - 10}Z`, '#17141c'))) + many(6, i => path(`M100 ${i * 36 + 6}L106 ${i * 36 + 22}L100 ${i * 36 + 38}L94 ${i * 36 + 22}Z`, '#17141c'))) + path(HK, 'none', ink(3, '#17141c'))),
    'Cow star': cut(clipD(star(5, 90, 46, 100, 106), rect(0, 0, 200, 200, '#fff') + patches(12, '#ff8fc0', 13)) + path(star(5, 90, 46, 100, 106), 'none', ink(4, '#d9488a'))),
    'Denim star': drop(denim(star(5, 92, 46, 100, 106)) + stitch(star(5, 80, 39.5, 100, 106))),
    'Denim pocket': drop(denim('M34 24H166V130L100 180L34 130Z', 4) + stitch('M41 31H159V126L100 171L41 126Z') + line('M34 50H166', 1.4, '#22406e') + stitch('M41 56H159M41 44H159') + stitch('M58 88Q80 118 100 92Q120 118 142 88', '#e9b35a', 3) + [[42, 40], [158, 40]].map(([x, y]) => circ(x, y, 5, 'url(#gold)', ink(1.4, '#7a4708'))).join('')),
    'Glitter lips': drop(clipD('M10 92C40 66 66 48 82 50Q94 52 100 60Q106 52 118 50C134 48 160 66 190 92C160 140 130 152 100 152S40 140 10 92Z', '') + glitter('M10 92C40 66 66 48 82 50Q94 52 100 60Q106 52 118 50C134 48 160 66 190 92C160 140 130 152 100 152S40 140 10 92Z', 342, 88, 52) + path('M26 93Q66 90 84 86Q100 94 116 86Q134 90 174 93Q130 106 100 104T26 93Z', '#5c0a22') + oval(74, 124, 22, 6, '#fff', 'opacity=".55" transform="rotate(8 74 124)"')),
    'Satin bow': drop(bow('#ff9ccb', '#c2387c')),
    'Glitter star': drop(glitter(star(5, 92, 42, 100, 106), 48, 95, 58)),
    'Glitter butterfly': drop(glitter('M100 96C86 40 34 14 16 40C4 70 26 104 74 106C38 112 30 140 46 164C66 184 92 156 100 120C108 156 134 184 154 164C170 140 162 112 126 106C174 104 196 70 184 40C166 14 114 40 100 96Z', 275, 80, 66, 40) + oval(100, 106, 6, 34, '#3a1a5e') + line('M99 74Q92 46 76 40M101 74Q108 46 124 40', 3, '#3a1a5e')),
    'Best friends': cut(clipD('M100 34H0V200H88L104 150L86 124L108 96L88 70L104 44Z', path(HK, '#ff7db8', ink(4, '#c2387c')) + text('BEST', 58, 88, 25, 'Fredoka', '#fff')) + at(9, 0, clipD('M100 34H200V200H88L104 150L86 124L108 96L88 70L104 44Z', path(HK, '#a98bff', ink(4, '#5f3fc0')) + text('PALS', 139, 88, 25, 'Fredoka', '#fff'))) + twinkle(30, 150, 18, '#ffd23c') + twinkle(176, 156, 14, '#ffd23c')),
    'Heart eyes sun': cut(ring(10, a => turn(a, circ(100, 24, 17, '#ff9a3c'))) + circ(100, 100, 66, '#ffe066') + [74, 126].map(x => path(heart(.24, x, 92), '#ff3d7a')).join('') + path('M72 116Q100 148 128 116Z', '#7a1f3f') + path('M86 128Q100 122 114 128Q100 138 86 128Z', '#ff7d9c')),
    'Sparkles': g([[78, 104, 66, '#ff9ccb'], [152, 50, 38, '#8fd8ff'], [146, 154, 30, '#ffe066']].map(([x, y, r, c]) => twinkle(x, y, r, c)).join(''), 'filter="url(#cut)"') + twinkle(74, 100, 26) + twinkle(151, 49, 15),
  }
}

