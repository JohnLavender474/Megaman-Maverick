"""Mock scene (NOT a map edit), round 2: an overgrown robotic tree. A vine_r4 wire vine (climbable) hangs from
the overgrown limb at `branch_vine`, a second from the 1-tile stub `stub_vine_r`, a third from a trunk's side with
`top_wall_l` + `anchor_l`; decorative strands (`deco_hang`, `deco_loop`, wraps, tucks) sit around them.
scene(t) -> image at game scale (32 px per tile). python3 scene.py <out.png> [t ms] [scale]"""
import sys, os
from PIL import Image
import trees
VINE = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'vine_r4', '1x')
W, H = 15, 10
_c = {}
def vine(piece, state='idle', f=0):
    k = (piece, state, f)
    if k not in _c:
        im = Image.open(os.path.join(VINE, piece, state + '.png')).convert('RGBA').crop((f * 16, 0, f * 16 + 16, 16))
        _c[k] = im.resize((32, 32), Image.NEAREST)
    return _c[k]
def new_tile(new, name, t, phase=0):
    """the frame of a new tile at time t (ms); phase = the start step (the TSX gives it to the tile in row `phase`)."""
    if not trees.is_anim(name):
        c, r = trees.tile_pos(name); return new.crop((c * 32, r * 32, c * 32 + 32, r * 32 + 32))
    an = trees.anim_of(name)
    total = sum(a[0] for a in an); t %= total
    for s in [(phase + j) % 4 for j in range(4)]:
        if t < an[s][0]: break
        t -= an[s][0]
    c, r = trees.tile_pos(name, s)
    return new.crop((c * 32, r * 32, c * 32 + 32, r * 32 + 32))
# the three climbable vines: (tile x, tile y of the top piece, pieces)
VINES = [(4, 2, ['top', 'm1', 'm3', 'm2', 'm5', 'm4', 'bot']),
         (10, 6, ['top', 'm4', 'bot']),
         (2, 5, ['top_wall_l', 'm2', 'm1', 'bot'])]
def backdrop(t=0, plain=False):
    """everything but the climbable vines. plain=True: the round 1 tiles only (for the before/after)."""
    src = Image.open(os.path.join(trees.OUT, 'Anokolisa_Swamp_Tileset.png')).convert('RGBA')
    new = Image.open(os.path.join(trees.OUT, 'TimberRoboTrees_new.png')).convert('RGBA')
    def old(i): return src.crop(((i % 5) * 32, (i // 5) * 32, (i % 5) * 32 + 32, (i // 5) * 32 + 32))
    def nw(name, ph=0): return new_tile(new, name, t, ph)
    bgim, _ = trees.edited_bkg(); bgim = bgim.resize((bgim.width * 2, bgim.height * 2), Image.NEAREST)
    im = Image.new('RGBA', (W * 32, H * 32), (0, 0, 0, 255))
    im.alpha_composite(bgim.crop((240, 448 - H * 32 - 64, 240 + W * 32, 448 - 64)))
    def put(tile, tx, ty, flip=False):
        if isinstance(tile, str): tile = nw(tile, (tx + ty) % 4)
        if flip: tile = tile.transpose(Image.FLIP_LEFT_RIGHT)
        im.alpha_composite(tile, (tx * 32, ty * 32))
    for tx in range(W): put(old(5 + tx % 3), tx, 9)
    A, B = old(13), old(14)
    if plain:
        col = [(old(8), old(9)), ('join_l', B), ('small_l', 'conduit_r'), (A, B), ('hatch_l', 'hatch_r'), (A, 'small_r'),
               ('peel_l', 'peel_r'), (A, B), (old(18), old(19))]
    else:
        col = [(old(8), old(9)), ('join_l_over', B), ('small_l', 'conduit_r'), ('wrap1_l', 'wrap1_r'), ('plug_l', 'plug_r'),
               (A, 'join_r_over'), ('peel_vine_l', 'peel_vine_r'), (A, B), (old(18), old(19))]
    for ty, (l, r) in enumerate(col): put(l, 7, ty); put(r, 8, ty)
    if plain:
        put('branch_end', 3, 1); put('branch_cable', 4, 1); put('branch_mid', 5, 1); put('branch_mid', 6, 1)
        put('branch_mid', 9, 5); put('branch_cable', 10, 5); put('branch_end', 11, 5, True)
    else:
        # limb to the left at row 1: end, anchor, overgrown, overgrown -> join; decorative strands under it
        put('branch_end_over', 3, 1); put('branch_vine', 4, 1); put('branch_run', 5, 1); put('branch_over', 6, 1)
        put('deco_hang', 6, 2)
        # short limb to the right at row 5: join_r_over | tuck (flipped: the cord ends) ... here the 1-tile stub
        put('branch_over', 9, 5); put('stub_vine_r', 10, 5)
        put('deco_loop', 9, 6)
    # stump at x 12-13
    put('stump_l', 12, 8); put('stump_r', 13, 8)
    # a second trunk at x 0-1: its right side is the "wall" of the third vine
    for ty in range(0, 8): put(A, 0, ty); put(B, 1, ty)
    put(old(18), 0, 8); put(old(19), 1, 8)
    if plain:
        put('peel_l', 0, 3); put('peel_r', 1, 3)
    else:
        put('wrap2_l', 0, 2); put('wrap2_r', 1, 2); put('anchor_l', 1, 5); put('wrap1_l', 0, 7); put('wrap1_r', 1, 7)
    return im
def scene(t=0, plain=False):
    im = backdrop(t, plain)
    for vx, vy, names in VINES:
        if plain and names[0] != 'top': continue
        for k, p in enumerate(names): im.alpha_composite(vine(p), (vx * 32, (vy + k) * 32))
    return im
if __name__ == '__main__':
    t = int(sys.argv[2]) if len(sys.argv) > 2 else 0
    s = int(sys.argv[3]) if len(sys.argv) > 3 else 2
    im = scene(t, '--plain' in sys.argv); im.resize((im.width * s, im.height * s), Image.NEAREST).convert('RGB').save(sys.argv[1])
