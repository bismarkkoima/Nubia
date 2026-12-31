"""Gadgets, Groovy, Glam, Toy box and Dolls."""
from kit import *
from pack_paper import HEART
from pack_shine import star, soften, fish, gel, word_shape, text, hue
INK = '#1c1d24'
ngon = lambda n, r, a=0, x=0, y=0: [(x + r * math.cos(2 * math.pi * i / n + a), y + r * math.sin(2 * math.pi * i / n + a)) for i in range(n)]
rr = lambda w, h, r, x=0, y=0: [(x + sx * (w / 2 - r) + r * math.cos(a), y + sy * (h / 2 - r) + r * math.sin(a)) for sx, sy, a0 in ((1, 1, 0), (-1, 1, 90), (-1, -1, 180), (1, -1, 270)) for a in (math.radians(a0 + i * 15) for i in range(7))]
bar = lambda *p: tube(*p, straight=True)

# ---------------------------------------------------------------- gadgets
def cassette():
    b = plastic('#2b2d36'); slab([rr(2, 1.28, .07), ngon(28, .13, 0, -.38, .05), ngon(28, .13, 0, .38, .05)], .2, b, bev=.025)
    a = '<rect width="200" height="200" fill="#fff4dc"/><rect y="84" width="200" height="10" fill="#ffc62c"/><rect y="94" width="200" height="10" fill="#ff8a3c"/><rect y="104" width="200" height="10" fill="#e2485a"/><rect y="114" width="200" height="30" fill="#8c2f6b"/><path d="M26 72H174" stroke="#aaa"/>' + word('road trip mix 87', 100, 69, 15, 'pacifico', '#22307e') + word('A', 22, 82, 12, 'anton', INK)
    slab([rr(1.74, .84, .05, 0, .1), rr(1.12, .3, .13, 0, .05)], .02, mat(art=a, rough=.55), loc=(0, 0, .105), bev=.004)
    slab([rr(.4, .22, .03, 0, .05)], .02, glass('#8a6a5a', rough=.1), loc=(0, 0, .1), bev=.004); cyl(.3, .1, matte('#4a2a1c'), (-.38, .05, -.02), (90, 0, 0)); cyl(.2, .1, matte('#4a2a1c'), (.38, .05, -.02), (90, 0, 0))
    for s in (-1, 1):
        torus(.09, .025, plastic('#fff'), (s * .38, .05, .07), n=36, k=10)
        for i in range(6): box((.035, .03, .05), plastic('#fff'), (s * .38 + .07 * math.cos(i * 1.047), .05 + .07 * math.sin(i * 1.047), .07), (0, 0, i * 60), r=.005)
    slab('M42 164L50 134H150L158 164Z', .06, b, loc=(0, 0, .1), bev=.02)
    for x, y in ((-.92, .56), (.92, .56), (-.92, -.56), (.92, -.56)): disc(.035, .03, steel(), (x, y, .1), bev=.006)
    return (-12, 24, 6)
def boombox():
    b = plastic('#e23b3b'); d = plastic(INK); box((2.2, 1.16, .5), b, r=.1)
    for s in (-1, 1):
        disc(.42, .1, steel(), (s * .66, -.1, .24)); disc(.37, .12, matte('#26262c', bump=(90, 1)), (s * .66, -.1, .25)); ball((.15, .15, .06), chrome(), (s * .66, -.1, .3))
        for r in (.22, .3): torus(r, .012, matte('#55565e'), (s * .66, -.1, .32))
    box((.44, .34, .06), d, (0, .0, .26), r=.03); box((.36, .22, .03), glass('#a0b4c8', alpha=.7), (0, .02, .29), r=.02)
    for i in range(6): box((.06, .08, .1), chrome(), (-.2 + i * .08, -.32, .25), r=.012)
    box((1.96, .17, .03), mat(art='<rect width="200" height="200" fill="#f4eccf"/>' + ''.join(f'<path d="M{x} 96V{104 if x % 20 else 108}" stroke="#222" stroke-width="1"/>' for x in range(6, 200, 5)), rough=.3, coat=1), (0, .43, .25), r=.01); box((.02, .17, .04), plastic('#ff5a1f'), (.3, .43, .26), r=.004)
    for s in (-1, 1): box((.08, .4, .12), d, (s * .92, .72, 0), r=.03)
    box((1.92, .1, .16), d, (0, .9, 0), r=.045); bar([(.8, .55, -.2), (1.3, 1.5, -.3)], .016, chrome()); ball(.03, chrome(), (1.3, 1.5, -.3)); return (12, -24, 0)
def flip():
    m = gloss('#ff6fb5'); g = plastic('#ffd3ea')
    with made() as t:
        slab([rr(.92, 1.16, .2)], .12, m, loc=(0, .62, 0), bev=.05); slab([rr(.7, .74, .06)], .02, gloss(INK), loc=(0, .62, .06), bev=.006); slab([rr(.6, .62, .02)], .02, mat(glow=.55, rough=.2, art='<rect width="200" height="200" fill="#a9dcff"/>' + word('12:45', 100, 96, 17, 'vt323', '#10305a') + word('new msg!', 100, 112, 12, 'vt323', '#90004a')), loc=(0, .62, .07), bev=.004); slab([rr(.2, .03, .014)], .02, d_(), loc=(0, 1.09, .06), bev=.004)
    group(t.all, (0, .02, 0), (24, 0, 0))
    slab([rr(.92, 1.16, .2)], .15, m, loc=(0, -.62, 0), bev=.05); cyl(.09, .8, g, (0, 0, .03), (0, 0, 90)); torus(.14, .025, chrome(), (0, -.27, .085)); disc(.09, .03, g, (0, -.27, .08))
    for r in range(4):
        for c in range(3): box((.2, .1, .05), g, (-.25 + c * .25, -.56 - r * .15, .08), r=.03); letters('123456789*0#'[r * 3 + c], .1, matte('#a02a68'), 'fredoka', (-.25 + c * .25, -.56 - r * .15, .108), depth=.006, bev=.001)
    for s, c in ((-1, '#3fbf5a'), (1, '#e8413c')): box((.18, .09, .05), plastic(c), (s * .28, -.27, .08), r=.03)
    bar([(.34, .06, -.02), (.34, .2, -.04)], .04, m); tube([(-.42, -1.08, 0), (-.6, -1.2, .05), (-.55, -1.42, .05)], .012, chrome()); puff([[(x * .13 - .55, y * .13 - 1.54) for x, y in outline(HEART)[0]]], .06, gloss('#ff2f55'), loc=(0, 0, .05), n=40); return (-14, -28, 6)
d_ = lambda: plastic('#2a2b33')
def camera():
    b = plastic('#f4efe4'); d = plastic(INK); slab([soften([(-1, -.75), (1, -.75), (1, .1), (.78, .72), (-.78, .72), (-1, .1)], 2)], .8, b, bev=.1); box((1.82, .16, .5), d, (0, -.62, .22), r=.05); box((1.3, .02, .3), matte('#000'), (0, -.62, .47), r=.005)
    disc(.42, .2, d, (0, -.08, .45)); disc(.33, .26, plastic('#3a3c46'), (0, -.08, .47)); ball((.24, .24, .1), mat('#16204a', rough=.02, coat=1, metal=.4), (0, -.08, .6)); torus(.42, .03, plastic('#ff7a2c'), (0, -.08, .56))
    box((.5, .26, .08), mat('#e8f0ff', rough=.1, coat=1, bump=(50, .5)), (-.42, .5, .4), r=.03); box((.36, .26, .08), gloss(INK), (.42, .5, .4), r=.04); disc(.09, .1, plastic('#e2323c'), (.72, .1, .42)); box((.5, .06, .02), plastic('#2fb8a8'), (-.62, -.34, .4), r=.005); return (12, -28, 0)
def handheld():
    slab([rr(2.1, 1.04, .3)], .26, plastic('#ff9a2c'), bev=.09); slab([rr(1.0, .78, .08)], .04, gloss(INK), loc=(0, .02, .13), bev=.012)
    px = ''.join(f'<rect x="{62 + x * 4.6}" y="{74 + y * 4.6}" width="4.7" height="4.7" fill="#1d3a22"/>' for y, r in enumerate(('.......#........', '......###.......', '.....#####......', '....##.#.##.....', '....#######.....', '......#.#.......', '................', '..##........##..', '.####......####.', '################')) for x, c in enumerate(r) if c == '#')
    slab([rr(.8, .58, .02)], .02, mat(art='<rect width="200" height="200" fill="#9fc45a"/>' + px, rough=.15, coat=1, glow=.12), loc=(0, .03, .15), bev=.004); box((.3, .1, .07), d_(), (-.77, .06, .14), r=.02); box((.1, .3, .07), d_(), (-.77, .06, .14), r=.02)
    for x, y, c in ((.72, -.06, '#e2323c'), (.88, .16, '#2f6fe0')): disc(.095, .08, gloss(c), (x, y, .14))
    for i in range(3): box((.16, .025, .01), d_(), (.76, -.3 - i * .05, .13), (0, 0, 20), r=.004)
    for s in (-1, 1): box((.18, .06, .05), d_(), (s * .12 - .77, -.3, .13), (0, 0, 20), r=.02)
    return (-16, -26, 6)
