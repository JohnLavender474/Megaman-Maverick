"""The expansion pieces of theme_bridge: the round-2 tech, redrawn as an expansion of Ansimuz's "pipe forest" set.
Rules taken from his tiles (see ansimuz_study.md):
  metal  = his yellow, 3 tones (w light / Y body / o shade). No black outline around a piece: black is the gap
           BETWEEN parts. The light is a 1-2 px line at the top / left, the shade a line at the bottom / right.
           A rail is his top beam: Y Y w w Y (black gap) Y o. A slot is a black line with a light line under it.
           A rivet is one black px.
  wood   = the stage's own wood, reused: Anokolisa log ends (deck), his bark browns d / m (+ n) for posts and
           pipes, Tileset1 orange planks for cut-lumber walls.
  lights = his crystal greens (t / T / L) in a black slot; nothing else glows.
  reds   = his coil / rock reds (r / R / p) for the saw guard and the belt.
Where a piece can be made of his pixels (beam, clamp, coil, blocks, rungs) it is cropped from his set, not redrawn.
1 px = 1 NES px. Every function returns an RGBA image whose size is a multiple of 16."""
from px import *

# ------------------------------------------------------------------ Ansimuz originals (crops, unchanged)
def a_beam(): return pf(2).crop((0, 0, 16, 8))                 # his frame top rail, 16x8
def a_coil_short(): return pfbox(48, 16, 16, 16)               # his short coil with both caps
def a_block_small(): return pfbox(48, 32, 16, 16)              # his small vent block
def a_block_big(): return pfbox(80, 16, 32, 32)                # his big machine block
def a_rungs(): return pfbox(32, 32, 16, 16)                    # his rung / rail tile
POST_L, POST_R, ROCK = 8, 11, 9                                # his frame posts and rock (tile ids)

LOGROW = lambda i: sw(i).crop((0, 0, 16, 8))                   # Anokolisa log-end row (0 left, 1 mid, 2 right)


def strip(im, x, y, w, on=True, rows=2, seg=4, phase=0):
    """A light strip in his crystal greens: black slot, L (and T under it), cut in segments."""
    for i in range(w):
        gap = (i + phase) % (seg + 1) == seg
        px(im, x + i, y, 'k' if gap else ('L' if on else 'T'))
        if rows > 1: px(im, x + i, y + 1, 'k' if gap else ('T' if on else 't'))


# ------------------------------------------------------------------ 1. girder walkway with a log deck
def deck(kind='m', lit=None, phase=0):
    """16x16. Anokolisa's log-end row on Ansimuz's top rail. kind: l / m / r (rail end caps) or p (pier clamp)."""
    t = new(16, 16)
    put(t, LOGROW({'l': 0, 'r': 2}.get(kind, 1)), 0, 0)
    put(t, a_beam(), 0, 8)
    if lit is not None: strip(t, 0, 13, 16, lit, rows=1, phase=phase)       # light in the rail's own black gap
    if kind == 'l':
        vl(t, 0, 8, 8, 'w'); vl(t, 1, 8, 8, 'Y'); vl(t, 2, 8, 8, 'o'); vl(t, 3, 8, 8, 'k'); px(t, 1, 14, 'k')
    if kind == 'r':
        vl(t, 12, 8, 8, 'k'); vl(t, 13, 8, 8, 'w'); vl(t, 14, 8, 8, 'Y'); vl(t, 15, 8, 8, 'o'); px(t, 14, 14, 'k')
    if kind == 'p':                                                          # his clamp, widened to the pier
        rect(t, 2, 8, 12, 8, 'k')
        vl(t, 3, 8, 8, 'o'); vl(t, 4, 8, 8, 'w'); rect(t, 5, 8, 7, 8, 'Y'); vl(t, 12, 8, 8, 'o')
        hl(t, 5, 15, 7, 'w')
    return t


def rail(lit=None, phase=0):
    """16x8 in a 16x16 tile: his top rail alone; with lit=True/False his black gap holds a light strip."""
    t = new(16, 16); put(t, a_beam(), 0, 0)
    if lit is not None: strip(t, 0, 5, 16, lit, rows=1, phase=phase)
    return t


