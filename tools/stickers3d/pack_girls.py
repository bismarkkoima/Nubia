"""Glam girls: fashion silhouettes built from tapered limbs, then blown up into glossy figures."""
from kit import *

p = lambda d: f'<path d="{d}"/>'
circ = lambda x, y, r, c='#fff': f'<circle cx="{x}" cy="{y}" r="{r}" fill="{c}"/>'
oval = lambda x, y, rx, ry, c='#fff': f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}" fill="{c}"/>'
line = lambda d, w, c='#fff': f'<path d="{d}" fill="none" stroke="{c}" stroke-width="{w}" stroke-linecap="round"/>'

g = lambda s, a: f'<g {a}>{s}</g>'
K = '#fff'

def limb(*P):
    """A limb through points of (x, y, thickness)."""
    out = ''
    for (x1, y1, a), (x2, y2, b) in zip(P, P[1:]):
        n = math.hypot(x2 - x1, y2 - y1); nx, ny = -(y2 - y1) / n, (x2 - x1) / n
        out += p(f'M{x1 + nx * a} {y1 + ny * a}L{x2 + nx * b} {y2 + ny * b}L{x2 - nx * b} {y2 - ny * b}L{x1 - nx * a} {y1 - ny * a}Z') + circ(x1, y1, a) + circ(x2, y2, b)
    return out
heel = lambda x, y, k=1, r=0: g(p('M-4 -4L4 -4Q6 4 13 9Q20 12 20 14.5L8 14.5Q2 11 -1.5 6L-3 15H-5.2L-6 2Z'), f'transform="translate({x} {y}) rotate({r}) scale({k} {abs(k)})"')

