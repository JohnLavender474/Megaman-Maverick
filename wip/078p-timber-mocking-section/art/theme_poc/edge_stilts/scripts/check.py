"""Checks of the proof-of-concept screens and pieces: 2 px grid, NES master palette, THEME.md palette, and the
background color count per 16x16 NES-px cell (reported; the screens mix tiles and sprites, see design_notes.md)."""
import os, glob
from PIL import Image
from kit import OUT, PAL
NES = set('''000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878 0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800
005800 004058 0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888 3CBCFC 6888FC 9878F8
F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8 A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878
D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8'''.split())
THEME = set('503000 AC7C00 FCA044 FCE0A8 005800 00A800 58D854 F8B800 A81000 F83800 0000BC 0058F8 3CBCFC 7C7C7C BCBCBC FCFCFC F8D878 000000'.split())
hx = lambda p: '%02X%02X%02X' % p[:3]
ok = True
for name in ('edge', 'stilts'):
    im = Image.open(os.path.join(OUT, name + '.png')).convert('RGBA')
    assert im.size == (512, 448), im.size
    bad = 0
    for y in range(0, 448, 2):
        for x in range(0, 512, 2):
            p = im.getpixel((x, y))
            if not (p == im.getpixel((x + 1, y)) == im.getpixel((x, y + 1)) == im.getpixel((x + 1, y + 1))): bad += 1
    print('%s: 512x448, 2 px grid violations: %d' % (name, bad)); ok &= bad == 0
    b4 = Image.open(os.path.join(OUT, name + '_4x.png')); assert b4.size == (1024, 896)
    cols = {}
    for c, p in im.getcolors(99999): cols[hx(p)] = c
    non = sorted(c for c in cols if c not in NES)
    extra = sorted(c for c in cols if c in NES and c not in THEME)
    print('  colors: %d; NES but outside the THEME table: %s' % (len(cols), ' '.join(extra)))
    print('  not NES (all from reused game / draft sprites): %s' % (' '.join(non) or 'none'))
    n1 = im.resize((256, 224), Image.NEAREST)
    worst = 0; over = 0
    for ty in range(14):
        for tx in range(16):
            k = len(set(n1.crop((tx * 16, ty * 16, tx * 16 + 16, ty * 16 + 16)).getdata()))
            worst = max(worst, k); over += k > 4
    print('  16x16 cells with more than 3 colors + backdrop: %d of 224 (worst %d colors)' % (over, worst))
print('pieces:')
for f in sorted(glob.glob(os.path.join(OUT, 'pieces_1x', '*.png'))):
    im = Image.open(f).convert('RGBA')
    cols = sorted({hx(p) for c, p in im.getcolors(99999) if p[3]})
    non = [c for c in cols if c not in NES]; extra = [c for c in cols if c in NES and c not in THEME]
    alpha = [p[3] for c, p in im.getcolors(99999) if p[3] not in (0, 255)]
    ok &= not alpha
    print('  %-22s %3dx%-3d %2d colors%s%s' % (os.path.basename(f)[:-4], im.width, im.height, len(cols),
          ('  outside THEME: ' + ' '.join(extra)) if extra else '', ('  NOT NES: ' + ' '.join(non)) if non else ''))
    if non and not any(k in f for k in ('raft', 'gator')): ok = False
print('ALL OK' if ok else 'PROBLEMS')
