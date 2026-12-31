"""Aero, Rhinestones, Chrome and Foil balloons."""
from kit import *
from pack_paper import HEART
WING = 'M97 104C92 56 60 10 30 14C10 22 18 74 48 96C62 106 84 110 97 108Z', 'M97 110C74 108 44 114 38 136C34 162 58 186 76 176C92 164 98 134 97 118Z'
FLY = 'M98 92C90 46 58 8 26 14C2 26 14 80 62 100C28 108 26 140 42 162C62 186 92 160 98 120L100 130L102 120C108 160 138 186 158 162C174 140 172 108 138 100C186 80 198 26 174 14C142 8 110 46 102 92Z'
mirrored = lambda d: [[(-x, y) for x, y in c][::-1] for c in outline(d)]
def star(R=1, r=.45, n=5, a0=90, soft=0): return [(q * math.cos(a), q * math.sin(a)) for i in range(2 * n) for q, a in [(r if i % 2 else R, math.radians(a0 + i * 180 / n))]]
def soften(p, k=3):
    for _ in range(k): p = [q for a, b in zip(p, p[1:] + p[:1]) for q in ((a[0] * .8 + b[0] * .2, a[1] * .8 + b[1] * .2), (a[0] * .2 + b[0] * .8, a[1] * .2 + b[1] * .8))]
    return p
gel = lambda lo, hi, **k: mat(grad=[(-.8, lo), (.8, hi)], **{'rough': .05, 'coat': 1, 'trans': .35, 'ior': 1.3, **k})

def butterfly():
    m = mat(grad=[(-.9, '#0d5bff'), (0, '#1f3fd8'), (.9, '#4fb8ff')], rough=.03, trans=.75, ior=1.35, coat=1)
    for w in WING:
        for d, s in ((outline(w), 1), (mirrored(w), -1)): puff(d, .16, m, rot=(0, s * 24, 0))
    lathe([(0, -.5), (.05, -.42), (.075, 0), (.06, .2), (.085, .28), (.05, .38), (0, .4)], glass('#1a2fb0', trans=.6)); return (-10, 22, 12)
def fish(k=1, loc=(0, 0, 0)):
    with made() as g:
        o = ball((.62, .46, .3), gloss('#ff7a12', grad=[(-.7, '#ffb347'), (.3, '#ff6a08')], sss=.15)); bend(o, lambda x, y, z: (x, y * (1 - .28 * max(0, x) / .62), z * (1 - .4 * max(0, x) / .62)))
        f = mat('#ff9a3c', rough=.2, trans=.35, coat=.6, sss=.2)
        puff('M148 96C168 60 192 46 198 52C192 78 188 92 184 100C190 112 196 132 194 148C178 146 158 122 148 104Z', .05, f, rot=(0, 24, 0)); puff('M74 62Q92 26 124 40Q126 58 126 70Z', .05, f)
        puff('M78 138Q70 160 90 172Q102 154 100 140Z', .05, f, rot=(20, 0, 0)); puff('M108 104Q128 118 124 138Q104 132 100 112Z', .05, f, loc=(0, 0, .28), rot=(0, 30, 0))
        ball(.1, gloss('#fff'), (-.38, .1, .2)); ball(.062, gloss('#111'), (-.41, .1, .27)); tube([(-.6, -.06, .02), (-.56, -.1, .12), (-.5, -.1, .18)], .012, matte('#a33a00'))
    group(g.all, loc, k=k)
def goldfish(): fish(); [ball(r, glass(ior=1.2), (x, y, .1)) for x, y, r in ((-.8, .3, .07), (-.74, .52, .1), (-.86, .74, .06))]; return (6, 24, 4)
def bowl():
    lathe([(0, -.8), (.5, -.78), (.86, -.42), (.95, 0), (.84, .42), (.6, .66), (.66, .74), (.63, .77), (.57, .68), (.8, .4), (.91, 0), (.82, -.4), (.48, -.73), (0, -.75)], glass('#eafaff', ior=1.18))
    lathe([(0, -.74), (.47, -.72), (.81, -.39), (.9, 0), (.84, .27), (.84, .27), (0, .27)], glass('#9fdcff', ior=1.1, alpha=.55)); fish(.62, (.02, -.08, 0))
    for i in range(70): a, r = rnd.uniform(0, 6.3), .58 * rnd.random() ** .5; ball(.055, gloss(rnd.choice(['#ff5fa8', '#3fc6ff', '#ffe04a', '#8be04a'])), (r * math.cos(a), -.66 + r * r * .3 + rnd.uniform(0, .05), r * math.sin(a)), n=10)
    return (10, 0, 0)