RAINBOW = ''.join(f'<path d="M100 100L{100 + 150 * math.cos(math.radians(a)):.1f} {100 + 150 * math.sin(math.radians(a)):.1f}L{100 + 150 * math.cos(math.radians(a + 2)):.1f} {100 + 150 * math.sin(math.radians(a + 2)):.1f}Z" fill="hsl({(a * 4) % 360},{int(90 * max(0, math.cos(math.radians(a * 2 - 60))) ** 1.5)}%,{int(84 - 14 * max(0, math.cos(math.radians(a * 2 - 60))))}%)"/>' for a in range(0, 360))
def cd():
    slab([ngon(120, 1), ngon(60, .12)], .03, chrome('#dfe3ee', rough=.16, art=RAINBOW), bev=.008); slab([ngon(80, .34), ngon(60, .12)], .035, glass('#eef2ff', rough=.05), bev=.008); torus(.36, .008, chrome(), (0, 0, .015)); torus(.96, .006, chrome(), (0, 0, .015)); letters('summer 99', .22, matte('#1c1d8a'), 'pacifico', (0, .62, .02), depth=.004, bev=.001); return (-24, 28, 10)
def tv():
    b = mat('#8a5226', rough=.4, coat=.4, spots=('#5a3214', 4, .8)); box((2, 1.5, 1), b, r=.1); box((1.86, 1.36, .1), plastic('#d9cdb4'), (0, 0, .48), r=.05); box((1.3, 1.1, .08), d_(), (-.22, 0, .52), r=.2, seg=8)
    bars = ''.join(f'<rect x="{38 + i * 16}" width="17" height="200" fill="{c}"/>' for i, c in enumerate(('#e8e8e8', '#e8dc2c', '#2cd8d8', '#2cc83c', '#d83cc8', '#d8322c', '#2c3cd8')))
    o = ball((.6, .5, .09), mat(art='<g transform="translate(5 0)">' + bars + '</g>', rough=.08, coat=1, glow=.35), (-.22, 0, .53)); bend(o, lambda x, y, z: (math.copysign(abs(x / .6) ** .45, x) * .6 * (1 if abs(y) < .499 else 1), math.copysign(abs(y / .5) ** .45, y) * .5, z))
    for y in (.4, .08): disc(.13, .1, chrome(), (.68, y, .55)); box((.03, .2, .05), d_(), (.68, y, .61), (0, 0, 30), r=.01)
    for i in range(6): box((.3, .02, .02), d_(), (.68, -.2 - i * .06, .53), r=.005)
    ball((.22, .12, .14), d_(), (0, .78, 0))
    for s in (-1, 1): bar([(0, .8, 0), (s * .75, 1.6, -.1)], .016, chrome()); ball(.035, chrome(), (s * .75, 1.6, -.1)); [bar([(s * .7, -.7, z), (s * .86, -1.1, z * 1.2)], .04, b) for z in (.35, -.35)]
    return (8, -24, 0)
def joystick():
    box((1.5, .4, 1.4), plastic(INK), (0, -.7, 0), r=.09); lathe([(0, -.5), (.4, -.5), (.38, -.42), (.24, -.34), (.2, -.2), (.1, -.14)], rubber('#33343c')); cyl(.09, .8, steel(), (0, .1, 0)); lathe([(0, .2), (.12, .22), (.2, .5), (.24, .8), (.16, .98), (0, 1.02)], gloss('#e2223c'))
    lathe([(0, 0), (.16, 0), (.16, .08), (.13, .12), (0, .13)], gloss('#ffb81f'), (-.48, -.5, .44)); tube([(.5, -.8, -.7), (.9, -.85, -1), (1.3, -.86, -.4), (1.5, -.88, .2)], .035, rubber(INK)); return (28, -26, 0)
def vhs():
    box((2, 1.1, .3), plastic('#22232a', rough=.4), r=.03); slab([rr(1.3, .5, .02, 0, .06)], .02, mat(art='<rect width="200" height="200" fill="#fdf8ea"/><rect y="68" width="200" height="8" fill="#ff5a3c"/><rect y="76" width="200" height="4" fill="#ffb81f"/><rect y="80" width="200" height="4" fill="#2fb8a8"/>' + word('birthday 1994', 100, 105, 17, 'pacifico', '#22307e'), rough=.7), loc=(0, 0, .15), bev=.004)
    for s in (-1, 1): disc(.17, .03, plastic('#eee'), (s * .8, .06, .14)); box((.24, .5, .02), glass('#777', alpha=.5), (s * .8, .06, .16), r=.008)
    for i in range(16): box((.03, .1, .02), plastic('#22232a'), (-.75 + i * .1, -.42, .15), r=.005)
    return (-14, 24, 8)
def phones():
    tube([(-.82, 0, 0), (-.8, .55, 0), (-.45, .98, 0), (0, 1.1, 0), (.45, .98, 0), (.8, .55, 0), (.82, 0, 0)], .045, chrome()); tube([(-.6, .86, 0), (0, 1.09, 0), (.6, .86, 0)], .09, leather(INK))
    for s in (-1, 1): cyl(.36, .2, plastic('#2a4fd8'), (s * .86, -.16, 0), (0, 0, 90)); o = torus(.24, .13, rubber('#ff8a2c', bump=(40, .6)), (s * .68, -.16, 0), (0, 90, 0)); disc_ = cyl(.17, .24, chrome(), (s * .86, -.16, 0), (0, 0, 90), bev=.03)
    tube([(-.86, -.5, 0), (-.8, -.9, .1), (-.3, -1, .2), (.1, -.8, .3), (.3, -1.05, .3)], .022, rubber(INK)); return (8, 34, 6)
def pager():
    slab([rr(1.7, 1.1, .16)], .4, plastic(INK), bev=.09); slab([rr(1.3, .4, .05)], .03, mat(art='<rect width="200" height="200" fill="#a8c48a"/>' + word('CALL ME 143', 100, 106, 20, 'vt323', '#1a2a18'), rough=.1, coat=1), loc=(0, .16, .2), bev=.01)
    for x, c in ((-.45, '#2fb8a8'), (0, '#ff5fa8'), (.45, '#ffc21f')): slab([rr(.28, .15, .07)], .08, gloss(c), loc=(x, -.28, .2), bev=.03)
    return (-18, 26, 4)
def telephone():
    r = gloss('#e0202c'); o = box((1.7, .55, 1.5), r, (0, -.6, 0), r=.16, seg=8); bend(o, lambda x, y, z: (x * (1 - .2 * (y + .28)), y + (z < 0) * .0, z * (1 - .25 * (y + .28)))); 
    with made() as g:
        disc(.5, .06, plastic('#f4f0e6'), (0, 0, 0)); slab([ngon(80, .47)] + [ngon(24, .072, 0, .34 * math.cos(a), .34 * math.sin(a)) for a in (math.radians(-30 + i * 30) for i in range(10))], .05, glass('#fff', rough=.1, alpha=.8), loc=(0, 0, .07), bev=.012); disc(.18, .06, r, (0, 0, .08))
    group(g.all, (0, -.26, .42), (-52, 0, 0))
    for s in (-1, 1): box((.12, .3, .3), r, (s * .4, -.24, -.3), r=.05)
    tube([(-.95, .02, -.3), (-.7, .24, -.3), (0, .3, -.3), (.7, .24, -.3), (.95, .02, -.3)], .13, r, radii=[1.2, 1, .8, 1, 1.2])
    for s in (-1, 1): lathe([(0, -.16), (.27, -.16), (.28, -.1), (.2, .06), (.1, .12), (0, .13)], r, (s * .92, .0, -.3))
    tube([(-.92 - .05 * math.cos(i * .9) - i * .003, -.18 - i * .009, -.3 + .05 * math.sin(i * .9)) for i in range(75)], .018, rubber(INK)); return (24, -22, 0)
