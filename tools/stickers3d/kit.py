"""Shapes, materials and studio lighting for the rendered stickers. x is right, y is up and z points at the camera."""
import math, os, random, re, sys, tempfile
import bpy, numpy as np
from mathutils import Euler, Matrix, Vector

FONTS = os.environ.get('STICKER_FONTS', 'fonts')
TMP = tempfile.mkdtemp()
rnd = random.Random(7)

def reset():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    rnd.seed(7)
    s = bpy.context.scene
    s.render.engine = 'CYCLES'
    c = s.cycles
    c.samples, c.use_denoising, c.denoiser = int(os.environ.get('SAMPLES', 56)), True, 'OPENIMAGEDENOISE'
    c.use_adaptive_sampling, c.adaptive_threshold = True, .03
    c.max_bounces, c.transmission_bounces, c.transparent_max_bounces, c.diffuse_bounces, c.glossy_bounces = 8, 8, 12, 2, 4
    c.caustics_reflective = c.caustics_refractive = False
    c.sample_clamp_indirect = 6
    if 'THREADS' in os.environ: s.render.threads_mode, s.render.threads = 'FIXED', int(os.environ['THREADS'])
    s.render.film_transparent = c.film_transparent_glass = True
    c.film_transparent_roughness = .3
    s.render.resolution_x = s.render.resolution_y = int(os.environ.get('SIZE', 660))
    s.render.image_settings.color_mode = 'RGBA'
    s.view_settings.view_transform = 'Khronos PBR Neutral'
    s.view_settings.exposure = .22
    w = bpy.data.worlds.new('w'); s.world = w; w.use_nodes = True
    n, l = w.node_tree.nodes, w.node_tree.links
    # A pale studio room: bright above, darker below, so that shiny things have something to reflect.
    tc, sep, ramp = n.new('ShaderNodeTexCoord'), n.new('ShaderNodeSeparateXYZ'), n.new('ShaderNodeValToRGB')
    mr = n.new('ShaderNodeMapRange'); mr.inputs[1].default_value = -1
    l.new(tc.outputs['Generated'], sep.inputs[0]); l.new(sep.outputs['Y'], mr.inputs[0]); l.new(mr.outputs[0], ramp.inputs[0])
    e = ramp.color_ramp.elements
    e[0].color, e[1].color = (.2, .2, .22, 1), (.95, .97, 1, 1)
    for p, v in ((.3, .12), (.44, .2), (.5, .55), (.58, .85)): e.new(p).color = (v, v, v * 1.03, 1)
    l.new(ramp.outputs[0], n['Background'].inputs[0]); n['Background'].inputs[1].default_value = .62
    # What shiny things reflect: a sky, a dark horizon and a bright floor.
    sky, bg, mix, lp = n.new('ShaderNodeValToRGB'), n.new('ShaderNodeBackground'), n.new('ShaderNodeMixShader'), n.new('ShaderNodeLightPath')
    e = sky.color_ramp.elements; e[0].color, e[1].color = (.35, .36, .4, 1), (.8, .86, .98, 1)
    for p, v in ((.3, .62), (.44, 1.05), (.478, .5), (.492, .05), (.53, .12), (.6, .5), (.74, 1.1)): e.new(p).color = (v * .98, v * .99, v * 1.03, 1)
    l.new(mr.outputs[0], sky.inputs[0]); l.new(sky.outputs[0], bg.inputs[0]); bg.inputs[1].default_value = 1
    l.new(lp.outputs['Is Glossy Ray'], mix.inputs[0]); l.new(n['Background'].outputs[0], mix.inputs[1]); l.new(bg.outputs[0], mix.inputs[2]); l.new(mix.outputs[0], n['World Output'].inputs[0])
    light((-3.4, 4.6, 4.2), 3.2, 330); light((4.6, .8, 3.4), 1.6, 70); light((0, 3, -4.5), 3, 160); light((-4.8, -.6, 1.5), 1, 45)

def light(loc, size, power, color=(1, 1, 1)):
    d = bpy.data.lights.new('l', 'AREA'); d.size, d.energy, d.color = size, power, color
    o = bpy.data.objects.new('l', d); o.location = loc
    o.rotation_euler = (-Vector(loc)).to_track_quat('-Z', 'Y').to_euler()
    o.visible_camera = False
    bpy.context.collection.objects.link(o)
    return o

