"""The four proof-of-concept screens, round 2 (256x224 NES px, saved at 2x and 4x), built from kit.py.
python3 screens.py [tag]   -> edge / stilts / village / mill (.png, _4x.png) and passes/<tag>_*.png
Every screen function takes `frame` so gifs.py can animate lights, belts, the saw and the water."""
import sys
from kit import *

MM = 'Megaman_v3'


def mm(name, i=0):
    im = game('%s/%s.png' % (MM, name))
    cols = im.width // 48
    return im.crop(((i % cols) * 48, (i // cols) * 48, (i % cols) * 48 + 48, (i // cols) * 48 + 48))


def mud(im, tx0, tx1, ty, th, frame=0, left=True, right=True):
    """bayou_r1 mud in tiles of 16; surface row at ty. Returns (x0, x1, y_surface)."""
    D = 'bayou_r1/1x/Environs1/Mud/'
    for j in range(th):
        for tx in range(tx0, tx1 + 1):
            side = '_left' if (left and tx == tx0) else '_right' if (right and tx == tx1) else ''
            if j == 0: src = draft(D + 'surface%s.png' % side, (frame % 4 * 16, 0, frame % 4 * 16 + 16, 16))
            else: src = draft(D + 'under%s%s.png' % ('_deep' if (j == th - 1 and th > 2) else '', side))
            put(im, src, tx * 16, (ty + j) * 16)
    return tx0 * 16, (tx1 + 1) * 16, ty * 16


def sunk(im, spr, x, y, box):
    x0, x1, ys = box
    for yy in range(spr.height):
        for xx in range(spr.width):
            p = spr.getpixel((xx, yy))
            if not p[3]: continue
            if y + yy >= ys + 2 and x0 <= x + xx < x1: px(im, x + xx, y + yy, 'k')
            else: im.putpixel((x + xx, y + yy), p)


def lily(i=0): return draft('bayou_r1/1x/Specials1/LilyPad/still.png', (i * 32, 0, i * 32 + 32, 16))


def limb(im, x0, x1, y, th=9):
    """A living limb: bark cylinder (o lit top, m, d underside) with the trunk's plate seams."""
    hbeam(im, x0, y, x1 - x0, th, ramp=('m', 'o', 'd'), cap=False)
    for xx in range(x0 + 6, x1 - 2, 11): vl(im, xx, y + 3, th - 5, 'd')
    vl(im, x0, y, th, 'k')
    rect(im, x0 + 1, y + 2, 2, th - 4, 'c'); px(im, x0 + 2, y + th // 2, 'o')       # clean cut end


def plinth(im, y=208):
    """Foundation row under the facility floor: dark steel plates on the 16 px grid, with a drain slot."""
    for x in range(0, W, 16):
        t = new(16, 16); plate(t, 0, 0, 16, 16, ramp=('s', 'S', 'k')); rect(t, 5, 7, 6, 2, 'k')
        put(im, t, x, y)


def far_cranes(im, c='u'):
    pass


def tree(im, x, y1, w=32, seed=0, flare=True, top=24):
    trunk(im, x, top, y1, w, seed, flare)
    shade_band(im, x + 1, top, w - 2, 22, step=False)                       # the canopy's shadow on the trunk


# =============================================================== 1: the bayou edge
def edge(frame=0):
    im = new(W, H, 'k'); on = frame % 2 == 0
    GY = 160
    far_trunks(im, 30, 160, seed=4)
    mist(im, 118, 44, seed=2)
    tall_grass(im, 0, 92, GY, seed=1); tall_grass(im, 164, 256, GY, seed=2)
    # a plain tree standing in the pool behind the bridge (nature, no fittings)
    tree(im, 124, 200, 16, seed=7)
    # mud pool + banks
    box = mud(im, 6, 9, 12, 2, frame)
    bank(im, 0, 96, GY, right_edge=True); bank(im, 160, 256, GY, left_edge=True)
    # the tended cypress with the first collar and sensor pod
    tree(im, 20, GY, 32, seed=3)
    collar(im, 20, 76, on=on, pod='r')
    # right tree with a nest pod on its arm
    tree(im, 214, GY, 32, seed=5)
    pod_arm(im, 202, 86, 12, left=False)
    put(im, nest_pod(bird_asleep(), on), 172, 72)
    canopy(im, 0, W, 0, 5, seed=1)
    # steel-framed plank bridge on one pier
    for x in range(96, 160, 16): put(im, truss_tile(), x, GY + 8)
    pier(im, 120, GY + 16, 200)
    deck_thin(im, 88, GY, 80)
    shade_band(im, 120, GY + 16, 16, 3, step=False)
    for x in (88, 164):
        vbeam(im, x, GY - 9, 4, 10); px(im, x + 1, GY - 8, 'L' if on else 'b'); px(im, x + 2, GY - 8, 'L' if on else 'b')
    put(im, lily(0), 126, 192 + 2 - 16)
    reeds(im, 99, 194, 3, seed=1); reeds(im, 150, 194, 2, seed=5)
    put(im, KNEE, 110, 188); put(im, KNEE, 145, 189)
    # trail beacon, sensor post, stump with planter pod
    put(im, fern(), 50, GY - 11); put(im, flip(fern()), 240, GY - 11); put(im, fern(), 100, GY - 11 + 0) if False else None
    put(im, beacon(on), 2, GY - 32)
    put(im, sensor_post(on), 70, GY - 48)
    put(im, stump_planter(on), 184, GY - 26)
    m = mm('run', 1); put(im, m, 30, on_ground(m, GY))
    return im


# =============================================================== 2: the mud and the stilts
def stilts(frame=0):
    im = new(W, H, 'k'); on = frame % 2 == 0
    GY, MY = 160, 176
    far_trunks(im, 30, 176, seed=9, cols=[52, 96, 126, 160, 232])
    # far stilt walkway (far layer, t/T)
    rect(im, 44, 122, 150, 4, 't'); hl(im, 44, 122, 150, 'T')
    for x in (60, 108, 170): rect(im, x, 126, 3, 50, 't')
    mist(im, 132, 46, seed=6)
    tall_grass(im, 0, 46, GY, seed=4)
    box = mud(im, 3, 15, 11, 3, frame, right=False)
    bank(im, 0, 48, GY, right_edge=True)
    # tree A (bank): collar + access panel
    tree(im, 6, GY, 32, seed=2)
    collar(im, 6, 66, on=on)
    put(im, access_panel(frame), 14, 92)
    # tree B stands in the mud; its limb carries the vine
    tree(im, 190, 190, 32, seed=6)
    limb(im, 124, 191, 44)
    shade_band(im, 125, 45, 66, 3, step=False)
    collar(im, 190, 62, on=on, pod='r')
    # cable tray: up the trunk from the collar to the limb, then under the limb to the bracket
    put(im, cable_tray_v(28), 198, 34)
    put(im, cable_tray_h(48), 150, 53); put(im, tray_elbow(), 198, 53); put(im, tray_elbow(), 150, 53)
    canopy(im, 0, W, 0, 5, seed=3)
    # low stilt walkway from the bank
    for x in (64, 104): pier(im, x, 160, 186)
    put(im, gusset(12, False), 76, 160); put(im, gusset(12, True), 96, 160)
    deck(im, 56, 144, 80)
    for x in (64, 104): shade_band(im, x, 160, 16, 3, step=False)
    # high cantilever walkway on tree B
    deck(im, 158, 104, 32, ends=(True, False)); put(im, gusset(16, True), 174, 120)
    shade_band(im, 191, 120, 30, 4)
    # climbable vine on its steel bracket
    vx = 132
    put(im, vine_bracket(), vx, 53)
    for i, pc in enumerate(('m1', 'm3', 'm2', 'm5', 'm4')):
        put(im, draft('vine_r4/1x/%s/idle.png' % pc, (0, 0, 16, 16)), vx, 69 + i * 16)
    put(im, draft('vine_r4/1x/bot/idle.png', (0, 0, 16, 16)), vx, 149)
    # mud life
    put(im, lily(0), 146, MY + 2 - 16); put(im, lily(1), 52, MY + 2 - 16)
    sunk(im, raft(), 96, MY - 4, box)
    put(im, draft('bayou_r1/1x/Specials1/SinkingLog/ripple.png', (0, 0, 48, 4)), 96, MY - 2)
    hop = flip(draft('bayou_r1/1x/Enemies1/CanonHopper/skate.png', (0, 0, 32, 32)))
    put(im, hop, 222, MY - 32)
    m = mm('stand', 0); put(im, m, 60, on_ground(m, 144))
    g = flip(gator_painted(0)); put(im, g, 0, GY - 32)
    put(im, draft('gator_r5/strips/1x/overhead_zzz.png', (0, 16, 16, 32)), 40, GY - 42)
    return im


# =============================================================== 3: the lumber facility village
def village(frame=0):
    im = new(W, H, 'k'); on = frame % 2 == 0
    FY = 192
    far_trunks(im, 30, FY, seed=12, cols=[48, 162, 240])
    put(im, far_tower(142), 74, 50)
    mist(im, 158, 34, seed=8)
    # flume (behind the trees), with a log riding in it
    flume(im, 56, 124, 200, frame)
    put(im, log(30).crop((0, 0, 30, 6)), (150 + frame * 2) % 256, 121)
    flume_bracket(im, 126, 140, FY - 140); flume_bracket(im, 58, 140, FY - 140)
    rect(im, 50, 120, 8, 22, 'k'); rect(im, 51, 121, 6, 20, 'B'); vl(im, 51, 121, 20, 'L'); vl(im, 56, 122, 19, 'b')   # end cap
    wheel(im, 54, 131, 4)
    # trees
    tree(im, 8, FY, 32, seed=2, flare=False)
    tree(im, 192, FY, 32, seed=6, flare=False)
    collar(im, 8, 52, on=on); collar(im, 192, 60, on=on, pod='r')
    put(im, access_panel(frame, 1), 200, 152)
    # cable trays
    put(im, cable_tray_h(152), 40, 36); put(im, tray_elbow(), 40, 36); put(im, tray_elbow(), 184, 36)
    put(im, cable_tray_v(12), 16, 40)
    # nest pods
    pod_arm(im, 40, 92, 10); put(im, nest_pod(bird_asleep(), on), 50, 78)
    pod_arm(im, 180, 98, 12, left=False); put(im, nest_pod(None, on), 150, 84)
    canopy(im, 0, W, 0, 5, seed=5)
    # floor + wall block
    plinth(im, 208)
    deck(im, 0, FY, 256, ends=(False, False))
    wall(im, 224, 152, 2, 2, seed=4); [put(im, light_tile(on), x, 144) for x in (224, 240)]
    put(im, screen_tile(0, frame), 224, 152); put(im, gauge_tile(), 240, 152)
    beam(im, 224, 184, 32)
    # conveyor with a log, LumberJoe at work
    conveyor(im, 142, 168, 48, frame, legs=(148, 178), ground=FY)
    put(im, log(34), 146 + frame % 4, 158)
    joe = game('Enemies1/LumberJoe/throw.png', (0, 0, 40, 40)); put(im, joe, 66, on_ground(joe, FY))
    m = mm('stand', 0); put(im, flip(m), 14, on_ground(m, FY))
    mb = game('Enemies1/MockingByte/hover.png', (0, (frame % 2) * 24, 24, (frame % 2) * 24 + 24)); put(im, mb, 150, 52)
    return im


# =============================================================== 4: the sawmill plant and the felling yard at sunset
def sky(im):
    bands = [(0, 'u'), (26, 'r'), (52, 'R'), (80, 'e'), (104, 'o'), (124, 'y'), (140, 'h')]
    for i, (y, c) in enumerate(bands):
        y1 = bands[i + 1][0] if i + 1 < len(bands) else H
        rect(im, 0, y, W, y1 - y, c)
        if i + 1 < len(bands):                                   # stepped streaks between bands, as cloud lines
            nc = bands[i + 1][1]
            for k, (sx, sw) in enumerate(((10, 60), (96, 40), (160, 80))):
                hl(im, (sx + i * 37) % W, y1 - 3, sw, nc); hl(im, (sx + 20 + i * 37) % W, y1 - 6, sw // 2, nc)
    disc(im, 196, 128, 20, 'c')                                  # the sun
    for yy in (122, 130, 136): hl(im, 174, yy, 44, 'h')


def far_trees(im, y, c, seed, step=12, hmin=10, hvar=16):
    """A far treeline: round cypress crowns of one flat color."""
    r = rng(seed)
    for x in range(-6, W, step):
        hh = hmin + r.randrange(hvar); ww = step + 4
        rect(im, x, y - hh + 4, ww, hh + 60, c); rect(im, x + 2, y - hh + 2, ww - 4, 2, c); rect(im, x + 4, y - hh, ww - 8, 2, c)
        rect(im, x - 2, y - hh + 8, 3, 4, c)


def mill(frame=0):
    im = new(W, H, 'k'); on = frame % 2 == 0
    FY = 192
    sky(im)
    far_trees(im, 150, 'u', 5, 14, 12, 18)
    far_trees(im, 172, 'd', 6, 10, 6, 12)
    rect(im, 118, 110, 3, 70, 'd'); rect(im, 100, 110, 52, 3, 'd'); vl(im, 104, 113, 12, 'd'); rect(im, 102, 125, 5, 4, 'd')   # far crane
    # crane (mast behind the rack)
    for y in range(58, FY, 16): put(im, crane_mast_tile(), 236, y)
    for x in range(130, 236, 16): put(im, crane_boom_tile().crop((0, 0, min(16, 236 - x), 10)), x, 50)
    rect(im, 234, 46, 20, 16, 'k'); rect(im, 235, 47, 18, 14, 'B'); hl(im, 235, 47, 18, 'L'); hl(im, 235, 60, 18, 'b')
    rect(im, 238, 50, 9, 6, 'k'); rect(im, 239, 51, 7, 4, 'L'); px(im, 239, 51, 'a'); px(im, 240, 51, 'a')
    vl(im, 130, 50, 10, 'k')
    put(im, hook_block(18), 164, 60); put(im, log(36, 'rl'), 152, 92)
    for sx in (158, 176): rect(im, sx, 91, 3, 12, 'k'); vl(im, sx + 1, 92, 10, 'S')
    # the plant: frame, roof flume, upper storey wall, open bay
    rect(im, 0, 112, 112, 80, 'k')                               # bay interior
    for x in range(0, 112, 16):                                  # dim back wall of the bay: far-style panels
        for y in range(120, FY, 16): rect(im, x + 1, y + 1, 14, 14, 'd'); rect(im, x + 2, y + 2, 12, 12, 'k'); hl(im, x + 4, y + 7, 8, 'd')
    wall(im, 0, 64, 6, 3, seed=2)
    for x in range(0, 112, 16): put(im, light_tile(on), x, 56)
    put(im, screen_tile(2, frame), 16, 80); put(im, gauge_tile(), 32, 80); put(im, vent_tile(), 16, 96); put(im, screen_tile(1, frame), 32, 96)
    post(im, 96, 56, 136)
    beam(im, 0, 112, 100)
    # roof: flume to the turbine
    flume(im, 0, 40, 64, frame)
    rect(im, 64, 40, 10, 24, 'k'); rect(im, 65, 41, 8, 22, 'B'); vl(im, 65, 41, 22, 'L'); vl(im, 72, 42, 21, 'b')
    put(im, turbine(frame), 52, 66)
    vbeam(im, 84, 30, 8, 26, cap=False); rect(im, 82, 26, 12, 5, 'k'); hl(im, 83, 27, 10, 'S'); hl(im, 83, 28, 10, 's'); hl(im, 83, 29, 10, 'k')
    # conveyor through the bay and out to the press
    conveyor(im, 8, 180, 144, frame)
    put(im, log(30), 4, 170)
    sw = saw_housing(frame, on, r=20, hang=10)
    put(im, sw, 34, 120)                                          # hub at (58, 152); the blade meets the belt at 180
    put(im, plank_bundle(2, 22), 86 + frame % 4, 171)
    put(im, laser_cutter(False, frame), 82, 120)                  # laser trimmer on the bay beam
    vl(im, 89 + frame % 2, 138, 33, 'R'); px(im, 88, 170, 'c'); px(im, 91, 169, 'y')
    # hydraulic press over the belt
    ext = 12 if frame % 4 < 2 else 15
    put(im, plank_bundle(3, 24), 124, 167)
    put(im, press(64, ext - 2, on), 112, 116)
    # robot arm (on a pedestal) stacking the rack
    rect(im, 190, 184, 28, 8, 'k'); rect(im, 191, 185, 26, 6, 'S'); hl(im, 191, 185, 26, 'w'); hl(im, 191, 190, 26, 's')
    put(im, robot_arm(1, on), 186, 136)
    put(im, plank_bundle(1, 20), 219, 165)
    put(im, lumber_rack(2, 3, on), 226, FY - 30)
    plinth(im, 208)
    deck(im, 0, FY, 256, ends=(False, False))
    m = mm('run', 2); put(im, m, 150, on_ground(m, FY))
    return im


SCREENS = (('1_edge', edge), ('2_stilts', stilts), ('3_village', village), ('4_mill', mill))

if __name__ == '__main__':
    tag = sys.argv[1] if len(sys.argv) > 1 else None
    flats = [save_screen(fn(), n, tag) for n, fn in SCREENS]
    s = Image.new('RGB', (W * 4 + 12, H * 4 + 12), (40, 40, 56))
    for i, f in enumerate(flats): s.paste(up(f, 2).convert('RGB'), (4 + (i % 2) * (W * 2 + 4), 4 + (i // 2) * (H * 2 + 4)))
    s.save(os.path.join(OUT, 'passes', '%s_all.png' % (tag or 'last')))
