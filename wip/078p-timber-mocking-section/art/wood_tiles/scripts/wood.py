"""TimberWood: custom replacements for the Tileset1 tiles of Timber Woman's stage, in Ansimuz's palette and style.
1 px here = 1 NES px (= 2 game px); the sheets are saved at 2x (32 px tiles).

The live map places six Tileset1 tiles (see ../wood_inventory.md):
  122 / 123 / 124  a 3-tile plank beam (left / middle / right), also placed rotated 90 degrees (flags V+D): the walls,
                   floors, ceilings, platforms and posts of every wooden structure
  130              ladder        99  spikes (cave, room10)        870  black fill (room3)

Rules (from ../../theme_bridge/ansimuz_study.md): three flat tones per material, no outline, black only as the gap
between parts, light as a line at the top (and left), shade as a line at the bottom (and right), his rail, slot and
rivet. Wood = the stage's bark browns d / m / n; metal = his yellow o / Y / w; lights = his crystal greens.

Rotation: the map turns the beam 90 degrees counter-clockwise (top -> left, bottom -> right, left end -> bottom,
right end -> top). So everything in a beam tile is shaded ACROSS the beam only (light line on the top edge, shade
on the bottom edge) and nothing is shaded along its length: the same pixels are then lit from the top left in both
directions.
"""
import os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', '..', 'theme_bridge', 'scripts'))
from px import new, px, rect, hl, vl, art, put, flip, flipv, turn, up, half, RGB, HEX, rgb, t1, pf, pfbox, sw, cv  # noqa

OUT = os.path.abspath(os.path.join(HERE, '..'))
COLS = 8
# Tileset1 tile id -> TimberWood tile id
MAPPING = {122: 0, 123: 1, 124: 2, 130: 3, 99: 4, 870: 5}
NAMES = ['beam_l', 'beam_m', 'beam_r', 'ladder', 'spikes', 'fill_black']

# ------------------------------------------------------------------ the beam (48x16, cut in three tiles)
# cross-section, top to bottom (16 rows):
#   0-1   his rail, thin: light line, body line           (the walking surface of a floor; the lit edge of a post)
#   2     black gap (frame / wood)
#   3-7   board 1: sawn face n x3, m, shade d
#   8-12  board 2: the same. The plank seam is the shade line of board 1 on the lit face of board 2 (no black:
#         the two boards are one panel; black is kept for the gap between wood and metal)
#   13    black gap (wood / frame)
#   14    the frame's bottom lip, in shade metal (pass 3: the frame was open at the bottom)
#   15    black gap to the next beam
# Sawn lumber is the light tone n (Anokolisa's log-end light): lighter than the bark of the living trunks (body m),
# so the built wood and the trees stay apart (pass 2).
B1 = (3, 5)      # y, rows
B2 = (8, 5)
LIP = 14

# grain: (x, row in board, length), in m on the n face: the bark's own short stroke, laid along the board.
# A stroke either crosses a tile edge (x 15|16, 31|32) or stays clear of it, so the edge columns of neighbours are equal.
GRAIN1 = [(6, 1, 5), (14, 2, 3), (20, 0, 4), (27, 2, 6), (36, 1, 4), (31, 0, 2)]
GRAIN2 = [(7, 2, 3), (13, 1, 5), (22, 2, 4), (28, 1, 3), (34, 2, 5), (40, 1, 2), (18, 2, 2)]


def board(t, y, rows, x0, x1, grain=()):
    rect(t, x0, y, x1 - x0, rows - 2, 'n')
    hl(t, x0, y + rows - 2, x1 - x0, 'm')
    hl(t, x0, y + rows - 1, x1 - x0, 'd')
    for gx, gr, gl in grain:
        for i in range(gl):
            if x0 <= gx + i < x1: px(t, gx + i, y + gr, 'm')