def video():
    b = d_(); box((.8, .8, 1.9), b, r=.09); cyl(.3, .4, b, (0, .02, 1.05), (90, 0, 0)); cyl(.33, .1, plastic('#444'), (0, .02, 1.2), (90, 0, 0)); ball((.24, .24, .07), mat('#241a50', rough=.02, coat=1, metal=.4), (0, .02, 1.24)); box((.3, .26, .9), b, (.2, .54, .1), r=.06); box((.06, .5, 1.1), plastic('#555'), (-.42, 0, -.2), r=.02)
    box((.6, .03, .5), leather(INK), (0, .72, -.4), r=.01); ball(.05, mat('#ff2020', glow=3), (.3, .3, .96)); cyl(.07, .5, matte('#222', bump=(80, 1)), (-.28, .5, .8), (90, 0, 0)); letters('ZOOMO', .2, plastic('#eee'), 'righteous', (.41, -.2, -.1), (0, 90, 0), depth=.02, bev=.003); return (14, -48, 0)
GADGETS = {'Mix tape': cassette, 'Boombox': boombox, 'Pink flip phone': flip, 'Instant camera': camera, 'Handheld game': handheld, 'Shiny disc': cd, 'Wooden TV': tv, 'Joystick': joystick, 'Home video tape': vhs, 'Headphones': phones, 'Pager': pager, 'Dial telephone': telephone, 'Camcorder': video}

# ---------------------------------------------------------------- groovy
def disco():
    m, c = chrome('#e9edf6', rough=.04), []; R = .86; ball(R * .985, matte('#555'))
    v, f = [], []
    for i in range(22):
        a0, a1 = [math.pi * (i + k) / 22 - math.pi / 2 for k in (.05, .95)]; n = max(4, round(44 * math.cos((a0 + a1) / 2)))
        for j in range(n):
            b0, b1 = [2 * math.pi * (j + k) / n for k in (.05, .95)]; q = Vector((math.cos((a0 + a1) / 2) * math.sin((b0 + b1) / 2), math.sin((a0 + a1) / 2), math.cos((a0 + a1) / 2) * math.cos((b0 + b1) / 2)))
            q += Vector((rnd.uniform(-.05, .05), rnd.uniform(-.05, .05), rnd.uniform(-.05, .05))); q.normalize(); mid = None; k = len(v); P = [Vector((math.cos(a) * math.sin(b), math.sin(a), math.cos(a) * math.cos(b))) * R for a, b in ((a0, b0), (a0, b1), (a1, b1), (a1, b0))]; o = sum(P, Vector()) / 4
            v += [tuple(p - q * (p - o).dot(q) + q * .012) for p in P]; f.append((k, k + 1, k + 2, k + 3))
    add(mesh(v, f), m, smooth=1); cyl(.12, .12, chrome(), (0, .9, 0)); torus(.07, .016, chrome(), (0, 1.02, 0)); return (10, 0, 0)
def daisy(pet='#fffdf6', mid='#ffb81f', n=11):
    p = soften([(-.12, .15), (.12, .15), (.23, .7), (.13, .98), (-.13, .98), (-.23, .7)], 3)
    for r, k, z in ((0, 1, 0), (180 / n, .92, -.05)):
        for i in range(n): puff([[(x * k, y * k) for x, y in p]], .06, mat(pet, rough=.5, sss=.3), loc=(0, 0, z), rot=(-10, 0, r + i * 360 / n), n=50)
    ball((.27, .27, .16), mat(mid, rough=.8, bump=(60, 1.2, 2)), (0, 0, .04)); return (-20, 14, 0)
def mushroom():
    lathe([(0, -.95), (.26, -.93), (.34, -.75), (.25, -.4), (.2, -.05), (.2, .1), (0, .1)], mat('#f6ecd6', rough=.6, sss=.3, bump=(12, .3))); lathe([(0, .02), (.5, .0), (.86, -.08), (.93, .02), (.82, .38), (.5, .72), (0, .86)], gloss('#e0232c', sss=.1))
    for a, e, r in ((0, 40, .15), (50, 18, .11), (-48, 20, .13), (100, 40, .12), (-100, 42, .12), (24, 68, .1), (-28, 64, .08), (12, 12, .08), (180, 40, .14)):
        a, e = math.radians(a), math.radians(e); y = .04 + .82 * math.sin(e); R = .93 * math.cos(e) ** .8; ball((r, r, .045), mat('#fff8ea', rough=.7), (R * math.sin(a), y, R * math.cos(a)), (-math.degrees(e), math.degrees(a), 0))
    tube([(.21 * math.sin(i * .42) * 1.25, -.12 + .03 * math.sin(i * 2), .21 * math.cos(i * .42) * 1.25) for i in range(15)], .03, mat('#f6ecd6', rough=.6, sss=.3), closed=True); return (10, 0, 6)
def peace():
    m = gold(); torus(.84, .1, m); [bar([(0, 0, 0), (.84 * math.cos(math.radians(a)), .84 * math.sin(math.radians(a)), 0)], .09, m) for a in (90, 270, 225, 315)]; ball(.09, m); torus(.1, .03, m, (0, 1.02, 0), (0, 90, 0)); return (-10, 26, 0)
def vinyl():
    g = [(0, -.02), (0, -.02)]; prof = [(.0, .02), (.34, .02), (.34, .02)] + [(.36 + i * .0125, .02 + (.006 if i % 2 else 0) * (0 if i % 13 == 0 else 1)) for i in range(50)] + [(1, .015), (1, -.015), (0, -.015)]
    lathe(prof, mat('#101014', rough=.18, coat=.6), rot=(90, 0, 0), n=160, smooth=10, fine=False); slab([ngon(90, .33)], .05, mat(art='<rect width="200" height="200" fill="#ff8a2c"/><circle cx="100" cy="100" r="24" fill="#ffd23c"/>' + word('SUNDAY SOUL', 100, 86, 8.4, 'righteous', '#7a1f3c') + word('side a  -  33 rpm', 100, 122, 6, 'vt323', '#7a1f3c'), rough=.6)); disc(.02, .06, matte('#ddd')); return (-26, 22, 0)
def lava():
    m = steel(); lathe([(0, -1), (.44, -1), (.46, -.96), (.24, -.5), (.34, -.34), (0, -.34)], m); lathe([(0, .74), (.17, .74), (.12, 1), (0, 1.02)], m); prof = [(0, -.34), (.33, -.34), (.36, -.2), (.3, .2), (.17, .74), (0, .74)]
    lathe(prof, mat('#8a3fff', rough=.02, trans=.9, ior=1.15, coat=1, alpha=.75)); w = mat('#ff5a1f', glow=1.1, rough=.3)
    for x, y, r in ((0, -.3, .24), (.05, .02, .14), (-.08, .28, .11), (.03, .52, .08), (-.12, -.05, .06), (.12, .32, .05)): ball((r, r * 1.2, r), w, (x, y, 0))
    return (8, 0, 0)
def skate():
    b = leather('#fff'); slab('M52 14Q50 60 54 96Q40 118 44 146H168Q176 118 146 108Q118 100 112 78L112 14Z', .44, b, bev=.16, res=8, loc=(0, .1, 0)); slab('M40 146H172V156H40Z', .46, plastic('#ff5f8f'), bev=.03, loc=(0, .1, 0)); box((1.1, .06, .3), steel(), (.02, -.56, 0), r=.02)
    for x in (-.34, .42):
        for z in (.2, -.2): cyl(.2, .17, gloss('#ffc21f'), (x, -.76, z), (90, 0, 0)); cyl(.08, .19, steel(), (x, -.76, z), (90, 0, 0))
    ball((.1, .13, .13), rubber('#ff5f8f'), (.72, -.56, 0))
    for i in range(6): y = .82 - i * .13; tube([(.0 + i * .02, y, .24), (.09 + i * .035, y - .02, .16), (.14 + i * .04, y - .03, 0)], .02, matte('#ff5f8f'))
    for i, c in enumerate(('#ff5f3c', '#ffc21f', '#2fb8e0')): slab([[(x, y - i * .11) for x, y in ((-.44, .32), (.1, .2), (.1, .12), (-.44, .24))]], .47, plastic(c), loc=(-.02, 0, 0), bev=.012)
    return (6, 22, -4)
def guitar():
    m = gloss('#c8641c', spots=('#7a2f0c', 2, .5)); slab([soften([(-.34, .02), (-.3, -.22), (-.5, -.5), (-.42, -.95), (0, -1.08), (.42, -.95), (.5, -.5), (.3, -.22), (.34, .02), (0, .1)], 3)], .22, m, bev=.03); disc(.15, .02, matte('#160a04'), (0, -.3, .11)); torus(.16, .015, gold(), (0, -.3, .115)); box((.36, .07, .04), matte('#3a1c0c'), (0, -.74, .13), r=.01)
    box((.13, 1.16, .07), matte('#3a1c0c'), (0, .5, .13), r=.015); box((.22, .32, .05), m, (0, 1.2, .1), (-10, 0, 0), r=.02)
    for i in range(12): box((.13, .008, .01), chrome(), (0, 1.02 - i * .085, .168), r=.002)
    for i in range(6): x = -.05 + i * .02; bar([(x, -.74, .165), (x, 1.06, .18)], .0035, chrome()); ball(.028, chrome(), ((-1 if i < 3 else 1) * .13, 1.1 + i % 3 * .1, .1))
    return (-8, 18, -28)
