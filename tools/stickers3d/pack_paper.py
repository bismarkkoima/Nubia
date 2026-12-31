"""Scrapbook and Desktop."""
from kit import *

def rough(w, h, sides, amp=.03, step=.05, cx=0, cy=0):
    j = lambda on: rnd.uniform(-amp, amp) if on else 0
    a, b = round(w / step), round(h / step)
    p = [(-w / 2 + i * w / a, -h / 2 + j('b' in sides)) for i in range(a)] + [(w / 2 + j('r' in sides), -h / 2 + i * h / b) for i in range(b)]
    p += [(w / 2 - i * w / a, h / 2 + j('t' in sides)) for i in range(a)] + [(-w / 2 + j('l' in sides), h / 2 - i * h / b) for i in range(b)]
    return [(x + cx, y + cy) for x, y in p]
hole = lambda x, y, r, n=24: [(x + r * math.cos(2 * math.pi * i / n), y + r * math.sin(2 * math.pi * i / n)) for i in range(n)]
rules = lambda a, b, s, c='#8fb0e6': ''.join(f'<path d="M0 {y}H200" stroke="{c}" stroke-width="1"/>' for y in range(a, b, s))
page = lambda extra='': paper(art='<rect width="200" height="200" fill="#faf8f0"/>' + extra)
tape = lambda c='#ece0bd': mat(c, rough=.55, bump=(26, .25, 5), spots=('#d9c998', 3, .5), sss=.15)
def clip(m, loc=(0, 0, 0), rot=(0, 0, 0), k=1, r=.05):
    P = [(-.2, -.55, .05), (-.2, .5, .05), (0, .74, .05), (.2, .5, .05), (.2, -.72, 0), (.02, -.95, 0), (-.13, -.72, 0), (-.13, .3, 0), (0, .46, 0), (.12, .3, 0), (.12, -.5, .02)]
    q = [(p[0], p[1], p[2]) for p in P]; pts = []
    for a, b in zip(q, q[1:]):
        pts.append(a)
        if a[0] == b[0]: pts += [tuple(a[i] + (b[i] - a[i]) * t for i in range(3)) for t in (.33, .67)]
    with made() as g: tube(pts + [q[-1]], r, m)
    group(g.all, loc, rot, k)

def push_pin():
    lathe([(0, -.12), (.4, -.12), (.49, -.08), (.5, 0), (.44, .08), (.28, .16), (.2, .3), (.19, .5), (.24, .68), (.38, .76), (.44, .82), (.44, .88), (.38, .93), (0, .95)], plastic('#c58be8', sss=.3))
    lathe([(0, -1), (.012, -.94), (.032, -.8), (.032, 0)], steel()); return (18, 0, -14)
def masking(): sheet([rough(.62, 2, 'tb', .05)], tape(), curl=.13, waves=1.7, seed=3); return (-14, 16, 5)
def corner():
    sheet([rough(.52, 1.9, 'tb', .05, cx=-.4)], tape(), curl=.1, waves=1.8, seed=1)
    sheet([rough(1.9, .5, 'lr', .05, cy=-.42)], tape('#e8dab2'), loc=(0, 0, .07), rot=(0, 0, -6), curl=.1, waves=1.8, seed=5); return (-10, 6, 0)
def holo(): sheet([rough(2, .6, 'lr', .045)], mat('#dfe6ff', metal=.85, rough=.12, grad=[(-.34, '#4fd8ff'), (-.16, '#7f8bff'), (0, '#ff8fe0'), (.14, '#ffd6a0'), (.34, '#8fa8ff')]), curl=.2, waves=1.2, seed=8); return (-12, 8, 18)
def torn(): sheet([rough(1.9, 1.35, 'trbl', .04)], page(rules(50, 170, 12)), curl=.12, seed=2); return (0, 0, 3)
def notebook():
    sheet([rough(1.7, 1.6, 'b', .05)] + [rough(.085, .085, '', cx=-.77, cy=-.7 + i * .175) for i in range(9)], page(rules(42, 190, 13) + '<path d="M42 0V200" stroke="#f08a98"/>'), curl=.12, seed=4)
    clip(steel(), (-.4, .72, .06), (0, 0, 8), .36, .06); return (-6, -8, -2)
