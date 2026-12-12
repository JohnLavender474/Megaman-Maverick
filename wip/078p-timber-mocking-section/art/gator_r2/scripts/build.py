"""Gator round 2: builds every frame of the spec's art list (specs/gator.md, section 8) from the parts.
Rules kept in code: fixed 48x32 frame, ground line = row 31, nothing is rotated (bodies bend in whole-pixel
steps per segment, the wheel is drawn per turn step from its geometry), red never shares an 8x8 cell with green."""
import math, sys
from lib import *
from parts import *

HX, HY = 6, 14          # head origin, crawl pose
BX, BY = 23, 15         # body origin, crawl pose
D0 = (0, 0, 0, 0, 0)

def body(f, y=BY, d=D0, x=BX):
    """Plates and tail; d = extra dy per segment (P1, P2, T1, T2, T3): the body bends in steps, nothing turns."""
    g = grid(BODY)
    for (a, b), dy in reversed(list(zip(SEGS, d))):
        stamp(f, '\n'.join(r[a:b + 1] for r in g), x + a, y + dy, clip=True)

def ajar(h):
    """The shut head with the lower jaw dropped 1 px (a dark gap under the upper teeth)."""
    g = grid(h)
    gap = ''.join('K' if (c == 'W' and i < 11) else c for i, c in enumerate(g[10]))
    return '\n'.join(g[:10] + [gap] + g[10:])
HEAD_AJAR = ajar(HEAD)

def head(f, h=HEAD, dx=0, dy=0, eye=None, top=0, vflip=False):
    """top = rows the open head has above the shut head's row 0."""
    stamp(f, h, HX + dx, HY + dy - top, clip=True, vflip=vflip)
    if eye: stamp(f, eye, HX + dx + 9, HY + dy + (len(grid(h)) - 5 if vflip else 2), clip=True)

def leg(f, part, x, lift=0, dy=None):
    """Leg with its foot on the ground line (or lift px above it); x = the thigh pad's left column."""
    g = grid(part)
    stamp(f, part, x - (2 if part is LEG_FWD else 0), (FH - len(g) - lift) if dy is None else dy, clip=True)

def fx(f, part, x, y):
    stamp(f, part, x, y, clip=True)

# ---- land poses -------------------------------------------------------------------------------------------------
def crawl(k):
    f = frame()
    bob = (0, -1, 0, -1)[k]
    tail = ((0, 0, 0, 0, 1), D0, (0, 0, 0, -1, -1), D0)[k]
    fl, rl = ((LEG_FWD, LEG_BACK), (LEG, LEG_LIFT), (LEG_BACK, LEG_FWD), (LEG_LIFT, LEG))[k]
    body(f, BY + bob, tail)
    leg(f, rl, 31, 1 if rl is LEG_LIFT else 0); leg(f, fl, 24, 1 if fl is LEG_LIFT else 0)
    head(f, dy=bob)
    return f

def sleep(k):
    """Flat on its belly, shutter down. Frame 2: plates rise 1 px (breath in), jaw drops, snot bubble grows."""
    f = frame()
    body(f, 19, (-k, -k, 0, 0, 0))
    stamp(f, LEG_FLAT, 23, 28); stamp(f, LEG_FLAT, 30, 28)
    head(f, HEAD_AJAR if k else HEAD, dy=2 if k else 3, eye=EYE_SHUT)
    if k: fx(f, BUBBLE_L, 2, 18)
    else: fx(f, BUBBLE_S, 3, 20)
    return f

def startle(k):
    f = frame()
    if k == 0:      # jolt: legs straight, jaw drops, eye pops, tail up
        body(f, 11, (0, 0, -1, -2, -3)); leg(f, LEG_LONG, 24); leg(f, LEG_LONG, 31)
        head(f, HEAD_HALF, dy=-4, eye=EYE_WIDE)
    elif k == 1:    # head-shake
        body(f, 14, (0, 0, 0, -1, -1)); leg(f, LEG, 24); leg(f, LEG, 31)
        head(f, HEAD, dx=1, dy=-2, eye=EYE_WIDE); fx(f, TICKS, 2, 15)
    else:           # settles, facing forward
        body(f, BY); leg(f, LEG, 24); leg(f, LEG, 31); head(f)
    return f

def open_jaws(k):
    f = frame()
    if k == 0:
        body(f, BY, (-2, -1, 0, 0, 0)); leg(f, LEG_LONG, 24); leg(f, LEG, 31)
        head(f, HEAD_HALF, dy=-2, eye=EYE_ANGRY)
    else:
        body(f, BY, (-3, -2, -1, 0, 1)); leg(f, LEG_LONG, 24); leg(f, LEG, 31)
        head(f, HEAD_WIDE, dy=-3, top=5, eye=EYE_FLASH)
    return f