def ring():
    d = plastic('#e8d9b8'); 
    for k, c in enumerate(('#ff5f3c', '#ffa62c', '#ffd84a', '#7bcf5a', '#3fb8e0')): torus(.95 - k * .13, .066, gloss(c), arc=180, n=60); [ball(.066, gloss(c), (s * (.95 - k * .13), 0, 0), n=16) for s in (-1, 1)]
    w = gloss('#f4f9ff', sss=.3)
    for s in (-1, 1):
        for x, y, r in ((-.2, 0, .17), (0, .08, .22), (.2, -.0, .17), (0, -.08, .18)): ball(r, w, (s * .7 + x, y - .04, .06))
    return (-6, 16, 0)
GROOVY = {'Disco ball': disco, 'Daisy': daisy, 'Mushroom': mushroom, 'Peace pendant': peace, 'Soul record': vinyl, 'Lava lamp': lava, 'Roller skate': skate, 'Guitar': guitar, 'Rainbow': ring}

# ---------------------------------------------------------------- glam
def lipstick():
    g = gold(); lathe([(0, -1), (.33, -1), (.35, -.97), (.35, -.97), (.35, -.3), (.33, -.28), (0, -.28)], gloss('#17141c')); cyl(.29, .36, g, (0, -.12, 0)); torus(.345, .02, g, (0, -.34, 0), (90, 0, 0)); o = cyl(.23, .9, mat('#d4123c', rough=.28, coat=.4, sss=.1), (0, .4, 0), bev=.06); bend(o, lambda x, y, z: (x, y - max(0, (y - .1)) * (.62 * (x + .23) / .46), z)); return (12, 0, -14)
def polish():
    slab([soften([(-.6, -.9), (.6, -.9), (.62, -.1), (.2, .12), (-.2, .12), (-.62, -.1)], 2)], .6, glass('#fff', ior=1.3, alpha=.6), bev=.12, res=8); slab([soften([(-.5, -.8), (.5, -.8), (.52, -.16), (-.52, -.16)], 2)], .44, gloss('#ff2f9a', sss=.1), bev=.1); lathe([(0, .1), (.24, .1), (.25, .14), (.17, .98), (.12, 1.03), (0, 1.04)], gloss('#17141c')); letters('diva', .34, gold(), 'pacifico', (0, -.45, .31), depth=.02, bev=.004); return (8, -20, 6)
def shades(c='#ff2f7f', l='#c2578c'):
    m = gloss(c)
    for s in (-1, 1):
        with made() as g: p = outline(HEART)[0]; slab([p, [(x * .8, y * .8 + .02) for x, y in p]], .18, m, bev=.07); slab([[(x * .82, y * .82 + .02) for x, y in p]], .03, mat('#7a2050', rough=.03, coat=1, metal=.5, grad=[(-.9, '#ff9fc8'), (.8, '#5a1038')]), bev=.01)
        group(g.all, (s * .56, 0, 0), (0, s * 6, 0), k=.5)
    tube([(-.14, .12, .03), (0, .18, .05), (.14, .12, .03)], .055, m); [tube([(s * 1.0, .2, -.06), (s * 1.08, .2, -.18), (s * 1.06, .16, -1.1), (s * 1.02, -.1, -1.4)], .04, m) for s in (-1, 1)]; return (12, -24, 4)
def bag():
    m = leather('#ff8fc0', coat=.4); o = box((1.7, 1.15, .6), m, (0, -.35, 0), r=.2, seg=8); bend(o, lambda x, y, z: (x * (1 - .14 * y), y, z * (1 - .5 * y))); slab([soften([(-.86, .26), (.86, .26), (.84, -.1), (.3, -.42), (-.3, -.42), (-.84, -.1)], 2)], .07, leather('#ff6fae', coat=.4), loc=(0, 0, .3), rot=(-8, 0, 0), bev=.03)
    tube([(-.52, .2, 0), (-.5, .7, 0), (0, 1.02, 0), (.5, .7, 0), (.52, .2, 0)], .055, leather('#ff6fae')); [torus(.08, .022, gold(), (s * .52, .2, .04)) for s in (-1, 1)]; puff([[(x * .16, y * .16) for x, y in c] for c in outline(HEART)], .07, gold(), loc=(0, -.42, .4), n=50); return (10, -24, 0)
def perfume():
    puff([[(x * .85, y * .75 - .3) for x, y in c] for c in outline(HEART)], .36, mat('#ff9fc8', rough=.02, trans=.7, ior=1.35, coat=1), power=.4); cyl(.14, .2, gold(), (0, .22, 0)); cyl(.17, .1, gold(), (0, .34, 0)); ball((.24, .22, .24), glass('#ffd6ea', trans=.7), (0, .58, 0)); box((.5, .22, .03), gold(), (0, -.22, .35), r=.02); letters('amour', .15, matte('#7a1f4a'), 'lobster', (0, -.22, .37), depth=.01, bev=.002); return (6, -16, 5)
def clipb():
    from pack_shine import WING, mirrored
    for w, c in zip(WING, ('#b06fff', '#ff8fe0')):
        for d, s in ((outline(w), 1), (mirrored(w), -1)):
            m = plastic(c, trans=.45, rough=.15, sss=.1); puff(d, .1, m, rot=(0, s * 28, 0)); puff([[(x * .55 - (.24 if s > 0 else -.24), y * .55 + (.2 if y > -.09 and w is WING[0] else -.2)) for x, y in q] for q in d], .05, chrome('#fff', film=420, rough=.2), loc=(0, 0, .1), rot=(0, s * 28, 0), n=60)
    lathe([(0, -.5), (.06, -.4), (.08, 0), (.06, .3), (0, .4)], plastic('#6a2fc8')); [tube([(0, .34, .02), (s * .14, .56, .04), (s * .3, .64, .02)], .018, plastic('#6a2fc8')) for s in (-1, 1)]; [ball(.04, plastic('#6a2fc8'), (s * .3, .64, .02)) for s in (-1, 1)]; return (-16, 18, 10)
def compact():
    m = gloss('#ff9fd0')
    disc(.72, .16, m, (0, -.1, 0), (-68, 0, 0)); disc(.6, .02, mat('#f0b890', rough=.8, bump=(50, .3)), (0, -.02, .03), (-68, 0, 0)); torus(.62, .02, gold(), (0, -.02, .03), (-68, 0, 0))
    disc(.72, .12, m, (0, .72, -.72), (-12, 0, 0)); disc(.61, .02, chrome('#f7faff', rough=.01), (0, .735, -.655), (-12, 0, 0)); torus(.62, .025, gold(), (0, .735, -.65), (-12, 0, 0)); ball((.3, .1, .3), mat('#ffe0ee', rough=.9, sheen=1), (.3, .06, .3)); return (6, -22, 0)
def lipgloss():
    cyl(.24, 1.0, glass('#ffd6ea', ior=1.2, alpha=.5), (0, -.5, 0), bev=.06); cyl(.19, .86, mat('#ff4fa0', rough=.05, coat=1, trans=.3, spots=('#ffd0ea', 40, 1)), (0, -.5, 0), bev=.05); cyl(.24, .84, chrome('#f6d6ea', film=400), (0, .46, 0), bev=.05); letters('gloss', .3, gloss('#fff'), 'pacifico', (0, -.5, .25), (0, 0, 90), depth=.02, bev=.004); return (4, 0, -28)
def scrunchie():
    o = torus(.62, .3, mat('#8f3fd0', rough=.5, sheen=1, spots=('#b86fff', 5, .7)), n=240, k=32)
    def f(x, y, z):
        a = math.atan2(y, x); R = math.hypot(x, y); d = R - .62; b = math.atan2(z, d); q = 1 + .17 * math.sin(a * 19 + 2 * math.sin(b)) + .09 * math.sin(a * 31 + 1.3); return ((.62 + d * q) * math.cos(a), (.62 + d * q) * math.sin(a), z * q)
    bend(o, f); return (-34, 16, 0)
