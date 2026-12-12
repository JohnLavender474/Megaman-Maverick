"""Design C signature moment: NES concept mockup (256x224, saved at 1x and 2x)."""
import math, os, random
from PIL import Image, ImageDraw
import mother

HERE = os.path.dirname(os.path.abspath(__file__))
FR = os.path.normpath(os.path.join(HERE, '../../../../../assets/sprites/frames'))
W, H = 256, 224


def c(h):
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


BD = c('F8D878')                                        # shared backdrop: golden morning sky
PA = [c('FCE0A8'), c('F8F8F8'), c('FCA044')]            # sky: glow, mist, far snags
PB = [c('000000'), c('503000'), c('AC7C00')]            # dead cypress wood
PC = [c('000000'), c('E45C10'), c('FCE0A8')]            # great nest: twigs + logger's rope
PD = [c('005800'), c('008888'), c('B8F8D8')]            # Spanish moss
PALS = [PA, PB, PC, PD]
K = c('000000'); BR = c('503000'); TAN = c('AC7C00'); OR = c('E45C10'); CREAM = c('FCE0A8')
MIST = c('F8F8F8'); FAR = c('FCA044'); M1, M2, M3 = PD
PINK = c('F8A4C0'); PINKL = c('F8D8F8'); PINKD = c('F85898')
rnd = random.Random(7)


def dist(a, b):
    return sum((a[i] - b[i]) ** 2 for i in range(3))


def tile_quantize(im):
    """Each 16x16 tile: backdrop + one background palette."""
    px = im.load()
    for ty in range(0, H, 16):
        for tx in range(0, W, 16):
            pts = [(x, y) for y in range(ty, ty + 16) for x in range(tx, tx + 16)]
            best = None
            for pal in PALS:
                miss = sum(1 for p in pts if px[p] != BD and px[p] not in pal)
                if best is None or miss < best[0]:
                    best = (miss, pal)
            pal = best[1]
            for p in pts:
                v = px[p]
                if v == BD or v in pal:
                    continue
                if v in PA or v in PD:
                    px[p] = BD                         # sky and moss never smear into another palette
                else:
                    px[p] = min(pal + [BD], key=lambda q: dist(v, q))


