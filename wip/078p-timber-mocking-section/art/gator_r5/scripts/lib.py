"""Shared helpers for the Gator art, round 5. 1 art px = 1 NES px. Frame 48x32, ground line = last row (y 31)."""
from PIL import Image, ImageDraw, ImageFont
import os
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.dirname(HERE)
T = os.path.abspath(os.path.join(OUT, '..', '..'))
REPO_FRAMES = os.path.abspath(os.path.join(T, '..', '..', 'assets', 'sprites', 'frames'))
def _c(h): return tuple(bytes.fromhex(h)) + (255,)
# Round 5 palette: 9 colors (CanonHopper has 9). 3 greens with a big value step between each, 3 steels, red, brass.
# K outline + contact shadow | green armor: L pale (lit top planes), G mid (side planes), D shadow (undersides, far side)
# steel: W white (also the eye lens, teeth, claws), S light, N dark | R red (angry lens, mouth lining) | Y brass
COL = {'K': _c('000000'), 'L': _c('B8F8B8'), 'G': _c('00A800'), 'D': _c('006800'),
       'W': _c('FCFCFC'), 'S': _c('BCBCBC'), 'N': _c('7C7C7C'), 'R': _c('F83800'), 'Y': _c('F8B800')}
NAME = {v[:3]: k for k, v in COL.items()}
RED = {COL['R'][:3]}
# far-side parts (behind the body): flat and dark, so they read as one shape behind the lit near side
FAR = {'L': 'D', 'G': 'D', 'W': 'N', 'S': 'N', 'Y': 'N'}
# frozen = the ice colors of the repo's other frozen frames (000000 0078F8 3CBCFC FCFCFC)
_I = {'L': 'FCFCFC', 'G': '3CBCFC', 'D': '0078F8', 'S': '3CBCFC', 'N': '0078F8', 'R': '0078F8', 'Y': 'FCFCFC'}
ICE = {COL[k]: _c(v) for k, v in _I.items()}
NES = set(tuple(bytes.fromhex(h)) for h in """000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878
0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058
0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888
3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8
A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split())
FW, FH = 48, 32

def grid(text):
    rows = [r for r in text.split('\n') if r.strip() != '']
    w = max(len(r) for r in rows)
    return [r.ljust(w, '.') for r in rows]

def stamp(img, text, x, y, clip=True, hflip=False):
    """Draw an ASCII block with its top-left at (x, y). '.'/' ' = keep, '_' = erase."""
    g = grid(text)
    if hflip: g = [r[::-1] for r in g]
    for j, row in enumerate(g):
        for i, ch in enumerate(row):
            px, py = x + i, y + j
            if ch in '. ': continue
            if not (0 <= px < img.width and 0 <= py < img.height):
                if not clip: raise ValueError(f'out of frame {px},{py}')
                continue
            img.putpixel((px, py), (0, 0, 0, 0) if ch == '_' else COL[ch])
    return img

def frame(w=FW, h=FH): return Image.new('RGBA', (w, h), (0, 0, 0, 0))
def up(im, s): return im.resize((im.width * s, im.height * s), Image.NEAREST)
def split(im, h): return [im.crop((0, i * h, im.width, (i + 1) * h)) for i in range(im.height // h)]

def cells(im):
    px = im.load()
    for cy in range(0, im.height, 8):
        for cx in range(0, im.width, 8):
            cols = set()
            for y in range(cy, min(cy + 8, im.height)):
                for x in range(cx, min(cx + 8, im.width)):
                    if px[x, y][3]: cols.add(px[x, y][:3])
            yield cx, cy, cols

def ice(im):
    out = im.copy(); px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            if px[x, y] in ICE: px[x, y] = ICE[px[x, y]]
    return out

def ref(path, w, h, x=0, y=0):
    return Image.open(os.path.join(REPO_FRAMES, path)).convert('RGBA').crop((x, y, x + w, y + h))

def row_sheet(items, S, path, bg=(80, 48, 0, 255), label=True, cols=6):
    """items = [(name, image)]; cells sized to the largest image; bottom-aligned."""
    font = ImageFont.load_default()
    cw = max(i.width for _, i in items) * S + 8; chh = max(i.height for _, i in items) * S + (20 if label else 8)
    n = len(items); rows = (n + cols - 1) // cols
    sh = Image.new('RGBA', (min(n, cols) * cw + 8, rows * chh + 8), (40, 44, 60, 255)); d = ImageDraw.Draw(sh)
    for k, (name, im) in enumerate(items):
        x = 8 + (k % cols) * cw; y = 8 + (k // cols) * chh
        d.rectangle([x, y, x + cw - 9, y + chh - (21 if label else 9)], fill=bg)
        u = up(im, S); sh.alpha_composite(u, (x, y + chh - (20 if label else 8) - u.height))
        if label: d.text((x, y + chh - 18), name, fill=(255, 255, 255, 255), font=font)
    sh.save(path); return sh