def paperclip(): clip(plastic('#ff6fb0'), r=.055); return (0, -30, -26)
def instant():
    slab([[(-.82, -1), (.82, -1), (.82, 1), (-.82, 1)]], .035, paper('#fbfaf5', bump=(60, .08, 2)), bev=.01)
    slab([[(-.68, -.55), (.68, -.55), (.68, .85), (-.68, .85)]], .01, gloss('#20242e', rough=.08), loc=(0, 0, .018), bev=.002); return (-10, 20, 6)
def binder():
    slab('M46 78H154L190 178Q192 188 182 188H18Q8 188 10 178Z', .5, plastic('#23242c', rough=.35), bev=.1)
    for z in (.2, -.2): tube([(-.2, .2, z), (-.34, .8, z * 1.3), (-.26, .98, z * 1.3), (-.12, .84, z * 1.3), (-.12, .2, z)], .035, steel()); tube([(.2, .2, z), (.34, .8, z * 1.3), (.26, .98, z * 1.3), (.12, .84, z * 1.3), (.12, .2, z)], .035, steel())
    return (16, -26, 0)
def gingham():
    art = '<rect width="200" height="200" fill="#fff"/>' + ''.join(f'<path d="M{i * 16} 0V200M0 {i * 16}H200" stroke="#ff4f78" stroke-opacity=".5" stroke-width="8"/>' for i in range(14))
    sheet([rough(2, .52, 'lr', .04)], paper(art=art), curl=.13, waves=1.5, seed=6); return (-16, 10, 10)
def tag():
    slab([[(-.62, -1), (.62, -1), (.62, .62), (.3, .95), (-.3, .95), (-.62, .62)], hole(0, .7, .1)], .05, paper('#cf9f68', bump=(30, .3, 6), spots=('#b98548', 6, .5), art=''.join(f'<path d="M56 {y}H144" stroke="#6e451f" stroke-width="1.6"/>' for y in (112, 134, 156)) + word('fragile', 100, 92, 24, 'special-elite', '#7a2a1c')), bev=.01)
    torus(.13, .035, gold(), (0, .7, .02)); tube([(.02, .7, .1), (.12, .95, .2), (.4, 1.2, .1), (.7, 1.15, 0), (.5, .98, -.1), (.1, .85, -.12), (0, .7, -.05)], .022, matte('#f1e6cc', bump=(60, 1))); return (-8, 18, 10)
def ticket():
    a = '<rect width="200" height="200" fill="#f3bf56"/><rect x="14" y="58" width="172" height="84" fill="none" stroke="#97331c" stroke-width="2"/><path d="M148 56V144" stroke="#97331c" stroke-width="1.6" stroke-dasharray="4 5"/>' + word('ADMIT ONE', 81, 102, 19, 'rye', '#97331c') + word('good for one adventure', 81, 122, 10, 'special-elite', '#97331c') + word('0077', 100, 0, 20, 'vt323', '#97331c', 'transform="translate(170 200) rotate(-90)"')
    p = [(-1, -.5), (1, -.5)] + [(1 - .13 * math.sin(t), -.13 * math.cos(t)) for t in (i * math.pi / 12 for i in range(13))] + [(1, .5), (-1, .5)] + [(-1 + .13 * math.sin(t), .13 * math.cos(t)) for t in (i * math.pi / 12 for i in range(13))]
    sheet([p], paper(art=a), curl=.12, waves=.8, seed=9, thick=.02); return (-16, 14, 8)
def wax():
    p = [((.86 + .07 * math.sin(3 * t + 1) + .05 * math.sin(7 * t) + .025 * math.sin(11 * t)) * math.cos(t), (.86 + .07 * math.sin(3 * t + 1) + .05 * math.sin(7 * t) + .025 * math.sin(11 * t)) * math.sin(t)) for t in (i * math.pi / 90 for i in range(180))]
    m = mat('#a8142a', rough=.3, coat=.4, sss=.15, bump=(5, .25, 3)); o = puff([p], .2, m, power=.22, flat=True)
    bend(o, lambda x, y, z: (x, y, z - .09 * (1 / (1 + math.exp((math.hypot(x, y) - .58) * 60))) if z > .01 else z))
    puff([[(x * .4, y * .4 - .02) for x, y in c] for c in outline(HEART)], .12, m, loc=(0, 0, .1), flat=True); return (-24, 14, 0)