# ---------------------------------------------------------------- background
def sky(d, im):
    # sun low at the left, pale disc with a dithered halo
    cx, cy = 34, 70
    for y in range(cy - 34, cy + 35):
        for x in range(0, cx + 35):
            r = math.hypot(x - cx, y - cy)
            if r < 19:
                im.putpixel((x, y), MIST)
            elif r < 25:
                im.putpixel((x, y), CREAM)
            elif r < 33 and (x + y) % 2 == 0:
                im.putpixel((x, y), CREAM)
    # light bands toward the horizon
    for y, every in ((144, 4), (146, 4), (148, 2), (150, 2), (152, 2)):
        for x in range(0, W):
            if (x + y // 2) % every == 0:
                d.point((x, y), fill=CREAM); d.point((x, y + 1), fill=CREAM)
    d.rectangle([0, 154, W, 176], fill=CREAM)
    # far dead snags poking out of the mist
    for x0, top, wd in ((18, 146, 4), (60, 150, 3), (104, 146, 4), (140, 150, 3), (166, 144, 4)):
        d.polygon([(x0, top), (x0 + wd, top + 2), (x0 + wd + 2, 176), (x0 - 3, 176)], fill=FAR)
        d.line([(x0 + 1, top + 8), (x0 - 6, top + 2)], fill=FAR, width=2)
        d.line([(x0 + wd, top + 12), (x0 + wd + 7, top + 5)], fill=FAR, width=2)
    # mist banks: long lozenges
    d.rectangle([0, 166, W, 176], fill=MIST)
    for (x, y, w, h) in ((-10, 150, 70, 5), (40, 157, 100, 6), (120, 149, 70, 4), (176, 156, 60, 5), (96, 163, 80, 4),
                         (0, 162, 50, 4), (150, 142, 40, 2), (60, 145, 36, 2), (200, 147, 30, 2)):
        d.rectangle([x + 4, y, x + w - 4, y + h], fill=MIST)
        d.rectangle([x + 2, y + 1, x + w - 2, y + h - 1], fill=MIST)
        if h >= 4:
            d.rectangle([x, y + 2, x + w, y + h - 2], fill=MIST)
        d.rectangle([x + 10, y - 1, x + w // 2, y - 1], fill=MIST)
        d.rectangle([x + w // 3, y + h + 1, x + w - 12, y + h + 1], fill=MIST)


def bark(d, im, box, lit_left=True, seed=0):
    """Weathered wood fill: brown body, tan lit streaks, black grain."""
    x0, y0, x1, y1 = box
    r = random.Random(seed)
    d.rectangle(box, fill=BR)
    horiz = (x1 - x0) > (y1 - y0)
    for _ in range(max(4, (x1 - x0) * (y1 - y0) // 60)):
        if horiz:
            x = r.randrange(x0, x1); y = r.randrange(y0 + 1, max(y0 + 2, y1)); ln = r.randrange(5, 16)
            d.line([(x, y), (min(x1, x + ln), y)], fill=K if r.random() < .6 else TAN)
        else:
            x = r.randrange(x0 + 1, x1); y = r.randrange(y0, y1); ln = r.randrange(5, 16)
            d.line([(x, y), (x, min(y1, y + ln))], fill=K if r.random() < .6 else TAN)


def right_trunk(d, im):
    x0 = 224
    bark(d, im, (x0, 0, W, 176), seed=3)
    d.rectangle([x0 + 1, 0, x0 + 4, 176], fill=TAN)            # lit edge (sun is left)
    for y in range(0, 176, 7):
        d.line([(x0 + 4, y), (x0 + 6, y + 3)], fill=TAN)
    d.line([(x0, 0), (x0, 176)], fill=K)
    # knot
    # the logger's notch: pale fresh wood wedge
    d.polygon([(x0, 44), (x0 + 16, 54), (x0, 64)], fill=K)
    d.polygon([(x0, 47), (x0 + 12, 54), (x0, 61)], fill=TAN)
    # dead twigs across the top
    for pts in ([(224, 12), (200, 6), (180, 9), (164, 3)], [(200, 6), (190, 0)], [(224, 24), (208, 20), (196, 23)]):
        d.line(pts, fill=K, width=3); d.line([(x, y - 1) for x, y in pts], fill=BR, width=1)


def limb(d, im, x0, x1, y, th, seed, broken_left=True):
    bark(d, im, (x0, y, x1, y + th), seed=seed)
    d.rectangle([x0, y + 1, x1, y + 2], fill=TAN)
    d.line([(x0, y), (x1, y)], fill=K); d.line([(x0, y + th), (x1, y + th)], fill=K)
    if broken_left:   # splintered end
        for i, dx in enumerate((6, 2, 8, 3, 7, 1, 5, 2, 6, 3, 4)[:th + 1]):
            d.line([(x0, y + i), (x0 + dx, y + i)], fill=BD)
            d.point((x0 + dx, y + i), fill=K)
    else:
        for i, dx in enumerate((6, 2, 8, 3, 7, 1, 5, 2, 6, 3, 4)[:th + 1]):
            d.line([(x1 - dx, y + i), (x1, y + i)], fill=BD)
            d.point((x1 - dx, y + i), fill=K)


def moss(d, im, x, y, lens):
    """Spanish moss: a draped clump of hanging strands, ragged ends."""
    for i, ln in enumerate(lens):
        xx = x + i * 2
        d.rectangle([xx, y, xx + 1, y + ln], fill=M2 if i % 2 == 0 else M1)
        for yy in range(y + 1 + (i % 3), y + ln, 4):
            d.point((xx, yy), fill=M3)
        d.point((xx + (i % 2), y + ln + 1), fill=M1)


def great_nest(d, im):
    """Huge woven nest of twigs and logger's rope, rows 2-4 over the long limb."""
    top, bot, cx = 50, 80, 128
    def half(y):          # round bowl
        t = (y - top) / (bot - top)
        return int(51 * math.sqrt(max(0.0, 1 - 0.62 * t * t)))
    r = random.Random(11)
    for y in range(top, bot + 1):
        hw = half(y)
        d.line([(cx - hw, y), (cx + hw, y)], fill=OR)
    # big eggs showing over the rim
    for ex in (cx - 22, cx - 2, cx + 18):
        d.ellipse([ex - 8, top - 13, ex + 8, top + 6], fill=K)
        d.ellipse([ex - 7, top - 12, ex + 7, top + 6], fill=CREAM)
        d.rectangle([ex + 2, top - 6, ex + 3, top - 5], fill=OR); d.rectangle([ex - 4, top - 2, ex - 3, top - 1], fill=OR)
    for y in range(top, top + 4):
        d.line([(cx - half(y), y), (cx + half(y), y)], fill=OR)
    # woven twigs: crossing black strokes, messy
    for band, y in enumerate(range(top + 3, bot - 1, 4)):
        hw = half(y + 2)
        for x in range(cx - hw + 1, cx + hw - 5, 6):
            xo = x + (3 if band % 2 else 0) + r.choice((0, 0, 1))
            ln = r.choice((4, 5, 6))
            if (band + (x // 6)) % 2:
                d.line([(xo, y), (xo + ln, y + 3)], fill=K)
            else:
                d.line([(xo, y + 3), (xo + ln, y)], fill=K)
    # logger's rope lashed twice around the bowl, sagging, twisted
    for ry in (57, 68):
        hw = half(ry + 2)
        for x in range(cx - hw + 1, cx + hw):
            sag = int(4 * (1 - ((x - cx) / hw) ** 2))
            d.rectangle([x, ry + sag - 1, x, ry + sag + 3], fill=K)
            d.rectangle([x, ry + sag, x, ry + sag + 2], fill=CREAM)
            if x % 4 == 0:
                d.line([(x, ry + sag + 2), (x + 1, ry + sag)], fill=K)
    # knot + frayed end hanging on the left
    d.rectangle([cx - 44, 58, cx - 39, 64], fill=K); d.rectangle([cx - 43, 59, cx - 40, 63], fill=CREAM)
    d.line([(cx - 42, 64), (cx - 44, 72), (cx - 42, 79)], fill=K, width=4)
    d.line([(cx - 42, 64), (cx - 44, 72), (cx - 42, 78)], fill=CREAM, width=2)
    # outline
    for y in range(top, bot + 1):
        hw = half(y)
        d.rectangle([cx - hw - 1, y, cx - hw, y], fill=K); d.rectangle([cx + hw, y, cx + hw + 1, y], fill=K)
    d.line([(cx - half(bot), bot), (cx + half(bot), bot)], fill=K)
    # rim: ragged twigs sticking up and out
    for x in range(cx - 51, cx + 52, 3):
        hgt = r.choice((2, 3, 5, 4, 7))
        lean = r.choice((-3, -2, 2, 3))
        col = K
        d.line([(x, top + 1), (x + lean, top - hgt)], fill=col)
        d.line([(x + 1, top + 1), (x + lean + 1, top - hgt)], fill=col)
    for sx, sgn in ((cx - 51, -1), (cx + 51, 1)):
        d.line([(sx, top + 3), (sx + sgn * 10, top - 4)], fill=K, width=2)
        d.line([(sx, top + 9), (sx + sgn * 8, top + 6)], fill=K, width=2)
        d.line([(sx - sgn * 2, top + 16), (sx + sgn * 5, top + 17)], fill=K, width=2)


def floor(d, im):
    """Broken crown of the giant snag."""
    bark(d, im, (0, 176, W, H), seed=5)
    d.rectangle([0, 177, W, 179], fill=TAN)
    for x in range(0, W, 2):
        if rnd.random() < .5:
            d.point((x, 180), fill=TAN)
        if rnd.random() < .25:
            d.rectangle([x, 178, x + 1, 179], fill=BR)
    d.line([(0, 176), (W, 176)], fill=K)
    # growth rings of old limbs
    for cx, cy in ((40, 204), (132, 208), (214, 200)):
        for rr, col in ((11, K), (9, TAN), (6, K), (3, TAN)):
            d.ellipse([cx - rr, cy - rr * 0.7, cx + rr, cy + rr * 0.7], outline=col)
    # long cracks
    for x in (84, 172):
        d.line([(x, 181), (x + 2, 196), (x - 1, 210), (x + 1, 223)], fill=K)


def background():
    im = Image.new('RGBA', (W, H), BD)
    d = ImageDraw.Draw(im)
    sky(d, im)
    right_trunk(d, im)
    limb(d, im, 66, 224, 82, 10, seed=1)                 # long limb: carries the great nest
    limb(d, im, 0, 95, 128, 9, seed=2, broken_left=False)   # left perch
    great_nest(d, im)
    floor(d, im)
    # Spanish moss: under the long limb, from the top twigs and the top edge
    moss(d, im, 82, 96, (6, 10, 13, 9, 12, 7))
    moss(d, im, 196, 96, (5, 9, 12, 8, 11, 6))
    moss(d, im, 178, 16, (5, 9, 13, 8, 11, 6))
    moss(d, im, 208, 32, (5, 8, 12, 7))
    moss(d, im, 6, 0, (8, 12, 9, 14, 10, 6))
    moss(d, im, 36, 0, (5, 9, 7, 11, 6))
    moss(d, im, 100, 0, (6, 10, 13, 8, 5))
    tile_quantize(im)
    return im


# ---------------------------------------------------------------- sprites
def frame(path, box, flip=False):
    im = Image.open(os.path.join(FR, path)).convert('RGBA').crop(box)
    return im.transpose(Image.FLIP_LEFT_RIGHT) if flip else im


def feather(tilt):
    """Pale-pink falling feather, 7x9 with outline."""
    rows = ["..KK...",
            ".KLPK..",
            ".KLPPK.",
            "KLPPPK.",
            "KPPDPK.",
            "KPDPPK.",
            ".KDPK..",
            "..KK...",
            "..K...."]
    m = {'K': K, 'P': PINK, 'L': PINKL, 'D': PINKD}
    im = Image.new('RGBA', (7, 9), (0, 0, 0, 0))
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch in m:
                im.putpixel((x, y), m[ch])
    return im.transpose(Image.FLIP_LEFT_RIGHT) if tilt else im


def ghost(src):
    """Mega Man's replayed move: a pink afterimage (dark outline, pink body, pale where he is light)."""
    out = Image.new('RGBA', src.size, (0, 0, 0, 0))
    a = src.load()
    for y in range(src.height):
        for x in range(src.width):
            if a[x, y][3]:
                edge = any(not (0 <= x + dx < src.width and 0 <= y + dy < src.height) or a[x + dx, y + dy][3] == 0
                           for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                v = a[x, y]
                if edge or v[:3] == (0, 0, 0):
                    out.putpixel((x, y), PINKD)
                elif v[2] > 200 and v[0] < 100 and v[1] < 150:      # dark blue armor
                    out.putpixel((x, y), PINK)
                else:
                    out.putpixel((x, y), PINKL)
    return out


def axe():
    G1, G2, HND = c('BCBCBC'), c('7C7C7C'), c('A81000')
    im = Image.new('RGBA', (30, 24), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.line([(1, 3), (20, 13)], fill=K, width=5)
    d.line([(2, 3), (20, 12)], fill=HND, width=3)
    d.line([(3, 3), (18, 11)], fill=c('F87858'))
    d.polygon([(17, 5), (24, 6), (29, 10), (29, 20), (24, 22), (18, 20), (20, 13)], fill=K)
    d.polygon([(19, 7), (24, 8), (27, 11), (27, 19), (24, 20), (20, 19), (22, 13)], fill=G1)
    d.polygon([(24, 12), (27, 12), (27, 19), (24, 20)], fill=G2)
    d.line([(20, 8), (23, 9)], fill=c('F8F8F8'))
    return im


def arc_y(x):
    return 112 + (64 / 72 ** 2) * (x - 120) ** 2


def paste(im, spr, x, y):
    im.alpha_composite(spr, (int(x), int(y)))


def render():
    im = background()
    d = ImageDraw.Draw(im)
    # nests + small bytes (real game art)
    paste(im, frame('Enemies1/MockingByte/awaken.png', (24, 24, 48, 48)), 30, 104)       # squawks awake on the perch
    paste(im, frame('Enemies1/MockingByte/sleep.png', (0, 0, 24, 24), flip=True), 190, 58)  # asleep on the long limb
    # egg cracking on the floor below the perch
    paste(im, frame('Projectiles1/MockingByteEgg/whole.png', (0, 0, 24, 24)), 20, 160)
    for i, (ex, ey) in zip((1, 3, 2), ((12, 150), (36, 152), (30, 142))):
        paste(im, frame('Projectiles1/MockingByteEgg/pieces/%d.png' % i, (0, 0, 24, 24)), ex - 8, ey - 8)
    # afterimages of the move she replays: run-up on the floor, top of the jump, landing on the perch
    paste(im, ghost(frame('Megaman/Run.png', (0, 0, 48, 48), flip=True)), 196 - 24, 176 - 48)
    paste(im, ghost(frame('Megaman/Jump.png', (0, 0, 48, 48), flip=True)), 126 - 24, 126 - 48)
    paste(im, ghost(frame('Megaman/Stand.png', (0, 0, 48, 48), flip=True)), 80 - 24, 128 - 48)
    # feather trail on the jump arc: floor -> perch
    xs = [188, 178, 148, 138, 128, 118, 108, 98]
    for i in range(len(xs) - 1):                      # small dots between feathers: the dotted line
        mx = (xs[i] + xs[i + 1]) // 2
        my = int(arc_y(mx))
        d.rectangle([mx - 2, my - 2, mx + 1, my + 1], fill=K)
        d.rectangle([mx - 1, my - 1, mx, my], fill=PINKL)
    for i, x in enumerate(xs):
        paste(im, feather(i % 2), x - 3, arc_y(x) - 5 + (i % 2))
    # the Mother, mid-sweep, beak on the line
    s, _ = mother.build()
    paste(im, s, 154, 94)
    # Mega Man leaps clear, buster aimed back at her
    paste(im, frame('Megaman/JumpShoot.png', (0, 0, 48, 48)), 2, 40)
    paste(im, frame('Projectiles1/Bullet/default.png', (8, 8, 24, 24)), 44, 60)
    # the logger's axe bites the trunk, chips fly
    paste(im, axe(), 203, 37)
    for (x, y, w, h) in ((216, 34, 2, 2), (208, 56, 3, 2), (198, 50, 2, 2), (219, 66, 2, 3), (192, 42, 2, 2), (212, 28, 2, 2)):
        d.rectangle([x - 1, y - 1, x + w, y + h], fill=K)
        d.rectangle([x, y, x + w - 1, y + h - 1], fill=CREAM)
    return im


if __name__ == '__main__':
    im = render().convert('RGB')
    im.save(os.path.join(HERE, 'mockup_1x.png'))
    im.resize((W * 2, H * 2), Image.NEAREST).save(os.path.join(HERE, 'mockup.png'))
    im.resize((W * 4, H * 4), Image.NEAREST).save(os.path.join(HERE, '_view4x.png'))
