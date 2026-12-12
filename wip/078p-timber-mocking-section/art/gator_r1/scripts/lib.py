"""Shared helpers for the Gator concept art (round 1). 1 art px = 1 NES px."""
from PIL import Image, ImageDraw, ImageFont
import os
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.dirname(HERE)
REPO_FRAMES = os.path.abspath(os.path.join(OUT, '..', '..', '..', '..', 'assets', 'sprites', 'frames'))
COL = {'K': (0, 0, 0, 255), 'G': (0x00, 0xA8, 0x00, 255), 'W': (0xFC, 0xFC, 0xFC, 255),
       'Y': (0xF8, 0xB8, 0x00, 255), '.': (0, 0, 0, 0), ' ': (0, 0, 0, 0)}
PAL_A = {COL['K'][:3], COL['G'][:3], COL['W'][:3]}
PAL_B = {COL['K'][:3], COL['G'][:3], COL['Y'][:3]}
NES = set(bytes.fromhex(h) for h in """000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878
0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058
0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888
3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8
A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split())
NES = set(tuple(b) for b in NES)

def grid(text):
    rows = [r for r in text.split('\n') if r.strip() != '' or False]
    w = max(len(r) for r in rows)
    return [r.ljust(w, '.') for r in rows]

def stamp(img, text, x, y, flip=False, clip=False):
    """Draw an ASCII block with its top-left at (x, y). '.'/' ' = keep, '_' = erase."""
    g = grid(text)
    for j, row in enumerate(g):
        if flip: row = row[::-1]
        for i, ch in enumerate(row):
            px, py = x + i, y + j
            if not (0 <= px < img.width and 0 <= py < img.height): 
                if ch not in '. ' and not clip: raise ValueError(f'out of frame {px},{py}')
                continue
            if ch == '_': img.putpixel((px, py), (0, 0, 0, 0))
            elif ch not in '. ': img.putpixel((px, py), COL[ch])
    return img

def frame(w=48, h=32):
    return Image.new('RGBA', (w, h), (0, 0, 0, 0))

def up(im, s):
    return im.resize((im.width * s, im.height * s), Image.NEAREST)

def check(im, name):
    """NES palette; each aligned 8x8 cell fits PAL_A or PAL_B. Returns list of violations."""
    bad = []
    px = im.load()
    for cy in range(0, im.height, 8):
        for cx in range(0, im.width, 8):
            cols = set()
            for y in range(cy, min(cy + 8, im.height)):
                for x in range(cx, min(cx + 8, im.width)):
                    p = px[x, y]
                    if p[3] == 0: continue
                    if p[3] != 255: bad.append(f'{name}: semi-transparent px at {x},{y}')
                    if p[:3] not in NES: bad.append(f'{name}: non-NES color {p} at {x},{y}')
                    cols.add(p[:3])
            if not (cols <= PAL_A or cols <= PAL_B):
                bad.append(f'{name}: cell ({cx},{cy}) mixes palettes: ' + ' '.join('%02X%02X%02X' % c for c in sorted(cols)))
    return bad
