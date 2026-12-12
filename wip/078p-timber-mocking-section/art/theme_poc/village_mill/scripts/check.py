"""Check: 2 px grid on the 2x files, NES master palette, sprite colors, 16x16 attribute cells (info)."""
from px import *
import village, mill

ok = True
def hx(c): return '%02X%02X%02X' % c[:3]

for name in ('village.png', 'mill.png'):
    im = Image.open(os.path.join(OUT, name)).convert('RGBA')
    assert im.size == (512, 448), im.size
    p = im.load(); bad = 0
    for y in range(0, 448, 2):
        for x in range(0, 512, 2):
            if not (p[x, y] == p[x + 1, y] == p[x, y + 1] == p[x + 1, y + 1]):
                bad += 1
    print(name, '2 px grid:', 'OK' if not bad else 'FAIL %d' % bad); ok &= not bad
    im4 = Image.open(os.path.join(OUT, name.replace('.png', '_4x.png')))
    assert im4.size == (1024, 896)

for name, mod in (('village', village), ('mill', mill)):
    env = mod.build(sprites=False).im
    full = mod.build().im
    cols = set(c for n, c in env.getcolors(100000))
    non = sorted(hx(c) for c in cols if c not in NES)
    print(name, 'environment colors:', len(cols), 'non-NES:', non or 'none'); ok &= not non
    spr = set(c for n, c in full.getcolors(100000)) - cols
    print(name, 'extra colors from the real game sprites:', sorted(hx(c) for c in spr),
          '(non-NES: %s)' % sorted(hx(c) for c in spr if c not in NES))
    over = 0; worst = 0
    p = env.load()
    for ty in range(14):
        for tx in range(16):
            s = set(p[x, y] for y in range(ty * 16, ty * 16 + 16) for x in range(tx * 16, tx * 16 + 16))
            if len(s) > 4:
                over += 1
            worst = max(worst, len(s))
    print(name, '16x16 cells with more than 3 colors + backdrop: %d of 224 (worst cell %d colors)' % (over, worst))

sheet = Image.open(os.path.join(OUT, 'style_tiles_1x.png')).convert('RGBA')
non = sorted(hx(c) for n, c in sheet.getcolors(100000) if c not in NES)
print('style tiles colors non-NES:', non or 'none'); ok &= not non
def gif_tables(d):
    """(frames, local color tables) read from the GIF bytes: one shared palette = 0 local tables"""
    i = 13 + (3 * (2 << (d[10] & 7)) if d[10] & 0x80 else 0); loc = fr = 0
    while i < len(d):
        b = d[i]
        if b == 0x2C:
            fr += 1; packed = d[i + 9]; i += 10
            if packed & 0x80:
                loc += 1; i += 3 * (2 << (packed & 7))
            i += 1
            while d[i]:
                i += d[i] + 1
            i += 1
        elif b == 0x21:
            i += 2
            while d[i]:
                i += d[i] + 1
            i += 1
        else:
            break
    return fr, loc


for g in ('mill_anim.gif', 'village_anim.gif'):
    pth = os.path.join(OUT, g)
    if os.path.exists(pth):
        fr, loc = gif_tables(open(pth, 'rb').read())
        print(g, 'frames', fr, 'local color tables', loc, '(one shared palette)' if loc == 0 else 'FAIL'); ok &= loc == 0
print('ALL OK' if ok else 'FAILED')
