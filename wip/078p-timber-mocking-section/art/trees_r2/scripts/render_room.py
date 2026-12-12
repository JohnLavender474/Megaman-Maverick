"""Copy of temp/.../render_room.py for the robotic trees: loads the EDITED tileset image in place of the original
and (with --variants) draws new variant tiles over some trunk tiles. The TMX is only read, never changed.

Usage: python3 render_room.py <room> <out.png> [--orig] [--variants] [--t <ms>] [--no-sprites]
  --orig      the original tileset (the "before" render)
  --variants  swap variant tiles in by the rule in place_variants() (a stand-in for the owner's placement in Tiled)
  --t         time in ms for the light animations (default 0)
"""
import sys, os, importlib.util, xml.etree.ElementTree as ET
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.abspath(os.path.join(HERE, '..'))
TDIR = os.path.abspath(os.path.join(OUT, '..', '..'))
spec = importlib.util.spec_from_file_location('rr', os.path.join(TDIR, 'render_room.py'))
rr = importlib.util.module_from_spec(spec); spec.loader.exec_module(rr)
import trees
WT = trees.WT
rr.FR = os.path.join(WT, 'assets/sprites/frames')
TMX = os.path.join(WT, 'assets/tiled_maps/tmx/TimberWoman_16x14_v4.tmx')
SWAMP_FIRST = 1
MID_L, MID_R = SWAMP_FIRST + 13, SWAMP_FIRST + 14

import scene
def new_tile(new, name, t, phase=0): return scene.new_tile(new, name, t, phase)

