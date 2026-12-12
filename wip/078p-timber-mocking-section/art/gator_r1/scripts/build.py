from lib import *
from parts import *

def rows(t): return grid(t)

def body(f, X, Y, head=HEAD, eye=None, swell=False, clip=False):
    b = rows(BACK)
    if swell:
        b = b[:7] + [b[7]] + b[7:]
        stamp(f, '\n'.join(b), X + 18, Y)
    else:
        stamp(f, BACK, X + 18, Y + 1, clip=clip)
    stamp(f, head, X, Y, clip=clip)
    if eye: stamp(f, eye, X + 9, Y + 3)

def walk(leg_f, leg_b, tail=None):
    f = frame(); X, Y = 4, 13
    body(f, X, Y)
    if tail: stamp(f, tail, X + 18 + 22, Y + 1 + 6)
    stamp(f, leg_f, X + 19, Y + 12); stamp(f, leg_b, X + 28, Y + 12)
    return f

def sleep(swell, puff):
    """Lying flat: the belly is on the ground (hidden), eye shutter closed."""
    f = frame(); X, Y = 4, 17
    b = rows(BACK)[:10]
    if swell: b = b[:6] + [b[6]] + b[6:]
    stamp(f, '\n'.join(b), X + 18, Y + 15 - len(b))
    stamp(f, HEAD, X, Y); stamp(f, EYE_CLOSED, X + 9, Y + 3)
    if puff: stamp(f, puff[0], X + puff[1], Y + puff[2])
    return f

def startled():
    f = frame(); X, Y = 4, 5
    stamp(f, LEG_DOWN, X + 19, Y + 12); stamp(f, LEG_DOWN, X + 28, Y + 12)
    body(f, X, Y, head=HEAD_GAPE, eye=EYE_WIDE)
    stamp(f, TAIL_UP, X + 18 + 22, Y + 1 + 4)
    stamp(f, SHOCK, X + 8, Y - 4)
    return f

def jaws():
    f = frame(); X, Y = 4, 13
    stamp(f, BACK, X + 18, Y + 1)
    stamp(f, HEAD_OPEN, X, Y - 3)
    stamp(f, LEG_DOWN, X + 19, Y + 12); stamp(f, LEG_DOWN, X + 28, Y + 12)
    return f

def submerged():
    f = frame(); X, Y = 4, 22
    body(f, X, Y, eye=EYE_LURK, clip=True)
    return f

import math
def ball(k):
    """Roll frame k: the base grid turned k quarter turns (counter-clockwise = rolling left), then lit from the top left."""
    f = frame(24, 24); stamp(f, BALL, 0, 0)
    f = f.rotate(90 * k)
    px = f.load()
    for y in range(24):
        for x in range(24):
            dx, dy = x - 11.5, 11.5 - y
            r = math.hypot(dx, dy); a = math.degrees(math.atan2(dy, dx)) % 360
            if px[x, y] == COL['G'] and 8.4 <= r < 9.6 and 105 <= a <= 165:
                # only where the pixel towards the rim is green too (keeps seams and the eye clean)
                px[x, y] = COL['W']
    return f

POSES = {}
POSES['sleep_1'] = sleep(True, (PUFF_S, -3, 3))
POSES['sleep_2'] = sleep(False, (PUFF_L, -4, 1))
POSES['startled'] = startled()
POSES['walk_1'] = walk(LEG_DOWN, LEG_UP)
POSES['walk_2'] = walk(LEG_UP, LEG_DOWN, TAIL_DOWN)
POSES['jaws_open'] = jaws()
for k in range(4): POSES['spin_%d' % (k + 1)] = ball(k)
POSES['submerged'] = submerged()
def small(t, w=8, h=8):
    f = frame(w, h); stamp(f, t, 0, 0); return f
POSES['z_small'] = small(Z_SMALL)
POSES['z_big'] = small(Z_BIG)

