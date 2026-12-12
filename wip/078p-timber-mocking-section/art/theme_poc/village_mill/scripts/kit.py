"""The village + mill kit: every new piece is a function that paints at (x, y) in NES px.
The screens and the style tile sheet call the same functions."""
import math, random
from px import *

# ---------------------------------------------------------------- wood basics


def trunk(cv, x, y0, y1, w=32, seed=1, roots=True):
    """tended tree trunk: lit from the left, round (3 bands), bark grooves in dark/light pairs"""
    rnd = random.Random(seed)
    cv.rect(x, y0, w, y1 - y0, WM)
    for y in range(y0, y1):
        blk = (y // 4) * 7 + seed
        j1 = (blk * 13) % 3 - 1
        j2 = (blk * 5) % 3 - 1
        cv.hl(x + 1, y, 2, WM)
        cv.hl(x + 3, y, w // 4 + j1, WL)
        cv.hl(x + w - w // 4 + j2 - 2, y, w // 4 - j2 + 1, WD)
        cv.px(x, y, K); cv.px(x + w - 1, y, K)
    # bark grooves on a loose grid: a dark stroke with a light lip on its left
    for gx in range(3, w - 3, 4):
        yy = y0 + rnd.randrange(0, 10)
        while yy < y1 - 3:
            ln = rnd.choice((4, 5, 6, 8))
            f = gx / w
            dk = WM if f < 0.3 else (WD if f < 0.72 else K)
            lt = WC if f < 0.3 else (WL if f < 0.72 else WM)
            ox = rnd.choice((0, 0, 1))
            for k in range(ln):
                if yy + k < y1:
                    cv.px(x + gx + ox, yy + k, dk)
                    if k and k < ln - 1 and 0.3 <= f < 0.72 and gx + ox - 1 > 3:
                        cv.px(x + gx + ox - 1, yy + k, lt)
            if f < 0.3 and rnd.random() < 0.5:
                cv.vl(x + gx + ox + 1, yy + 1, max(1, ln - 3), lt)
            yy += ln + rnd.choice((5, 7, 9, 12))
    if roots:
        for j in range(8):
            o = (j * j) // 10 + (1 if j > 5 else 0)
            yy = y1 - 8 + j
            cv.hl(x - o, yy, o + 1, WL); cv.px(x - o, yy, K)
            cv.hl(x + w - 1, yy, o + 1, WD); cv.px(x + w - 1 + o, yy, K)
            if o > 1:
                cv.px(x - o + 1, yy, WM)


def limb(cv, x0, x1, y, th=10, cap=None, seed=3):
    """horizontal limb; cap = 'r' / 'l' for a clean sawn end with rings"""
    rnd = random.Random(seed)
    cv.rect(x0, y, x1 - x0, th, WM)
    cv.hl(x0, y, x1 - x0, K); cv.hl(x0, y + th - 1, x1 - x0, K)
    cv.rect(x0, y + 1, x1 - x0, 2, WL)
    cv.rect(x0, y + th - 4, x1 - x0, 3, WD)
    for _ in range((x1 - x0) // 3):
        xx = rnd.randrange(x0, x1 - 5); r = rnd.randrange(3)
        cv.hl(xx, y + 3 + r, rnd.choice((3, 4, 5)), WL if r == 0 else WD)
    if cap:
        cx = x1 - 5 if cap == 'r' else x0
        cv.rect(cx, y, 5, th, K)
        cv.rect(cx + 1, y + 1, 3, th - 2, WC)
        cv.vl(cx + 2, y + 3, th - 6, WL)
        cv.px(cx, y, None); cv.px(cx + 4, y, None); cv.px(cx, y + th - 1, None); cv.px(cx + 4, y + th - 1, None)


def post(cv, x, y, hh, w=4):
    cv.rect(x, y, w, hh, K)
    cv.rect(x + 1, y, w - 2, hh, WM)
    cv.vl(x + 1, y, hh, WL)
    if w > 4:
        cv.vl(x + w - 2, y, hh, WD)


def beam(cv, x, y, w, th=4):
    cv.rect(x, y, w, th, K)
    cv.rect(x + 1, y + 1, w - 2, th - 2, WM)
    cv.hl(x + 1, y + 1, w - 2, WL)
    if th > 4:
        cv.hl(x + 1, y + th - 2, w - 2, WD)


def bolt(cv, x, y):
    cv.px(x, y, BL); cv.px(x + 1, y, BR); cv.px(x, y + 1, BR); cv.px(x + 1, y + 1, WM)


def rope(cv, x, y, hh):
    for j in range(hh):
        a, b = (MUDL, WM) if (j % 4) < 2 else (WM, MUDL)
        if j % 4 == 3:
            a, b = MUDL, WM
        cv.px(x, y + j, MUDL if j % 3 else WM)
        cv.px(x + 1, y + j, WM if j % 3 else WD)


def rope_h(cv, x, y, w):
    for i in range(w):
        cv.px(x + i, y, MUDL if i % 3 else WM)
        cv.px(x + i, y + 1, WM if i % 3 else WD)


# ---------------------------------------------------------------- tree fittings


def bark_door(cv, x, y, state='closed', lights=0):
    """16x22 carved bark door on a trunk. closed: hinges, ring pull, carved leaf.
    open: the leaf swings left on its brass hinges; behind it a small painted panel."""
    W, H = 16, 22
    if state == 'closed':
        cv.rect(x, y, W, H, K)
        cv.rect(x + 1, y + 1, W - 2, H - 2, WM)
        cv.hl(x + 1, y + 1, W - 2, WL); cv.vl(x + 1, y + 1, H - 2, WL)
        cv.hl(x + 1, y + H - 2, W - 2, WD); cv.vl(x + W - 2, y + 1, H - 2, WD)
        # bark keeps running over the door
        for (i, j, n, c) in ((4, 3, 4, WD), (9, 2, 3, WL), (11, 13, 5, WD), (4, 14, 4, WL), (7, 16, 3, WD)):
            cv.vl(x + i, y + j, n, c)
        # carved leaf
        cv.art(x + 5, y + 6, ['..dd..', '.dlld.', 'dllldd', 'dlldd.', '.dd.d.', '....d.'], LEG)
        # hinges (left) and ring pull (right)
        for hy in (3, 15):
            cv.rect(x - 2, y + hy, 6, 4, K)
            cv.hl(x - 1, y + hy + 1, 4, BL); cv.hl(x - 1, y + hy + 2, 4, BR)
            cv.px(x + 2, y + hy + 2, WM)
        cv.rect(x + 11, y + 8, 4, 5, K)
        cv.px(x + 12, y + 9, BL); cv.px(x + 13, y + 9, BR); cv.px(x + 12, y + 10, BR); cv.px(x + 13, y + 10, WM)
        cv.px(x + 12, y + 11, BR); cv.px(x + 13, y + 11, WM)
        return
    # ---- open: recess
    cv.rect(x, y, W, H, K)
    cv.rect(x + 1, y + 1, W - 2, H - 2, WD)            # the thickness of the wood (top + left seen)
    cv.hl(x + 1, y + H - 2, W - 2, WM); cv.vl(x + W - 2, y + 2, H - 3, WM)
    px0, py0 = x + 3, y + 3                              # painted panel 11 x 17
    cv.rect(px0 - 1, py0 - 1, 12, 18, K)
    cv.rect(px0, py0, 10, 16, BD)
    cv.hl(px0, py0, 10, BM); cv.vl(px0, py0, 16, BM)
    # 3 lamps in a neat row
    lamp = [(RL, RD), (BR, WM), (BC, BM)]
    for n, (on, off) in enumerate(lamp):
        lit = (lights >> n) & 1
        cv.rect(px0 + 1 + n * 3, py0 + 2, 2, 2, on if lit else off)
        if lit:
            cv.px(px0 + 1 + n * 3, py0 + 2, SL)
    # brass gauge
    cv.art(px0 + 1, py0 + 6, ['.kkkk.', 'kbBBbk', 'kBBkBk', 'kBkBBk', 'kbBBmk', '.kkkk.'], LEG)
    # two switches
    cv.vl(px0 + 8, py0 + 6, 2, SL); cv.vl(px0 + 8, py0 + 9, 2, SL)
    cv.px(px0 + 8, py0 + 8, K)
    # brass rivets, neat row
    for i in (1, 4, 7):
        cv.px(px0 + i, py0 + 14, BR)
    # ---- the leaf, swung to the left: its bark face foreshortened, its sawn edge to us
    lx = x - 9
    cv.rect(lx, y - 2, 9, H + 3, K)
    cv.px(lx, y - 2, None); cv.px(lx, y + H, None); cv.px(lx + 1, y - 2, None); cv.px(lx + 1, y + H, None)
    cv.px(lx, y - 1, None); cv.px(lx, y + H - 1, None)
    cv.rect(lx + 2, y - 1, 6, H + 1, WM)
    cv.px(lx + 1, y, WM); cv.vl(lx + 1, y + 1, H - 2, WM)
    cv.vl(lx + 6, y - 1, H + 1, WC); cv.vl(lx + 7, y - 1, H + 1, WL)       # sawn edge (thickness)
    cv.vl(lx + 5, y - 1, H + 1, K)
    cv.vl(lx + 2, y + 2, 5, WL); cv.vl(lx + 3, y + 10, 6, WL); cv.vl(lx + 3, y + 3, 4, WD); cv.vl(lx + 2, y + 13, 5, WD)
    cv.px(lx + 1, y + 9, BR); cv.px(lx + 1, y + 10, BL)                       # the ring pull, edge on
    for hy in (3, 15):                                   # hinges bridge leaf and frame
        cv.rect(x - 2, y + hy, 4, 4, K)
        cv.px(x - 1, y + hy + 1, BL); cv.px(x, y + hy + 1, BR)
        cv.px(x - 1, y + hy + 2, BR); cv.px(x, y + hy + 2, WM)


def brass_tag(cv, x, y, num='07'):
    """11x9 numbered brass tag on a nail"""
    cv.px(x + 5, y, SL); cv.px(x + 5, y + 1, K)
    cv.rect(x, y + 1, 11, 8, K)
    cv.px(x + 5, y + 1, SM)
    cv.rect(x + 1, y + 2, 9, 6, BR)
    cv.hl(x + 1, y + 2, 9, BL)
    cv.hl(x + 1, y + 7, 9, WM)
    text(cv, x + 2, y + 3, num, K)
    cv.hl(x + 2, y + 2, 7, BL)


def leaf_sliver(cv, x, y, d=1):
    cv.px(x, y, GM); cv.px(x + d, y, GL); cv.px(x + d, y + 1, GM)


def creeper_leaf(cv, x, y, d=1):
    """a full bayou creeper leaf (the plant, not the cable)"""
    cv.px(x, y, GD)
    cv.px(x + d, y - 1, GL); cv.px(x + d, y, GM); cv.px(x + 2 * d, y - 1, GL)
    cv.px(x + 2 * d, y, GM); cv.px(x + d, y + 1, GD); cv.px(x + 3 * d, y, GD)


def clasp_v(cv, x, y, w=8):
    """carved wooden clasp with a brass pin: holds a cable to the tray"""
    cv.rect(x - 1, y, w + 2, 5, K)
    cv.rect(x, y + 1, w, 3, WM)
    cv.hl(x, y + 1, w, WL)
    cv.hl(x, y + 3, w, WD)
    cv.px(x + w // 2 - 1, y + 2, BL); cv.px(x + w // 2, y + 2, BR)


def cable_tray_v(cv, x, y, hh, phase=0, leaves=True):
    """vertical cable tray, 8 px wide: two wooden rails, the two decorative cords in between,
    a clasp every 16 px, creeper woven through. Tiles every 16 px."""
    for j in range(hh):
        yy = y + j
        cv.px(x, yy, K); cv.px(x + 1, yy, WL)
        cv.px(x + 2, yy, DG); cv.px(x + 3, yy, GD)
        cv.px(x + 4, yy, DB); cv.px(x + 5, yy, DBS)
        cv.px(x + 6, yy, WD); cv.px(x + 7, yy, K)
        t = (j + phase) % 16
        if leaves:
            # the creeper strand crosses the cords once per tile (woven, not stuck on)
            if 8 <= t <= 11:
                cv.px(x + 2 + (t - 8), yy, GM)
            if t == 12:
                cv.px(x + 5, yy, GM)
    for j in range(-((phase) % 16), hh, 16):
        if 0 <= j <= hh - 5:
            clasp_v(cv, x, y + j)
        if leaves:
            a = y + j + 7
            if y <= a < y + hh - 1:
                cv.px(x - 1, a, GM); cv.px(x - 2, a, GL); cv.px(x - 2, a + 1, GM); cv.px(x - 3, a, K)
                cv.px(x - 1, a - 1, K); cv.px(x - 2, a - 1, K); cv.px(x - 1, a + 1, K); cv.px(x - 2, a + 2, K)
            b = y + j + 13
            if y <= b < y + hh - 1:
                cv.px(x + 8, b, GM); cv.px(x + 9, b, GL); cv.px(x + 9, b - 1, GM); cv.px(x + 10, b, K)
                cv.px(x + 8, b + 1, K); cv.px(x + 9, b + 1, K); cv.px(x + 8, b - 1, K); cv.px(x + 9, b - 2, K)


def cable_tray_h(cv, x, y, w, phase=0, leaves=True):
    """horizontal tray, 7 px tall, hung under / laid on a limb"""
    for i in range(w):
        xx = x + i
        cv.px(xx, y, K); cv.px(xx, y + 1, WL)
        cv.px(xx, y + 2, DG); cv.px(xx, y + 3, GD)
        cv.px(xx, y + 4, DB); cv.px(xx, y + 5, DBS)
        cv.px(xx, y + 6, WD); cv.px(xx, y + 7, K)
        t = (i + phase) % 16
        if leaves and 8 <= t <= 11:
            cv.px(xx, y + 2 + (t - 8), GM)
    for i in range(-(phase % 16), w, 16):
        if 0 <= i <= w - 5:
            cv.rect(x + i, y - 1, 5, 10, K)
            cv.rect(x + i + 1, y, 3, 8, WM); cv.vl(x + i + 1, y, 8, WL); cv.vl(x + i + 3, y, 8, WD)
            cv.px(x + i + 2, y + 3, BL); cv.px(x + i + 2, y + 4, BR)
        if leaves:
            a = x + i + 9
            if x <= a < x + w - 2:
                cv.px(a, y + 8, GM); cv.px(a + 1, y + 8, GL); cv.px(a + 1, y + 9, GM)
                cv.px(a - 1, y + 8, K); cv.px(a + 2, y + 8, K); cv.px(a, y + 9, K); cv.px(a + 1, y + 10, K); cv.px(a + 2, y + 9, K)


def tray_elbow(cv, x, y):
    """carved corner block where a tray turns: 10x10 with a brass boss"""
    cv.rect(x, y, 10, 10, K)
    cv.rect(x + 1, y + 1, 8, 8, WM)
    cv.hl(x + 1, y + 1, 8, WL); cv.vl(x + 1, y + 1, 8, WL)
    cv.hl(x + 1, y + 8, 8, WD); cv.vl(x + 8, y + 1, 8, WD)
    cv.rect(x + 3, y + 3, 4, 4, K)
    cv.px(x + 4, y + 4, BL); cv.px(x + 5, y + 4, BR); cv.px(x + 4, y + 5, BR); cv.px(x + 5, y + 5, WM)


def trellis(cv, x, y, hh, seed=5, side=-1):
    """16 px wide garden trellis standing off the trunk: carved bracket arms, ladder slats,
    the two cords trained up it, creeper woven round the slats"""
    rnd = random.Random(seed)
    # bracket arms (top and bottom) reach back to the trunk on the left
    for by in (y + 2, y + hh // 2 - 2, y + hh - 14):
        if side < 0:
            cv.rect(x - 6, by, 10, 5, K)
            cv.rect(x - 5, by + 1, 8, 3, WM); cv.hl(x - 5, by + 1, 8, WL); cv.hl(x - 5, by + 3, 8, WD)
            cv.line(x - 6, by + 9, x - 1, by + 5, K); cv.line(x - 6, by + 8, x - 2, by + 5, WM)   # brace
            cv.px(x - 4, by + 2, BL); cv.px(x - 3, by + 2, BR)
        else:
            cv.rect(x + 12, by, 10, 5, K)
            cv.rect(x + 13, by + 1, 8, 3, WM); cv.hl(x + 13, by + 1, 8, WL); cv.hl(x + 13, by + 3, 8, WD)
            cv.line(x + 21, by + 9, x + 16, by + 5, K); cv.line(x + 21, by + 8, x + 17, by + 5, WM)
            cv.px(x + 18, by + 2, BL); cv.px(x + 19, by + 2, BR)
    # cords first (behind the lattice)
    for j in range(hh):
        yy = y + j
        cv.px(x + 6, yy, DG); cv.px(x + 7, yy, GD)
        cv.px(x + 9, yy, DB); cv.px(x + 10, yy, DBS)
    # diamond lattice of thin strips (a garden trellis, not a ladder)
    for j in range(hh):
        yy = y + j
        t = j % 12
        a = 3 + (t if t < 6 else 12 - t) * 10 // 6
        b = 13 - (t if t < 6 else 12 - t) * 10 // 6
        cv.px(x + a, yy, WL); cv.px(x + a + 1, yy, WM)
        cv.px(x + b, yy, WL); cv.px(x + b - 1, yy, WM)
    for j in range(hh):
        yy = y + j
        for cx in (x + 1, x + 13):
            cv.px(cx - 1, yy, K); cv.px(cx, yy, WL); cv.px(cx + 1, yy, WD); cv.px(cx + 2, yy, K)
    cv.rect(x - 1, y - 2, 18, 4, K); cv.hl(x, y - 1, 16, WC); cv.hl(x, y, 16, WM)        # top rail
    # creeper: one strand zigzags up the lattice, a leaf at each turn
    j = 5; side_ = 1
    while j < hh - 8:
        x0, x1 = (x + 4, x + 11) if side_ > 0 else (x + 11, x + 4)
        for k in range(8):
            cv.px(x0 + (x1 - x0) * k // 7, y + j + k * 5 // 7, GM)
        creeper_leaf(cv, x1 - (2 if side_ > 0 else -2), y + j + 6, side_)
        creeper_leaf(cv, x0 + (1 if side_ > 0 else -1), y + j + 1, -side_)
        j += 9; side_ = -side_


def vine_bracket(cv, x, y):
    """16x16: carved hanger + wooden pulley + brass-ringed collar. Sits under a limb (limb
    bottom = y); the climbable vine (vine_r4 middle pieces) starts at y+16, centred on x+8."""
    # mount plate under the limb
    cv.rect(x + 2, y, 12, 4, K)
    cv.rect(x + 3, y + 1, 10, 2, WM); cv.hl(x + 3, y + 1, 10, WL)
    cv.px(x + 4, y + 1, BL); cv.px(x + 11, y + 1, BL)
    # cheek block with the pulley wheel
    cv.art(x + 2, y + 3, [
        '..kkkkkkkk..',
        '.kmllllllmk.',
        'kmlkkkkkklmk',
        'kmkllllmmkdk',
        'kmklbBmmdkdk',
        'kmklbbmmdkdk',
        'kmkmmmdddkdk',
        '.kdkkkkkkdk.',
        '..kddddddk..',
        '...kkkkkk...',
    ], LEG)
    # the cords come in over the wheel (bright: they belong to the climbable vine)
    cv.px(x + 4, y + 5, GM); cv.px(x + 4, y + 4, GM)
    cv.px(x + 11, y + 5, BM); cv.px(x + 11, y + 4, BM)
    # carved collar with a brass ring
    cv.rect(x + 4, y + 12, 8, 4, K)
    cv.hl(x + 5, y + 12, 6, WL)
    cv.hl(x + 5, y + 13, 6, BR); cv.px(x + 5, y + 13, BL)
    cv.hl(x + 5, y + 14, 6, WM)
    cv.px(x + 6, y + 15, GM); cv.px(x + 7, y + 15, GD); cv.px(x + 8, y + 15, BM); cv.px(x + 9, y + 15, BD)


def vine(cv, x, y, n, plug=True):
    """the real vine_r4 pieces (unchanged): n middle pieces then the plug"""
    order = ['m1', 'm2', 'm3', 'm4', 'm5']
    for k in range(n):
        f = frame(os.path.join(T, 'art', 'vine_r4', '1x', order[k % 5], 'idle.png'), 0, 16, 16, vertical=False)
        cv.paste(f, x, y + 16 * k)
    if plug:
        f = frame(os.path.join(T, 'art', 'vine_r4', '1x', 'bot', 'idle.png'), 0, 16, 16, vertical=False)
        cv.paste(f, x, y + 16 * n)


def birdhouse(cv, x, y, eye=True, light=True):
    """28x32 birdhouse junction box: red painted shingle roof, round door, perch, brass terminal
    strip, link lamp. The MockingBytes' nest; its cords leave at the bottom centre (x+11..x+16)."""
    # roof: gable, 28 wide, 11 tall
    for j in range(11):
        hw = 1 + (j * 13) // 10
        x0 = x + 14 - hw
        cv.hl(x0, y + j, hw * 2, RL)
        cv.hl(x + 14 + hw // 3, y + j, hw - hw // 3, RD)      # right slope in shade
        cv.px(x0 - 1, y + j, K); cv.px(x0 + hw * 2, y + j, K)
        if j % 3 == 2:                                        # shingle rows
            for i in range(x0 + (j % 2), x + 14 + hw // 3, 2):
                cv.px(i, y + j, RD)
        if j > 1:
            cv.px(x0, y + j, BL) if j % 3 == 0 else None
    cv.hl(x + 13, y - 1, 2, K)
    cv.hl(x - 1, y + 11, 30, K)
    cv.px(x + 13, y, BL)
    bx, by = x + 4, y + 12
    cv.rect(bx - 1, by, 22, 17, K)
    cv.rect(bx, by, 20, 16, WL)
    cv.rect(bx + 15, by, 5, 16, WM)
    cv.hl(bx, by, 20, WD)                         # shadow of the eave
    cv.vl(bx, by + 1, 15, WC)
    cv.vl(bx + 3, by + 1, 3, WM); cv.vl(bx + 12, by + 9, 3, WM); cv.vl(bx + 17, by + 2, 4, WD)
    # round door, 8x8
    cv.art(bx + 5, by + 2, ['..dddd..', '.dkkkkd.', 'dkkkkkkm', 'dkkkkkkm', 'dkkkkkkm', 'dkkkkkkm', '.dkkkkm.', '..mmmm..'], LEG)
    if eye:
        cv.art(bx + 6, by + 4, ['.bb.bb', 'bkb.kb', '.b..b.'], LEG)
    # perch
    cv.rect(bx + 7, by + 10, 4, 3, K); cv.px(bx + 8, by + 11, WC); cv.px(bx + 9, by + 11, WL)
    # link lamp
    cv.rect(bx + 15, by + 6, 4, 4, K)
    cv.px(bx + 16, by + 7, SL if light else BM); cv.px(bx + 17, by + 7, BC if light else BM)
    cv.px(bx + 16, by + 8, BC if light else BD); cv.px(bx + 17, by + 8, BM if light else BD)
    # brass terminal strip
    cv.rect(bx - 1, by + 13, 22, 4, K)
    cv.hl(bx, by + 14, 20, BR); cv.hl(bx, by + 15, 20, WM)
    cv.px(bx, by + 14, BL); cv.px(bx + 1, by + 14, BL)
    for i in (4, 9, 14, 18):
        cv.px(bx + i, by + 14, K)
    # cord stubs
    cv.rect(bx + 6, by + 17, 8, 3, K)
    for i, c in enumerate((WL, DG, GD, DB, DBS, WD)):
        cv.vl(bx + 7 + i, by + 17, 3, c)


# ---------------------------------------------------------------- flume


FLUME_H = 15


def _flume_col(cv, xx, y, t, foam=False):
    cv.px(xx, y, K)
    cv.px(xx, y + 1, WM)                                      # far wall rim
    cv.px(xx, y + 2, WD)                                      # far wall, inside, in shade
    cv.px(xx, y + 3, SL if (t in (3, 4, 11) or foam) else BC)  # water, foam ticks
    cv.px(xx, y + 4, BM if t in (6, 7, 13) else BC)
    cv.px(xx, y + 5, BC if t in (1, 2, 9, 10) else BM)
    cv.px(xx, y + 6, K)
    cv.px(xx, y + 7, WC)                                      # near wall: sawn top edge
    cv.px(xx, y + 8, WL); cv.px(xx, y + 9, WL)                # upper board, flat
    cv.px(xx, y + 10, K)                                      # gap between the two boards
    cv.px(xx, y + 11, WL); cv.px(xx, y + 12, WL)              # lower board, flat
    cv.px(xx, y + 13, WM)
    cv.px(xx, y + 14, K)


def flume_seg(cv, x, y, w=32, phase=0, cleat=True, x_origin=None):
    """plank log flume, side view: 32 px tile, 15 px tall (+3 px rib foot). Two flat boards with
    staggered butt joints and nails, a pegged rib every 32 px, water running along the top."""
    xo = x if x_origin is None else x_origin
    for i in range(w):
        xx = x + i
        g = (xx - xo) % 32
        _flume_col(cv, xx, y, (xx - xo + phase) % 16)
        if g == 20:                                           # butt joint, upper board
            cv.vl(xx, y + 7, 3, K)
        if g in (18, 22):
            cv.px(xx, y + 8, WD)                              # nails
        if g == 10:                                           # butt joint, lower board
            cv.vl(xx, y + 11, 3, K)
        if g in (8, 12):
            cv.px(xx, y + 12, WD)
        if g in (5, 6, 7, 27, 28):                            # grain
            cv.px(xx, y + 9, WM)
        if g in (14, 15, 16, 24, 25):
            cv.px(xx, y + 11, WC)
    if cleat:
        for i in range(w):
            if (x + i - xo) % 32 == 0 and i <= w - 5:
                rib(cv, x + i, y)


def rib(cv, x, y):
    """carved rib that clamps the flume boards: 5 px wide, pegged with brass"""
    cv.rect(x, y + 5, 5, 12, K)
    cv.rect(x + 1, y + 6, 3, 10, WM); cv.vl(x + 1, y + 6, 10, WL); cv.vl(x + 3, y + 6, 10, WD)
    cv.px(x + 2, y + 8, BL); cv.px(x + 2, y + 12, BR)
    cv.rect(x - 1, y + 15, 7, 3, K); cv.hl(x, y + 16, 5, WM); cv.px(x, y + 16, WL)


def flume_chute(cv, x, y, drop=8):
    """16 px chute: the trough steps down `drop` px to the left (water runs left, white)"""
    for i in range(16):
        dy = round(drop * (15 - i) / 15)
        _flume_col(cv, x + i, y + dy, (i * 5) % 16, foam=(i % 3 != 1))
        cv.px(x + i, y + dy + 4, SL if i % 4 == 0 else BC)


def trestle(cv, x, y, hh):
    """flume trestle, 24 px wide: one stout post, carved knee braces, a cap beam"""
    post(cv, x + 9, y, hh, 6)
    for d in (-1, 1):
        for k in range(8):
            xx = x + 11 + d * (3 + k) + (0 if d > 0 else 1)
            cv.px(xx, y + 12 - k, WL if d < 0 else WM); cv.px(xx, y + 13 - k, K); cv.px(xx, y + 11 - k, K)
    beam(cv, x, y, 24, 5)
    bolt(cv, x + 3, y + 1); bolt(cv, x + 19, y + 1)
    for j in range(22, hh - 6, 24):
        cv.px(x + 11, y + j, BL); cv.px(x + 12, y + j, BR)


def flume_log(cv, x, y):
    """a log riding the flume (its top shows above the near wall), 30x8, moving left"""
    cv.art(x, y, [
        '..kkkkkkkkkkkkkkkkkkkkkkkkkk..',
        '.kcckllllllllllllllllllllllmk.',
        'kcllckllmllllllmmllllllllmmmdk',
        'kclcckmmmmmdmmmmmmmdmmmmmmmddk',
        'kclcckmmmmmmmmdmmmmmmmmdmmmddk',
        'kcllckmmdmmmmmmdmmmmmmdmmmdddk',
        '.kcckdddddddddddddddddddddddk.',
    ], LEG)
    for (i, j, c) in ((-2, 4, SL), (-3, 2, SL), (-1, 6, SL), (-4, 5, BC), (-2, 1, BC), (-5, 3, SL), (-6, 6, SL),
                      (30, 6, SL), (32, 5, BC)):
        cv.px(x + i, y + j, c)


# ---------------------------------------------------------------- rope work, lantern, signs


def pulley_block(cv, x, y):
    """10x12 rope-and-wood pulley block (wooden cheeks, wheel, brass axle)"""
    cv.art(x, y, [
        '...kkkk...',
        '..kmllmk..',
        '.kmlllmdk.',
        'kmlkkkkmdk',
        'kmkcllmkdk',
        'kmklbBmkdk',
        'kmklbbdkdk',
        'kmkmmddkdk',
        'kmdkkkkddk',
        '.kmmddddk.',
        '..kddddk..',
        '...kkkk...',
    ], LEG)


def hook(cv, x, y):
    cv.art(x, y, ['.kk..', '.ksk.', '.ksk.', 'k.ksk', 'kskwk', 'kswsk', '.kkk.'], LEG)


def plank_bundle(cv, x, y, w=22):
    """planks tied with rope, 22x9"""
    cv.rect(x, y, w, 9, K)
    for r, c in ((1, WL), (2, WM), (3, K), (4, WL), (5, WM), (6, K), (7, WM)):
        cv.hl(x + 1, y + r, w - 2, c)
    cv.vl(x + 1, y + 1, 2, WC); cv.vl(x + 1, y + 4, 2, WC); cv.px(x + 1, y + 7, WC)
    for rx in (x + 6, x + w - 8):
        cv.vl(rx, y, 9, MUDL); cv.vl(rx + 1, y, 9, WM)
        cv.px(rx, y, K); cv.px(rx + 1, y, K); cv.px(rx, y + 8, K); cv.px(rx + 1, y + 8, K)
        cv.vl(rx - 1, y + 1, 7, K)


def lantern(cv, x, y, f=0):
    """8x12 brass lantern (hangs from x+3..x+4); f = flicker frame 0/1/2"""
    cv.art(x, y, [
        '...kk...',
        '..kBbk..',
        '.kbbbmk.',
        'kkkkkkkk',
        'kbBBBbmk',
        'kbBBBbmk',
        'kbBBBbmk',
        'kbbBbbmk',
        'kkkkkkkk',
        '.kbbmmk.',
        '..kkkk..',
    ], LEG)
    core = [(2, 4, 3, 3, SL)] if f == 0 else ([(3, 4, 2, 3, SL)] if f == 1 else [(3, 5, 2, 2, SL)])
    cv.rect(x + 1, y + 4, 5, 4, BR)
    cv.rect(x + 2, y + 4, 3, 4, BL)
    if f == 2:
        cv.rect(x + 2, y + 4, 3, 1, BR)
    for (i, j, w, hh, c) in core:
        cv.rect(x + i, y + j, w, hh, c)
    cv.vl(x + 6, y + 4, 4, WM)


def lantern_post(cv, x, y, hh, f=0, side=1):
    """carved post with a curled arm; the lantern hangs from the arm. x,y = top left of post"""
    post(cv, x, y + 4, hh - 4, 5)
    cv.rect(x - 1, y + hh - 3, 7, 3, K); cv.hl(x, y + hh - 2, 5, WM)
    # cap
    cv.rect(x - 1, y + 1, 7, 4, K); cv.hl(x, y + 2, 5, WL); cv.hl(x, y + 3, 5, WM)
    cv.rect(x + 1, y - 1, 3, 2, K); cv.px(x + 2, y, BR)
    # arm
    ax = x + 5 if side > 0 else x - 12
    cv.rect(ax, y + 7, 12, 4, K)
    cv.hl(ax + (0 if side > 0 else 1), y + 8, 11, WL); cv.hl(ax + (0 if side > 0 else 1), y + 9, 11, WM)
    # carved curl brace
    if side > 0:
        cv.line(x + 5, y + 17, x + 10, y + 11, K); cv.line(x + 5, y + 16, x + 9, y + 11, WM); cv.line(x + 5, y + 15, x + 8, y + 11, K)
        lx = ax + 5
    else:
        cv.line(x - 1, y + 17, x - 6, y + 11, K); cv.line(x - 1, y + 16, x - 5, y + 11, WM); cv.line(x - 1, y + 15, x - 4, y + 11, K)
        lx = ax
    cv.vl(lx + 3, y + 11, 2, SM); cv.vl(lx + 4, y + 11, 2, K)
    lantern(cv, lx, y + 13, f)


def sign(cv, x, y, label='MILL', arrow=1):
    """carved sign board 30x13 on two brass rings; arrow: 1 right, -1 left, 0 none"""
    w = sum(len(FONT[ch][0]) + 1 for ch in label) + 5 + (7 if arrow else 0)
    cv.rect(x, y, w, 11, K)
    cv.rect(x + 1, y + 1, w - 2, 9, WL)
    cv.hl(x + 1, y + 1, w - 2, WC)
    cv.hl(x + 1, y + 9, w - 2, WM)
    cv.px(x + 1, y + 1, BR); cv.px(x + w - 2, y + 1, BR); cv.px(x + 1, y + 9, BR); cv.px(x + w - 2, y + 9, BR)
    tx = x + 3 + (7 if arrow < 0 else 0)
    text(cv, tx, y + 3, label, WD)
    if arrow:
        ax = x + w - 9 if arrow > 0 else x + 3
        for i in range(6):
            cv.px(ax + i, y + 5, RD)
        tip = ax + 5 if arrow > 0 else ax
        d = -1 if arrow > 0 else 1
        cv.px(tip + d, y + 4, RD); cv.px(tip + d, y + 6, RD); cv.px(tip + 2 * d, y + 3, RD); cv.px(tip + 2 * d, y + 7, RD)
    return w


# ---------------------------------------------------------------- yard pieces


def board_end(cv, x, y, w=12, v=0):
    """one sawn board, end on: 12x4 incl. outline right/bottom; end grain arcs"""
    cv.rect(x, y, w + 1, 5, K)
    cv.rect(x + 1, y + 1, w - 1, 3, WC)
    cv.hl(x + 1, y + 3, w - 1, WL)
    a = 2 + (v * 3) % (w - 6)
    cv.hl(x + a, y + 1, 3, WL); cv.px(x + a - 1, y + 2, WL); cv.px(x + a + 3, y + 2, WL)


def lumber_stack(cv, x, y, cols=3, rows=5, tag=None, bw=12):
    """neat stack of sawn boards, ends to the viewer: layers on stickers, a foreshortened top
    and a shaded side (3D), bearers below. width = cols*bw+6, height = rows*6+8"""
    w = cols * bw + 1
    lh = 6                                                    # board 4 + sticker gap 2
    H = rows * lh
    # top face (boards run back)
    for j in range(4):
        xx = x + 4 - j
        cv.hl(xx, y + j, w, K if j == 0 else (WL if j % 2 else WC))
        cv.px(xx, y + j, K); cv.px(xx + w - 1, y + j, K)
        if j:
            for c in range(1, cols):
                cv.px(xx + c * bw, y + j, WM)
    # side face (right), in shade: board edges seen along their length
    for r in range(H):
        t = r % lh
        for j in range(4):
            yy = y + 4 + r - j - 1 + 1
            cv.px(x + w + j, yy - 0, K if t in (4, 5) else (WM if t == 0 else WD))
    for j in range(4):
        cv.px(x + w + j, y + 3 - j, K)
        cv.px(x + w + j, y + 4 + H - j, K)
    cv.vl(x + w + 4, y, H + 1, K)
    for r in range(rows):
        yy = y + 4 + r * lh
        for c in range(cols):
            board_end(cv, x + c * bw, yy, bw, v=r * 3 + c * 5 + x)
        # stickers under this layer
        cv.rect(x, yy + 4, w, 2, K)
        for sx in (x + 3, x + w - 8):
            cv.hl(sx, yy + 5, 5, WM) if r < rows - 1 else None
    # bearers
    by = y + 4 + H - 1
    for bx in (x + 2, x + w - 9):
        cv.rect(bx, by, 8, 4, K); cv.hl(bx + 1, by + 1, 6, WL); cv.hl(bx + 1, by + 2, 6, WM)
    # rope strap
    if rows >= 4:
        for sx in (x + bw - 2,):
            pass
    if tag:
        brass_tag(cv, x + w // 2 - 5, y + 4 + (rows // 2) * lh - 3, tag)


def sawhorse(cv, x, y, w=26):
    """sawhorse, 14 px tall"""
    beam(cv, x, y, w, 5)
    for lx, d in ((x + 3, -1), (x + w - 4, 1)):
        for j in range(9):
            o = d * (j // 3)
            cv.rect(lx + o - 1, y + 5 + j, 4, 1, K)
            cv.px(lx + o, y + 5 + j, WL); cv.px(lx + o + 1, y + 5 + j, WM)
    cv.hl(x + 5, y + 9, w - 10, K); cv.hl(x + 5, y + 10, w - 10, WM); cv.hl(x + 5, y + 11, w - 10, K)
    bolt(cv, x + 2, y + 1); bolt(cv, x + w - 4, y + 1)


def stump(cv, x, y, w=24, hh=12, kind='sapling'):
    """clean-cut stump with ring marks; kind: sapling / planter / plain / stool"""
    cv.rect(x, y + 3, w, hh - 3, K)
    cv.rect(x + 1, y + 3, w - 2, hh - 4, WM)
    cv.rect(x + 1, y + 3, w // 4, hh - 4, WL)
    cv.rect(x + w - w // 4 - 1, y + 3, w // 4, hh - 4, WD)
    for i in (5, 9, 14, 18):
        if i < w - 2:
            cv.vl(x + i, y + 7, 3, WD if i < w * 0.7 else K)
    # root flare
    cv.px(x - 1, y + hh - 1, K); cv.px(x - 1, y + hh - 2, K); cv.px(x, y + hh - 2, WL)
    cv.px(x + w, y + hh - 1, K); cv.px(x + w, y + hh - 2, K); cv.px(x + w - 1, y + hh - 2, WD)
    # cut face (ellipse, 6 tall)
    rows = [2, 0, 0, 0, 0, 2]
    for j, ins in enumerate(rows):
        cv.hl(x + ins, y + j, w - 2 * ins, K)
    for j, ins in enumerate([3, 1, 1, 3]):
        cv.hl(x + ins, y + 1 + j, w - 2 * ins, WC)
    if kind == 'planter':
        cv.hl(x + 4, y + 2, w - 8, WD); cv.hl(x + 3, y + 3, w - 6, WD)
        cv.hl(x + 5, y + 3, w - 10, K)
        # flowers
        for i, c in ((5, RL), (10, BL), (15, RL)):
            if i < w - 4:
                cv.vl(x + i + 1, y - 2, 4, GM)
                cv.px(x + i, y - 1, GL); cv.px(x + i + 2, y, GL)
                cv.rect(x + i, y - 5, 3, 3, c); cv.px(x + i + 1, y - 4, BR)
                cv.px(x + i, y - 5, None); cv.px(x + i + 2, y - 5, None)
    else:
        cv.hl(x + 6, y + 2, w - 12, WL); cv.hl(x + 5, y + 3, w - 10, WL)
        cv.hl(x + 9, y + 2, w - 18, WC); cv.hl(x + 8, y + 3, w - 16, WM)
        cv.hl(x + 10, y + 3, w - 20, WC)
    if kind == 'sapling':
        sx = x + w // 2
        cv.vl(sx, y - 7, 10, GM); cv.vl(sx + 1, y - 3, 6, GD)
        cv.art(sx - 5, y - 11, [
            '....kk.kk..',
            '.kkkhgkhhk.',
            'khhgkgkhggk',
            'kggggkgggk.',
            '.kkkGkGkk..',
        ], LEG)
        cv.px(sx - 2, y - 5, GL); cv.px(sx - 1, y - 5, GM); cv.px(sx + 2, y - 4, GL); cv.px(sx + 3, y - 5, GM)
    if kind == 'stool':
        pass


def machine_panel(cv, x, y, lights=1, needle=0):
    """painted machine cabinet 26x34: wood-paneled casing with carved trim, a red plate with a
    brass gauge, a blue plate with lever and lamps, rivets in neat rows"""
    W, H = 26, 34
    cv.rect(x, y, W, H, K)
    cv.rect(x + 1, y + 1, W - 2, H - 2, WM)
    cv.vl(x + 1, y + 1, H - 2, WL); cv.hl(x + 1, y + 1, W - 2, WL)
    cv.vl(x + W - 2, y + 1, H - 2, WD); cv.hl(x + 1, y + H - 2, W - 2, WD)
    # carved cornice
    cv.rect(x - 1, y - 3, W + 2, 4, K); cv.hl(x, y - 2, W, WC); cv.hl(x, y - 1, W, WL)
    for i in range(2, W - 2, 4):
        cv.px(x + i, y - 1, WD)
    # red plate + gauge
    cv.rect(x + 3, y + 3, 20, 13, K)
    cv.rect(x + 4, y + 4, 18, 11, RL)
    cv.hl(x + 4, y + 14, 18, RD); cv.vl(x + 21, y + 4, 11, RD)
    for i in (5, 20):
        cv.px(x + i, y + 5, BL); cv.px(x + i, y + 13, BL)
    cv.art(x + 8, y + 5, [
        '..kkkkk..',
        '.kbBBBbk.',
        'kbBBBBBbk',
        'kBBBBBBBk',
        'kBBBkBBBk',
        'kbBBBBBmk',
        '.kbbbmmk.',
        '..kkkkk..',
    ], LEG)
    nd = [(-2, -1), (-1, -2), (0, -2), (1, -2), (2, -1)][needle % 5]
    cv.line(x + 12, y + 9, x + 12 + nd[0], y + 9 + nd[1], K)
    cv.px(x + 12 + nd[0], y + 9 + nd[1], RD)
    # blue plate: lever, lamps
    cv.rect(x + 3, y + 17, 20, 13, K)
    cv.rect(x + 4, y + 18, 18, 11, BM)
    cv.hl(x + 4, y + 28, 18, BD); cv.vl(x + 21, y + 18, 11, BD)
    cv.hl(x + 4, y + 18, 18, BC)
    for i in (5, 20):
        cv.px(x + i, y + 19, BL); cv.px(x + i, y + 27, BL)
    # lever in a slot
    cv.rect(x + 7, y + 21, 3, 7, K); cv.vl(x + 8, y + 22, 5, BD)
    cv.rect(x + 6, y + 21, 5, 3, K); cv.px(x + 7, y + 22, SL); cv.px(x + 8, y + 22, SM); cv.px(x + 9, y + 22, SD)
    # lamps
    for n, (on, off) in enumerate([(RL, RD), (BL, WM), (SL, BD)]):
        lit = (lights >> n) & 1
        cv.rect(x + 12 + n * 3 - 0, y + 21, 3, 3, K)
        cv.px(x + 13 + n * 3, y + 22, on if lit else off)
    cv.rect(x + 13, y + 25, 7, 2, K); cv.hl(x + 14, y + 25, 5, BC if lights & 1 else BD)
    # feet
    cv.rect(x + 1, y + H, 5, 2, K); cv.rect(x + W - 6, y + H, 5, 2, K)
    cv.hl(x + 2, y + H, 3, WM); cv.hl(x + W - 5, y + H, 3, WD)


# ---------------------------------------------------------------- wheel, saw


def water_wheel(cv, cx, cy, R=28, a0=0.0, n=8, np_=16):
    """wooden water wheel, drawn for each angle (never a rotated bitmap). a0 in radians.
    8 spokes, a double rim, 16 paddle boards, a brass hub."""
    cls = {}
    r0, r1 = R - 9, R - 4                                     # rim band
    for y in range(-R - 2, R + 3):
        for x in range(-R - 2, R + 3):
            r = math.hypot(x, y)
            th = math.atan2(y, x)
            c = 0
            k = round((th - a0) / (2 * math.pi / n))
            sa = a0 + k * 2 * math.pi / n
            perp = abs(-x * math.sin(sa) + y * math.cos(sa))
            along = x * math.cos(sa) + y * math.sin(sa)
            kp = round((th - a0) / (2 * math.pi / np_))
            pa = a0 + kp * 2 * math.pi / np_
            pperp = abs(-x * math.sin(pa) + y * math.cos(pa))
            if r1 - 1.5 <= r <= R + 0.5 and pperp <= 2.1:
                c = 4                                         # paddle board
            if c == 0 and r0 <= r <= r1:
                c = 3                                         # rim
            if c == 0 and r < r0 and perp <= 1.7 and along > 0:
                c = 2                                         # spoke
            if c == 0 and 9.5 <= r <= 11.6:
                c = 7                                         # inner ring
            if r <= 5.3:
                c = 5                                         # hub
            if r <= 2.2:
                c = 6
            if c:
                cls[(x, y)] = (c, kp if c == 4 else k)
    for (x, y), (c, k) in cls.items():
        edge = False
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = cls.get((x + dx, y + dy))
            if q is None or (q[0] != c and (dx > 0 or dy > 0)) or (c == 4 and q[0] == 4 and q[1] != k):
                edge = True
        lit = (-x - y)                                        # light from the upper left
        r = math.hypot(x, y)
        if edge and c != 6:
            col = K
        elif c == 4:
            col = WC if lit > -4 else WL
        elif c == 3:
            col = (WC if r > r1 - 2 else WL) if lit > 8 else (WL if lit > -10 else WM)
        elif c == 2:
            col = WL if lit > -6 else WM
        elif c == 7:
            col = WL if lit > 0 else WM
        elif c == 5:
            col = BL if (x < 0 and y < 0) else (BR if lit > -3 else WM)
        else:
            col = SL if (x <= 0 and y <= 0) else SD
        cv.px(cx + x, cy + y, col)


def saw_blade(cv, cx, cy, R=22, a0=0.0, teeth=18):
    """big circular saw blade, steel, drawn per angle"""
    cls = {}
    for y in range(-R - 2, R + 3):
        for x in range(-R - 2, R + 3):
            r = math.hypot(x, y)
            th = math.atan2(y, x) - a0
            saw = ((th * teeth / (2 * math.pi)) % 1.0)
            edge_r = R - 4.2 * saw
            if r <= edge_r:
                cls[(x, y)] = r
    for (x, y), r in cls.items():
        edge = any((x + dx, y + dy) not in cls for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        lit = -x - y
        if edge:
            col = K
        elif r > R - 6:
            col = SL if lit > 16 else (SM if lit > -10 else SD)
        elif r > R - 7.2:
            col = SD
        elif r > 6:
            col = SL if (lit > 4 and abs(x - y) < 4) else (SM if lit > -10 else SD)
        elif r > 4.6:
            col = K
        else:
            col = BL if (x < 0 and y < 0) else (BR if lit > -3 else WM)
        cv.px(cx + x, cy + y, col)


def saw_guard(cv, cx, cy, R=26):
    """wooden slat guard over the upper half of the blade: an arched hoop + radial slats with
    brass rivets, a brass hub cap; the blade shows between the slats"""
    cls = {}
    slats = [math.pi + k * math.pi / 4 for k in range(1, 4)]
    for y in range(-R - 1, 4):
        for x in range(-R - 1, R + 2):
            r = math.hypot(x, y)
            c = 0
            if R - 4.5 <= r <= R and y <= 2:
                c = 1
            else:
                for n_, sa in enumerate(slats):
                    perp = abs(-x * math.sin(sa) + y * math.cos(sa))
                    along = x * math.cos(sa) + y * math.sin(sa)
                    if perp <= 2.4 and 4 < along < R - 3:
                        c = 2 + n_
                if r <= 6.5 and y <= 2:
                    c = 9
            if c:
                cls[(x, y)] = c
    for (x, y), c in cls.items():
        edge = False
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = cls.get((x + dx, y + dy))
            if q is None or (q != c and (dx > 0 or dy > 0)):
                edge = True
        lit = -x - y
        r = math.hypot(x, y)
        if edge:
            col = K
        elif c == 1:
            col = WC if (r > R - 2.5 and lit > 0) else (WL if lit > -8 else WM)
        elif c == 9:
            col = BL if (x < 0 and y < -1) else (BR if lit > -2 else WM)
        else:
            col = WL if lit > 2 else WM
        cv.px(cx + x, cy + y, col)
    # rivets where the slats meet the hoop
    for sa in slats:
        bx = cx + round((R - 2) * math.cos(sa)); by = cy + round((R - 2) * math.sin(sa))
        if by <= cy:
            cv.px(bx, by, BR)


# ---------------------------------------------------------------- nature


def canopy(cv, blobs, seed=2, cols=(GD, GM, GL), outline=True, tex=True):
    """leafy cartoon foliage: clumps (cx, cy, r), painted back to front; each clump has a lit
    upper left, a shaded lower right, and rows of little leaf crescents"""
    d, m, l = cols
    for n, (cx, cy, r) in enumerate(blobs):
        mem = set()
        for y in range(int(cy - r - 1), int(cy + r + 2)):
            for x in range(int(cx - r - 1), int(cx + r + 2)):
                # scalloped edge
                a = math.atan2(y - cy, x - cx)
                rr = r + 1.2 * math.sin(a * max(5, int(r * 0.9)) + n)
                if (x - cx) ** 2 + (y - cy) ** 2 <= rr * rr:
                    mem.add((x, y))
        if outline:
            for (x, y) in mem:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if (x + dx, y + dy) not in mem:
                        cv.px(x + dx, y + dy, K)
        for (x, y) in mem:
            lit = (x - (cx - r * 0.25)) ** 2 + (y - (cy - r * 0.3)) ** 2 <= (r * 0.72) ** 2
            cv.px(x, y, m if lit else d)
        if not tex:
            continue
        for gy in range(int(cy - r), int(cy + r), 4):
            for gx in range(int(cx - r) + ((gy // 4) % 2) * 3, int(cx + r), 6):
                x, y = gx + (gy * 7 + n) % 2, gy
                pts = [(x, y + 1), (x + 1, y), (x + 2, y), (x + 3, y + 1)]
                if not all(p in mem for p in pts + [(x, y + 2), (x + 3, y + 2), (x - 1, y), (x + 4, y)]):
                    continue
                lit = (x - (cx - r * 0.25)) ** 2 + (y - (cy - r * 0.3)) ** 2 <= (r * 0.72) ** 2
                bright = (x - (cx - r * 0.35)) ** 2 + (y - (cy - r * 0.45)) ** 2 <= (r * 0.5) ** 2
                if bright:
                    for p in pts:
                        cv.px(p[0], p[1], l)
                    cv.px(x + 1, y + 1, l); cv.px(x + 2, y + 1, l)
                elif lit:
                    for p in pts:
                        cv.px(p[0], p[1], l if p != pts[3] else m)
                    cv.px(x + 1, y + 2, d); cv.px(x + 2, y + 2, d)
                else:
                    for p in pts[:3]:
                        cv.px(p[0], p[1], m)
                    cv.px(x + 2, y + 2, K) if outline else None


def earth(cv, x0, x1, y0, y1, seed=4):
    """dark packed soil: pebbles with a lit top, short dark strata, a few root curls"""
    rnd = random.Random(seed)
    cv.rect(x0, y0, x1 - x0, y1 - y0, WD)
    for yy in range(y0 + 2, y1 - 2, 5):
        xx = x0 + rnd.randrange(0, 12)
        while xx < x1 - 6:
            k = rnd.random()
            if k < 0.35:                                  # pebble
                w = rnd.choice((3, 4, 5))
                cv.hl(xx, yy, w, WM); cv.hl(xx - 1, yy + 1, w + 2, WM)
                cv.hl(xx, yy + 2, w + 1, K); cv.px(xx + w, yy + 1, K); cv.px(xx, yy, MUDL)
            elif k < 0.8:                                 # strata dash
                w = rnd.choice((4, 6, 9))
                cv.hl(xx, yy + 1, w, K); cv.px(xx + w, yy + 2, K)
            else:                                         # small stone pair
                cv.px(xx, yy, WM); cv.px(xx + 1, yy + 1, K); cv.px(xx + 3, yy + 2, WM); cv.px(xx + 4, yy + 3, K)
            xx += rnd.choice((12, 16, 20, 26))


def grass_ground(cv, x0, x1, y, depth, seed=4):
    """village ground: moss/grass lip over dark earth"""
    earth(cv, x0, x1, y + 6, y + depth, seed)
    for x in range(x0, x1):
        t = x % 16
        cv.px(x, y, GL)
        cv.px(x, y + 1, GL if t in (1, 2, 6, 9, 10, 13) else GM)
        cv.px(x, y + 2, GM)
        cv.px(x, y + 3, GM if t in (0, 3, 4, 8, 11, 12) else GD)
        cv.px(x, y + 4, GD)
        cv.px(x, y + 5, GD if t in (2, 5, 6, 10, 14) else K)
        cv.px(x, y + 6, GD if t in (6, 10) else K)
        if t in (6, 10):
            cv.px(x, y + 7, K)


def yard_ground(cv, x0, x1, y, depth, seed=6):
    """mill yard: swept packed earth with sawdust, over dark earth"""
    earth(cv, x0, x1, y + 5, y + depth, seed)
    for x in range(x0, x1):
        t = x % 16
        cv.px(x, y, MUDL)
        cv.px(x, y + 1, MUDL if t in (0, 1, 5, 6, 7, 12) else WM)
        cv.px(x, y + 2, WM); cv.px(x, y + 3, WM)
        cv.px(x, y + 4, WM if t in (2, 3, 9, 10, 11, 14) else WD)
        cv.px(x, y + 5, K if t in (4, 8, 13) else WD)
        if t in (3, 11):
            cv.px(x, y + 2, MUDL)


def boardwalk(cv, x0, x1, y, th=6):
    """plank deck: boards seen from the side, pegged"""
    cv.rect(x0, y, x1 - x0, th, K)
    for x in range(x0 + 1, x1 - 1):
        t = (x - x0) % 16
        if t == 15:
            continue
        cv.px(x, y + 1, WC); cv.px(x, y + 2, WL)
        for j in range(3, th - 1):
            cv.px(x, y + j, WM if j < th - 2 else WD)
        if t == 2 or t == 12:
            cv.px(x, y + 2, WD)
