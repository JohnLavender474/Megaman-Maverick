"""Checks of round 2. python3 check.py
  - 2 px grid, NES palette, colors per tile (reported against the exceptions in design_notes.md)
  - round 1 is kept: the edited tileset copy and tile ids 0-39 of TimberRoboTrees_new.png equal round 1's files
  - seams: trunk variants vs the edited 13|14; the limb-cord contract between the limb tiles
  - vine-top seams with vine_r4: branch_vine / stub_vine_r row 15 vs `top` row 0; anchor_l vs `top_wall_l` column 0;
    anchor_r / anchor_r_trunk vs `top_wall_r` column 15 (every state and frame of the vine pieces)
  - the climbable / decorative rule: the bright cord colors and the shine appear only in the anchor tiles
  - TSX: ids, frame ids and loop lengths"""
import os, xml.etree.ElementTree as ET
from PIL import Image
import trees
NES = """000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878 0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800
005800 004058 0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888 3CBCFC 6888FC 9878F8
F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8 A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878
D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split()
ORIG = {'794100', 'C37100'}
BRIGHT = {'00A800', '0058F8', 'B8F8B8'}      # climbable only (005800 and 0000BC are shared: its shadows)
DECO = {'007800', '005800', '0000BC', '004058'}
ANCHORS = {'branch_vine', 'stub_vine_r', 'anchor_l', 'anchor_r', 'anchor_r_trunk', 'branch_cable'}
R1 = os.path.join(trees.OUT, '..', 'trees_r1')
VINE = os.path.join(trees.OUT, '..', 'vine_r4', '1x')
def hx(c): return '%02X%02X%02X' % c[:3]
def grid_ok(im):
    return all(len({im.getpixel((x + a, y + b)) for a in (0, 1) for b in (0, 1)}) == 1
               for y in range(0, im.height, 2) for x in range(0, im.width, 2))
def cols_of(t): return {hx(c) for n, c in t.getcolors(1024) if c[3]}
ok = True
def say(label, r):
    global ok; ok &= bool(r); print('  %-74s %s' % (label, 'ok' if r else 'FAILED'))
src, ed, rows = trees.build2()
new = Image.open(os.path.join(trees.OUT, 'TimberRoboTrees_new.png')).convert('RGBA')
edp = Image.open(os.path.join(trees.OUT, 'Anokolisa_Swamp_Tileset.png')).convert('RGBA')
print('files')
say('edited tileset copy: 2 px grid, equal to round 1', grid_ok(edp) and edp.tobytes() == Image.open(os.path.join(R1, 'Anokolisa_Swamp_Tileset.png')).convert('RGBA').tobytes())
r1new = Image.open(os.path.join(R1, 'TimberRoboTrees_new.png')).convert('RGBA')
say('TimberRoboTrees_new.png %s: 2 px grid' % (new.size,), grid_ok(new))
say('rows 0-4 (ids 0-39) equal to round 1', new.crop((0, 0, 256, 160)).tobytes() == r1new.tobytes())
say('background copy equal to round 1', open(os.path.join(trees.OUT, 'ForestBKG_v2.png'), 'rb').read() == open(os.path.join(R1, 'ForestBKG_v2.png'), 'rb').read())
print('palette and colors per tile (incl. black; rule: 3 + backdrop; see the exceptions)')
names = trees.ANIM_COLS2 + trees.STATIC2
for n in names:
    c, r = trees.tile_pos(n); t = new.crop((c * 32, r * 32, c * 32 + 32, r * 32 + 32))
    cs = cols_of(t); bad = cs - set(NES) - ORIG
    if trees.is_anim(n):
        for k in range(1, 4):
            c2, r2 = trees.tile_pos(n, k); cs |= cols_of(new.crop((c2 * 32, r2 * 32, c2 * 32 + 32, r2 * 32 + 32)))
        bad = cs - set(NES) - ORIG
    say('%-16s %2d colors%s' % (n, len(cs), ' NOT NES %s' % sorted(bad) if bad else ''), not bad)
    br = cs & BRIGHT
    if n in ANCHORS: say('    anchor: has the climbable cord colors %s' % sorted(br), {'00A800', '0058F8'} <= br)
    else: say('    decorative: no climbable cord color, no shine', not br)
for n in ('deco_hang', 'deco_loop'):
    c, r = trees.tile_pos(n); cs = cols_of(new.crop((c * 32, r * 32, c * 32 + 32, r * 32 + 32)))
    say('%s uses only the decorative palette + copper: %s' % (n, sorted(cs)), cs <= DECO | {'E45C10'})
print('seams of the trunk variants (edges of the edited 13|14 they stand in for)')
def same_edges(a, b, sides):
    r = True
    if 't' in sides: r &= a[0] == b[0]
    if 'b' in sides: r &= a[15] == b[15]
    if 'l' in sides: r &= all(x[0] == y[0] for x, y in zip(a, b))
    if 'r' in sides: r &= all(x[15] == y[15] for x, y in zip(a, b))
    return r
for n, base, sides in [('wrap1_l', 13, 'tbl'), ('wrap1_r', 14, 'tbr'), ('wrap2_l', 13, 'tbl'), ('wrap2_r', 14, 'tbr'),
                       ('peel_vine_l', 13, 'tl'), ('peel_vine_r', 14, 'tbr'), ('plug_l', 13, 'tbl'), ('plug_r', 14, 'tbr'),
                       ('join_l_over', 13, 'tbr'), ('join_r_over', 14, 'tbl')]:
    say('%-12s vs edited tile %d (%s)' % (n, base, sides), same_edges(rows[n], ed[base], sides))
say('peel_vine_l row 15 = peel_l row 15 (the hanging bark strip of round 1)', rows['peel_vine_l'][15] == rows['peel_l'][15])
for n, base in (('join_l_over', 'join_l'), ('join_r_over', 'join_r'), ('branch_over', 'branch_mid'), ('branch_run', 'branch_mid'), ('branch_tuck', 'branch_mid')):
    a, b = rows[n], rows[base]
    say('%-12s silhouette = %s (opaque px)' % (n, base), all((x == '.') == (y == '.') or y == '.' for ra, rb in zip(a, b) for x, y in zip(ra, rb)))
print('limb-cord contract: body row 4, shadow row 5 at the shared edge; everything else at the edge = branch_mid')
def edge(n, side, flip=False):
    r = rows[n]
    if flip: r = [x[::-1] for x in r]
    return ''.join(x[0 if side == 'l' else 15] for x in r)
C = ''.join('d' if y == 4 else 'e' if y == 5 else c for y, c in enumerate(edge('branch_mid', 'l')))
for n, side, flip in [('branch_over', 'l', 0), ('branch_over', 'r', 0), ('branch_run', 'l', 0), ('branch_run', 'r', 0), ('branch_vine', 'l', 0), ('branch_vine', 'r', 0),
                      ('stub_vine_r', 'l', 0), ('branch_tuck', 'r', 0), ('branch_tuck', 'l', 1), ('branch_end_over', 'r', 0),
                      ('branch_end_over', 'l', 1), ('join_l_over', 'l', 0), ('join_r_over', 'r', 0)]:
    e = edge(n, side, flip)
    say('%-16s %s edge%s rows 3-6 %s' % (n, side, ' (flipped)' if flip else '', e[3:7]), e[4:6] == 'de' and e[3] == '#')
for n, side in [('branch_over', 'l'), ('branch_over', 'r'), ('branch_run', 'l'), ('branch_run', 'r'), ('branch_tuck', 'r'), ('branch_end_over', 'r'), ('join_l_over', 'l'), ('join_r_over', 'r')]:
    e = edge(n, side); base = edge('branch_end' if n == 'branch_end_over' else 'join_l' if n == 'join_l_over' else 'join_r' if n == 'join_r_over' else 'branch_mid', side)
    say('%-16s %s edge: bark rows unchanged outside rows 4-5' % (n, side), all(a == b for y, (a, b) in enumerate(zip(e, base)) if y not in (4, 5)))
print('vine-top seams with vine_r4 (all states, all frames)')
def vine_frames(piece):
    for st in sorted(os.listdir(os.path.join(VINE, piece))):
        im = Image.open(os.path.join(VINE, piece, st)).convert('RGBA')
        for f in range(im.width // 16): yield st, f, im.crop((f * 16, 0, f * 16 + 16, 16))
def px(n, x, y):
    ch = rows[n][y][x]; return None if ch == '.' else trees.PAL[ch]
def vp(im, x, y):
    c = im.getpixel((x, y)); return None if c[3] == 0 else c
for n in ('branch_vine', 'stub_vine_r', 'branch_cable'):
    bad = [(st, f, x) for st, f, im in vine_frames('top') for x in range(16) if vp(im, x, 0) != px(n, x, 15)]
    say('%-14s row 15 = `top` row 0, px by px (color and position)' % n, not bad)
    say('%-14s rows 12-15 are equal (the cords run straight into the seam)' % n, len({rows[n][y] for y in range(12, 16)}) == 1)
for n, piece, vx, ax in (('anchor_l', 'top_wall_l', 0, 15), ('anchor_r', 'top_wall_r', 15, 0), ('anchor_r_trunk', 'top_wall_r', 15, 0)):
    def diff(rng, only=None):
        return [(st, f, y) for st, f, im in vine_frames(piece) for y in rng if (only is None or st == only)
                and (vp(im, vx, y) or (0, 0, 0, 255)) != (px(n, ax, y) or (0, 0, 0, 255))]
    say('%-14s edge column = `%s` column %d: rows 0-10 in every frame, rows 11-12 in idle' % (n, piece, vx),
        not diff(range(11)) and not diff(range(11, 13), 'idle.png'))
    tr = sorted({(st[:-4], f) for st, f, y in diff(range(11, 13))})
    print('      note: in %d moving frames vine_r4 itself shifts its lowest cord 1 px off the wall (rows 11-12): %s' % (len(tr), tr))
print('TSX')
root = ET.parse(os.path.join(trees.OUT, 'TimberRoboTrees_new.tsx')).getroot()
img = root.find('image')
say('image size and tile count', (int(img.get('width')), int(img.get('height'))) == new.size and int(root.get('tilecount')) == (new.width // 32) * (new.height // 32))
r1root = ET.parse(os.path.join(R1, 'TimberRoboTrees_new.tsx')).getroot()
def sig(rt, lim): return [(t.get('id'), t.get('type'), [(f.get('tileid'), f.get('duration')) for f in t.iter('frame')]) for t in rt.iter('tile') if int(t.get('id')) < lim]
say('tiles 0-39 as in round 1 (ids, types, animations)', sig(root, 40) == sig(r1root, 40))
tl = {int(t.get('id')): t for t in root.iter('tile')}
good = True
for n in trees.ANIM_COLS2:
    for k in range(4):
        c, r = trees.tile_pos(n, k); t = tl[r * 8 + c]
        fr = [(int(f.get('tileid')), int(f.get('duration'))) for f in t.iter('frame')]
        good &= t.get('type') == n and fr[0][0] == r * 8 + c and sum(d for _, d in fr) == sum(a[0] for a in trees.anim_of(n)) and 4800 % sum(d for _, d in fr) == 0
for n in trees.STATIC2:
    c, r = trees.tile_pos(n); good &= tl[r * 8 + c].get('type') == n
say('round 2 tiles: types, start frames, loops divide 4800 ms', good)
fr_ok = all(os.path.exists(os.path.join(trees.OUT, 'frames', '%s_f%d.png' % (n, k))) for n in trees.ANIM_COLS + trees.ANIM_COLS2 for k in range(4)) \
    and all(os.path.exists(os.path.join(trees.OUT, 'frames', n + '.png')) for n in trees.STATIC2)
say('frames/ holds every animated step and every round 2 static tile', fr_ok)
print('ALL OK' if ok else 'FAILED')