def locket():
    g = gold(); puff([[(x * .62, y * .62 - .35) for x, y in c] for c in outline(HEART)], .26, g, power=.42); puff([[(x * .3, y * .3 - .33) for x, y in c] for c in outline(HEART)], .1, gloss('#e0123a', trans=.3), loc=(0, 0, .22), n=70); torus(.07, .02, g, (0, .22, 0), (0, 80, 0))
    pts = [(.86 * math.sin(t), .98 - .72 * math.cos(t) * (1 if abs(t) < 9 else 1), -.1 * abs(math.sin(t))) for t in (i * math.pi / 26 for i in range(-26, 26))]
    for i, (x, y, z) in enumerate(pts): t = (i - 26) * math.pi / 26; o = torus(.055, .015, g, (x, y, z), (90 * (i % 2), 0, 0), n=24, k=8); o.scale = (1.35, .9, 1); o.rotation_euler = Euler((math.pi / 2 * (i % 2), 0, 0)).to_matrix().to_4x4().to_euler(); o.rotation_euler.rotate(Euler((0, 0, math.atan2(.72 * math.sin(t), .86 * math.cos(t)))))
    return (-8, 14, 0)
def lolly():
    cyl(.035, 1.4, plastic('#fff'), (0, -.85, 0)); P = lambda k: [(.03 + t * .0245) * 1 for t in range(k)]
    for q, c in enumerate(('#ff4f9c', '#fff', '#ffc83c', '#fff')):
        r = lambda t: .015 + t * .0195 * 4 / 4; pts = [((.022 * i + .0) * math.cos(i * .26 + q * math.pi / 2), (.022 * i) * math.sin(i * .26 + q * math.pi / 2), 0) for i in range(2, 31)]; tube([(x, y + .4, z) for x, y, z in pts], .062, gloss(c, sss=.3), radii=[min(1.55, .45 + i * .075) for i in range(29)])
    torus(.69, .06, gloss('#ff4f9c', sss=.3), (0, .4, 0)); disc(.66, .13, gloss('#ff8fc0', sss=.3), (0, .4, -.02)); puff([soften([(-.02, -.28), (-.42, -.1), (-.42, -.5)], 2), ], .07, gloss('#8f6fff'), loc=(0, -.02, .06), n=50); puff([soften([(.02, -.28), (.42, -.1), (.42, -.5)], 2)], .07, gloss('#8f6fff'), loc=(0, -.02, .06), n=50); ball(.08, gloss('#8f6fff'), (0, -.3, .08)); return (-8, 16, 12)
def bow():
    m = mat('#ff4f8f', rough=.28, sheen=.8, coat=.25); L = 'M100 92C70 44 20 38 12 66C4 98 14 128 34 134C64 138 86 122 100 108Z'
    for s in (1, -1):
        o = puff([[(x * s, y) for x, y in c][::s] for c in outline(L)], .3, m, power=.45); bend(o, lambda x, y, z: (x, y, z + .035 * math.sin(math.atan2(y, abs(x) + .02) * 22) * min(1, abs(x) * 2.2)))
        sheet([[(x * s, y) for x, y in c][::s] for c in outline('M92 104Q70 140 48 184L70 178L84 192Q98 150 106 108Z')], m, loc=(0, 0, -.06), curl=.14, thick=.03, seed=s)
    ball((.15, .19, .17), m, (0, 0, .1)); return (-8, 14, 0)
def heel():
    m = gloss('#ff2f7f'); p = plastic('#ffc4dc')
    slab('M8 168Q60 164 96 132Q130 96 184 92L190 116Q150 124 120 148Q98 176 64 186H10Z', .5, p, bev=.08); slab('M150 110L190 104L186 190H160Z', .38, p, bev=.05)
    slab('M12 160Q60 160 100 122Q132 90 182 88L186 98Q140 100 108 132Q70 168 12 170Z', .5, leather('#fbe6ee'), bev=.02); tube([(-.72, -.68, .27), (-.62, -.3, .2), (-.52, -.2, 0), (-.62, -.3, -.2), (-.72, -.68, -.27)], .1, m); return (12, -24, 0)
GLAM = {'Red lipstick': lipstick, 'Nail polish': polish, 'Heart sunglasses': shades, 'Pink handbag': bag, 'Perfume': perfume, 'Butterfly clip': clipb, 'Powder compact': compact, 'Lip gloss': lipgloss, 'Scrunchie': scrunchie, 'Heart locket': locket, 'Swirl lolly': lolly, 'Satin bow': bow, 'Platform heel': heel}

# ---------------------------------------------------------------- toys
def teddy():
    m, n = fur('#b8763a'), fur('#e8c08a')
    ball((.52, .56, .44), m, (0, -.42, 0)); ball((.34, .38, .12), n, (0, -.42, .38)); ball((.48, .43, .42), m, (0, .4, .04)); ball((.2, .16, .16), n, (0, .27, .42)); ball((.07, .05, .05), gloss(INK), (0, .34, .57))
    for s in (-1, 1): ball(.17, m, (s * .38, .74, 0)); ball((.1, .1, .06), n, (s * .38, .74, .14)); ball(.052, gloss(INK), (s * .17, .46, .43)); ball((.18, .36, .18), m, (s * .56, -.22, .12), (0, 0, s * 32)); ball((.22, .22, .36), m, (s * .36, -.86, .24), (0, s * 16, 0)); ball((.14, .14, .05), n, (s * .45, -.86, .57), (0, s * 16, 0)); puff([soften([(0, 0), (s * .3, .14), (s * .3, -.14)][::s], 2)], .06, mat('#e0232c', rough=.3, sheen=.6), loc=(0, .0, .44), n=40)
    ball(.06, mat('#e0232c', rough=.3), (0, 0, .47)); tube([(-.06, .22, .575), (0, .19, .58), (.06, .22, .575)], .012, matte(INK)); return (4, -16, 0)
def robot():
    m, r = steel(rough=.3), gloss('#e0323c'); box((1, .9, .6), m, (0, -.1, 0), r=.05); box((.72, .56, .54), m, (0, .68, 0), r=.05); box((.7, .42, .06), r, (0, -.02, .3), r=.03)
    for s in (-1, 1): disc(.11, .08, gloss('#ffd23c', glow=.5), (s * .17, .74, .28)); disc(.05, .1, gloss(INK), (s * .17, .74, .29)); cyl(.08, .12, r, (s * .41, .68, 0), (0, 0, 90)); [torus(.11, .035, m, (s * (.56 + i * .05), .12 - i * .13, 0), (90, 0, s * 20), n=30, k=10) for i in range(4)]; torus(.12, .04, r, (s * .78, -.48, .02), (0, 0, 90 + 45), arc=270, n=30, k=12); cyl(.13, .3, m, (s * .25, -.68, 0)); box((.36, .18, .56), r, (s * .25, -.88, .06), r=.05)
    for i, c in enumerate(('#ffd23c', '#3fb8e0', '#7bcf5a')): disc(.07, .06, gloss(c), (-.2 + i * .2, -.02, .34))
    box((.34, .08, .04), gloss(INK), (0, .52, .27), r=.02); [box((.02, .08, .05), m, (-.1 + i * .07, .52, .28), r=.004) for i in range(4)]; bar([(0, .96, 0), (0, 1.16, 0)], .02, m); ball(.06, r, (0, 1.2, 0)); cyl(.03, .3, gold(), (.62, -.1, -.1), (0, 0, 90)); return (6, -22, 0)
def yoyo():
    for z in (.2, -.2): lathe([(0, .0), (.5, .0), (.78, .05), (.82, .13), (.74, .24), (.4, .3), (0, .3)], gloss('#e0232c'), (0, 0, z * .4), (90 if z > 0 else -90, 0, 0))
    puff([star(.42, .19)], .06, gloss('#ffd23c'), loc=(0, 0, .37), n=70); torus(.36, .06, matte('#fff')); tube([(0, .4, 0), (.3, .9, 0), (.1, 1.3, 0), (-.1, 1.45, 0)], .02, matte('#fff')); torus(.1, .02, matte('#fff'), (-.12, 1.56, 0)); return (-8, 34, 8)
def marbles():
    for x, y, z, r, a, b in ((-.42, -.1, .1, .46, '#1f8fff', '#ffd23c'), (.42, -.18, .16, .38, '#ff4f3c', '#fff'), (.05, -.3, .72, .26, '#2fc85a', '#ffe04a'), (.1, .1, -.5, .5, '#8f4fe6', '#ff9fe0')):
        ball(r, glass('#f4fbff', ior=1.25), (x, y, z))
        for k in range(3): tube([(x + r * .5 * math.sin(t * 2.4 + k * 2.1) * math.cos(t * 1.4), y + t * r * .72, z + r * .5 * math.cos(t * 2.4 + k * 2.1) * math.cos(t * 1.4)) for t in (i / 5 for i in range(-5, 6))], r * .13, gloss((a, b, a)[k]))
    return (22, 0, 0)
