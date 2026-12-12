"""Concept mockup for design A "Pecking Order", signature moment (room13c, the Lumber Lure).

Paints one NES screen (256x224) and saves it at 1x and 2x. Run: python3 paint.py
Background art is new; entity sprites are the real game frames (colors snapped to the NES palette).
"""
import math
import os
import random
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.abspath(os.path.join(HERE, "..", "..", "..", "..", ".."))
FRAMES = os.path.join(REPO, "assets", "sprites", "frames")

W, H, T = 256, 224, 16

NES = """000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878
0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058
0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888
3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8
A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split()


def rgb(h):
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16))


NES_RGB = [rgb(h) for h in NES]

K = rgb("000000")
# PA: sky / far glow / mist / free-hanging Spanish moss
TEAL, GOLD, GREY = rgb("004058"), rgb("AC7C00"), rgb("BCBCBC")
# PB: moss and foliage
G1, G2, G3 = rgb("006800"), rgb("00A800"), rgb("B8F818")
# PC: cypress wood, soil (shares GOLD and GREY with PA)
BRN = rgb("503000")
# PD: fresh-cut lumber
L1, L2, L3 = rgb("881400"), rgb("E45C10"), rgb("FCA044")
WHITE, CREAM = rgb("F8F8F8"), rgb("FCE0A8")

PA = (TEAL, GOLD, GREY)
PB = (G1, G2, G3)
PC = (BRN, GOLD, GREY)
PD = (L1, L2, L3)

GROUND_Y = 160
DECK_Y = 96
LIMB_Y = 96

rnd = random.Random(78)
bg = Image.new("RGB", (W, H), K)
P = bg.load()


def px(x, y, c):
    if 0 <= x < W and 0 <= y < H:
        P[x, y] = c


def rect(x0, y0, x1, y1, c):
    for y in range(y0, y1):
        for x in range(x0, x1):
            px(x, y, c)


def disc(cx, cy, r, c, put=px):
    for y in range(-r, r + 1):
        for x in range(-r, r + 1):
            if x * x + y * y <= r * r + r * 0.8:
                put(cx + x, cy + y, c)


# ---------------------------------------------------------------- palette map
pal = [[PA] * 16 for _ in range(14)]
for c in range(16):
    for r in (0, 1):
        pal[r][c] = PB
    pal[10][c] = PB
    for r in (11, 12, 13):
        pal[r][c] = PC
for r in range(0, 10):
    pal[r][0] = PC
    pal[r][5] = PC
for r in range(0, 6):
    pal[r][15] = PC
pal[3][14] = PC
for c in (1, 4, 6):
    pal[9][c] = PC
for c in (6, 7, 8):
    pal[6][c] = PC
pal[9][9] = PC
for c in range(11, 16):
    for r in range(6, 10):
        pal[r][c] = PD
pal[8][10] = PD
pal[9][10] = PD


def is_pa(x, y):
    return 0 <= x < W and 0 <= y < H and pal[y // T][x // T] is PA


# ---------------------------------------------------------------- far layer
def far_layer():
    for y in range(0, GROUND_Y):
        for x in range(W):
            c = K
            if 32 <= y < 64:
                if y % 4 == 0 and (x + y // 2) % 4 == 0:
                    c = TEAL
            elif 64 <= y < 88:
                if y % 2 == 0 and (x + y // 2) % 2 == 0:
                    c = TEAL
            elif 88 <= y < 104:
                if (x + y) % 2 == 0:
                    c = TEAL
            elif 104 <= y < 116:
                c = TEAL
            elif 116 <= y < 126:
                c = GOLD if (y % 2 == 0 and (x + y // 2) % 2 == 0) else TEAL
            elif 126 <= y < 136:
                c = GOLD if (x + y) % 2 == 0 else TEAL
            elif 136 <= y < 142:
                c = GOLD if (y % 2 == 0 or (x + y) % 2 == 0) else TEAL
            elif 142 <= y < 154:
                c = GOLD
            elif 154 <= y < 160:
                c = GOLD if (x + y) % 2 == 0 else K
            px(x, y, c)

    # far cypress silhouettes, backlit: black against the glow
    def far_tree(cx, w, crown_y, droop):
        for y in range(crown_y, GROUND_Y):
            flare = 0
            if y > GROUND_Y - 14:
                flare = (y - (GROUND_Y - 14)) // 3
            for x in range(cx - w // 2 - flare, cx + (w + 1) // 2 + flare):
                px(x, y, K)
        # hanging crown: flat tiers with drooping moss teeth
        for i, (hw, yy) in enumerate(droop):
            for x in range(cx - hw, cx + hw):
                d = 3 + ((x * 7 + i * 5) % 5) + (2 if (x // 3) % 3 == 0 else 0)
                for y in range(yy, yy + d):
                    px(x, y, K)

    far_tree(22, 4, 40, [(14, 44), (10, 56), (18, 70)])
    far_tree(58, 6, 36, [(16, 40), (20, 58), (12, 76)])
    far_tree(118, 4, 60, [(12, 62), (16, 78)])
    far_tree(150, 6, 40, [(18, 44), (14, 60), (20, 80)])
    far_tree(186, 4, 48, [(12, 50), (16, 66)])
    far_tree(214, 6, 30, [(14, 36), (18, 52), (12, 70)])
    # far stumps (the logging camp) on the horizon
    for sx, sw, sh in ((36, 6, 5), (132, 8, 6), (168, 6, 4)):
        rect(sx, GROUND_Y - sh, sx + sw, GROUND_Y, K)
        px(sx - 1, GROUND_Y - 1, K)
        px(sx + sw, GROUND_Y - 1, K)


# ---------------------------------------------------------------- Spanish moss
def moss(x, y0, length, light=GREY, dark=GOLD, w=3):
    """A hanging strand: ragged, tapers to a point, sways by one pixel."""
    sway = 0
    for i in range(length):
        y = y0 + i
        t = i / max(1, length)
        ww = w if t < 0.55 else (2 if t < 0.85 else 1)
        if i % 5 == 4:
            sway = (sway + 1) % 2
        for j in range(ww):
            xx = x + j + sway
            c = light if j < ww - 1 or ww == 1 else dark
            if (i + j) % 4 == 3 and ww > 1:
                c = dark
            px(xx, y, c)
        if ww > 1 and i % 3 == 1:
            px(x + sway - 1, y, dark)


# ---------------------------------------------------------------- cypress trunk
def trunk(x0, w, y0, y1, flare_from=None, flare=0, face=0):
    """Bald cypress: fluted bark, light from the left. face=-1/1 flares only left/right."""
    for y in range(y0, y1):
        f = 0
        if flare_from is not None and y >= flare_from:
            t = (y - flare_from) / (y1 - flare_from)
            f = int(round(flare * t * t))
        fl = f if face <= 0 else 0
        fr = f if face >= 0 else 0
        a, b = x0 - fl, x0 + w + fr
        for x in range(a, b):
            u = (x - a) / (b - a)  # 0..1 across
            col = int(u * (w // 2))  # flute index stays constant per strand
            ph = (x - a) * w // (b - a)  # position in unflared trunk
            c = BRN
            if ph in (1, 2) or (ph == 6 and (y // 3) % 3 != 0):
                c = GOLD
            if ph == 1 and (y // 5) % 4 == 0:
                c = BRN
            if ph in (4, 9, 12) and (y + ph) % 7 != 0:
                c = K
            if ph >= w - 2:
                c = K if ph == w - 1 else BRN
            if ph == 0:
                c = BRN
            if ph == 10 and (y // 4) % 3 == 0:
                c = GOLD
            px(x, y, c)
        px(a - 1, y, K)
        px(b, y, K)


def knee(cx, h):
    for i in range(h):
        hw = 1 + (i * 3) // h
        y = GROUND_Y - h + i
        for x in range(cx - hw, cx + hw + 1):
            px(x, y, GOLD if x < cx else BRN)
        px(cx - hw - 1, y, K)
        px(cx + hw + 1, y, K)
    px(cx, GROUND_Y - h - 1, K)


# ---------------------------------------------------------------- canopy
LEAF = [
    "..2332..",
    ".222223.",
    "22211223",
    "2211.122",
    "221..112",
    "21....12",
    "21....11",
    "1......1",
]
LEAF2 = [
    "...22...",
    "..2222..",
    ".221122.",
    ".21..12.",
    "21....12",
    "1.....11",
    "1......1",
    "........",
]


def frond(x, y, flip=False, art=None):
    cmap = {"1": G1, "2": G2, "3": G3}
    for j, row in enumerate(art or LEAF):
        for i, ch in enumerate(row):
            if ch != ".":
                xx = x + (7 - i if flip else i)
                px(xx, y + j, cmap[ch])


def canopy():
    # dark mass with holes, then overlapping drooping fronds
    for y in range(0, 26):
        for x in range(0, 176):
            edge = 20 + ((x * 5) // 8 % 3) * 2 + (4 if (x // 16) % 2 else 0)
            if y < edge:
                c = G1 if (x * 3 + y * 5 + (x // 7) * (y // 3)) % 11 not in (0, 4, 7) else K
                px(x, y, c)
    for row, y in enumerate((-2, 4, 10, 16, 21)):
        off = 4 if row % 2 else 0
        for x in range(-4 + off, 180, 8):
            if row == 4 and (x // 8) % 3 == 0:
                continue
            if row >= 3 and x > 150:
                continue
            k = rnd.random()
            if k < 0.16 and row < 4:
                continue
            frond(x + rnd.choice((0, 0, 1, -1)), y + rnd.choice((0, 0, 1, 2)), flip=(x // 8 + row) % 2 == 0,
                  art=LEAF2 if k > 0.7 else LEAF)
    # the canopy thins out toward the cut (right side): ragged edge
    for y in range(0, 32):
        for x in range(160, 240):
            lim = 176 - y * 1.2 + ((y // 4) % 2) * 6
            if x > lim:
                if pal[y // T][x // T] is PB:
                    px(x, y, K)
    # nothing from the canopy may leave the PB rows
    rect(0, 32, W, 34, K) if False else None


# ---------------------------------------------------------------- limb
def limb(x0, x1):
    y = LIMB_Y
    for x in range(x0, x1):
        t = (x - x0) / (x1 - x0)
        th = 8 if t < 0.7 else (6 if t < 0.88 else 4)
        for j in range(th):
            c = BRN
            if j == 0:
                c = GOLD
            elif j == 1 and (x // 3) % 4 != 0:
                c = GOLD
            elif j == th - 1:
                c = K
            elif j == 3 and (x // 5) % 3 == 0:
                c = K
            px(x, y + j, c)
    # rounded tip
    px(x1, y + 1, BRN)
    px(x1, y + 2, BRN)
    px(x1, y, GOLD)
    px(x1 + 1, y + 1, K)
    # collar where it leaves the trunk
    for j in range(8, 12):
        for x in range(x0, x0 + 12 - (j - 8) * 3):
            px(x, y + j, BRN if (x + j) % 5 else K)
    # a knot
    for (kx, ky) in ((x0 + 22, y + 4),):
        px(kx, ky, K)
        px(kx + 1, ky, K)
        px(kx, ky - 1, GOLD)
    # green moss cushions on top are sprites of light: skipped (PC tile)


# ---------------------------------------------------------------- snag
def snag():
    x0 = 242
    top = [14, 10, 6, 9, 4, 7, 12, 8, 11, 15, 13, 16, 18, 20]
    for i in range(14):
        x = x0 + i
        for y in range(top[i], DECK_Y):
            c = GOLD
            if i in (1, 2, 3) and (y // 6 + i) % 4 != 0:
                c = GREY
            if i in (6,) and (y // 4) % 3 == 0:
                c = GREY
            if i in (5, 9) and (y + i * 3) % 9 > 1:
                c = BRN
            if i >= 11:
                c = BRN
            if i == 12 and y % 6 < 2:
                c = K
            px(x, y, c)
        px(x, top[i] - 1, K)
    for y in range(8, DECK_Y):
        px(x0 - 1, y, K)
    # hollow
    for (cx, cy, r) in ((248, 66, 3),):
        disc(cx, cy, r, K)
        px(cx - 1, cy - 4, BRN)
        px(cx, cy - 4, BRN)
        px(cx + 1, cy - 4, BRN)
    # stub limb to the left that holds the second nest
    for x in range(224, 243):
        th = 5 if x > 230 else 4
        for j in range(th):
            c = GOLD
            if j == 0:
                c = GREY
            if j >= th - 2:
                c = BRN
            if j == th - 1:
                c = K
            px(x, 48 + j, c)
    px(223, 49, BRN)
    px(223, 48, GREY)
    px(222, 49, K)
    # broken twig up high
    for i in range(6):
        px(240 - i, 26 - i // 2, BRN)
        px(240 - i, 27 - i // 2, K)


# ---------------------------------------------------------------- deck
def log_end(x0, y0, size=16):
    r = size / 2 - 0.5
    cx, cy = x0 + size / 2 - 0.5, y0 + size / 2 - 0.5
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - cx + x0, y - cy + y0)
            if d > r + 0.3:
                c = K
            elif d > r - 1.0:
                c = L1
            elif d > r - 3.2:
                c = L2 if (x - cx + x0) + (y - cy + y0) > -2 else L3
            elif d > r - 4.4:
                c = L3
            elif d > r - 5.6:
                c = L2
            elif d > 1.2:
                c = L3
            else:
                c = L1
            px(x0 + x, y0 + y, c)
    # a split in the end grain
    px(x0 + size // 2 + 2, y0 + size // 2 - 1, L1)
    px(x0 + size // 2 + 3, y0 + size // 2 - 2, L1)


def plank(x0, x1, y0):
    for x in range(x0, x1):
        px(x, y0, L3)
        px(x, y0 + 1, L3 if (x // 7) % 5 else L2)
        px(x, y0 + 2, L2)
        px(x, y0 + 3, L1)
        if (x - x0) % 32 == 31 or x == x0:
            px(x, y0 + 1, L1)
            px(x, y0 + 2, L1)
    # nail heads
    for x in range(x0 + 4, x1, 16):
        px(x, y0 + 1, L1)


def long_log(x0, x1, y0, h):
    for y in range(h):
        for x in range(x0, x1):
            c = L2
            if y == 0:
                c = L1
            elif y in (1, 2):
                c = L3 if (x + y * 3) % 13 else L2
            elif y == h - 1:
                c = K
            elif y >= h - 3:
                c = L1
            elif (x * 3 + y * 7) % 23 == 0 or ((x // 6 + y) % 9 == 0 and y % 2):
                c = L1
            px(x, y0 + y, c)
    # cut face at the left end
    for y in range(1, h - 1):
        px(x0, y0 + y, L1)
        px(x0 + 1, y0 + y, L3)
        px(x0 + 2, y0 + y, L3 if y % 3 else L2)
        px(x0 + 3, y0 + y, L3)
        px(x0 + 4, y0 + y, L1)
    px(x0, y0 + 1, K)
    px(x0, y0 + h - 2, K)


def deck():
    x0 = 176
    rect(x0, DECK_Y, W, GROUND_Y, K)
    plank(x0, W, DECK_Y)
    long_log(x0, W, DECK_Y + 4, 12)
    for r in range(3):
        for c in range(5):
            log_end(x0 + c * 16, DECK_Y + 16 + r * 16)
    # step
    rect(160, 128, 176, GROUND_Y, K)
    plank(160, 176, 128)
    long_log(160, 176, 132, 12)
    log_end(160, 144)


# ---------------------------------------------------------------- stump
def stump(x0):
    y0 = GROUND_Y - 11
    for y in range(y0, GROUND_Y):
        t = y - y0
        fl = 1 if t > 7 else 0
        for x in range(x0 - fl, x0 + 13 + fl):
            i = x - x0
            c = BRN
            if i in (1, 2) or (i == 6 and t % 3):
                c = GOLD
            if i in (4, 9) and t > 2:
                c = K
            px(x, y, c)
        px(x0 - fl - 1, y, K)
        px(x0 + 13 + fl, y, K)
    # fresh cut top
    for x in range(x0 - 1, x0 + 14):
        px(x, y0 - 1, K)
        px(x, y0, GREY)
        px(x, y0 + 1, GREY if (x % 4) else GOLD)
        px(x, y0 + 2, GOLD)
    px(x0 - 1, y0, K)
    px(x0 + 13, y0, K)
    # splinter
    px(x0 + 11, y0 - 1, GREY)
    px(x0 + 11, y0 - 2, GREY)
    px(x0 + 12, y0 - 3, K)
    px(x0 + 10, y0 - 2, K)
    px(x0 + 12, y0 - 2, K)
    px(x0 + 11, y0 - 3, K)


# ---------------------------------------------------------------- ground
def ground(x0=0, x1=W):
    for x in range(x0, x1):
        h = (x * 7 + (x // 5) * 3) % 5
        bump = 1 if (x // 6) % 4 == 0 else 0
        # moss cap
        px(x, GROUND_Y, G3 if (x % 9) not in (3, 4) else G2)
        px(x, GROUND_Y + 1, G3 if (x + 2) % 5 < 2 else G2)
        for y in range(2, 5 + bump):
            px(x, GROUND_Y + y, G2 if (x + y) % 6 else G1)
        d = 5 + bump
        drip = 2 + h + (4 if (x % 13) in (5, 6) else 0)
        for y in range(d, d + drip):
            px(x, GROUND_Y + y, G1)
        px(x, GROUND_Y + d + drip, K)
        for y in range(d + drip + 1, 16):
            px(x, GROUND_Y + y, K)
    # rootlets in the dark band
    for x in range(x0 + 3, x1, 11):
        for i in range(4):
            px(x + (i // 2), GROUND_Y + 11 + i, G1)
    # soil
    for y in range(GROUND_Y + 16, H):
        for x in range(x0, x1):
            n = (x * 13 + y * 7 + (x // 4) * (y // 4) * 5) % 17
            c = BRN if n == 0 and (y % 2 == 0) else K
            px(x, y, c)
    # root curls and pebbles, in the spirit of the current soil tile
    curl = ["..22..", ".2..2.", "2..1.2", "2.11.2", ".2...2", "..22.."]
    for (cx, cy) in ((10, 182), (44, 196), (30, 210), (76, 186), (100, 204), (126, 190), (150, 208),
                     (172, 184), (196, 200), (222, 188), (240, 210), (62, 214), (206, 216), (136, 216)):
        for j, row in enumerate(curl):
            for i, ch in enumerate(row):
                if ch == "2":
                    px(cx + i, cy + j, GOLD)
                elif ch == "1":
                    px(cx + i, cy + j, BRN)
                else:
                    px(cx + i, cy + j, K)
    for (cx, cy) in ((20, 190), (88, 198), (116, 212), (160, 196), (186, 214), (232, 200), (56, 182)):
        px(cx, cy, GREY)
        px(cx + 1, cy, GREY)
        px(cx, cy + 1, BRN)
        px(cx + 1, cy + 1, BRN)


# ---------------------------------------------------------------- reeds and mist
def reeds():
    for (x, h, head) in ((26, 12, True), (29, 9, False), (136, 11, True),
                         (139, 8, False), (120, 9, False)):
        if not is_pa(x, GROUND_Y - 1):
            continue
        for i in range(h):
            px(x, GROUND_Y - 1 - i, K)
        if head:
            for i in range(4):
                px(x, GROUND_Y - h - i, TEAL)
                px(x + 1, GROUND_Y - h - i, K)


def mist():
    # low banks of haze, dithered; uses GREY, which both PA and PC hold
    for (cy, a, b) in ((150, 106, 150), (155, 120, 174), (145, 152, 174), (156, 0, 26)):
        for dy, inset in ((-2, 12), (-1, 5), (0, 0), (1, 3), (2, 9)):
            for x in range(a + inset, b - inset):
                y = cy + dy
                tp = pal[y // T][x // T]
                if tp is PD or tp is PB:
                    continue
                if dy in (-1, 0, 1):
                    on = (x + y) % 2 == 0 or dy == 0 and min(x - a, b - 1 - x) > 8
                else:
                    on = (x + y) % 4 == 0
                if on:
                    px(x, y, GREY)


# ---------------------------------------------------------------- enforce NES background palettes
def enforce():
    changed = 0
    for r in range(14):
        for c in range(16):
            allowed = (K,) + pal[r][c]
            for y in range(r * T, r * T + T):
                for x in range(c * T, c * T + T):
                    v = P[x, y]
                    if v not in allowed:
                        best = min(allowed, key=lambda a: sum((a[i] - v[i]) ** 2 for i in range(3)))
                        P[x, y] = best
                        changed += 1
    return changed


# ---------------------------------------------------------------- sprites
SNAP_OVERRIDE = {(0xDA, 0x07, 0x07): rgb("F83800")}  # LumberJoe's shirt stays red


def snap(c):
    if c in SNAP_OVERRIDE:
        return SNAP_OVERRIDE[c]
    return min(NES_RGB, key=lambda a: sum((a[i] - c[i]) ** 2 for i in range(3)))


OFF = set()


def load(rel, box=None, flip=False):
    im = Image.open(os.path.join(FRAMES, rel)).convert("RGBA")
    if box:
        im = im.crop(box)
    if flip:
        im = im.transpose(Image.FLIP_LEFT_RIGHT)
    q = im.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = q[x, y]
            if a:
                if (r, g, b) not in NES_RGB:
                    OFF.add("%02X%02X%02X" % (r, g, b))
                q[x, y] = snap((r, g, b)) + (255,)
    return im


def puff(img, cx, cy, r, kind):
    q = img.load()

    def put(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            q[x, y] = c

    if kind == "white":
        disc(cx, cy, r, WHITE, put)
    elif kind == "ring":
        disc(cx, cy, r, WHITE, put)
        disc(cx, cy, r - 1, K, put)
    elif kind == "cream":
        disc(cx, cy, r, CREAM, put)
        disc(cx, cy, max(1, r - 2), WHITE, put)


def main():
    far_layer()
    canopy()
    # hanging Spanish moss from the canopy (free air, PA)
    for (x, l) in ((20, 22), (25, 12), (40, 30), (66, 18), (70, 9), (164, 22), (170, 12),
                   (196, 8)):
        moss(x, 32, l)
    # near trunks
    trunk(0, 14, 0, GROUND_Y, flare_from=132, flare=10, face=1)
    trunk(82, 13, 0, GROUND_Y, flare_from=128, flare=11)
    knee(70, 7)
    knee(104, 9)
    knee(108, 5)
    knee(28, 6)
    limb(95, 143)
    # moss hanging under the limb
    for (x, l) in ((100, 6), (107, 20), (113, 9), (119, 27), (125, 7), (130, 16), (136, 22), (140, 8)):
        moss(x, LIMB_Y + 7, l)
    # moss on the near trunks (PC)
    for (x, y, l) in ((3, 40, 18), (8, 44, 10), (85, 36, 14), (90, 40, 22)):
        moss(x, y, l)
    snag()
    for (x, l) in ((226, 14), (232, 7), (237, 18)):
        moss(x, 53, l)
    stump(145)
    deck()
    reeds()
    mist()
    ground()
    n = enforce()
    print("pixels changed by the background palette enforcement:", n)

    out = bg.convert("RGBA")

    def paste(im, x, y):
        out.paste(im, (x, y), im)

    # nests
    nest = load("Decorations1/MockingByteNest.png")
    paste(nest, 120 - 12, LIMB_Y - 24)
    paste(nest, 232 - 12, 48 - 24)
    paste(load("Enemies1/MockingByte/sleep.png"), 232 - 12, 48 - 24)
    # LumberJoe, follow-through, faces left
    joe = load("Enemies1/LumberJoe/throw.png", (0, 40, 40, 80))  # the frames face left
    paste(joe, 210 - 20, DECK_Y - 40)
    # the chopped MockingByte, the axe and the ring of puffs
    bx, by = 120, 56
    paste(load("Enemies1/MockingByte/hover.png", (0, 0, 24, 24)), bx - 12, by - 12)
    for i, (kind, r) in enumerate((("white", 5), ("cream", 4), ("ring", 4), ("white", 4), ("cream", 5), ("ring", 4),
                                   ("white", 5))):
        a = math.radians(i * 42 - 150)
        puff(out, int(round(bx + 19 * math.cos(a))), int(round(by + 17 * math.sin(a))), r, kind)
    paste(load("Projectiles2/Axe/spin.png", (0, 0, 20, 20)), bx - 27, by + 1)
    # the next axe of Joe's volley, still on its arc
    paste(load("Projectiles2/Axe/spin.png", (20, 20, 40, 40)), 162, 30)
    # the hatch: egg shards, the MockingBit, Mega Man over it
    hx = 62
    shards = [("1", -13, -16), ("2", 9, -17), ("3", -4, -24), ("4", 14, -7), ("5", -17, -6)]
    for name, dx, dy in shards:
        s = load("Projectiles1/MockingByteEgg/pieces/%s.png" % name)
        bb = s.getbbox()
        s = s.crop(bb)
        paste(s, hx + dx - s.width // 2, GROUND_Y + dy - s.height // 2)
    puff(out, hx, GROUND_Y - 4, 4, "white")
    puff(out, hx - 5, GROUND_Y - 2, 2, "cream")
    puff(out, hx + 5, GROUND_Y - 2, 2, "cream")
    bit = load("Enemies1/MockingBit/spin.png", (0, 0, 24, 24))  # faces left, at Mega Man
    paste(bit, 47 - 12, 147 - 14)
    mm = load("Megaman/Jump.png")
    paste(mm, 38 - 24, 132 - 48)

    out = out.convert("RGB")
    out.save(os.path.join(HERE, "mockup_1x.png"))
    out.resize((W * 2, H * 2), Image.NEAREST).save(os.path.join(HERE, "mockup.png"))
    print("sprite source colors snapped to NES:", sorted(OFF))


if __name__ == "__main__":
    main()