def snap(k):
    """Lunge lean: the whole gator 2 px forward and low, legs trailing, jaws shut on a spark."""
    f = frame()
    body(f, BY + 1, (0, 0, 0, -1, -1), x=BX - 3); leg(f, LEG_BACK, 21); leg(f, LEG_BACK, 28)
    head(f, HEAD, dx=-3, dy=1, eye=EYE_ANGRY)
    fx(f, SPARK_L if k == 0 else SPARK_S, 0 if k == 0 else 1, 19 if k == 0 else 23)
    return f

def recover(k):
    f = frame()
    body(f, BY); leg(f, LEG, 24); leg(f, LEG, 31)
    if k == 0: head(f, HEAD_AJAR, dx=1, dy=-2); fx(f, TICKS, 2, 16)
    else: head(f, HEAD_AJAR, dy=-1)
    return f

# ---- wheel ------------------------------------------------------------------------------------------------------
EYE_HUB = ((12, 10), (13, 10), (9, 11), (10, 11), (11, 11), (12, 11), (13, 11), (10, 12), (11, 12), (12, 12))

def wheel(theta):
    """The armored wheel at turn step theta (degrees, counter-clockwise = rolling left), 24 x 24.
    Each step is drawn from the wheel's geometry on the pixel grid: 4 plates with seams, a steel saw tooth and two
    rivets per plate, a dark hub. The light (top-left) and the glaring eye in the hub do not turn."""
    f = frame(24, 24); px = f.load(); d = ImageDraw.Draw(f)
    K, G, W = COL['K'], COL['G'], COL['W']
    def pt(r, a, tang=0.0):
        a = math.radians(a)
        return (11.5 + r * math.cos(a) - tang * math.sin(a), 11.5 - r * math.sin(a) - tang * math.cos(a))
    for k in range(4):   # saw teeth first, the disc covers their roots
        a = theta + 45 + 90 * k
        d.polygon([pt(9.4, a, -1.9), pt(9.4, a, 1.9), pt(12.6, a)], fill=K)
    for y in range(24):
        for x in range(24):
            dx, dy = x - 11.5, 11.5 - y
            r = math.hypot(dx, dy); a = math.degrees(math.atan2(dy, dx)) % 360
            rel = (a - theta) % 90
            perp = r * math.sin(math.radians(min(rel, 90 - rel)))      # distance to the nearest seam line
            if r <= 4.4: px[x, y] = K
            elif r <= 9.2:
                c = K if perp < 0.55 else G
                if c == G and 7.9 <= r and 100 <= a <= 170: c = W
                px[x, y] = c
            elif r <= 10.3: px[x, y] = K
    for k in range(4):
        a = theta + 45 + 90 * k
        d.polygon([pt(8.8, a, -1.2), pt(8.8, a, 1.2), pt(11.2, a)], fill=W)
        for off in (-25, 25):   # rivets turn with the plates
            x, y = pt(6.8, a + off); px[round(x), round(y)] = W
    for x, y in EYE_HUB: px[x, y] = W
    return f

WX, WY = 12, 9   # the disc rests on the ground line; a tooth that points down digs in (clipped)
def spin(k):
    f = frame()
    f.alpha_composite(wheel(11.25 + 22.5 * k).crop((0, 0, 24, 23)), (WX, WY))
    fx(f, (DUST_A, DUST_B)[k % 2], 37, 29)
    return f

def curl(k):
    f = frame()
    if k == 0:      # crouch: wind-up
        body(f, 18, (0, 0, 0, 1, 1)); stamp(f, LEG_FLAT, 23, 28); stamp(f, LEG_FLAT, 30, 28)
        head(f, HEAD, dy=3, eye=EYE_ANGRY)
    elif k == 1:    # hunch: back arches, head and tail tuck under
        body(f, 14, (2, 0, 0, 2, 4)); leg(f, LEG, 24); leg(f, LEG, 30)
        head(f, HEAD, dy=3, eye=EYE_SHUT)
    elif k == 2:    # the plates close over; snout and tail tip still show
        head(f, HEAD, dx=5, dy=3, eye=EYE_SHUT)
        g = grid(BODY); stamp(f, '\n'.join(r[14:] for r in g), 31, 20)
        f.alpha_composite(wheel(78.75).crop((0, 0, 24, 23)), (WX, WY))
    else:           # the wheel, rev spark
        f.alpha_composite(wheel(11.25).crop((0, 0, 24, 23)), (WX, WY)); fx(f, SPARK_S, 36, 27); fx(f, DUST_A, 38, 29); fx(f, SPARK_S, 8, 28)
    return f