def leaf():
    c = lambda x, y, z: (x, y, z + .22 * (x * x + y * y) - .1)
    bend(puff('M16 184C4 92 66 20 186 14C194 126 128 194 36 168Z', .05, mat(grad=[(-.9, '#2f8f1a'), (.9, '#9be03c')], rough=.22, coat=.6, sss=.2, bump=(16, .15)), n=110), c)
    v = mat('#c6f08a', rough=.4); arc = lambda *p: [(x, y, c(x, y, 0)[2] + .055) for x, y in p]
    tube(arc((-.9, -.92), (-.45, -.38), (0, .06), (.45, .46), (.82, .8)), .02, v)
    for p in (((-.45, -.38), (-.5, 0), (-.42, .3)), ((0, .06), (-.02, .4), (.12, .64)), ((-.45, -.38), (0, -.42), (.3, -.32)), ((0, .06), (.4, .04), (.66, .16))): tube(arc(*p), .011, v)
    for x, y, r in ((.3, .38, .15), (-.3, .08, .1), (.22, -.18, .12), (.6, .5, .07), (-.2, -.56, .08), (.02, .62, .06)): ball((r, r, r * .6), glass('#eaffff', ior=1.06, coat=1), (x, y, c(x, y, 0)[2] + .07), n=24)
    return (-20, 16, 0)
def globe():
    land = 'M44 44C66 28 96 34 98 52C92 68 70 64 64 82C56 96 38 92 28 78ZM96 78C122 68 150 82 146 104C140 118 130 122 128 144C120 164 108 160 106 140C104 122 86 118 86 98ZM142 40C160 48 176 72 176 88C160 84 146 66 138 52ZM40 128C54 126 64 140 58 156C46 152 38 142 40 128Z'
    ball(.9, gloss('#1c7dff', grad=[(-.9, '#0a49c8'), (.7, '#3fb4ff')], art=f'<path d="{land}" fill="#5cc52a"/>', sss=.1)); return (8, -10, 0)
def sun():
    m = gloss('#ffae12', sss=.2)
    for i in range(10): puff([[(x * .17, y * .24 + .8) for x, y in soften([(-1, -.9), (1, -.9), (0, 1.3)])]], .1, m, rot=(0, 0, i * 36), n=50)
    ball((.58, .58, .4), gloss('#ffc21f', sss=.2)); return (-10, 20, 0)
def weather():
    ball(.42, gloss('#ffb81f', sss=.2), (-.3, .36, -.2)); w = gloss('#f4f9ff', sss=.3)
    for x, y, r in ((-.42, -.2, .3), (-.06, .06, .42), (.4, -.1, .34), (.7, -.26, .22), (0, -.28, .26), (.3, -.3, .24), (-.62, -.32, .18)): ball((r, r, r * .85), w, (x, y, .1))
    for x, y in ((-.4, -.78), (0, -.9), (.4, -.78)): lathe([(0, -.13), (.08, -.09), (.095, -.02), (.05, .1), (0, .22)], gloss('#1f8fff', trans=.4), (x, y, .1))
    return (6, 10, 0)
def pals():
    for x, z, k, c, d in ((.42, -.3, .8, '#ff8a2c', '#ffb35a'), (-.28, .1, 1, '#14a892', '#5fe0c8')):
        with made() as g:
            lathe([(0, -.9), (.5, -.9), (.6, -.8), (.56, -.4), (.34, -.08), (0, 0)], gel(c, d)); ball(.38, gel(c, d), (0, .3, 0))
            for s in (-1, 1): ball((.04, .06, .03), gloss('#111'), (s * .13, .34, .355))
            tube([(-.13, .2, .36), (0, .15, .37), (.13, .2, .36)], .015, gloss('#111'))
            if x < 0: torus(.42, .035, plastic('#1b2333'), (0, .32, 0), arc=180); [cyl(.13, .12, plastic('#1b2333'), (s * .4, .3, 0), (0, 0, 90)) for s in (-1, 1)]
        group(g.all, (x, -.1 * (1 - k) * 5, z), k=k)
    return (4, 8, 0)
