"""Mock scene (NOT a map edit): one robotic tree with a limb, a vine_r4 wire vine hanging from the limb's cable
tile, a second vine plugged in at the hatch, and a stump. Shows the new tiles together with the vine art.
python3 scene.py <out.png> [t ms] [scale]"""
import sys, os
from PIL import Image
import trees, render_room as R
VINE = os.path.join(trees.OUT, '..', 'vine_r4', '1x')
def vine(piece):
    im = Image.open(os.path.join(VINE, piece, 'idle.png')).convert('RGBA').crop((0, 0, 16, 16))
    return im.resize((32, 32), Image.NEAREST)
def scene(t=0):
    src = Image.open(os.path.join(trees.OUT, 'Anokolisa_Swamp_Tileset.png')).convert('RGBA')
    new = Image.open(os.path.join(trees.OUT, 'TimberRoboTrees_new.png')).convert('RGBA')
    def old(i): return src.crop(((i % 5) * 32, (i // 5) * 32, (i % 5) * 32 + 32, (i // 5) * 32 + 32))
    def nw(name, ph=0): return R.new_tile(new, name, t, ph)
    W, H = 15, 10
    bgim, _ = trees.edited_bkg(); bgim = bgim.resize((bgim.width * 2, bgim.height * 2), Image.NEAREST)
    im = Image.new('RGBA', (W * 32, H * 32), (0, 0, 0, 255))
    im.alpha_composite(bgim.crop((240, 448 - H * 32 - 64, 240 + W * 32, 448 - 64)))
    def put(tile, tx, ty, flip=False):
        if flip: tile = tile.transpose(Image.FLIP_LEFT_RIGHT)
        im.alpha_composite(tile, (tx * 32, ty * 32))
    for tx in range(W): put(old(5 + tx % 3), tx, 9)
    # tree at x 7-8, rows 0..8
    col = [(old(8), old(9)), ('join_l', old(14)), ('small_l', 'conduit_r'), (old(13), old(14)), ('hatch_l', 'hatch_r'),
           (old(13), 'small_r'), ('peel_l', 'peel_r'), (old(13), 'join_r'), (old(18), old(19))]
    for ty, (l, r) in enumerate(col):
        put(nw(l) if isinstance(l, str) else l, 7, ty); put(nw(r, 2) if isinstance(r, str) else r, 8, ty)
    # limb to the left at row 1: end, cable, mid, mid -> join
    put(nw('branch_end'), 3, 1); put(nw('branch_cable'), 4, 1); put(nw('branch_mid'), 5, 1); put(nw('branch_mid'), 6, 1)
    for k, p in enumerate(['top', 'm1', 'm3', 'm2', 'bot']): put(vine(p), 4, 2 + k)
    # limb to the right at row 7 (short), sawn end flipped; a second cable limb high on the right
    put(nw('branch_mid'), 9, 7); put(nw('branch_end'), 10, 7, True)
    # stump at x 11-12
    put(nw('stump_l', 1), 12, 8); put(nw('stump_r', 1), 13, 8)
    # a second tree trunk at x 0-1 (plain edited tiles, to judge the repeat)
    for ty in range(0, 8): put(old(13), 0, ty); put(old(14), 1, ty)
    put(nw('peel_l', 3), 0, 3); put(nw('peel_r', 3), 1, 3); put(old(18), 0, 8); put(old(19), 1, 8)
    return im
if __name__ == '__main__':
    t = int(sys.argv[2]) if len(sys.argv) > 2 else 0
    s = int(sys.argv[3]) if len(sys.argv) > 3 else 2
    im = scene(t); im.resize((im.width * s, im.height * s), Image.NEAREST).convert('RGB').save(sys.argv[1])
