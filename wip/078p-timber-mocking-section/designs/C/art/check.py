"""Checks: NES palette, 2 px grid, background tile palettes, Mother sprite palettes."""
from PIL import Image
import paint, mother
NES = set("""000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878 0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058
0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888 3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8
A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split())
im = Image.open('mockup.png').convert('RGB')
assert im.size == (512, 448) and Image.open('mockup_1x.png').size == (256, 224)
px = im.load()
bad = sum(1 for y in range(0, 448, 2) for x in range(0, 512, 2)
          if len({px[x, y], px[x + 1, y], px[x, y + 1], px[x + 1, y + 1]}) > 1)
print('2x2 blocks with more than one color:', bad)
off = {}
for n, col in im.getcolors(99999):
    h = '%02X%02X%02X' % col
    if h not in NES:
        off[h] = n // 4
print('off-palette colors (NES px count):', off)
bg = paint.background(); b = bg.load(); viol = 0; used = set()
for ty in range(0, 224, 16):
    for tx in range(0, 256, 16):
        cols = {b[x, y] for y in range(ty, ty + 16) for x in range(tx, tx + 16)} - {paint.BD}
        ok = [i for i, p in enumerate(paint.PALS) if cols <= set(p)]
        if not ok: viol += 1
        elif cols: used.add(ok[0])
print('background tiles breaking one-palette rule:', viol, '| palettes used:', len(used))
s, p = mother.build()
print('Mother 8x8 cells breaking sprite palette rule:', mother.violations(s), mother.violations(p))
sh = Image.open('mother_sheet.png').convert('RGBA')
print('mother_sheet colors:', sorted('%02X%02X%02X' % c[1][:3] for c in sh.getcolors() if c[1][3]), sh.size)
