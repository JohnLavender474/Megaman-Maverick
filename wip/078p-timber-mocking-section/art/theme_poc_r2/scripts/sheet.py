"""Style tile sheet: the building blocks, each on the 16 px grid, labeled. -> style_tiles_1x.png, style_tiles_4x.png,
pieces_1x/*.png.  python3 sheet.py [tag]"""
import sys
from PIL import ImageDraw, ImageFont
from kit import *

BG = (40, 40, 56, 255)


def assemble():
    P = {}

    def piece(name, w, h, fn):
        im = new(w, h); fn(im); P[name] = im

    piece('01_girder_deck_48', 48, 16, lambda im: deck(im, 0, 0, 48))
    P['01_deck_tile'] = deck_tile()
    piece('02_wall_light_strip', 48, 48, lambda im: (wall(im, 0, 8, 3, 2, seed=1), [put(im, light_tile(), x, 0) for x in (0, 16, 32)],
                                                     beam(im, 0, 40, 48)))
    P['02_wall_tile'] = wall_tile(1)
    P['02_light_tile'] = light_tile()

    def tree(im):
        trunk(im, 8, 0, 64, 32, seed=3, flare=False); collar(im, 8, 10, pod='r')
        put(im, access_panel(), 14, 30)
    piece('03_tree_collar_pod__04_access_panel', 56, 64, tree)
    P['04_access_panel'] = access_panel()
    P['04_access_panel_b'] = access_panel(kind=1)
    P['05_cable_tray_h'] = cable_tray_h(48)
    P['05_cable_tray_v'] = cable_tray_v(32)
    P['05_tray_box'] = tray_elbow()
    P['06_nest_pod'] = nest_pod()
    P['06_nest_pod_bird'] = nest_pod(bird_asleep())

    def stilt(im):
        deck(im, 0, 0, 48); pier(im, 16, 16, 64); put(im, gusset(12, False), 28, 16); put(im, gusset(12, True), 8, 16)
    piece('07_stilt_pier', 48, 64, stilt)
    P['07_pier_tile'] = pier_tile()

    def fl(im):
        flume(im, 0, 6, 64); flume_bracket(im, 20, 22, 26)
        lg = log(28); put(im, lg.crop((0, 0, 28, 7)), 26, 2)
    piece('08_flume', 64, 48, fl)
    P['08_flume_tile'] = flume_tile()

    def cv(im):
        conveyor(im, 6, 12, 48, legs=(14, 42), ground=36); put(im, log(30), 12, 2)
    piece('09_conveyor_log', 60, 36, cv)
    P['09_conveyor_tile'] = conveyor_tile()
    P['10_saw_housing'] = saw_housing()
    P['11_gauge'] = gauge_tile(); P['11_screen_wave'] = screen_tile(0); P['11_screen_bars'] = screen_tile(1)
    P['11_screen_tree'] = screen_tile(2); P['11_vent'] = vent_tile()

    def cr(im):
        for y in range(10, 80, 16): put(im, crane_mast_tile(), 0, y)
        for x in range(14, 78, 16): put(im, crane_boom_tile(), x, 0)
        rect(im, 0, 0, 16, 12, 'k'); rect(im, 1, 1, 14, 10, 'B'); hl(im, 1, 1, 14, 'L'); hl(im, 1, 10, 14, 'b')
        rect(im, 4, 3, 8, 5, 'k'); rect(im, 5, 4, 6, 3, 'L'); px(im, 5, 4, 'a')
        put(im, hook_block(14), 58, 10)
    piece('12_crane', 80, 80, cr)
    P['12_boom_tile'] = crane_boom_tile(); P['12_mast_tile'] = crane_mast_tile()

    def vb(im):
        hbeam(im, 0, 0, 32, 9, ramp=('m', 'o', 'd'))             # the limb
        put(im, vine_bracket(), 8, 8)
        for i, pc in enumerate(('m1', 'm3')): put(im, draft('vine_r4/1x/%s/idle.png' % pc, (0, 0, 16, 16)), 8, 24 + i * 16)
        put(im, draft('vine_r4/1x/bot/idle.png', (0, 0, 16, 16)), 8, 56)
    piece('13_vine_bracket_on_limb', 32, 72, vb)
    P['13_vine_bracket'] = vine_bracket()
    P['14_stump_planter'] = stump_planter()
    P['15_sensor_post'] = sensor_post(); P['15_trail_beacon'] = beacon()

    def br(im):
        deck_thin(im, 0, 8, 64)
        for x in range(0, 64, 16): put(im, truss_tile(), x, 16)
        for x in (0, 60): vbeam(im, x, 0, 4, 9, cap=True); px(im, x + 1, 1, 'L'); px(im, x + 2, 1, 'L')
    piece('15_bridge', 64, 24, br)
    P['16_lumber_rack'] = lumber_rack()
    pr = press(64, 12); put(pr, plank_bundle(3, 24), 12, 51); P['16_hydraulic_press'] = pr
    P['16_robot_arm'] = robot_arm(); P['16_turbine'] = turbine(); P['16_laser_cutter'] = laser_cutter()
    P['17_log'] = log(32); P['17_raft'] = raft(); P['17_plank_bundle'] = plank_bundle()
    P['18_soil'] = SOIL; P['18_grass'] = GRASS; P['18_trunk_tile'] = trunk_tile(32, 3)
    P['19_far_tower'] = far_tower(96)
    P['20_gator_painted'] = gator_painted()
    return P


def main(tag=None):
    P = assemble()
    os.makedirs(os.path.join(OUT, 'pieces_1x'), exist_ok=True)
    for n, im in P.items(): im.save(os.path.join(OUT, 'pieces_1x', n + '.png'))
    # layout: shelves, 8 px gutters, each piece on a 16 px grid origin
    order = list(P)
    SW = 464
    x = y = 16; rowh = 0; pos = {}
    for n in order:
        im = P[n]; cw = max(im.width, 40) + 24
        if x + cw > SW: x = 16; y += rowh + 24; rowh = 0
        pos[n] = (x, y); x += -(-cw // 16) * 16; rowh = max(rowh, -(-im.height // 16) * 16)
    SH = y + rowh + 24
    sheet = Image.new('RGBA', (SW, SH), BG)
    for n in order: sheet.alpha_composite(P[n], pos[n])
    sheet.convert('RGB').save(os.path.join(OUT, 'style_tiles_1x.png'))
    big = up(sheet, 4); d = ImageDraw.Draw(big)
    try: f = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 13)
    except Exception: f = ImageFont.load_default()
    for n in order:
        px_, py_ = pos[n]
        d.text((px_ * 4, (py_ + P[n].height) * 4 + 4), n.replace('_', ' '), fill=(230, 230, 240), font=f)
    big.convert('RGB').save(os.path.join(OUT, 'style_tiles_4x.png'))
    if tag: big.convert('RGB').save(os.path.join(OUT, 'passes', tag + '_style_tiles.png'))
    print('sheet', sheet.size, len(order), 'pieces')


if __name__ == '__main__': main(sys.argv[1] if len(sys.argv) > 1 else None)
