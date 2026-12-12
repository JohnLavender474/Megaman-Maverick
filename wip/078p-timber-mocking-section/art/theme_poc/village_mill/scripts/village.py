"""Screen 1: the village (256x224 NES px)."""
import sys
from kit import *


def nesting_station(cv, x, y, base):
    """the Mother's nesting station, far layer (2 colors + black): a built birdhouse tower"""
    A, B = FAR, FARL
    # mast with ladder rungs
    cv.rect(x + 20, y + 10, 6, base - y - 10, A)
    cv.vl(x + 20, y + 10, base - y - 10, B)
    for j in range(y + 14, base, 6):
        cv.hl(x + 22, j, 3, K)
    def house(hx, hy, w, hh, hole=True):
        for j in range(w // 2 + 1):                    # pitched roof
            cv.hl(hx + w // 2 - j - 1, hy + j, 2 * j + 2, A)
            cv.px(hx + w // 2 - j - 1, hy + j, B); cv.px(hx + w // 2 - j, hy + j, B)
        ry = hy + w // 2 + 1
        cv.hl(hx - 2, ry - 1, w + 4, A); cv.hl(hx - 2, ry - 1, w // 2, B)
        cv.rect(hx, ry, w, hh, A)
        cv.vl(hx, ry, hh, B)
        cv.hl(hx, ry, w, K)
        if hole:
            cv.rect(hx + w // 2 - 2, ry + 3, 4, 4, K)
            cv.px(hx + w // 2 - 2, ry + 3, A); cv.px(hx + w // 2 + 1, ry + 3, A)
            cv.hl(hx + w // 2 - 2, ry + 8, 5, B)
        cv.hl(hx - 1, ry + hh, w + 2, B)             # floor / landing
    # the great house on top with a landing deck (the Mother's perch)
    house(x + 7, y, 32, 16)
    cv.rect(x + 18, y + 20, 10, 9, K); cv.hl(x + 19, y + 20, 8, A)
    cv.px(x + 21, y + 24, BR); cv.px(x + 24, y + 24, BR)                # two warm eyes in the dark
    cv.hl(x - 2, y + 34, 50, B); cv.hl(x - 2, y + 35, 50, A)
    for i in range(0, 50, 6):                                           # railing
        cv.vl(x - 2 + i, y + 29, 5, A)
    cv.hl(x - 2, y + 29, 50, B)
    cv.line(x + 4, y + 36, x + 20, y + 48, A); cv.line(x + 42, y + 36, x + 26, y + 48, A)   # deck braces
    # smaller houses on carved arms, alternating
    for n, (dx, hy) in enumerate(((-6, 62), (30, 80), (-6, 104), (30, 122))):
        house(x + dx, y + hy, 16, 10)
        arm_y = y + hy + 20
        if dx < 0:
            cv.hl(x + dx + 8, arm_y, 14, A); cv.line(x + dx + 12, arm_y, x + 20, arm_y + 6, A)
        else:
            cv.hl(x + 24, arm_y, 14, A); cv.line(x + dx + 4, arm_y, x + 25, arm_y + 6, A)


def far_forest(cv):
    """far layer: tree trunks and leaves in 2 cool colors on the black backdrop"""
    for (x, w) in ((232, 12),):
        cv.rect(x, 0, w, 192, FAR)
        cv.vl(x + 1, 0, 192, FARL)
        for j in range(6, 192, 22):
            cv.vl(x + w - 3, j + (x % 7), 6, K)
            cv.vl(x + 4, j + 9, 3, K)
    canopy(cv, [(244, 60, 9), (228, 138, 7)], seed=9, cols=(FAR, FAR, FARL), outline=False)


def build(light_step=0, lantern_f=0, sprites=True, phase=0):
    cv = Cv(256, 224, K)
    far_forest(cv)
    nesting_station(cv, 140, 24, 192)

    # ---- the plank flume behind the trees (water runs left)
    trestle(cv, 66, 95, 97)
    flume_seg(cv, 176, 70, 80, phase=phase, x_origin=176 - 14)
    flume_chute(cv, 160, 70, 8)
    flume_seg(cv, 0, 78, 160, phase=phase, x_origin=4)
    flume_log(cv, 116, 75)

    # ---- tree 1 (left): bark door open on its panel, tag, cable tray up to the limb
    trellis(cv, 4, 96, 96, side=1)
    trunk(cv, 24, 0, 192, 40, seed=11)
    limb(cv, 62, 152, 38, 12, cap='r')
    cv.rect(62, 37, 4, 14, K); cv.vl(63, 38, 12, WL); cv.vl(64, 38, 12, WM)   # carved collar
    cable_tray_v(cv, 37, 80, 22, phase=10, leaves=False)
    birdhouse(cv, 26, 50, eye=False, light=False)
    brass_tag(cv, 38, 130, '07')
    bark_door(cv, 36, 102, 'open', lights=[0b101, 0b111, 0b011, 0b110][light_step % 4])
    cable_tray_h(cv, 64, 40, 34, phase=4)
    cable_tray_v(cv, 54, 49, 59, phase=3)
    tray_elbow(cv, 53, 39)
    tray_elbow(cv, 52, 107)
    # the climbable cable vine on its carved bracket / pulley
    vine_bracket(cv, 96, 49)
    vine(cv, 96, 65, 5)
    # rope-and-wood hoist on the limb
    cv.rect(127, 49, 12, 4, K); cv.hl(128, 50, 10, WL); cv.hl(128, 51, 10, WM)
    pulley_block(cv, 128, 52)
    rope(cv, 132, 64, 34)
    hook(cv, 130, 97)
    rope(cv, 126, 101, 4); rope(cv, 138, 101, 4)
    plank_bundle(cv, 121, 105, 24)

    # ---- tree 2 (right): tag, birdhouse junction box, tray down to a closed bark door
    trunk(cv, 186, 0, 192, 34, seed=23)
    brass_tag(cv, 198, 74, '12')
    cable_tray_v(cv, 199, 118, 34, phase=6)
    birdhouse(cv, 189, 88)
    bark_door(cv, 195, 150, 'closed')

    # ---- canopy
    canopy(cv, [(8, 4, 16), (40, 10, 20), (74, 2, 15), (100, 8, 13), (128, -2, 14), (160, 6, 15),
                (190, 12, 18), (222, 4, 17), (250, 12, 14), (58, 22, 9), (208, 26, 10), (20, 24, 9), (174, 22, 8)], seed=3)

    # ---- ground and props
    grass_ground(cv, 0, 256, 192, 32)
    stump(cv, 224, 181, 20, 12, 'planter')
    sawhorse(cv, 102, 178, 26)
    cv.art(100, 171, [
        '..kkkkkkkkkkkkkkkkkkkkkkkkkk..',
        '.kcckllllllllllllllllllllllmk.',
        'kcllckllmllllllmmllllllllmmmdk',
        'kclcckmmmmmdmmmmmmmdmmmmmmmddk',
        'kcllckmmdmmmmmmdmmmmmmdmmmdddk',
        '.kcckdddddddddddddddddddddddk.',
        '..kkkkkkkkkkkkkkkkkkkkkkkkkk..',
    ], LEG)
    lantern_post(cv, 248, 140, 52, lantern_f, side=-1)

    if sprites:
        mm = frame(os.path.join(FR, 'Megaman_v2', 'jump.png'), 0, 48, 48)
        cv.paste(mm, 60, 112)
        joe = frame(os.path.join(FR, 'Enemies1', 'LumberJoe', 'stand.png'), 0, 40, 40)
        cv.paste(flip(joe), 128, 152)
        mb = frame(os.path.join(FR, 'Enemies1', 'MockingByte', 'hover.png'), 0, 24, 24)
        cv.paste(mb, 68, 52)
    return cv


if __name__ == '__main__':
    cv = build()
    cv.save('village.png')
    if len(sys.argv) > 1:
        cv.im.resize((1024, 896), Image.NEAREST).save(os.path.join(OUT, 'passes', 'village_p%s.png' % sys.argv[1]))