# ---- dizzy ------------------------------------------------------------------------------------------------------
def dizzy(k):
    f = frame()
    stamp(f, BELLYUP, BX, 21)
    for x, lean in ((24, k), (31, 1 - k)):
        stamp(f, LEG_BACK if lean else LEG_FWD, x - (0 if lean else 2), 16, vflip=True)
    head(f, HEAD_AJAR, dy=2, vflip=True, eye=(EYE_DIZZY_A, EYE_DIZZY_B)[k])
    return f

# ---- mud poses --------------------------------------------------------------------------------------------------
def lurk(k, eye=None, breath=0):
    """Swimming: legs swept back as paddles, tail sweep. Rows 16..21 (above the mud line) = eye turret + scutes."""
    f = frame()
    body(f, BY - breath, ((0, 0, 0, 1, 2), (0, 0, 0, -1, -2))[k] if not breath else D0)
    leg(f, (LEG_BACK, LEG_LIFT)[k], 31, k); leg(f, (LEG_LIFT, LEG_BACK)[k], 24, 1 - k)
    head(f, eye=eye)
    return f

def lurk_sleep(k):
    f = frame()
    body(f, BY, (-k, -k, 0, 0, 0)); leg(f, LEG_BACK, 31); leg(f, LEG_BACK, 24)
    head(f, eye=EYE_SHUT)
    if k: fx(f, BUBBLE_S, 3, 15)
    return f

def submerge(k):
    f = lurk(k, eye=EYE_ANGRY if k == 0 else EYE_SHUT)
    if k == 0: fx(f, BUBBLE_S, 12, 11)
    else: fx(f, BUBBLE_L, 10, 9); fx(f, BUBBLE_S, 18, 11); fx(f, BUBBLE_S, 27, 13)
    return f

def leap(k):
    f = frame()
    if k == 0:      # rising: body in steps up to the head, jaws wide
        d = (-12, -8, -4, -1, 1); y = 20
        body(f, y, d)
        leg(f, LEG_LIFT, 25, dy=y + d[0] + 11); leg(f, LEG_LIFT, 31, dy=y + d[1] + 11)
        head(f, HEAD_WIDE, dy=y + d[0] - BY, top=5, eye=EYE_FLASH)
    else:           # apex/fall: nose down, jaws shut
        d = (0, -2, -4, -6, -7); y = 16
        body(f, y, d)
        leg(f, LEG_LIFT, 25, dy=y + d[0] + 11); leg(f, LEG_LIFT, 31, dy=y + d[1] + 11)
        head(f, HEAD, dy=y + d[0] - BY + 1, eye=EYE_ANGRY)
    return f

def climb_out():
    f = frame()
    d = (-6, -4, -2, 0, 1); y = 18
    body(f, y, d)
    leg(f, LEG_FWD, 24, dy=y + d[0] + 9); leg(f, LEG_LONG, 31)
    head(f, HEAD, dy=y + d[0] - BY)
    return f

def frozen():
    f = crawl(0); px = f.load()
    for y in range(FH):
        for x in range(FW):
            if px[x, y] in ICE: px[x, y] = ICE[px[x, y]]
    return f

# ---- overhead (16 x 16, palette B) ------------------------------------------------------------------------------
def zzz(k):
    f = frame(16, 16)
    if k == 0: stamp(f, Z_TINY, 1, 10)
    elif k == 1: stamp(f, Z_TINY, 0, 11); stamp(f, Z_SMALL, 5, 5)
    else: stamp(f, Z_SMALL, 1, 9); stamp(f, Z_BIG, 7, 1)
    return f

def alert():
    f = frame(16, 16); stamp(f, ALERT, 5, 2); return f

def stars(k):
    f = frame(16, 16)
    pts = ((1, 6), (10, 4), (6, 10)) if k == 0 else ((5, 3), (11, 8), (0, 9))
    for i, (x, y) in enumerate(pts): stamp(f, STAR if i < 2 else STAR_S, x, y)
    return f

