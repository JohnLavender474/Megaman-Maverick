"""The four mockup screens of theme_bridge (256x224 NES px, saved at 2x and 4x): the stage's own tiles (Ansimuz's
forest background and pipe-forest tiles, Anokolisa's ground / trunks / canopy, Tileset1 planks) + the expansion.
python3 screens.py [tag]
Every screen takes `frame` so gifs.py can animate lights, belt, saw and water."""
import sys
from kit import *

MM = 'Megaman_v3'
SPR = [True]          # check.py turns the reused sprites / kept drafts off to test the new art alone


def spr(im, s_, x, y):
    if SPR[0]: put(im, s_, x, y)


def mm(name, i=0):
    im = game('%s/%s.png' % (MM, name)); cols = im.width // 48
    return im.crop(((i % cols) * 48, (i // cols) * 48, (i % cols) * 48 + 48, (i // cols) * 48 + 48))


def T(im, tile, c, r, dx=0, dy=0): put(im, tile, c * 16 + dx, r * 16 + dy)


def backdrop(shift=0):
    """Ansimuz's forest background, as the game draws it behind the stage."""
    im = new(W, H, 'k'); b = bkg()
    for x in range(-shift % b.width - b.width, W, b.width): put(im, b, x, 0)
    return im


def canopy(im, tx, rows=5, room='room1'):
    """The live canopy (Anokolisa mask + leaf tiles) of a room, drawn over the scene."""
    put(im, live(room, tx, 0, 16, rows, background=False), 0, 0)


def trunk(im, c, r0, r1, base=True, top=False):
    """Anokolisa trunk, columns c and c+1, rows r0..r1 (the base pair on r1 if base, the fading top pair on r0 if top)."""
    for r in range(r0, r1 + 1):
        a, b = (18, 19) if (base and r == r1) else (8, 9) if (top and r == r0) else (13, 14)
        T(im, sw(a), c, r); T(im, sw(b), c + 1, r)


def ground(im, c0, c1, r, seed=0, left=False, right=False):
    """Anokolisa ground: grass cap on row r, soil below, as the live rooms build it."""
    rr = rng(seed)
    for c in range(c0, c1 + 1):
        T(im, sw(5 if (left and c == c0) else 7 if (right and c == c1) else 6), c, r)
        for j in range(r + 1, 14):
            T(im, sw(69), c, j)
            T(im, sw(10 if (left and c == c0) else 12 if (right and c == c1) else rr.choice((15, 20, 25, 11, 20, 25))), c, j)


MUDMAP = {'503000': 'k', 'AC7C00': 'd', 'F8D878': 'm'}


def mud(im, c0, c1, r, rows, frame=0, left=True, right=True):
    """bayou_r1 mud, recolored to the stage's browns (d / m / n)."""
    D = 'bayou_r1/1x/Environs1/Mud/'
    for j in range(rows):
        for c in range(c0, c1 + 1):
            side = '_left' if (left and c == c0) else '_right' if (right and c == c1) else ''
            if j == 0: src = draft(D + 'surface%s.png' % side, (frame % 4 * 16, 0, frame % 4 * 16 + 16, 16))
            else: src = draft(D + 'under%s%s.png' % ('_deep' if (j == rows - 1 and rows > 2) else '', side))
            rect(im, c * 16, (r + j) * 16, 16, 16, 'k'); T(im, recolor(src, MUDMAP), c, r + j)


def lily(i=0): return recolor(draft('bayou_r1/1x/Specials1/LilyPad/still.png', (i * 32, 0, i * 32 + 32, 16)),
                              {'00A800': 'o', 'F8D878': 'Y'})


def hung_pod(im, x, y, on, bird=True, top=0):
    """A nest pod hanging on a length of his pipe (from the canopy, a deck or the flume)."""
    for yy in range(y + 3 - 16, top - 16, -16): put(im, pipe('v').crop((0, max(0, top - yy), 16, 16)), x + 8, max(yy, top))
    put(im, pod(on, bird_asleep() if bird else None), x, y)


def compare(name, flat, room, tx, tag):
    """Side by side at the same scale: a live room window (left) and the mockup (right)."""
    a = live(room, tx); c = Image.new('RGB', (W * 4 + 12, H * 2 + 8), (40, 40, 56))
    c.paste(up(a, 2).convert('RGB'), (4, 4)); c.paste(up(flat, 2).convert('RGB'), (W * 2 + 8, 4))
    c.save(os.path.join(OUT, 'passes', '%s_cmp_%s.png' % (tag, name)))


def pier_col(im, c, r0, r1, cap=True, boot='b', strap=None):
    for r in range(r0, r1 + 1):
        k = 'c' if (cap and r == r0) else boot if (boot and r == r1) else 's' if r == strap else 'm'
        T(im, pier(k), c, r)


def deck_row(im, c0, c1, r, piers=(), ends=(True, True), lit=None, frame=0):
    for c in range(c0, c1 + 1):
        k = 'l' if (ends[0] and c == c0) else 'r' if (ends[1] and c == c1) else 'p' if c in piers else 'm'
        T(im, deck(k, lit if k == 'm' else None, frame), c, r)


def frame_base(im, c0, c1, r0, r1, coils=(), posts=True):
    """Ansimuz's own platform body: frame posts, rock inlay, coil columns (all his tiles, unchanged)."""
    for r in range(r0, r1 + 1):
        for c in range(c0, c1 + 1):
            rect(im, c * 16, r * 16, 16, 16, 'k')
            if posts and c == c0: T(im, pf(POST_L), c, r)
            elif posts and c == c1: T(im, pf(POST_R), c, r)
            elif c in coils: T(im, pf(7), c, r)
            else: T(im, pf(ROCK), c, r)


# =============================================================== 1: the bayou edge (live room1, first tech)
def edge(frame=0):
    on = frame % 2 == 0
    im = live('room1', 2)                                    # ground to col 12, trunk on cols 8-9, the pit on the right
    # the first collar on the live trunk, and a nest pod on a pipe arm
    put(im, collar_port(on, left=True, phase=frame), 8 * 16, 6 * 16)
    T(im, pipe('h'), 7, 6)
    T(im, flip(pipe('f')), 6, 6, dx=-2)
    put(im, pod(on, bird_asleep() if SPR[0] else None), 4 * 16, 5 * 16 + 8)
    # the first log deck on a stilt, over the pit
    pier_col(im, 14, 12, 13, boot=None)
    deck_row(im, 13, 15, 11, piers=(14,), ends=(True, False))
    m = mm('run', 1); spr(im, m, 24, on_ground(m, 176))
    return im


# =============================================================== 2: the mud and the stilts
def stilts(frame=0):
    on = frame % 2 == 0
    im = backdrop(40)
    mud(im, 4, 15, 11, 3, frame, right=False)
    ground(im, 0, 3, 10, seed=3, right=True)
    # tree A on the bank: collar + access panel
    trunk(im, 0, 2, 9, top=True)
    put(im, collar(on, frame), 0, 4 * 16)
    put(im, panel(frame), 8, 6 * 16 - 4)
    # tree B stands in the mud
    trunk(im, 12, 2, 10, top=True)
    put(im, collar_port(on, left=True, phase=frame), 12 * 16, 3 * 16)
    # his pipe leaves the collar, turns down and becomes the vine
    T(im, pipe('h'), 11, 3); T(im, pipe('h'), 10, 3); T(im, pipe('e'), 9, 3)
    spr(im, vine(4), 9 * 16 + 1, 4 * 16)
    canopy(im, 0, 3)
    # low stilt walkway from the bank
    for c in (5, 8): pier_col(im, c, 9, 10, boot='b')
    deck_row(im, 4, 9, 8, piers=(5, 8), lit=on, frame=frame)
    # mud life
    spr(im, lily(0), 100, 176 + 2 - 16); spr(im, lily(1), 216, 176 + 2 - 16)
    hop = flip(draft('bayou_r1/1x/Enemies1/CanonHopper/skate.png', (0, 0, 32, 32))); spr(im, hop, 222, 176 - 32 + 2)
    m = mm('stand', 0); spr(im, m, 96, on_ground(m, 128))
    g = flip(draft('gator_r5/strips/1x/sleep.png', (0, 0, 48, 32))); spr(im, g, 14, 160 - 32)
    spr(im, draft('gator_r5/strips/1x/overhead_zzz.png', (0, 16, 16, 32)), 52, 160 - 42)
    return im


# =============================================================== 3: the village
def village(frame=0):
    on = frame % 2 == 0
    im = live('room13', 3)                                   # ground on row 10, trunk on cols 4-5
    # the right half of the floor is Ansimuz's own platform, with the log deck as its top
    frame_base(im, 9, 15, 11, 13, coils=(12,))
    deck_row(im, 9, 15, 10, ends=(True, False), lit=on, frame=frame)
    T(im, sw(7), 8, 10); [T(im, sw(69), 8, r) or T(im, sw(12), 8, r) for r in (11, 12, 13)]
    # flume across the room on stilts (behind the trunk)
    for c in range(0, 16): T(im, flume('m', frame), c, 6)
    put(im, log(30).crop((0, 0, 30, 6)), (150 + frame * 2) % 256, 93)
    pier_col(im, 1, 7, 9, boot='b'); T(im, boot_ground(), 1, 10)
    pier_col(im, 11, 7, 9, boot='b')
    # the live trunk again, in front of the flume, with a collar and the panel
    trunk(im, 4, 5, 9)
    put(im, collar_port(on, phase=frame), 4 * 16, 3 * 16)
    put(im, panel(frame), 4 * 16 + 8, 7 * 16 - 2)
    # nest pod on a pipe arm from the collar
    T(im, pipe('h'), 6, 3); T(im, pipe('f'), 7, 3)
    put(im, pod(on, bird_asleep() if SPR[0] else None), 8 * 16 - 2, 2 * 16 + 8)
    # the Mother's station: a deck on a stilt, her great nest on it
    pier_col(im, 13, 5, 5, boot=None)
    deck_row(im, 11, 15, 4, piers=(13,), ends=(True, False))
    spr(im, draft('mother_r2/1x/great_nest.png'), 12 * 16, 64 - 24 + 2)
    mo = draft('mother_r2/1x/mother_perch_idle.png', (0, 0, 64, 64)); spr(im, mo, 12 * 16, on_ground(mo, 64 - 12))
    spr(im, draft('mother_r2/1x/great_nest_lip.png'), 12 * 16, 64 - 8 + 2)
    # a control block on the deck: his small block + a screen and a gauge
    T(im, screen(1, frame), 14, 9); T(im, gauge(frame), 15, 9); T(im, a_block_small(), 14, 8); T(im, screen(0, frame), 15, 8)
    joe = game('Enemies1/LumberJoe/throw.png', (0, 0, 40, 40)); spr(im, joe, 118, on_ground(joe, 160))
    m = mm('stand', 0); spr(im, m, 30, on_ground(m, 160))
    return im


# =============================================================== 4: the sawmill and the felling yard at sunset
def sky(im):
    """Sunset in Ansimuz's own reds and yellows, flat bands; the land is black, as his backdrop."""
    for y0, y1, c in ((0, 30, 'r'), (30, 56, 'R'), (56, 74, 'p'), (74, 84, 'Y'), (84, 90, 'w')):
        rect(im, 0, y0, W, y1 - y0, c)
    for y, c, xs in ((27, 'R', ((10, 60), (140, 70))), (24, 'R', ((30, 28), (170, 30))), (53, 'p', ((60, 80), (190, 50))),
                     (50, 'p', ((90, 30),)), (71, 'Y', ((0, 50), (120, 90))), (81, 'w', ((40, 60), (200, 40)))):
        for x, w_ in xs: hl(im, x, y, w_, c); hl(im, x + 4, y + 1, max(2, w_ - 8), c)
    r = rng(5)                                               # far treeline: black crowns, as his canopy silhouettes
    for x in range(-8, W, 14):
        hh = 62 + r.randrange(22)
        rect(im, x, hh + 4, 18, H, 'k'); rect(im, x + 2, hh + 2, 14, 2, 'k'); rect(im, x + 5, hh, 8, 2, 'k')
    rect(im, 0, 88, W, H - 88, 'k')


def mill(frame=0):
    on = frame % 2 == 0
    im = new(W, H, 'k'); sky(im)
    b = bkg()                                                # his far trunks and pipes stand in the yard
    put(im, b.crop((226, 98, 300, 176)), 118, 98); put(im, b.crop((30, 160, 110, 200)), 176, 136)
    # floor: his platform with the log deck on top
    frame_base(im, 0, 15, 12, 13, coils=(3, 7, 11), posts=True)
    deck_row(im, 0, 15, 11, ends=(False, False), lit=on, frame=frame)
    # crane: lattice mast and boom, his big block as the cab, Anokolisa's rope as the cable
    for r in range(3, 11): T(im, mast(), 14, r)
    for c in range(8, 14): T(im, boom(), c, 2)
    put(im, a_block_big(), 13 * 16 + 8, 8)
    put(im, hook(2), 9 * 16, 3 * 16 - 3)
    lg = log(36); put(im, lg, 9 * 16 - 10, 6 * 16 + 4)
    for sx in (9 * 16 - 2, 9 * 16 + 14):                      # slings from the hook block, in the rope's dark tone
        rect(im, sx, 6 * 16 + 3, 3, 12, 'k'); vl(im, sx + 1, 6 * 16 - 2 if False else 6 * 16 + 3, 11, 'd')
    rect(im, 0, 104, 104, 72, 'k')                           # the bay is dark inside
    # the plant: Tileset1 plank walls in his posts, the flume on the roof, an open bay
    for r in range(3, 6):
        T(im, plank_cap(), 0, r)
        for c in range(1, 6): T(im, t1((122, 123, 124)[(c + r) % 3 if False else c % 3]), c, r)
        T(im, plank_cap(True), 6, r)
    for c in range(0, 7): T(im, rail(on, frame), c, 2, dy=8)
    for c in range(0, 7): T(im, flume('e' if c == 6 else 'm', frame), c, 1, dy=8)
    for c in range(0, 7): T(im, rail(), c, 6)
    for r in (7, 8, 9): T(im, pf(POST_R), 6, r, dy=-8)
    T(im, pf(POST_R).crop((0, 0, 16, 8)), 6, 9, dy=8)
    T(im, screen(0, frame), 2, 4); T(im, gauge(frame), 3, 4); T(im, screen(1, frame), 4, 4)
    # conveyor through the bay, the saw over it
    put(im, saw(frame, on), 1 * 16, 6 * 16 + 8)
    for c in range(0, 7): T(im, belt('r' if c == 6 else 'm', frame), c, 10)
    put(im, log(30), 0 + frame % 4, 150)
    put(im, plank_stack(2), 4 * 16 + 12 + frame % 4, 150)
    # the yard: Anokolisa's stacked log ends
    lp = log_pile(5, 4); put(im, lp, 11 * 16 + 2, 176 - lp.height)
    m = mm('run', 2); spr(im, m, 116, on_ground(m, 176))
    return im


SCREENS = (('1_edge', edge), ('2_stilts', stilts), ('3_village', village), ('4_mill', mill))

if __name__ == '__main__':
    tag = sys.argv[1] if len(sys.argv) > 1 else None
    flats = [save_screen(fn(), n, tag) for n, fn in SCREENS]
    if tag:
        for (n, fn), f, (room, tx) in zip(SCREENS, flats, (('room1', 30), ('room5', 6), ('room13', 44), ('boss_room', 0))): compare(n, f, room, tx, tag)
    s = Image.new('RGB', (W * 4 + 12, H * 4 + 12), (40, 40, 56))
    for i, f in enumerate(flats): s.paste(up(f, 2).convert('RGB'), (4 + (i % 2) * (W * 2 + 4), 4 + (i // 2) * (H * 2 + 4)))
    s.save(os.path.join(OUT, 'passes', '%s_all.png' % (tag or 'last')))
