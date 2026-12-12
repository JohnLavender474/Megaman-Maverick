"""Paints the two proof-of-concept screens: 1 'bayou edge', 2 'the mud and the stilts'.
python3 screens.py [tag]  -> edge.png, stilts.png (2x) + *_4x.png; with a tag also passes/<tag>_*.png."""
import sys, os
from kit import *


def on_ground(spr, x, ground_y):
    """Top-left y so that the lowest opaque row of the sprite stands on ground_y (the outline row of the floor)."""
    return ground_y - spr.getbbox()[3]


def gator_painted(frame=0):
    """gator_r5 'sleep', leaned toward a painted work machine: the two back shells become red painted panels,
    the snore stack and its cap brass, a brass gauge on the flank; hull greens move to the THEME foliage ramp."""
    g = draft('gator_r5/strips/1x/sleep.png', (0, frame * 32, 48, frame * 32 + 32))
    hexof = lambda p: '%02X%02X%02X' % p[:3]
    for y in range(32):
        for x in range(48):
            p = g.getpixel((x, y))
            if not p[3]: continue
            h = hexof(p)
            shell = 22 <= x <= 37 and 22 <= y <= 26
            stack = 27 <= x <= 33 and y <= 21
            if stack:
                c = {'FCFCFC': 'c', 'BCBCBC': 'y', '7C7C7C': 'm'}.get(h)
            elif shell:
                c = {'B8F8B8': 'r', '00A800': 'r' if y <= 24 else 'R', '006800': 'R'}.get(h)
            else:
                c = {'B8F8B8': 'v', '006800': 'G'}.get(h)
            if c: g.putpixel((x, y), RGB[c])
    # one white stencil stripe on each red panel, and the brass gauge on the flank
    for x in (25, 34): px(g, x, 24, 'y')
    return g


KNEE = art(['.kk.', 'klmk', 'klmk', 'klmdk', 'klmdk'])       # cypress knees
KNEE_S = art(['.kk.', 'klmk', 'klmdk'])


def raft():
    """The sinking log of bayou_r1 with two rope lashings: a raft a carpenter tied."""
    lg = draft('bayou_r1/1x/Specials1/SinkingLog/log.png')
    for x0 in (11, 35):
        for y in range(lg.height):
            if lg.getpixel((x0, y))[3]:
                for i, ch in enumerate('kcmk' if y % 2 else 'kmck'):
                    if 0 < y < lg.height - 1 or ch == 'k': px(lg, x0 + i, y, ch)
    return lg


# =============================================================== screen 1: the bayou edge
def edge():
    im = new(W, H, 'k')
    GY = 160                                                    # top of the banks
    far_forest(im, seed=4)
    fog(im, GY + 16, 46, seed=2)
    # mid tree standing in the mud behind the bridge
    trunk(im, 158, 20, 190, 16, seed=7, flare=5, flare_h=34)
    limb(im, 164, 190, 84, th=7, seed=6, taper=3)                # a natural limb on the mid tree
    put(im, SCALLOP_B, 182, 78); put(im, SCALLOP, 172, 74)
    moss_strand(im, 178, 90, 12); moss_strand(im, 187, 86, 7)
    # the big tended tree
    trunk(im, 84, 20, GY + 3, 30, seed=2, flare=7, flare_h=30)
    canopy_back(im, -6, 262, 30, seed=3)
    shade_under(im, 60, 110, 20, 46); shade_under(im, 146, 170, 20, 44)
    canopy(im, -8, 262, -3, 5, seed=5)
    for (x, ln) in ((14, 16), (40, 9), (57, 20), (112, 24), (126, 12), (140, 17), (182, 22), (204, 10), (236, 18), (250, 8)):
        moss_strand(im, x, 32 + (x % 5), ln)
    # banks and mud
    ground(im, 0, 111, GY, H - 1, seed=3, right_edge=True)
    ground(im, 192, 255, GY, H - 1, seed=6, left_edge=True)
    box = mud(im, 7, 11, 11, 3, frame=0)
    put(im, FERN, 56, GY - 11); put(im, flip(FERN), 100, GY - 9)
    # the tended tree's fittings
    put(im, brass_tag('07'), 76, 70)
    put(im, sap_tap(), 90, 82)
    # trail marker
    put(im, sign(), 32, GY - 39)
    put(im, GRASS, 26, GY - 3); put(im, GRASS, 46, GY - 3)
    # the first plank bridge
    for sx in (132, 164):
        put(im, post(26, cap=False), sx, GY + 6)
    put(im, deck(100), 102, GY)
    for bx in (102, 194):
        put(im, bridge_post(15), bx, GY - 14)
    for sx in (132, 164):
        put(im, lashing(8), sx - 1, GY + 8)
    m2 = new(W, H); mud(m2, 7, 11, 11, 3, frame=0)
    put(im, m2.crop((112, 178, 192, 224)), 112, 178)             # the stilts stand in the mud
    put(im, lily(0), 136, box[2] + 2 - 16)
    put(im, KNEE, 170, box[2] - 5); put(im, KNEE_S, 124, box[2] - 3)
    put(im, REEDS, 113, box[2] - 8); put(im, flip(REEDS), 180, box[2] - 8)
    # right bank: birdhouse on a post with the nest inside, a stump with a sapling
    put(im, post(36), 213, GY - 35)
    put(im, brace(8, 8), 218, GY - 35); put(im, flip(brace(8, 8)), 205, GY - 35)
    put(im, birdhouse(), 196, GY - 35 - 35)
    put(im, game('Enemies1/MockingByte/sleep.png'), 204, GY - 35 - 35 + 31 - 24)
    put(im, brass_tag('03'), 211, GY - 20)
    put(im, stump(), 230, GY - 20)
    put(im, GRASS, 196, GY - 3)
    # Mega Man walks in
    mm = game('Megaman/Run.png', (48, 0, 96, 48))
    put(im, mm, -2, on_ground(mm, 0, GY))
    return im


