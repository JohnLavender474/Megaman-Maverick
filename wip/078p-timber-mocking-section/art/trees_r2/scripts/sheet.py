"""The round 2 sheet at 4x of the tile files (1 NES px = 8 px): round 1 tiles beside their round 2 variants, the
anchors joined to vine_r4's tops, decorative vs climbable on the dark forest at 1x / 2x / 4x of game scale, the
light steps of `plug`, and the mock scene with round 1 tiles vs round 2 tiles. python3 sheet.py"""
import os
from PIL import Image, ImageDraw
import trees, scene
S = 4
src, ed, rows = trees.build2()
L0 = trees.light_map({'1': 0, '2': 0, '3': 1, 'r': 0, '4': 0})
BG = (0, 0, 0, 255); CHK = (28, 52, 36, 255); WH = (255, 255, 255, 255)
def T(n, lm=None): return trees.to_img(rows[n] if isinstance(n, str) else n, lm or L0)
def flip(im): return im.transpose(Image.FLIP_LEFT_RIGHT)
def comp(w, h, items, bg=BG):
    im = Image.new('RGBA', (w * 32, h * 32), bg)
    for t, x, y in items: im.alpha_composite(t, (x * 32, y * 32))
    return im
V = scene.vine
E13, E14 = T(ed[13]), T(ed[14])
o = Image.new('RGBA', (2140, 2800), (24, 24, 32, 255)); d = ImageDraw.Draw(o)
def put(im, x, y, label, s=S):
    o.alpha_composite(im.resize((im.width * s, im.height * s), Image.NEAREST), (x, y + 14)); d.text((x, y), label, fill=WH)
    return x + im.width * s + 20
y = 8
d.text((10, y), 'Robotic trees r2: overgrowth. Each group: the round 1 tile(s), then the round 2 variant(s) that can stand in for it. 4x. Round 1 tiles are all kept.', fill=WH); y += 22
x = 10
x = put(comp(2, 1, [(E13, 0, 0), (E14, 1, 0)]), x, y, 'r1: edited 13|14')
x = put(comp(2, 1, [(T('wrap1_l'), 0, 0), (T('wrap1_r'), 1, 0)]), x, y, 'r2: wrap1_l|wrap1_r')
x = put(comp(2, 1, [(T('wrap2_l'), 0, 0), (T('wrap2_r'), 1, 0)]), x, y, 'r2: wrap2_l|wrap2_r')
x = put(comp(2, 1, [(T('peel_l'), 0, 0), (T('peel_r'), 1, 0)]), x + 30, y, 'r1: peel')
x = put(comp(2, 1, [(T('peel_vine_l'), 0, 0), (T('peel_vine_r'), 1, 0)]), x, y, 'r2: peel_vine (same lights)')
x = put(comp(2, 1, [(T('hatch_l'), 0, 0), (T('hatch_r'), 1, 0)]), x + 30, y, 'r1: hatch')
x = put(comp(2, 1, [(T('plug_l'), 0, 0), (T('plug_r'), 1, 0)]), x, y, 'r2: plug (cord in the socket)')
y += 160; x = 10
x = put(comp(1, 1, [(T('join_l'), 0, 0)]), x, y, 'r1: join_l')
x = put(comp(1, 1, [(T('join_l_over'), 0, 0)]), x, y, 'r2: join_l_over')
x = put(comp(1, 1, [(T('join_r'), 0, 0)]), x + 20, y, 'r1: join_r')
x = put(comp(1, 1, [(T('join_r_over'), 0, 0)]), x, y, 'r2: join_r_over')
x = put(comp(1, 1, [(T('branch_mid'), 0, 0)], CHK), x + 20, y, 'r1: branch_mid')
x = put(comp(3, 1, [(T('branch_over'), 0, 0), (T('branch_run'), 1, 0), (T('branch_tuck'), 2, 0)], CHK), x, y, 'r2: branch_over, branch_run, branch_tuck')
x = put(comp(1, 1, [(T('branch_end'), 0, 0)], CHK), x + 20, y, 'r1: branch_end')
x = put(comp(1, 1, [(T('branch_end_over'), 0, 0)], CHK), x, y, 'r2: branch_end_over')
x = put(comp(1, 1, [(T('branch_cable'), 0, 0)], CHK), x + 20, y, 'r1: branch_cable')
x = put(comp(2, 1, [(T('branch_vine'), 0, 0), (T('stub_vine_r'), 1, 0)], CHK), x, y, 'r2: branch_vine, stub_vine_r')
y += 160; x = 10
x = put(comp(5, 1, [(T(n), i, 0) for i, n in enumerate(['deco_hang', 'deco_loop', 'anchor_l', 'anchor_r', 'anchor_r_trunk'])], CHK), x, y,
        'r2, new (transparent): deco_hang, deco_loop (decorative strands), anchor_l, anchor_r, anchor_r_trunk (wall overlays)')