# ---------------------------------------------------------------- materials
def rgb(c):
    if not isinstance(c, str): return (*c, 1)
    c = c.lstrip('#'); c = ''.join(q * 2 for q in c) if len(c) == 3 else c
    return (*[(v / 12.92 if v <= .04045 else ((v + .055) / 1.055) ** 2.4) for v in (int(c[i:i + 2], 16) / 255 for i in (0, 2, 4))], 1)

def mat(color='#ccc', rough=.35, metal=0, coat=0, trans=0, ior=1.45, sss=0, bump=None, glow=0, film=0, art=None, alpha=1, spots=None, grad=None, sheen=0, coatrough=.04):
    """bump: (scale, strength[, detail]) or 'weave'; art: an SVG body drawn in a 200 by 200 box over the front;
    spots: (color, scale, amount) mottling; grad: a list of (y from -1 to 1, color)."""
    m = bpy.data.materials.new('m'); m.use_nodes = True
    n, l = m.node_tree.nodes, m.node_tree.links
    b = n['Principled BSDF']; i = b.inputs
    i['Base Color'].default_value = rgb(color)
    i['Roughness'].default_value, i['Metallic'].default_value, i['IOR'].default_value = rough, metal, ior
    i['Coat Weight'].default_value, i['Coat Roughness'].default_value, i['Transmission Weight'].default_value = coat, coatrough, trans
    i['Subsurface Weight'].default_value, i['Subsurface Scale'].default_value = sss, .12
    i['Alpha'].default_value, i['Sheen Weight'].default_value = alpha, sheen
    if glow: i['Emission Color'].default_value, i['Emission Strength'].default_value = rgb(color), glow
    if film: i['Thin Film Thickness'].default_value, i['Thin Film IOR'].default_value = film, 1.6
    tc = n.new('ShaderNodeTexCoord')
    if spots:
        t, r, x = n.new('ShaderNodeTexNoise'), n.new('ShaderNodeValToRGB'), n.new('ShaderNodeMixRGB')
        t.inputs['Scale'].default_value, t.inputs['Detail'].default_value = spots[1], 5
        r.color_ramp.elements[0].position, r.color_ramp.elements[1].position = .42, .66
        l.new(tc.outputs['Object'], t.inputs['Vector']); l.new(t.outputs['Fac'], r.inputs[0])
        k = n.new('ShaderNodeMath'); k.operation = 'MULTIPLY'; k.inputs[1].default_value = spots[2]
        l.new(r.outputs[0], k.inputs[0]); l.new(k.outputs[0], x.inputs[0])
        x.inputs[1].default_value, x.inputs[2].default_value = rgb(color), rgb(spots[0]); l.new(x.outputs[0], i['Base Color'])
    if grad:
        sep, mr, r = n.new('ShaderNodeSeparateXYZ'), n.new('ShaderNodeMapRange'), n.new('ShaderNodeValToRGB')
        mr.inputs[1].default_value = -1
        l.new(tc.outputs['Object'], sep.inputs[0]); l.new(sep.outputs['Y'], mr.inputs[0]); l.new(mr.outputs[0], r.inputs[0])
        e = r.color_ramp.elements
        while len(e) < len(grad): e.new(.5)
        for q, (y, c) in zip(e, sorted(grad)): q.position, q.color = (y + 1) / 2, rgb(c)
        for q, (y, c) in zip(e, sorted(grad)): q.color = rgb(c)
        l.new(r.outputs[0], i['Base Color'])
    if art:
        t = n.new('ShaderNodeTexImage'); t.image = picture(art); t.extension = 'EXTEND'
        mp = n.new('ShaderNodeMapping'); mp.inputs['Scale'].default_value = (.5, .5, 1); mp.inputs['Location'].default_value = (.5, .5, 0)
        x = n.new('ShaderNodeMixRGB'); x.inputs[1].default_value = rgb(color)
        l.new(tc.outputs['Object'], mp.inputs[0]); l.new(mp.outputs[0], t.inputs[0])
        l.new(t.outputs['Alpha'], x.inputs[0]); l.new(t.outputs['Color'], x.inputs[2]); l.new(x.outputs[0], i['Base Color'])
        if glow: l.new(x.outputs[0], i['Emission Color'])
    if bump:
        if bump == 'weave':
            t = n.new('ShaderNodeTexBrick'); t.inputs['Scale'].default_value = 34; bump = (0, .35)
        else:
            t = n.new('ShaderNodeTexNoise'); t.inputs['Scale'].default_value = bump[0]; t.inputs['Detail'].default_value = bump[2] if len(bump) > 2 else 3
        l.new(tc.outputs['Object'], t.inputs['Vector'])
        u = n.new('ShaderNodeBump'); u.inputs['Strength'].default_value, u.inputs['Distance'].default_value = bump[1], .05
        l.new(t.outputs[0] if t.type == 'TEX_BRICK' else t.outputs['Fac'], u.inputs['Height']); l.new(u.outputs[0], i['Normal'])
    return m

