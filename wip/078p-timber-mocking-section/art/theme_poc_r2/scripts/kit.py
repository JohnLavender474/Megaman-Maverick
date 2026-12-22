"""The building blocks of Timber Woman's stage, round 2: a high-tech lumber facility in the bayou.
Everything is built on the 16x16 NES-px tile grid from a few shading rules (see style_study.md):
  steel  = black outline, S mid, one w specular line near the lit edge (top / left), s dark edge (bottom / right)
  wood   = cut lumber c/o/m as inlay panels inside steel frames; living bark m/o/d in chunky plates
  paint  = blue b/B/L or red r/R on machine casings, yellow y on cranes and hazard marks
  lights = short cyan strips (L/a), one per fitting
1 px = 1 NES px."""
from px import *

# ------------------------------------------------------------------ shading primitives
STEEL = ('S', 'w', 's')
BLUE = ('B', 'L', 'b')
RED = ('R', 'o', 'r')
YEL = ('y', 'c', 'm')
DARK = ('s', 'S', 'k')


def hbeam(im, x, y, w, h, ramp=STEEL, cap=True):
    """Horizontal beam / tube: outline, specular line on row 2, dark underside."""
    mid, hi, lo = ramp
    rect(im, x, y, w, h, 'k')
    x0, x1 = (x + 1, x + w - 1) if cap else (x, x + w)
    rect(im, x0, y + 1, x1 - x0, h - 2, mid)
    if h >= 5: hl(im, x0, y + 2, x1 - x0, hi)
    elif h == 4: hl(im, x0, y + 1, x1 - x0, hi)
    if h >= 4: hl(im, x0, y + h - 2, x1 - x0, lo)
    if h >= 8: hl(im, x0, y + h - 3, x1 - x0, lo)


def vbeam(im, x, y, w, h, ramp=STEEL, cap=True):
    """Vertical column: lit from the left."""
    mid, hi, lo = ramp
    rect(im, x, y, w, h, 'k')
    y0, y1 = (y + 1, y + h - 1) if cap else (y, y + h)
    rect(im, x + 1, y0, w - 2, y1 - y0, mid)
    if w >= 5: vl(im, x + 2, y0, y1 - y0, hi)
    elif w == 4: vl(im, x + 1, y0, y1 - y0, hi)
    if w >= 4: vl(im, x + w - 2, y0, y1 - y0, lo)
    if w >= 8: vl(im, x + w - 3, y0, y1 - y0, lo)


def rivet(im, x, y, lo='s'):
    px(im, x, y, 'w'); px(im, x + 1, y, lo); px(im, x, y + 1, lo); px(im, x + 1, y + 1, 'k')


def bolt(im, x, y):
    """1 px rivet: a dark dot with a light one above-left is too big at this size; one dark px reads as a rivet."""
    px(im, x, y, 'k')


def plate(im, x, y, w, h, ramp=STEEL, rivets=True, outline=True):
    """Beveled plate: light top/left line, dark bottom/right line, corner rivets."""
    mid, hi, lo = ramp
    if outline: rect(im, x, y, w, h, 'k'); x += 1; y += 1; w -= 2; h -= 2
    rect(im, x, y, w, h, mid)
    hl(im, x, y, w, hi); vl(im, x, y, h, hi)
    hl(im, x, y + h - 1, w, lo); vl(im, x + w - 1, y, h, lo)
    if rivets and w >= 8 and h >= 8:
        for bx, by in ((x + 2, y + 2), (x + w - 3, y + 2), (x + 2, y + h - 3), (x + w - 3, y + h - 3)): bolt(im, bx, by)


def planks_h(im, x, y, w, h, seed=0, ph=4):
    """Cut-lumber inlay, planks lying flat: c top line, o face, m seam; staggered butt joints."""
    r = rng(seed)
    for i, yy in enumerate(range(y, y + h, ph)):
        hh = min(ph, y + h - yy)
        rect(im, x, yy, w, hh, 'o'); hl(im, x, yy, w, 'c')
        if hh >= 3: hl(im, x, yy + hh - 1, w, 'm')
        off = (5 if i % 2 else 13) + r.randrange(3)
        for xx in range(x + off % 16, x + w, 16): vl(im, xx, yy, hh, 'm')
        gx = x + r.randrange(max(1, w - 4))
        if hh >= 4 and w > 8: hl(im, gx, yy + 2, 3, 'm')


def planks_v(im, x, y, w, h, seed=0, pw=4):
    """Cut-lumber inlay, planks standing: c lit edge, o face, m seam."""
    r = rng(seed)
    for i, xx in enumerate(range(x, x + w, pw)):
        ww = min(pw, x + w - xx)
        rect(im, xx, y, ww, h, 'o'); vl(im, xx, y, h, 'c')
        if ww >= 3: vl(im, xx + ww - 1, y, h, 'm')
        if ww >= 4 and h > 10:
            gy = y + 2 + r.randrange(max(1, h - 7)); vl(im, xx + 2, gy, 3, 'm')
    hl(im, x, y, w, 'm')                                        # shadow cast by the frame above: depth


def light_strip(im, x, y, w, on=True, col=('L', 'a')):
    """A cyan light strip 4 px high: steel channel with lamp segments of 6 px."""
    rect(im, x, y, w, 4, 'k')
    for xx in range(x + 1, x + w - 1, 7):
        ww = min(6, x + w - 1 - xx)
        if on:
            rect(im, xx, y + 1, ww, 2, col[0]); hl(im, xx, y + 1, max(1, ww - 2), col[1])
        else:
            rect(im, xx, y + 1, ww, 2, 'b')