def speech():
    puff('M30 28H170Q190 28 190 48V116Q190 136 170 136H98L58 178V136H30Q10 136 10 116V48Q10 28 30 28Z', .3, gel('#2fae1a', '#a4f06a'), power=.32)
    for x in (-.4, 0, .4): ball(.11, gloss('#fff'), (x, .18, .37))
    return (-8, -18, 0)
def player():
    puff('M100 12Q132 40 172 44Q176 122 100 190Q24 122 28 44Q68 40 100 12Z', .26, gloss('#ff5fa8'), power=.25); disc(.42, .1, gloss('#fff'), (0, .1, .24)); slab([soften([(-.13, -.19), (.22, 0), (-.13, .19)], 2)], .06, gloss('#ff3f8e'), loc=(0, .1, .3))
    tube([(0, .86, 0), (.2, 1.1, .1), (.6, 1.1, 0), (.9, .8, .1), (.86, .4, .1)], .025, plastic('#fff')); ball(.1, plastic('#fff'), (.86, .34, .1)); return (-6, 24, 4)
def drop(): lathe([(0, -.9), (.3, -.86), (.55, -.62), (.62, -.32), (.52, .02), (.28, .46), (.1, .8), (0, 1)], mat('#5fc4ff', rough=.02, trans=.85, ior=1.33, coat=1)); return (0, 0, 8)
def rings():
    m = gloss('#8f63e6'); slab('M34 56Q34 14 100 14T166 56L178 158Q180 190 146 190H54Q20 190 22 158Z', .5, m, bev=.14, res=8)
    w = [[(x * .56, y * .5 + .2) for x, y in soften([(-1, -1), (1, -1), (1, 1), (-1, 1)])]]; slab(w, .04, gloss('#1f8fe6', grad=[(-.4, '#0b56c4'), (.7, '#8fe0ff')]), loc=(0, 0, .25)); puff([[(x * .55, y * .5 - .02) for x, y in soften([(-1, -.5), (1, -.5), (1, -.25), (0, .0), (-1, -.3)])]], .04, gloss('#5cc52a'), loc=(0, 0, .28), n=60)
    for x in (-.22, .24): cyl(.022, .5, gloss('#ffe04a'), (x, .12, .32))
    for x, y, c, a in ((-.22, .06, '#ff3f8e', 70), (.24, .0, '#ff8a2c', 74), (.24, .1, '#ff3f8e', 66), (-.04, .48, '#fff', 40), (-.36, .4, '#ffe04a', 30), (.4, .5, '#8be04a', 55)): torus(.09, .02, gloss(c), (x, y, .33), (a, 0, 0), n=40, k=12)
    for x in (-.4, .4): disc(.16, .16, gloss('#ffd21f'), (x, -.62, .26))
    return (-8, 20, 0)

# Rhinestones: rows of cut stones set along a shape.
hue = lambda c: mat(c, rough=.03, metal=.75, coat=1, coatrough=.01)
def along(P, step, shut=True):
    out, carry = [], 0
    for a, b in zip(P, P[1:] + P[:1] if shut else P[1:]):
        n = math.dist(a, b); t = carry
        while t < n: out.append((a[0] + (b[0] - a[0]) * t / n, a[1] + (b[1] - a[1]) * t / n)); t += step
        carry = t - n
    return out
def even(P, r):
    n = sum(math.dist(a, b) for a, b in zip(P, P[1:] + P[:1])); return along(P, n / max(3, round(n / (r * 2.05))) - 1e-6)
def stones(pts, r, c):
    o = None
    for x, y in pts:
        a = (rnd.uniform(-7, 7), rnd.uniform(-7, 7), rnd.uniform(0, 45))
        if o: again(o, (x, y, 0), a)
        else: o = gem(r, hue(c), (x, y, 0), a)
