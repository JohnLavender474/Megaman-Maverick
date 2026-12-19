"""Pixel helpers for theme_poc_r2. 1 px here = 1 NES px (the screens are saved at 2x and 4x)."""
import os, random
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.abspath(os.path.join(HERE, '..'))
ART = os.path.abspath(os.path.join(OUT, '..'))
REPO = '/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section'
FR = os.path.join(REPO, 'assets/sprites/frames')
PNG = os.path.join(REPO, 'assets/tiled_maps/png')
W, H = 256, 224

NES = """000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878
0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058
0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888
3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8
A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split()


def rgb(h): return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


NES_RGB = {rgb(h)[:3] for h in NES}
CLEAR = (0, 0, 0, 0)
HEX = {'k': '000000',
       's': '7C7C7C', 'S': 'BCBCBC', 'w': 'FCFCFC',                 # steel
       'd': '503000', 'm': 'AC7C00', 'o': 'FCA044', 'c': 'FCE0A8',  # wood (dark / mid / light / cut face)
       'y': 'F8B800',                                               # brass, crane paint, warm light
       'g': '005800', 'G': '00A800', 'l': '58D854',                 # foliage
       'r': 'A81000', 'R': 'F83800',                                # painted red
       'b': '0000BC', 'B': '0058F8', 'L': '3CBCFC', 'a': 'A4E4FC',  # painted blue, cool light
       't': '004058', 'T': '008888',                                # far layer, mist
       'h': 'F8D878',                                               # mud light, sky
       'e': 'E45C10', 'u': '881400',                                # sunset, copper
       'v': '007800',                                               # decorative cable green
       }
RGB = {k: rgb(v) for k, v in HEX.items()}
RGB['.'] = CLEAR


def new(w=W, h=H, c=None): return Image.new('RGBA', (w, h), RGB[c] if c else CLEAR)


def px(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height: im.putpixel((x, y), RGB[c])


def rect(im, x, y, w, h, c):
    for yy in range(max(0, y), min(im.height, y + h)):
        for xx in range(max(0, x), min(im.width, x + w)): im.putpixel((xx, yy), RGB[c])


def hl(im, x, y, w, c): rect(im, x, y, w, 1, c)


def vl(im, x, y, h, c): rect(im, x, y, 1, h, c)


def art(rows, legend=None):
    w = max(len(r) for r in rows)
    im = new(w, len(rows))
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch not in '. ': im.putpixel((x, y), (legend or RGB)[ch] if not legend or ch in legend else RGB[ch])
    return im


def put(im, spr, x, y): im.alpha_composite(spr, (x, y)) if 0 <= x and 0 <= y else _put_clip(im, spr, x, y)


def _put_clip(im, spr, x, y):
    cx, cy = max(0, -x), max(0, -y)
    if cx >= spr.width or cy >= spr.height: return
    im.alpha_composite(spr.crop((cx, cy, spr.width, spr.height)), (max(0, x), max(0, y)))


def flip(im): return im.transpose(Image.FLIP_LEFT_RIGHT)


def flipv(im): return im.transpose(Image.FLIP_TOP_BOTTOM)


def up(im, s): return im.resize((im.width * s, im.height * s), Image.NEAREST)


def game(rel, box=None):
    im = Image.open(os.path.join(FR, rel)).convert('RGBA')
    return im.crop(box) if box else im


def draft(rel, box=None):
    im = Image.open(os.path.join(ART, rel)).convert('RGBA')
    return im.crop(box) if box else im


def recolor(im, mp):
    """mp: {'HEX': 'char'}; returns a copy with those colors swapped."""
    out = im.copy()
    m = {rgb(k): RGB[v] for k, v in mp.items()}
    out.putdata([m.get(p, p) for p in out.getdata()])
    return out


def mono(im, lut):
    """Silhouette recolor by brightness: lut = [(max_luma, char), ...]."""
    out = im.copy(); d = []
    for p in im.getdata():
        if not p[3]: d.append(p); continue
        lu = (p[0] * 3 + p[1] * 6 + p[2]) // 10
        for mx, ch in lut:
            if lu <= mx: d.append(RGB[ch]); break
    out.putdata(d); return out


def on_ground(spr, ground_y):
    """Top y so that the lowest opaque row of the sprite stands on ground_y (the top art row of the floor)."""
    return ground_y - spr.getbbox()[3]


def rng(seed): return random.Random(seed)


def save_screen(im, name, tag=None):
    flat = Image.new('RGBA', im.size, (0, 0, 0, 255)); flat.alpha_composite(im)
    up(flat, 2).convert('RGB').save(os.path.join(OUT, name + '.png'))
    up(flat, 4).convert('RGB').save(os.path.join(OUT, name + '_4x.png'))
    if tag: up(flat, 2).convert('RGB').save(os.path.join(OUT, 'passes', '%s_%s.png' % (tag, name)))
    return flat
