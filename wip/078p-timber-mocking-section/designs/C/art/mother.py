"""Mother Mocking Byte: new NES mini boss art (1x art scale). Sweep pose + perch pose."""
from PIL import Image, ImageDraw

K = (0, 0, 0, 255)
D = (0x44, 0x28, 0xBC, 255)   # dusk purple, dark
L = (0x98, 0x78, 0xF8, 255)   # dusk purple, light
W = (0xF0, 0xD0, 0xB0, 255)   # bone white
Y = (0xF8, 0xB8, 0x00, 255)   # yellow
T = (0, 0, 0, 0)
P1 = [K, D, L]
P2 = [K, W, Y]


def outline(im):
    px = im.load()
    w, h = im.size
    add = []
    for y in range(h):
        for x in range(w):
            if px[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < w and 0 <= ny < h and px[nx, ny][3] and px[nx, ny] != K:
                        add.append((x, y))
                        break
    for p in add:
        px[p] = K


def scallops(im, mask_color, dark, region, step=4, rows=3, skew=0):
    """Feather texture like the small MockingByte: staggered dark ticks on the light fill."""
    px = im.load()
    x0, y0, x1, y1 = region
    for y in range(y0, y1):
        r = (y - y0) // rows
        for x in range(x0, x1):
            if px[x, y] != mask_color:
                continue
            xx = x + r * 2 + skew * r
            if (y - y0) % rows == rows - 1 and xx % step in (0, 1):
                px[x, y] = dark
            elif (y - y0) % rows == rows - 2 and xx % step == 2:
                px[x, y] = dark


def dist(a, b):
    return sum((a[i] - b[i]) ** 2 for i in range(3))


def cell_quantize(im, ox=0, oy=0):
    """Each 8x8 cell uses one sprite palette (3 colors + transparent)."""
    px = im.load()
    w, h = im.size
    for cy in range(-((8 - oy) % 8), h, 8):
        for cx in range(-((8 - ox) % 8), w, 8):
            cells = [(x, y) for y in range(max(cy, 0), min(cy + 8, h)) for x in range(max(cx, 0), min(cx + 8, w))
                     if px[x, y][3]]
            if not cells:
                continue
            best = None
            for pal in (P1, P2):
                cost = sum(min(dist(px[p], c) for c in pal) for p in cells)
                if best is None or cost < best[0]:
                    best = (cost, pal)
            pal = best[1]
            for p in cells:
                if px[p] not in pal:
                    if pal is P2:
                        px[p] = K          # purple inside a chest/eye cell becomes outline
                    else:
                        px[p] = L if px[p] == W else D


class Sprite:
    """Parts are drawn on their own layer and outlined, so parts get black lines between them."""

    def __init__(self, w, h):
        self.im = Image.new('RGBA', (w, h), T)

    def part(self, fn, line=True):
        layer = Image.new('RGBA', self.im.size, T)
        fn(ImageDraw.Draw(layer), layer)
        if line:
            outline(layer)
        self.im.alpha_composite(layer)


def recolor(layer, src, dst, cond):
    px = layer.load()
    for y in range(layer.height):
        for x in range(layer.width):
            if px[x, y] == src and cond(x, y):
                px[x, y] = dst


def face(sp, dy):
    """Mask, slanted yellow eye, hooked beak, swept crest. Shared by both poses (dy moves it by whole cells)."""
    def crest_back(d, l):
        d.polygon([(16, 19 + dy), (24, 11 + dy), (41, 6 + dy), (35, 13 + dy), (31, 20 + dy)], fill=D)
    def crest_front(d, l):
        d.polygon([(25, 20 + dy), (36, 14 + dy), (48, 12 + dy), (40, 18 + dy), (35, 23 + dy)], fill=L)
        d.line([(30, 19 + dy), (41, 15 + dy)], fill=D)
    def mask(d, l):
        d.polygon([(9, 31 + dy), (9, 28 + dy), (16, 24 + dy), (32, 21 + dy), (30, 31 + dy)], fill=K)
        d.polygon([(12, 30 + dy), (12, 28 + dy), (18, 25 + dy), (28, 24 + dy), (27, 27 + dy), (24, 30 + dy)], fill=Y)
        d.rectangle([15, 27 + dy, 17, 29 + dy], fill=K)
    def beak(d, l):
        d.polygon([(10, 30 + dy), (4, 31 + dy), (1, 34 + dy), (0, 38 + dy), (1, 42 + dy), (4, 38 + dy), (9, 39 + dy), (12, 35 + dy)], fill=D)
        d.line([(3, 36 + dy), (10, 35 + dy)], fill=K)
        d.line([(5, 33 + dy), (7, 33 + dy)], fill=L)
    sp.part(crest_back); sp.part(crest_front)
    sp.part(mask, line=False); sp.part(beak)


def sweep():
    sp = Sprite(96, 64)
    def far_wing(d, l):
        d.polygon([(30, 27), (38, 12), (50, 3), (61, 1), (55, 6), (61, 9), (52, 13), (55, 18), (44, 26)], fill=D)
        d.line([(44, 10), (56, 5)], fill=K); d.line([(44, 16), (56, 12)], fill=K)
    def tail(d, l):
        d.polygon([(62, 34), (80, 31), (94, 29), (90, 34), (95, 38), (88, 40), (92, 45), (82, 46), (64, 46)], fill=L)
        d.line([(72, 36), (90, 34)], fill=D); d.line([(72, 40), (88, 40)], fill=D); d.line([(70, 44), (84, 44)], fill=D)
    def feet(d, l):
        d.polygon([(50, 47), (62, 47), (70, 50), (77, 50), (77, 52), (71, 53), (74, 56), (68, 55), (62, 53), (50, 51)], fill=Y)
        d.line([(63, 51), (69, 52)], fill=K)
    def body(d, l):
        d.ellipse([24, 26, 72, 49], fill=L)
        d.ellipse([8, 17, 36, 45], fill=L)
        d.polygon([(12, 40), (30, 44), (30, 49), (18, 46)], fill=L)
        recolor(l, L, W, lambda x, y: (y >= 32 and x < 32 + (y - 32)) or y >= 40)
        d.line([(34, 41), (40, 42)], fill=K); d.line([(44, 44), (52, 44)], fill=K)
    def wing(d, l):
        d.polygon([(29, 31), (41, 17), (56, 8), (72, 3), (85, 2), (78, 7), (88, 9), (80, 14), (89, 17), (80, 21),
                   (86, 25), (75, 28), (79, 32), (62, 35), (42, 36)], fill=L)
        scallops(l, L, D, (28, 2, 68, 38), step=5, rows=4)
        for a, b in (((66, 8), (83, 5)), ((66, 14), (86, 12)), ((66, 20), (86, 20)), ((64, 26), (83, 27)), ((58, 31), (76, 32))):
            d.line([a, b], fill=K)
    sp.part(far_wing); sp.part(tail); sp.part(feet); sp.part(body); sp.part(wing)
    face(sp, 0)
    return sp.im


def perch():
    sp = Sprite(56, 72)
    def tail(d, l):
        d.polygon([(38, 46), (49, 50), (54, 62), (48, 59), (48, 66), (42, 60), (36, 56)], fill=D)
        d.line([(42, 52), (47, 60)], fill=K)
    def feet(d, l):
        d.rectangle([17, 60, 19, 66], fill=Y); d.rectangle([29, 60, 31, 66], fill=Y)
        d.polygon([(11, 67), (20, 65), (23, 69), (11, 70)], fill=Y)
        d.polygon([(24, 67), (32, 65), (36, 69), (24, 70)], fill=Y)
    def body(d, l):
        d.ellipse([9, 22, 46, 62], fill=L)
        d.ellipse([8, 1, 36, 29], fill=L)
        recolor(l, L, W, lambda x, y: (y >= 16 and x < 32) and not (x >= 24 and y < 24 + (32 - x))) 
        d.line([(14, 40), (20, 41)], fill=K); d.line([(16, 48), (24, 48)], fill=K)
    def wing(d, l):
        d.polygon([(32, 24), (42, 25), (48, 32), (49, 46), (45, 58), (41, 53), (39, 62), (35, 55), (32, 48)], fill=L)
        scallops(l, L, D, (30, 24, 52, 50), step=5, rows=4)
        d.line([(41, 50), (42, 40)], fill=K); d.line([(36, 52), (37, 44)], fill=K)
    sp.part(tail); sp.part(feet); sp.part(body); sp.part(wing)
    face(sp, -16)
    return sp.im


def violations(im):
    px = im.load(); n = 0
    for cy in range(0, im.height, 8):
        for cx in range(0, im.width, 8):
            cols = {px[x, y] for y in range(cy, min(cy + 8, im.height)) for x in range(cx, min(cx + 8, im.width)) if px[x, y][3]}
            if cols and not (cols <= set(P1) or cols <= set(P2)):
                n += 1
    return n


def build():
    s, p = sweep(), perch()
    cell_quantize(s); cell_quantize(p)
    assert violations(s) == 0 and violations(p) == 0
    return s, p


if __name__ == '__main__':
    s, p = build()
    sheet = Image.new('RGBA', (160, 72), T)
    sheet.paste(s, (0, 4)); sheet.paste(p, (100, 0))
    sheet.save('mother_sheet.png')
    big = Image.new('RGBA', (160, 72), (0xF8, 0xD8, 0x78, 255)); big.alpha_composite(sheet)
    big.resize((960, 432), 0).save('_mother_big.png')
