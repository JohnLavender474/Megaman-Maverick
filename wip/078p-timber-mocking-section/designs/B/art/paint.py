"""Concept mockup: design B "The Flume" signature moment. 256x224 NES px, saved at 1x and 2x.

Run: python3 paint.py   (from any folder)
"""
import os
import random
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "../../../../.."))
FR = os.path.join(ROOT, "assets/sprites/frames")
W, H = 256, 224


def hx(s):
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16))


K = hx("000000")
GOLD, CREAM, OCHRE = hx("F8B800"), hx("FCE0A8"), hx("AC7C00")
MUDD, ORNG = hx("503000"), hx("FCA044")
G1, G2, G3 = hx("005800"), hx("00A800"), hx("58D854")
GR1, GR2, WHT = hx("7C7C7C"), hx("BCBCBC"), hx("F8F8F8")
SKIN = hx("F0D0B0")

bg = Image.new("RGB", (W, H), K)
P = bg.load()
rnd = random.Random(7)


def px(x, y, c, im=None):
    p = im or P
    if 0 <= x < W and 0 <= y < H:
        p[x, y] = c


def rect(x0, y0, x1, y1, c, im=None):
    for y in range(y0, y1):
        for x in range(x0, x1):
            px(x, y, c, im)


def rows(x, y, lines, cmap, im=None):
    """Stamp ASCII art. '.' = skip."""
    for j, ln in enumerate(lines):
        for i, ch in enumerate(ln):
            if ch != ".":
                px(x + i, y + j, cmap[ch], im)


# ---------------------------------------------------------------- sky
SKY_TOP, MUD_Y = 32, 144
for y in range(SKY_TOP, MUD_Y):
    for x in range(W):
        if y < 46:
            c = GOLD
        elif y < 50:   # sparse cream dots
            c = CREAM if (x % 4 == (0 if y % 2 == 0 else 2) and y % 2 == 0) else GOLD
        elif y < 54:   # checker
            c = CREAM if (x + y) % 2 == 0 else GOLD
        elif y < 58:   # sparse gold dots
            c = GOLD if (x % 4 == (0 if y % 4 < 2 else 2) and y % 2 == 0) else CREAM
        else:
            c = CREAM
        P[x, y] = c

# sun: low pale disc with a gold-free halo, behind the far trees
SUN = (118, 44)
for y in range(SKY_TOP, 64):
    for x in range(W):
        dx, dy = x - SUN[0], y - SUN[1]
        d2 = dx * dx + dy * dy
        if d2 <= 9 * 9:
            P[x, y] = CREAM
        elif d2 <= 13 * 13 and (x + y) % 2 == 0:
            P[x, y] = CREAM

# light shafts: stepped 2:1 diagonals of gold dither in the cream field (rows 4-6 only, P0 tiles)
SHAFTS = [(60, 10), (92, 8), (150, 9), (176, 7)]


def shafts():
    for (sx, wdt) in SHAFTS:
        for y in range(60, 110):
            off = (y - 60) // 2 * (-1 if sx < SUN[0] else 1)
            for i in range(wdt):
                x = sx + off + i
                if (x + y) % 2 == 0 and y % 2 == 0 and 0 <= x < W and P[x, y] == CREAM:
                    P[x, y] = GOLD


# ---------------------------------------------------------------- far tree line (gold lumps fading into mist)
def far_line():
    base = 110
    hs = []
    h = 14
    for x in range(W):
        if x % 2 == 0:
            h += rnd.choice([-2, -2, -1, -1, 0, 1, 1, 2, 2])
            h = max(6, min(30, h))
        hs.append(h)
    for x in range(W):
        top = base - hs[x]
        for y in range(top, 112):
            if y >= 104:   # fade into the mist
                keep = (x + y) % 2 == 0 and (y < 108 or x % 4 < 2)
            else:
                keep = True
            if keep:
                P[x, y] = GOLD