# ------------------------------------------------------------------ 2. stilt pier: a log post in his metal
POST_ROWS = ["dnmmmmmd.d", "dnmmdmmd.d", "dnmmdmmddd", "dmmmdmmddd", "dmmmmmdd.d", "dnmmmmdd.d", "dnmdmmmd.d",
             "dnmdmmmddd", "dnmdmmmddd", "dmmmmmmd.d", "dmmmmdmd.d", "dnmmmdmddd", "dnmmmdmddd", "dnmmmmmd.d",
             "dmmmmmmd.d", "dnmmmmmddd"]


def _post(t, y0=0, y1=16):
    for y in range(y0, y1):
        for i, ch in enumerate(POST_ROWS[y % 16]): px(t, 3 + i, y, 'k' if ch == '.' else ch)


def pier(kind='m'):
    """16x16. m: post; c: cap under the deck clamp; s: his strap, in metal; b: boot."""
    t = new(16, 16); _post(t)
    if kind == 'c':
        rect(t, 2, 0, 12, 4, 'k')
        vl(t, 3, 0, 2, 'o'); vl(t, 4, 0, 2, 'w'); rect(t, 5, 0, 7, 2, 'Y'); vl(t, 12, 0, 2, 'o')
        px(t, 5, 0, 'k'); px(t, 11, 0, 'k'); hl(t, 3, 2, 10, 'o')
    if kind == 's':                                                          # his strap: line, slotted band, line
        rect(t, 2, 4, 12, 8, 'k')
        hl(t, 2, 5, 12, 'w'); hl(t, 2, 6, 12, 'Y')
        for x in range(2, 14): px(t, x, 7, 'k' if x % 3 == 1 else 'Y'); px(t, x, 8, 'k' if x % 3 == 1 else 'o')
        hl(t, 2, 9, 12, 'Y'); hl(t, 2, 10, 12, 'o')
    if kind == 'b':
        rect(t, 1, 8, 14, 8, 'k')
        hl(t, 2, 9, 12, 'w'); hl(t, 2, 10, 12, 'o')
        rect(t, 1, 12, 14, 4, 'Y'); hl(t, 1, 12, 14, 'w'); vl(t, 1, 12, 4, 'w'); vl(t, 14, 13, 3, 'o')
        px(t, 3, 14, 'k'); px(t, 12, 14, 'k')
    return t


def boot_ground():
    """16x16 transition: Anokolisa's grass cap (tile 6) with the pier boot seated in it; the fringe laps over."""
    g = sw(6); t = g.copy()
    rect(t, 1, 0, 14, 3, 'Y'); vl(t, 1, 0, 3, 'w'); vl(t, 14, 0, 3, 'o'); hl(t, 1, 3, 14, 'o'); hl(t, 1, 4, 14, 'k')
    hl(t, 4, 1, 8, 'k'); hl(t, 4, 2, 8, 'w')                                 # his slot
    for x in (0, 1, 2, 6, 7, 11, 14, 15):                                    # grass tufts back over the boot
        for y in range(0, 4): t.putpixel((x, y), g.getpixel((x, y)))
    for x in (3, 8, 12):
        for y in range(2, 4): t.putpixel((x, y), g.getpixel((x, y)))
    return t


# ------------------------------------------------------------------ 3. tree collar: his trunk strap, built in metal
def collar(on=True, phase=0):
    """32x16 overlay for the 2-tile Anokolisa trunk: a rail-like band with a light strip in its gap."""
    t = new(32, 16)
    rect(t, 1, 2, 31, 11, 'k')
    hl(t, 2, 3, 29, 'w'); hl(t, 2, 4, 29, 'w'); hl(t, 2, 5, 29, 'Y')
    strip(t, 4, 7, 25, on, rows=2, seg=5, phase=phase)
    hl(t, 2, 10, 29, 'Y'); hl(t, 2, 11, 29, 'o')
    vl(t, 2, 3, 9, 'w'); vl(t, 3, 5, 6, 'Y'); vl(t, 29, 5, 6, 'Y'); vl(t, 30, 3, 9, 'o')
    px(t, 3, 5, 'k'); px(t, 29, 5, 'k'); px(t, 3, 10, 'k'); px(t, 29, 10, 'k')
    for x in range(5, 30, 4): hl(t, x, 13, 2, 'k')                           # cast shadow, in the bark's own dashes
    return t