plastic = lambda c, **k: mat(c, **{'rough': .28, 'coat': .5, **k})
gloss = lambda c, **k: mat(c, **{'rough': .16, 'coat': 1, **k})
matte = lambda c, **k: mat(c, **{'rough': .7, **k})
rubber = lambda c, **k: mat(c, **{'rough': .5, 'sss': .1, **k})
chrome = lambda c='#f2f3f6', **k: mat(c, **{'rough': .05, 'metal': 1, **k})
gold = lambda **k: mat('#f3bd4a', **{'rough': .16, 'metal': 1, **k})
steel = lambda **k: mat('#c3c6cc', **{'rough': .24, 'metal': 1, **k})
glass = lambda c='#fff', **k: mat(c, **{'rough': .02, 'trans': 1, 'ior': 1.35, **k})
paper = lambda c='#f8f6ee', **k: mat(c, **{'rough': .85, 'bump': (9, .35, 6), **k})
leather = lambda c, **k: mat(c, **{'rough': .42, 'coat': .15, 'bump': (42, .35, 2), **k})
fur = lambda c, **k: mat(c, **{'rough': .9, 'sheen': .6, 'bump': (30, 1, 8), **k})

_fonts = {}
def font(name):
    """A plain font file made from an @fontsource package, as (path, family name)."""
    if name not in _fonts:
        from fontTools.ttLib import TTFont
        f = TTFont(f'{FONTS}/node_modules/@fontsource/{name}/files/{name}-latin-400-normal.woff2'); f.flavor = None
        p = f'{TMP}/{name}.ttf'; f.save(p); _fonts[name] = (p, f['name'].getBestFamilyName())
    return _fonts[name]

def word(s, x, y, size, name, fill='#111', extra=''):
    return f'<text x="{x}" y="{y}" font-size="{size}" text-anchor="middle" font-family="{font(name)[1]}" fill="{fill}" {extra}>{s}</text>'

def word_shape(s, name, size=100, space=0):
    """The outline of some letters, centred in the 200 box."""
    from fontTools.ttLib import TTFont
    from fontTools.pens.recordingPen import DecomposingRecordingPen
    from fontTools.pens.transformPen import TransformPen
    f = TTFont(font(name)[0]); gs, cm, k, x, d = f.getGlyphSet(), f.getBestCmap(), size / f['head'].unitsPerEm, 0, []
    for ch in s:
        g = cm[ord(ch)]; p = DecomposingRecordingPen(gs); gs[g].draw(TransformPen(p, (k, 0, 0, -k, x, 0)))
        for op, a in p.value:
            if op == 'closePath': d.append('Z'); continue
            if op == 'qCurveTo':
                if a[-1] is None: a = (*a[:-1], ((a[0][0] + a[-2][0]) / 2, (a[0][1] + a[-2][1]) / 2)); d.append(f'M{a[-1][0]:.2f} {a[-1][1]:.2f}')
                for i, q in enumerate(a[:-1]):
                    e = a[-1] if i == len(a) - 2 else ((q[0] + a[i + 1][0]) / 2, (q[1] + a[i + 1][1]) / 2); d.append(f'Q{q[0]:.2f} {q[1]:.2f} {e[0]:.2f} {e[1]:.2f}')
                continue
            d.append({'moveTo': 'M', 'lineTo': 'L', 'curveTo': 'C'}[op] + ' '.join(f'{v:.2f}' for q in a for v in q))
        x += f['hmtx'][g][0] * k + space
    pts = [p for c in outline(''.join(d), 6) for p in c]; mx = (min(p[0] for p in pts) + max(p[0] for p in pts)) / 2; my = (min(p[1] for p in pts) + max(p[1] for p in pts)) / 2
    return [[(a - mx, b - my) for a, b in c] for c in outline(''.join(d), 6)]