# key: (frame builder list, timings in s, loop)
ANIMS = {
    'sleep': ([lambda k=k: sleep(k) for k in range(2)], (0.8, 0.6), True),
    'startle': ([lambda k=k: startle(k) for k in range(3)], (0.1, 0.3, 0.2), False),
    'crawl': ([lambda k=k: crawl(k) for k in range(4)], (0.1,) * 4, True),
    'open_jaws': ([lambda k=k: open_jaws(k) for k in range(2)], (0.1, 0.3), False),
    'snap': ([lambda k=k: snap(k) for k in range(2)], (0.075, 0.075), False),
    'recover': ([lambda k=k: recover(k) for k in range(2)], (0.25, 0.25), False),
    'curl': ([lambda k=k: curl(k) for k in range(4)], (0.125,) * 4, False),
    'spin': ([lambda k=k: spin(k) for k in range(4)], (0.05,) * 4, True),
    'dizzy': ([lambda k=k: dizzy(k) for k in range(2)], (0.15, 0.15), True),
    'lurk': ([lambda k=k: lurk(k) for k in range(2)], (0.2, 0.2), True),
    'lurk_sleep': ([lambda k=k: lurk_sleep(k) for k in range(2)], (0.8, 0.6), True),
    'submerge': ([lambda k=k: submerge(k) for k in range(2)], (0.25, 0.25), False),
    'leap': ([lambda k=k: leap(k) for k in range(2)], (0.1, 0.6), False),
    'climb_out': ([climb_out], (0.5,), False),
    'frozen': ([frozen], (0.5,), False),
}
OVER = {
    'zzz': ([lambda k=k: zzz(k) for k in range(3)], (0.3,) * 3, True),
    'alert': ([alert], (0.5,), False),
    'stars': ([lambda k=k: stars(k) for k in range(2)], (0.15, 0.15), True),
}

def frames(table):
    return {key: [b() for b in v[0]] for key, v in table.items()}

MUD = (0x50, 0x30, 0x00, 255)
SHEET_BG = (72, 80, 104, 255)

def strip(ims):
    s = Image.new('RGBA', (ims[0].width, ims[0].height * len(ims)), (0, 0, 0, 0))
    for i, im in enumerate(ims): s.paste(im, (0, i * im.height))
    return s

def with_overhead(main, over):
    """Preview only: the overhead sprite 1.5 tiles (24 px) above the body's top-center, 8 px toward the snout."""
    c = Image.new('RGBA', (48, 56), (0, 0, 0, 0))
    c.alpha_composite(main, (0, 24)); c.alpha_composite(over, (8, 8))
    return c

def gif(path, ims, secs, loop, S=4):
    """4x preview on the mud color; one shared palette for all frames of the GIF."""
    pal = [MUD[:3], COL['K'][:3], COL['G'][:3], COL['W'][:3], COL['R'][:3], (0x3C, 0xBC, 0xFC), (0x00, 0x78, 0xF8)]
    flat = sum((list(c) for c in pal), []) + [0] * (768 - 3 * len(pal))
    out = []
    for im in ims:
        bg = Image.new('RGBA', im.size, MUD); bg.alpha_composite(im)
        p = Image.new('P', im.size); p.putpalette(flat)
        px = bg.load(); pp = p.load()
        for y in range(im.height):
            for x in range(im.width): pp[x, y] = pal.index(px[x, y][:3])
        out.append(p.resize((im.width * S, im.height * S), Image.NEAREST))
    ms = [max(20, int(round(s * 100)) * 10) for s in secs]
    if not loop: ms[-1] += 600      # hold the last frame of a one-shot before the preview repeats
    out[0].save(path, save_all=True, append_images=out[1:], duration=ms, loop=0, disposal=1, optimize=False)

def ref(path, crop=None):
    im = Image.open(os.path.join(REPO_FRAMES, path)).convert('RGBA')
    return im.crop(crop) if crop else im