def collar_port(on=True, left=False, phase=0):
    """32x16: the collar with a pipe port on one end (transition: his pipe joins the tree)."""
    t = collar(on, phase); x = 0 if left else 25
    rect(t, x, 1, 7, 13, 'k'); rect(t, x + 1, 2, 5, 11, 'Y'); vl(t, x + 1, 2, 11, 'w'); vl(t, x + 5, 2, 11, 'o')
    hl(t, x + 1, 2, 5, 'w'); hl(t, x + 2, 12, 4, 'o'); px(t, x + 3, 4, 'k'); px(t, x + 3, 10, 'k')
    if left: t.putpixel((0, 1), CLEAR) if False else None
    return t


# ------------------------------------------------------------------ 4. trunk access panel
def panel(frame=0):
    """16x32 overlay on the trunk: his block face (light top / left, shade bottom / right, slots), a green screen."""
    t = new(16, 32)
    rect(t, 1, 4, 14, 22, 'k')
    rect(t, 2, 5, 12, 20, 'Y'); hl(t, 2, 5, 12, 'w'); vl(t, 2, 5, 20, 'w'); vl(t, 13, 6, 19, 'o'); hl(t, 3, 24, 11, 'o')
    px(t, 4, 7, 'k'); px(t, 11, 7, 'k')
    rect(t, 4, 9, 8, 7, 'k'); hl(t, 4, 16, 8, 'w')
    trace = [3, 2, 3, 1, 2, 4, 3, 2, 1, 3, 2, 3]
    for i in range(6):
        v = trace[(i + frame) % len(trace)]
        px(t, 5 + i, 10 + v, 'L')
        for y in range(11 + v, 15): px(t, 5 + i, y, 't')
    for y in (18, 21): hl(t, 4, y, 8, 'k'); hl(t, 4, y + 1, 8, 'w')
    return t


# ------------------------------------------------------------------ 5. cable tray = his background pipes, in front
def pipe(kind='h'):
    """16x16. His double pipe (a thick and a thin line with a joint tick), in the bark's two tones.
    h / v, the elbow 'e' (right + down; flip for the others), 'f' = pipe into a metal flange (transition)."""
    t = new(16, 16)
    if kind in ('h', 'f'):
        hl(t, 0, 5, 16, 'm'); hl(t, 0, 6, 16, 'm'); hl(t, 0, 7, 16, 'd'); hl(t, 0, 9, 16, 'm'); hl(t, 0, 10, 16, 'd')
        if kind == 'h':
            px(t, 7, 4, 'm'); vl(t, 8, 5, 3, 'k'); vl(t, 8, 9, 2, 'k')
        else:
            rect(t, 9, 2, 7, 12, 'k'); rect(t, 10, 3, 5, 10, 'Y'); vl(t, 10, 3, 10, 'w'); hl(t, 10, 3, 5, 'w')
            vl(t, 14, 4, 9, 'o'); hl(t, 11, 12, 4, 'o'); px(t, 12, 5, 'k'); px(t, 12, 10, 'k'); rect(t, 15, 2, 1, 12, 'k')
    elif kind == 'v':
        return turn(pipe('h'))
    elif kind == 'e':
        for y in range(5, 16):
            for x in range(5, 16):
                a = min(x, y)
                if a in (5, 6): px(t, x, y, 'm')
                elif a == 7: px(t, x, y, 'd')
                elif a == 9: px(t, x, y, 'm')
                elif a == 10: px(t, x, y, 'd')
        t.putpixel((5, 5), CLEAR)
    return t


# ------------------------------------------------------------------ 6. nest pod: his machine block with an open bay
def pod(on=True, bird=None):
    t = new(32, 32)
    rect(t, 2, 3, 28, 25, 'k')
    rect(t, 3, 4, 26, 23, 'Y'); hl(t, 3, 4, 26, 'w'); hl(t, 3, 5, 26, 'w'); vl(t, 3, 4, 23, 'w'); vl(t, 4, 4, 23, 'w')
    vl(t, 28, 5, 22, 'o'); vl(t, 27, 6, 21, 'o'); hl(t, 5, 26, 24, 'o')
    px(t, 6, 7, 'k'); px(t, 25, 7, 'k'); px(t, 6, 24, 'k'); px(t, 25, 24, 'k')
    rect(t, 8, 6, 16, 4, 'k'); strip(t, 9, 7, 14, on, rows=2, seg=4)          # brow light
    rect(t, 7, 11, 18, 11, 'k'); hl(t, 7, 22, 18, 'w')                        # bay, with his light line under it
    for x in range(8, 24):                                                    # wood-chip tray
        px(t, x, 20, 'n' if x % 3 == 0 else 'm' if x % 3 == 1 else 'k'); px(t, x, 21, 'm' if x % 4 else 'd')
    hl(t, 10, 24, 12, 'k'); hl(t, 10, 25, 12, 'w')                            # his slot
    rect(t, 6, 28, 20, 3, 'k'); hl(t, 7, 29, 18, 'm'); hl(t, 7, 30, 18, 'd')  # perch: a length of his pipe
    px(t, 16, 29, 'k')
    if bird is not None: put(t, bird, 6, 12)
    return t


