"""StructureKit: the modular structure tiles of Timber Woman's lumber facility.

1 px here = 1 NES px (= 2 game px); the sheet is saved at 2x (32 px tiles), so the 2 px grid holds by construction.
Palette and loaders: ../../theme_bridge/scripts/px.py (read only). Light from the top left, three flat tones per
material, black is the gap between parts (Ansimuz's rules, see ../../theme_bridge/ansimuz_study.md).

Every tile is drawn upright (the map never has to flip or turn a kit tile).
"""
import os, sys, math

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.abspath(os.path.join(HERE, '..', '..', 'theme_bridge', 'scripts')))
import px  # noqa: E402
from px import new, rect, hl, vl, RGB  # noqa: E402

# v3: colors added to the in-memory palette (px.py itself is not changed)
for _k, _h in (('e', '503000'), ('G', '007800'), ('H', '005800'), ('B', '0000BC'), ('C', '004058')):
    px.HEX[_k] = _h; RGB[_k] = px.rgb(_h)
DARKER = {'w': 'Y', 'Y': 'o', 'o': 'e', 'n': 'm', 'm': 'd', 'd': 'e', 'e': 'k', 'p': 'R', 'R': 'r', 'r': 'e', 'L': 'T', 'T': 't', 't': 'k', 'W': '8', '8': '5', '5': 'k'}
_INV = None


def shade(im, x0, y0, x1, y1):
    """v3 depth: a cast shadow. Every pixel of the box goes one tone down its material ramp (black stays)."""
    global _INV
    if _INV is None: _INV = {v: k for k, v in RGB.items() if k != '.'}
    for y in range(max(0, y0), min(im.height, y1 + 1)):
        for x in range(max(0, x0), min(im.width, x1 + 1)):
            p = im.getpixel((x, y))
            if p[3] and _INV.get(p) in DARKER: im.putpixel((x, y), RGB[DARKER[_INV[p]]])
    return im


S = 16
COLS = 10
TILES = []      # (name, kind, image, note)   kind: solid | decor | climb
INDEX = {}


def P(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), RGB[c])


def add(name, kind, im, note=''):
    assert im.size == (S, S), name
    INDEX[name] = len(TILES)
    TILES.append((name, kind, im, note))
    return im


def T(name):
    return TILES[INDEX[name]][2]


def blank(c=None):
    return new(S, S, c)


# ---------------------------------------------------------------- materials
def timber_v(im, x0, x1, y0=0, y1=15, seed=0):
    """Vertical sawn timber, x0..x1: light face, a mid line and a shade line on the right; sparse grain strokes."""
    w = x1 - x0 + 1
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            i = x - x0
            c = 'n'
            if i >= w - 1: c = 'd'
            elif i >= w - 3 and w >= 8: c = 'm'
            elif i >= w - 2: c = 'm'
            P(im, x, y, c)
    if w >= 8:
        strokes = [(2, 2, 4), (5, 8, 5), (3, 11, 3), (7, 3, 3)] if seed == 0 else [(4, 1, 5), (2, 7, 4), (6, 10, 4), (8, 5, 3)]
        for sx, sy, ln in strokes:
            if sx < w - 3:
                for y in range(sy, sy + ln):
                    if y0 < y < y1: P(im, x0 + sx, y, 'm')


def timber_h(im, y0, y1, x0=0, x1=15, seed=0):
    """Horizontal sawn timber, y0..y1: light face on top, mid line, shade line at the bottom."""
    h = y1 - y0 + 1
    for y in range(y0, y1 + 1):
        i = y - y0
        c = 'n'
        if i >= h - 1: c = 'd'
        elif i >= h - 3 and h >= 8: c = 'm'
        elif i >= h - 2: c = 'm'
        for x in range(x0, x1 + 1): P(im, x, y, c)
    if h >= 8:
        strokes = [(2, 2, 5), (9, 4, 5), (4, 6, 4), (12, 1, 3)] if seed == 0 else [(1, 4, 4), (7, 1, 6), (10, 6, 4), (3, 3, 3)]
        for sx, sy, ln in strokes:
            if sy < h - 3:
                for x in range(sx, sx + ln):
                    if x0 < x < x1: P(im, x, y0 + sy, 'm')


def plate(im, x0, y0, x1, y1, rivets=True, gap=False):
    """Ansimuz metal plate: body, light line on top and left, shade line at the bottom and right."""
    rect(im, x0, y0, x1 - x0 + 1, y1 - y0 + 1, 'Y')
    hl(im, x0, y0, x1 - x0 + 1, 'w'); vl(im, x0, y0, y1 - y0 + 1, 'w')
    hl(im, x0, y1, x1 - x0 + 1, 'o'); vl(im, x1, y0, y1 - y0 + 1, 'o')
    if rivets and x1 - x0 >= 6 and y1 - y0 >= 6:
        for rx, ry in ((x0 + 2, y0 + 2), (x1 - 2, y0 + 2), (x0 + 2, y1 - 2), (x1 - 2, y1 - 2)): P(im, rx, ry, 'k')
    if gap:
        for x in range(x0 - 1, x1 + 2):
            P(im, x, y0 - 1, 'k'); P(im, x, y1 + 1, 'k')
        for y in range(y0 - 1, y1 + 2):
            P(im, x0 - 1, y, 'k'); P(im, x1 + 1, y, 'k')