def pave(d, r, edge, fill):
    D = outline(d) if isinstance(d, str) else d
    for P in D: stones(even(P, r * 1.1), r * 1.1, edge)
    A = np.concatenate([np.array(even(P, r * .3)) for P in D]); pts = []
    for j in range(int(2.4 / (r * 1.8))):
        for i in range(int(2.4 / (r * 2.08))):
            x, y = -1.2 + i * r * 2.08 + (j % 2) * r * 1.04, -1.2 + j * r * 1.8
            if inside(D, np.array([x]), np.array([y]))[0] and np.min(np.hypot(*(A - (x, y)).T)) > r * 2.05: pts.append((x, y))
    stones(pts, r, fill)
R, K, I, G, B, N, V = '#e0123a', '#ff4f9c', '#e9f2ff', '#ffc23c', '#1f6fff', '#16b04a', '#9a4fe6'
def s_heart(): pave(HEART, .062, K, '#ffb0d4'); return (-12, 16, 0)
def s_star(): pave([star(1, .48)], .06, G, I); return (-12, -16, 0)
def s_open(): stones(even(outline(HEART)[0], .075), .075, I); stones(even([(x * .74, y * .74) for x, y in outline(HEART)[0]], .06), .06, K); return (-10, 14, 0)
def s_lips():
    pave('M8 94C40 64 66 40 86 50Q100 62 114 50C134 40 160 64 192 94Q146 88 100 92Q54 88 8 94Z', .05, R, '#ff2f55'); pave('M12 102Q54 98 100 102Q146 98 188 102C158 156 42 156 12 102Z', .05, R, '#ff2f55'); return (-10, 14, 0)
def s_fly():
    for w in WING: pave(w, .052, V, '#ff9fe0'); pave(mirrored(w), .052, V, '#ff9fe0')
    stones([(0, -.42 + i * .13) for i in range(7)], .07, I); return (-16, 12, 8)
def s_cherry():
    stones(along([(-.4, -.2), (-.3, .2), (-.05, .55), (.24, .78)], .08, False) + along([(.42, -.24), (.46, .2), (.38, .5), (.24, .78)], .08, False), .04, N); pave([[(x * .42 + .56, y * .2 + .78) for x, y in soften([(-1, 0), (0, 1), (1, .3), (.2, -.8)], 2)]], .042, N, '#7be04a')
    for x, y in ((-.44, -.52), (.42, -.58)): pave([[(x + .33 * math.cos(t), y + .33 * math.sin(t)) for t in (i * math.pi / 24 for i in range(48))]], .05, R, '#ff3f60')
    return (-10, 14, 0)
def s_crown():
    pave('M18 60L58 104L100 38L142 104L182 60L166 166H34Z', .055, G, I); stones([(-.82, .5), (0, .74), (.82, .5)], .12, K); return (-10, -14, 0)
def s_word(t, c, d):
    def f(): pave([soften(q, 1) for q in word_shape(t, 'titan-one', 74, 5)], .033, c, d); return (-10, 14, 5)
    return f
def s_gem():
    o = gem(1, hue('#5fb0ff'), h=.42)
    for c in ('#1450e0', '#2f7fff', '#a8d8ff', '#0b2fa0', '#e4f4ff'): o.data.materials.append(hue(c))
    for q in o.data.polygons: q.material_index = 0 if q.index == 0 else rnd.randrange(6)
    return (-26, 16, 8)
def s_strip():
    for i, c in enumerate((K, I, V, I, B, I, N, I, G)): r = .14 if i % 2 == 0 else .1; gem(r, hue(c), ((i - 4) * .25, 0, 0), (0, 0, i * 9)); torus(r * 1.02, .018, gold(), ((i - 4) * .25, 0, .01), n=40, k=10)
    return (-24, 14, 8)

Y2K = lambda **k: chrome('#eef1f8', rough=.04, **k)
IRI = lambda **k: chrome('#e9e6ff', rough=.05, film=380, **k)
def c_blob():
    p = [((.74 + .2 * math.cos(5 * t)) * math.cos(t + .31), (.74 + .2 * math.cos(5 * t)) * math.sin(t + .31)) for t in (i * math.pi / 90 for i in range(180))]; puff([p], .3, Y2K()); return (-12, 20, 0)
