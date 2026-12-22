"""Critique view of the tops and the plug in context. usage: tops.py <pass-name>
Row 1 (8x): top under the drawn branch with the top_grip overlay / without it / top_wall_l on the mud wall and on
the trunk / top_wall_r on the trunk; each with m1 below. Then bot under m4: idle 0, idle 2, brushed_r 1, spark 1, 2.
Row 2: the same at 2x and 1x."""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image
import vine as V, ctx
def scene(kind, f=0):
    im = Image.new('RGBA', (48, 56), (0, 0, 0, 255))
    wall, trunk = ctx.ctx_tiles()
    fr = lambda n, s='idle', i=f: V.frames(n, s)[i]
    if kind in ('grip', 'nogrip'):
        im.alpha_composite(ctx.branch(48, end_r=False), (0, 0))
        if kind == 'grip': im.alpha_composite(fr('top_grip'), (16, 0))
        im.alpha_composite(fr('top'), (16, 16)); im.alpha_composite(fr('m1'), (16, 32))
    elif kind == 'wl_mud':
        im.alpha_composite(wall.crop((16, 32, 32, 88)), (0, 0)); im.alpha_composite(fr('top_wall_l'), (16, 8)); im.alpha_composite(fr('m1'), (16, 24))
    elif kind == 'wl_trunk':
        im.alpha_composite(trunk.crop((4, 0, 20, 56)), (0, 0)); im.alpha_composite(fr('top_wall_l'), (16, 8)); im.alpha_composite(fr('m1'), (16, 24))
    elif kind == 'wr_trunk':
        im.alpha_composite(trunk.crop((4, 0, 20, 56)), (32, 0)); im.alpha_composite(fr('top_wall_r'), (16, 8)); im.alpha_composite(fr('m1'), (16, 24))
    elif kind == 'wr_mud':
        im.alpha_composite(wall.crop((16, 32, 32, 88)), (32, 0)); im.alpha_composite(fr('top_wall_r'), (16, 8)); im.alpha_composite(fr('m1'), (16, 24))
    else:
        s, i = kind
        im = im.crop((0, 0, 24, 56))
        im.alpha_composite(fr('m4', 'idle', 0), (4, 8)); im.alpha_composite(fr('bot', s, i), (4, 24))
    return im
def build(name):
    kinds = ['grip', 'nogrip', 'wl_mud', 'wl_trunk', 'wr_trunk', 'wr_mud', ('idle', 0), ('idle', 2), ('brushed_r', 1), ('brushed_l', 1), ('spark', 1), ('spark', 2)]
    ims = [scene(k) for k in kinds] + [scene('grip', 2), scene('wl_mud', 2)]
    w = sum(i.width + 2 for i in ims)
    row = Image.new('RGBA', (w, 56), (40, 40, 56, 255)); x = 0
    for i in ims: row.paste(i, (x, 0)); x += i.width + 2
    S = 5
    out = Image.new('RGBA', (w * S, 56 * S + 56 * 2 + 12), (20, 20, 28, 255))
    out.paste(row.resize((w * S, 56 * S), Image.NEAREST), (0, 0))
    out.paste(row.resize((w * 2, 112), Image.NEAREST), (0, 56 * S + 6)); out.paste(row, (w * 2 + 10, 56 * S + 6))
    os.makedirs(os.path.join(V.OUT, 'passes'), exist_ok=True)
    out.save(os.path.join(V.OUT, 'passes', name + '_tops.png'))
    big = row.resize((w * 10, 560), Image.NEAREST)          # close-ups for reading single px
    big.crop((0, 0, 150 * 10, 400)).save(os.path.join(V.OUT, 'passes', name + '_tops_a.png'))
    big.crop((150 * 10, 0, 300 * 10, 400)).save(os.path.join(V.OUT, 'passes', name + '_tops_b.png'))
if __name__ == '__main__': build(sys.argv[1])