def sheet(F, Ov, path, S=4):
    font = ImageFont.load_default()
    items = []
    for k, v in F.items():
        for i, im in enumerate(v): items.append(('%s %d/%d' % (k, i + 1, len(v)), im, True))
    for k, v in Ov.items():
        for i, im in enumerate(v): items.append(('%s %d/%d' % (k, i + 1, len(v)), im, False))
    r1 = lambda n: Image.open(os.path.join(T, 'art/gator_r1/poses/1x/gator_%s.png' % n)).convert('RGBA')
    items += [('round 1: walk', r1('walk_1'), True), ('round 1: jaws open', r1('jaws_open'), True), ('round 1: asleep', r1('sleep_2'), True),
              ('round 1: spin', r1('spin_1'), False), ('ref: Mega Man', ref('Megaman/Stand.png', (0, 16, 48, 48)), False),
              ('ref: MockingByte', ref('Enemies1/MockingByte/hover.png', (0, 0, 24, 24)), False),
              ('ref: CanonHopper', ref('Enemies1/CanonHopper/stand.png'), False)]
    pad = 8; W = 6 * (48 * S + pad) + pad
    x = y = pad; rowh = 0; placed = []
    for n, im, mudbg in items:
        w, h = im.width * S, im.height * S
        if x + w + pad > W: x = pad; y += rowh + 20; rowh = 0
        placed.append((n, im, x, y, mudbg)); x += w + pad; rowh = max(rowh, h)
    y += rowh + 24; line_y = y
    H = y + 14 + 32 + 8 + 14 + 64 + 8 + 16
    sh = Image.new('RGBA', (W, H), SHEET_BG); d = ImageDraw.Draw(sh)
    for n, im, x, y, mudbg in placed:
        d.rectangle([x, y, x + im.width * S - 1, y + im.height * S - 1], fill=MUD if mudbg else (96, 104, 128, 255))
        sh.alpha_composite(up(im, S), (x, y))
        d.text((x, y + im.height * S + 4), n, fill=(255, 255, 255, 255), font=font)
    mm = ref('Megaman/Stand.png', (0, 16, 48, 48))
    row = [mm, r1('walk_1'), F['sleep'][1], F['crawl'][0], F['open_jaws'][1], F['spin'][0], F['dizzy'][0], F['leap'][0],
           ref('Enemies1/MockingByte/hover.png', (0, 0, 24, 24)), ref('Enemies1/CanonHopper/stand.png')]
    for s2, yy, lab in ((1, line_y, '1x (NES pixels): Mega Man, round 1, then round 2'), (2, line_y + 14 + 32 + 8, '2x (game scale)')):
        d.text((pad, yy), lab, fill=(255, 255, 255, 255), font=font); yy += 14
        d.rectangle([pad, yy, W - pad, yy + 32 * s2 - 1], fill=MUD)
        x = pad + 4
        for im in row:
            if x + im.width * s2 > W - pad: break
            sh.alpha_composite(up(im, s2), (x, yy + (32 - im.height) * s2)); x += (im.width + 2) * s2
    d.text((pad, H - 14), 'Gator round 2. Palette A: 000000 00A800 FCFCFC (armor). Palette B: 000000 F83800 FCFCFC (steel head, lens, mouth, belly light, overhead). Frozen = swap to 3CBCFC / 0078F8.', fill=(255, 255, 255, 255), font=font)
    sh.save(path)

if __name__ == '__main__':
    F = frames(ANIMS); Ov = frames(OVER)
    for sub in ('strips/1x', 'strips/2x', 'gifs', 'study'): os.makedirs(os.path.join(OUT, sub), exist_ok=True)
    for table, pre in ((F, ''), (Ov, 'overhead_')):
        for k, v in table.items():
            s = strip(v)
            s.save(os.path.join(OUT, 'strips/1x', pre + k + '.png')); up(s, 2).save(os.path.join(OUT, 'strips/2x', pre + k + '.png'))
    for k, v in F.items(): gif(os.path.join(OUT, 'gifs', k + '.gif'), v, ANIMS[k][1], ANIMS[k][2])
    for k, v in Ov.items(): gif(os.path.join(OUT, 'gifs', 'overhead_' + k + '.gif'), v, OVER[k][1], OVER[k][2])
    # combined previews: main + overhead (0.1 s ticks)
    def ticks(v, secs, n): 
        seq = []
        for im, s in zip(v, secs): seq += [im] * int(round(s * 10))
        return [seq[i % len(seq)] for i in range(n)]
    for name, mk, ok, n in (('sleep_with_zzz', 'sleep', 'zzz', 28), ('dizzy_with_stars', 'dizzy', 'stars', 6)):
        a = ticks(F[mk], [round(s, 1) if s >= .1 else .1 for s in ANIMS[mk][1]], n); b = ticks(Ov[ok], [round(s, 1) for s in OVER[ok][1]], n)
        gif(os.path.join(OUT, 'gifs', name + '.gif'), [with_overhead(x, y) for x, y in zip(a, b)], [0.1 if mk == 'sleep' else 0.15] * n, True)
    gif(os.path.join(OUT, 'gifs', 'startle_with_alert.gif'), [with_overhead(x, Ov['alert'][0]) for x in F['startle']], ANIMS['startle'][1], False)
    sheet(F, Ov, OUT + '/gator_concept_sheet.png')
    allf = [('%s %d' % (k, i + 1), im) for k, v in F.items() for i, im in enumerate(v)]
    zoom(allf[:18], OUT + '/study/zoom_a.png', cols=3, S=8); zoom(allf[18:], OUT + '/study/zoom_b.png', cols=3, S=8)