def bird_asleep(): return game('Enemies1/MockingByte/sleep.png').crop((0, 8, 21, 16))


# ------------------------------------------------------------------ 7. flume
def flume(kind='m', frame=0):
    """16x16. Water (crystal greens) in a channel: his rail lip, a bark-wood lining between metal ribs, a foot."""
    t = new(16, 16)
    wave = "LLTTTTLTTTTTLLTT"
    for x in range(16):
        px(t, x, 0, wave[(x - frame * 2) % 16]); px(t, x, 1, 'T'); px(t, x, 2, 't' if (x + frame * 2) % 8 < 6 else 'T')
    hl(t, 0, 3, 16, 'w'); hl(t, 0, 4, 16, 'Y'); hl(t, 0, 5, 16, 'k')
    for x in range(16):
        px(t, x, 6, 'm'); px(t, x, 7, 'm'); px(t, x, 8, 'd')
        px(t, x, 9, 'm'); px(t, x, 10, 'm' if x % 8 != 3 else 'd'); px(t, x, 11, 'd')
    hl(t, 0, 12, 16, 'k'); hl(t, 0, 13, 16, 'w'); hl(t, 0, 14, 16, 'Y'); hl(t, 0, 15, 16, 'o')
    vl(t, 0, 3, 13, 'w'); vl(t, 1, 3, 13, 'Y'); vl(t, 2, 4, 12, 'o'); vl(t, 3, 5, 8, 'k'); px(t, 1, 9, 'k')
    if kind == 'e':                                                           # closed end (right)
        rect(t, 11, 0, 5, 16, 'k'); rect(t, 12, 0, 3, 16, 'Y'); vl(t, 12, 0, 16, 'w'); vl(t, 14, 1, 15, 'o'); px(t, 13, 3, 'k'); px(t, 13, 12, 'k')
        for y in range(16): t.putpixel((15, y), CLEAR)
    return t


# ------------------------------------------------------------------ 8. conveyor
ROLLER = ["ooYwwYoo", "oYwwwwYo", "owwYYwwo", "owwwYwwo", "oYwwwwYo", "ooYwwYoo", ".oooooo."]   # the log end, in metal


def belt(kind='m', frame=0):
    """16x16. A red belt (his coil reds) on rollers shaped like the log ends, on his rail."""
    t = new(16, 16)
    for x in range(16):
        px(t, x, 0, 'p' if (x - frame) % 4 == 0 else 'R'); px(t, x, 1, 'r')
        px(t, x, 11, 'r')
    for k in (0, 8):
        for y, row in enumerate(ROLLER):
            for x, ch in enumerate(row):
                if ch != '.': px(t, k + x, 3 + y, ch)
    hl(t, 0, 13, 16, 'w'); hl(t, 0, 14, 16, 'Y'); hl(t, 0, 15, 16, 'o')
    if kind in ('l', 'r'):
        u = new(16, 16)
        for y in range(0, 12):
            x0 = {0: 3, 1: 1, 10: 1, 11: 3}.get(y, 0)
            for x in range(x0, 16): u.putpixel((x, y), t.getpixel((x, y)))
            if 2 <= y <= 9: px(u, 0, y, 'R'); px(u, 1, y, 'r')
        px(u, 1, 1, 'R'); px(u, 2, 1, 'r'); px(u, 1, 10, 'r'); px(u, 2, 10, 'r')
        for y in range(13, 16):
            for x in range(2, 16): u.putpixel((x, y), t.getpixel((x, y)))
        t = u if kind == 'l' else flip(u)
    return t


