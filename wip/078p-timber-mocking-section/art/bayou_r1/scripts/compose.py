"""Builds the contact sheet, the scene mockup and the silhouette demo from the 1x assets (all in NES px, then 4x)."""
import os, sys
from PIL import Image, ImageDraw
from px import *
REPO = os.path.abspath(os.path.join(OUT, '..', '..', '..', '..'))
FR = os.path.join(REPO, 'assets/sprites/frames')
def game(rel, box=None):
    im = Image.open(os.path.join(FR, rel)).convert('RGBA')
    return im.crop(box) if box else im
MM = lambda n='stand': game('Megaman_v3/%s.png' % n, (0, 0, 48, 48))

class Scene:
    """Layer order of the spec: sprites (<20), mud fill (20), silhouettes (21), pads/splash/ripple (22)."""
    def __init__(self, back):
        self.im = back.convert('RGBA'); self.low = []; self.high = []; self.muds = []
    def mud(self, cx, cy, w, h, frame=0, edges=True):  # in tiles
        self.muds.append((cx, cy, w, h, frame, edges))
    def sprite(self, im, x, bottom, inside=False, layer='low'):  # x = left, bottom = y of the frame bottom
        (self.low if layer == 'low' else self.high).append((im, x, bottom - im.height, inside))
    def render(self):
        im = self.im
        for s, x, y, _ in self.low: im.alpha_composite(s, (x, y))
        for cx, cy, w, h, fr, edges in self.muds:
            for j in range(h):
                for i in range(w):
                    side = '_left' if (edges and i == 0) else '_right' if (edges and i == w - 1) else ''
                    if j == 0: t = frames_of(load('Environs1/Mud/surface' + side), 4)[fr]
                    else: t = load('Environs1/Mud/under' + ('_deep' if (j == h - 1 and h > 2) else '') + side)
                    im.alpha_composite(t, ((cx + i) * 16, (cy + j) * 16))
            clip = cy * 16 + 2
            x0, x1, y1 = cx * 16, (cx + w) * 16, (cy + h) * 16
            for s, x, y, inside in self.low:
                if not inside: continue
                for yy in range(max(clip - y, 0), s.height):
                    for xx in range(s.width):
                        if s.getpixel((xx, yy))[3] and x0 <= x + xx < x1 and y + yy < y1:
                            im.putpixel((x + xx, y + yy), (0, 0, 0, 255))
        for s, x, y, _ in self.high: im.alpha_composite(s, (x, y))
        return im

def label(d, xy, s): d.text(xy, s, fill=(255, 255, 255))

def scene(variant=0):
    """variant 0: rest log, Mega Man waist-deep on a sunk log, pad at rest, hopper skating.
    variant 1: Mega Man landing on a log (bob dip) with a splash nearby, pad springing, hopper standing on the mud."""
    back = Image.open(os.path.join(OUT, 'study/backdrop.png')).convert('RGBA').resize((256, 224), Image.NEAREST)
    sc = Scene(back); top = 160; frame = 0 if variant == 0 else 2
    sc.mud(2, 10, 12, 3, frame)
    lg = load('Specials1/SinkingLog/log'); wet = load('Specials1/SinkingLog/log_wet')
    rp = frames_of(load('Specials1/SinkingLog/ripple'), 2)
    sp = frames_of(load('Environs1/MudSplash'), 5)
    bn = frames_of(load('Specials1/LilyPad/bounce'), 5)
    if variant == 0:
        sc.sprite(lg, 38, top - 4 + 8, True); sc.sprite(rp[0], 38, top + 2, layer='high')      # log at rest
        sc.sprite(wet, 92, top + 12 + 8, True)                                                # sunk log under Mega Man
        sc.sprite(MM(), 92, top + 12, True)
        sc.sprite(frames_of(load('Specials1/LilyPad/still'), 2)[0], 146, top + 2, layer='high')
        sc.sprite(flip(frames_of(load('Enemies1/CanonHopper/skate'), 2)[0]), 186, top)
        sc.sprite(flip(frames_of(load('Enemies1/CanonHopper/skate_wake'), 2)[0]), 186 + 33, top + 2, layer='high')
    else:
        sc.sprite(lg, 38, top - 4 + 2 + 8, True); sc.sprite(rp[1], 38, top + 2, layer='high')  # bob: 2 px down
        sc.sprite(MM(), 38, top - 4 + 2, True)
        sc.sprite(wet, 92, top + 4 + 8, True)                                                 # a log rising back
        sc.sprite(rp[0], 92, top + 2, layer='high')
        sc.sprite(sp[2], 100, top, layer='high')
        sc.sprite(bn[3], 146, top + 2, layer='high')
        sc.sprite(MM('jump'), 146 - 8, top - 22)
        sc.sprite(flip(frames_of(load('Enemies1/CanonHopper/mud_stand'), 2)[0]), 190, top)
        sc.sprite(flip(frames_of(load('Enemies1/CanonHopper/mud_stand_rings'), 2)[0]), 190, top + 2, layer='high')
    return sc.render()