# ---------------------------------------------------------------- far cypress trunks (ochre, grey once in the mist)
def far_trunk(cx, w, top=32, stubs=()):
    for y in range(top, MUD_Y):
        flare = 0
        if y > 118:
            flare = (y - 118) // 6
        ww = w + flare * 2
        x0 = cx - ww // 2
        for x in range(x0, x0 + ww):
            if y < 112:
                P[x % W, y] = OCHRE
            else:
                # swallowed by the mist: light grey, broken up
                if not (y % 4 == 0 and (x + y // 4) % 3 == 0):
                    px(x, y, GR2)
    # branch stubs + moss tufts
    for n, so in enumerate(stubs):
        by, d, ln = top + so, (-1 if (n + cx) % 2 else 1), 5 + (so * 3 + cx) % 6
        if by >= 100:
            continue
        for i in range(ln):
            x = cx + d * (w // 2 + i)
            px(x, by - i // 3, OCHRE)
            px(x, by - i // 3 + 1, OCHRE)
        # hanging moss from the stub
        for i in range(2, ln, 2):
            x = cx + d * (w // 2 + i)
            for yy in range(by + 1, by + 4 + (i * 3) % 7):
                if yy < 104:
                    px(x, yy, OCHRE)


# ---------------------------------------------------------------- mist wisps (rows 7-8, grey palette)
def wisp(x0, y, ln, c=GR2):
    """A flat cloud streak: 2-3 rows, stepped ends."""
    for i in range(ln):
        px(x0 + i, y, c)
    for i in range(3, ln - 5):
        px(x0 + i, y - 1, c)
    for i in range(6, ln - 2):
        px(x0 + i, y + 1, c)


def mist():
    for (x0, y, ln) in [(-6, 114, 60), (70, 113, 46), (128, 115, 70), (196, 114, 70),
                        (20, 122, 50), (96, 124, 64), (176, 123, 40),
                        (-10, 131, 40), (120, 130, 30), (204, 135, 60), (186, 141, 60)]:
        wisp(x0, y, ln)
    for (x0, y, ln) in [(8, 118, 24), (84, 119, 30), (150, 119, 26), (216, 128, 26), (40, 127, 24)]:
        pass  # white wisps dropped: they would need a 5th background palette


# ---------------------------------------------------------------- near cypress trunks (black, backlit rim)
def near_trunk(x0, x1, rim_side, flare_from=116):
    """Black silhouette from the canopy to the mud. rim_side: +1 = lit on its right edge, -1 = left."""
    for y in range(SKY_TOP - 4, MUD_Y):
        f = 0
        if y > flare_from:
            f = ((y - flare_from) ** 2) // 90
        a, b = x0 - (f if rim_side < 0 or x0 > 0 else 0), x1 + (f if rim_side > 0 or x1 < W else 0)
        if rim_side > 0:
            a = x0
        else:
            b = x1
        for x in range(a, b):
            px(x, y, K)
        # rim light: broken ochre line 1 px inside the lit edge
        ex = b - 2 if rim_side > 0 else a + 1
        if y % 7 not in (0, 1) and y < 112 and y >= SKY_TOP:
            px(ex, y, OCHRE)
        if y % 11 in (3, 4, 5) and y < 112 and y >= SKY_TOP:
            px(ex - rim_side * 2, y, OCHRE)
        if y >= 112 and y % 5 not in (0, 1):
            px(ex, y, GR2)


def hang_moss(x, y0, ln, c=K, w=3):
    """Spanish moss: a ragged strand that tapers."""
    for i in range(ln):
        y = y0 + i
        ww = w if i < ln * 2 // 3 else max(1, w - 2)
        sway = (i // 5) % 2
        for k in range(ww):
            if not (i % 4 == 3 and k == ww - 1):
                px(x + k + sway, y, c)
    px(x + 1, y0 + ln, c)
    px(x + 1, y0 + ln + 1, c)


# ---------------------------------------------------------------- canopy
LEAF_K = ["..kk..",
          ".kkkk.",
          "kkkkkk",
          "kkkkkk",
          ".kkkk.",
          "..kk.."]
LCM = {"1": G1, "2": G2, "3": G3, "k": K}
FROND = [".3333..",
         "3332221",
         "3222211",
         "k22111k",
         ".k111k.",
         "..kkk.."]
_vn = {}


def vnoise(x, y, cell=20):
    def g(i, j):
        if (i, j) not in _vn:
            _vn[(i, j)] = rnd.random()
        return _vn[(i, j)]
    fx, fy = x / cell, y / 10
    i, j = int(fx), int(fy)
    u, v = fx - i, fy - j
    return (g(i, j) * (1 - u) + g(i + 1, j) * u) * (1 - v) + (g(i, j + 1) * (1 - u) + g(i + 1, j + 1) * u) * v


def canopy():
    rect(0, 0, W, 34, K)
    # shingled drooping fronds; a slow noise decides lit / mid / shade / gap
    for r, y in enumerate(range(-3, 30, 4)):
        for x in range(-4 + (r % 2) * 3, W, 6):
            n = vnoise(x + 40, y + 10)
            sun = 0.12 if 60 < x < 200 else 0.0
            n += sun - y * 0.004
            if n < 0.28:
                continue                      # dark gap between boughs
            if n > 0.62:
                cm = {"1": G1, "2": G2, "3": G3, "k": K}
            elif n > 0.42:
                cm = {"1": G1, "2": G1, "3": G2, "k": K}
            else:
                cm = {"1": K, "2": G1, "3": G1, "k": K}
            rows(x, y, FROND, cm)
    # greens stay in tile rows 0-1; below that the canopy is a black backlit fringe
    for y in range(32, 40):
        for x in range(W):
            if P[x, y] in (G1, G2, G3):
                P[x, y] = K
    for x in range(-3, W, 5):
        d = rnd.choice([0, 0, 2, 4, 6, 8])
        if 96 < x < 142:
            d = rnd.choice([0, 0, 2])  # sun gap
        for yy in range(30, 32 + d + 1, 3):
            rows(x + rnd.randint(-1, 1), yy, LEAF_K, LCM)


def fringe_clump(cx, depth):
    """A drooping bough: black leaves hanging below the canopy."""
    for i, yy in enumerate(range(30, 30 + depth, 3)):
        half = max(1, (depth - (yy - 30)) // 3)
        for k in range(-half, half + 1):
            rows(cx + k * 4 + (i % 2) * 2, yy, LEAF_K, LCM)


# ---------------------------------------------------------------- dead snag (grey, with moss) — P3 tiles
def snag(cx, top):
    # trunk: 12 px wide, slightly leaning, broken top
    for y in range(top, MUD_Y):
        lean = (MUD_Y - y) // 28
        w = 10 + (y - top) // 30
        x0 = cx - w // 2 + lean
        for i in range(w):
            x = x0 + i
            if i == 0 or i == w - 1:
                c = K
            elif i <= 2:
                c = GR2
            elif i == 3 and y % 6 < 4:
                c = GR2
            else:
                c = GR1
            px(x, y, c)
        # bark cracks
        if y % 9 == 2:
            px(x0 + 5, y, K), px(x0 + 5, y + 1, K), px(x0 + 6, y + 2, K)
        if y % 13 == 7:
            px(x0 + 7, y, K), px(x0 + 7, y + 1, K)
    lean_t = (MUD_Y - top) // 28
    # jagged broken top
    rows(cx - 5 + lean_t, top - 5,
         ["....k.....",
          "...kLk..k.",
          ".k.kLDk.kk",
          "kLkLLDkkDk",
          "kLLLDDDDDk"], {"k": K, "L": GR2, "D": GR1})
    # a knot hole
    ky = top + 30
    kx = cx - 2 + (MUD_Y - ky) // 28
    rows(kx, ky, [".kk.", "kkkk", "kkkk", ".kk."], {"k": K})
    px(kx - 1, ky + 1, GR2), px(kx - 1, ky + 2, GR2)

    # branch stubs (stepped, outlined)
    def branch(bx, by, d, ln, rise):
        for i in range(ln):
            x = bx + d * i
            y = by - (i * rise) // 4
            th = 3 if i < ln - 3 else 2
            px(x, y - 1, K)
            for t in range(th):
                px(x, y + t, GR2 if t == 0 else GR1)
            px(x, y + th, K)
        px(bx + d * ln, by - (ln * rise) // 4, K)
        px(bx + d * ln, by - (ln * rise) // 4 + 1, K)

    l1 = (MUD_Y - (top + 14)) // 28
    branch(cx - 6 + l1, top + 14, -1, 14, 2)
    branch(cx + 5 + l1, top + 22, 1, 12, 3)
    l2 = (MUD_Y - (top + 44)) // 28
    branch(cx + 5 + l2, top + 46, 1, 8, 1)

    # grey Spanish moss: wraps and drapes
    def drape(x, y, ln, w=3):
        for i in range(ln):
            ww = w if i < ln - 3 else 1
            s = (i // 4) % 2
            for k in range(ww):
                c = GR2 if (k == 0 or i % 3 == 0) else GR1
                if ww == w and k == ww - 1:
                    c = GR1
                px(x + k + s, y + i, c)
            px(x - 1 + s, y + i, K) if i % 2 == 0 and ww == w else None

    # wrap bands across the trunk
    for (wy, wl) in [(top + 6, 4), (top + 36, 5), (top + 54, 3)]:
        ln_ = (MUD_Y - wy) // 28
        for i in range(-6, 7):
            yy = wy + (i + 6) // 4
            px(cx + i + ln_, yy, GR2)
            px(cx + i + ln_, yy + 1, GR2)
            px(cx + i + ln_, yy + 2, GR1 if i % 2 else GR2)
        drape(cx - 7 + ln_, wy + 2, 6 + wl * 2)
        drape(cx + 5 + ln_, wy + 3, 5 + wl)
    # drapes from the branches
    drape(cx - 17 + l1, top + 10, 15)
    drape(cx - 12 + l1, top + 13, 9, 2)
    drape(cx + 13 + l1, top + 17, 12)
    drape(cx + 9 + l1, top + 21, 7, 2)
    drape(cx + 11 + l2, top + 47, 8, 2)


# ---------------------------------------------------------------- flume: mud channel, plank wall, trestle, brambles
def flume():
    # mud channel (y144-159): dark mud, ochre ripples, orange glints at the surface
    rect(0, MUD_Y, W, 160, MUDD)
    for x in range(W):
        if (x // 5 + x // 13) % 3 != 0:
            px(x, MUD_Y, OCHRE)
        if (x // 7) % 4 == 1:
            px(x, MUD_Y, ORNG)
        if (x // 6 + 1) % 4 == 1:
            px(x, MUD_Y + 1, OCHRE)
    for (x0, y, ln) in [(4, 148, 14), (30, 151, 22), (64, 155, 12), (124, 148, 16), (156, 152, 26), (190, 149, 12),
                        (214, 154, 20), (236, 148, 14), (96, 156, 18), (0, 155, 12), (176, 157, 10), (40, 157, 10),
                        (130, 154, 8), (224, 150, 6)]:
        for i in range(ln):
            px(x0 + i, y, OCHRE)
        for i in range(2, ln - 5):
            px(x0 + i + 3, y + 1, OCHRE)
        px(x0 + 2, y - 1, ORNG), px(x0 + 3, y - 1, ORNG)
    # rim beam (y160-165): lit top, bolts
    rect(0, 160, W, 166, OCHRE)
    rect(0, 160, W, 161, K)
    rect(0, 161, W, 163, ORNG)
    rect(0, 165, W, 166, K)
    for x in range(0, W, 32):
        rect(x + 26, 162, x + 29, 165, MUDD)
    for x in range(0, W, 64):
        px(x + 40, 161, K), px(x + 40, 162, K), px(x + 40, 163, K), px(x + 40, 164, K)
    # plank wall (y166-189): 3 lengthwise boards of 8 px
    for b in range(3):
        y0 = 166 + b * 8
        rect(0, y0, W, y0 + 8, OCHRE)
        rect(0, y0, W, y0 + 1, ORNG)
        rect(0, y0 + 6, W, y0 + 7, MUDD)
        rect(0, y0 + 7, W, y0 + 8, K)
        for x in range((b * 37 + 30) % 80, W, 80):
            rect(x, y0, x + 1, y0 + 7, K)
            px(x + 2, y0 + 3, MUDD), px(x - 2, y0 + 3, MUDD)
        for i in range(12):
            gx = (i * 53 + b * 29) % W
            gl = 4 + (i * 7) % 9
            gy = y0 + 2 + (i * 3 + b) % 3
            for k in range(gl):
                px(gx + k, gy, MUDD)
        if b == 0:   # mud dribbles over the rim
            for x in (22, 70, 71, 118, 166, 167, 230):
                for yy in range(166, 169 + (x % 3)):
                    px(x, yy, MUDD)
    for x in range(8, W, 64):   # battens
        rect(x, 166, x + 8, 192, MUDD)
        rect(x, 166, x + 1, 192, K)
        rect(x + 7, 166, x + 8, 192, K)
        rect(x + 1, 166, x + 2, 192, OCHRE)
        for yy in (169, 177, 185):
            px(x + 4, yy, ORNG), px(x + 4, yy + 1, K)
    rect(0, 190, W, 192, K)

    # trestle + bramble pit (y192-224)
    rect(0, 192, W, H, K)
    for x in range(8, W, 64):
        rect(x, 192, x + 8, H, MUDD)
        rect(x + 1, 195, x + 3, H, OCHRE)
        rect(x, 192, x + 1, H, K)
        rect(x + 7, 192, x + 8, H, K)
        for yy in range(198, H, 9):
            px(x + 4, yy, K), px(x + 5, yy + 1, K)
    post_cols = {x // 16 for x in range(8, W, 64)}
    import math

    def cane(x0, x1, ybase, amp, phase, thick=2):
        for x in range(x0, x1):
            t = (x - x0) / max(1, (x1 - x0))
            y = int(ybase - amp * math.sin(math.pi * t) + 2 * math.sin(x * 0.45 + phase))
            if x // 16 in post_cols or not (0 <= x < W) or y < 196:
                continue
            for k in range(thick):
                px(x, y + k, G1)
            i = x - x0
            if i % 5 == 2:    # thorns, alternating sides
                if (i // 5) % 2:
                    px(x, y - 1, G2), px(x + 1, y - 2, G2)
                else:
                    px(x, y + thick, G2), px(x - 1, y + thick + 1, G2)
            if i % 17 == 9:   # a small leaf
                rows(x - 1, y - 4, ["33.", "322", ".2."], {"2": G2, "3": G3})

    for gx in range(16, W + 64, 64):
        g0, g1 = gx, gx + 48
        cane(g0, g1, 222, 20, 0.0)
        cane(g0 - 2, g1 - 10, 224, 10, 1.7)
        cane(g0 + 12, g1 + 2, 226, 16, 3.1)
        cane(g0 + 4, g1 - 4, 214, 6, 4.4, 1)
    cane(0, 8, 216, 3, 0.5)
    for y in range(192, H):
        for x in range(W):
            if x // 16 in post_cols and P[x, y] in (G1, G2, G3):
                P[x, y] = K


# ================================================================ compose background
far_line()
shafts()
for (cx, w, st) in [(44, 7, (20, 44)), (70, 3, (34,)), (100, 5, (30, 52)), (146, 8, (24, 40, 60)), (172, 3, (46,)), (190, 4, (28,))]:
    far_trunk(cx, w, stubs=st)
mist()
near_trunk(0, 13, +1)
near_trunk(244, W, -1)
canopy()
fringe_clump(26, 14)
fringe_clump(62, 9)
fringe_clump(170, 10)
fringe_clump(230, 16)
for (x, ln) in [(18, 22), (24, 12), (50, 14), (76, 9), (156, 12), (181, 8), (236, 26), (229, 13)]:
    hang_moss(x, 34, ln)
SNAG_X, SNAG_TOP = 214, 78
# the snag tiles use the grey palette (7C7C7C, BCBCBC, FCE0A8): the gold tree line fades out before them
for y in range(64, 112):
    for x in range(184, 240):
        if P[x, y] == GOLD and (x >= 192 or (x + y) % 2 == 0):
            P[x, y] = CREAM
snag(SNAG_X, SNAG_TOP)
flume()

# ================================================================ sprites
spr = Image.new("RGBA", (W, H), (0, 0, 0, 0))
SP = spr.load()


def frame(path, idx=0, fw=24, fh=24, vertical=True, flip=False):
    im = Image.open(os.path.join(FR, path)).convert("RGBA")
    if vertical:
        f = im.crop((0, idx * fh, fw, idx * fh + fh))
    else:
        f = im.crop((idx * fw, 0, idx * fw + fw, fh))
    if flip:
        f = f.transpose(Image.FLIP_LEFT_RIGHT)
    return f


def bbox_paste(f, x, y, anchor="bl"):
    """Paste so the sprite's opaque bbox bottom-left (or center) sits at x,y."""
    bb = f.getbbox()
    f = f.crop(bb)
    if anchor == "bl":
        spr.alpha_composite(f, (x, y - f.height))
    else:
        spr.alpha_composite(f, (x - f.width // 2, y - f.height // 2))
    return f.size


def sp(x, y, c):
    if 0 <= x < W and 0 <= y < H:
        SP[x, y] = c + (255,)


def srows(x, y, lines, cmap):
    for j, ln in enumerate(lines):
        for i, ch in enumerate(ln):
            if ch != ".":
                sp(x + i, y + j, cmap[ch])


LOG_X, LOG_Y = 74, 132   # top-left of the 48x16 log
LOG = [
    "....kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk.....",
    "..kkoooooooooooooooooooooooooooooooooookssskk...",
    ".koooooobbbooooooooooobbbboooooooooooksswwwsskk.",
    "kooobbbbbbbbbbooobbbbbbbbbbbbooobbbbbkswwsswwssk",
    "kobbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbkswwsbbswwsk",
    "kbbbbbbddbbbbbbbbbbbddddbbbbbbbbbbbbkswsbwwbswsk",
    "kbbbddddddddbbbbbddddddddddbbbbddbbbkswsbwwbswsk",
    "kbbbbbbbbbbbbbbkkbbbbbbbbbbbbbbbbbbbkswsbwwbswsk",
    "kbbdddbbbbbbbbkddkbbbbbbddddbbbbbbbbkswwsbbswwsk",
    "kbddddddddbbbbbkkbbbbdddddddddbbbbbbkswwsswwwssk",
    "kdddddddddddddbbbbddddddddddddddddbbbksswwwwssk.",
    ".kddddddddddddddddddddddddddddddddddddkssssskk..",
    "..kkddddddddddddddddddddddddddddddddddkkkkkk....",
    "....kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk.........",
]
LCMAP = {"k": K, "o": ORNG, "b": OCHRE, "d": MUDD, "s": OCHRE, "w": SKIN}
srows(LOG_X, LOG_Y, LOG, LCMAP)
# moss tuft + broken branch stub on the log (cypress)
srows(LOG_X + 5, LOG_Y - 3, ["..k..", ".kbk.", ".kbk."], LCMAP)

# mud laps over the lower part of the log (sprite layer, covers the log)
for x in range(LOG_X - 2, LOG_X + 50):
    wob = [0, 0, 1, 1, 0, -1, -1, 0][(x // 2) % 8]
    for y in range(LOG_Y + 14 + wob, 152):
        sp(x, y, MUDD)

# white wake behind the log (left): a churned V of foam
WAKE = [
    ".................................w....",
    "..........................w...w.ww.w..",
    "......................w......wwwwww...",
    "...................w.....w.wwwwwwwww..",
    "..............w.......wwwwwwwwggwwww..",
    "...........w.....wwwwwwwwwggwwwwwwwww.",
    ".......w...wwwwwwwwwwggggwwwwwggwwwwww",
    "..wwwwwwwwwwwwggggwwwwwwwwwggwwwwwwwww",
    "wwwwggggwwwwwwwwwwwwggggwwwwwwwgggwwww",
    "..wwwwwwwwww...wwwwwwwwww...wwwwwwww..",
    ".......wwwww.........wwwww............",
]
srows(LOG_X - 35, 139, WAKE, {"w": WHT, "g": GR2})
for (x0, ln, y) in [(10, 22, 148), (18, 12, 150), (2, 6, 151), (40, 10, 152), (0, 8, 146)]:
    for i in range(ln):
        sp(x0 + i, y, WHT)
# bow splash in front of the log
BOW = [
    "....w...",
    ".w..w...",
    ".ww.ww.w",
    ".wwwww..",
    "wwgwwww.",
    "wwwwgwww",
    ".wwwwwww",
    "..www...",
]
srows(LOG_X + 46, 141, BOW, {"w": WHT, "g": GR2})

# Mega Man: surfing brace pose on the log
mm = frame("Megaman/SlipSlide.png", 0, 48, 48, vertical=False)
bbox_paste(mm, LOG_X + 11, LOG_Y + 1)

# nest on the snag top + byte bursting out, wings up
nest = frame("Decorations1/MockingByteNest.png")
lean_t = (MUD_Y - SNAG_TOP) // 28
bbox_paste(nest, SNAG_X + lean_t - 11, SNAG_TOP - 1)
byte1 = frame("Enemies1/MockingByte/rise.png", 1)
bbox_paste(byte1, 180, 62)
# burst twigs
for (x, y) in [(204, 62), (208, 58), (201, 66), (222, 64), (226, 60)]:
    sp(x, y, hx("AC7C00")), sp(x + 1, y - 1, hx("AC7C00"))

# falling egg (aimed at the channel ahead of the log) with a drop trail
egg = frame("Projectiles1/MockingByteEgg/whole.png")
bbox_paste(egg, 172, 100, anchor="c")
for (x, y) in [(176, 88), (178, 82), (177, 85)]:
    sp(x, y, WHT)

# bobbing egg on the mud, cracking; a MockingBit spins out of it
EGG_X = 150
ebb = egg.crop(egg.getbbox())
ew, eh = ebb.size
top_half = ebb.crop((0, 0, ew, eh - 2))
ex0, ey0 = EGG_X, MUD_Y + 1 - (eh - 2)
spr.alpha_composite(top_half, (ex0, ey0))
# crack: black zigzag down the shell
for (i, j) in [(ew // 2, 1), (ew // 2 - 1, 2), (ew // 2, 3), (ew // 2 + 1, 4), (ew // 2, 5), (ew // 2 - 1, 6)]:
    sp(ex0 + i, ey0 + j, K)
# ripple rings around the bobbing egg (on the mud)
for x in range(EGG_X - 4, EGG_X + ew + 4):
    sp(x, MUD_Y + 1, WHT)
for x in list(range(EGG_X - 9, EGG_X - 3)) + list(range(EGG_X + ew + 3, EGG_X + ew + 9)):
    sp(x, MUD_Y + 3, WHT)
for x in range(EGG_X + 1, EGG_X + ew - 1):
    sp(x, MUD_Y + 4, WHT)
# shell pieces flying off, a pop burst, and the bit above
for n, (x, y) in zip((1, 2), [(EGG_X - 8, 128), (EGG_X + 19, 126)]):
    pc = frame("Projectiles1/MockingByteEgg/pieces/%d.png" % n)
    bbox_paste(pc, x, y, anchor="c")
for (x, y) in [(EGG_X - 3, 133), (EGG_X - 4, 132), (EGG_X + 13, 132), (EGG_X + 14, 131)]:
    sp(x, y, WHT)
bit = frame("Enemies1/MockingBit/spin.png", 0)
bbox_paste(bit, EGG_X + 5, 118, anchor="c")
for (x, y) in [(EGG_X + 4, 125), (EGG_X + 5, 128)]:
    sp(x, y, WHT)

# second byte: low from the canopy behind Mega Man, in its straight dive (faces right)
byte2 = frame("Enemies1/MockingByte/dive1.png", 0, flip=True)
bbox_paste(byte2, 30, 104)
for (x0, y, ln) in [(18, 84, 8), (14, 90, 10), (20, 96, 6)]:
    for i in range(ln):
        sp(x0 + i, y, WHT)

# HUD: health bar (sprite/UI layer)
HX, HY = 12, 12
for y in range(HY - 1, HY + 57):
    for x in range(HX - 1, HX + 9):
        sp(x, y, K)
for i in range(28):
    y = HY + i * 2
    if i >= 6:
        for x in range(HX, HX + 8):
            sp(x, y, hx("F8D878") if x in (HX, HX + 7) else hx("FCFCFC"))
        sp(HX + 1, y, hx("F8D878")), sp(HX + 6, y, hx("F8D878"))

# ================================================================ output
out = bg.convert("RGBA")
out.alpha_composite(spr)
out = out.convert("RGB")
bg.save(os.path.join(HERE, "bg_only_1x.png"))
out.save(os.path.join(HERE, "mockup_1x.png"))
out.resize((W * 2, H * 2), Image.NEAREST).save(os.path.join(HERE, "mockup.png"))
out.resize((W * 4, H * 4), Image.NEAREST).save(os.path.join(HERE, "ref", "view4x.png"))