def blocks():
    for ch, c, x, y, a in (('A', '#e0323c', -.45, -.45, 14), ('B', '#2f7fe0', .5, -.45, -12), ('C', '#ffb81f', .02, .42, 24)):
        with made() as g:
            box((.84, .84, .84), mat('#e9c48c', rough=.5, coat=.2, spots=('#d3a565', 5, .6)), r=.05)
            for R in ((0, 0, 0), (0, 90, 0), (0, -90, 0), (-90, 0, 0)):
                with made() as q: slab([rr(.7, .7, .05), rr(.6, .6, .03)], .03, gloss(c), loc=(0, 0, .42), bev=.006); letters(ch if R[0] == 0 else '3', .62, gloss(c), 'alfa-slab-one', (0, 0, .42), depth=.03, bev=.006)
                group(q.all, rot=R)
        group(g.all, (x, y, 0), (0, a, 0))
    return (20, -20, 0)
def top():
    lathe([(0, -1), (.03, -.96), (.1, -.7), (.5, -.3), (.86, .02), (.86, .1), (.86, .1)], gloss('#e0323c')); lathe([(.86, .02), (.88, .06), (.86, .12), (.7, .2)], gloss('#ffd23c')); lathe([(.7, .2), (.5, .28)], gloss('#2f9fe0')); lathe([(.5, .28), (.2, .36), (.1, .44)], gloss('#ffd23c')); lathe([(.08, .42), (.07, .9), (.1, .96), (.16, 1), (.1, 1.1), (0, 1.12)], mat('#d39a55', rough=.4, coat=.4)); return (24, 0, -16)
def duck():
    m = gloss('#ffd21f', sss=.3, rough=.22); o = ball((.8, .5, .52), m, (.08, -.4, 0)); bend(o, lambda x, y, z: (x, y + max(0, x - .2) ** 2 * .9, z * (1 - .3 * max(0, x)))); ball(.42, m, (-.32, .3, 0)); lathe([(.3, -.1), (.32, .0), (.28, .1)], m, (-.3, -.02, 0))
    for s in (-1, 1): ball((.36, .24, .1), m, (.22, -.32, s * .46), (0, s * 10, 14)); ball(.075, gloss(INK), (-.5, .42, s * .32)); ball(.022, gloss('#fff'), (-.55, .455, s * .36))
    ball((.22, .06, .17), gloss('#ff7a1f'), (-.72, .27, 0), (0, 0, -6)); ball((.18, .05, .14), gloss('#e8610f'), (-.68, .18, 0), (0, 0, 8)); return (6, 32, 0)
def van():
    b = gloss('#1f8fe0'); y = gloss('#ffd23c'); d = d_(); slab([soften([(-1.1, -.42), (1.12, -.42), (1.14, .0), (.94, .56), (.8, .62), (-1.1, .62)], 1)], .92, b, bev=.09, res=6); box((1.7, .06, .8), y, (-.2, .66, 0), r=.03)
    for s in (-1, 1):
        for x, w in ((-.82, .36), (-.36, .42), (.12, .42)): slab([rr(w, .34, .05, x, .3)], .02, mat('#22344a', rough=.04, coat=1), loc=(0, 0, s * .465), bev=.006)
        slab([[(.42, .13), (.96, .13), (.84, .47), (.42, .47)]], .02, mat('#22344a', rough=.04, coat=1), loc=(0, 0, s * .465), bev=.006)
        slab([[(-1.08, -.02), (-.3, -.02), (-.1, -.2), (1.12, -.2), (1.12, -.1), (-.04, -.1), (-.24, .08), (-1.08, .08)]], .02, y, loc=(0, 0, s * .46), bev=.006); slab([[(-1.08, -.12), (-.36, -.12), (-.16, -.3), (1.12, -.3), (1.12, -.24), (-.12, -.24), (-.32, -.06), (-1.08, -.06)]], .02, gloss('#ff4f3c'), loc=(0, 0, s * .46), bev=.006)
        for x in (-.66, .66): cyl(.24, .18, rubber('#17171b'), (x, -.44, s * .4), (90, 0, 0), bev=.05); cyl(.13, .2, chrome(), (x, -.44, s * .4), (90, 0, 0), bev=.03)
        disc(.09, .06, mat('#fff8d8', glow=.6, rough=.1, coat=1), (1.11, -.14, s * .3), (0, 90, 0))
    with made() as g: box((.7, .42, .02), mat('#22344a', rough=.04, coat=1), r=.04)
    group(g.all, (1.03, .3, 0), (0, 90, 0)); group([g.all[0]], (0, 0, 0)); box((.06, .1, .9), chrome(), (1.14, -.34, 0), r=.03); letters('PAMOJA', .2, gloss('#fff'), 'bungee', (-.42, -.27, .48), depth=.03, bev=.006); box((.5, .14, .1), mat(art=word('TWENDE', 100, 105, 15, 'anton', '#111'), color='#ffe04a', rough=.4), (.5, .74, 0), r=.03); return (16, -32, 0)
def spring():
    pts = []; 
    for i in range(24 * 22): t = i / (24 * 22 - 1); a = i * 2 * math.pi / 24; p = math.pi * t; c = Vector((-.75 * math.cos(p), .82 * math.sin(p) - .5, 0)); u = Vector((math.cos(p - math.pi / 2 + math.pi / 2) * 0 + math.sin(p) * 0 + 1, 0, 0)); n = Vector((-math.cos(p), math.sin(p), 0)); w = Vector((0, 0, 1)); pts.append(tuple(c + (n * math.cos(a) + w * math.sin(a)) * .34))
    k = len(pts) // 6
    for q, c in enumerate(('#ff3f4f', '#ff9a2c', '#ffe03c', '#4fd05a', '#3f9fff', '#a05fff')): tube(pts[q * k:(q + 1) * k + 1], .024, gloss(c), straight=True)
    return (14, 22, 0)
def gum():
    r = gloss('#e0232c'); lathe([(0, -1), (.52, -1), (.54, -.94), (.44, -.86), (.36, -.5), (.44, -.24), (.44, -.24), (0, -.24)], r); ball(.62, glass('#f4fbff', ior=1.1, alpha=.45), (0, .3, 0)); lathe([(0, .84), (.3, .84), (.28, .92), (.1, .98), (.08, 1.04), (0, 1.06)], r); box((.3, .3, .1), chrome(), (0, -.58, .38), r=.03); disc(.09, .08, gold(), (0, -.52, .45)); box((.03, .2, .05), chrome(), (0, -.52, .5), (0, 0, 40), r=.01)
    M = [gloss(c, sss=.2) for c in ('#ff4f5f', '#ffd23c', '#3fb8ff', '#6fd84f', '#ff8a2c', '#fff', '#c06fff')]; P = []; b = [ball(.105, m, (0, .3, 0), n=20) for m in M]; k = 0
    for _ in range(6000):
        p = Vector((rnd.uniform(-.5, .5), rnd.uniform(-.5, .22), rnd.uniform(-.5, .5)))
        if p.length < .49 and all((p - q).length > .19 for q in P): P.append(p)
    for i, p in enumerate(P): (b[i].__setattr__('location', p + Vector((0, .3, 0))) if i < 7 else again(b[i % 7], p + Vector((0, .3, 0))))
    return (8, -14, 0)
def pinwheel():
    cyl(.03, 1.6, mat('#e9c48c', rough=.5), (0, -.9, -.12))
    for i, c in enumerate(('#ff4f7f', '#ffd23c', '#3fc6ff', '#7bdc4f')): o = sheet([[(0, 0), (.0, .92), (.35, .92), (.9, .9), (.45, .42)][::-1]], mat(c, rough=.3, coat=.5, metal=.2), rot=(0, 0, i * 90), curl=.001, thick=.012, n=60); bend(o, lambda x, y, z: (x, y, z + .26 * math.sin(min(1, max(0, (y - x + .1) * 1.1)) * math.pi) * min(1, y * 1.6)))
    disc(.09, .12, gold(), (0, 0, .1)); return (-6, 22, 6)
