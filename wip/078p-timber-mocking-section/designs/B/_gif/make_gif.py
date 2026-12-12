import os, math
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__))
FR = os.path.abspath(os.path.join(HERE, '../../../../../assets/sprites/frames'))
def vstrip(rel, n=None):
    im = Image.open(os.path.join(FR, rel)).convert('RGBA'); s = im.width
    return [im.crop((0, i*s, s, i*s+s)) for i in range(im.height // s)]
def hstrip(rel):
    im = Image.open(os.path.join(FR, rel)).convert('RGBA'); s = im.height
    return [im.crop((i*s, 0, i*s+s, s)) for i in range(im.width // s)]
def grid(rel, s=24):
    im = Image.open(os.path.join(FR, rel)).convert('RGBA')
    return [im.crop((c*s, r*s, c*s+s, r*s+s)) for r in range(im.height//s) for c in range(im.width//s)]
up = lambda im, k: im.resize((im.width*k//im.height*im.height//im.height if False else int(im.width*k/im.height), k), Image.NEAREST)
def sc(im, size): return im.resize((size, size), Image.NEAREST)
B = 'Enemies1/MockingByte/'
byte = {k: [sc(f, 48) for f in vstrip(B + k + '.png')] for k in ('sleep','leave_nest','rise','hover','dive1','dive2')}
byte['awaken'] = [sc(f, 48) for f in grid(B + 'awaken.png')]
nest = sc(vstrip('Decorations1/MockingByteNest.png')[0], 48)
egg = sc(vstrip('Projectiles1/MockingByteEgg/whole.png')[0], 48)
pieces = [sc(Image.open(os.path.join(FR, f'Projectiles1/MockingByteEgg/pieces/{i}.png')).convert('RGBA'), 48) for i in range(1, 6)]
bit = [sc(f, 48) for f in vstrip('Enemies1/MockingBit/spin.png')]
stand = [sc(f, 72) for f in hstrip('Megaman/Stand.png')]
jump = sc(hstrip('Megaman/Jump.png')[0], 72)

base = Image.open(os.path.join(HERE, 'flume_base.png')).convert('RGBA')
X0 = 128  # crop: world tiles 4..20 (one 16x14 screen)
N = 30
NEST = (432, 128)   # nest bottom center (tile 13, row 3)
def blit(img, spr, cx, cy, flip=False):
    if flip: spr = spr.transpose(Image.FLIP_LEFT_RIGHT)
    img.alpha_composite(spr, (int(cx - spr.width/2) - X0, int(cy - spr.height/2)))
def logx(f): return 192 + 8*f
def mm_center(f):
    x = logx(f) + 32
    y = 258
    if 22 <= f <= 29:
        t = (f - 22) / 7; y -= 4*100*t*(1-t)
    return x, y
frames = []
byte_pos = None
dive_dir = None
bit_pos = None; bit_dir = None
for f in range(N):
    img = base.crop((X0, 0, X0 + 512, 448)).copy(); img = img  # crop view
    img2 = Image.new('RGBA', img.size); img2.alpha_composite(img)
    img = img2
    d = ImageDraw.Draw(img)
    # nest
    pass
    # log (FlumeLog) with bob and wake
    lx = logx(f) - X0; ly = 294 + (2 if f % 4 < 2 else 0)
    d.rounded_rectangle((lx, ly, lx + 63, ly + 22), 8, fill=(172, 124, 0), outline=(80, 48, 0), width=2)
    d.line((lx + 6, ly + 8, lx + 50, ly + 8), fill=(80, 48, 0), width=2)
    d.ellipse((lx + 48, ly + 2, lx + 62, ly + 20), fill=(252, 224, 168), outline=(80, 48, 0), width=2)
    for k in range(3):
        wx = lx - 10 - k*10 - (f % 2)*4
        d.line((wx, 290 + k*2, wx + 6, 290 + k*2), fill=(252, 252, 252), width=2)
    # egg: spawned f10 at byte center - 16, falls (gravity -22.5 t/s^2), floats on the mud channel (tweak), hatches f22
    if 10 <= f < 22:
        t = (f - 10) * 0.11
        ey = 56 + 0.5 * 720 * t * t
        if ey >= 282: ey = 282 + (2 if f % 2 else -2)
        blit(img, egg, 432, ey)
    if 22 <= f <= 26:
        for i, p in enumerate(pieces):
            t = (f - 22) * 0.11
            px = 432 + [-2, -1, 0, 1, 2][i] * 32 * t
            py = 282 - [0.5, 1, 2, 1, 0.5][i] * 32 * t + 0.5 * 720 * t * t
            blit(img, p, px, py)
    # MockingBit: spawned f22 at the egg, straight at Mega Man's center at 8 tiles/s
    if f >= 22:
        if bit_pos is None:
            bit_pos = [432, 282]; mx, my = mm_center(22)
            v = (mx - 432, my - 282); n = math.hypot(*v); bit_dir = (v[0]/n*28, v[1]/n*28)
        else:
            bit_pos[0] += bit_dir[0]; bit_pos[1] += bit_dir[1]
        blit(img, bit[f % 2], bit_pos[0], bit_pos[1], flip=bit_dir[0] > 0)
    # MockingByte (nest hovers=1)
    mx, my = mm_center(f)
    if f <= 1: blit(img, byte['sleep'][0], NEST[0], NEST[1] - 28)
    elif f <= 4: blit(img, byte['awaken'][min(f - 2, 3)], NEST[0], NEST[1] - 28)
    elif f == 5: blit(img, byte['leave_nest'][0], NEST[0], NEST[1] - 34)
    elif f <= 9:
        t = (f - 5) / 4; byte_pos = (432, 94 - 56 * (1 - (1 - t) ** 2))
        blit(img, byte['rise'][f % 2], *byte_pos)
    elif f <= 13: byte_pos = (432, 38); blit(img, byte['hover'][f % 2], *byte_pos)
    elif f <= 18:
        t = (f - 13) / 5; s = t * t * (3 - 2 * t)
        byte_pos = (432 + (318 - 432) * s, 38 + (262 - 38) * s)
        blit(img, byte['hover'][f % 2], *byte_pos, flip=mx > byte_pos[0])
    elif f <= 22:
        byte_pos = (318, 262); blit(img, byte['dive1'][0], *byte_pos, flip=True)
    else:
        if dive_dir is None:
            tx, ty = mm_center(22); v = (tx - 318, ty - 262); n = math.hypot(*v); dive_dir = (v[0]/n*42, v[1]/n*42)
        byte_pos = (byte_pos[0] + dive_dir[0], byte_pos[1] + dive_dir[1])
        ang = math.degrees(math.atan2(-dive_dir[1], dive_dir[0]))
        spr = byte['dive2'][0].rotate(ang + 90, expand=True, resample=Image.NEAREST)
        blit(img, spr, *byte_pos)
    # Mega Man on the log
    spr = jump if 22 <= f < 29 else stand[(f // 6) % 2]
    img.alpha_composite(spr, (int(mx - 36) - X0, int(my + 36 + 6 - 72)))
    # caption
    cap = ('A snag nest wakes: Mega Man is within 8 tiles' if f < 10 else
           'Egg floats on the flume channel (new: float_time)' if f < 22 else
           'Hatch + dive (hovers=1): one hop clears both')
    d.rectangle((0, 424, 511, 447), fill=(0, 0, 0))
    d.text((8, 430), 'GATOR HOLLOW - The Flume   ' + cap, fill=(252, 252, 252))
    frames.append(img.convert('RGB').convert('P', palette=Image.ADAPTIVE, colors=128))
out = os.path.join(HERE, '..', 'signature.gif')
frames[0].save(out, save_all=True, append_images=frames[1:], duration=110, loop=0)
for k in (3, 12, 20, 24):
    frames[k].convert('RGB').save(os.path.join(HERE, f'check_{k}.png'))
print('ok', len(frames))
