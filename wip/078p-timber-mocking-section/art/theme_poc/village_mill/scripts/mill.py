"""Screen 2: the sawmill and the felling yard at sunset (256x224 NES px)."""
import sys
from kit import *

SUN = h('FCE0A8')
RACE_Y = 193


def sky(cv):
    bands = [(0, SK1), (34, SK2), (86, SK4)]
    for y in range(192):
        c = SK1 if y < 34 else (SK2 if y < 86 else SK4)
        cv.hl(0, y, 256, c)
    # NES banding: striped transitions
    for (y, a) in ((28, SK2), (30, SK2), (32, SK2), (35, SK1), (37, SK1),
                   (78, SK4), (81, SK4), (83, SK4), (84, SK4), (87, SK2), (89, SK2), (92, SK2)):
        cv.hl(0, y, 256, a)
    # long evening clouds
    def cloud(x, y, w, c, c2=None):
        cv.hl(x + 3, y, w - 8, c); cv.hl(x, y + 1, w, c); cv.hl(x + 5, y + 2, w - 12, c)
        if c2:
            cv.hl(x + 4, y + 2, w - 10, c2)
    cloud(118, 12, 64, SK2); cloud(196, 20, 50, SK2); cloud(96, 46, 44, SK4, SK2); cloud(170, 56, 70, SK4, SK2)
    cloud(206, 68, 40, SK4); cloud(110, 70, 30, SK4)
    cloud(150, 100, 60, SUN); cloud(224, 108, 34, SUN)
    # the sun, low
    cv.disc(184.5, 150.5, 21, SUN)
    cv.hl(166, 136, 12, SK4); cv.hl(192, 142, 14, SK4)


def treeline(cv):
    """far: rounded crowns in one dark red-brown; near: a few crowns in wood-dark"""
    blobs = [(100, 162, 16), (126, 170, 14), (150, 160, 13), (172, 172, 12), (196, 164, 15), (220, 158, 14),
             (244, 166, 16), (110, 186, 20), (160, 188, 18), (210, 188, 20), (250, 190, 14)]
    canopy(cv, blobs, cols=(SIL1, SIL1, SIL1), outline=False, tex=False)
    # leaf notches of sky / crescents so the mass reads as trees
    for (cx, cy, r) in blobs[:7]:
        for gx in range(int(cx - r) + 3, int(cx + r) - 3, 6):
            yy = int(cy - r * 0.5) + (gx % 4)
            if cv.get(gx, yy) == SIL1:
                cv.px(gx, yy, SK1); cv.px(gx + 1, yy - 1, SK1); cv.px(gx + 2, yy - 1, SK1)
    canopy(cv, [(152, 190, 9), (252, 180, 10), (232, 192, 9)], cols=(SIL2, SIL2, SIL2), outline=False, tex=False)
    cv.rect(92, 184, 164, 8, SIL1)