def kite():
    d = [(0, 1), (.66, .3), (0, -.8), (-.66, .3)]
    for a, c in ((((0, 1), (.66, .3), (0, .3)), '#ff4f3c'), (((.66, .3), (0, -.8), (0, .3)), '#ffd23c'), (((0, -.8), (-.66, .3), (0, .3)), '#3fb8ff'), (((-.66, .3), (0, 1), (0, .3)), '#7bdc4f')): puff([list(a)], .03, mat(c, rough=.5, sheen=.4, bump=(6, .3)), n=80)
    bar([(0, 1, -.03), (0, -.8, -.03)], .02, mat('#d39a55')); bar([(-.66, .3, -.03), (.66, .3, -.03)], .02, mat('#d39a55')); T = [(0, -.8, 0), (.16, -1.0, .05), (-.08, -1.25, .05), (.2, -1.5, 0), (.5, -1.55, 0)]; tube(T, .014, matte('#fff'))
    for (x, y, z), c in zip(T[1:], ('#ff4f3c', '#ffd23c', '#3fb8ff', '#7bdc4f')): [puff([soften([(0, 0), (s * .16, .09), (s * .16, -.09)][::s], 1)], .03, mat(c, rough=.5), loc=(x, y, z + .02), n=24) for s in (-1, 1)]
    return (-10, 18, -20)
TOYS = {'Teddy bear': teddy, 'Tin robot': robot, 'Star yo-yo': yoyo, 'Glass marbles': marbles, 'Letter blocks': blocks, 'Spinning top': top, 'Rubber duck': duck, 'Matatu van': van, 'Rainbow spring': spring, 'Gumball machine': gum, 'Pinwheel': pinwheel, 'Kite': kite}

# ---------------------------------------------------------------- dolls
def eyes(iris, lid, lip):
    e = lambda x, s: f'<g transform="translate({x} 104) scale({s} 1)"><path d="M-15 3Q-6 -13 12 -8Q18 -2 14 6Q2 14 -15 3Z" fill="#fff"/><circle cx="1" cy="0" r="8.6" fill="{iris}"/><circle cx="1" cy="0" r="4.6" fill="#0c0808"/><circle cx="4" cy="-3.500" r="2.4" fill="#fff"/><path d="M-17 4Q-7 -17 13 -11Q20 -8 24 -15Q22 -3 14 -3Q-2 -11 -17 4Z" fill="#140a0a"/><path d="M-14 -5Q-4 -20 14 -14Q2 -14 -14 -5Z" fill="{lid}"/><path d="M-12 -21Q0 -31 18 -23Q2 -26 -12 -21Z" fill="#1a0e0a"/></g>'
    return e(124, 1) + e(76, -1) + f'<path d="M88 136Q94 130 100 133Q106 130 112 136Q106 146 100 146Q94 146 88 136Z" fill="{lip}"/><path d="M88 136Q100 139 112 136" stroke="#5a1020" stroke-width="1.2" fill="none"/><path d="M97 121Q100 124 103 121" stroke="#5a2a1a" stroke-width="1.4" fill="none"/><ellipse cx="66" cy="124" rx="9" ry="5" fill="#ff5f7f" opacity=".3"/><ellipse cx="134" cy="124" rx="9" ry="5" fill="#ff5f7f" opacity=".3"/>'
def body(skin, iris, lid, lip, pose=1):
    s = mat(skin, rough=.42, sss=.15, coat=.15); ball((.62, .56, .5), mat(skin, rough=.42, sss=.15, coat=.15, art=eyes(iris, lid, lip)), (0, .62, 0)); ball((.045, .035, .04), s, (0, .47, .5)); cyl(.085, .24, s, (0, .02, 0))
    for q in (-1, 1): ball((.06, .1, .05), s, (q * .61, .56, 0)); tube([(q * .2, -.1, 0), (q * .33, -.32, .03), (q * (.24 if q == pose else .4), -.5, .14 if q == pose else .05)], .06, s, radii=[1.05, .9, .7]); ball((.06, .075, .06), s, (q * (.23 if q == pose else .41), -.53, .16 if q == pose else .06)); tube([(q * .1, -.6, 0), (q * .13, -.9, .01), (q * .14, -1.2, 0)], .085, s, radii=[1.1, .9, .7])
    return s
shoe = lambda q, c, top=None: (box((.2, .1, .36), gloss('#fff'), (q * .15, -1.35, .06), r=.04), ball((.1, .1, .18), gloss(c), (q * .15, -1.27, .06)), cyl(.09, .14, gloss(c), (q * .145, -1.2, 0)))
def cap(c, k=1.04, front=.3, **m):
    o = ball((.62 * k, .56 * k, .5 * k), mat(c, rough=.4, coat=.3, bump=(30, .5, 2), **m), (0, .64, -.03)); bend(o, lambda x, y, z: (x, max(y, front - .5 * abs(x) ** 2.2) if z > .06 else y, z * (1 if y > front - .1 or z < 0 else .3))); return o
def zuri():
    s = body('#8a5230', '#7a4a1c', '#ffb03c', '#d4304c'); h = '#1c1210'; cap(h, front=.34); [ball((.32, .32, .3), mat(h, rough=.75, bump=(26, 1.6, 6)), (q * .52, 1.2, -.05)) for q in (-1, 1)]; [torus(.13, .045, gloss('#ff8a1f'), (q * .4, 1.02, -.03), (60, q * -30, 0)) for q in (-1, 1)]
    lathe([(0, -.08), (.2, -.09), (.22, -.2), (.17, -.42), (0, -.42)], gloss('#ff8a1f', rough=.35)); lathe([(0, -.48), (.19, -.48), (.24, -.6), (.2, -.72), (0, -.74)], mat('#3566b8', rough=.75, bump='weave')); [lathe([(0, -.62), (.12, -.64), (.115, -.95), (.17, -1.26), (0, -1.26)], mat('#3566b8', rough=.75, bump='weave'), (q * .12, 0, 0)) for q in (-1, 1)]; torus(.195, .025, gold(), (0, -.49, 0), (90, 0, 0)); [torus(.1, .02, gold(), (q * .64, .38, .02)) for q in (-1, 1)]; [shoe(q, '#ff8a1f') for q in (-1, 1)]; return (4, -14, 0)
def kezia():
    body('#6e3f24', '#4a2a14', '#ff5fa8', '#c0264c', -1); h = mat('#150f10', rough=.3, coat=.5, bump=(4, .3)); cap('#150f10', front=.36)
    for i in range(26): a = math.radians(-205 + i * 230 / 25 + 0) ; x, z = .6 * math.cos(a), .47 * math.sin(a) - .04; tube([(x * .8, 1.0, z * .8), (x * 1.06, .55, z * 1.06), (x * 1.04, .0, z * 1.02 - .02), (x * .98, -.5, z * .95 - .03)], .058, h)
    lathe([(0, -.08), (.21, -.09), (.22, -.22), (.18, -.46), (0, -.46)], mat('#fff', rough=.6, grad=[(-.42, '#ff4f8f'), (-.3, '#fff'), (-.2, '#3fc6e0'), (-.1, '#fff')])); lathe([(.17, -.44), (.2, -.5), (.44, -.86), (.42, -.87), (.17, -.5)], gloss('#d4205c', rough=.35)); [cyl(.095, .34, leather('#2a1420', coat=.6), (q * .14, -1.14, 0)) for q in (-1, 1)]; [shoe(q, '#2a1420') for q in (-1, 1)]; box((.16, .06, .05), gloss('#ff5fa8'), (.36, .98, .34), (0, 30, -30), r=.02); return (4, 12, 0)
def amina():
    body('#a8693c', '#3a7a4a', '#b06fff', '#c83c5a'); v = mat('#7a4fd0', rough=.6, sheen=.7); o = ball((.7, .66, .58), v, (0, .62, -.06))
    def hood(x, y, z):
        q = (x / .53) ** 2 + ((y + .03) / .47) ** 2
        return (x, y, z) if z < 0 or q > 1 else (x, y, .05)
    bend(o, hood); torus(1, .055, v, (0, .59, .34), n=90).scale = (.53, .48, 1); lathe([(.3, .1), (.36, 0), (.42, -.16), (.36, -.24), (.2, -.26), (.1, -.2)], v); ball(.05, gold(), (.34, .1, .4))
    lathe([(0, -.08), (.21, -.1), (.2, -.42), (.24, -.6), (.42, -1.2), (.4, -1.24), (0, -1.24)], mat('#ff9fc8', rough=.55, sheen=.5)); torus(.205, .03, gold(), (0, -.43, 0), (90, 0, 0)); [tube([(q * .2, -.1, 0), (q * .33, -.32, .03), (q * (.25 if q == 1 else .39), -.46, .12 if q == 1 else .05)], .085, mat('#ff9fc8', rough=.55, sheen=.5)) for q in (-1, 1)]; [shoe(q, '#7a4fd0') for q in (-1, 1)]; return (4, -12, 0)
