"""The four mockups of structures_v2: room14 S1-S3, room14 S6, mother_room, room15 (layout2 geometry).
python3 rooms.py [tag]   -> mockups/<room>_2x.png, _4x.png, _debug_2x.png, _grid_4x.png and grids/<room>.md"""
import os, sys
sys.dont_write_bytecode = True
from scene import *
import importlib.util
_s = importlib.util.spec_from_file_location('tb_screens', os.path.join(ART, 'theme_bridge', 'scripts', 'screens.py'))
tbs = importlib.util.module_from_spec(_s); _s.loader.exec_module(tbs)

LAY = open(os.path.join(ART, '..', 'layout2', 'layout.txt')).read()


def rows_of(room):
    return LAY.split('=== ' + room)[1].split('\n')[1:15]


def trunk(R, c, r0, r1, base=True, top=False, swap=None):
    """Anokolisa trunk on columns c, c+1 (scenery: no body). swap: {row: (left tile image, right tile image)}."""
    for r in range(r0, r1 + 1):
        a, b = (18, 19) if (base and r == r1) else (8, 9) if (top and r == r0) else (13, 14)
        l, rt = sw(a), sw(b)
        if swap and r in swap:
            l = swap[r][0] or l; rt = swap[r][1] or rt
        R.tile(l, c, r, 'background'); R.tile(rt, c + 1, r, 'background')


def canopy(R, tx, rows=3, room='room13'):
    R.stamp(px.live(room, tx, 0, R.w, rows, background=False), 0, 0, 'background')


def gate(R, c):
    g = game('Gates/standard/closed.png').resize((32, 48), Image.NEAREST)
    R.stamp(g, c * 16, 9 * 16, 'entity')


def log(R, c, r_surface):
    R.stamp(draft('bayou_r1/1x/Specials1/SinkingLog/log.png'), c * 16, r_surface * 16 - 4, 'moving')
    R.stamp(recolor(draft('bayou_r1/1x/Specials1/SinkingLog/ripple.png', (0, 0, 48, 4)), MUDMAP), c * 16, r_surface * 16 + 2, 'mud')


def pad(R, c, r_surface, i=0):
    R.stamp(tbs.lily(i % 2), c * 16, r_surface * 16 + 2 - 16, 'bounce')


def pod_s(on=True, bird=True):
    """A compact nest pod (16 x 20): theme_bridge's pod, one tile wide, for a perch end or a catwalk."""
    t = new(16, 20)
    rect(t, 0, 0, 16, 18, 'k'); rect(t, 1, 1, 14, 16, 'Y'); hl(t, 1, 1, 14, 'w'); vl(t, 1, 1, 16, 'w'); vl(t, 14, 2, 15, 'o'); hl(t, 2, 16, 13, 'o')
    rect(t, 3, 3, 10, 2, 'k'); hl(t, 4, 3, 8, 'L' if on else 'T'); hl(t, 4, 4, 8, 'T' if on else 't')
    rect(t, 3, 6, 10, 9, 'k')
    for x in range(4, 12): px.px(t, x, 13, 'n' if x % 3 == 0 else 'm'); px.px(t, x, 14, 'm' if x % 4 else 'd')
    if bird:
        b = game('Enemies1/MockingByte/sleep.png').crop((4, 8, 14, 16)); put(t, b, 3, 6)
    rect(t, 2, 18, 12, 2, 'k'); hl(t, 3, 18, 10, 'm'); hl(t, 3, 19, 10, 'd')
    return t


def facade(R, c, r, size, layer='bg'):
    """A background building, top left at (c, r). small 3x3, medium 4x4, large 8x6."""
    G = {'small': ['bg_roof_l bg_roof_m bg_roof_r', 'bg_wall_l back_win bg_wall_r', 'bg_base_l bg_base bg_base_r'],
         'medium': ['bg_roof_l bg_roof_m bg_roof_m bg_roof_r', 'bg_wall_l back_win back bg_wall_r', 'bg_wall_l bg_door_t back_win bg_wall_r',
                    'bg_base_l bg_door_b bg_base bg_base_r'],
         'large': ['bg_saw_a bg_saw_b bg_saw_a bg_saw_b bg_saw_a bg_saw_b bg_saw_a bg_saw_b',
                   'bg_wall_l back_win back back back back back_win bg_wall_r',
                   'bg_wall_l back back bg_emblem_tl bg_emblem_tr back back bg_wall_r',
                   'bg_wall_l back back bg_emblem_bl bg_emblem_br back back bg_wall_r',
                   'bg_wall_l bg_door_t back back_win back_win back bg_door_t bg_wall_r',
                   'bg_base_l bg_door_b bg_base bg_base bg_base bg_base bg_door_b bg_base_r']}[size]
    for j, ln in enumerate(G): R.row(layer, c, r + j, ln)