def log(w=32):
    """A sawn log on the belt, w x 10: bark stripes of the trunk, an Anokolisa log end on each side."""
    t = new(w, 10)
    for y, c in enumerate("dmnmmmdmdd"): hl(t, 1, y, w - 2, c)
    for x in range(9, w - 8, 7): vl(t, x, 3, 3, 'd'); px(t, x + 3, 7, 'k')
    end = sw(1).crop((0, 1, 8, 8))
    for xo in (0, w - 8):
        rect(t, xo, 0, 8, 10, 'k')
        put(t, end, xo, 1); hl(t, xo + 1, 9, 6, 'd'); hl(t, xo + 1, 0, 6, 'd')
    for y in (0, 9): t.putpixel((0, y), CLEAR); t.putpixel((w - 1, y), CLEAR)
    return t


def log_pile(n=4, rows=3):
    """Stacked logs seen end-on: Anokolisa's log-end circle, repeated (n at the bottom, one less per row)."""
    c = sw(1).crop((0, 1, 8, 8)); t = new(n * 8, rows * 7 + 1)
    for j in range(rows):
        for i in range(n - j):
            x, y = j * 4 + i * 8, (rows - 1 - j) * 7
            rect(t, x, y, 8, 8, 'k') if False else None
            put(t, c, x, y + 1)
    return t


def plank_stack(n=3):
    """Cut lumber: n Tileset1 plank slices (16x5 each) stacked."""
    t = new(32, n * 5)
    src = t1(122).crop((0, 5, 16, 10)); src2 = t1(123).crop((0, 5, 16, 10))
    for i in range(n):
        put(t, src, 0, i * 5); put(t, src2, 16, i * 5); hl(t, 0, i * 5 + 4, 32, 'k')
        vl(t, 0, i * 5, 5, 'k'); vl(t, 31, i * 5, 5, 'k')
    return t


# ------------------------------------------------------------------ 9. saw housing (48x48)
def disc_pts(cx, cy, r):
    return [(x, y) for y in range(cy - r, cy + r + 1) for x in range(cx - r, cx + r + 1)
            if (x - cx) ** 2 + (y - cy) ** 2 <= r * r + r * 0.8]


def saw(frame=0, on=True):
    """64x64. A grey blade (cave greys) under a red guard (his coil reds), hung from a head in his block language."""
    import math
    t = new(64, 64); cx, cy = 32, 35; RB, RG = 24, 27
    for x, y in disc_pts(cx, cy, RB):
        d2 = (x - cx) ** 2 + (y - cy) ** 2
        px(t, x, y, '5' if 17 * 17 <= d2 <= 19 * 19 else '8')
        if 21 * 21 < d2 and y > cy + 4 and x < cx - 2: px(t, x, y, 'W')
        if 13 * 13 < d2 < 15 * 15 and y > cy + 4 and x < cx - 4: px(t, x, y, 'W')
    for i in range(20):                                                      # teeth: 3 px blocks with a light edge
        a = (i + frame * 0.5) * math.pi / 10
        bx, by = int(round(cx + math.cos(a) * (RB + 1))), int(round(cy + math.sin(a) * (RB + 1)))
        rect(t, bx - 1, by - 1, 3, 3, '8'); px(t, bx - 1, by - 1, 'W'); px(t, bx, by - 1, 'W'); px(t, bx + 1, by + 1, '5')
    for i in range(4):                                                       # slots that turn
        a = (i * 2 + frame) * math.pi / 4
        for rr in (9, 10, 11, 12, 13): px(t, int(round(cx + math.cos(a) * rr)), int(round(cy + math.sin(a) * rr)), 'k')
    for x, y in disc_pts(cx, cy, RG):                                        # guard: upper half and a little more
        if y <= cy + 3:
            d2 = (x - cx) ** 2 + (y - cy) ** 2
            c = 'k' if d2 > RG * RG - 30 else 'R'
            if c == 'R' and d2 > 21 * 21 and x < cx + 8 and y < cy - 8: c = 'p'
            if c == 'R' and (x > cx + 15 or d2 < 11 * 11): c = 'r'
            if c == 'R' and y >= cy + 1: c = 'r'
            px(t, x, y, c)
    hl(t, cx - RG, cy + 4, RG * 2 + 1, 'k')
    for x in range(cx - 20, cx + 21, 8): px(t, x, cy - 1 if abs(x - cx) < 17 else cy - 1, 'k')
    for x, y in disc_pts(cx, cy - 3, 6): px(t, x, y, 'k')                    # hub cap in his metal
    for x, y in disc_pts(cx, cy - 3, 5): px(t, x, y, 'Y')
    for x, y in disc_pts(cx, cy - 3, 5):
        if x + y < cx + cy - 6: px(t, x, y, 'w')
        if x + y > cx + cy + 1: px(t, x, y, 'o')
    rect(t, cx - 1, cy - 4, 2, 2, 'k')
    rect(t, 8, 0, 48, 13, 'k')                                               # head: vents and one light
    rect(t, 9, 0, 46, 12, 'Y'); hl(t, 9, 0, 46, 'w'); hl(t, 9, 1, 46, 'w'); vl(t, 9, 0, 12, 'w'); vl(t, 54, 1, 11, 'o'); hl(t, 10, 11, 45, 'o')
    px(t, 11, 3, 'k'); px(t, 52, 3, 'k'); px(t, 11, 9, 'k'); px(t, 52, 9, 'k')
    for x in (15, 18, 21, 24):
        vl(t, x, 4, 5, 'k'); vl(t, x + 1, 4, 5, 'o')
    rect(t, 34, 4, 16, 4, 'k'); strip(t, 35, 5, 14, on, rows=2, seg=4, phase=frame)
    return t