def lulu():
    body('#f2c4a0', '#3f8fc8', '#5fd0c8', '#e0506a', -1); h = '#c8501c'; cap(h, front=.34); [ball(.23, mat(h, rough=.4, coat=.3, bump=(14, .9, 3)), (q * .42, 1.2, 0)) for q in (-1, 1)]
    for q in (-1, 1): tube([(q * .5, .86, .24), (q * .62, .5, .24), (q * .56, .1, .22), (q * .6, -.12, .24)], .07, mat(h, rough=.4, coat=.3, bump=(30, .5)), radii=[1, 1.1, .9, .3]); torus(.1, .035, gloss('#2fc8b8'), (q * .4, 1.04, .02), (70, 0, 0)); box((.17, .045, .04), gloss('#ffe04a'), (q * .34, .98, .36), (0, q * 30, q * -38), r=.015)
    lathe([(0, -.08), (.2, -.09), (.22, -.2), (.17, -.42), (0, -.42)], gloss('#2fc8b8', rough=.4)); letters('99', .2, gloss('#fff'), 'fredoka', (0, -.24, .225), depth=.03, bev=.006); g = mat('#7a9a3c', rough=.8, bump=(50, .3)); lathe([(0, -.48), (.19, -.48), (.25, -.62), (.2, -.74), (0, -.76)], g); [lathe([(0, -.62), (.14, -.66), (.14, -1.0), (.15, -1.2), (.1, -1.25), (0, -1.25)], g, (q * .13, 0, 0)) for q in (-1, 1)]; [box((.1, .16, .12), g, (q * .28, -.86, .02), r=.03) for q in (-1, 1)]; torus(.195, .025, leather('#5a3214'), (0, -.49, 0), (90, 0, 0)); [shoe(q, '#ff5f8f') for q in (-1, 1)]; return (4, 14, 0)
def nia():
    s = body('#7a4528', '#5a3414', '#ffc84a', '#b8143c'); h = '#160f0e'; cap(h, front=.36); ball((.3, .34, .3), mat(h, rough=.45, coat=.3, bump=(20, .8, 4)), (0, 1.32, -.08)); torus(.2, .04, gold(), (0, 1.1, -.06), (80, 0, 0)); [ball((.035, .09, .03), gold(), (q * .64, .38, .04)) for q in (-1, 1)]
    m = mat('#c8102e', rough=.3, sheen=.6, coat=.3); lathe([(0, -.13), (.2, -.14), (.21, -.22), (.16, -.44), (.23, -.64), (.23, -.85), (.3, -1.08), (.62, -1.34), (.6, -1.37), (0, -1.36)], m); bend(bpy.context.collection.objects[-1], lambda x, y, z: (lambda k: (x * k, y, z * k))(1 + .09 * math.sin(math.atan2(z, x) * 11) * max(0, (-.8 - y) / .55)))
    [ball(.028, mat('#fff', rough=.15, coat=1), (.13 * math.sin(t), .0 - .03 * math.cos(t), .12 * math.cos(t)), n=14) for t in (i * .52 for i in range(12))]; torus(.165, .025, gold(), (0, -.44, 0), (90, 0, 0)); return (4, -12, 0)
def roxy():
    body('#c98a5e', '#2f7f8f', '#3fc6e0', '#e0406a'); h = '#4a2412'; o = ball((.8, .74, .62), mat(h, rough=.8, bump=(24, 1.8, 6)), (0, .82, -.14)); torus(.62, .06, gloss('#ff4f9c'), (0, .74, -.03), (0, 0, 0), arc=180)
    lathe([(0, -.08), (.2, -.09), (.22, -.2), (.17, -.46), (0, -.46)], mat('#ffe04a', rough=.4, coat=.4, grad=[(-.4, '#ff4f9c'), (-.3, '#ffe04a'), (-.2, '#3fc6e0'), (-.12, '#ffe04a')])); lathe([(0, -.46), (.2, -.46), (.25, -.6), (.24, -.76), (0, -.76)], gloss('#ff4f9c', rough=.3))
    for q in (-1, 1):
        cyl(.1, .3, gloss('#fff'), (q * .15, -1.2, 0)); box((.2, .12, .4), gloss('#fff'), (q * .15, -1.31, .07), r=.05); box((.16, .04, .4), gloss('#ff4f9c'), (q * .15, -1.39, .07), r=.01); [torus(.105, .018, matte(c), (q * .15, -.86 - i * .05, 0), (90, 0, 0)) for i, c in enumerate(('#fff', '#ff4f9c', '#fff'))]
        for z in (-.05, .2): [cyl(.075, .06, gloss('#ffc21f'), (q * .15 + e, -1.46, z), (0, 0, 90)) for e in (-.07, .07)]
    return (4, -20, 0)
def stella():
    body('#5c3420', '#3a2010', '#b06fff', '#a01038'); h = mat('#d9a441', rough=.3, coat=.4, bump=(4, .3)); cap('#d9a441', front=.34)
    for i in range(24):
        a = math.radians(-200 + i * 220 / 23); x, z = .6 * math.cos(a), .47 * math.sin(a) - .04; tube([(x * .8, 1.02, z * .8), (x * 1.08, .6, z * 1.08), (x * 1.1, .24, z * 1.06), (x * .94, .1, z * .9)], .06, h)
    for q in (-1, 1): o = ball((.17, .13, .04), gloss('#15101c', rough=.05), (q * .23, .6, .49), (0, q * 16, 0)); 
    tube([(-.08, .62, .53), (0, .64, .54), (.08, .62, .53)], .022, gloss('#15101c')); m = mat('#c9a06a', rough=.6, bump=(60, .15)); lathe([(0, -.08), (.23, -.09), (.24, -.22), (.19, -.46), (.26, -.66), (.36, -1.02), (.33, -1.03), (0, -.9)], m); [tube([(q * .2, -.1, 0), (q * .33, -.32, .03), (q * (.24 if q == 1 else .4), -.47, .13 if q == 1 else .05)], .082, m) for q in (-1, 1)]
    cyl(.205, .07, leather('#5a3214', coat=.6), (0, -.47, 0)); box((.1, .09, .04), gold(), (0, -.47, .2), r=.015); [slab([[(0, -.1), (q * .17, -.1), (q * .12, -.27), (0, -.38)][::q]], .03, m, loc=(0, 0, .22), bev=.01) for q in (-1, 1)]; [ball(.022, gloss('#3a2010'), (q * .07, y, .24 if y > -.6 else .3), n=12) for q in (-1, 1) for y in (-.62, -.76)]; [cyl(.1, .3, leather('#15101c', coat=.8), (q * .14, -1.16, 0)) for q in (-1, 1)]; [shoe(q, '#15101c') for q in (-1, 1)]; return (4, 14, 0)
def coco():
    body('#e0a988', '#4a7a3a', '#ff8fb0', '#d0205a', -1); h = mat('#2a1712', rough=.35, coat=.4, bump=(4, .3)); cap('#2a1712', front=.36); tube([(0, 1.1, -.3), (.1, 1.42, -.42), (.5, 1.3, -.5), (.78, .8, -.46), (.72, .3, -.4), (.86, .02, -.36)], .17, h, radii=[.7, 1, 1.1, 1, .8, .2]); torus(.15, .05, gloss('#ff4f9c'), (.02, 1.18, -.33), (70, 20, 0)); [torus(.1, .02, chrome(), (q * .64, .38, .02)) for q in (-1, 1)]
    w = mat('#ffb0d4', rough=.95, sheen=1, bump=(20, 2, 8)); lathe([(0, -.06), (.24, -.08), (.3, -.24), (.27, -.46), (.3, -.52), (0, -.5)], w); torus(.2, .1, w, (0, -.08, 0), (90, 0, 0)); [tube([(q * .22, -.14, 0), (q * .37, -.34, .03), (q * (.26 if q == -1 else .42), -.47, .14 if q == -1 else .05)], .11, w) for q in (-1, 1)]
    d = mat('#6f9ad8', rough=.75, bump='weave'); lathe([(0, -.5), (.2, -.5), (.25, -.64), (.2, -.74), (0, -.76)], d); [lathe([(0, -.62), (.125, -.64), (.115, -.95), (.18, -1.28), (0, -1.28)], d, (q * .12, 0, 0)) for q in (-1, 1)]; box((.26, .2, .1), leather('#ff4f9c', coat=.6), (.42, -.82, .06), r=.04); torus(.09, .016, gold(), (.42, -.68, .06)); [shoe(q, '#ff4f9c') for q in (-1, 1)]; return (4, 12, 0)
DOLLS = {'Zuri': zuri, 'Kezia': kezia, 'Nia in red': nia, 'Amina': amina, 'Roxy on skates': roxy, 'Lulu': lulu, 'Agent Stella': stella, 'Coco': coco}