def far_walk(R, c0, c1, r, stilts, foot):
    """A far walkway (background) on stilts. foot: {col: (bottom row, piece)}."""
    for c in range(c0, c1 + 1): R.put('bg', c, r, 'bg_deck_l' if c == c0 else 'bg_deck_r' if c == c1 else 'bg_deck_m')
    for c in stilts:
        br, piece = foot[c]
        for rr in range(r + 1, br + 1):
            R.put('bg', c, rr, 'stilt_cap' if rr == r + 1 else piece if rr == br else 'stilt_band' if (rr - r) % 3 == 0 else 'stilt')


def floor_course(R, cols, r):
    for c in cols: R.put('play', c, r, 'ph')


# ====================================================================== room14, S1-S3
def s13():
    R = Room('room14_s1-3', 56, c0=0, title='room14 (the bayou), sections S1 mud, S2 sinking logs, S3 lily pads: columns 0-55').load(rows_of('room14'))
    X = {k for k, v in R.coll.items() if v == 'X'}
    gatehouse = {(c, r) for c in (0, 1) for r in range(0, 9)}
    sill = {(c, r) for c in (0, 1) for r in (12, 13)}
    crib = {(c, r) for (c, r) in X if 23 <= c <= 41 and r >= 11}
    R.earth = X - gatehouse - sill - crib
    R.mass(gatehouse, hung=True); R.mass(sill, top='deck', body='ph'); R.mass(crib, top='deck', body='ph')
    # the gatehouse over the room13 gate: emblem, window, way plate, lamp
    R.row('play', 0, 1, 'emblem_tl emblem_tr'); R.row('play', 0, 2, 'emblem_bl emblem_br'); R.row('play', 0, 3, 'pvb pvb_r')
    R.row('play', 0, 5, 'win_s pv_r'); R.row('play', 0, 6, 'pvb pvb_r'); R.row('play', 0, 7, 'way_r pv_r'); R.row('play', 0, 8, 'soffit_lamp soffit_r')
    R.put('play', 1, 12, 'deck_r')
    # the log pond's cribs
    R.put('play', 24, 11, 'deck_clamp'); R.put('play', 39, 11, 'deck_clamp'); R.put('play', 24, 12, 'biglog'); R.put('play', 39, 12, 'biglog')
    for c in (30, 33): R.put('play', c, 13, 'deck_clamp')
    # background: the lych gate over the first bank, the far walkway with a booth, the mill and a workshop
    R.row('bg', 11, 4, 'bg_roof_l bg_roof_m bg_roof_m bg_roof_r'); R.row('bg', 11, 5, 'bg_deck_l bg_deck_m bg_deck_m bg_deck_r')
    R.col('bg', 11, 6, 'stilt_cap stilt stilt_band stilt stilt stilt_base'); R.col('bg', 14, 6, 'stilt_cap stilt stilt_band stilt stilt_base')
    far_walk(R, 16, 41, 7, (18, 22, 26, 30, 34, 38), {18: (10, 'stilt_mud'), 22: (10, 'stilt_mud'), 26: (10, 'stilt_mud'), 30: (10, 'stilt_mud'),
                                                      34: (10, 'stilt_mud'), 38: (10, 'stilt_base')})
    for c in range(17, 41): R.put('bg', c, 6, 'bgrail_m')
    facade(R, 17, 4, 'small'); facade(R, 27, 1, 'large'); facade(R, 36, 3, 'medium')
    R.col('bg', 40, 4, 'bg_tank_t bg_tank_m bg_tank_b')
    R.put('bg', 16, 6, 'bgrail_l'); R.put('bg', 41, 6, 'bgrail_r')
    for c in (20, 21, 22, 23, 24, 25, 26): R.put('bg', c, 6, 'bgrail_m')
    # S3 secret: a one-way catwalk hung from the canopy
    R.row('play', 46, 7, 'ow_l ow_m ow_r')
    for c in (46, 48):
        for r in range(3, 7): R.put('bg', c, r, 'hang')
    # foreground posts
    for c, rb, foot in ((5, 11, True), (21, 11, False)):          # clear of the landing banks; the second stands in the mud
        R.put('fg', c, 3, 'fg_node'); R.put('fg', c - 1, 3, 'fg_beam'); R.put('fg', c + 1, 3, 'fg_beam')
        for r in range(4, rb): R.put('fg', c, r, 'fg_post_band' if r == 7 else 'fg_post')
        if foot: R.put('fg', c, rb, 'fg_post_base')
    # ---- draw
    R.backdrop(24); R.layer('bg'); R.layer('bg2')
    trunk(R, 6, 0, 11); trunk(R, 43, 0, 10); trunk(R, 54, 0, 10)
    R.draw_earth(3); R.layer('play'); R.layer('trim')
    gate(R, -1)
    m = mm('stand'); R.stamp(m, 3 * 16 - 16, px.on_ground(m, 192), 'entity')
    m = mm('run', 1); R.stamp(m, 18 * 16 - 16, px.on_ground(m, 188), 'entity')
    R.draw_mud()
    log(R, 27, 11); log(R, 32, 11)
    for i, c in enumerate((43, 46, 49, 52)): pad(R, c, 11, i)
    m = mm('jump'); R.stamp(m, 30 * 16 - 8, 172 - 44, 'entity')
    m = mm('jump'); R.stamp(m, 49 * 16 - 8, 104, 'entity')
    R.stamp(game('Items1/HealthBulb/large.png').crop((8, 16, 24, 32)), 47 * 16, 6 * 16, 'entity')
    R.stamp(game('Enemies1/Bat/Hang.png').crop((0, 0, 32, 32)), 32 * 16 - 8, 3 * 16 - 8, 'entity')
    R.layer('fg')
    canopy(R, 30, 3, 'room1')
    return R