# ------------------------------------------------------------------ 10. gauge and screens (his small block face)
def face():
    t = new(16, 16)
    rect(t, 0, 0, 15, 15, 'Y'); hl(t, 0, 0, 15, 'w'); vl(t, 0, 0, 15, 'w'); vl(t, 14, 1, 14, 'o'); hl(t, 1, 14, 14, 'o')
    for p in ((2, 2), (12, 2), (2, 12), (12, 12)): px(t, p[0], p[1], 'k')
    return t


def gauge(frame=0):
    t = face()
    for x, y in disc_pts(7, 7, 4): px(t, x, y, 'k')
    for x, y in disc_pts(7, 7, 3):
        if (x - 7) ** 2 + (y - 7) ** 2 >= 8: px(t, x, y, 'T')
    nd = [(-1, -1), (0, -2), (1, -1), (2, 0)][frame % 4]
    px(t, 7, 7, 'L'); px(t, 7 + nd[0], 7 + nd[1], 'L'); px(t, 7 + nd[0] * 2 // 1 if abs(nd[0]) < 2 else 9, 7 + nd[1], 'L')
    hl(t, 4, 12, 7, 'w')
    return t


def screen(kind=0, frame=0):
    t = face()
    rect(t, 3, 3, 9, 8, 'k'); hl(t, 3, 11, 9, 'w')
    if kind == 0:                                                            # bars: the log count
        hs = [3, 5, 2, 4]
        for i in range(4):
            h = (hs[i] + (frame if i == frame % 4 else 0)) % 6 + 1
            for y in range(h): px(t, 4 + i * 2, 9 - y, 'L' if y == h - 1 else 'T')
    else:                                                                    # a tree: the forest monitor
        for x, y in ((7, 4), (6, 5), (7, 5), (8, 5), (5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (6, 7), (7, 7), (8, 7)):
            px(t, x, y, 'L' if (x + y + frame) % 5 else 'T')
        px(t, 7, 8, 't'); px(t, 7, 9, 't'); hl(t, 5, 9, 5, 't')
    return t


# ------------------------------------------------------------------ 11. crane
def boom():
    """16x16 lattice boom: two of his thin rails with a zigzag web."""
    t = new(16, 16)
    hl(t, 0, 2, 16, 'w'); hl(t, 0, 3, 16, 'Y'); hl(t, 0, 4, 16, 'o')
    hl(t, 0, 11, 16, 'w'); hl(t, 0, 12, 16, 'Y'); hl(t, 0, 13, 16, 'o')
    for x in range(16):
        k = x % 8; y = 5 + (k if k < 4 else 7 - k) + (1 if k in (3, 4) else 0) + (1 if k in (2, 3, 4, 5) else 0)
        y = min(10, y); px(t, x, y, 'Y')
        if y < 10: px(t, x, y + 1, 'o')
    return t


def mast(): return turn(boom())


def hook(n=1):
    """16 x (16 n + 16): Anokolisa's rope (tile 44) as the cable, then the hook block."""
    t = new(16, 16 * n + 16)
    for i in range(n): put(t, sw(44), 0, i * 16)
    y = 16 * n
    rect(t, 2, y, 12, 8, 'k'); rect(t, 3, y, 10, 7, 'Y'); hl(t, 3, y, 10, 'w'); vl(t, 3, y, 7, 'w'); vl(t, 12, y + 1, 6, 'o'); hl(t, 4, y + 6, 9, 'o')
    px(t, 5, y + 3, 'k'); px(t, 10, y + 3, 'k')
    for x_, y_ in ((7, 8), (8, 8), (7, 9), (8, 9), (8, 10), (9, 11), (9, 12), (8, 13), (7, 14), (6, 14), (5, 13), (4, 12), (4, 11)):
        px(t, x_, y + y_, 'Y')
    for x_, y_ in ((9, 10), (10, 11), (10, 12), (9, 13), (8, 14), (7, 15), (6, 15), (5, 14)):
        px(t, x_, y + y_, 'o')
    return t


# ------------------------------------------------------------------ 12. vine bracket (top of the climbable vine)
def vine_top():
    """16x16, replaces vine_r4 'top': a clamp of his metal on the limb, a sheave, then vine_r4's own twisted pair
    on its column (x 4..10) for the last rows, so m1..m5 and bot join unchanged."""
    v = draft('vine_r4/1x/m1/idle.png', (0, 0, 16, 16))
    t = new(16, 16)
    put(t, v.crop((4, 11, 11, 16)), 4, 11)
    rect(t, 1, 0, 14, 5, 'k'); rect(t, 2, 0, 12, 4, 'Y'); hl(t, 2, 0, 12, 'w'); vl(t, 2, 0, 4, 'w'); hl(t, 3, 3, 11, 'o'); vl(t, 13, 1, 3, 'o')
    px(t, 4, 2, 'k'); px(t, 11, 2, 'k')
    rect(t, 3, 5, 10, 6, 'k'); vl(t, 4, 5, 5, 'w'); vl(t, 5, 5, 5, 'Y'); vl(t, 10, 5, 5, 'Y'); vl(t, 11, 5, 5, 'o')   # fork
    for x, y in ((7, 6), (8, 6), (6, 7), (9, 7), (6, 8), (9, 8), (7, 9), (8, 9)): px(t, x, y, '8')
    px(t, 7, 6, 'W'); px(t, 6, 7, 'W'); px(t, 7, 7, 'Y'); px(t, 8, 7, 'Y'); px(t, 7, 8, 'Y'); px(t, 8, 8, 'o')
    return t


def vine(n):
    """vine_top + n middles + the plug."""
    t = new(16, 16 * (n + 2)); put(t, vine_top(), 0, 0)
    for i in range(n): put(t, draft('vine_r4/1x/%s/idle.png' % ('m1', 'm3', 'm2', 'm5', 'm4')[i % 5], (0, 0, 16, 16)), 0, 16 + i * 16)
    put(t, draft('vine_r4/1x/bot/idle.png', (0, 0, 16, 16)), 0, 16 * (n + 1))
    return t


# ------------------------------------------------------------------ transitions
def frame_deck(kind='m'):
    """16x16: the log deck directly on his frame post / rail (the deck is the top of his platform)."""
    return deck(kind)


def grass_rail():
    """16x16: Anokolisa's grass cap (its top 8 rows) lying on his rail: the ground meets his frame."""
    t = new(16, 16); put(t, sw(6).crop((0, 0, 16, 8)), 0, 0); put(t, a_beam(), 0, 8)
    return t


def plank_cap(right=False):
    """16x16: a Tileset1 plank wall ends in his post: the plank tile with a rail-colored edge clamp."""
    t = t1(122 if not right else 124).copy()
    x = 12 if right else 0
    rect(t, x, 0, 4, 16, 'k'); a, b, c = ('w', 'Y', 'o')
    vl(t, x + (1 if right else 0), 0, 16, a); vl(t, x + (2 if right else 1), 0, 16, b); vl(t, x + (3 if right else 2), 0, 16, c)
    px(t, x + (2 if right else 1), 3, 'k'); px(t, x + (2 if right else 1), 12, 'k')
    return t