# =============================================================== screen 2: the mud and the stilts
def stilts():
    im = new(W, H, 'k')
    GY, MY, HY = 144, 176, 104                                   # bank / jetty top, mud surface, high walkway
    far_forest(im, seed=11, trunks=[(70, 8), (104, 4), (126, 7), (178, 5), (204, 8)])
    fog(im, MY + 2, 50, seed=5)
    # tree B stands in the mud; its limb carries the vine
    BX = 240
    limb(im, 140, BX - 12, 40, th=14, seed=4, taper=0)
    put(im, limb_end(14), 136, 40)
    trunk(im, BX, 20, 200, 30, seed=9, flare=7, flare_h=44)
    # tree A on the bank
    trunk(im, 30, 20, GY + 3, 32, seed=5, flare=6, flare_h=26)
    canopy_back(im, -6, 262, 30, seed=8)
    shade_under(im, 10, 52, 20, 46); shade_under(im, 220, 255, 20, 38)
    canopy(im, -8, 262, -3, 5, seed=12)
    for (x, ln) in ((58, 18), (74, 10), (96, 22), (114, 13), (178, 9), (198, 14), (214, 8)):
        moss_strand(im, x, 32 + (x % 5), ln)
    # cables grown on purpose: a tray along the limb, a trellis down the trunk
    put(im, trellis_run(HY - 36, seed=3, finial=False), BX - 6, 36)
    put(im, cable_tray(BX + 4 - 140, end_r=False), 140, 33)
    # the climbable vine on its carved bracket; a strap carries the yoke round the limb
    vx = 144
    put(im, art(['kkkkkk'] + ['kcyymk'] * 12 + ['kkkkkk']), vx + 5, 40)       # brass band round the limb
    put(im, bracket_top(), vx, 53)
    for i, pc in enumerate(('m1', 'm3', 'm2', 'm5', 'm4')):
        put(im, draft('vine_r4/1x/%s/idle.png' % pc, (0, 0, 16, 16)), vx, 69 + i * 16)
    put(im, draft('vine_r4/1x/bot/idle.png', (0, 0, 16, 16)), vx, 69 + 80)
    # bank
    ground(im, 0, 63, GY, H - 1, seed=3, right_edge=True)
    # stilts of the high walkway and the jetty, then the mud in front of their feet
    put(im, post(MY + 8 - HY - 7, cap=False), 208, HY + 7)
    for sx in (74, 108):
        put(im, post(MY - GY, cap=False), sx, GY + 7)
    put(im, brace(26, 13), 81, GY + 9)
    box = mud(im, 4, 15, 11, 3, frame=1, right=False)
    # high walkway on tree B
    put(im, deck(58, seam_off=3), 198, HY)
    put(im, lashing(8), 207, HY + 9)
    put(im, brace(14, 14), 214, HY + 7)                          # knee brace down to the trunk
    put(im, bridge_post(15), 198, HY - 14)
    # jetty off the bank, with a lantern post at its end
    put(im, deck(62), 60, GY)
    for sx in (74, 108):
        put(im, lashing(8), sx - 1, GY + 9)
    put(im, plank_stack(), 86, GY - 7)
    put(im, post(34), 114, GY - 33)
    put(im, art(['kkkkkkkkkkkk', 'kcllllllllmk', 'kkkkkkkkkkkk']), 118, GY - 31)
    put(im, lantern(), 122, GY - 28)
    # tree A fittings: the bark door, half open on its panel; a tag
    put(im, bark_door(True), 12, 82)
    put(im, brass_tag('12'), 28, 66)
    # mud life
    put(im, lily(0), 78, MY + 2 - 16); put(im, lily(1), 106, MY + 2 - 16)
    sunk(im, raft(), 130, MY - 4, box)
    put(im, draft('bayou_r1/1x/Specials1/SinkingLog/ripple.png', (0, 0, 48, 4)), 130, MY - 2)
    mm = game('Megaman/Stand.png', (0, 0, 48, 48))
    sunk(im, mm, 164, MY + 12 - mm.getbbox()[3], box)
    hop = flip(draft('bayou_r1/1x/Enemies1/CanonHopper/skate.png', (0, 0, 32, 32)))
    put(im, hop, 212, MY - 32)
    put(im, flip(draft('bayou_r1/1x/Enemies1/CanonHopper/skate_wake.png', (0, 0, 16, 4))), 212 + 33, MY - 2)
    # the gator asleep on the bank
    put(im, flip(gator_painted(0)), 8, GY - 32)
    put(im, draft('gator_r5/strips/1x/overhead_zzz.png', (0, 16, 16, 32)), 52, GY - 40)
    return im


if __name__ == '__main__':
    tag = sys.argv[1] if len(sys.argv) > 1 else None
    for name, fn in (('edge', edge), ('stilts', stilts)):
        im = fn()
        save(im, name)
        if tag:
            im.resize((W * 4, H * 4), Image.NEAREST).save(os.path.join(OUT, 'passes', '%s_%s.png' % (tag, name)))