# ====================================================================== room14, S6
def s6():
    c0 = 82
    R = Room('room14_s6', 36, c0=c0, title='room14 (the bayou), section S6 "the MockingBytes return" with the end of S5 and the start of S7: columns 82-117').load(rows_of('room14'))
    L = lambda c: c - c0
    X = {k for k, v in R.coll.items() if v == 'X'}
    house = {(L(c), r) for c in range(84, 91) for r in range(5, 10)}
    stump = {(L(116), 8), (L(116), 9)}
    R.earth = X - house - stump
    R.mass(house); R.mass(stump)
    R.row('play', L(84), 6, 'pv_l win_tl win_tr pv cha chb pv_r'); R.row('play', L(84), 7, 'pv_l win_bl win_br pv cha chb pv_r')
    R.row('play', L(84), 8, 'pvb_l pvb pvb pvb pvb pvb pvb_r'); R.put('play', L(87), 9, 'vent')
    R.put('play', L(89), 9, 'emblem_s')
    # the canopy path: a one-way catwalk hung on rods, the hard-mode pod on it
    R.row('play', L(105), 3, 'ow_l ow_m ow_m ow_m ow_m ow_m ow_m ow_m ow_r')
    for c in (105, 109, 113):
        for r in range(0, 3): R.put('bg', L(c), r, 'hang')
    # background: a stilt house in the pond, a far walkway
    far_walk(R, L(94), L(101), 7, (L(95), L(100)), {L(95): (9, 'stilt_mud'), L(100): (9, 'stilt_mud')})
    facade(R, L(96), 3, 'medium'); R.col('bg', L(100), 4, 'bg_tank_t bg_tank_m bg_tank_b')
    R.put('bg', L(94), 6, 'bgrail_l'); R.put('bg', L(95), 6, 'bgrail_m'); R.put('bg', L(101), 6, 'bgrail_r')
    # ---- draw
    R.backdrop(180); R.layer('bg'); R.layer('bg2')
    trunk(R, L(91), 3, 9, top=True)
    trunk(R, L(106), 0, 9, swap={2: (tree('join_l_over'), None)})
    for c, nm in ((105, 'branch_run'), (104, 'branch_vine'), (103, 'branch_end_over')): R.tile(tree(nm), L(c), 2, 'background')
    R.draw_earth(5); R.layer('play'); R.layer('trim')
    # S5's vine on the pump house wall (wall anchor), S6's vine under the limb (branch anchor)
    R.tile(tree('anchor_r'), L(84), 5, 'background')
    R.vines = set()
    for i, p in enumerate(('top_wall_r', 'm1', 'm3', 'm2', 'bot')): R.tile(vinepiece(p), L(83), 5 + i, 'climb'); R.vines.add((L(83), 5 + i))
    for i, p in enumerate(('top', 'm1', 'm3', 'm2', 'm5', 'bot')): R.tile(vinepiece(p), L(104), 3 + i, 'climb'); R.vines.add((L(104), 3 + i))
    R.stamp(tb.collar(True), L(91) * 16, 3 * 16 + 4, 'background')
    R.stamp(tb.pod(True, tb.bird_asleep()), L(91) * 16, 16 + 6, 'entity')
    R.stamp(pod_s(True, True), L(112) * 16, 3 * 16 - 20, 'entity')
    R.stamp(game('Items1/HealthBulb/large.png').crop((8, 16, 24, 32)), L(109) * 16, 2 * 16, 'entity')
    m = mm('stand_shoot'); R.stamp(m, L(88) * 16 - 16, px.on_ground(m, 80), 'entity')
    m = mm('climb'); R.stamp(m, L(104) * 16 - 16, 6 * 16 - 14, 'entity')
    hv = game('Enemies1/MockingByte/hover.png').crop((0, 0, 24, 24)); R.stamp(hv, L(97) * 16, 4 * 16, 'entity')
    R.draw_mud()
    log(R, L(93), 10); log(R, L(101), 10); log(R, L(110), 10); pad(R, L(98), 10)
    R.layer('fg')
    canopy(R, 72, 2, 'room1')
    return R