def demo():
    """Silhouette demo: wading (1 tile deep), on a sunk log (waist-deep), swimming (head out)."""
    W, H = 3 * 64, 80
    back = Image.new('RGBA', (W, H), (0, 0, 0, 255)); sc = Scene(back); top = 32
    sc.mud(0, 2, 12, 3, 0, edges=False)
    sc.sprite(MM('run'), 8, top + 12, True)
    sc.sprite(load('Specials1/SinkingLog/log_wet'), 64 + 8, top + 12 + 8, True)
    sc.sprite(MM('stand_shoot'), 64 + 8, top + 12, True)
    sc.sprite(MM('swim'), 128 + 8, top + 19, True)
    return sc.render()

def sheet():
    S = 4
    W, H = 1180, 1200
    im = Image.new('RGBA', (W, H), (40, 40, 52, 255)); d = ImageDraw.Draw(im)
    def put(a, x, y, s=S, bg=None):
        a = a.convert('RGBA')
        if bg is not None:
            b = Image.new('RGBA', a.size, bg); b.alpha_composite(a); a = b
        im.alpha_composite(up(a, s), (x, y)); return x + a.width * s + 12
    y = 8
    label(d, (8, y), 'MUD surface 4 x 0.2 s (each frame tiled x3 over under + under_deep, black backdrop) | bank edges: left, right'); y += 14
    surf = frames_of(load('Environs1/Mud/surface'), 4); under = load('Environs1/Mud/under')
    x = 8
    for f in range(4):
        t = Image.new('RGBA', (48, 52), (0, 0, 0, 255))
        for i in range(3):
            t.alpha_composite(surf[f], (i * 16, 4)); t.alpha_composite(under, (i * 16, 20)); t.alpha_composite(load('Environs1/Mud/under_deep'), (i * 16, 36))
        x = put(t, x, y)
    for side in ('_left', '_right'):
        t = Image.new('RGBA', (32, 36), (0, 0, 0, 255))
        sl = frames_of(load('Environs1/Mud/surface' + side), 4)[0]; ul = load('Environs1/Mud/under' + side)
        a, b = (sl, surf[0]) if side == '_left' else (surf[0], sl)
        c, e = (ul, under) if side == '_left' else (under, ul)
        t.alpha_composite(a, (0, 4)); t.alpha_composite(b, (16, 4)); t.alpha_composite(c, (0, 20)); t.alpha_composite(e, (16, 20))
        x = put(t, x, y)
    y += 52 * S + 10
    label(d, (8, y), 'MudSplash 5 x 0.075 s once (32x32, bottom = surface)  |  water Splash_v2 for comparison'); y += 14
    x = put(load('Environs1/MudSplash'), 8, y, bg=(0, 0, 0, 255))
    put(game('Environs1/Water/Splash_v2.png'), x, y, 2, bg=(0, 0, 0, 255))
    y += 32 * S + 10
    label(d, (8, y), 'SinkingLog log 48x8 | log_wet (optional, while sinking/sunk) | ripple 2 x 0.25 s (48x4)'); y += 14
    x = put(load('Specials1/SinkingLog/log'), 8, y); x = put(load('Specials1/SinkingLog/log_wet'), x, y)
    rp = frames_of(load('Specials1/SinkingLog/ripple'), 2)
    put(rp[0], 8, y + 8 * S + 8); put(rp[1], 8 + 48 * S + 12, y + 8 * S + 8)
    y += 8 * S + 8 + 4 * S + 10
    label(d, (8, y), 'LilyPad still 2 x 0.5 s'); label(d, (8 + 64 * S + 24, y), 'bounce 5 x 0.05 s once: deep squash, squash, flat, spring, settle'); y += 14
    put(load('Specials1/LilyPad/still'), 8, y); 
    y2 = y + 16 * S + 8
    put(load('Specials1/LilyPad/bounce'), 8, y2)
    y = y2 + 16 * S + 10
    label(d, (8, y), 'CanonHopper: existing stand, hop | NEW mud_stand 2 x 0.2 s (+ mud_stand_rings effect below) | NEW skate 2 x 0.1 s | skate_wake effect'); y += 14
    x = put(game('Enemies1/CanonHopper/stand.png'), 8, y); x = put(game('Enemies1/CanonHopper/hop.png'), x, y)
    put(load('Enemies1/CanonHopper/mud_stand_rings'), x, y + 32 * S); x = put(load('Enemies1/CanonHopper/mud_stand'), x, y); x = put(load('Enemies1/CanonHopper/skate'), x, y); put(load('Enemies1/CanonHopper/skate_wake'), x, y + 96)
    y += 32 * S + 10
    label(d, (8, y), 'Mega Man stand, swim (scale)'); x = put(MM(), 8, y + 14); x = put(MM('swim'), x, y + 14)
    label(d, (x, y), 'silhouette demo: wade | on sunk log | swim'); x = put(demo(), x, y + 14, 4)
    return im.crop((0, 0, W, y + 80 * 4 + 24))

if __name__ == '__main__':
    tag = sys.argv[1] if len(sys.argv) > 1 else ''
    sheet().save(os.path.join(OUT, 'bayou_terrain_sheet%s.png' % tag))
    up(scene(0), 4).save(os.path.join(OUT, 'bayou_scene%s.png' % tag))
    up(scene(1), 4).save(os.path.join(OUT, 'bayou_scene_b%s.png' % tag))
    up(demo(), 4).save(os.path.join(OUT, 'silhouette_demo%s.png' % tag))
    print('composed')