def band_h(im, y, x0=0, x1=15, rivets=(2, 13)):
    """A strap across a member: gap, light, body, shade, gap (5 rows from y)."""
    hl(im, x0, y, x1 - x0 + 1, 'k'); hl(im, x0, y + 1, x1 - x0 + 1, 'w'); hl(im, x0, y + 2, x1 - x0 + 1, 'Y')
    hl(im, x0, y + 3, x1 - x0 + 1, 'o'); hl(im, x0, y + 4, x1 - x0 + 1, 'k')
    for r in rivets: P(im, r, y + 2, 'k')


def rail_thin(im, x0=0, x1=15):
    """The walking surface of a beam: a thin version of his rail (body, light, body, gap)."""
    hl(im, x0, 0, x1 - x0 + 1, 'Y'); hl(im, x0, 1, x1 - x0 + 1, 'w'); hl(im, x0, 2, x1 - x0 + 1, 'Y'); hl(im, x0, 3, x1 - x0 + 1, 'k')


def rail_full(im, x0=0, x1=15):
    """His rail, 8 rows: body, body, light, light, body, gap, body, shade."""
    for i, c in enumerate('YYwwYkYo'): hl(im, x0, i, x1 - x0 + 1, c)


def hazard(im, x0, y0, x1, y1, ph=0):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            P(im, x, y, 'Y' if (x + y + ph) % 8 < 4 else 'k')


def disc(im, cx, cy, r, c):
    for y in range(im.height):
        for x in range(im.width):
            if (x - cx) ** 2 + (y - cy) ** 2 <= r * r: P(im, x, y, c)


def log_end(im, cx, cy, r):
    """A log seen end-on (the stage's log platforms): dark rim, light wood, growth rings, a pith dot."""
    disc(im, cx, cy, r, 'd')
    disc(im, cx, cy, r - 1, 'n')
    # shade crescent bottom right
    for y in range(im.height):
        for x in range(im.width):
            d2 = (x - cx) ** 2 + (y - cy) ** 2
            if d2 <= (r - 1) ** 2 and (x - cx + 1.2) ** 2 + (y - cy + 1.2) ** 2 > (r - 1) ** 2: P(im, x, y, 'm')
    if r >= 5:
        ring = r - 3
        for y in range(im.height):
            for x in range(im.width):
                d = math.hypot(x - cx, y - cy)
                if abs(d - ring) < 0.5: P(im, x, y, 'm')
    if r >= 7:
        for y in range(im.height):
            for x in range(im.width):
                d = math.hypot(x - cx, y - cy)
                if abs(d - (r - 5.2)) < 0.5: P(im, x, y, 'm')
    P(im, int(cx), int(cy), 'd')


# ---------------------------------------------------------------- infill patterns (fill the tile, tile freely)
_GRAIN_V = {(2, 2), (2, 3), (2, 4), (4, 9), (4, 10), (4, 11), (4, 12), (10, 5), (10, 6), (10, 7), (12, 13), (12, 14), (13, 1), (13, 2)}
_GRAIN_H = {(2, 2), (3, 2), (4, 2), (9, 4), (10, 4), (11, 4), (12, 4), (5, 10), (6, 10), (7, 10), (13, 12), (14, 12), (1, 13), (2, 13)}


def pat_pv(x, y):   # vertical boards, 4 px: light edge, body, body, seam
    i = x % 8
    if i == 7: return 'k'
    if i == 0: return 'n'
    if i == 6: return 'd'
    if (x % 16, y % 16) in _GRAIN_V: return 'd'
    return 'm'