# ====================================================================== mother_room
def mother():
    R = Room('mother_room', 16, title='mother_room: the Mother MockingByte arena (16 x 14)').load(rows_of('mother_room'))
    P = lambda c, r, n: R.put('play', c, r, n)
    R.row('play', 0, 0, 'ar_corner_tl ar_top ar_top ar_top ar_top ar_top ar_top crest_l crest_r ar_top ar_top ar_top ar_top ar_top ar_top ar_corner_tr')
    for r in range(1, 8): P(0, r, 'ar_wall_l'); P(15, r, 'ar_wall_r')
    P(0, 8, 'ar_gate_l'); P(15, 8, 'ar_gate_r')
    for c in range(16): P(c, 12, 'deck_clamp' if c in (4, 11) else 'deck_m'); P(c, 13, 'post_mid' if c in (4, 11) else 'ph' if c in (0, 15) else 'biglog')
    R.row('play', 1, 9, 'ow_wall_l ow_m ow_r'); R.row('play', 12, 9, 'ow_l ow_m ow_wall_r')
    # background: the station's back wall with open bays, the nest cradle on hangers, the dim emblem
    for r in range(1, 12):
        for c in range(1, 15):
            nm = 'back_post' if c in (4, 11) else 'back_rail' if r == 8 else 'back_h' if r > 8 else 'back'
            if c in (2, 3, 12, 13) and 3 <= r <= 6: nm = None
            if nm: R.put('bg', c, r, nm)
    for c in (1, 14): R.put('bg', c, 4, 'back_win')
    R.row('bg', 7, 6, 'bg_emblem_tl bg_emblem_tr'); R.row('bg', 7, 7, 'bg_emblem_bl bg_emblem_br')
    R.row('bg2', 5, 4, 'bg_deck_l bg_deck_m bg_deck_m bg_deck_m bg_deck_m bg_deck_r')
    for c in (5, 10): R.col('bg2', c, 1, 'hang_top hang hang')
    for c in (3, 12): R.col('bg2', c, 10, 'strut strut_base')
    R.put('trim', 2, 1, 'lamp_hang'); R.put('trim', 13, 1, 'lamp_hang')
    R.backdrop(300); R.layer('bg'); R.layer('bg2'); R.layer('play'); R.layer('trim')
    gate(R, -1); gate(R, 15)
    B = 4 * 16 + 6
    R.stamp(draft('mother_r2/1x/great_nest.png'), 96, B - 22, 'entity')
    mo = draft('mother_r2/1x/mother_perch_idle.png', (0, 0, 64, 64)); R.stamp(mo, 96, px.on_ground(mo, B - 12), 'entity')
    R.stamp(draft('mother_r2/1x/great_nest_lip.png'), 96, B - 6, 'entity')
    R.stamp(pod_s(True, True), 16, 9 * 16 - 20, 'entity'); R.stamp(pod_s(False, False), 14 * 16, 9 * 16 - 20, 'entity')
    R.stamp(draft('mother_r2/1x/poop_puddle_full.png', (0, 0, 48, 12)), 6 * 16, 192 - 12, 'entity')
    m = mm('stand_shoot'); R.stamp(m, 3 * 16, px.on_ground(m, 192), 'entity')
    m = px.flip(mm('jump')); R.stamp(m, 12 * 16 - 8, 9 * 16 - 40, 'entity')
    R.layer('fg')
    return R