def picture(svg):
    import resvg_py
    p = f'{TMP}/{abs(hash(svg))}.png'
    with open(p, 'wb') as f:
        f.write(bytes(resvg_py.svg_to_bytes(svg_string=f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200" width="1024" height="1024">{svg}</svg>', font_files=[q[0] for q in _fonts.values()] or None)))
    return bpy.data.images.load(p)

# ---------------------------------------------------------------- shapes
def add(me, m, loc=(0, 0, 0), rot=(0, 0, 0), smooth=35):
    o = bpy.data.objects.new('o', me); bpy.context.collection.objects.link(o)
    o.location, o.rotation_euler = loc, [math.radians(a) for a in rot]
    if m: me.materials.clear(); me.materials.append(m)
    if m and m.node_tree.nodes['Principled BSDF'].inputs['Transmission Weight'].default_value > .3: o.visible_shadow = False  # light passes through glass
    me.polygons.foreach_set('use_smooth', [True] * len(me.polygons))
    if smooth: me.set_sharp_from_angle(angle=math.radians(smooth))
    return o

def bake(o):
    """Turns an object with modifiers or curves into a plain mesh."""
    dg = bpy.context.evaluated_depsgraph_get(); dg.update()
    me = bpy.data.meshes.new_from_object(o.evaluated_get(dg)); bpy.data.objects.remove(o); return me

def mesh(v, f):
    me = bpy.data.meshes.new('m'); me.from_pydata([tuple(map(float, q)) for q in v], [], f); me.update(); return me

def box(size, m, loc=(0, 0, 0), rot=(0, 0, 0), r=.05, seg=5):
    x, y, z = [s / 2 for s in size]
    o = add(mesh([(a, b, c) for a in (-x, x) for b in (-y, y) for c in (-z, z)], [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]), None, smooth=0)
    if r:
        q = o.modifiers.new('b', 'BEVEL'); q.width, q.segments = min(r, min(size) * .49), seg
    return add(bake(o), m, loc, rot)

def round_off(p, k=8):
    """A smooth line through points. A point that is given twice stays a sharp corner."""
    runs, cur = [], [p[0]]
    for a, b in zip(p, p[1:]):
        if a == b: runs.append(cur); cur = [b]
        else: cur.append(b)
    out = []
    for q in runs + [cur]:
        if len(q) < 3: out += q; continue
        q = np.array([2 * np.array(q[0]) - q[1], *q, 2 * np.array(q[-1]) - q[-2]], float)
        for a, b, c, d in zip(q, q[1:], q[2:], q[3:]):
            out += [tuple(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)) for t in (i / k for i in range(k))]
        out.append(tuple(q[-2]))
    return [(max(0, r), y) for r, y in out]

def lathe(profile, m, loc=(0, 0, 0), rot=(0, 0, 0), n=72, smooth=40, fine=True):
    """Spins [(radius, y)] around the y axis."""
    if fine: profile = round_off(profile)
    v = [(r * math.cos(2 * math.pi * k / n), y, r * math.sin(2 * math.pi * k / n)) for r, y in profile for k in range(n)]
    f = [(j * n + k, (j + 1) * n + k, (j + 1) * n + (k + 1) % n, j * n + (k + 1) % n) for j in range(len(profile) - 1) for k in range(n)]
    me = mesh(v, f); import bmesh
    b = bmesh.new(); b.from_mesh(me); bmesh.ops.remove_doubles(b, verts=b.verts, dist=1e-5); bmesh.ops.recalc_face_normals(b, faces=b.faces); b.to_mesh(me); b.free()
    return add(me, m, loc, rot, smooth)

def cyl(r, h, m, loc=(0, 0, 0), rot=(0, 0, 0), bev=.02, r2=None, n=72):
    """A cylinder along y, with rounded rims."""
    r2 = r if r2 is None else r2; b = min(bev, h * .45, r * .45, max(r2, .01) * .45)
    arc = [i * math.pi / 8 for i in range(5)]
    return lathe([(0, -h / 2)] + [(r - b + b * math.sin(a), -h / 2 + b - b * math.cos(a)) for a in arc] + [(r2 - b + b * math.cos(a), h / 2 - b + b * math.sin(a)) for a in arc] + [(0, h / 2)], m, loc, rot, n, fine=False)

disc = lambda r, h, m, loc=(0, 0, 0), rot=(0, 0, 0), **k: cyl(r, h, m, loc, (rot[0] + 90, rot[1], rot[2]), **k)

def ball(r, m, loc=(0, 0, 0), rot=(0, 0, 0), n=48):
    s = (r, r, r) if not isinstance(r, tuple) else r
    o = lathe([(math.sin(math.pi * i / n), -math.cos(math.pi * i / n)) for i in range(n + 1)], m, loc, rot, n * 2, 0, False)
    o.data.transform(Matrix.Diagonal((*s, 1))); return o

def torus(R, r, m, loc=(0, 0, 0), rot=(0, 0, 0), n=96, k=24, arc=360):
    """A ring that faces the camera."""
    a = [math.radians(arc) * i / n for i in range(n + (arc < 360))]
    v = [((R + r * math.cos(2 * math.pi * j / k)) * math.cos(t), (R + r * math.cos(2 * math.pi * j / k)) * math.sin(t), r * math.sin(2 * math.pi * j / k)) for t in a for j in range(k)]
    N = len(a)
    f = [(i * k + j, ((i + 1) % N) * k + j, ((i + 1) % N) * k + (j + 1) % k, i * k + (j + 1) % k) for i in range(n if arc == 360 else n) for j in range(k) if arc == 360 or i + 1 < N]
    if arc < 360: f += [tuple(range(k)), tuple((N - 1) * k + j for j in range(k))[::-1]]
    return add(mesh(v, f), m, loc, rot, 0 if arc == 360 else 50)

def _curve(dim):
    c = bpy.data.curves.new('c', 'CURVE'); c.dimensions = dim; c.resolution_u = 12; return c

def tube(points, r, m, loc=(0, 0, 0), rot=(0, 0, 0), closed=False, radii=None, straight=False):
    """A round tube through points; radii scales the thickness at each one."""
    c = _curve('3D'); c.bevel_depth, c.bevel_resolution, c.use_fill_caps = r, 6, True
    s = c.splines.new('POLY' if straight else 'BEZIER')
    P = s.points if straight else s.bezier_points
    P.add(len(points) - 1)
    for k, (q, p) in enumerate(zip(P, points)):
        p = (*p, 0) if len(p) == 2 else p
        q.co = (*p, 1) if straight else p
        if not straight: q.handle_left_type = q.handle_right_type = 'AUTO'
        if radii: q.radius = radii[k]
    s.use_cyclic_u = closed
    o = bpy.data.objects.new('t', c); bpy.context.collection.objects.link(o)
    return add(bake(o), m, loc, rot, 60)

def outline(d, step=12, raw=False):
    """Points along each part of an SVG path with absolute M, L, H, V, C, S, Q, T and Z, moved from a 200 box to -1..1."""
    out, cur, pos, back = [], [], (0, 0), (0, 0)
    for cmd, args in re.findall(r'([MLHVCSQTZ])([^MLHVCSQTZ]*)', d):
        a = [float(x) for x in re.findall(r'-?\d*\.?\d+', args)]
        if cmd == 'M':
            if cur: out.append(cur)
            pos = (a[0], a[1]); cur = [pos]; a = a[2:]; cmd = 'L'
        if cmd == 'L':
            for i in range(0, len(a), 2): pos = (a[i], a[i + 1]); cur.append(pos)
        if cmd == 'H': pos = (a[0], pos[1]); cur.append(pos)
        if cmd == 'V': pos = (pos[0], a[0]); cur.append(pos)
        if cmd in 'ST':  # the first handle mirrors the last one
            k = 4 if cmd == 'S' else 2; b, end, h = [], pos, back
            for i in range(0, len(a), k):
                f = (2 * end[0] - h[0], 2 * end[1] - h[1]); b += [*f, *a[i:i + k]]; end = tuple(a[i + k - 2:i + k]); h = tuple(a[i:i + 2]) if cmd == 'S' else f
            a, cmd = b, 'C' if cmd == 'S' else 'Q'
        n = {'C': 6, 'Q': 4}.get(cmd)
        if n:
            for i in range(0, len(a), n):
                p = [pos] + [(a[i + j], a[i + j + 1]) for j in range(0, n, 2)]
                for k in range(1, step + 1):
                    t = k / step; q = p
                    while len(q) > 1: q = [((1 - t) * x[0] + t * y[0], (1 - t) * x[1] + t * y[1]) for x, y in zip(q, q[1:])]
                    cur.append(q[0])
                pos, back = p[-1], p[-2]
    if cur: out.append(cur)
    if raw: return out
    res = []
    for c in out:
        q = [((x - 100) / 100, (100 - y) / 100) for x, y in c]
        q = [p for i, p in enumerate(q) if i == 0 or math.dist(p, q[i - 1]) > 1e-5]
        if len(q) > 2 and math.dist(q[0], q[-1]) < 1e-5: q.pop()
        res.append(q)
    return res

def slab(d, depth, m, loc=(0, 0, 0), rot=(0, 0, 0), bev=.03, res=4, smooth=35):
    """A flat shape cut from an SVG path or a list of outlines, with rounded edges."""
    c = _curve('2D'); c.fill_mode = 'BOTH'; bev = min(bev, depth * .49)
    c.extrude, c.bevel_depth, c.bevel_resolution, c.offset = depth / 2 - bev, bev, res, -bev
    for pts in outline(d) if isinstance(d, str) else d:
        s = c.splines.new('POLY'); s.points.add(len(pts) - 1)
        for q, p in zip(s.points, pts): q.co = (p[0], p[1], 0, 1)
        s.use_cyclic_u = True
    o = bpy.data.objects.new('s', c); bpy.context.collection.objects.link(o)
    return add(bake(o), m, loc, rot, smooth)

def letters(s, size, m, name, loc=(0, 0, 0), rot=(0, 0, 0), depth=.12, bev=.025, space=1):
    c = bpy.data.curves.new('t', 'FONT'); c.body, c.size, c.font = s, size, bpy.data.fonts.load(font(name)[0])
    c.align_x, c.align_y, c.space_character = 'CENTER', 'CENTER', space
    c.extrude, c.bevel_depth, c.bevel_resolution, c.offset = depth / 2 - bev, bev, 4, -bev * .4
    o = bpy.data.objects.new('t', c); bpy.context.collection.objects.link(o)
    return add(bake(o), m, loc, rot, 35)

def inside(poly, x, y):
    r = np.zeros(np.shape(x), bool)
    for c in poly:
        P = np.array(c); Q = np.roll(P, -1, 0)
        for (a, b), (d, e) in zip(P, Q):
            if b != e: r ^= ((b > y) != (e > y)) & (x < (d - a) * (y - b) / (e - b) + a)
    return r

def puff(d, height, m, loc=(0, 0, 0), rot=(0, 0, 0), n=150, flat=False, wrinkle=0, power=.5, front_only=False):
    """Blows a flat outline up like a balloon: the height solves the same equation as a stretched skin."""
    from scipy.sparse import coo_matrix
    from scipy.sparse.linalg import spsolve
    from scipy.spatial import cKDTree
    poly = outline(d) if isinstance(d, str) else d
    A = np.concatenate([np.array(c) for c in poly]); lo, hi = A.min(0), A.max(0); h = max(hi - lo) / n
    xs, ys = np.arange(lo[0] - 1.5 * h, hi[0] + 2 * h, h), np.arange(lo[1] - 1.5 * h, hi[1] + 2 * h, h)
    X, Y = np.meshgrid(xs, ys); M = inside(poly, X, Y)
    edge = []
    for c in poly:
        P = np.array(c); Q = np.roll(P, -1, 0)
        for p, q in zip(P, Q):
            k = max(1, int(np.linalg.norm(q - p) / (h * .2))); edge.append(p + (q - p) * np.linspace(0, 1, k, endpoint=False)[:, None])
    edge = np.concatenate(edge); tree = cKDTree(edge)
    # Points outside the shape but next to it are pulled on to the outline.
    N = M.copy(); N[1:] |= M[:-1]; N[:-1] |= M[1:]; N[:, 1:] |= M[:, :-1]; N[:, :-1] |= M[:, 1:]
    N2 = N.copy(); N2[1:] |= N[:-1]; N2[:-1] |= N[1:]
    rim = N & ~M; near = tree.query(np.c_[X[M], Y[M]])[0]
    idx = -np.ones(M.shape, int); idx[M] = np.arange(M.sum()); k = M.sum(); r, c = np.where(M); me = idx[r, c]
    R, C, V = [me], [me], [np.full(k, 4.)]
    for dr, dc in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        j = idx[r + dr, c + dc]; g = j >= 0; R.append(me[g]); C.append(j[g]); V.append(np.full(g.sum(), -1.))
    u = spsolve(coo_matrix((np.concatenate(V), (np.concatenate(R), np.concatenate(C))), shape=(k, k)).tocsr(), np.ones(k))
    z = (u / u.max()) ** power * height
    if wrinkle:  # the small gathers along the seam of a foil balloon
        e = tree.query(np.c_[X[M], Y[M]])[1] * h * .2
        z *= 1 + wrinkle * np.exp(-near / .09) * (np.sin(e * 52) + .6 * np.sin(e * 87 + 1))
    Z = np.zeros(M.shape); Z[M] = z
    vid = -np.ones(M.shape, int); all_ = np.zeros(M.shape, bool)
    q = M[:-1, :-1].astype(int) + M[1:, :-1] + M[:-1, 1:] + M[1:, 1:]
    cells = np.argwhere(q >= 1)
    for a, b in ((0, 0), (1, 0), (0, 1), (1, 1)): all_[cells[:, 0] + a, cells[:, 1] + b] = True
    vid[all_] = np.arange(all_.sum()); P = np.c_[X[all_], Y[all_]]; out = ~M[all_]
    P[out] = edge[tree.query(P[out])[1]]
    front = np.c_[P, Z[all_]]; n0 = len(front)
    f = [(vid[a, b], vid[a, b + 1], vid[a + 1, b + 1], vid[a + 1, b]) for a, b in cells]
    back = np.c_[P, np.zeros(n0) if flat else -Z[all_]]
    if not front_only: f += [tuple(n0 + i for i in t[::-1]) for t in f]
    me = mesh(front if front_only else np.concatenate([front, back]), f); import bmesh
    b = bmesh.new(); b.from_mesh(me); bmesh.ops.remove_doubles(b, verts=b.verts, dist=h * .12); bmesh.ops.dissolve_degenerate(b, edges=b.edges, dist=h * .05); b.to_mesh(me); b.free()
    o = add(me, None, smooth=0)
    s = o.modifiers.new('s', 'SMOOTH'); s.factor, s.iterations = .5, 4
    return add(bake(o), m, loc, rot, 70 if flat else 0)

def bend(o, fn):
    """Moves every point of an object with fn(x, y, z)."""
    for v in o.data.vertices: v.co = fn(*v.co)
    o.data.update(); return o

def sheet(d, m, loc=(0, 0, 0), rot=(0, 0, 0), curl=.05, thick=.012, seed=0, n=110, waves=1.):
    """Paper or tape: a thin outline with creases and lifted corners."""
    from mathutils import noise
    o = puff(d, .0001, m, n=n, flat=True, front_only=True)
    def fn(x, y, z):
        p = Vector((x * 1.7 * waves + seed, y * 1.7 * waves, seed * 2))
        lift = curl * (noise.noise(p) + .45 * abs(noise.noise(p * 2.6)) + .16 * noise.noise(p * 6))
        return (x, y, z + lift + curl * .5 * (x * x + y * y) ** 1.5)
    bend(o, fn)
    s = o.modifiers.new('s', 'SOLIDIFY'); s.thickness = thick
    return add(bake(o), m, loc, rot, 50)

def gem(r, m, loc=(0, 0, 0), rot=(0, 0, 0), h=.55, n=8):
    """A round cut stone."""
    v = [(r * .55 * math.cos(2 * math.pi * k / n), r * .55 * math.sin(2 * math.pi * k / n), r * h) for k in range(n)]
    v += [(r * .86 * math.cos(2 * math.pi * (k + .5) / n), r * .86 * math.sin(2 * math.pi * (k + .5) / n), r * h * .62) for k in range(n)]
    v += [(r * math.cos(math.pi * k / n), r * math.sin(math.pi * k / n), r * h * .15) for k in range(2 * n)] + [(0, 0, -r * .6)]
    f = [tuple(range(n))]
    for k in range(n):
        k1, a, a0 = (k + 1) % n, 2 * n, (k - 1) % n
        f += [(k, n + k, k1), (n + k, a + 2 * k, a + 2 * k + 1), (n + k, a + 2 * k + 1, a + (2 * k + 2) % (2 * n)), (k1, n + k, a + (2 * k + 2) % (2 * n), n + k1)]
    f += [(4 * n, 2 * n + (k + 1) % (2 * n), 2 * n + k) for k in range(2 * n)]
    o = add(mesh(v, f), m, loc, rot, 0); o.data.polygons.foreach_set('use_smooth', [False] * len(o.data.polygons)); return o

def again(o, loc, rot=(0, 0, 0), k=1):
    """Another copy that shares the same mesh."""
    q = bpy.data.objects.new('i', o.data); bpy.context.collection.objects.link(q)
    q.location, q.rotation_euler, q.scale = loc, [math.radians(a) for a in rot], (k, k, k) if not isinstance(k, tuple) else k; return q

def group(objs, loc=(0, 0, 0), rot=(0, 0, 0), k=1):
    """Moves several objects as one."""
    T = Matrix.LocRotScale(Vector(loc), Euler([math.radians(a) for a in rot]), Vector((k, k, k)) if not isinstance(k, tuple) else Vector(k))
    bpy.context.view_layer.update()
    for o in objs: o.matrix_world = T @ o.matrix_world
    bpy.context.view_layer.update(); return objs

class made:
    """with made() as g: ... then g.all holds what was built inside."""
    def __enter__(self): self.before = set(bpy.context.collection.objects); return self
    def __exit__(self, *a): self.all = [o for o in bpy.context.collection.objects if o not in self.before]

# ---------------------------------------------------------------- picture
def shoot(out, turn=(0, 0, 0), lens=100):
    s = bpy.context.scene
    objs = [o for o in s.collection.objects if o.type == 'MESH']
    group(objs, rot=turn)
    pts = np.concatenate([(np.c_[np.array([v.co for v in o.data.vertices]), np.ones(len(o.data.vertices))] @ np.array(o.matrix_world).T)[:, :3] for o in objs])
    mid = (pts.min(0) + pts.max(0)) / 2
    cam = bpy.data.objects.new('c', bpy.data.cameras.new('c')); s.collection.objects.link(cam); s.camera = cam
    cam.data.lens = lens; dist = 2 * lens / 18
    q = pts - mid
    for _ in range(12):
        p = q[:, :2] / (dist - q[:, 2:]); c = (p.min(0) + p.max(0)) / 2; span = (p.max(0) - p.min(0)).max()
        q[:, :2] -= c * dist; mid[:2] += c * dist; dist *= span * lens / 36 * 1.03
        dist = max(dist, q[:, 2].max() + .3)
    cam.location = (*mid[:2], mid[2] + dist); cam.data.clip_end = 100
    # The lamps were set for a subject about two units wide.
    k = max((pts.max(0) - pts.min(0))[:2]) / 2
    for o in s.collection.objects:
        if o.type == 'LIGHT': o.location = Vector(mid) + o.location * k; o.data.size *= k; o.data.energy *= k * k
    s.render.filepath = out + '.png'
    bpy.ops.render.render(write_still=True)
    from PIL import Image
    im = Image.open(out + '.png').convert('RGBA'); im = im.crop(im.getchannel('A').point(lambda v: 255 * (v > 6)).getbbox())
    im.thumbnail((640, 640), Image.LANCZOS); im.save(out + '.webp', quality=88, method=6); os.remove(out + '.png')
