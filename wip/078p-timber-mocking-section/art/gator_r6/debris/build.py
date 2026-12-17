"""Gator junk pieces: frames, scale sheet, death GIFs. Rebuild: python3 build.py. 1 art px = 1 NES px = 2 game px."""
import os, random, sys
from PIL import Image, ImageDraw, ImageFont
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'scripts')); sys.dont_write_bytecode = True
from lib import COL, NES, REPO_FRAMES, cells, grid, stamp, up

PLATE = """
....KK.........
...KWSK........
...KWSKKKKK....
..KKSNKLLLLKK..
.KLLKKLLLLLGGK.
KLLLLLLLLLGGGK.
KLLLLLLGGGGGGDK
KLLGGGGGGGGGDK.
KGGGGKKGGGGDDDK
.KGGK..KGGDDKK.
.KDK...KDDDK...
..K.....KDK....
.........K.....
"""
SNOUT = """
..KK..........
.KLLK......K..
KLLLLKKKKKKLGK
KLLLLLLLLLLGK.
KGGGGGGGGGGK..
KGGGGGGGGGGGK.
KDDDDDDDDDDDDK
KWWKWWKWWKRRK.
KWWKKWKWWKRRRK
.KK..K.KWKKK..
........K.....
"""
LENS = """
...KKKK...
..KWWSSK..
.KWKKKKSK.
KWKRRRRKSK
KWKRWWRKSK
KSKRWKRKNK
KSKRRRRKNK
.KSKKKKNK.
..KSNNNK..
...KKKK...
"""

def ascii_piece(t):
    g = grid(t); return stamp(Image.new('RGBA', (len(g[0]), len(g)), (0, 0, 0, 0)), t, 0, 0, clip=False)

def stack():
    """The snore stack at 45 degrees: cap top left, torn end bottom right. Edges step 1 px per row."""
    im = Image.new('RGBA', (24, 24), (0, 0, 0, 0)); fill = {}
    for y in range(2, 22):
        for x in range(2, 22):
            u, v = x + y - 16, x - y
            if -3 <= u <= 0 and abs(v) <= 6: fill[x, y] = 'W' if u <= -2 or v > 4 else 'S'
            elif 2 <= u <= (12 if v in (-2, -1, 2) else 9) and abs(v) <= 2: fill[x, y] = 'W' if v > 0 else 'S' if v > -2 else 'N'
    for (x, y) in list(fill):
        for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)): fill.setdefault(q, 'K')
    for q, c in fill.items(): im.putpixel(q, COL[c])
    return im.crop(im.getbbox())

PIECES = [ascii_piece(PLATE), ascii_piece(SNOUT), stack(), ascii_piece(LENS)]
FONT = ImageFont.load_default()

def ref(p): return Image.open(os.path.join(REPO_FRAMES, p)).convert('RGBA')

def sheet():
    S, bg = 6, (80, 90, 130, 255)
    rows = [('Gator (new)', PIECES),
            ('Junkroid', [ref(f'Enemies2/Junkroid/debris{i}.png') for i in (1, 2, 3, 4)]),
            ('MetaWheelF', [ref(f'Enemies2/MetaWheelF/debris{i}.png') for i in (1, 2, 3)]),
            ('Gator frames', [ref('Enemies1/Gator/crawl.png').crop((0, 0, 48, 32)), ref('Enemies1/Gator/spin.png').crop((0, 0, 48, 32))])]
    sh = Image.new('RGBA', (720, 660), bg); d = ImageDraw.Draw(sh); y = 8
    for name, ims in rows:
        d.text((8, y), name, fill='white', font=FONT); x, h = 100, max(i.height for i in ims) * S
        for i in ims:
            sh.alpha_composite(up(i, S), (x, y)); d.text((x, y + i.height * S + 2), f'{i.width}x{i.height}', fill='white', font=FONT)
            x += max(i.width * S, 40) + 24
        y += h + 24
    sh.save(os.path.join(HERE, 'debris_sheet.png'))