def safety():
    m = gold(); tube([(-.7, -.28, 0), (.6, -.28, 0), (.88, -.2, 0), (.95, 0, .03), (.8, .14, .05), (.66, .02, .06), (.78, -.12, .07), (.92, .02, .08), (.8, .24, .06), (-.62, .46, 0)], .036, m)
    lathe([(0, -.46), (.12, -.46), (.15, -.4), (.15, .3), (.2, .42), (.16, .54), (0, .56)], m, loc=(-.78, .06, 0)); return (-14, -18, 12)

HEART = 'M100 182C40 138 8 104 8 62C8 30 32 14 54 14C76 14 92 28 100 46C108 28 124 14 146 14C168 14 192 30 192 62C192 104 160 138 100 182Z'

def warning():
    r = lambda k: [(math.cos(a + d) * k * .22 + math.cos(a) * k, math.sin(a + d) * k * .22 + math.sin(a) * k) for a in (math.pi / 2, math.pi * 7 / 6, math.pi * 11 / 6) for d in (i * math.pi / 15 - math.pi / 3 for i in range(11))]
    slab([r(.86)], .3, gloss('#1b1b20'), bev=.08); slab([r(.7)], .1, gloss('#ffc400'), loc=(0, 0, .14), bev=.04)
    slab('M90 62Q90 54 100 54Q110 54 110 62L106 112Q100 118 94 112Z', .1, gloss('#1b1b20'), loc=(0, -.1, .22), bev=.03); ball((.085, .085, .06), gloss('#1b1b20'), (0, -.4, .2)); return (-12, 24, 0)
def arrow3d():
    d = 'M46 14L46 160L82 128L106 184L134 172L110 118L158 114Z'
    slab(d, .34, gloss('#1b1b20'), bev=.05); slab([[(x * .84 - .015, y * .84 + .015) for x, y in outline(d)[0]]], .1, gloss('#ffffff'), loc=(0, 0, .15), bev=.03); return (-14, 26, 0)
def hand3d():
    m = gloss('#ffffff', sss=.1); cap = lambda a, b, r: tube([a, tuple((p + q) / 2 for p, q in zip(a, b)), b], r, m) and [ball(r, m, a), ball(r, m, b)]
    cap((-.22, -.1, 0), (-.22, .78, .04), .17); cap((.1, -.1, .02), (.1, .22, .1), .165); cap((.4, -.15, .02), (.4, .14, .1), .16); cap((.68, -.2, 0), (.68, .02, .08), .15); cap((-.36, -.4, .05), (-.76, .04, .12), .15)
    box((1.24, .86, .46), m, (.2, -.36, -.02), r=.2, seg=8); lathe([(0, -.14), (.5, -.14), (.56, -.08), (.56, .08), (.5, .14), (0, .14)], gloss('#2a58ff'), (.2, -.9, 0)).scale = (1.05, 1, .5); return (-10, -22, 8)
def folder():
    m = plastic('#f5b92e', rough=.35); slab('M14 44Q14 34 24 34H78L94 52H176Q186 52 186 62V160H14Z', .1, m, bev=.03, loc=(0, 0, -.14))
    for i in range(3): box((1.5, 1.1, .02), paper(), (0, .02 + i * .06, -.06 + i * .03), (0, 0, i * 1.5 - 1), r=.005)
    slab('M12 78Q12 68 22 68H178Q188 68 188 78V168Q188 178 178 178H22Q12 178 12 168Z', .1, plastic('#ffd04a', rough=.3), loc=(0, -.1, .1), rot=(12, 0, 0), bev=.04); return (-10, -24, 0)
def bin3d():
    m = steel(); [tube([(.62 * math.cos(a), -.86, .62 * math.sin(a)), (.8 * math.cos(a), .55, .8 * math.sin(a))], .018, m, straight=True) for a in (i * math.pi / 20 for i in range(40))]
    for r, y in ((.62, -.86), (.69, -.32), (.75, .14), (.8, .55)): torus(r, .035, m, (0, y, 0), (90, 0, 0))
    cyl(.6, .04, m, (0, -.86, 0))
    for x, y, z, r in ((-.3, .5, .1, .3), (.25, .56, .2, .32), (0, .72, -.2, .3), (.05, .35, .3, .3)):
        o = ball(r, paper('#fbfaf6', bump=(6, 1, 4)), (x, y, z), (x * 200, y * 300, 0)); bend(o, lambda a, b, c: tuple(Vector((a, b, c)) * (1 + .22 * _n(a, b, c, r))))
    return (24, 10, 0)