# ====================================================================== room15
def hall():
    R = Room('room15', 16, title='room15: the pre-boss hall into the felling yard (16 x 14)').load(rows_of('room15'))
    add = [(10, 2), (11, 2), (12, 2), (13, 2), (10, 3)]
    R.change(add, 'X', 'room15: 5 solid cells added for the sign gantry (cols 10-13 row 2, col 10 row 3), 8 tiles above the floor')
    X = {k for k, v in R.coll.items() if v == 'X'}
    top = {(c, r) for (c, r) in X if r <= 8} - set(add)
    R.mass(top, hung=True)
    for c in range(16): R.put('play', c, 12, 'deck_clamp' if c in (4, 12) else 'deck_check' if c in (8, 9) else 'deck_m'); R.put('play', c, 13, 'post_mid' if c in (4, 12) else 'ph' if c in (0, 15) else 'biglog')
    R.row('play', 10, 2, 'node sign_l sign_m sign_r'); R.put('play', 10, 3, 'post_pend'); R.put('play', 14, 2, 'node')
    R.row('play', 14, 4, 'emblem_tl emblem_tr'); R.row('play', 14, 5, 'emblem_bl emblem_br'); R.row('play', 14, 6, 'pvb_l pvb')
    R.row('play', 14, 7, 'way_r pv'); R.row('play', 14, 8, 'soffit_l soffit_lamp')
    R.row('play', 0, 4, 'pv win_s'); R.row('play', 0, 6, 'pvb pvb_r'); R.row('play', 0, 7, 'pv way_r'); R.row('play', 0, 8, 'soffit_lamp soffit_r')
    for c in (4, 9): R.put('play', c, 0, 'soffit_lamp')
    # background: the hall's back wall, two open bays on the sunset yard, log racks, the checkpoint beacon
    for r in range(1, 12):
        for c in range(1 if r > 8 else 2, 15 if r > 8 else 14):
            nm = 'back_post' if c in (4, 8, 12) else 'back_rail' if r == 8 else 'back_h' if r > 8 else 'back'
            if c in (5, 6, 7, 9, 10, 11) and 4 <= r <= 7: nm = None
            if (c, r) in R.L['play']: nm = None
            if nm: R.put('bg', c, r, nm)
    R.put('bg', 2, 5, 'back_win'); R.put('bg', 13, 5, 'back_win')
    for c in (2, 3): R.col('bg2', c, 10, 'bg_logs bg_logs')
    R.put('bg2', 13, 11, 'bg_logs')
    R.col('bg2', 7, 10, 'check_t check_b'); R.col('bg2', 10, 10, 'check_t check_b')
    R.put('trim', 6, 1, 'lamp_hang'); R.put('trim', 2, 1, 'lamp_hang')
    R.put('trim', 9, 3, 'brace_l') if False else None
    sk = new(256, 224, 'k'); tbs.sky(sk); R.im.paste(sk.crop((0, 0, 256, 188)), (0, 36))
    R.layer('bg'); R.layer('bg2'); R.layer('play'); R.layer('trim')
    gate(R, -1); gate(R, 15)
    m = mm('stand'); R.stamp(m, 8 * 16 - 16, px.on_ground(m, 192), 'entity')
    R.layer('fg')
    return R


ROOMS = (s13, s6, mother, hall)

if __name__ == '__main__':
    tag = sys.argv[1] if len(sys.argv) > 1 else None
    folder = os.path.join(OUT, 'mockups')
    for fn in ROOMS:
        R = fn(); save(R, folder)
        if tag: R.flat().convert('RGB').resize((R.w * 32, R.h * 32), Image.NEAREST).save(os.path.join(OUT, 'passes', '%s_%s.png' % (tag, R.name)))
        print(R.name, len(R.L['play']), 'play tiles')