def strap(t, x, w=3, y0=2, y1=15, rivets=(4, 11)):
    """A strap in his metal: it hangs from the rail (no gap to it, as his clamp sits on his rail), a shade line at
    the bottom, one-px rivets. No light or shade along the beam (see Rotation)."""
    rect(t, x, y0, w, y1 - y0, 'Y')
    hl(t, x, y1 - 1, w, 'o')
    for r in rivets: px(t, x + w // 2, r, 'k')


def wood16(grain1=(), grain2=()):
    """One 16 px length of the beam: rail, gap, two boards, gap. Tiles with itself in both directions."""
    t = new(16, 16, 'k')
    hl(t, 0, 0, 16, 'w'); hl(t, 0, 1, 16, 'Y'); hl(t, 0, LIP, 16, 'o')
    board(t, B1[0], B1[1], 0, 16, grain1); board(t, B2[0], B2[1], 0, 16, grain2)
    return t


def beam48():
    t = new(48, 16, 'k')
    hl(t, 0, 0, 47, 'w'); hl(t, 0, 1, 47, 'Y'); hl(t, 0, LIP, 47, 'o')
    board(t, B1[0], B1[1], 0, 47, GRAIN1)
    board(t, B2[0], B2[1], 0, 47, GRAIN2)
    # end straps: 3 px of metal with a black gap toward the wood; the right end keeps the beam's black end gap
    for x, gap in ((0, 3), (44, 43)):
        vl(t, gap, 2, 13, 'k'); strap(t, x)
    vl(t, 47, 0, 16, 'k')
    return t


def beam(kind):
    b = beam48()
    return b.crop(({'l': 0, 'm': 16, 'r': 32}[kind], 0, {'l': 16, 'm': 32, 'r': 48}[kind], 16))


def mid_grain():
    return [(x - 16, r, l) for x, r, l in GRAIN1], [(x - 16, r, l) for x, r, l in GRAIN2]


# ------------------------------------------------------------------ extras (variants of the middle tile 123 etc.)
def _plate(t, x0, y0, w, h):
    """A plate in his metal on the wood: black gap around it, light line on top, shade line at the bottom."""
    rect(t, x0 - 1, y0 - 1, w + 2, h + 2, 'k')
    rect(t, x0, y0, w, h, 'Y'); hl(t, x0, y0, w, 'w'); hl(t, x0, y0 + h - 1, w, 'o')


def x_knot():
    g1, g2 = mid_grain(); t = wood16([g for g in g1 if g[0] > 11 or g[0] + g[2] < 3], g2)
    for dx, dy, c in ((1, 0, 'm'), (2, 0, 'm'), (0, 1, 'm'), (1, 1, 'd'), (2, 1, 'd'), (3, 1, 'm'), (1, 2, 'm'), (2, 2, 'm')):
        px(t, 5 + dx, 3 + dy, c)
    hl(t, 10, 4, 3, 'm')
    return t


def x_butt():
    g1, g2 = mid_grain(); t = wood16(g1, g2)
    vl(t, 5, 3, 5, 'k'); vl(t, 11, 8, 5, 'k')                         # staggered board ends
    for x, y in ((3, 5), (7, 5), (9, 10), (13, 10)): px(t, x, y, 'd')  # a nail on each side of the joint
    return t


def x_plate():
    g1, g2 = mid_grain(); t = wood16(g1, g2)
    _plate(t, 4, 4, 8, 8)
    for x, y in ((5, 5), (10, 5), (5, 10), (10, 10)): px(t, x, y, 'k')
    hl(t, 6, 7, 4, 'k'); hl(t, 6, 8, 4, 'w')                           # his slot
    return t


def x_vent():
    g1, g2 = mid_grain(); t = wood16(g1, g2)
    _plate(t, 3, 4, 10, 8)
    for x in (4, 6, 8, 10): vl(t, x, 6, 4, 'k'); vl(t, x + 1, 6, 4, 'o')
    return t


def x_light():
    g1, g2 = mid_grain(); t = wood16(g1, g2)
    rect(t, 1, 5, 14, 5, 'k')                                          # a black slot across the plank seam
    for x in range(2, 14):
        if (x - 2) % 4 != 3: px(t, x, 6, 'L'); px(t, x, 7, 'T'); px(t, x, 8, 't')
    return t


def x_clamp():
    g1, g2 = mid_grain(); t = wood16(g1, g2)
    vl(t, 5, 2, 13, 'k'); vl(t, 10, 2, 13, 'k'); strap(t, 6, 4, rivets=())
    px(t, 7, 4, 'k'); px(t, 8, 11, 'k')
    return t


def x_rail():
    """Transition to the bridge set: Ansimuz's full 8 px rail (his pixels) over one board."""
    t = new(16, 16, 'k'); put(t, pf(2).crop((0, 0, 16, 8)), 0, 0)
    board(t, 9, 4, 0, 16, [(2, 0, 4), (9, 1, 3)]); hl(t, 0, LIP, 16, 'o')
    return t


def x_bg(strap_=False):
    """Recessed wall for a background layer (non-solid): the boards in the two dark tones, no rail."""
    t = new(16, 16, 'k')
    for y in (0, 8):
        hl(t, 0, y, 16, 'm'); rect(t, 0, y + 1, 16, 6, 'd')
    for x, y, l in ((2, 3, 4), (9, 5, 3), (12, 2, 3), (4, 11, 3), (10, 13, 4), (1, 13, 2)): hl(t, x, y, l, 'k')
    vl(t, 7, 0, 7, 'k'); vl(t, 13, 8, 7, 'k')
    if strap_:
        rect(t, 5, 0, 5, 16, 'k'); rect(t, 6, 0, 3, 15, 'o'); px(t, 7, 3, 'k'); px(t, 7, 11, 'k')
    return t


def x_ladder_top():
    t = ladder()
    for x in (1, 2, 3, 12, 13, 14):
        for y in (0, 1): t.putpixel((x, y), (0, 0, 0, 0))
        px(t, x, 2, 'w'); px(t, x, 3, 'Y')                              # metal caps on the rail ends
    hl(t, 4, 2, 8, 'w'); hl(t, 4, 3, 8, 'Y')
    px(t, 2, 3, 'k'); px(t, 13, 3, 'k')
    return t


EXTRAS = [('mid_knot', x_knot, 'variant of beam_m (123): a knot'),
          ('mid_butt', x_butt, 'variant of beam_m: two board ends, nailed'),
          ('mid_plate', x_plate, 'variant of beam_m: bolted plate with his slot'),
          ('mid_vent', x_vent, 'variant of beam_m: vent plate (his vent bars)'),
          ('mid_light', x_light, 'variant of beam_m: a crystal-green light in a slot over the seam'),
          ('mid_clamp', x_clamp, 'variant of beam_m: mid-span strap'),
          ('mid_rail', x_rail, 'transition: his full 8 px rail over one board (meets the bridge deck and his frames)'),
          ('bg_plank', x_bg, 'recessed plank wall for a background layer (not solid)'),
          ('bg_plank_strap', lambda: x_bg(True), 'the same with a strap in shade metal'),
          ('ladder_top', x_ladder_top, 'top tile of a ladder: a hook bar')]


# ------------------------------------------------------------------ ladder (16x16, transparent, same footprint)
# Tileset1's ladder: rails at x 1-3 and 12-14, rungs at rows 2-3 and 10-11 (8 px pitch), feet at rows 4 and 12.
def ladder():
    """Wooden rails (sawn posts, lit from the left), metal rungs: the bright rungs say "climb" on any backdrop, and
    the brown rails stay apart from the yellow frame of a wall beside them (pass 5: yellow rails merged with it)."""
    t = new(16, 16)
    for y in range(16):
        for x0 in (1, 12): px(t, x0, y, 'n'); px(t, x0 + 1, y, 'm'); px(t, x0 + 2, y, 'd')
    for y in (2, 10):                                                  # rung in his metal between the rails: light, body, shade
        hl(t, 4, y, 8, 'w'); hl(t, 4, y + 1, 8, 'Y'); hl(t, 4, y + 2, 8, 'o')
        px(t, 2, y + 1, 'k'); px(t, 13, y + 1, 'k')                    # the rung's bolt on each rail
    return t


# ------------------------------------------------------------------ spikes (16x16, transparent, same silhouette)
SPIKE_SRC = None


def spikes():
    """Tileset1's two spikes, same silhouette, in the cave's greys: dark flank where Tileset1 had its teal
    outline, light core."""
    src = t1(99); t = new(16, 16)
    mp = {(0x00, 0x40, 0x58): '5', (0xBC, 0xBC, 0xBC): '8', (0xFC, 0xFC, 0xFC): 'W'}
    for y in range(16):
        for x in range(16):
            p = src.getpixel((x, y))
            if p[3]: t.putpixel((x, y), RGB[mp[p[:3]]])
    return t


def fill_black(): return new(16, 16, 'k')


def tiles():
    return [beam('l'), beam('m'), beam('r'), ladder(), spikes(), fill_black()]