def _n(a, b, c, r):
    from mathutils import noise
    return noise.noise(Vector((a * 9 + r * 50, b * 9, c * 9))) - abs(noise.noise(Vector((a * 14, b * 14 + r * 30, c * 14))))
def mail():
    box((2, 1.3, .12), paper('#fdf6ee', bump=(40, .1)), r=.03); f = paper('#fffdf8', bump=(40, .1))
    slab([[(-.99, .64), (0, -.12), (.99, .64)]], .03, f, loc=(0, 0, .075), bev=.012)
    puff([[(x * .2, y * .2) for x, y in c] for c in outline(HEART)], .1, gloss('#e01f45'), loc=(0, -.06, .09)); return (-14, 24, 6)
def bubble3d():
    puff('M100 24C160 24 190 52 190 88S158 148 104 148Q90 148 80 146Q62 170 26 176Q46 156 42 134Q10 118 10 86C10 50 46 24 100 24Z', .34, gloss('#ff7fd0', grad=[(-.5, '#ff5fc4'), (.6, '#ffd9f2')]), power=.4)
    for x in (-.4, 0, .4): ball(.1, gloss('#fff'), (x, .14, .4))
    return (-8, 18, 0)
def window3d():
    m = plastic('#c9c5bd', rough=.4); box((2, 1.5, .2), m, r=.03); box((1.88, .24, .04), plastic('#24349a'), (0, .59, .1), r=.01)
    letters('Hello again', .17, plastic('#fff'), 'vt323', (-.4, .59, .13), depth=.02, bev=.004)
    for i in range(3): box((.17, .15, .05), m, (.82 - i * .2, .59, .13), r=.015)
    box((1.8, 1.1, .02), mat(art=word('MISS ME?', 100, 100, 38, 'vt323', '#20202a'), color='#fbfaf6', rough=.6), (0, -.12, .1), r=.005); box((.6, .24, .09), m, (0, -.44, .13), r=.03); letters('YES', .2, plastic('#20202a'), 'vt323', (0, -.44, .18), depth=.02, bev=.004); return (-12, 24, 3)
def keyboard():
    m, k = plastic('#dcd8cc', rough=.45), plastic('#f3f0e6', rough=.45); box((2, .74, .1), m, r=.03)
    for r in range(4):
        for i in range(14): box((.082, .095, .09), k, (-.9 + i * .096 + r % 2 * .012, .22 - r * .115, .08), r=.015, seg=2)
    box((.62, .095, .09), k, (-.26, -.25, .08), r=.015)
    for i in (0, 1, 8, 9, 10): box((.09, .095, .09), k, (-.9 + i * .125, -.25, .08), r=.015, seg=2)
    for r in range(5):
        for i in range(3): box((.095, .095, .09), plastic('#ff8fc8') if (r, i) == (4, 2) else k, (.62 + i * .115, .22 - r * .115, .08), r=.015, seg=2)
    return (-48, 0, 14)
def floppy():
    slab('M14 20Q14 10 24 10H172L190 28V180Q190 190 180 190H24Q14 190 14 180Z', .1, plastic('#2b56c9', rough=.4), bev=.025)
    box((1.36, 1.02, .02), paper(art=''.join(f'<path d="M0 {y}H200" stroke="#9db4dc" stroke-width="1.4"/>' for y in (66, 84, 102, 120)) + word('homework', 100, 80, 26, 'pacifico', '#c0263f')), (.02, -.32, .05), r=.008)
    slab([[(-.5, 0), (.5, 0), (.5, .56), (-.5, .56)], [(.18, .08), (.38, .08), (.38, .48), (.18, .48)]], .03, steel(rough=.3), loc=(.04, .34, .05), bev=.006); return (-12, 26, 6)

SCRAP = {'Push pin': push_pin, 'Masking tape': masking, 'Taped corner': corner, 'Hologram tape': holo, 'Torn note': torn, 'Notebook page': notebook, 'Paper clip': paperclip, 'Blank instant photo': instant, 'Binder clip': binder, 'Gingham tape': gingham, 'Luggage tag': tag, 'Ticket stub': ticket, 'Wax seal': wax, 'Safety pin': safety}
DESK = {'Warning sign': warning, 'Arrow pointer': arrow3d, 'Hand pointer': hand3d, 'Folder': folder, 'Waste basket': bin3d, 'Love mail': mail, 'Speech bubble': bubble3d, 'Hello window': window3d, 'Beige keyboard': keyboard, 'Floppy disk': floppy}
