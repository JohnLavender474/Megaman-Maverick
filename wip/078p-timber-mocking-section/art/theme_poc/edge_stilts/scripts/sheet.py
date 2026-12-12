"""Style tile sheet: the new pieces alone, at 4x, on the stage's black backdrop, with a 16 px (1 tile) grid tick."""
import os
from PIL import Image, ImageDraw
from kit import *
from screens import raft, gator_painted, KNEE

def trunk_patch(w, h, seed=2):
    im = new(w, h); trunk(im, w // 2, 0, h - 1, w, seed=seed); return im

def on_trunk(piece, w=32, h=None, dx=None, dy=4):
    h = h or piece.height + 8
    im = trunk_patch(w, h)
    put(im, piece, (w - piece.width) // 2 if dx is None else dx, dy)
    return im

def limb_demo():
    im = new(48, 44)
    limb(im, 4, 47, 8, th=14, seed=4); put(im, limb_end(14), 0, 8)
    put(im, cable_tray(44, end_r=False), 4, 1)
    put(im, art(['kkkkkk'] + ['kcyymk'] * 12 + ['kkkkkk']), 21, 8)
    put(im, bracket_top(), 16, 21)
    put(im, draft('vine_r4/1x/m1/idle.png', (0, 0, 16, 16)), 16, 37)
    return im.crop((0, 0, 48, 44))

def pulley_demo():
    im = new(32, 40)
    limb(im, 0, 31, 0, th=10, seed=4)
    put(im, pulley_top(), 8, 9)
    put(im, draft('vine_r4/1x/m1/idle.png', (0, 0, 16, 16)), 8, 25)
    return im.crop((0, 0, 32, 40))

def stilts_demo():
    im = new(64, 44)
    for sx in (10, 46): put(im, post(36, cap=False), sx, 7)
    put(im, brace(28, 14), 17, 12)
    put(im, deck(64), 0, 0)
    for sx in (10, 46): put(im, lashing(8), sx - 1, 9)
    return im

def tap_demo():
    im = new(40, 44); trunk(im, 12, 0, 43, 24, seed=2)
    put(im, sap_tap(), 15, 6); put(im, brass_tag('07'), 5, 4)
    return im

def trellis_demo():
    im = new(32, 64); trunk(im, 16, 0, 63, 30, seed=9)
    put(im, trellis_run(64, seed=3), 9, 0)
    return im

def birdhouse_demo():
    im = new(40, 72)
    put(im, post(36), 17, 35); put(im, brace(8, 8), 22, 35); put(im, flip(brace(8, 8)), 9, 35)
    put(im, birdhouse(), 0, 0)
    put(im, game('Enemies1/MockingByte/sleep.png'), 8, 31 - 24)
    put(im, brass_tag('03'), 15, 50)
    return im

ITEMS = [
    ('vine top: carved yoke + turned bobbin\n(on limb, brass band, cable tray)', limb_demo()),
    ('vine top B: pulley block', pulley_demo()),
    ('vine top tiles (16x16)', (lambda: (lambda im: (put(im, bracket_top(), 0, 0), put(im, pulley_top(), 20, 0), im)[2])(new(36, 16)))()),
    ('bark door, closed', on_trunk(bark_door(False), 32, 32)),
    ('bark door, half open:\npanel, gauge, one light', on_trunk(bark_door(True), 36, 32, dx=2)),
    ('sap tap: collar, brass spout, copper\ntube, bucket on a shelf; brass tag', tap_demo()),
    ('brass tags', (lambda: (lambda im: (put(im, brass_tag('07'), 0, 0), put(im, brass_tag('12'), 13, 0), put(im, brass_tag('03'), 26, 0), im)[3])(new(37, 10)))()),
    ('birdhouse nest box on a post\n(MockingByte sprite inside)', birdhouse_demo()),
    ('birdhouse, empty', birdhouse()),
    ('cable trellis on a trunk:\nbatten, clips, creeper', trellis_demo()),
    ('trellis / tray segments, clip', (lambda: (lambda im: (put(im, trellis_run(32, finial=True), 0, 0), put(im, cable_tray(32), 18, 4), put(im, trellis_bracket(), 18, 18), im)[3])(new(52, 32)))()),
    ('plank walkway on stilts:\ndeck, lashing, brace', stilts_demo()),
    ('deck tile, stilt, end post, lashing', (lambda: (lambda im: (put(im, deck(16), 0, 8), put(im, post(24, cap=False), 20, 0), put(im, bridge_post(15), 30, 0), put(im, lashing(8), 42, 4), put(im, post(20), 54, 0), im)[5])(new(62, 24)))()),
    ('trail marker sign', sign()),
    ('stump with a sapling', stump()),
    ('lantern on its arm', (lambda: (lambda im: (put(im, post(30), 0, 0), put(im, art(['kkkkkkkkkkkk', 'kcllllllllmk', 'kkkkkkkkkkkk']), 4, 2), put(im, lantern(), 8, 5), im)[3])(new(18, 30)))()),
    ('log raft (bayou_r1 log + lashings),\ncypress knee, limb cut', (lambda: (lambda im: (put(im, raft(), 0, 6), put(im, KNEE, 52, 8), put(im, limb_end(14), 60, 0), im)[3])(new(66, 14)))()),
    ('plank stack', plank_stack()),
    ('gator, painted work machine\n(gator_r5 sleep, recolor)', gator_painted(0)),
]

def build():
    S = 4; pad = 10; colw = 256
    cols = 4
    rows = [ITEMS[i:i + cols] for i in range(0, len(ITEMS), cols)]
    heights = [max(it[1].height for it in r) * S + 44 for r in rows]
    Wd = cols * colw + pad * 2; Hd = sum(heights) + pad * 2 + 30
    sheet = Image.new('RGBA', (Wd, Hd), (0, 0, 0, 255))
    d = ImageDraw.Draw(sheet)
    d.text((pad, 8), "Timber Woman theme, proof of concept: style tiles (edge + stilts), 4x. 1 art px = 1 NES px = 2 game px.", fill=(252, 224, 168))
    y = pad + 26
    for r, hh in zip(rows, heights):
        for i, (lab, im) in enumerate(r):
            x = pad + i * colw
            big = im.resize((im.width * S, im.height * S), Image.NEAREST)
            sheet.alpha_composite(big, (x, y))
            d.text((x, y + hh - 40), lab, fill=(188, 188, 188))
        y += hh
    sheet.save(os.path.join(OUT, 'style_tiles_4x.png'))
    # also the raw 1x pieces for later tiling
    os.makedirs(os.path.join(OUT, 'pieces_1x'), exist_ok=True)
    raw = {'vine_top_bracket': bracket_top(), 'vine_top_pulley': pulley_top(), 'bark_door_closed': bark_door(False),
           'bark_door_open': bark_door(True), 'sap_tap': sap_tap(), 'brass_tag_07': brass_tag('07'),
           'birdhouse': birdhouse(), 'trellis_clip': trellis_bracket(), 'trellis_run_32': trellis_run(32, finial=False),
           'cable_tray_32': cable_tray(32, False, False), 'deck_16': deck(16), 'deck_64': deck(64), 'stilt_32': post(32, cap=False),
           'post_capped_32': post(32), 'lashing': lashing(8), 'brace': brace(28, 14), 'end_post': bridge_post(15),
           'sign': sign(), 'stump_sapling': stump(), 'lantern': lantern(), 'limb_cut': limb_end(14), 'raft': raft(),
           'gator_painted_sleep': gator_painted(0), 'plank_stack': plank_stack()}
    for k, v in raw.items(): v.save(os.path.join(OUT, 'pieces_1x', k + '.png'))

if __name__ == '__main__':
    build()
