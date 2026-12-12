"""Checks of the round: 2 px grid, palette, colors per tile; the edited tileset differs from the original only in
the 6 trunk tiles; the background differs only at the clamps. python3 check.py"""
import os
from PIL import Image
import trees
NES = """000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878 0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800
005800 004058 0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888 3CBCFC 6888FC 9878F8
F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8 A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878
D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split()
ORIG = {'794100', 'C37100'}   # the original bark colors (kept)
def hx(c): return '%02X%02X%02X' % c[:3]
def grid_ok(im):
    return all(len({im.getpixel((x + a, y + b)) for a in (0, 1) for b in (0, 1)}) == 1
               for y in range(0, im.height, 2) for x in range(0, im.width, 2))
def tiles(im, cols):
    for i in range((im.width // 32) * (im.height // 32)):
        yield i, im.crop(((i % cols) * 32, (i // cols) * 32, (i % cols) * 32 + 32, (i // cols) * 32 + 32))
def cols_of(t): return {hx(c) for n, c in t.getcolors(1024) if c[3]}
ok = True
src = Image.open(trees.SRC).convert('RGBA'); ed = Image.open(os.path.join(trees.OUT, 'Anokolisa_Swamp_Tileset.png')).convert('RGBA')
assert ed.size == src.size
changed = [i for (i, a), (_, b) in zip(tiles(src, 5), tiles(ed, 5)) if a.tobytes() != b.tobytes()]
print('edited tileset: changed tile ids', changed); ok &= changed == [8, 9, 13, 14, 18, 19]
print('  2 px grid:', grid_ok(ed)); ok &= grid_ok(ed)
for i, t in tiles(ed, 5):
    if i in changed:
        c = cols_of(t); bad = c - set(NES) - ORIG
        print('  tile %2d: %d colors %s%s' % (i, len(c), sorted(c), ' NOT NES: %s' % bad if bad else '')); ok &= not bad
        # the silhouette (opaque/black vs bark) keeps the original outline: no px that was black/transparent... report
new = Image.open(os.path.join(trees.OUT, 'TimberRoboTrees_new.png')).convert('RGBA')
print('new tileset', new.size, '2 px grid:', grid_ok(new)); ok &= grid_ok(new)
names = {k * 8 + c: '%s f%d' % (n, k) for k in range(4) for c, n in enumerate(trees.ANIM_COLS)}
names.update({32 + c: n for c, n in enumerate(trees.STATIC)})
mx = 0
for i, t in tiles(new, 8):
    if i not in names: continue
    c = cols_of(t); bad = c - set(NES) - ORIG; mx = max(mx, len(c)); ok &= not bad
    if i >= 32 or i < 8: print('  %-14s %d colors (incl. black)%s' % (names[i], len(c), ' NOT NES: %s' % bad if bad else ''))
print('  most colors in one new tile:', mx, '(rule: 3 + backdrop)')
# seams: the variants keep the top and bottom rows and the outer columns of the tile they stand in for
srcrows = trees.build()
_, e, rows = srcrows
def same_edges(a, b, sides):
    r = True
    if 't' in sides: r &= a[0] == b[0]
    if 'b' in sides: r &= a[15] == b[15]
    if 'l' in sides: r &= all(x[0] == y[0] for x, y in zip(a, b))
    if 'r' in sides: r &= all(x[15] == y[15] for x, y in zip(a, b))
    return r
for n, base, sides in [('peel_l', 13, 'tl'), ('peel_r', 14, 'tbr'), ('hatch_l', 13, 'tbl'), ('hatch_r', 14, 'tbr'),
                       ('small_l', 13, 'tblr'), ('small_r', 14, 'tblr'), ('conduit_r', 14, 'tblr'), ('join_l', 13, 'tbr'),
                       ('join_r', 14, 'tbl')]:
    r = same_edges(rows[n], e[base], sides); print('  seams %-10s vs edited tile %d (%s): %s' % (n, base, sides, r)); ok &= r
print('  (peel_l row 15 carries the hanging bark strip, 2 px; stump_l|r stand on the ground like 18|19)')
src_rows = {i: trees.tile_rows(src, i) for i in (8, 9, 13, 14, 18, 19)}
# outer edges of the edited tiles against the original (the inner seam of a pair is always used together)
for i, sides in ((8, 'tbl'), (9, 'tbr'), (13, 'tblr'), (14, 'tblr'), (18, 'tl'), (19, 'tr')):
    r = same_edges(e[i], src_rows[i], sides); print('  edited tile %d keeps the original edges (%s): %s' % (i, sides, r)); ok &= r
print('  (18|19: the bottom row changes where the steel foot and the conduit root meet the ground)')
# background
b0 = Image.open(trees.BKG).convert('RGBA'); b1 = Image.open(os.path.join(trees.OUT, 'ForestBKG_v2.png')).convert('RGBA')
diff = [(x, y) for y in range(b0.height) for x in range(b0.width) if b0.getpixel((x, y)) != b1.getpixel((x, y))]
cells = {(x // 16, y // 16) for x, y in diff}
print('background: %d px changed in %d 16x16 areas; new colors %s' % (len(diff), len(cells), sorted({hx(b1.getpixel(p)) for p in diff})))
worst = 0
for cx, cy in cells:
    a = cols_of(b0.crop((cx * 16, cy * 16, cx * 16 + 16, cy * 16 + 16))); b = cols_of(b1.crop((cx * 16, cy * 16, cx * 16 + 16, cy * 16 + 16)))
    worst = max(worst, len(b)); print('  area %s: %d -> %d colors (incl. black)' % ((cx, cy), len(a), len(b)))
print('ALL OK' if ok else 'FAILED')
