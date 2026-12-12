"""Shared helpers: NES palette, ASCII -> image, saving 1x + 4x."""
import os
from PIL import Image
OUT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
NES = """000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878
0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058
0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888
3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8
A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split()
def rgb(h): return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)
NES_RGB = {rgb(h)[:3] for h in NES}
T = (0, 0, 0, 0)
# legend shared by all NES-palette art
LEG = {'.': T, 'K': rgb('000000'),
       'M': rgb('AC7C00'), 'D': rgb('503000'), 'H': rgb('F8D878'),          # mud
       'O': rgb('E45C10'), 'R': rgb('881400'), 'C': rgb('FCE0A8'),          # log
       'G': rgb('00A800'), 'L': rgb('D8F878'), 'd': rgb('005800'),          # lily pad
       # CanonHopper's existing (non-NES) colors, kept as the game has them
       'g': rgb('43DB28'), 'l': rgb('CEF3B6'), 'w': rgb('FCFCFC'), 's': rgb('C3C3C3'), 'W': rgb('FFFFFF'),
       'y': rgb('FFC90E'), 'r': rgb('DA0707'), 'Y': rgb('FFF200')}
def grid(rows, w=None, h=None):
    rows = [r for r in rows]
    if h: assert len(rows) == h, (len(rows), h)
    W = w or len(rows[0])
    im = Image.new('RGBA', (W, len(rows)), T)
    for y, r in enumerate(rows):
        assert len(r) == W, 'row %d has %d, want %d: %s' % (y, len(r), W, r)
        for x, c in enumerate(r): im.putpixel((x, y), LEG[c])
    return im
def strip(frames):
    w, h = frames[0].size
    s = Image.new('RGBA', (w * len(frames), h), T)
    for i, f in enumerate(frames): s.paste(f, (i * w, 0))
    return s
def frames_of(im, n):
    w = im.width // n
    return [im.crop((i * w, 0, (i + 1) * w, im.height)) for i in range(n)]
def up(im, s): return im.resize((im.width * s, im.height * s), Image.NEAREST)
def save(im, rel):
    p1 = os.path.join(OUT, '1x', rel + '.png'); p4 = os.path.join(OUT, '4x', rel + '.png')
    for p in (p1, p4): os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p1)
    bg = Image.new('RGBA', im.size, (64, 64, 80, 255)); bg.alpha_composite(im); up(bg, 4).save(p4)
def load(rel): return Image.open(os.path.join(OUT, '1x', rel + '.png')).convert('RGBA')
def flip(im): return im.transpose(Image.FLIP_LEFT_RIGHT)