LABELS = {'sleep_1': '1 asleep: breathe in', 'sleep_2': '1 asleep: breathe out', 'startled': '2 startled awake',
          'walk_1': '3 walk a', 'walk_2': '3 walk b', 'jaws_open': '4 jaws open (telegraph)',
          'spin_1': '5 spin 1', 'spin_2': '5 spin 2', 'spin_3': '5 spin 3', 'spin_4': '5 spin 4',
          'submerged': '6 half in mud', 'z_small': 'Z small', 'z_big': 'Z big'}
MUD = (0x50, 0x30, 0x00, 255)

def build_sheet(poses, path, S=4):
    refs = [('ref: MockingByte', 'Enemies1/MockingByte/hover.png', (0, 0, 24, 24)),
            ('ref: CanonHopper', 'Enemies1/CanonHopper/stand.png', None),
            ('ref: Mega Man', 'Megaman/Stand.png', (0, 16, 48, 48))]
    font = ImageFont.load_default()
    items = [(LABELS[n], im) for n, im in poses.items()]
    for n, p, crop in refs:
        im = Image.open(os.path.join(REPO_FRAMES, p)).convert('RGBA')
        if crop: im = im.crop(crop)
        items.append((n, im))
    pad = 10; W = 4 * (48 * S + pad) + pad
    x = y = pad; rowh = 0; placed = []
    for n, im in items:
        w, h = im.width * S, im.height * S
        if x + w + pad > W: x = pad; y += rowh + 22; rowh = 0
        placed.append((n, im, x, y)); x += w + pad; rowh = max(rowh, h)
    y += rowh + 26
    strip_y = y
    H = y + 14 + 32 + 10 + 14 + 64 + 12
    sheet = Image.new('RGBA', (W, H), (88, 96, 120, 255))
    d = ImageDraw.Draw(sheet)
    for n, im, x, y in placed:
        d.rectangle([x - 1, y - 1, x + im.width * S, y + im.height * S], outline=(120, 128, 150, 255))
        sheet.alpha_composite(up(im, S), (x, y))
        d.text((x, y + im.height * S + 4), n, fill=(255, 255, 255, 255), font=font)
    # 1x and 2x strips on the mud color, with Mega Man for size
    mm = Image.open(os.path.join(REPO_FRAMES, 'Megaman/Stand.png')).convert('RGBA').crop((0, 16, 48, 48))
    asleep = poses['sleep_2'].copy(); asleep.alpha_composite(poses['z_small'], (10, 8)); asleep.alpha_composite(poses['z_big'], (18, 0))
    row = [asleep, poses['startled'], poses['walk_1'], poses['jaws_open'], poses['spin_1'], poses['spin_2'], poses['submerged'], mm]
    for s2, yy, lab in ((1, strip_y, '1x (NES pixels)'), (2, strip_y + 14 + 32 + 10, '2x (game scale)')):
        d.text((pad, yy), lab, fill=(255, 255, 255, 255), font=font)
        yy += 14
        d.rectangle([pad, yy, W - pad, yy + 32 * s2 - 1], fill=MUD)
        x = pad + 4
        for im in row:
            sheet.alpha_composite(up(im, s2), (x, yy + (32 - im.height) * s2)); x += (im.width + 4) * s2
    sheet.save(path)

if __name__ == '__main__':
    for sub in ('poses/1x', 'poses/2x'): os.makedirs(os.path.join(OUT, sub), exist_ok=True)
    for n, im in POSES.items():
        im.save(os.path.join(OUT, 'poses/1x', 'gator_%s.png' % n))
        up(im, 2).save(os.path.join(OUT, 'poses/2x', 'gator_%s.png' % n))
    build_sheet(POSES, OUT + '/gator_concept_sheet.png')
    z = Image.new('RGBA', (48 * 8 * 2 + 24 * 8, 32 * 8 * 2), (88, 96, 120, 255))
    for i, n in enumerate(['walk_1', 'jaws_open', 'sleep_2', 'startled']):
        z.alpha_composite(up(POSES[n], 8), ((i % 2) * 384, (i // 2) * 256))
    z.alpha_composite(up(POSES['spin_1'], 8), (768, 0)); z.alpha_composite(up(POSES['spin_2'], 8), (768, 256))
    z.save(OUT + '/study/zoom.png')