def spark(r=.1): return [(math.copysign(abs(math.cos(t)) ** 3.4, math.cos(t)), math.copysign(abs(math.sin(t)) ** 3.4, math.sin(t))) for t in (i * math.pi / 100 for i in range(200))]
def c_spark(): puff([spark()], .2, Y2K()); puff([[(x * .4 + .72, y * .4 + .7) for x, y in spark()]], .09, Y2K(), n=90); return (-8, 20, 8)
def c_tribal():
    d = 'M100 8C108 46 126 62 186 40C164 78 140 84 128 92C150 98 170 116 176 150C152 128 132 122 118 124C122 146 114 172 100 192C86 172 78 146 82 124C68 122 48 128 24 150C30 116 50 98 72 92C60 84 36 78 14 40C74 62 92 46 100 8Z'; puff(d, .2, Y2K()); return (-14, 18, 0)
def c_word(): puff(word_shape('2000', 'chango', 72, 1), .2, IRI(), n=230); return (-10, 18, 4)
def c_drip():
    puff('M100 176C40 134 10 104 10 62C10 32 32 16 54 16C76 16 92 30 100 46C108 30 124 16 146 16C168 16 190 32 190 62C190 80 178 98 160 118Q160 160 152 160Q144 160 145 134Q136 144 128 152Q129 190 119 190Q110 190 112 166Z', .34, Y2K()); return (-8, -18, 0)
W = lambda c: chrome(c, rough=.09)
def foil(d, c, h=.4, **k):
    def f(): puff(d() if callable(d) else d, h, W(c), wrinkle=k.get('w', .14), n=k.get('n', 170)); return k.get('t', (-6, 16, 5))
    return f
text = lambda s, size=78, f='titan-one': lambda: [soften(c, 2) for c in word_shape(s, f, size, 4)]

AERO = {'Glass butterfly': butterfly, 'Fish bowl': bowl, 'Glossy goldfish': goldfish, 'Dewy leaf': leaf, 'Bright globe': globe, 'Water ring game': rings, 'Glossy sun': sun, 'Weather': weather, 'Chat pals': pals, 'Glossy speech': speech, 'Pocket player': player, 'Water drop': drop}
STONES = {'Stone heart': s_heart, 'Stone star': s_star, 'Open heart': s_open, 'Stone lips': s_lips, 'Stone butterfly': s_fly, 'Stone cherries': s_cherry, 'Stone crown': s_crown, 'Babe': s_word('BABE', K, '#ffc0dc'), 'Love': s_word('LOVE', R, '#ff7f9f'), 'Two thousand four': s_word('2004', B, I), 'Big gem': s_gem, 'Gem strip': s_strip}
CHROME = {'Chrome heart': foil(HEART, '#eef1f8', w=0), 'Chrome star': foil(lambda: [soften(star(1, .5))], '#eef1f8', w=0), 'Chrome butterfly': foil(FLY, '#eef1f8', .24, w=0, t=(-14, 20, 8)), 'Chrome sparkle': c_spark, 'Chrome blob': c_blob, 'Chrome tribal': c_tribal, 'Two thousand': c_word, 'Dripping heart': c_drip}
FOIL = {'Pink heart balloon': foil(HEART, '#ff3f8e'), 'Gold star balloon': foil(lambda: [soften(star(1, .5), 2)], '#ffc24a', t=(-6, -16, 0)), 'Silver moon balloon': foil('M128 12C64 10 18 52 18 102C18 154 64 192 122 188C146 186 164 176 176 162C126 168 88 142 88 100C88 58 112 36 150 24Z', '#dfe5f2', .3), 'Love balloon': foil(text('LOVE', 74), '#ff2f55', .2, n=240), 'Party balloon': foil(text('PARTY', 62), '#8f5fff', .17, n=260), 'Cute balloon': foil(text('CUTE', 74), '#ff7fc8', .2, n=240), 'Lightning balloon': foil(lambda: [soften(outline('M118 6L36 112H92L74 194L166 82H108Z')[0], 2)], '#3fb4ff', .26), 'Flower balloon': foil(lambda: [[((.8 + .16 * math.cos(6 * t)) * math.cos(t), (.8 + .16 * math.cos(6 * t)) * math.sin(t)) for t in (i * math.pi / 120 for i in range(240))]], '#ff9a3c', .32)}