def pat_ph(x, y):   # horizontal boards
    i = y % 8
    if i == 7: return 'k'
    if i == 0: return 'n'
    if i == 6: return 'd'
    j = 3 if (y // 8) % 2 == 0 else 11          # butt joints, staggered
    if x % 16 == j: return 'k'
    if x % 16 == j + 1: return 'n'
    if (x % 16, y % 16) in _GRAIN_H: return 'd'
    return 'm'


def pat_cha(x, y):  # diagonal boards rising to the right  /
    i = (x + y) % 8
    return 'k' if i == 7 else 'n' if i == 0 else 'd' if i == 6 else 'm'


def pat_chb(x, y):  # diagonal boards falling to the right  \
    i = (x - y) % 8
    return 'k' if i == 0 else 'n' if i == 1 else 'd' if i == 7 else 'm'


def fill(pat):
    im = blank()
    for y in range(S):
        for x in range(S): P(im, x, y, pat(x, y))
    return im


def stile_l(im):   # the timber edge of a wall on its left: wood strip + gap
    for y in range(S):
        P(im, 0, y, 'w'); P(im, 1, y, 'n'); P(im, 2, y, 'n'); P(im, 3, y, 'm'); P(im, 4, y, 'd'); P(im, 5, y, 'k')
    shade(im, 6, 0, 7, 15)
    return im


def stile_r(im):
    for y in range(S):
        P(im, 10, y, 'k'); P(im, 11, y, 'n'); P(im, 12, y, 'n'); P(im, 13, y, 'm'); P(im, 14, y, 'd'); P(im, 15, y, 'e')
    return im


def band_top(im):   # a floor line across a wall: rail strip on top
    rail_thin(im)
    return im


# ---------------------------------------------------------------- font (5x7) for the sign
FONT = {
    'T': ['#####', '..#..', '..#..', '..#..', '..#..', '..#..', '..#..'],
    'I': ['.###.', '..#..', '..#..', '..#..', '..#..', '..#..', '.###.'],
    'M': ['#...#', '##.##', '#.#.#', '#.#.#', '#...#', '#...#', '#...#'],
    'B': ['####.', '#...#', '#...#', '####.', '#...#', '#...#', '####.'],
    'E': ['#####', '#....', '#....', '####.', '#....', '#....', '#####'],
    'R': ['####.', '#...#', '#...#', '####.', '#.#..', '#..#.', '#...#'],
}


def saw_logo(im, cx, cy, r, teeth):
    """The facility emblem: a circular saw blade (cave greys) around a log end."""
    reach = 2.3 if r > 8 else 1.6
    for y in range(im.height):                  # teeth: blocks past the rim, the leading half lit
        for x in range(im.width):
            dd = math.hypot(x - cx, y - cy)
            if r < dd <= r + reach:
                fr = (math.atan2(y - cy, x - cx) * teeth / (2 * math.pi)) % 1
                if fr < 0.5: P(im, x, y, 'W' if fr < 0.25 else '8')
    disc(im, cx, cy, r, '5')
    disc(im, cx, cy, r - 1, '8')
    for y in range(im.height):                  # light on the top left half of the blade
        for x in range(im.width):
            d2 = (x - cx) ** 2 + (y - cy) ** 2
            if d2 <= (r - 1) ** 2 and (x - cx) + (y - cy) < -r * 0.45: P(im, x, y, 'W')
    log_end(im, cx, cy, r * 0.58)


# ================================================================ the tiles
def build():
    # ---- posts (1-wide vertical members): timber x1..14 between two black gap columns
    def post(seed=0):
        im = blank('k'); timber_v(im, 1, 14, seed=seed); return im

    add('post_mid', 'solid', post(0), 'post shaft')
    add('post_mid2', 'solid', post(1), 'post shaft, second grain')
    im = post(0); band_h(im, 5); add('post_collar', 'solid', im, 'shaft with a strap (a joint every 3 tiles)')
    im = post(0)
    for i, c in enumerate('YwYYok'): hl(im, 0, i, 16, c)
    P(im, 3, 3, 'k'); P(im, 12, 3, 'k')
    add('post_cap', 'solid', im, 'free top of a post: metal cap (walkable top)')
    im = post(1)
    for i, c in enumerate('kwYYYo'): hl(im, 0, 10 + i, 16, c)
    P(im, 3, 13, 'k'); P(im, 12, 13, 'k')
    add('post_base', 'solid', im, 'post standing on ground or deck: metal shoe')
    im = post(0)
    rect(im, 0, 7, 16, 9, '.');
    for y in range(7, 16):
        for x in range(16): im.putpixel((x, y), (0, 0, 0, 0))
    for i, c in enumerate('kwYo'): hl(im, 0, 6 + i, 16, c)
    hl(im, 3, 10, 10, 'k'); hl(im, 4, 11, 8, 'o'); hl(im, 4, 12, 8, 'L'); P(im, 4, 12, 'T'); P(im, 11, 12, 'T')
    hl(im, 5, 13, 6, 'T'); hl(im, 6, 14, 4, 't')
    add('post_pend', 'solid', im, 'hanging end of a post: metal tip with a lamp')
    im = blank('k'); plate(im, 1, 0, 14, 15, rivets=False); hazard(im, 2, 2, 13, 13)
    add('post_haz', 'solid', im, 'hazard sleeve on a post')
    # node: the joint box where members cross; a cross beam shows its end grain in the middle
    im = blank('k'); plate(im, 0, 0, 15, 15, rivets=True)
    rect(im, 3, 3, 10, 10, 'k'); log_end(im, 7.5, 7.5, 4.5)
    add('node', 'solid', im, 'joint box at corners, T and cross joins: plate + the end grain of the cross beam')

    # ---- beams (1-high horizontal members)
    def beam(seed=0):
        im = blank('k'); rail_thin(im); timber_h(im, 4, 14, seed=seed); return im

    im = beam(0); plate(im, 0, 0, 4, 14, rivets=False); P(im, 2, 5, 'k'); P(im, 2, 10, 'k'); vl(im, 5, 4, 11, 'k')
    add('beam_l', 'solid', im, 'beam, left end: metal end cap')
    add('beam_m', 'solid', beam(0), 'beam, middle')
    im = beam(1)
    for i, c in enumerate('kwYok'): vl(im, 6 + i, 4, 11, c)
    P(im, 8, 6, 'k'); P(im, 8, 11, 'k')
    add('beam_m2', 'solid', im, 'beam, middle with a splice strap (rhythm every 3 tiles)')
    im = beam(1); plate(im, 11, 0, 15, 14, rivets=False); P(im, 13, 5, 'k'); P(im, 13, 10, 'k'); vl(im, 10, 4, 11, 'k')
    add('beam_r', 'solid', im, 'beam, right end: metal end cap')
    add('beam_m3', 'solid', beam(1), 'beam, middle, second grain')
    im = blank('k'); rail_thin(im); plate(im, 0, 4, 15, 14, rivets=False); hazard(im, 0, 6, 15, 12)
    add('beam_haz', 'solid', im, 'beam with a hazard sleeve (crane rail, drop zone)')
    # sign: 3 tiles, a red plate with TIMBER
    wide = new(48, 16, 'k')
    for t in range(3):
        b = beam(t % 2); wide.paste(b, (t * 16, 0))
    rect(wide, 2, 2, 44, 13, 'k'); rect(wide, 3, 3, 42, 11, 'Y'); hl(wide, 3, 3, 42, 'w'); hl(wide, 3, 13, 42, 'o')
    vl(wide, 3, 3, 11, 'w'); vl(wide, 44, 3, 11, 'o')
    rect(wide, 5, 5, 38, 7, 'r'); hl(wide, 5, 4, 38, 'k'); hl(wide, 5, 12, 38, 'k'); vl(wide, 4, 4, 9, 'k'); vl(wide, 43, 4, 9, 'k')
    rect(wide, 5, 4, 38, 9, 'r')
    tx = 7
    for chh in 'TIMBER':
        for yy, row in enumerate(FONT[chh]):
            for xx, v in enumerate(row):
                if v == '#': P(wide, tx + xx, 5 + yy, 'w')
        tx += 6
    for t, nm in enumerate(('sign_l', 'sign_m', 'sign_r')):
        add(nm, 'solid', wide.crop((t * 16, 0, t * 16 + 16, 16)), 'the TIMBER sign on a beam (3 tiles)')
    # truss web (second row of a 2-high beam)
    tr = new(32, 16, 'k')                       # one drawing, 2 tiles wide, wraps around: / then \
    rect(tr, 0, 0, 32, 11, 'd')
    for y in range(11):
        for x in range(32):
            if x % 4 == 3: P(tr, x, y, 'k')     # dark back boards
    for i in range(12):
        for x, y in ((2 + i, 10 - i), (18 + i, i - 1)):
            for dx, c in ((-1, 'k'), (0, 'w'), (1, 'Y'), (2, 'o'), (3, 'k')):
                if 0 <= y <= 10: P(tr, x + dx, y, c)
    plate(tr, 12, 0, 19, 3, rivets=False)       # top gusset, across the seam of the two tiles
    for xx in (0, 1, 2, 3):                     # bottom gusset, across the wrap
        for y, c in ((7, 'w'), (8, 'Y'), (9, 'Y'), (10, 'o')): P(tr, xx, y, c); P(tr, 28 + xx, y, c)
    P(tr, 28, 8, 'w'); P(tr, 28, 9, 'w'); P(tr, 3, 8, 'o'); P(tr, 3, 9, 'o'); P(tr, 3, 7, 'o'); P(tr, 28, 10, 'w')
    for i, c in enumerate('kwYok'): hl(tr, 0, 11 + i, 32, c)
    add('truss_a', 'solid', tr.crop((0, 0, 16, 16)), 'truss web under a beam (alternate a, b); bottom chord in metal')
    add('truss_b', 'solid', tr.crop((16, 0, 32, 16)), 'truss web, second half')

    # ---- infill
    pats = (('pv', pat_pv, 'vertical boards'), ('ph', pat_ph, 'horizontal boards'), ('cha', pat_cha, 'chevron half /'),
            ('chb', pat_chb, 'chevron half \\'))
    for nm, pat, note in pats:
        add(nm, 'solid', fill(pat), 'infill: ' + note)
        add(nm + '_l', 'solid', stile_l(fill(pat)), 'infill at the left edge of a wall (timber stile)')
        add(nm + '_r', 'solid', stile_r(fill(pat)), 'infill at the right edge of a wall (timber stile)')
    add('pvb', 'solid', band_top(fill(pat_pv)), 'vertical boards under a floor line (rail strip)')
    add('pvb_l', 'solid', band_top(stile_l(fill(pat_pv))), 'same, left edge')
    add('pvb_r', 'solid', band_top(stile_r(fill(pat_pv))), 'same, right edge')
    # wall top that is walked on: his rail, the boards below
    for nm, st in (('cap_l', stile_l), ('cap_m', None), ('cap_r', stile_r)):
        im = fill(pat_pv)
        if st: st(im)
        rail_full(im)
        if nm == 'cap_l': vl(im, 0, 1, 7, 'w'); P(im, 2, 6, 'k')
        if nm == 'cap_r': vl(im, 15, 1, 7, 'o'); P(im, 13, 6, 'k')
        add(nm, 'solid', im, 'walkable top of a wall or booth: his rail')
    # roof: his coil reds as corrugated sheet, ridge and eave in his metal
    for nm in ('roof_l', 'roof_m', 'roof_r'):
        im = blank('k')
        for i, c in enumerate('YwoK'.replace('K', 'k')): hl(im, 0, i, 16, c)
        for y in range(4, 11):
            for x in range(16): P(im, x, y, 'prRR'[x % 4] if y > 4 else 'p')
        hl(im, 0, 11, 16, 'r'); hl(im, 0, 12, 16, 'k'); hl(im, 0, 13, 16, 'w'); hl(im, 0, 14, 16, 'Y'); hl(im, 0, 15, 16, 'o')
        for y in range(12):
            cut = 3 - y // 4
            for i in range(cut):
                if nm == 'roof_l': im.putpixel((i, y), (0, 0, 0, 0))
                if nm == 'roof_r': im.putpixel((15 - i, y), (0, 0, 0, 0))
            if nm == 'roof_l' and y > 3: P(im, cut, y, 'r')
            if nm == 'roof_r' and y > 3: P(im, 15 - cut, y, 'r')
        if nm == 'roof_l': P(im, 0, 13, 'w'); P(im, 0, 14, 'w')
        if nm == 'roof_r': P(im, 15, 13, 'o'); P(im, 15, 14, 'o')
        add(nm, 'solid', im, 'roof of a booth or hut: corrugated sheet in his coil reds, metal ridge and eave (walkable)')
    # deck: the top of a thick mass (floor), rail + horizontal boards
    for nm, st in (('deck_l', stile_l), ('deck_m', None), ('deck_r', stile_r)):
        im = fill(pat_ph)
        if st: st(im)
        rail_full(im)
        if nm == 'deck_l': vl(im, 0, 1, 7, 'w')
        if nm == 'deck_r': vl(im, 15, 1, 7, 'o')
        add(nm, 'solid', im, 'floor deck: his rail over horizontal boards')
    im = fill(pat_ph); rail_full(im); plate(im, 4, 0, 11, 9, rivets=False); P(im, 6, 7, 'k'); P(im, 9, 7, 'k')
    vl(im, 3, 0, 10, 'k'); vl(im, 12, 0, 10, 'k'); hl(im, 3, 10, 10, 'k')
    add('deck_clamp', 'solid', im, 'deck over a post: his clamp on the rail')
    # hanging bottom of a wall: boards, then a hazard lip
    for nm, st in (('sill_l', stile_l), ('sill_m', None), ('sill_r', stile_r)):
        im = fill(pat_pv)
        if st: st(im)
        hl(im, 0, 7, 16, 'k'); hl(im, 0, 8, 16, 'w'); hazard(im, 0, 9, 15, 13); hl(im, 0, 14, 16, 'o'); hl(im, 0, 15, 16, 'k')
        if nm == 'sill_l': vl(im, 0, 8, 7, 'w')
        if nm == 'sill_r': vl(im, 15, 8, 7, 'o')
        add(nm, 'solid', im, 'hanging bottom of a wall / door header: hazard lip')
    im = T('sill_m').copy(); rect(im, 4, 1, 8, 5, 'k'); plate(im, 5, 1, 10, 5, rivets=False); rect(im, 6, 2, 4, 3, 'L'); hl(im, 6, 4, 4, 'T')
    add('sill_lamp', 'solid', im, 'door header with a signal lamp')
    # plinth: the bottom of a wall that stands on the ground
    for nm, st in (('foot_l', stile_l), ('foot_m', None), ('foot_r', stile_r)):
        im = fill(pat_pv)
        if st: st(im)
        for i, c in enumerate('kwYYYo'): hl(im, 0, 10 + i, 16, c)
        P(im, 3, 13, 'k'); P(im, 12, 13, 'k')
        add(nm, 'solid', im, 'wall standing on the ground: metal plinth')
    # log ends: the lumber stack / log retaining wall
    im = blank('k')
    for cx, cy in ((3.5, 3.5), (11.5, 3.5), (3.5, 11.5), (11.5, 11.5)): log_end(im, cx, cy, 4)
    add('logs', 'solid', im, 'stacked logs seen end-on (4 per tile)')
    im = blank('k'); log_end(im, 7.5, 7.5, 7.6)
    add('biglog', 'solid', im, 'one big log end (retaining wall, medallion row)')
    im = T('logs').copy()
    for i, c in enumerate('kwYok'): vl(im, 5 + i, 0, 16, c)
    P(im, 7, 3, 'k'); P(im, 7, 11, 'k')
    add('logs_strap', 'solid', im, 'stacked logs with a strap')
    # sawn lumber stack: board ends
    im = blank('k')
    for row in range(4):                        # layers of board ends, aligned, on thin stickers
        for bx in (0, 8):
            for x in range(bx, bx + 7):
                P(im, x, row * 4, 'n'); P(im, x, row * 4 + 1, 'n'); P(im, x, row * 4 + 2, 'm')
            P(im, bx + 6, row * 4, 'm'); P(im, bx + 6, row * 4 + 1, 'm'); P(im, bx + 6, row * 4 + 2, 'd')
            P(im, bx + 2, row * 4 + 1, 'm'); P(im, bx + 3, row * 4 + 1, 'm')
        for bx in (1, 4, 9, 12): P(im, bx, row * 4 + 3, 'd')
    add('stack', 'solid', im, 'stack of sawn boards seen end-on')
    # fittings set into vertical boards
    im = fill(pat_pv); plate(im, 3, 3, 12, 12, rivets=False, gap=True)
    for vx in (5, 7, 9):
        vl(im, vx, 5, 6, 'k'); vl(im, vx + 1, 5, 6, 'o')
    add('vent', 'solid', im, 'vent plate in a board wall')
    im = fill(pat_pv); plate(im, 4, 4, 11, 11, rivets=False, gap=True); rect(im, 6, 6, 4, 4, 'k'); rect(im, 6, 6, 4, 3, 'L'); hl(im, 6, 9, 4, 'T'); P(im, 6, 6, 'W')
    add('lamp', 'solid', im, 'wall lamp (crystal green)')
    im = fill(pat_ph); hl(im, 0, 3, 16, 'k'); hl(im, 0, 4, 16, 'w'); hazard(im, 0, 5, 15, 10); hl(im, 0, 11, 16, 'o'); hl(im, 0, 12, 16, 'k')
    add('haz_band', 'solid', im, 'hazard stripe across horizontal boards')
    # small emblem plate
    im = blank('k'); plate(im, 0, 0, 15, 15, rivets=False); rect(im, 2, 2, 12, 12, 'r'); hl(im, 2, 2, 12, 'k'); vl(im, 2, 2, 12, 'k')
    rect(im, 2, 2, 12, 12, 'r'); saw_logo(im, 7.5, 7.5, 4.6, 8)
    add('emblem_s', 'solid', im, 'small facility emblem (saw blade + log end) on a red plate')
    im = post(0); sub = T('emblem_s').crop((1, 1, 15, 15)); im.paste(sub, (1, 1))
    add('post_emblem', 'solid', T('emblem_s').copy(), 'emblem plate on a post (same art as emblem_s)')

    # ---- big emblem, 2x2: the signature
    big = new(32, 32, 'k'); plate(big, 0, 0, 31, 31, rivets=False); plate(big, 1, 1, 30, 30, rivets=False)
    rect(big, 3, 3, 26, 26, 'k'); rect(big, 4, 4, 24, 24, 'R'); hl(big, 4, 4, 24, 'r'); vl(big, 4, 4, 24, 'r')
    hl(big, 4, 27, 24, 'p'); vl(big, 27, 4, 24, 'p')
    for cx, cy in ((2, 2), (29, 2), (2, 29), (29, 29)): P(big, cx, cy, 'k')
    disc(big, 16.5, 16.5, 11.5, 'r')            # drop shadow of the blade
    saw_logo(big, 15.5, 15.5, 10.5, 12)
    for i, nm in enumerate(('emblem_tl', 'emblem_tr', 'emblem_bl', 'emblem_br')):
        add(nm, 'solid', big.crop(((i % 2) * 16, (i // 2) * 16, (i % 2) * 16 + 16, (i // 2) * 16 + 16)),
            'the big emblem medallion (2x2): saw blade around a log end, red plate, his frame')

    # ---- window, 2 wide: top / middle (repeat) / bottom
    def window(h):
        w = new(32, h, 'k'); plate(w, 0, 0, 31, h - 1, rivets=False); rect(w, 3, 3, 26, h - 6, 'k')
        rect(w, 4, 4, 24, h - 8, 'T')
        for y in range(4, h - 4):
            for x in range(4, 28):
                if (x + y) % 16 in (0, 1, 2, 5): P(w, x, y, 'L')        # glare bands
                if x >= 26 or y >= h - 6: P(w, x, y, 't')
        vl(w, 15, 3, h - 6, 'k'); vl(w, 16, 3, h - 6, 'k')              # mullion
        for cx, cy in ((1, 1), (30, 1), (1, h - 2), (30, h - 2)): P(w, cx, cy, 'k')
        return w

    w3 = window(48)
    for i, nm in enumerate(('win_tl', 'win_tr', 'win_ml', 'win_mr', 'win_bl', 'win_br')):
        im = w3.crop(((i % 2) * 16, (i // 2) * 16, (i % 2) * 16 + 16, (i // 2) * 16 + 16))
        if i in (2, 3):   # middle row: a transom bar so it also works as a repeat
            hl(im, 3 if i == 2 else 0, 7, 13, 'k'); hl(im, 3 if i == 2 else 0, 8, 13, 'k')
        add(nm, 'solid', im, 'lit window, 2 wide: top / middle (repeat or leave out) / bottom')
    im = fill(pat_pv); plate(im, 2, 3, 13, 12, rivets=False, gap=True); rect(im, 4, 5, 8, 6, 'k'); rect(im, 4, 5, 8, 5, 'T')
    for x, y in ((4, 5), (5, 5), (4, 6), (8, 5), (7, 6), (6, 7), (9, 5)): P(im, x, y, 'L')
    hl(im, 4, 9, 8, 't'); vl(im, 11, 5, 5, 't')
    add('win_s', 'solid', im, 'small window (1 tile)')

    # ---- door / hatch, 2x2
    d = new(32, 32, 'k'); plate(d, 0, 0, 31, 31, rivets=False); rect(d, 3, 3, 26, 29, 'k')
    for half, x0 in ((0, 4), (1, 17)):
        rect(d, x0, 4, 11, 28, 'Y'); vl(d, x0, 4, 28, 'w'); hl(d, x0, 4, 11, 'w'); vl(d, x0 + 10, 4, 28, 'o')
        for sy in (9, 13, 17):
            hl(d, x0 + 2, sy, 7, 'k'); hl(d, x0 + 2, sy + 1, 7, 'w')
    hazard(d, 4, 24, 14, 29); hazard(d, 17, 24, 27, 29, ph=4); hl(d, 4, 23, 24, 'k'); hl(d, 4, 30, 24, 'o'); hl(d, 3, 31, 26, 'k')
    rect(d, 13, 6, 2, 2, 'L'); rect(d, 17, 6, 2, 2, 'k'); rect(d, 18, 6, 2, 2, 'L')
    for i, nm in enumerate(('door_tl', 'door_tr', 'door_bl', 'door_br')):
        add(nm, 'solid', d.crop(((i % 2) * 16, (i // 2) * 16, (i % 2) * 16 + 16, (i // 2) * 16 + 16)),
            'sliding hatch in a facade (2x2)')

    # ---- crates
    def crate(n):
        c = new(n, n, 'k'); rect(c, 0, 0, n, n, 'm')
        t = 2 if n == 16 else 3
        for i in range(n):
            for k in range(-1, 2 if n == 16 else 3):
                P(c, i + k, i, 'n'); P(c, n - 1 - i + k, i, 'n')
            P(c, i + (2 if n == 16 else 3), i, 'd'); P(c, n - 1 - i + (2 if n == 16 else 3), i, 'd')
        for i in range(t):
            hl(c, 0, i, n, 'n'); hl(c, 0, n - 1 - i, n, 'm' if i else 'd'); vl(c, i, 0, n, 'n'); vl(c, n - 1 - i, 0, n, 'm' if i else 'd')
        hl(c, t, t, n - 2 * t, 'd'); vl(c, t, t, n - 2 * t, 'd')
        q = 4 if n == 16 else 6
        for (x0, y0, sx, sy) in ((0, 0, 1, 1), (n - 1, 0, -1, 1), (0, n - 1, 1, -1), (n - 1, n - 1, -1, -1)):
            for i in range(q):
                for j in range(q):
                    if i < t or j < t:
                        cc = 'Y'
                        if (sx == 1 and i == 0) or (sy == 1 and j == 0): cc = 'w'
                        if (sx == -1 and i == 0) or (sy == -1 and j == 0): cc = 'o'
                        P(c, x0 + sx * i, y0 + sy * j, cc)
            P(c, x0 + sx * 1, y0 + sy * 1, 'k')
        return c

    add('crate', 'solid', crate(16), 'crate (1 tile): X brace, metal corners')
    c2 = crate(32)
    for i, nm in enumerate(('crate_tl', 'crate_tr', 'crate_bl', 'crate_br')):
        add(nm, 'solid', c2.crop(((i % 2) * 16, (i // 2) * 16, (i % 2) * 16 + 16, (i // 2) * 16 + 16)), 'big crate (2x2)')

    # ---- ladder: wood rails, metal rungs
    def ladder(top=False):
        im = blank()
        for x0 in (1, 12):
            for y in range(16):
                P(im, x0, y, 'n'); P(im, x0 + 1, y, 'm'); P(im, x0 + 2, y, 'd')
        for y0 in (2, 10):
            for i, c in enumerate('wYo'): hl(im, 4, y0 + i, 8, c)
            P(im, 2, y0 + 1, 'k'); P(im, 13, y0 + 1, 'k')
        if top:
            for x0 in (1, 12):
                for i, c in enumerate('wYo'): hl(im, x0, i, 3, c)
        return im

    add('ladder', 'climb', ladder(), 'ladder: wood rails, metal rungs (rails at x 1-3 and 12-14, as Tileset1 130)')
    add('ladder_top', 'climb', ladder(True), 'ladder, top cell: metal caps on the rails')

    # ---- decor (not solid; transparent): drawn dimmer or thin so that it never reads as a block
    for nm in ('rail_l', 'rail_m', 'rail_r'):
        im = blank(); hl(im, 0, 7, 16, 'Y'); hl(im, 0, 8, 16, 'o')
        for bx in (3, 11): vl(im, bx, 9, 7, 'o')
        if nm == 'rail_l':
            rect(im, 0, 7, 2, 9, '.');
            for y in range(7, 16):
                im.putpixel((0, y), (0, 0, 0, 0))
            vl(im, 1, 5, 11, 'Y'); vl(im, 2, 6, 10, 'o'); P(im, 1, 5, 'w')
        if nm == 'rail_r':
            for y in range(7, 16):
                im.putpixel((15, y), (0, 0, 0, 0))
            vl(im, 13, 5, 11, 'Y'); vl(im, 14, 6, 10, 'o'); P(im, 13, 5, 'w')
        add(nm, 'decor', im, 'railing on a deck (decor, above the solid cell)')
    for nm, sgn in (('brace_l', -1), ('brace_r', 1)):
        im = blank()
        for y in range(16):
            for x in range(16):
                s = (x + y) if sgn == 1 else (15 - x + y)
                if s in (13, 14, 15): P(im, x, y, 'm')
                if s == 16: P(im, x, y, 'd')
                if s == 12: P(im, x, y, 'k')
        if sgn == 1:
            rect(im, 12, 0, 4, 3, 'o'); rect(im, 0, 12, 3, 4, 'o')
        else:
            rect(im, 0, 0, 4, 3, 'o'); rect(im, 13, 12, 3, 4, 'o')
        add(nm, 'decor', im, 'knee brace under a beam, beside a post (decor): brace_r stands right of the post')
    im = blank();
    for y in range(0, 6): P(im, 7 + (y % 2), y, 'o')
    hl(im, 6, 6, 4, 'o'); hl(im, 5, 7, 6, 'Y'); hl(im, 4, 8, 8, 'Y'); P(im, 4, 8, 'w'); P(im, 5, 7, 'w'); hl(im, 4, 9, 8, 'o')
    hl(im, 5, 10, 6, 'L'); hl(im, 6, 11, 4, 'T'); P(im, 5, 10, 'W')
    add('lamp_hang', 'decor', im, 'pendant lamp under a beam (decor)')
    im = blank(); plate(im, 5, 0, 10, 2, rivets=False); vl(im, 7, 3, 2, 'o'); vl(im, 8, 3, 2, 'o')
    disc(im, 7.5, 8, 3.6, '5'); disc(im, 7.5, 8, 2.6, '8'); P(im, 7, 8, 'k'); P(im, 8, 8, 'k'); P(im, 6, 6, 'W'); P(im, 7, 6, 'W')
    vl(im, 3, 8, 8, 'd'); vl(im, 12, 8, 8, 'd')
    add('pulley', 'decor', im, 'pulley under a beam (decor); the ropes go on in rope / hook')
    im = blank(); vl(im, 3, 0, 16, 'd'); vl(im, 12, 0, 16, 'd')
    add('rope', 'decor', im, 'the two ropes of the pulley (decor)')
    im = blank(); vl(im, 3, 0, 5, 'd'); vl(im, 12, 0, 5, 'd');
    for i, c in enumerate('wYo'): hl(im, 2, 5 + i, 12, c)
    vl(im, 7, 8, 4, 'Y'); vl(im, 8, 8, 4, 'o'); hl(im, 5, 12, 4, 'o'); P(im, 4, 11, 'o'); P(im, 4, 10, 'o')
    add('hook', 'decor', im, 'spreader bar and hook at the end of the ropes (decor)')
    for nm in ('awn_l', 'awn_m', 'awn_r'):
        im = blank()
        for y in range(2, 9):
            for x in range(16):
                P(im, x, y, 'R' if (x + y) % 4 < 2 else 'r')
        hl(im, 0, 0, 16, 'Y'); hl(im, 0, 1, 16, 'o'); hl(im, 0, 2, 16, 'p')
        for x in range(16):
            if x % 4 < 2: P(im, x, 9, 'r')
        if nm == 'awn_l':
            for y in range(16):
                for x in range(0, 2): im.putpixel((x, y), (0, 0, 0, 0))
        if nm == 'awn_r':
            for y in range(16):
                for x in range(14, 16): im.putpixel((x, y), (0, 0, 0, 0))
        add(nm, 'decor', im, 'awning hanging under a beam or wall (decor): his coil reds')
    # back wall: the dark inside of a building, behind the play layer
    im = blank()
    for y in range(16):
        for x in range(16): P(im, x, y, 'k' if x % 8 == 7 else 'd')
    add('back', 'decor', im, 'back wall: dark boards (decor, behind the play layer)')
    im = T('back').copy(); rect(im, 3, 3, 10, 10, 'k'); rect(im, 4, 4, 8, 8, 'o'); rect(im, 5, 5, 6, 6, 't'); P(im, 5, 5, 'T'); P(im, 6, 5, 'T'); P(im, 5, 6, 'T')
    add('back_win', 'decor', im, 'back wall with a dim window (decor)')
    im = blank()
    for y in range(16):
        for x in range(16): P(im, x, y, 'k' if y % 8 == 7 else 'd')
    add('back_h', 'decor', im, 'back wall, lower part: dark horizontal boards (decor)')
    im = T('back').copy(); hl(im, 0, 11, 16, 'k'); hl(im, 0, 12, 16, 'o'); hl(im, 0, 13, 16, 'm'); hl(im, 0, 14, 16, 'k'); hl(im, 0, 15, 16, 'd')
    add('back_rail', 'decor', im, 'back wall: the dado rail between the upper and the lower boards (decor)')
    im = blank()
    for y in range(16):
        for x in range(16): P(im, x, y, 'd')
        P(im, 2, y, 'k'); P(im, 13, y, 'k'); P(im, 3, y, 'm'); P(im, 12, y, 'k'); P(im, 11, y, 'k')
    add('back_post', 'decor', im, 'back post: a dark post behind the play layer (decor)')
    return TILES


build()

if __name__ == '__main__':
    for i, (n, k, im, note) in enumerate(TILES): print(i, n, k)
