"""Pixel helpers for theme_bridge. 1 px here = 1 NES px (= 2 game px); tilesets are saved at 2x (32 px tiles).
The palette is the stage's own: Ansimuz's "pipe forest" colors plus the few Anokolisa colors already on screen."""
import os, random
import xml.etree.ElementTree as ET
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.abspath(os.path.join(HERE, '..'))
ART = os.path.abspath(os.path.join(OUT, '..'))
REPO = '/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section'
FR = os.path.join(REPO, 'assets/sprites/frames')
PNG = os.path.join(REPO, 'assets/tiled_maps/png')
TMX = os.path.join(REPO, 'assets/tiled_maps/tmx/TimberWoman_16x14_v4.tmx')
W, H = 256, 224


def rgb(h): return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


CLEAR = (0, 0, 0, 0)
HEX = {'k': '000000',
       # Ansimuz, pipe_forest.png (metal + rock)
       'o': '8A8A00', 'Y': 'EBD320', 'w': 'FFF392',      # his metal: shade / body / light (o and Y are also his leaves)
       'r': 'A23000', 'R': 'E35100', 'p': 'FF7930',      # his rock and coil reds
       # Ansimuz, pipe_forest_bkg.png (forest)
       'g': '495900',                                    # leaf dark
       'd': '794100', 'm': 'C37100',                     # his trunk and pipes (the stage's bark)
       't': '306141', 'T': '49A269', 'L': '71E392',      # his crystal plants: used for every light and screen
       # Anokolisa swamp / cave tiles as recolored in the stage
       'n': 'C8913E',                                    # log-end light
       '1': '1F2000', '2': '515200', '4': 'A6A725', '3': 'D9DA9D',   # grass cap
       'c': '105C68',                                    # swamp water
       '5': '3C3C3C', '8': 'A0A0A0', 'W': 'FEFFFF',      # cave stone greys: saw blade and sheave only
       }
RGB = {k: rgb(v) for k, v in HEX.items()}
RGB['.'] = CLEAR
STAGE_RGB = {rgb(v)[:3] for v in HEX.values()}
# colors of the reused stage tiles that the expansion itself never draws
STAGE_EXTRA = {rgb(h)[:3] for h in ('E45C10', 'FCA044', 'FCE0A8', '080808', '56B3C0', '321300', '00262D', '6F3F00',
                                    'A9A9A9', 'C9E29E', 'FCFCFC', 'BCBCBC', '004058', 'AC7C00', '503000')}


def new(w=W, h=H, c=None): return Image.new('RGBA', (w, h), RGB[c] if c else CLEAR)


