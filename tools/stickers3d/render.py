"""Renders the 3D stickers from code. No picture, scan or existing model is used as a source.

    pip install bpy==4.5.18 pillow scipy scikit-image resvg_py fonttools brotli        (Python 3.11)
    STICKER_FONTS=<folder with node_modules/@fontsource> python render.py ../../app/src/main/assets/stickers [name ...]

A name is a pack such as "glam" or one sticker such as "glam/red-lipstick"; with none, everything is drawn and the index is
rewritten. PART=0/4 to PART=3/4 share the work between processes. SIZE and SAMPLES set the quality: 300 and 20 make quick drafts."""
import os, sys, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import kit
from packs import PACKS

slug = lambda s: ''.join(c if c.isalnum() else '-' for c in s.lower()).strip('-').replace('--', '-')
out, want = sys.argv[1], sys.argv[2:]
part, parts = map(int, os.environ.get('PART', '0/1').split('/'))
n = -1
import traceback
for pack, years, items in PACKS:
    for name, fn in items.items():
        id = f'{slug(pack)}/{slug(name)}'
        if want and not any(w in (slug(pack), id) for w in want): continue
        n += 1
        if n % parts != part: continue
        t = time.time(); kit.reset()
        try: turn = fn() or (0, 0, 0)
        except Exception: traceback.print_exc(); print("Error in", id); continue
        os.makedirs(f'{out}/{slug(pack)}', exist_ok=True); kit.shoot(f'{out}/{id}', turn)
        print('##', id, round(time.time() - t, 1), flush=True)

# The rendered packs go first in the index, before the flat ones that tools/stickers writes.
path, rest, keep = f'{out}/index.txt', [], False
if os.path.exists(path):
    for line in open(path, encoding='utf8').read().splitlines():
        if line.startswith('# '): keep = line.split('\t')[0][2:] not in {p[0] for p in PACKS}
        if keep: rest.append(line)
if not want and part == 0:
    with open(path, 'w', encoding='utf8') as f:
        f.write('\n'.join([l for pack, years, items in PACKS for l in [f'# {pack}\t{years}'] + [f'{slug(pack)}/{slug(n)}\t{n}' for n in items]] + rest) + '\n')
