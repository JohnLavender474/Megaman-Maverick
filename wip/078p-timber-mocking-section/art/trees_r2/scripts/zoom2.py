"""Critique view of the round 2 tiles at 6x on black, the forest green and the room's dark backdrop.
python3 zoom2.py <out.png> [scale]"""
import sys, os
from PIL import Image
import trees
src, ed, rows = trees.build2()
S = int(sys.argv[2]) if len(sys.argv) > 2 else 6
L0 = trees.light_map({'1': 0, '2': 0, '3': 0, 'r': 0, '4': 0})
VINE = os.path.join(trees.OUT, '..', 'vine_r4', '1x')
def vine(p):
    return Image.open(os.path.join(VINE, p, 'idle.png')).convert('RGBA').crop((0, 0, 16, 16)).resize((32, 32), Image.NEAREST)
def T(n): return trees.to_img(rows[n] if isinstance(n, str) else n, L0)
def comp(w, h, items, bg=(0, 0, 0, 255)):
    im = Image.new('RGBA', (w * 32, h * 32), bg)
    for t, x, y in items: im.alpha_composite(t, (x * 32, y * 32))
    return im
E13, E14 = T(ed[13]), T(ed[14])
items = [
    comp(2, 2, [(T('wrap1_l'), 0, 0), (T('wrap1_r'), 1, 0), (E13, 0, 1), (E14, 1, 1)]),
    comp(2, 2, [(T('wrap2_l'), 0, 0), (T('wrap2_r'), 1, 0), (E13, 0, 1), (E14, 1, 1)]),
    comp(2, 2, [(T('peel_vine_l'), 0, 0), (T('peel_vine_r'), 1, 0), (E13, 0, 1), (E14, 1, 1)]),
    comp(2, 2, [(T('plug_l'), 0, 0), (T('plug_r'), 1, 0), (E13, 0, 1), (E14, 1, 1)]),
    comp(5, 2, [(T('branch_end_over'), 0, 0), (T('branch_vine'), 1, 0), (T('branch_over'), 2, 0), (T('join_l_over'), 3, 0), (E14, 4, 0),
                (vine('top'), 1, 1), (T('deco_hang'), 2, 1), (E13, 3, 1), (E14, 4, 1)]),
    comp(5, 2, [(E13, 0, 0), (T('join_r_over'), 1, 0), (T('branch_tuck').transpose(Image.FLIP_LEFT_RIGHT), 2, 0), (T('branch_vine'), 3, 0), (T('branch_end').transpose(Image.FLIP_LEFT_RIGHT), 4, 0),
                (E13, 0, 1), (E14, 1, 1), (T('deco_loop'), 2, 1), (vine('top'), 3, 1)]),
    comp(4, 2, [(E13, 0, 0), (E14, 1, 0), (T('anchor_l'), 1, 0), (vine('top_wall_l'), 2, 0), (E13, 0, 1), (E14, 1, 1), (vine('m1'), 2, 1)]),
    comp(4, 2, [(vine('top_wall_r'), 1, 0), (E13, 2, 0), (T('anchor_r_trunk'), 2, 0), (E14, 3, 0), (vine('m1'), 1, 1), (E13, 2, 1), (E14, 3, 1)]),
    comp(3, 2, [(E13, 0, 0), (T('join_r'), 1, 0), (T('stub_vine_r'), 2, 0), (E13, 0, 1), (E14, 1, 1), (vine('top'), 2, 1)]),
]
W = 4; cw = 5 * 32 + 6; chh = 2 * 32 + 6
o = Image.new('RGBA', (W * cw * S, ((len(items) + W - 1) // W) * chh * S), (70, 0, 70, 255))
for i, im in enumerate(items):
    o.alpha_composite(im.resize((im.width * S, im.height * S), Image.NEAREST), ((i % W) * cw * S, (i // W) * chh * S))
o.convert('RGB').save(sys.argv[1]); print(o.size)
