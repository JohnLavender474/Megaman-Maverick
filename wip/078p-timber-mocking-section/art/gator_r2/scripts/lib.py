"""Shared helpers for the Gator art, round 2. 1 art px = 1 NES px. Frame 48x32, ground line = last row (y 31)."""
from PIL import Image, ImageDraw, ImageFont
import os
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.dirname(HERE)
T = os.path.abspath(os.path.join(OUT, '..', '..'))
REPO_FRAMES = os.path.abspath(os.path.join(T, '..', '..', 'assets', 'sprites', 'frames'))
GREEN = (0x00, 0xA8, 0x00)
COL = {'K': (0, 0, 0, 255), 'G': GREEN + (255,), 'W': (0xFC, 0xFC, 0xFC, 255), 'R': (0xF8, 0x38, 0x00, 255)}
# sprite palettes (3 colors + transparent): A = armor, B = steel head / eye lens / mouth / belly light / overhead
PAL_A = {COL['K'][:3], COL['G'][:3], COL['W'][:3]}
PAL_B = {COL['K'][:3], COL['R'][:3], COL['W'][:3]}
# frozen = palette swap of A and B (as the repo's other frozen frames: 000000 0078F8 3CBCFC FCFCFC)
ICE = {COL['G']: (0x3C, 0xBC, 0xFC, 255), COL['R']: (0x00, 0x78, 0xF8, 255)}
PAL_A_ICE = {(0, 0, 0), (0x3C, 0xBC, 0xFC), (0xFC, 0xFC, 0xFC)}
PAL_B_ICE = {(0, 0, 0), (0x00, 0x78, 0xF8), (0xFC, 0xFC, 0xFC)}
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

def stamp(img, text, x, y, clip=False, vflip=False):
    """Draw an ASCII block with its top-left at (x, y). '.'/' ' = keep, '_' = erase."""
    g = grid(text)
    if vflip: g = g[::-1]
    for j, row in enumerate(g):
        for i, ch in enumerate(row):
            px, py = x + i, y + j
            if ch in '. ': continue
            if not (0 <= px < img.width and 0 <= py < img.height):
                if not clip: raise ValueError(f'out of frame {px},{py}')
                continue
            img.putpixel((px, py), (0, 0, 0, 0) if ch == '_' else COL[ch])
    return img

def frame(w=FW, h=FH):
    return Image.new('RGBA', (w, h), (0, 0, 0, 0))

def up(im, s):
    return im.resize((im.width * s, im.height * s), Image.NEAREST)

def cells(im):
    px = im.load()
    for cy in range(0, im.height, 8):
        for cx in range(0, im.width, 8):
            cols = set()
            for y in range(cy, min(cy + 8, im.height)):
                for x in range(cx, min(cx + 8, im.width)):
                    if px[x, y][3]: cols.add(px[x, y][:3])
            yield cx, cy, cols

def check(im, name, pals=(PAL_A, PAL_B)):
    """NES palette; no half-transparent px; each aligned 8x8 cell fits one of the palettes."""
    bad = []
    for _, p in im.getcolors(4096):
        if p[3] not in (0, 255): bad.append(f'{name}: half-transparent color {p}')
        elif p[3] and p[:3] not in NES: bad.append(f'{name}: non-NES color {p}')
    for cx, cy, cols in cells(im):
        if not any(cols <= p for p in pals):
            bad.append(f'{name}: cell ({cx},{cy}) mixes palettes: ' + ' '.join('%02X%02X%02X' % c for c in sorted(cols)))
    return bad

def zoom(frames, path, S=8, cols=4, bg=(80, 48, 0, 255)):
    """Study sheet: frames at S x with the 8x8 cell grid; a cell that breaks the palette rule gets a magenta box."""
    n = len(frames); rows = (n + cols - 1) // cols
    w, h = frames[0][1].size
    sheet = Image.new('RGBA', (cols * (w * S + 6) + 6, rows * (h * S + 18) + 6), (40, 44, 60, 255))
    d = ImageDraw.Draw(sheet); font = ImageFont.load_default()
    for i, (name, im) in enumerate(frames):
        x = 6 + (i % cols) * (w * S + 6); y = 6 + (i // cols) * (h * S + 18)
        d.rectangle([x, y, x + w * S - 1, y + h * S - 1], fill=bg)
        sheet.alpha_composite(up(im, S), (x, y))
        for gx in range(0, w + 1, 8): d.line([x + gx * S, y, x + gx * S, y + h * S], fill=(120, 90, 40, 255))
        for gy in range(0, h + 1, 8): d.line([x, y + gy * S, x + w * S, y + gy * S], fill=(120, 90, 40, 255))
        for cx, cy, cs in cells(im):
            if not (cs <= PAL_A or cs <= PAL_B or cs <= PAL_A_ICE or cs <= PAL_B_ICE):
                d.rectangle([x + cx * S, y + cy * S, x + cx * S + 8 * S - 1, y + cy * S + 8 * S - 1], outline=(255, 0, 255, 255), width=2)
        d.text((x, y + h * S + 3), name, fill=(255, 255, 255, 255), font=font)
    sheet.save(path)