POSES = {
  'Runway walk': p('M92 12C108 6 120 16 118 32C118 44 130 52 126 72C116 78 108 66 106 52L92 46C84 40 80 18 92 12Z') + oval(98, 29, 10.5, 14, K) + limb([99, 40, 4.4], [101, 52, 5])
    + p('M84 54Q100 48 118 54L114 88Q122 118 142 154Q122 162 108 156L101 118L88 158Q70 160 58 150Q82 116 88 88Z')
    + limb([87, 57, 5], [68, 78, 4.2], [86, 94, 3.4]) + limb([115, 57, 5], [130, 82, 4.2], [138, 106, 3])
    + limb([94, 120, 7], [88, 150, 5.4], [80, 176, 3]) + limb([106, 120, 7], [112, 150, 5.4], [116, 174, 3]) + heel(80, 176, -.95) + heel(116, 174, .95),
  'Secret agent': p('M88 14C106 4 124 16 122 36C122 50 128 58 124 70L108 66L84 66C76 50 74 24 88 14Z') + oval(99, 32, 11, 14.5, K) + limb([100, 44, 4.6], [100, 54, 5])
    + p('M80 58L92 52L100 60L108 52L122 58L116 92Q122 122 128 142Q100 150 74 142Q80 120 84 92Z')
    + limb([83, 61, 5.4], [62, 74, 4.4], [66, 48, 3.4]) + p('M61 26H71V50H61ZM68 10H70.500V28H68Z') + limb([119, 61, 5.4], [136, 80, 4.4], [118, 92, 3.6])
    + limb([90, 140, 6], [80, 160, 5], [72, 176, 3]) + limb([112, 140, 6], [122, 160, 5], [130, 176, 3]) + heel(72, 176, -.95) + heel(130, 176, .95),
  'Armchair glamour': p('M22 78Q22 60 40 62Q54 64 54 82V116H122Q136 116 136 130V166H126V178H118V166H44V178H36V166H26Z')
    + p('M62 20C78 8 94 18 92 34C90 44 94 50 88 60C76 66 58 66 54 56C48 44 50 28 62 20Z') + oval(80, 34, 11, 13.5, K) + limb([75, 46, 4.6], [73, 56, 5.4])
    + p('M60 56Q74 50 86 58L88 90Q112 92 126 104L116 122H62Q54 90 60 56Z')
    + limb([84, 62, 5], [104, 78, 4.2], [96, 48, 3.2]) + p('M92 26L98 25L101 50L95 51Z') + limb([64, 62, 5], [60, 88, 4.4], [84, 100, 3.4])
    + limb([112, 106, 8], [146, 104, 6.4], [158, 140, 5], [164, 160, 3]) + limb([112, 112, 8], [142, 116, 6], [144, 150, 5], [142, 174, 3]) + heel(164, 160, .95, 12) + heel(142, 174, .95),
  'Evening gown': circ(104, 14, 9, K) + oval(100, 30, 11.5, 14.5, K) + limb([100, 42, 4.2], [100, 54, 4.6]) + circ(88, 40, 2, K) + circ(112, 40, 2, K)
    + p('M86 60Q100 54 114 60L111 88Q120 108 120 124Q124 158 164 184Q110 194 48 184Q80 160 82 124Q82 106 89 88Z') + limb([87, 60, 4.6], [68, 84, 4], [86, 98, 3.2]) + limb([113, 60, 4.6], [138, 70, 4], [146, 48, 3])
    + p('M146 50L126 26Q134 14 148 12Q162 12 170 22Z'),
  'Roller girl': circ(90, 34, 24, K) + circ(74, 26, 13, K) + circ(106, 26, 13, K) + circ(90, 14, 13, K) + limb([92, 52, 5], [95, 64, 5.4])
    + p('M80 66Q96 60 110 68L108 96Q116 108 114 118L86 116Q82 104 86 94Z') + limb([82, 68, 5], [56, 72, 4.2], [36, 54, 3.2]) + limb([108, 70, 5], [132, 66, 4.2], [152, 82, 3.2])
    + p('M86 110L104 116Q96 140 92 168H56Q74 140 86 110Z') + p('M98 112L115 112Q134 118 146 128L170 132L160 158Q138 154 122 142Q104 132 98 112Z')
    + p('M58 166H86Q98 170 98 177H56Z') + circ(64, 182, 6, K) + circ(88, 182, 6, K) + g(p('M-14 -10H8Q18 -6 18 0H-14Z') + circ(-8, 6, 6, K) + circ(12, 6, 6, K), 'transform="translate(176 146) rotate(-66)"'),
  'Flip phone call': p('M88 14C106 6 118 16 116 30L128 24Q144 34 140 62Q132 74 128 58Q128 44 116 42L92 48C80 40 78 20 88 14Z') + oval(98, 32, 11, 14, K) + limb([99, 44, 4.6], [100, 56, 5.2])
    + p('M84 58Q100 52 116 58L112 88Q120 98 119 110H82Q80 98 88 88Z') + limb([86, 61, 5], [66, 72, 4.2], [82, 42, 3.2]) + p('M78 22L84 21L88 46L82 47Z') + limb([114, 61, 5], [132, 84, 4.2], [136, 102, 3.2])
    + p('M82 106H101L96 142Q94 164 98 184H58Q72 160 76 136Z') + p('M99 106H119L126 138Q130 164 144 184H104Q108 162 104 142Z') + p('M122 112H156L160 138H118Z') + line('M127 113Q138 88 150 113', 3, K),
}

def figure(svg, m, turn=(-4, 14, 0)):
    """Traces the drawing, softens the joints and blows it up."""
    def f():
        import resvg_py
        from PIL import Image
        from scipy.ndimage import gaussian_filter
        from skimage.measure import approximate_polygon, find_contours
        q = f'{TMP}/girl.png'
        with open(q, 'wb') as o: o.write(bytes(resvg_py.svg_to_bytes(svg_string=f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="-20 -20 240 240" width="1440" height="1440"><rect x="-20" y="-20" width="240" height="240" fill="#000"/><g fill="#fff">{svg}</g></svg>')))
        a = gaussian_filter(np.asarray(Image.open(q).convert('L'), float) / 255, 6)
        P = [approximate_polygon(c, .5) for c in find_contours(a, .5) if len(c) > 60]
        puff([[(x / 600 - 1.2, 1.2 - y / 600) for y, x in c[:-1]] for c in P], .07, m(), n=260, power=.42)
        return turn
    return f
black = lambda: gloss('#0d0c12', rough=.1)
GIRLS = {name: figure(svg, black) for name, svg in POSES.items()}