R1 = False   # True: the round 1 cycle (no overgrowth), for the round 1 vs round 2 comparison
def place_variants(root, layers, mw):
    """(layer index, tx, ty) -> (new tile name, phase). Rule: walk each trunk (a column of 13|14 pairs) and give
    it 1-2 features from a fixed cycle, at heights picked by a hash of its x; the phase also comes from the hash."""
    cyc = [('peel_vine', 'wrap1'), ('small_l', 'conduit'), ('plug',), ('wrap2', 'small_l'), ('conduit', 'peel'), ('wrap1',),
           ('hatch', 'small_r'), ('wrap2', 'peel_vine'), ('small_l',)]
    if R1: cyc = [('peel',), ('small_l', 'conduit'), ('hatch',), ('small_r', 'small_l'), ('conduit', 'peel'), ('small_l',),
                  ('hatch', 'small_r')]
    out = {}
    for li, data in enumerate(layers):
        cols = {}
        for i, g in enumerate(data):
            if g == MID_L and data[i + 1] == MID_R:
                cols.setdefault(i % mw, []).append(i // mw)
        for n, (tx, tys) in enumerate(sorted(cols.items())):
            feats = cyc[(tx // 3 + n) % len(cyc)]
            if len(tys) < 4: feats = feats[:1]
            used = set()
            for k, f in enumerate(feats):
                ty = tys[(tx * 7 + k * 3 + 1) % len(tys)]
                if ty in used or ty - 1 in used or ty + 1 in used: continue
                used.add(ty)
                ph = (tx + k) % 4
                if f in ('peel', 'hatch', 'peel_vine', 'plug', 'wrap1', 'wrap2'):
                    out[(li, tx, ty)] = (f + '_l', ph); out[(li, tx + 1, ty)] = (f + '_r', ph)
                elif f == 'small_l': out[(li, tx, ty)] = (f, ph)
                elif f == 'small_r': out[(li, tx + 1, ty)] = (f, ph)
                else: out[(li, tx + 1, ty)] = ('conduit_r', 0)
    return out

# stand-in limbs, anchors and vines (tile x, tile y in the room; 'vine:<piece>' = vine_r4 idle frame 0). The map has
# no limb and no vine yet: this list only shows how the tiles would sit in the room. It is NOT a map edit.
EXTRA = {'room13': [
    (4, 3, 'branch_end_over'), (5, 3, 'branch_vine'), (6, 3, 'branch_over'), (7, 3, 'join_l_over'),
    (5, 4, 'vine:top'), (5, 5, 'vine:m1'), (5, 6, 'vine:m3'), (5, 7, 'vine:m2'), (5, 8, 'vine:m5'), (5, 9, 'vine:bot'),
    (6, 4, 'deco_hang'),
    (23, 5, 'join_r_over'), (24, 5, 'stub_vine_r'), (24, 6, 'vine:top'), (24, 7, 'vine:m4'), (24, 8, 'vine:bot'),
    (41, 5, 'anchor_l'), (42, 5, 'vine:top_wall_l'), (42, 6, 'vine:m2'), (42, 7, 'vine:m1'), (42, 8, 'vine:bot'),
]}
def render(room, opts, t=0):
    root = ET.parse(TMX).getroot()
    T = 32; mw = int(root.get('width'))
    r = [o for og in root.iter('objectgroup') if og.get('name') == 'game_rooms' for o in og if o.get('name') == room][0]
    x, y, w, h = [int(float(r.get(k))) for k in ('x', 'y', 'width', 'height')]
    img = Image.new('RGBA', (w, h), (0, 0, 0, 255))
    bgname = 'ForestBKG_v2.png'
    p = os.path.join(OUT, bgname) if '--orig' not in opts and os.path.exists(os.path.join(OUT, bgname)) \
        else os.path.join(rr.FR, 'Backgrounds3', bgname)
    bg = Image.open(p).convert('RGBA'); bg = bg.resize((bg.width * 2, bg.height * 2), Image.NEAREST)
    for bx in range(0, w, bg.width): img.alpha_composite(bg, (bx, max(0, h - bg.height)))
    sets = rr.load_tilesets(root, os.path.dirname(TMX))
    if '--orig' not in opts:
        ed = Image.open(os.path.join(OUT, 'Anokolisa_Swamp_Tileset.png')).convert('RGBA')
        sets = [(f, c, tw, ed if f == SWAMP_FIRST else im) for f, c, tw, im in sets]
    new = Image.open(os.path.join(OUT, 'TimberRoboTrees_new.png')).convert('RGBA')
    layers = [[int(v) for v in l.find('data').text.replace('\n', '').split(',')] for l in root.iter('layer')]
    var = place_variants(root, layers, mw) if '--variants' in opts else {}
    cache = {}
    for li, data in enumerate(layers):
        for ty in range(y // T, (y + h) // T):
            for tx in range(x // T, (x + w) // T):
                gid = data[ty * mw + tx]
                if not gid: continue
                if (li, tx, ty) in var:
                    name, ph = var[(li, tx, ty)]
                    black = Image.new('RGBA', (32, 32), (0, 0, 0, 255)); black.alpha_composite(new_tile(new, name, t, ph))
                    img.alpha_composite(black, (tx * T - x, ty * T - y))
                else:
                    img.alpha_composite(rr.tile_image(sets, gid, cache), (tx * T - x, ty * T - y))
    if '--variants' in opts and not R1:
        for tx, ty, name in EXTRA.get(room, []):
            tl = scene.vine(name[5:]) if name.startswith('vine:') else new_tile(new, name, t, (tx + ty) % 4)
            img.alpha_composite(tl, (tx * T, ty * T))
    if '--no-sprites' not in opts:
        for og in root.iter('objectgroup'):
            for o in og:
                n = o.get('name')
                if n not in rr.SPRITES or og.get('name') == 'game_rooms': continue
                ox, oy = float(o.get('x')), float(o.get('y')); ow, oh = float(o.get('width', 0)), float(o.get('height', 0))
                if not (x <= ox < x + w and y <= oy < y + h): continue
                f = rr.first_frame(rr.SPRITES[n][0], rr.SPRITES[n][1])
                if f is None: continue
                size = rr.SPRITES[n][2]; f = f.resize((size, int(size * f.height / f.width)), Image.NEAREST)
                cx = ox + ow / 2 - x
                py = oy + oh - y - f.height if rr.SPRITES[n][3] == 'bottom' else oy + oh / 2 - y - f.height / 2
                img.alpha_composite(f, (int(cx - f.width / 2), int(py)))
    return img, var

if __name__ == '__main__':
    room, out = sys.argv[1:3]; opts = sys.argv[3:]
    t = int(opts[opts.index('--t') + 1]) if '--t' in opts else 0
    img, var = render(room, opts, t)
    img.convert('RGB').save(out); print(out, img.size, len(var), 'variant tiles')