def px(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height: im.putpixel((x, y), RGB[c])


def rect(im, x, y, w, h, c):
    for yy in range(max(0, y), min(im.height, y + h)):
        for xx in range(max(0, x), min(im.width, x + w)): im.putpixel((xx, yy), RGB[c])


def hl(im, x, y, w, c): rect(im, x, y, w, 1, c)


def vl(im, x, y, h, c): rect(im, x, y, 1, h, c)


def art(rows):
    w = max(len(r) for r in rows)
    im = new(w, len(rows))
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch not in '. ': im.putpixel((x, y), RGB[ch])
    return im


def put(im, spr, x, y):
    cx, cy = max(0, -x), max(0, -y)
    if cx >= spr.width or cy >= spr.height: return
    if cx or cy: spr = spr.crop((cx, cy, spr.width, spr.height))
    im.alpha_composite(spr, (max(0, x), max(0, y)))


def flip(im): return im.transpose(Image.FLIP_LEFT_RIGHT)


def flipv(im): return im.transpose(Image.FLIP_TOP_BOTTOM)


def turn(im): return im.transpose(Image.TRANSPOSE)          # 90-degree only (x <-> y)


def up(im, s): return im.resize((im.width * s, im.height * s), Image.NEAREST)


def half(im): return im.resize((im.width // 2, im.height // 2), Image.NEAREST)


def game(rel, box=None):
    im = Image.open(os.path.join(FR, rel)).convert('RGBA')
    return im.crop(box) if box else im


def draft(rel, box=None):
    im = Image.open(os.path.join(ART, rel)).convert('RGBA')
    return im.crop(box) if box else im


def recolor(im, mp):
    out = im.copy(); m = {rgb(k): RGB[v] for k, v in mp.items()}
    out.putdata([m.get(p, p) for p in out.getdata()])
    return out


def on_ground(spr, ground_y): return ground_y - spr.getbbox()[3]


def rng(seed): return random.Random(seed)


# ------------------------------------------------------------------ the original tilesets, at 1 px = 1 NES px
_cache = {}


def _sheet(name):
    if name not in _cache: _cache[name] = half(Image.open(os.path.join(PNG, name)).convert('RGBA'))
    return _cache[name]


def _tile(name, cols, i):
    return _sheet(name).crop(((i % cols) * 16, (i // cols) * 16, (i % cols) * 16 + 16, (i // cols) * 16 + 16))


def pf(i):
    """Ansimuz pipe_forest.png tile (7 columns, 21 tiles)."""
    return _tile('pipe_forest.png', 7, i)


def pfbox(x, y, w, h): return _sheet('pipe_forest.png').crop((x, y, x + w, y + h))


def sw(i): return _tile('Anokolisa_Swamp_Tileset.png', 5, i)


def cv(i): return _tile('Anokolisa_Cave_Tileset.png', 8, i)


def t1(i): return _tile('Tileset1_Full_32x32.png', 32, i)


def bkg():
    """Ansimuz forest background as the stage draws it (ForestBKG_v2, 672x224, 1 px = 1 NES px)."""
    if 'bkg' not in _cache: _cache['bkg'] = game('Backgrounds3/ForestBKG_v2.png')
    return _cache['bkg']


# ------------------------------------------------------------------ a window of the live map (no TMX edit)
_map = {}


def _load():
    if _map: return _map
    root = ET.parse(TMX).getroot()
    _map['w'] = int(root.get('width'))
    _map['layers'] = {l.get('name'): [int(v) for v in l.find('data').text.replace('\n', '').split(',')] for l in root.iter('layer')}
    _map['rooms'] = {o.get('name'): tuple(int(float(o.get(k))) // 32 for k in ('x', 'y', 'width', 'height'))
                     for og in root.iter('objectgroup') if og.get('name') == 'game_rooms' for o in og}
    return _map


FIRST = ((1116, 'cv'), (1095, 'pf'), (71, 't1'), (1, 'sw'))


def gid_tile(gid):
    fl = gid & 0xE0000000; g = gid & 0x1FFFFFFF
    for first, nm in FIRST:
        if g >= first:
            t = {'cv': cv, 'pf': pf, 't1': t1, 'sw': sw}[nm](g - first); break
    if fl & 0x80000000: t = flip(t)
    if fl & 0x40000000: t = flipv(t)
    return t


def live(room, tx=0, ty=0, cols=16, rows=14, background=True, skip=(), layers=('tiles2', 'tiles1', 'tiles0')):
    """The live room at tile offset (tx, ty): background + tile layers, exactly as render_room.py draws them.
    skip: set of (col, row) cells of the window to leave empty (for a swap)."""
    m = _load(); rx, ry, rw, rh = m['rooms'][room]
    im = new(cols * 16, rows * 16, 'k' if background else None)
    if background:
        b = bkg()
        for bx in range(-((tx * 16) % b.width), cols * 16, b.width): put(im, b, bx, rh * 16 - b.height - ty * 16)
    for name in layers:
        data = m['layers'][name]
        for j in range(rows):
            for i in range(cols):
                if (i, j) in skip: continue
                gid = data[(ry + ty + j) * m['w'] + rx + tx + i]
                if gid: put(im, gid_tile(gid), i * 16, j * 16)
    return im


def save_screen(im, name, tag=None):
    flat = Image.new('RGBA', im.size, (0, 0, 0, 255)); flat.alpha_composite(im)
    up(flat, 2).convert('RGB').save(os.path.join(OUT, name + '.png'))
    up(flat, 4).convert('RGB').save(os.path.join(OUT, name + '_4x.png'))
    if tag: up(flat, 2).convert('RGB').save(os.path.join(OUT, 'passes', '%s_%s.png' % (tag, name)))
    return flat