# FallingPiece.SPEEDS_X / SPEEDS_Y and FallingPieceDef.DEBRIS, in tiles
SX = (-5.6, -3.75, 2.8, 4.7, -6.6, -4.7, 3.75, 5.6); SY = (6.6, 8.4, 11.25, 5.6, 7.5, 9.4, 10.3, 4.7)
GRAV, CLAMP, JITTER, BLINK, LIFE = -35, 12, 0.2, 0.033, 2
PPM, W, H, GROUND, DT = 32, 12, 10, 3, 1 / 150  # the world step at 60 fps

# throws in which the pieces do not share a path (the game can throw two pieces alike)
SEEDS = (33, 41, 32)

def simulate(seed):
    r = random.Random(seed); out = []
    for _ in PIECES:
        x, y = 6 + r.uniform(-JITTER, JITTER), GROUND + 0.5 + r.uniform(-JITTER, JITTER); vx, vy = r.choice(SX), r.choice(SY); path = []
        for _ in range(int(LIFE / DT)):
            path.append((x, y)); vy = max(-CLAMP, vy + GRAV * DT); x += vx * DT; y += vy * DT
        out.append(path)
    return out

def death(path, seeds, blink, ms):
    """ms = 20: real time, one sample each 0.02 s. Else: slow, one sample each 1/30 s."""
    expl = ref('Explosions1/Explosion.png'); gator = up(ref('Enemies1/Gator/crawl.png').crop((0, 0, 48, 32)), 2); frames = []
    step = 0.02 if ms == 20 else 1 / 30
    def scene():
        im = Image.new('RGBA', (W * PPM, H * PPM), (60, 72, 112, 255)); d = ImageDraw.Draw(im)
        d.rectangle([0, (H - GROUND) * PPM, W * PPM, H * PPM], fill=(80, 48, 0, 255)); return im
    for seed in seeds:
        sim = simulate(seed)
        for _ in range(int(0.4 / step)):
            im = scene(); im.alpha_composite(gator, (6 * PPM - 48, (H - GROUND) * PPM - 64)); frames.append(im)
        for k in range(int(1.2 / step)):
            t = k * step; tick = min(int(round(t / DT)), len(sim[0]) - 1); im = scene()
            if not blink or int(t / BLINK) % 2 == 0:
                for p, pth in zip(PIECES, sim):
                    x, y = pth[tick]; px, py = round(x * PPM - p.width), round((H - y) * PPM - p.height)
                    if -60 < py < H * PPM and -60 < px < W * PPM: im.paste(up(p, 2), (px, py), up(p, 2))
            if t < 0.275:
                f = min(int(t / 0.025), 10); e = expl.crop((f * 64, 0, f * 64 + 64, 64)).resize((80, 80), Image.NEAREST)
                im.alpha_composite(e, (6 * PPM - 40, int((H - GROUND - 0.5) * PPM) - 40))
            frames.append(im)
    big = [up(f, 2).convert('RGB').quantize(64, dither=0) for f in frames]
    big[0].save(os.path.join(HERE, path), save_all=True, append_images=big[1:], duration=ms, loop=0, disposal=1)
    return frames

if __name__ == '__main__':
    for i, p in enumerate(PIECES, 1):
        p.save(os.path.join(HERE, f'debris{i}.png'))
        cols = {c[:3] for _, c in p.getcolors() if c[3]}
        assert cols <= NES and cols <= {c[:3] for c in COL.values()} and all(c[3] in (0, 255) for _, c in p.getcolors())
        assert p.getbbox() == (0, 0) + p.size
        print(f'debris{i}', p.size, 'colors', len(cols), 'worst cell', max(len(c) for *_, c in cells(p)))
    sheet()
    death('death_real_time.gif', SEEDS, True, 20)
    fr = death('death_slow_no_blink.gif', SEEDS[:2], False, 100)
    film = Image.new('RGB', (W * PPM * 3, H * PPM * 2))
    for i, k in enumerate((11, 14, 17, 21, 26, 32)): film.paste(fr[k].convert('RGB'), (i % 3 * W * PPM, i // 3 * H * PPM))
    film.save(os.path.join(HERE, 'study', 'death_film.png'))