x = put(comp(8, 1, [(T('plug_l', trees.light_map(st)), 2 * k, 0) for k, (ms, st) in enumerate(trees.ANIMS['plug'])] +
             [(T('plug_r', trees.light_map(st)), 2 * k + 1, 0) for k, (ms, st) in enumerate(trees.ANIMS['plug'])]), x + 30, y,
        'plug light steps: %s ms (red = the hatch light, cyan = link light on the plug)' % ', '.join(str(a[0]) for a in trees.ANIMS['plug']))
y += 170
d.text((10, y), 'The vine top grows out of the tree: anchors joined to vine_r4 (its art is unchanged). 4x.', fill=WH); y += 18
x = 10
x = put(comp(4, 3, [(T('branch_end'), 0, 0), (T('branch_cable'), 1, 0), (T('branch_mid'), 2, 0), (T('join_l'), 3, 0),
                    (V('top'), 1, 1), (V('m1'), 1, 2), (E13, 3, 1), (E13, 3, 2)]), x, y, 'round 1: branch_cable + top')
x = put(comp(4, 3, [(T('branch_end_over'), 0, 0), (T('branch_vine'), 1, 0), (T('branch_over'), 2, 0), (T('join_l_over'), 3, 0),
                    (V('top'), 1, 1), (V('m1'), 1, 2), (T('deco_hang'), 2, 1), (E13, 3, 1), (E13, 3, 2)]), x, y, 'round 2: branch_vine + top (limb cords run into the split)')
x = put(comp(3, 3, [(E13, 0, 0), (T('join_r_over'), 1, 0), (T('stub_vine_r'), 2, 0), (E13, 0, 1), (E14, 1, 1), (V('top'), 2, 1),
                    (E13, 0, 2), (E14, 1, 2), (V('m4'), 2, 2)]), x, y, 'stub_vine_r + top')
y += 3 * 128 + 30; x = 10
x = put(comp(3, 3, [(E13, 0, 0), (E14, 1, 0), (T('anchor_l'), 1, 0), (V('top_wall_l'), 2, 0), (E13, 0, 1), (E14, 1, 1), (V('m1'), 2, 1),
                    (T('wrap1_l'), 0, 2), (T('wrap1_r'), 1, 2), (V('m3'), 2, 2)]), x, y, 'anchor_l on a trunk + top_wall_l')
x = put(comp(3, 3, [(V('top_wall_r'), 0, 0), (E13, 1, 0), (T('anchor_r_trunk'), 1, 0), (E14, 2, 0), (V('m1'), 0, 1), (E13, 1, 1), (E14, 2, 1),
                    (V('m3'), 0, 2), (T('wrap2_l'), 1, 2), (T('wrap2_r'), 2, 2)]), x, y, 'top_wall_r + anchor_r_trunk')
# decorative vs climbable on the dark forest
bgim, _ = trees.edited_bkg(); bgim = bgim.resize((bgim.width * 2, bgim.height * 2), Image.NEAREST)
def strip_cmp():
    im = Image.new('RGBA', (8 * 32, 4 * 32), BG); im.alpha_composite(bgim.crop((300, 150, 300 + 256, 150 + 128)))
    for t, tx, ty in [(T('branch_end_over'), 0, 0), (T('branch_vine'), 1, 0), (T('branch_run'), 2, 0), (T('branch_over'), 3, 0), (T('branch_run'), 4, 0),
                      (T('branch_tuck'), 5, 0), (T('branch_mid'), 6, 0), (flip(T('branch_end')), 7, 0),
                      (V('top'), 1, 1), (V('m1'), 1, 2), (V('m3'), 1, 3), (T('deco_hang'), 3, 1), (T('deco_loop'), 4, 1), (flip(T('deco_hang')), 6, 1)]:
        im.alpha_composite(t, (tx * 32, ty * 32))
    return im
sc = strip_cmp()
d.text((x + 10, y), 'Climbable (left: bright, shine px, twisted pair, full leaves, plug) vs decorative (dark, no shine, thin strands,', fill=WH)
d.text((x + 10, y + 12), 'sliver leaves, frayed ends) on the dark forest: game scale 1x, 2x, 4x.', fill=WH)
o.alpha_composite(sc, (x + 10, y + 30)); o.alpha_composite(sc.resize((512, 256), Image.NEAREST), (x + 10 + 266, y + 30))
o.alpha_composite(sc.resize((1024, 512), Image.NEAREST), (x + 10, y + 30 + 266))
y += max(3 * 128 + 30, 30 + 266 + 512 + 16)
d.text((10, y), 'Mock scene (not a map edit), game scale: round 1 tiles (left), round 2 tiles (middle), a part of round 2 at 2x (right).', fill=WH)
a, b = scene.scene(0, plain=True), scene.scene(0)
o.alpha_composite(a, (10, y + 16)); o.alpha_composite(b, (10 + 480 + 16, y + 16))
o.alpha_composite(b.crop((64, 0, 64 + 224, 320)).resize((448, 640), Image.NEAREST), (10 + 960 + 40, y + 16))
y += 16 + 640 + 10
o = o.crop((0, 0, 2140, y))
o.convert('RGB').save(os.path.join(trees.OUT, 'trees_r1_vs_r2_4x.png')); print(o.size)