def hazard(im, x, y, w, h=3, a='y', b='k'):
    for yy in range(h):
        for xx in range(w): px(im, x + xx, y + yy, a if ((xx + yy) // 2) % 2 == 0 else b)


def disc(im, cx, cy, r, c):
    """Filled circle centred between pixels: covers cx-r .. cx+r-1."""
    for yy in range(-r, r):
        for xx in range(-r, r):
            if (xx + .5) ** 2 + (yy + .5) ** 2 <= r * r - (.3 if r > 2 else 0): px(im, cx + xx, cy + yy, c)


def ring(im, cx, cy, r, c, th=1):
    for yy in range(-r, r):
        for xx in range(-r, r):
            d = (xx + .5) ** 2 + (yy + .5) ** 2
            if (r - th) ** 2 - .3 < d <= r * r - .3: px(im, cx + xx, cy + yy, c)


def wheel(im, cx, cy, r, ramp=STEEL, hub='y'):
    """A roller / pulley: black rim, lit upper-left, dark lower-right, brass hub."""
    mid, hi, lo = ramp
    disc(im, cx, cy, r, 'k'); disc(im, cx, cy, r - 1, mid)
    for yy in range(-r, r):
        for xx in range(-r, r):
            d = (xx + .5) ** 2 + (yy + .5) ** 2
            if (r - 2) ** 2 - .3 < d <= (r - 1) ** 2 - .3:
                px(im, cx + xx, cy + yy, hi if xx + yy < -1 else (lo if xx + yy > 0 else mid))
    if r >= 3:
        rect(im, cx - 1, cy - 1, 2, 2, hub); px(im, cx, cy, 'k')


# ------------------------------------------------------------------ nature tiles
def soil_tile(seed=0):
    """Bank soil, 16x16, repeats: rounded clods in a brick bond (m lit cap, d body, black joints): chunky, calm,
    3 colors."""
    rows = ["kdddddddkddddddd",
            "dmmmmmddkdmmmmdd",
            "dmmddddddkmdddddd"[:16],
            "ddddddddkddddddd",
            "dddddddkkddddddd",
            "kdddddkkkkdddddk",
            "kkkkkkkddkkkkkkk",
            "ddddkddddddkdddd",
            "mmddkdmmmmddkdmm",
            "ddddkdmdddddkdmd",
            "ddddkdddddddkddd",
            "dddkkddddddkkddd",
            "ddkkkkddddkkkkdd",
            "kkkddkkkkkkddkkk",
            "kdddddddkddddddd",
            "kdddddddkddddddd"]
    return art(rows)


SOIL = soil_tile()


def grass_top(seed=0):
    """Grass cap, 16x8: l blades over G, g underside teeth into the soil."""
    rows = ["l.l..ll..l.l..l.",
            "lllllGlllllGllll",
            "GlGGGGGlGGGGGGlG",
            "GGGGGGGGGGGGGGGG",
            "gGGgGGGgGGgGGGgG",
            "ggkggGggkgggGggk",
            "gkkkgggkkkgkggkk",
            "kkkkkgkkkkkkkgkk"]
    return art(rows)


GRASS = grass_top()


def bank(im, x0, x1, y, bottom=H, left_edge=False, right_edge=False):
    """A soil bank from x0 to x1 (tile cols), grass on top (its blades stand 1 px above y)."""
    for ty in range(y, bottom, 16):
        for tx in range(x0, x1, 16): put(im, SOIL, tx, ty)
    for tx in range(x0, x1, 16): put(im, GRASS, tx, y - 1)
    if left_edge: vl(im, x0, y + 1, bottom - y, 'k'); vl(im, x0 + 1, y + 3, bottom - y, 'd')
    if right_edge: vl(im, x1 - 1, y + 1, bottom - y, 'k'); vl(im, x1 - 2, y + 3, bottom - y, 'd')


def trunk_tile(w=32, seed=0):
    """Living trunk, w x 32, repeats: a cylinder (o lit band, m body, wide d shade side, black outline) with bark
    as broken vertical furrows: dashes of 5-11 px, each with a lit left lip, so the bark has relief."""
    t = new(w, 32)
    r = rng(seed)
    rect(t, 0, 0, w, 32, 'k')
    lit = max(2, w // 8); shade = w - max(5, w * 3 // 8)
    for xx in range(1, w - 1):
        vl(t, xx, 0, 32, 'o' if 2 <= xx <= lit + 1 else ('d' if xx >= shade else 'm'))
    for col, gx in enumerate(range(lit + 4, w - 3, 4)):
        gc = 'k' if gx >= shade else 'd'
        ec = 'm' if gx >= shade else 'o'
        y = r.randrange(12)
        while y < 32 + 12:
            ln = 5 + r.randrange(7)
            for yy in range(y, y + ln):
                px(t, gx, yy % 32, gc)
                if 1 <= yy - y < ln - 1 and col % 2 == 0 and gx + 1 < shade + 4: px(t, gx + 1, yy % 32, ec)
            y += ln + 4 + r.randrange(8)
    for i in range(3):
        y = r.randrange(32); vl(t, 2, y, 4, 'c')                # glints on the lit band
        vl(t, lit + 1, (y + 13) % 32, 5, 'm')
    return t


def shade_band(im, x, y, w, h, step=True):
    """A cast shadow: one tone darker inside the box (c>o>m>d>k, w>S>s), with a stepped lower edge."""
    mp = {RGB['c']: RGB['o'], RGB['o']: RGB['m'], RGB['m']: RGB['d'], RGB['d']: RGB['k'],
          RGB['w']: RGB['S'], RGB['S']: RGB['s'], RGB['L']: RGB['B'], RGB['B']: RGB['b']}
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            if step and yy >= y + h - 2 and (xx // 2) % 2 == 0: continue
            if 0 <= xx < im.width and 0 <= yy < im.height:
                p = im.getpixel((xx, yy))
                if p in mp: im.putpixel((xx, yy), mp[p])


def trunk(im, x, y0, y1, w=32, seed=0, flare=True):
    t = trunk_tile(w, seed)
    for yy in range(y0, y1, 32):
        hh = min(32, y1 - yy); put(im, t.crop((0, 0, w, hh)), x, yy)
    if flare:
        # buttress roots: two stepped wedges, shaded like the trunk
        for i in range(10):
            ww = 1 + (i * i) // 12
            yy = y1 - 10 + i
            hl(im, x - ww, yy, ww + 1, 'o'); px(im, x - ww - 1, yy, 'k'); px(im, x - ww, yy, 'm') if i < 9 else None
            hl(im, x + w - 1, yy, ww + 1, 'd'); px(im, x + w + ww, yy, 'k')


LEAF = art(["..kkkk....kkkk..",
            ".kllllk..kllllk.",
            "klllGGGkklGlGGGk",
            "klGGGGGkklGGGGGk",
            "kGGGGGgkkGGGGGgk",
            "kkGGggkkkkGGggkk",
            "kk.kkkkllkkkkkll",
            "lk..kllllllkklll",
            "GGkklGlGGGGGklGG",
            "GGkklGGGGGGGkGGG",
            "GgkkGGGGGGGgkGGG",
            "gkkkkGGGgggkkkGg",
            "kk..kkkkkkkk.kkk",
            "................",
            "................",
            "................"])


def leaf_tile():
    """Canopy fill 16x12: two staggered rows of rounded leaf clumps (l lit cap, G body, g underside)."""
    return LEAF.crop((0, 0, 16, 12))


def canopy(im, x0, x1, y0, rows, seed=0, back=True, ragged=True):
    """Canopy from 8x6 leaf clumps in staggered rows: lit clumps on top, plain in the middle, shaded at the
    bottom (volume), then a dark back fringe with lobes and hanging moss threads."""
    r = rng(seed)
    lit = art(["..kkkk..", ".kllllk.", "kllllGGk", "kllGGGGk", "kGGGGGgk", "kkGGggkk"])
    mid = art(["..kkkk..", ".kllllk.", "klGGGGGk", "kGGGGGGk", "kGGGGggk", "kkggggkk"])
    low = art(["..kkkk..", ".kGGGGk.", "kGGGGggk", "kGGggggk", "kGgggggk", "kkggggkk"])
    dark = art(["..kkkk..", ".kggggk.", "kggggggk", "kggggggk", "kggggggk", ".kkggkk."])
    bottom = y0 + rows * 6
    if back:
        for xx in range(x0 - 4, x1 + 4, 8):
            dy = r.choice((0, 0, 4, 4, 8))
            rect(im, xx, bottom - 2, 8, dy + 2, 'g'); put(im, dark, xx, bottom + dy - 2)
            if r.random() < .3:
                mh = 4 + r.randrange(10)                        # hanging moss: a thread with a lit tip
                vl(im, xx + 3, bottom + dy + 4, mh, 'g'); px(im, xx + 3, bottom + dy + 4 + mh, 'G')
    rect(im, x0, y0, x1 - x0, rows * 6 - 2, 'g')
    for j in range(rows):
        off = 0 if j % 2 == 0 else 4
        for xx in range(x0 - off, x1, 8):
            if ragged and j == rows - 1 and r.random() < .3: continue
            q = r.random()
            c = (lit if q < .7 else mid) if j < rows - 2 else ((mid if q < .6 else low) if j == rows - 2 else low)
            put(im, c, xx, y0 + j * 6)


def fern(seed=0, big=False):
    """A bayou fern 16x12 / 24x16: arched fronds, l tips over G, on black."""
    rows = ["......l.........",
            "..ll..Gl...ll...",
            ".lGGl.GG..lGGl..",
            "lG..Gl.G.lG..Gl.",
            "G...kGlGlGk...G.",
            "..ll.kGGGk.ll...",
            ".lGGl.GGG.lGGl..",
            "lG.kGlkGklGk.Gl.",
            "G...kGGGGGk...G.",
            ".....kGgGk......",
            "......ggg......."]
    return art(rows)


def tall_grass(im, x0, x1, y, seed=0):
    """Grass blades standing behind a ground line: 1 px blades, l tips, in tufts."""
    r = rng(seed)
    x = x0
    while x < x1:
        n = 2 + r.randrange(3)
        for i in range(n):
            hh = 3 + r.randrange(6); xx = x + i * 2
            if xx >= x1: break
            vl(im, xx, y - hh, hh, 'G'); px(im, xx, y - hh, 'l')
            if hh > 5: px(im, xx + (1 if i % 2 else -1), y - hh + 1, 'l')
        x += n * 2 + 2 + r.randrange(7)


def far_trunks(im, y0, y1, seed=0, cols=None, lights=False):
    """Far layer: cypress trunks t with a T lit edge, between black; optional far facility lights."""
    r = rng(seed)
    xs = cols or [8, 44, 70, 112, 150, 186, 226]
    for i, x in enumerate(xs):
        w = (10, 6, 14, 8)[i % 4]
        rect(im, x, y0, w, y1 - y0, 't'); vl(im, x + 1, y0, y1 - y0, 'T')
        for yy in range(y0 + r.randrange(12), y1, 14 + r.randrange(6)): hl(im, x + 3, yy, w - 5, 'k')   # bark seams
        for k in range(5): hl(im, x - k, y1 - 5 + k, w + 2 * k, 't')                                    # flare


def mist(im, y, h, seed=0):
    """A band of mist: T bars with stepped ends (no dither finer than 1 NES px), thinning upward."""
    r = rng(seed)
    rect(im, 0, y + h - 4, W, 4, 'T')
    for row, yy in enumerate(range(y + h - 6, y, -2)):
        x = -r.randrange(20)
        while x < W:
            ln = max(6, 44 - row * 5 + r.randrange(24)); gap = 4 + row * 6 + r.randrange(12)
            hl(im, x, yy, ln, 'T'); x += ln + gap


def reeds(im, x, y, n=3, seed=0):
    r = rng(seed)
    for i in range(n):
        hh = 5 + r.randrange(6); xx = x + i * 3 + r.randrange(2)
        vl(im, xx, y - hh, hh, 'G'); px(im, xx, y - hh, 'l')
        if r.random() < .5: rect(im, xx, y - hh - 2, 1, 3, 'd')            # cattail head


# ------------------------------------------------------------------ steel-and-wood structure tiles
def deck_tile(seed=0):
    """Walkway, 16x16, repeats: wood deck (rows 0-4) on a steel girder with slot cut-outs (rows 5-15).
    Row 0 is the outline the feet stand on."""
    t = new(16, 16)
    hl(t, 0, 0, 16, 'k')
    hl(t, 0, 1, 16, 'c'); hl(t, 0, 2, 16, 'o'); hl(t, 0, 3, 16, 'm')
    for xx in (7, 15): vl(t, xx, 1, 3, 'm' if xx == 7 else 'k')            # plank ends
    hl(t, 0, 4, 16, 'k')
    hl(t, 0, 5, 16, 'S'); hl(t, 0, 6, 16, 'w'); hl(t, 0, 7, 16, 'S')       # top flange
    rect(t, 0, 8, 16, 5, 's')                                              # web
    rect(t, 3, 9, 9, 3, 'k'); px(t, 3, 9, 's'); px(t, 11, 9, 's'); px(t, 3, 11, 's'); px(t, 11, 11, 's')   # slot
    hl(t, 4, 12, 7, 'S')                                                   # lit lower lip of the slot
    px(t, 14, 10, 'k'); px(t, 14, 9, 'S')                                  # rivet between slots
    hl(t, 0, 13, 16, 'S'); hl(t, 0, 14, 16, 's'); hl(t, 0, 15, 16, 'k')    # bottom flange
    return t


def deck_end(right=False):
    """End cap of the walkway: a steel shoe with a rivet and a red end mark."""
    t = deck_tile()
    rect(t, 0, 0, 5, 16, 'k'); rect(t, 1, 1, 3, 14, 'S'); vl(t, 1, 1, 14, 'w'); vl(t, 3, 1, 14, 's')
    rect(t, 1, 6, 3, 3, 'R'); hl(t, 1, 9, 3, 'r')
    return flip(t) if right else t


def deck(im, x, y, w, ends=(True, True)):
    for xx in range(x, x + w, 16): put(im, deck_tile(), xx, y)
    if ends[0]: put(im, deck_end().crop((0, 0, 5, 16)), x, y)
    if ends[1]: put(im, deck_end(True).crop((11, 0, 16, 16)), x + w - 5, y)


def deck_thin_tile():
    """Bridge / thin walkway, 16x8: wood deck on a steel channel."""
    t = new(16, 8)
    hl(t, 0, 0, 16, 'k')
    hl(t, 0, 1, 16, 'c'); hl(t, 0, 2, 16, 'o'); hl(t, 0, 3, 16, 'm')
    vl(t, 7, 1, 3, 'm'); vl(t, 15, 1, 3, 'k')
    hl(t, 0, 4, 16, 'k'); hl(t, 0, 5, 16, 'w'); hl(t, 0, 6, 16, 's'); hl(t, 0, 7, 16, 'k')
    px(t, 3, 6, 'k'); px(t, 11, 6, 'k')
    return t


def deck_thin(im, x, y, w):
    for xx in range(x, x + w, 16): put(im, deck_thin_tile(), xx, y)
    for ex in (x, x + w - 3):
        rect(im, ex, y, 3, 8, 'k'); vl(im, ex + 1, y + 1, 6, 'S'); px(im, ex + 1, y + 1, 'w')


def truss_tile():
    """Open girder truss under a bridge, 16x8: chords with a zigzag of struts (black gaps show the far layer)."""
    t = new(16, 8)
    for i in range(8):
        px(t, i, 7 - i, 'S'); px(t, i + 1, 7 - i, 's')
        px(t, 15 - i, 7 - i, 'S'); px(t, 14 - i, 7 - i, 's')
    hl(t, 0, 7, 16, 'k'); hl(t, 0, 6, 16, 's'); hl(t, 0, 5, 16, 'S')
    return t


def pier_tile():
    """Stilt leg, 16x16, repeats: a round steel column 8 wide with a bolted flange joint every 16 px."""
    t = new(16, 16)
    vbeam(t, 4, 0, 8, 16, cap=False)
    rect(t, 2, 0, 12, 5, 'k'); rect(t, 3, 1, 10, 3, 'S'); hl(t, 3, 1, 10, 'w'); hl(t, 3, 3, 10, 's')
    px(t, 4, 2, 'k'); px(t, 11, 2, 'k')
    return t


def pier(im, x, y0, y1, foot=True):
    """A stilt leg from y0 down to y1; the flange joints sit on the tile grid of the leg."""
    for yy in range(y0, y1, 16):
        hh = min(16, y1 - yy); put(im, pier_tile().crop((0, 0, 16, hh)), x, yy)
    if foot:                                                    # a blue painted boot where the leg meets mud / ground
        rect(im, x + 1, y1 - 6, 14, 6, 'k'); rect(im, x + 2, y1 - 5, 12, 5, 'B'); hl(im, x + 2, y1 - 5, 12, 'L')
        hl(im, x + 2, y1 - 1, 12, 'b'); vl(im, x + 13, y1 - 5, 5, 'b')


def brace(im, x, y, n, right=True):
    """Knee brace: a 45-degree steel strut n px long, 4 px thick, stepped (never rotated)."""
    for i in range(n):
        xx = x + i if right else x - i
        for j, c in enumerate('kwSSsk'): px(im, xx, y + i - 1 + j, c)


def gusset(n=16, right=True):
    """Gusset bracket n x n: a steel triangle plate under a cantilever deck, with a round lightening hole and
    rivets. `right`: the vertical edge (against the trunk / post) is on the right."""
    t = new(n, n)
    for yy in range(n):
        x0 = yy
        if x0 >= n: break
        hl(t, x0, yy, n - x0, 'S'); px(t, x0, yy, 'k')
        if x0 + 1 < n: px(t, x0 + 1, yy, 'w')
    hl(t, 0, 0, n, 'k'); hl(t, 2, 1, n - 3, 'w'); vl(t, n - 1, 0, n, 'k'); vl(t, n - 2, 2, n - 3, 's')
    c = n * 5 // 8
    disc(t, c + 1, n - c - 1, max(2, n // 6), 'k')
    px(t, n - 4, 3, 'k'); px(t, n - 4, n - 5, 'k') if n > 10 else None; px(t, 5, 3, 'k')
    return t if right else flip(t)


def wall_tile(seed=0, kind='v'):
    """Wood-panel wall, 16x16, repeats: a steel frame (top rail + left post, mitred by a rivet) around a
    standing-plank inlay that sits 1 px behind the frame."""
    t = new(16, 16, 'k')
    if kind == 'v': planks_v(t, 3, 3, 13, 13, seed)
    else: planks_h(t, 3, 3, 13, 13, seed)
    rect(t, 0, 0, 16, 2, 'S'); hl(t, 0, 0, 16, 'w'); hl(t, 0, 1, 16, 's')
    rect(t, 0, 0, 2, 16, 'S'); vl(t, 0, 0, 16, 'w'); vl(t, 1, 2, 14, 's')
    px(t, 0, 0, 'w'); px(t, 1, 1, 'k')
    hl(t, 2, 2, 14, 'k'); vl(t, 2, 2, 14, 'k')
    return t


def wall(im, x, y, cols, rows, seed=0, kind='v'):
    for j in range(rows):
        for i in range(cols): put(im, wall_tile(seed + i * 7 + j * 3, kind), x + i * 16, y + j * 16)
    vl(im, x + cols * 16, y, rows * 16, 'k') if x + cols * 16 < im.width else None


def post_tile():
    """Frame post 16 wide: two flanges and a web with rivets (an I-column seen from the side)."""
    t = new(16, 16)
    vbeam(t, 2, 0, 12, 16, cap=False)
    rect(t, 6, 0, 4, 16, 's'); vl(t, 5, 0, 16, 'k'); vl(t, 10, 0, 16, 'k')
    px(t, 7, 3, 'k'); px(t, 7, 11, 'k'); px(t, 8, 3, 'S'); px(t, 8, 11, 'S')
    return t


def beam_tile():
    """Frame beam 16x16 -> uses rows 0..7: a box girder with rivets every 8 px."""
    t = new(16, 8)
    hbeam(t, 0, 0, 16, 8, cap=False)
    for xx in (3, 11): px(t, xx, 4, 'k'); px(t, xx, 3, 's')
    return t


def beam(im, x, y, w):
    for xx in range(x, x + w, 16): put(im, beam_tile().crop((0, 0, min(16, x + w - xx), 8)), xx, y)
    vl(im, x, y, 8, 'k'); vl(im, x + w - 1, y, 8, 'k')


def post(im, x, y, h):
    for yy in range(y, y + h, 16): put(im, post_tile().crop((0, 0, 16, min(16, y + h - yy))), x, yy)


def vent_tile():
    t = new(16, 16)
    plate(t, 0, 0, 16, 16)
    for yy in (4, 7, 10): rect(t, 4, yy, 8, 2, 'k'); hl(t, 4, yy + 1, 8, 's')
    return t


def gauge_tile():
    """Brass gauge on a steel plate."""
    t = new(16, 16)
    plate(t, 0, 0, 16, 16)
    disc(t, 8, 8, 5, 'k'); disc(t, 8, 8, 4, 'y'); disc(t, 8, 8, 3, 'c')
    px(t, 8, 8, 'k'); px(t, 9, 7, 'R'); px(t, 10, 6, 'R')
    px(t, 5, 7, 'm'); px(t, 7, 5, 'm')
    return t


def screen_tile(kind=0, frame=0):
    """Blue monitor in a steel bezel: 0 = waveform, 1 = bar graph, 2 = tree icon + count."""
    t = new(16, 16)
    plate(t, 0, 0, 16, 16, rivets=False)
    rect(t, 2, 2, 12, 9, 'k'); rect(t, 3, 3, 10, 7, 'b')
    if kind == 0:
        pts = [5, 5, 4, 3, 5, 7, 8, 6, 5, 5]
        pts = pts[frame % 10:] + pts[:frame % 10]
        for i, yy in enumerate(pts): px(t, 3 + i, yy + 1, 'L')
    elif kind == 1:
        for i, hh in enumerate((3, 5, 2, 6, 4)):
            hh = max(1, (hh + frame * (i % 2 * 2 - 1)) % 7)
            rect(t, 3 + i * 2, 10 - hh, 1, hh, 'L')
    else:
        px(t, 5, 4, 'l'); hl(t, 4, 5, 3, 'l'); hl(t, 4, 6, 3, 'G'); px(t, 5, 7, 'o'); px(t, 5, 8, 'o')
        hl(t, 9, 4, 3, 'L'); px(t, 11, 5, 'L'); hl(t, 9, 6, 3, 'L'); px(t, 9, 7, 'L'); hl(t, 9, 8, 3, 'L')
    px(t, 3, 3, 'a')
    px(t, 3, 12, 'R' if frame % 2 == 0 else 'r'); px(t, 5, 12, 'y'); px(t, 7, 12, 'l')
    hl(t, 10, 12, 3, 'k')
    return t


def light_tile(on=True):
    """Light-strip rail, 16x8: a steel rail carrying two cyan lamp segments."""
    t = new(16, 8)
    hbeam(t, 0, 0, 16, 8, cap=False)
    light_strip(t, 0, 2, 16, on)
    hl(t, 0, 1, 16, 'w')
    return t


# ------------------------------------------------------------------ tree fittings
def collar(im, x, y, w=32, on=True, pod=None):
    """Tree collar: a steel band 10 px high that stands 2 px proud of the trunk on both sides, a cyan light strip
    in its face, bolted lugs at the ends. pod='r'/'l' adds the sensor pod."""
    X = x - 2; ww = w + 4
    rect(im, X, y, ww, 10, 'k')
    rect(im, X + 1, y + 1, ww - 2, 8, 'S'); hl(im, X + 1, y + 1, ww - 2, 'w')
    hl(im, X + 1, y + 8, ww - 2, 's'); rect(im, x + w - 8, y + 2, 9, 6, 's'); hl(im, x + w - 8, y + 1, 9, 'S')
    light_strip(im, X + 6, y + 3, ww - 16, on)
    for bx in (X + 3, X + ww - 4): px(im, bx, y + 4, 'k'); px(im, bx, y + 5, 'k')
    hl(im, x, y + 10, w, 'k'); hl(im, x + 1, y + 11, w - 2, 'd')           # cast shadow on the bark
    if pod: sensor_pod(im, x + w + 1 if pod == 'r' else x - 13, y - 3, left=(pod == 'l'), on=on)


def sensor_pod(im, x, y, left=False, on=True):
    """Sensor pod 12x14: a blue painted housing on a steel lug, a round lens, a stub antenna."""
    p = new(12, 16)
    rect(p, 0, 7, 3, 4, 'k'); rect(p, 0, 8, 2, 2, 'S')                     # lug to the collar
    rect(p, 2, 3, 10, 12, 'k'); rect(p, 3, 4, 8, 10, 'B'); hl(p, 3, 4, 8, 'L'); vl(p, 3, 4, 10, 'L')
    hl(p, 4, 13, 7, 'b'); vl(p, 10, 5, 9, 'b')
    disc(p, 7, 9, 3, 'k'); disc(p, 7, 9, 2, 'R' if on else 'r'); px(p, 6, 8, 'w')
    vl(p, 8, 0, 3, 'k'); px(p, 8, 0, 'y')
    put(im, flip(p) if left else p, x, y)


def access_panel(frame=0, kind=0):
    """Trunk access panel 16x24: a bolted steel bezel set into the bark, a blue screen, three keys, a vent."""
    t = new(16, 24)
    plate(t, 0, 0, 16, 24)
    rect(t, 2, 3, 12, 10, 'k'); rect(t, 3, 4, 10, 8, 'b')
    if kind == 0:
        pts = [4, 4, 3, 1, 4, 6, 5, 4, 4, 4]
        pts = pts[frame % 10:] + pts[:frame % 10]
        for i, yy in enumerate(pts): px(t, 3 + i, 4 + yy, 'L')
    else:
        px(t, 5, 5, 'l'); hl(t, 4, 6, 3, 'l'); hl(t, 4, 7, 3, 'G'); vl(t, 5, 8, 3, 'o')
        for i, hh in enumerate((2, 4, 5)): rect(t, 9 + i * 1, 11 - hh, 1, hh, 'L')
    px(t, 3, 4, 'a'); px(t, 4, 4, 'a')
    for i, c in enumerate(('R', 'y', 'l')):
        rect(t, 3 + i * 4, 15, 3, 3, 'k'); rect(t, 3 + i * 4, 15, 2, 2, c)
    hl(t, 4, 20, 8, 'k'); hl(t, 4, 21, 8, 's')
    return t


def cable_tray_h(w, seed=0):
    """Cable tray 8 px high: a steel channel; the decorative cables (v green, b blue: dark, no shine) lie in it,
    clamped every 16 px by a steel strap."""
    t = new(w, 8)
    rect(t, 0, 0, w, 8, 'k')
    hl(t, 0, 1, w, 'S'); hl(t, 0, 2, w, 'k')
    hl(t, 0, 3, w, 'v'); hl(t, 0, 4, w, 'b')
    hl(t, 0, 5, w, 'k'); hl(t, 0, 6, w, 's')
    for xx in range(6, w, 16):
        rect(t, xx - 1, 0, 5, 8, 'k'); rect(t, xx, 1, 3, 6, 'S'); vl(t, xx, 1, 6, 'w'); px(t, xx + 1, 4, 'k')
    return t


def cable_tray_v(h):
    t = cable_tray_h(h)
    return t.transpose(Image.ROTATE_270)                        # a 90-degree turn of an unshaded pattern


def tray_elbow():
    """8x8 junction box where trays turn or meet a fitting."""
    t = new(8, 8)
    plate(t, 0, 0, 8, 8, rivets=False); px(t, 3, 3, 'k'); px(t, 4, 4, 'k')
    return t


def nest_pod(bird=None, on=True, num=3):
    """MockingByte nest module, 32x28: a sleek capsule on a bolted lug. Steel shell with a blue painted brow,
    an open bay with a wood-chip tray (the bird sits here), a cyan status strip, a perch bar, a stub antenna."""
    t = new(32, 30)
    # shell: rounded box 28x22 at (2, 4)
    rect(t, 4, 4, 24, 22, 'k'); rect(t, 2, 6, 28, 18, 'k'); rect(t, 3, 5, 26, 20, 'k')
    rect(t, 4, 5, 24, 20, 'S'); rect(t, 3, 6, 26, 18, 'S')
    hl(t, 5, 5, 22, 'w'); vl(t, 3, 7, 14, 'w')
    hl(t, 5, 24, 22, 's'); rect(t, 27, 8, 2, 16, 's'); hl(t, 4, 23, 24, 's')
    # blue painted brow with the strip light
    rect(t, 4, 6, 24, 5, 'B'); hl(t, 4, 6, 24, 'L'); hl(t, 4, 10, 24, 'b'); hl(t, 3, 11, 26, 'k')
    light_strip(t, 8, 7, 16, on)
    # bay
    rect(t, 5, 12, 22, 11, 'k')
    hl(t, 6, 21, 20, 'm'); hl(t, 6, 22, 20, 'd')                          # wood-chip tray
    for xx in (7, 11, 14, 18, 22): px(t, xx, 20, 'o'); px(t, xx + 1, 21, 'o')
    vl(t, 26, 13, 9, 's')
    # perch bar + antenna + lug marks
    rect(t, 8, 27, 16, 3, 'k'); hl(t, 9, 28, 14, 'y'); px(t, 9, 28, 'c')
    for sx in (11, 20): rect(t, sx - 1, 25, 3, 3, 'k'); vl(t, sx, 25, 2, 'S')
    vl(t, 24, 0, 5, 'k'); px(t, 24, 0, 'R' if on else 'r'); px(t, 23, 1, 'k'); px(t, 25, 1, 'k')
    if bird is not None: put(t, bird, 6, 12)
    return t


def bird_asleep():
    """The real MockingByte 'sleep' frame, bird only (rows 8-15; the twig nest below is left out: the pod's tray
    replaces it)."""
    b = game('Enemies1/MockingByte/sleep.png').crop((0, 8, 21, 16))
    return b


def pod_arm(im, x, y, w, left=True):
    """The mount of a pod: a steel tube from the trunk with a bolted flange at the trunk end."""
    hbeam(im, x, y, w, 6, cap=False)
    fx = x if left else x + w - 4
    rect(im, fx, y - 3, 4, 12, 'k'); rect(im, fx + 1, y - 2, 2, 10, 'S'); vl(im, fx + 1, y - 2, 10, 'w')
    px(im, fx + 2, y - 1, 'k'); px(im, fx + 2, y + 6, 'k')


def vine_bracket():
    """Climbable vine top, 16x16 (replaces vine_r4 'top'): a steel clamp that hugs the limb above (rows 0-3), a
    pulley sheave with a brass hub in a blue fork (rows 3-11), then the twisted pair on vine_r4's column
    (x 4..10) for rows 12-15, so m1..m5 join unchanged."""
    v = draft('vine_r4/1x/m1/idle.png', (0, 0, 16, 16))
    t = new(16, 16)
    put(t, v.crop((4, 12, 11, 16)), 4, 12)
    rect(t, 1, 0, 14, 4, 'k'); rect(t, 2, 0, 12, 3, 'S'); hl(t, 2, 0, 12, 'w'); hl(t, 2, 2, 12, 's')
    px(t, 3, 1, 'k'); px(t, 12, 1, 'k')
    rect(t, 2, 4, 12, 8, 'k')                                               # fork
    rect(t, 3, 4, 2, 7, 'B'); vl(t, 3, 4, 7, 'L'); rect(t, 11, 4, 2, 7, 'B'); vl(t, 12, 4, 7, 'b')
    wheel(t, 8, 7, 4)
    return t


STUMP = art(["....kkkkkkkkkkkkkkkk....",
             "..kkcccccccccccccccckk..",
             ".kccccoooooooooocccccck.",
             ".kcccoccccccccccoccccok.",
             ".kkcccoooooooooocccookk.",
             ".kokkccccccccccccookkdk.",
             ".koomkkkkkkkkkkkkkkdddk.",
             ".koommmdmmmmmdmmmmddddk.",
             ".kwwSSSSSSSSSSSSSSssssk.",
             ".kkkkkkkkkkkkkkkkkkkkkk.",
             ".koommmdmmmmmdmmmmddddk.",
             ".koommmdmmmmmdmmmmddddk.",
             "kooommmmdmmmmmdmmmmddddk",
             "kkkkkkkkkkkkkkkkkkkkkkkk"])


def stump_planter(on=True):
    """A clean-cut stump (ringed face, bark sides, one steel hoop) carrying a planter pod: a blue painted cup
    with a strip light, on a steel saucer, with a sapling. 24x26."""
    t = new(24, 26)
    put(t, STUMP, 0, 12)
    rect(t, 6, 5, 12, 8, 'k'); rect(t, 7, 6, 10, 6, 'B'); hl(t, 7, 6, 10, 'L'); hl(t, 7, 11, 10, 'b'); vl(t, 16, 7, 5, 'b')
    rect(t, 8, 8, 7, 2, 'L' if on else 'b')
    if on: hl(t, 8, 8, 4, 'a')
    rect(t, 4, 12, 16, 3, 'k'); hl(t, 5, 13, 14, 'S'); hl(t, 5, 13, 4, 'w'); hl(t, 15, 13, 4, 's')
    hl(t, 5, 4, 14, 'k'); hl(t, 6, 4, 12, 'S'); px(t, 6, 4, 'w'); hl(t, 6, 3, 12, 'k')
    vl(t, 11, 0, 3, 'G'); px(t, 12, 2, 'G')
    rect(t, 8, 0, 3, 2, 'l'); px(t, 8, 1, 'G'); rect(t, 13, 0, 3, 2, 'l'); px(t, 15, 1, 'G')
    return t


KNEE = art(['.kk.', 'komk', 'komk', 'kommk', 'kommk', 'koomdk'])


def sensor_post(on=True):
    """Sensor post 16x48: a slim steel mast on a bolted foot, a blue head with a lens and a small dish."""
    t = new(16, 48)
    vbeam(t, 6, 12, 4, 34, cap=False)
    rect(t, 2, 43, 12, 5, 'k'); rect(t, 3, 44, 10, 3, 'S'); hl(t, 3, 44, 10, 'w'); hl(t, 3, 46, 10, 's')
    px(t, 4, 45, 'k'); px(t, 11, 45, 'k')
    rect(t, 5, 26, 6, 3, 'k'); hl(t, 6, 27, 4, 'y')                         # brass band
    rect(t, 2, 4, 12, 10, 'k'); rect(t, 3, 5, 10, 8, 'B'); hl(t, 3, 5, 10, 'L'); hl(t, 3, 12, 10, 'b')
    vl(t, 12, 6, 7, 'b')
    disc(t, 8, 9, 3, 'k'); disc(t, 8, 9, 2, 'R' if on else 'r'); px(t, 7, 8, 'w')
    vl(t, 4, 0, 4, 'k'); px(t, 4, 0, 'y'); hl(t, 9, 3, 4, 'k'); hl(t, 10, 2, 2, 'S'); px(t, 13, 2, 'k'); px(t, 8, 2, 'k')
    return t


def beacon(on=True, arrow=True):
    """Trail beacon 16x32: a short striped post, an arrow display, an amber lamp under a steel cap."""
    t = new(16, 32)
    vbeam(t, 5, 14, 6, 17, cap=False)
    hazard(t, 6, 22, 4, 4)
    rect(t, 2, 27, 12, 5, 'k'); rect(t, 3, 28, 10, 3, 'S'); hl(t, 3, 28, 10, 'w'); hl(t, 3, 30, 10, 's')
    # display
    rect(t, 0, 6, 16, 10, 'k'); rect(t, 1, 7, 14, 8, 'S'); hl(t, 1, 7, 14, 'w'); hl(t, 1, 14, 14, 's')
    rect(t, 2, 8, 12, 6, 'b')
    if arrow:
        hl(t, 4, 10, 7, 'L'); hl(t, 4, 11, 7, 'L'); px(t, 9, 9, 'L'); px(t, 9, 12, 'L'); px(t, 11, 10, 'a'); px(t, 11, 11, 'L')
        px(t, 10, 9, 'L'); px(t, 10, 12, 'L'); px(t, 10, 8, 'b')
    # lamp
    rect(t, 4, 1, 8, 6, 'k'); rect(t, 5, 3, 6, 3, 'y' if on else 'm'); hl(t, 5, 3, 4, 'c') if on else None
    hl(t, 5, 2, 6, 'S'); hl(t, 6, 1, 4, 'k'); hl(t, 6, 0, 4, 'k')
    return t


# ------------------------------------------------------------------ woodworking machines
def flume_tile(frame=0):
    """Flume, 16x16, repeats: back rim, water, the wood lining's top edge, then the steel channel wall with a
    wood inlay panel between bolted ribs."""
    t = new(16, 16)
    hl(t, 0, 0, 16, 'k'); hl(t, 0, 1, 16, 's')                             # far rim
    rect(t, 0, 2, 16, 3, 'L'); hl(t, 0, 4, 16, 'B')
    for xx in ((1 + frame * 2) % 16, (9 + frame * 2) % 16):
        hl(t, xx, 2, 3, 'a'); px(t, (xx + 5) % 16, 3, 'a')
    hl(t, 0, 5, 16, 'k')
    hl(t, 0, 6, 16, 'w'); hl(t, 0, 7, 16, 'S')                             # near rim
    hl(t, 0, 8, 16, 'k')
    rect(t, 0, 9, 16, 4, 'o'); hl(t, 0, 9, 16, 'c'); hl(t, 0, 12, 16, 'm')  # wood inlay
    rect(t, 0, 8, 4, 6, 'k'); rect(t, 1, 8, 2, 6, 'S'); vl(t, 1, 8, 6, 'w'); px(t, 2, 10, 'k')   # rib
    hl(t, 0, 13, 16, 'k'); hl(t, 0, 14, 16, 's'); hl(t, 0, 15, 16, 'k')
    return t


def flume(im, x, y, w, frame=0):
    for xx in range(x, x + w, 16): put(im, flume_tile(frame).crop((0, 0, min(16, x + w - xx), 16)), xx, y)


def flume_bracket(im, x, y, h):
    """A flume support: a steel column with a saddle under the channel."""
    rect(im, x - 4, y, 16, 4, 'k'); hl(im, x - 3, y + 1, 14, 'w'); hl(im, x - 3, y + 2, 14, 's')
    vbeam(im, x + 1, y + 3, 6, h - 3, cap=False)
    for yy in range(y + 15, y + h, 16): rect(im, x, yy, 8, 3, 'k'); hl(im, x + 1, yy + 1, 6, 'S')


def log(w=32, cut='r'):
    """A log 10 px thick: bark o/m/d with a pale cut face."""
    t = new(w, 10)
    rect(t, 1, 0, w - 2, 10, 'k'); rect(t, 0, 1, w, 8, 'k')
    rect(t, 1, 1, w - 2, 8, 'm'); hl(t, 1, 1, w - 2, 'o'); hl(t, 1, 2, w - 2, 'o'); rect(t, 1, 7, w - 2, 2, 'd')
    for xx in range(6, w - 8, 9): hl(t, xx, 4, 4, 'd'); hl(t, xx + 3, 6, 3, 'o')
    for side in ('r', 'l'):
        if side in cut:
            ex = w - 5 if side == 'r' else 1
            rect(t, ex, 1, 4, 8, 'c'); vl(t, ex if side == 'r' else ex + 3, 1, 8, 'k')
            rect(t, ex + 1, 3, 2, 4, 'o'); px(t, ex + 1 + (side == 'l'), 4, 'm')
    return t


def conveyor_tile(frame=0):
    """Conveyor, 16x12, repeats: a black belt with tread marks over steel rollers in a side rail."""
    t = new(16, 12)
    rect(t, 0, 0, 16, 12, 'k')
    hl(t, 0, 1, 16, 's')
    for xx in range(-4, 16, 4): px(t, (xx + frame) % 16, 1, 'S'); px(t, (xx + frame) % 16, 2, 's')
    for cx in (4, 12): wheel(t, cx, 6, 3, hub='k'); px(t, cx - 1, 5, 'w')
    hl(t, 0, 9, 16, 'S'); hl(t, 0, 10, 16, 's'); px(t, 7, 10, 'k'); px(t, 15, 10, 'k')
    return t


def conveyor(im, x, y, w, frame=0, legs=None, ground=None):
    for xx in range(x, x + w, 16): put(im, conveyor_tile(frame), xx, y)
    # end drums
    for ex in (x - 3, x + w - 4):
        wheel(im, ex + 4, y + 6, 6, hub='y')
    if legs and ground:
        for lx in legs:
            vbeam(im, lx, y + 12, 5, ground - y - 12, cap=False)
            rect(im, lx - 2, ground - 3, 9, 3, 'k'); hl(im, lx - 1, ground - 2, 7, 'S')


def saw_blade(r=15, frame=0):
    """A circular saw blade: steel disc with a lit sector that turns, stepped teeth, a brass hub."""
    n = 2 * r + 8
    t = new(n, n); c = n // 2
    disc(t, c, c, r, 'k'); disc(t, c, c, r - 1, 'S')
    import math
    teeth = 16
    for i in range(teeth):
        a = (i + frame * .5) * 2 * math.pi / teeth
        tx = c - .5 + math.cos(a) * (r + .4); ty = c - .5 + math.sin(a) * (r + .4)
        X, Y = int(round(tx - .5)), int(round(ty - .5))
        rect(t, X - 1, Y - 1, 4, 4, 'k'); rect(t, X, Y, 2, 2, 'S'); px(t, X, Y, 'w')
    disc(t, c, c, r - 1, 'S')
    # lit and dark sectors (stepped wedges), turning with the frame
    for yy in range(-r + 2, r - 2):
        for xx in range(-r + 2, r - 2):
            d = math.hypot(xx + .5, yy + .5)
            if d > r - 2.5 or d < 4: continue
            ang = (math.atan2(yy + .5, xx + .5) - frame * math.pi / 8) % (math.pi)
            if ang < .5: px(t, c + xx, c + yy, 'w')
            elif 1.5 < ang < 2.0: px(t, c + xx, c + yy, 's')
    ring(t, c, c, r - 3, 's')
    disc(t, c, c, 4, 'k'); disc(t, c, c, 3, 'y'); rect(t, c - 1, c - 1, 2, 2, 'k'); px(t, c - 2, c - 2, 'c')
    return t


def saw_housing(frame=0, on=True, r=20, hang=10):
    """The big saw: a blade of radius r under a red painted steel guard (the upper half-ring) that hangs from a
    blue arm above (`hang` px). The lower half of the blade is free and meets the conveyor.
    Size (2r+8) x (hang + 2r + 4); the hub is at (r+4, hang + r + 2)."""
    import math
    n = 2 * r + 8
    t = new(n, hang + 2 * r + 4)
    cx, cy = r + 4, hang + r + 2
    b = saw_blade(r - 1, frame); put(t, b, cx - b.width // 2, cy - b.height // 2)
    R = r + 4
    for yy in range(0, cy - 2):
        for xx in range(0, n):
            d = math.hypot(xx + .5 - cx, yy + .5 - cy)
            if d <= R and d > r - 5.5:
                col = 'k' if d > R - 1 or d <= r - 4.5 else ('S' if d > R - 2.2 else ('o' if d > R - 3.4 and xx < cx + 4 else ('r' if d < r - 2.5 or xx > cx + r - 3 else 'R')))
                px(t, xx, yy, col)
    hl(t, 0, cy - 2, n, 'k')
    for side in (0, n - 10):                                   # steel end shoes of the guard
        rect(t, side, cy - 6, 10, 5, 'k'); rect(t, side + 1, cy - 5, 8, 3, 'S'); hl(t, side + 1, cy - 5, 8, 'w'); hl(t, side + 1, cy - 3, 8, 's')
        px(t, side + 2, cy - 4, 'k'); px(t, side + 7, cy - 4, 'k')
    rect(t, cx - R + 9, cy - 2, 2 * R - 18, 1, '.')            # the blade passes the guard's mouth
    b2 = b.crop((0, b.height // 2 - 2, b.width, b.height)); put(t, b2, cx - b.width // 2, cy - 2)
    for ang in (205, 232, 258, 282, 308, 335):
        a = math.radians(ang); px(t, int(cx + math.cos(a) * (R - 3)), int(cy + math.sin(a) * (R - 3)), 'k')
    # hub cover: a blue arm from the hanger to the hub, with the brass axle cap
    rect(t, cx - 5, 0, 10, hang + 4, 'k'); rect(t, cx - 4, 0, 8, hang + 3, 'B'); vl(t, cx - 4, 0, hang + 3, 'L'); vl(t, cx + 3, 0, hang + 3, 'b')
    rect(t, cx - 6, hang + 2, 12, 6, 'k'); rect(t, cx - 5, hang + 3, 10, 4, 'L' if on else 'b')
    if on: hl(t, cx - 5, hang + 3, 7, 'a')
    return t


def press(h=64, ext=10, on=True):
    """Hydraulic press, 48 x h: a portal of two steel columns and a blue painted crosshead; the cylinder with a
    chromed rod drives a steel platen with hazard marks down by `ext` px."""
    t = new(48, h)
    for cx in (0, 38): vbeam(t, cx, 14, 10, h - 14, cap=False); [px(t, cx + 4, yy, 'k') for yy in range(20, h, 8)]
    rect(t, 0, 0, 48, 16, 'k'); rect(t, 1, 1, 46, 14, 'B'); hl(t, 1, 1, 46, 'L'); rect(t, 1, 13, 46, 2, 'b')
    vl(t, 1, 1, 13, 'L'); vl(t, 46, 2, 13, 'b')
    light_strip(t, 6, 4, 15, on); plate(t, 30, 3, 12, 9, rivets=False); disc(t, 36, 8, 3, 'c'); px(t, 36, 7, 'R'); px(t, 35, 7, 'k')
    for bx in (3, 44): px(t, bx, 11, 'k')
    # cylinder + rod + platen
    rect(t, 16, 15, 16, 12, 'k'); rect(t, 17, 16, 14, 10, 'S'); vl(t, 19, 16, 10, 'w'); rect(t, 27, 16, 4, 10, 's')
    hl(t, 17, 20, 14, 'k')
    rect(t, 20, 27, 8, ext, 'k'); rect(t, 21, 27, 6, ext, 'S'); vl(t, 22, 27, ext, 'w'); vl(t, 26, 27, ext, 's')
    py = 27 + ext
    rect(t, 11, py, 26, 8, 'k'); rect(t, 12, py + 1, 24, 3, 'S'); hl(t, 12, py + 1, 24, 'w'); hazard(t, 12, py + 4, 24, 3)
    return t


def plank_bundle(n=3, w=24):
    """A bundle of planks seen from the side with a blue strap: c top line, o face, m seam."""
    t = new(w, n * 4 + 1)
    rect(t, 0, 0, w, n * 4 + 1, 'k')
    for i in range(n):
        rect(t, 1, 1 + i * 4, w - 2, 3, 'o'); hl(t, 1, 1 + i * 4, w - 2, 'c')
        px(t, 3 + (i * 7) % (w - 8), 2 + i * 4, 'm'); hl(t, 1, 3 + i * 4, w - 2, 'm')
    for sx in (5, w - 8): rect(t, sx, 0, 3, n * 4 + 1, 'k'); vl(t, sx + 1, 1, n * 4 - 1, 'B'); px(t, sx + 1, 1, 'L')
    return t


def lumber_rack(cols=3, rows=4, on=True):
    """Lumber on a steel rack: end-grain boards (8x6 each) stacked between two steel uprights on a base rail."""
    w = cols * 8 + 12; h = rows * 6 + 12
    t = new(w, h)
    for j in range(rows):
        for i in range(cols):
            x = 6 + i * 8; y = 5 + j * 6
            rect(t, x, y, 8, 6, 'k'); rect(t, x + 1, y + 1, 6, 4, 'c'); hl(t, x + 1, y + 4, 6, 'o'); vl(t, x + 6, y + 1, 4, 'o')
            px(t, x + 3, y + 2, 'o'); px(t, x + 4, y + 3, 'm') if (i + j) % 2 else px(t, x + 2, y + 3, 'm')
    hl(t, 6, 5 + rows * 6, cols * 8, 'k')
    for ux in (0, w - 6):
        vbeam(t, ux, 0, 6, h - 4, cap=False); hl(t, ux, 0, 6, 'k'); px(t, ux + 3, 3, 'k'); px(t, ux + 3, h - 9, 'k')
        rect(t, ux + 1, 1, 4, 2, 'y'); px(t, ux + 1, 1, 'c')
    rect(t, 0, h - 6, w, 6, 'k'); rect(t, 1, h - 5, w - 2, 4, 'S'); hl(t, 1, h - 5, w - 2, 'w'); hl(t, 1, h - 2, w - 2, 's')
    for xx in range(4, w - 2, 8): px(t, xx, h - 3, 'k')
    return t


def robot_arm(pose=0, on=True):
    """Robot arm 48x48 on a blue turret: two box-section links at right angles (drawn, never rotated), round
    joints with brass hubs, a steel gripper. pose 0: forearm out to the right, low; pose 1: forearm raised."""
    t = new(48, 48)
    # turret
    rect(t, 4, 38, 24, 10, 'k'); rect(t, 5, 39, 22, 8, 'B'); hl(t, 5, 39, 22, 'L'); rect(t, 5, 45, 22, 2, 'b'); vl(t, 26, 40, 7, 'b')
    hazard(t, 5, 42, 22, 2)
    rect(t, 8, 33, 16, 6, 'k'); rect(t, 9, 34, 14, 4, 'S'); hl(t, 9, 34, 14, 'w'); hl(t, 9, 37, 14, 's')
    # upper arm (vertical link)
    top = 10 if pose == 0 else 6
    vbeam(t, 11, top + 4, 10, 30 - top, ramp=YEL, cap=False)
    for yy in range(top + 9, 32, 6): px(t, 15, yy, 'k')
    wheel(t, 16, 33, 5)
    # forearm (horizontal link)
    hbeam(t, 16, top, 22, 9, ramp=YEL, cap=False)
    for xx in range(22, 36, 6): px(t, xx, top + 5, 'k')
    wheel(t, 16, top + 4, 6)
    # wrist + gripper pointing down
    wx = 38
    rect(t, wx - 1, top - 1, 8, 11, 'k'); rect(t, wx, top, 6, 9, 'S'); vl(t, wx, top, 9, 'w'); vl(t, wx + 5, top, 9, 's')
    rect(t, wx + 1, top + 10, 4, 5, 'k'); vl(t, wx + 2, top + 10, 5, 'S'); vl(t, wx + 3, top + 10, 5, 's')
    gy = top + 15
    rect(t, wx - 4, gy, 14, 3, 'k'); hl(t, wx - 3, gy + 1, 12, 'S'); px(t, wx - 3, gy + 1, 'w')
    for fx in (wx - 4, wx + 7): rect(t, fx, gy + 2, 3, 6, 'k'); vl(t, fx + 1, gy + 3, 4, 'S')
    return t


def crane_boom_tile():
    """Crane boom, 16x10, repeats: yellow painted lattice (two chords, a zigzag of struts)."""
    t = new(16, 10)
    hl(t, 0, 0, 16, 'k'); hl(t, 0, 1, 16, 'c'); hl(t, 0, 2, 16, 'y'); hl(t, 0, 3, 16, 'k')
    hl(t, 0, 6, 16, 'k'); hl(t, 0, 7, 16, 'y'); hl(t, 0, 8, 16, 'm'); hl(t, 0, 9, 16, 'k')
    for i in range(3):
        px(t, 1 + i, 3 + i, 'y'); px(t, 2 + i, 3 + i, 'm')
        px(t, 7 - i, 3 + i, 'y'); px(t, 6 - i, 3 + i, 'm')
        px(t, 9 + i, 3 + i, 'y'); px(t, 10 + i, 3 + i, 'm')
        px(t, 15 - i, 3 + i, 'y'); px(t, 14 - i, 3 + i, 'm')
    return t


def crane_mast_tile():
    """Crane mast, 16x16, repeats: a yellow lattice column 12 wide with X bracing."""
    t = new(16, 16)
    for x in (2, 11):
        rect(t, x, 0, 3, 16, 'k'); vl(t, x + 1, 0, 16, 'y')
    vl(t, 3, 0, 16, 'c'); vl(t, 13, 0, 16, 'k'); vl(t, 12, 0, 16, 'm')
    for i in range(6):
        px(t, 5 + i, 2 + i * 2, 'y'); px(t, 5 + i, 3 + i * 2, 'm')
        px(t, 10 - i, 2 + i * 2, 'y') if i not in (2, 3) else None
    hl(t, 2, 0, 12, 'k'); hl(t, 3, 1, 9, 'y')
    return t


def hook_block(cable=10):
    """Trolley sheave + cable + hook block, 12 wide."""
    t = new(12, cable + 16)
    vl(t, 5, 0, cable, 'S'); vl(t, 6, 0, cable, 'k')
    rect(t, 1, cable, 10, 8, 'k'); rect(t, 2, cable + 1, 8, 6, 'y'); hl(t, 2, cable + 1, 8, 'c'); hl(t, 2, cable + 6, 8, 'm')
    hazard(t, 2, cable + 3, 8, 2)
    y = cable + 8
    for (xx, yy) in ((5, 0), (5, 1), (5, 2), (5, 3), (6, 4), (7, 5), (7, 6), (6, 7), (5, 7), (4, 7), (3, 6), (3, 5)):
        px(t, xx, y + yy, 'S'); px(t, xx + 1, y + yy, 'k')
    px(t, 2, y + 5, 'k'); px(t, 2, y + 6, 'k'); hl(t, 3, y + 8, 5, 'k')
    return t


def turbine(frame=0):
    """Water turbine 40x40 in a steel housing: a runner of six curved blades behind a bolted ring, brass hub."""
    import math
    t = new(40, 40); c = 20
    disc(t, c, c, 20, 'k'); disc(t, c, c, 19, 'S')
    for yy in range(-19, 19):
        for xx in range(-19, 19):
            d = math.hypot(xx + .5, yy + .5)
            if 17 < d <= 19: px(t, c + xx, c + yy, 'w' if xx + yy < -6 else ('s' if xx + yy > 6 else 'S'))
    disc(t, c, c, 16, 'k'); disc(t, c, c, 15, 'b')
    for i in range(6):
        a0 = i * math.pi / 3 + frame * math.pi / 12
        for s in range(0, 28):
            rr = 4 + s * .4; a = a0 + s * .03
            x = c - .5 + math.cos(a) * rr; y = c - .5 + math.sin(a) * rr
            px(t, int(round(x)), int(round(y)), 'L'); px(t, int(round(x + math.cos(a + 1.6))), int(round(y + math.sin(a + 1.6))), 'B')
    for i in range(8):
        a = i * math.pi / 4 + .4; px(t, int(c - .5 + math.cos(a) * 17.6), int(c - .5 + math.sin(a) * 17.6), 'k')
    disc(t, c, c, 5, 'k'); disc(t, c, c, 4, 'y'); px(t, c - 2, c - 2, 'c'); px(t, c - 3, c - 1, 'c'); rect(t, c - 1, c - 1, 2, 2, 'k')
    return t


def laser_cutter(on=True, frame=0):
    """Laser cutter head 16x24 hanging from a rail: blue housing, a lens, a thin red beam."""
    t = new(16, 24)
    rect(t, 2, 0, 12, 12, 'k'); rect(t, 3, 1, 10, 10, 'B'); hl(t, 3, 1, 10, 'L'); vl(t, 3, 1, 10, 'L'); hl(t, 3, 10, 10, 'b'); vl(t, 12, 2, 9, 'b')
    rect(t, 5, 4, 6, 3, 'k'); hl(t, 6, 5, 4, 'L' if frame % 2 == 0 else 'a')
    rect(t, 5, 12, 6, 4, 'k'); hl(t, 6, 13, 4, 'S'); hl(t, 6, 14, 4, 's'); rect(t, 6, 16, 4, 2, 'k'); hl(t, 7, 16, 2, 'y')
    if on:
        vl(t, 7 + frame % 2, 18, 6, 'R'); px(t, 7 + (frame + 1) % 2, 23, 'o')
    return t


def raft():
    """The log raft: the bayou_r1 sinking log bound by two steel bands with a rivet (proposal; asset unchanged)."""
    lg = draft('bayou_r1/1x/Specials1/SinkingLog/log.png')
    for x0 in (10, 34):
        for y in range(lg.height):
            if lg.getpixel((x0 + 1, y))[3]:
                for i, ch in enumerate('kwSk'): px(lg, x0 + i, y, ch if 0 < y < lg.height - 1 else 'k')
        px(lg, x0 + 2, 5, 's'); px(lg, x0 + 1, 6, 's'); px(lg, x0 + 2, 6, 's')
    return lg


def gator_painted(frame=0):
    """gator_r5 'sleep' as a painted work machine (recolor only, shapes untouched): the two back shells become
    yellow machine paint with a black hazard tick, the snore stack brass, the hull's dark green -> 005800."""
    g = draft('gator_r5/strips/1x/sleep.png', (0, frame * 32, 48, frame * 32 + 32))
    hexof = lambda p: '%02X%02X%02X' % p[:3]
    for y in range(32):
        for x in range(48):
            p = g.getpixel((x, y))
            if not p[3]: continue
            h = hexof(p)
            shell = 22 <= x <= 37 and 22 <= y <= 26
            stack = 27 <= x <= 33 and y <= 21
            if stack: c = {'FCFCFC': 'c', 'BCBCBC': 'y', '7C7C7C': 'm'}.get(h)
            elif shell: c = {'B8F8B8': 'c', '00A800': 'y' if y <= 24 else 'm', '006800': 'm'}.get(h)
            else: c = {'006800': 'g'}.get(h)
            if c: g.putpixel((x, y), RGB[c])
    return g


# ------------------------------------------------------------------ far (parallax) layer pieces, 2 tones on black
def far(im_piece):
    """Turn a foreground piece into a far-layer silhouette: t body with T lights for its brightest pixels."""
    return mono(im_piece, [(60, 'k'), (215, 't'), (255, 'T')])


def far_tower(h=120):
    """The Mother's nesting tower, far layer (t / T on black): a slim lattice mast with ring platforms and the
    great nest dish on top; a few T lights."""
    t = new(72, h)
    cx = 36
    # mast: two legs with X bracing
    for yy in range(26, h):
        px(t, cx - 6, yy, 't'); px(t, cx - 5, yy, 'T'); px(t, cx + 5, yy, 't'); px(t, cx + 6, yy, 't')
        k = (yy - 26) % 12
        if k < 11:
            px(t, cx - 5 + k, yy, 't'); px(t, cx + 5 - k, yy, 't')
    for yy in range(38, h, 24):
        rect(t, cx - 14, yy, 28, 4, 't'); hl(t, cx - 14, yy, 28, 'T')
        for lx in (cx - 12, cx - 4, cx + 4, cx + 11): px(t, lx, yy + 2, 'T')
        rect(t, cx - 18, yy + 4, 6, 6, 't'); hl(t, cx - 18, yy + 4, 6, 'T'); rect(t, cx + 12, yy + 4, 6, 6, 't'); hl(t, cx + 12, yy + 4, 6, 'T')
    # dish
    for i in range(10):
        ww = 34 - i * 2 if i > 1 else 36
        rect(t, cx - ww, 14 + i, ww * 2, 1, 't')
    hl(t, cx - 36, 14, 72, 'T'); hl(t, cx - 30, 18, 60, 'k');
    for lx in range(cx - 28, cx + 28, 8): hl(t, lx, 16, 4, 'T')
    rect(t, cx - 10, 24, 20, 4, 't'); hl(t, cx - 10, 24, 20, 'T')
    # nest rim (twigs as teeth) + antenna
    for xx in range(cx - 30, cx + 30, 4): rect(t, xx, 11 + (xx // 4) % 2, 3, 3, 't')
    vl(t, cx + 24, 0, 12, 't'); px(t, cx + 24, 0, 'T'); vl(t, cx - 26, 4, 8, 't'); px(t, cx - 26, 4, 'T')
    return t


def far_frame(im, x, y, w, h, lights=True, seed=0):
    """Far facility block: a girder frame t with T top edge and a row of T window lights."""
    r = rng(seed)
    rect(im, x, y, w, h, 't'); hl(im, x, y, w, 'T')
    for xx in range(x + 3, x + w - 3, 8):
        for yy in range(y + 5, y + h - 4, 10):
            rect(im, xx, yy, 5, 6, 'k')
            if lights and r.random() < .3: rect(im, xx + 1, yy + 1, 3, 2, 'T')