def mill(cv, a0=0.0, blade_a=0.0, lights=1, needle=0, lantern_f=0, phase=0):
    X1 = 92
    # ---------------- roof: blue painted shingles
    for j in range(32):
        y = 44 + j
        xr = 82 + (j * 16) // 31
        cv.hl(0, y, xr, BM)
        cv.px(xr, y, K)
        if j % 6 == 5:
            cv.hl(0, y, xr, BD)
        elif j % 6 == 0:
            cv.hl(0, y, xr, BC)
        if j % 6 in (1, 2, 3, 4):
            for i in range(((j // 6) % 2) * 5, xr, 10):
                cv.px(i, y, BD)
            if j < 6:                                         # top course catches the last light
                for i in range(((j // 6) % 2) * 5 + 1, xr, 10):
                    cv.hl(i, y, 3 if j == 1 else 1, BC)
            if j >= 24 and j % 6 in (3, 4):                   # the eave courses turn into shade
                for i in range(((j // 6) % 2) * 5 + 2, xr - 1, 2):
                    cv.px(i + (j % 2), y, BD)
    cv.hl(0, 43, 83, K)
    cv.rect(0, 40, 80, 4, K); cv.hl(0, 41, 79, WC); cv.hl(0, 42, 79, WL)       # ridge board
    cv.rect(0, 76, 100, 4, K); cv.hl(0, 77, 99, WL); cv.hl(0, 78, 99, WM)       # eave board
    # cupola with a saw-blade weathervane
    cv.rect(26, 26, 22, 15, K); cv.rect(27, 27, 20, 14, WM); cv.vl(27, 27, 14, WL); cv.rect(42, 27, 5, 14, WD)
    for i in range(30, 44, 4):
        cv.rect(i, 30, 2, 8, K)
    for j in range(7):
        cv.hl(24 + j * 2 - j, 25 - j, 26 - 2 * j, K)
    for j in range(6):
        cv.hl(26 + j * 2 - j, 25 - j, 22 - 2 * j, BM if j else BD)
        cv.px(26 + j, 25 - j, BC)
    cv.vl(37, 8, 12, K)
    saw_blade(cv, 37, 8, 5, 0.3, 8)
    cv.px(37, 8, BR)
    # ---------------- wall: vertical plank siding
    cv.rect(0, 80, X1, 112, WM)
    for x in range(0, X1):
        t = x % 8
        if t == 7:
            cv.vl(x, 80, 112, WD)
        elif t == 0:
            cv.vl(x, 80, 112, WL)
    for (x, y, n) in ((3, 90, 5), (11, 112, 4), (35, 84, 6), (52, 110, 5), (67, 96, 4), (75, 88, 5), (43, 100, 3), (20, 84, 3)):
        cv.vl(x, y, n, WD)
    cv.vl(X1 - 1, 80, 112, K)
    # frame: posts and beams (lighter, fresh timber)
    def tb(x, y, w, hh):
        cv.rect(x, y, w, hh, K); cv.rect(x + 1, y + 1, w - 2, hh - 2, WL)
        if w > hh:
            cv.hl(x + 1, y + 1, w - 2, WC); cv.hl(x + 1, y + hh - 2, w - 2, WM)
        else:
            cv.vl(x + 1, y + 1, hh - 2, WC); cv.vl(x + w - 2, y + 1, hh - 2, WM)
    tb(-1, 118, 72, 7)
    tb(-1, 80, 6, 112)
    tb(66, 118, 6, 74)
    tb(X1 - 6, 80, 6, 40)
    for bx in (8, 30, 52):
        bolt(cv, bx, 120)
    # ---------------- loft: window with lamp light, sign
    cv.rect(10, 88, 22, 22, K); cv.rect(11, 89, 20, 20, WL); cv.hl(11, 89, 20, WC)
    cv.rect(13, 91, 16, 16, K)
    cv.rect(14, 92, 6, 6, BR); cv.rect(22, 92, 6, 6, BR); cv.rect(14, 100, 6, 6, BR); cv.rect(22, 100, 6, 6, BR)
    cv.rect(14, 92, 6, 2, SUN); cv.rect(22, 92, 6, 2, SUN); cv.px(14, 100, SUN); cv.px(22, 100, SUN)
    cv.rect(8, 108, 26, 7, K); cv.rect(9, 109, 24, 5, WL); cv.hl(9, 109, 24, WC); cv.hl(9, 113, 24, WM)
    for i, c in ((11, RL), (17, SUN), (23, RL), (28, SUN)):
        cv.vl(i + 1, 105, 4, GM); cv.px(i, 106, GL); cv.px(i + 2, 107, GL)
        cv.rect(i, 102, 3, 3, c); cv.px(i + 1, 103, BR); cv.px(i, 101, K) if False else None
    cv.vl(44, 86, 4, SM); cv.vl(70, 86, 4, SM)
    sign(cv, 42, 90, 'MILL', arrow=0)
    cv.rect(41, 89, 23, 13, K)
    sign(cv, 41, 90, 'MILL', arrow=0)
    cv.px(46, 88, SM); cv.px(58, 88, SM); cv.vl(46, 84, 5, SM); cv.vl(58, 84, 5, SM)
    cv.rect(0, 80, 100, 2, K)                                          # eave shadow
    # ---------------- the saw bay
    cv.rect(5, 125, 61, 67, K)
    for x in range(12, 66, 12):
        cv.vl(x, 126, 16 + (x * 7) % 9, WD)
    lantern(cv, 52, 127, lantern_f)
    cv.vl(55, 125, 2, SM)
    # table / carriage: wood bench with a steel rail and a red painted apron
    saw_blade(cv, 30, 166, 22, blade_a, 12)
    cv.rect(5, 170, 61, 22, K)
    cv.hl(5, 171, 61, SL); cv.hl(5, 172, 61, SM); cv.hl(5, 173, 61, SD)
    cv.rect(5, 175, 61, 5, WL); cv.hl(5, 175, 61, WC); cv.hl(5, 179, 61, WM)
    cv.rect(5, 181, 61, 9, RL); cv.hl(5, 189, 61, RD); cv.hl(5, 181, 61, RL)
    for x in range(9, 64, 8):
        cv.px(x, 183, BL); cv.px(x, 187, BL)
    cv.rect(24, 182, 13, 7, K); text(cv, 26, 183, '01', BL)
    for x in (16, 44):
        cv.vl(x, 175, 5, K)
    saw_guard(cv, 30, 163, 25)
    cv.rect(5, 164, 6, 6, K); cv.rect(49, 164, 7, 6, K); cv.vl(7, 164, 6, WL); cv.vl(8, 164, 6, WM); cv.vl(51, 164, 6, WL); cv.vl(52, 164, 6, WM)
    # the log on the carriage, fed into the blade from the right
    cv.art(45, 161, [
        '..kkkkkkkkkkkkkkkkkkkkk',
        '.kcckllllllllllllllllll',
        'kcllckllmllllllmmllllll',
        'kclcckmmmmmdmmmmmmmdmmm',
        'kclcckmmmmmmmmdmmmmmmmm',
        'kclcckmmmmmmmmdmmmmmmmm',
        'kcllckmmdmmmmmmdmmmmmmd',
        'kcllckmmdmmmmmmdmmmmmmd',
        '.kcckdddddddddddddddddd',
        '..kkkkkkkkkkkkkkkkkkkkk',
    ], LEG)
    for (i, j) in ((42, 160), (40, 163), (43, 157), (38, 159), (41, 166)):   # sawdust
        cv.px(i, j, MUDL)
    tb(66, 118, 6, 74)
    # ---------------- painted machine cabinet beside the bay
    machine_panel(cv, 63, 156, lights, needle)

    # ---------------- the mill race, the flume stub and the wheel
    cv.rect(X1, 192, 54, 32, K)
    for y in range(RACE_Y, 206):
        for x in range(X1 + 1, X1 + 53):
            t = (x + (y - RACE_Y) * 3 + phase * 2) % 16
            c = BM if y > RACE_Y + 7 else (BC if (y == RACE_Y or t in (0, 1, 2, 3, 9)) else BM)
            if y > RACE_Y + 9:
                c = BD
            cv.px(x, y, c)
    for x in range(X1 + 1, X1 + 53):
        t = (x + phase * 2) % 8
        if t in (0, 1, 2):
            cv.px(x, RACE_Y, SL)
        if y and (x + phase) % 16 in (5, 6, 7, 8):
            cv.px(x, RACE_Y + 3, SL)
    cv.rect(X1 + 1, 206, 52, 18, WD)
    for x in range(X1 + 1, X1 + 53, 8):
        cv.vl(x, 206, 18, K)
    cv.hl(X1 + 1, 206, 52, K); cv.hl(X1 + 1, 207, 52, WM)
    # flume stub out of the loft wall (water runs right, onto the wheel)
    cv.rect(X1 - 9, 114, 9, 22, K)                                      # carved wall opening
    flume_seg(cv, X1 - 6, 118, 34, phase=-phase, x_origin=X1 - 6 + 3)
    cv.rect(X1 - 9, 112, 10, 26, K); cv.rect(X1 - 8, 113, 8, 24, WL); cv.vl(X1 - 8, 113, 24, WC); cv.vl(X1 - 1, 113, 24, WM)
    bolt(cv, X1 - 5, 114); bolt(cv, X1 - 5, 134)
    bolt(cv, X1 - 4, 138 - 3) if False else None
    ex = X1 + 28
    cv.vl(ex, 118, 15, K)
    # falling water
    for j in range(0, 22):
        y = 121 + j
        off = min(4, j // 3)
        for i in range(4):
            c = SL if ((j + i * 2 + phase * 3) % 5 < 2) else BC
            cv.px(ex + off + i, y, c)
        cv.px(ex + off + 4, y, BM) if j % 2 else None
    water_wheel(cv, 118, 166, 28, a0)
    # axle bearing: carved bracket on the mill wall
    cv.rect(X1 - 2, 160, 8, 12, K); cv.rect(X1 - 1, 161, 6, 10, WL); cv.vl(X1 - 1, 161, 10, WC); cv.hl(X1 - 1, 170, 6, WM)
    # splash where the wheel meets the race
    for (i, j, c) in ((104, 191, SL), (108, 190, SL), (128, 191, SL), (132, 189, SL), (136, 191, BC), (100, 190, BC),
                      (112, 192, SL), (124, 192, SL)):
        cv.px(i + (phase % 2), j, c)
    # plank kerbs of the race
    for x in (X1 - 1, X1 + 53):
        cv.rect(x - 1, 190, 5, 16, K); cv.rect(x, 191, 3, 14, WL); cv.vl(x + 2, 191, 14, WM)


def crane(cv, x, base, sway=0):
    """rope-and-timber derrick: mast, boom to the right, stay rope, winch with a brass crank"""
    top = base - 108
    post(cv, x, top, 108, 7)
    for j in range(top + 12, base - 60, 20):
        bolt(cv, x + 2, j)
    # feet
    cv.rect(x - 10, base - 4, 27, 4, K); cv.hl(x - 9, base - 3, 25, WL); cv.hl(x - 9, base - 2, 25, WM)
    for d in (-1, 1):
        for k in range(10):
            xx = x + 3 + d * (4 + k)
            cv.px(xx, base - 15 + k, WL if d < 0 else WM); cv.px(xx, base - 16 + k, K); cv.px(xx, base - 14 + k, K)
    # boom: rises to the left (stepped: 1 up per 2 across)
    L = 36
    bx0, by0 = x, top + 38
    tipx, tipy = bx0 - L, by0 - L // 2
    for i in range(L + 1):
        xx = bx0 - i; yy = by0 - i // 2
        cv.px(xx, yy - 1, K); cv.px(xx, yy, WC); cv.px(xx, yy + 1, WL); cv.px(xx, yy + 2, WM); cv.px(xx, yy + 3, K)
    cv.rect(tipx - 2, tipy - 2, 3, 7, K); cv.px(tipx - 1, tipy, BR); cv.px(tipx - 1, tipy + 2, BR)
    cv.rect(x - 1, by0 - 3, 9, 9, K); cv.rect(x, by0 - 2, 7, 7, BR); cv.hl(x, by0 - 2, 7, BL); cv.hl(x, by0 + 4, 7, WM)
    cv.px(x + 3, by0 + 1, K)
    # stay rope from mast top to boom tip
    for i in range(0, L + 1):
        xx = x - i; yy = top + 2 + (i * (tipy - top - 3)) // (L + 1)
        cv.px(xx, yy, MUDL if i % 3 else WM); cv.px(xx, yy + 1, K)
    # mast cap + brass finial
    cv.rect(x - 2, top - 3, 11, 4, K); cv.hl(x - 1, top - 2, 9, WC); cv.hl(x - 1, top - 1, 9, WL)
    cv.rect(x + 2, top - 6, 3, 3, K); cv.px(x + 3, top - 5, BR)
    # hoist rope + block + hook + log
    pulley_block(cv, tipx - 6, tipy + 4)
    rope(cv, tipx - 2 + sway, tipy + 16, 12)
    hook(cv, tipx - 4 + sway, tipy + 27)
    lx, ly = tipx - 18 + sway, tipy + 37
    rope(cv, lx + 7, ly - 5, 6); rope(cv, lx + 24, ly - 5, 6)
    cv.art(lx, ly, [
        '..kkkkkkkkkkkkkkkkkkkkkkkkkkkkk..',
        '.kcckllllllllllllllllllllllllmmk.',
        'kcllckllmllllllmmllllllllmllmmmdk',
        'kclcckmmmmmdmmmmmmmdmmmmmmmdmmddk',
        'kclcckmmmmmmmmdmmmmmmmmdmmmmmmddk',
        'kcllckmmdmmmmmmdmmmmmmdmmmdmmdddk',
        '.kcckddddddddddddddddddddddddddk.',
        '..kkkkkkkkkkkkkkkkkkkkkkkkkkkkk..',
    ], LEG)
    for rx in (lx + 7, lx + 24):
        cv.vl(rx, ly, 8, MUDL); cv.vl(rx + 1, ly, 8, WM)
    # winch on the mast: blue painted plate, rope drum, brass crank with a red knob
    wy = base - 62
    cv.rect(x - 4, wy, 15, 14, K)
    cv.rect(x - 3, wy + 1, 13, 12, BM); cv.hl(x - 3, wy + 1, 13, BC); cv.hl(x - 3, wy + 12, 13, BD)
    cv.rect(x - 1, wy + 3, 9, 8, K)
    for j in range(4, 10):
        cv.hl(x, wy + j, 7, MUDL if j % 2 else WM)
    cv.px(x - 2, wy + 2, BL); cv.px(x + 8, wy + 2, BL); cv.px(x - 2, wy + 11, BL); cv.px(x + 8, wy + 11, BL)
    cv.rect(x + 10, wy + 5, 6, 3, K); cv.hl(x + 10, wy + 6, 5, BR)
    cv.rect(x + 14, wy + 5, 3, 9, K); cv.vl(x + 15, wy + 6, 7, BR); cv.px(x + 15, wy + 6, BL)
    cv.rect(x + 13, wy + 12, 5, 4, K); cv.hl(x + 14, wy + 13, 3, RL); cv.hl(x + 14, wy + 14, 3, RD)
    # the rope runs up the mast from the drum
    rope(cv, x + 3, top + 44, wy - top - 44)


def build(step=0, sprites=True):
    cv = Cv(256, 224, K)
    sky(cv)
    treeline(cv)
    a0 = 0.1 + step * (2 * math.pi / 8) / 8
    yard_ground(cv, 0, 256, 192, 32)
    mill(cv, a0=a0, blade_a=0.2 - step * (2 * math.pi / 12) / 4, lights=[1, 1, 3, 3, 7, 7, 5, 5][step % 8],
         needle=[1, 2, 2, 3, 3, 2, 2, 1][step % 8], lantern_f=[0, 0, 1, 0, 2, 0, 0, 1][step % 8], phase=step * 2)
    # ---- the felling yard
    crane(cv, 216, 192)
    lumber_stack(cv, 213, 158, cols=3, rows=5)
    brass_tag(cv, 214, 104, '24')
    sawhorse(cv, 168, 178, 24)
    x, y, w = 166, 174, 28
    cv.rect(x, y, w, 5, K); cv.hl(x + 1, y + 1, w - 2, WC); cv.hl(x + 1, y + 2, w - 2, WL); cv.hl(x + 1, y + 3, w - 2, WM)
    stump(cv, 194, 181, 16, 12, 'sapling')
    if sprites:
        mm = frame(os.path.join(FR, 'Megaman_v2', 'stand.png'), 0, 48, 48)
        cv.paste(mm, 134, 144)
    return cv


if __name__ == '__main__':
    cv = build()
    cv.save('mill.png')
    if len(sys.argv) > 1:
        cv.im.resize((1024, 896), Image.NEAREST).save(os.path.join(OUT, 'passes', 'mill_p%s.png' % sys.argv[1]))
