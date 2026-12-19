"""The four mockups of structures_v3: room14 S1-S3, room14 S6, mother_room, room15 (layout2 geometry), every piece
from kit v3 (no stand-ins but the entity drafts), every room under the canopy, the tree-power story drawn.
python3 rooms.py [tag]   -> mockups/<room>_2x.png, _4x.png, _debug_2x.png, _grid_4x.png and grids/<room>.md
Each room function takes t (ms) for the ambient animation: mud (0.1 s frames, as Water.kt), generator meters (0.6 s
steps), the vine's idle breeze (vine_r4), the Mother's perch idle (mother_r2, 0.3 s). Characters do not move."""
import os, sys
sys.dont_write_bytecode = True
from scene import *

LAY = open(os.path.join(ART, '..', 'layout2', 'layout.txt')).read()


def rows_of(room): return LAY.split('=== ' + room)[1].split('\n')[1:15]


def trunk(R, c, r0, r1, layer='bg', base=True, top=False, straps=()):
    """A kit trunk on columns c, c+1 (scenery: no body, one tone darker than every solid)."""
    for r in range(r0, r1 + 1):
        k = 'base' if (base and r == r1) else 'top' if (top and r == r0) else 'strap' if r in straps else ''
        R.put(layer, c, r, 'trunk_%sl' % (k + '_' if k else '')); R.put(layer, c + 1, r, 'trunk_%sr' % (k + '_' if k else ''))


def generator(R, c, r, layer='bg', up=False, right=False):
    R.row(layer, c, r, 'gen_tl ' + ('gen_tr_up' if up else 'gen_tr')); R.row(layer, c, r + 1, 'gen_bl ' + ('gen_br_on' if right else 'gen_br'))


def canopy(R, mass=1, cols=None, layer='can', fringe=2, r0=0):
    for c in (cols if cols is not None else range(R.w)):
        g = 'ab'[(c + R.c0) % 2]
        for j in range(mass): R.put(layer, c, r0 + j, 'can_%d%s' % ((3 - mass + j) % 3, g))
        for j in range(fringe): R.put(layer, c, r0 + mass + j, 'can_f%d%s' % (j, g))


def gate(R, c):
    g = game('Gates/standard/closed.png').resize((32, 48), Image.NEAREST)
    R.stamp(g, c * 16, 9 * 16, 'entity')


def log(R, c, r_surface):
    R.stamp(draft('bayou_r1/1x/Specials1/SinkingLog/log.png'), c * 16, r_surface * 16 - 4, 'moving')
    R.stamp(draft('bayou_r1/1x/Specials1/SinkingLog/ripple.png', (0, 0, 48, 4)), c * 16, r_surface * 16 + 3, 'mud')


def pad(R, c, r_surface, i=0):
    p = Image.open(os.path.join(OUT, 'LilyPad', 'still.png')).convert('RGBA').crop(((i % 2) * 32, 0, (i % 2) * 32 + 32, 16))
    R.stamp(p, c * 16, r_surface * 16 + 3 - 16, 'bounce')


def bird_in(R, c, r):
    """A sleeping MockingByte in the hole of a pod tile at (c, r)."""
    b = game('Enemies1/MockingByte/sleep.png').crop((4, 9, 14, 14)); R.stamp(b, c * 16 + 3, r * 16 + 7, 'entity')


def building(R, c, r, rows, layer='bg'):
    for j, ln in enumerate(rows): R.row(layer, c, r + j, ln)


def far_walk(R, c0, c1, r, stilts, foot):
    for c in range(c0, c1 + 1): R.put('bg', c, r, 'bg_deck_l' if c == c0 else 'bg_deck_r' if c == c1 else 'bg_deck_m')
    for c in stilts:
        br, piece = foot[c]
        for rr in range(r + 1, br + 1):
            R.put('bg', c, rr, 'stilt_cap' if rr == r + 1 else piece if rr == br else 'stilt_band' if (rr - r) % 3 == 0 else 'stilt')


def vine(R, c, r0, pieces):
    R.vines = getattr(R, 'vines', set())
    for i, p in enumerate(pieces): R.tile(vinepiece(p, R.t), c, r0 + i, 'climb'); R.vines.add((c, r0 + i))


# ====================================================================== room14, S1-S3
def s13(t=0):
    R = Room('room14_s1-3', 56, c0=0, title='room14 (the bayou), sections S1 mud, S2 sinking logs, S3 lily pads: columns 0-55', t=t).load(rows_of('room14'))
    X = {k for k, v in R.coll.items() if v == 'X'}
    gatehouse = {(c, r) for c in (0, 1) for r in range(0, 9)}
    sill = {(c, r) for c in (0, 1) for r in (12, 13)}
    crib = {(c, r) for (c, r) in X if 23 <= c <= 41 and r >= 11}
    R.earth = X - gatehouse - sill - crib
    R.mass(gatehouse, hung=True); R.mass(sill, top='deck', body='ph'); R.mass(crib, top='deck', body='ph')
    R.row('play', 0, 1, 'emblem_tl emblem_tr'); R.row('play', 0, 2, 'emblem_bl emblem_br'); R.row('play', 0, 3, 'pvb pvb_r')
    R.row('play', 0, 5, 'win_s pv_r'); R.row('play', 0, 6, 'pvb pvb_r'); R.row('play', 0, 7, 'way_r pv_r'); R.row('play', 0, 8, 'soffit_lamp soffit_r')
    R.put('play', 1, 12, 'deck_r')
    R.put('play', 24, 11, 'deck_clamp'); R.put('play', 39, 11, 'deck_clamp'); R.put('play', 24, 12, 'biglog'); R.put('play', 39, 12, 'biglog')
    for c in (30, 33): R.put('play', c, 13, 'deck_clamp')
    # ---- the generator tree beside the gatehouse: its meter, one cable-vine into the gate lamp's wall, one up into the canopy
    trunk(R, 3, 0, 11, straps=(4, 9)); generator(R, 3, 6, up=True)
    R.col('bg2', 4, 3, 'tray_v tray_v tray_v'); R.put('bg2', 3, 8, 'plug_dl'); R.put('trim', 1, 8, 'wsock_r')
    # ---- background: a roofed gate over the first bank, the far walkway with a booth, the mill and a workshop
    R.row('bg', 11, 4, 'bg_roof_l bg_roof_m bg_roof_m bg_roof_r'); R.row('bg', 11, 5, 'bg_deck_l bg_deck_m bg_deck_m bg_deck_r')
    R.col('bg', 11, 6, 'stilt_cap stilt stilt_band stilt stilt stilt_base'); R.col('bg', 14, 6, 'stilt_cap stilt stilt_band stilt stilt_base')
    far_walk(R, 16, 41, 7, (18, 22, 26, 30, 34, 38), {18: (10, 'stilt_mud'), 22: (10, 'stilt_mud'), 26: (10, 'stilt_mud'), 30: (10, 'stilt_mud'),
                                                      34: (10, 'stilt_mud'), 38: (10, 'stilt_base')})
    for c in range(16, 42): R.put('bg', c, 6, 'bgrail_l' if c == 16 else 'bgrail_r' if c == 41 else 'bgrail_m')
    building(R, 17, 4, ['bg_pk_l bg_pk_r', 'bg_wall_sh_l bg_wall_sh_r', 'bg_base_l bg_base_r'])                        # booth
    building(R, 27, 2, ['. . bg_up_a bg_up_b bg_dn_a bg_dn_b . .',                                                    # the mill
                        'bg_roof_l bg_roof_m bg_wall_sh_l bg_emblem_tl bg_emblem_tr bg_wall_sh_r bg_roof_m bg_roof_r',
                        'bg_wall_sh_l back_sh bg_wall_l bg_emblem_bl bg_emblem_br bg_wall_r back_sh bg_wall_sh_r',
                        'bg_wall_l back_win_lit bg_wall_l bg_gdoor_tl bg_gdoor_tr bg_wall_r back_win_lit bg_wall_r',
                        'bg_base_l bg_base bg_base_l bg_gdoor_bl bg_gdoor_br bg_base_r bg_base bg_base_r'])
    building(R, 36, 3, ['bg_up_a bg_up_b bg_dn_a bg_dn_b', 'bg_wall_l back_win_lit back_win bg_wall_r',               # workshop
                        'bg_wall_l bg_gdoor_tl bg_gdoor_tr bg_wall_r', 'bg_base_l bg_gdoor_bl bg_gdoor_br bg_base_r'])
    R.col('bg', 40, 4, 'bg_tank_t bg_tank_m bg_tank_b')
    # the cable-vines drop out of the canopy to each building and plug in; lamps hang on theirs
    for c, r1 in ((16, 5), (26, 5), (35, 4)):
        for r in range(3, r1): R.put('bg2', c, r, 'tray_v')
        R.put('bg2', c, r1, 'plug_dr'); R.put('bg2', c + 1, r1, 'sock_l')
    for c in (9, 22, 51): R.put('trim', c, 3, 'lamp_cord')
    # S3 secret: a one-way catwalk hung from the canopy
    R.row('play', 46, 7, 'ow_l ow_m ow_r')
    for c in (46, 48):
        for r in range(3, 7): R.put('bg', c, r, 'hang')
    trunk(R, 43, 0, 10); trunk(R, 54, 0, 10)
    for c, rb, foot in ((8, 12, False), (21, 11, False)):
        R.put('fg', c, 3, 'fg_node'); R.put('fg', c - 1, 3, 'fg_beam'); R.put('fg', c + 1, 3, 'fg_beam')
        for r in range(4, rb): R.put('fg', c, r, 'fg_post_band' if r == 7 else 'fg_post')
    canopy(R, 1, range(2, 56))
    # ---- draw
    R.backdrop(24); R.layer('far'); R.layer('bg'); R.layer('bg2')
    R.draw_earth(3); R.layer('play'); R.layer('trim')
    gate(R, -1)
    m = mm('stand'); R.sprite(m, 6 * 16 - 16, px.on_ground(m, 192))
    m = mm('run', 1); R.sprite(m, 18 * 16 - 16, px.on_ground(m, 192), wade=True)
    R.draw_mud()
    log(R, 27, 11); log(R, 32, 11)
    for i, c in enumerate((43, 46, 49, 52)): pad(R, c, 11, i)
    m = mm('jump'); R.sprite(m, 30 * 16 - 8, 172 - 44)
    m = mm('jump'); R.sprite(m, 49 * 16 - 8, 104)
    R.stamp(game('Items1/HealthBulb/large.png').crop((8, 16, 24, 32)), 47 * 16, 6 * 16, 'entity')
    R.stamp(game('Enemies1/Bat/Hang.png').crop((0, 0, 32, 32)), 32 * 16 - 8, 3 * 16 - 8, 'entity')
    R.layer('fg'); R.layer('can')
    return R


# ====================================================================== room14, S6
def s6(t=0):
    c0 = 82
    R = Room('room14_s6', 36, c0=c0, title='room14 (the bayou), section S6 "the MockingBytes return" with the end of S5 and the start of S7: columns 82-117', t=t).load(rows_of('room14'))
    L = lambda c: c - c0
    X = {k for k, v in R.coll.items() if v == 'X'}
    house = {(L(c), r) for c in range(84, 91) for r in range(5, 10)}
    stump = {(L(116), 8), (L(116), 9)}
    R.earth = X - house - stump
    R.mass(house); R.mass(stump)
    # the pump house: window, chevron bay, a shut glass door, a live socket on the side that faces the generator tree
    R.row('play', L(84), 6, 'pv_l win_tl win_tr pv cha chb pv_r'); R.row('play', L(84), 7, 'pv_l win_bl win_br pv cha chb pv_r')
    R.row('play', L(84), 8, 'pv_l pv vent door_tl door_tr emblem_s pv_r'); R.row('play', L(84), 9, 'foot_l foot_m foot_m door2_bl door2_br foot_m foot_r')
    R.put('trim', L(90), 7, 'wsock_r'); R.put('trim', L(84), 8, 'wsock_off')
    # the generator tree (cols 91-92): meter, a cable-vine into the pump house, one up to the nest pod on its top
    trunk(R, L(91), 3, 9, top=True, straps=(4, 8)); generator(R, L(91), 5, up=True)
    R.put('bg2', L(91), 7, 'plug_dl'); R.put('bg2', L(92), 4, 'tray_v')
    # the canopy path: a one-way catwalk hung on rods; the hard-mode pod on it, plugged in from the canopy
    R.row('play', L(105), 3, 'ow_l ow_m ow_m ow_m ow_sup ow_m ow_m ow_m ow_r')
    for c in (105, 109, 113):
        for r in range(0, 3): R.put('bg', L(c), r, 'hang')
    R.put('trim', L(112), 2, 'pod_on'); R.put('bg2', L(112), 1, 'plug_dn'); R.put('bg2', L(112), 0, 'tray_v')
    # the tree with the limb: the climbable vine hangs from its trellis bar; an empty socket waits on the trunk
    trunk(R, L(106), 0, 9)
    R.row('bg', L(103), 2, 'limb_end_l limb_vine limb_root_r')
    R.put('bg2', L(106), 8, 'sock_off')
    # background: a stilt house in the pond
    far_walk(R, L(94), L(101), 7, (L(95), L(100)), {L(95): (9, 'stilt_mud'), L(100): (9, 'stilt_mud')})
    building(R, L(96), 3, ['bg_up_a bg_up_b bg_dn_a bg_dn_b', 'bg_wall_l back_win_lit back_win_lit bg_wall_r',
                           'bg_wall_l bg_gdoor_tl bg_gdoor_tr bg_wall_r', 'bg_base_l bg_gdoor_bl bg_gdoor_br bg_base_r'])
    R.col('bg', L(100), 4, 'bg_tank_t bg_tank_m bg_tank_b')
    R.put('bg', L(94), 6, 'bgrail_l'); R.put('bg', L(95), 6, 'bgrail_m'); R.put('bg', L(101), 6, 'bgrail_r')
    for r in (2, 3): R.put('bg2', L(95), r, 'tray_v')
    R.put('bg2', L(95), 4, 'plug_dr'); R.put('bg2', L(96), 4, 'sock_l')
    R.put('trim', L(102), 2, 'lamp_cord') if False else None
    canopy(R, 1, [c for c in range(R.w) if not (L(91) <= c <= L(92))], fringe=0)
    for c in range(R.w):
        if not (L(91) <= c <= L(92)): R.put('can', c, 1, 'can_f%d' % (0 if c < 9 else 1) + 'ab'[(c + c0) % 2])
    for c in range(0, 9): R.put('can', c, 2, 'can_f1' + 'ab'[(c + c0) % 2])
    # ---- draw
    R.backdrop(180); R.layer('far'); R.layer('bg'); R.layer('bg2')
    R.draw_earth(5); R.layer('play'); R.layer('trim')
    bird_in(R, L(112), 2)
    R.tile(tree('anchor_r'), L(84), 5, 'background')
    vine(R, L(83), 5, ('top_wall_r', 'm1', 'm3', 'm2', 'bot'))
    vine(R, L(104), 3, ('top', 'm1', 'm3', 'm2', 'm5', 'bot'))
    R.stamp(tb.collar(True), L(91) * 16, 3 * 16 + 4, 'background')
    R.stamp(tb.pod(True, tb.bird_asleep()), L(91) * 16, 16 + 6, 'entity')
    R.stamp(game('Items1/HealthBulb/large.png').crop((8, 16, 24, 32)), L(109) * 16, 2 * 16, 'entity')
    m = mm('stand_shoot'); R.sprite(m, L(88) * 16 - 16, px.on_ground(m, 80))
    m = mm('climb'); R.sprite(m, L(104) * 16 - 16, 6 * 16 - 14)
    hv = game('Enemies1/MockingByte/hover.png').crop((0, 0, 24, 24)); R.sprite(hv, L(97) * 16, 4 * 16)
    R.draw_mud()
    log(R, L(93), 10); log(R, L(101), 10); log(R, L(110), 10); pad(R, L(98), 10)
    R.layer('fg'); R.layer('can')
    return R


# ====================================================================== mother_room
def mother(t=0):
    R = Room('mother_room', 16, title='mother_room: the Mother MockingByte arena (16 x 14)', t=t).load(rows_of('mother_room'))
    P = lambda c, r, n: R.put('play', c, r, n)
    R.row('play', 0, 0, 'ar_corner_tl ar_top ar_top ar_top ar_top ar_top ar_top crest_l crest_r ar_top ar_top ar_top ar_top ar_top ar_top ar_corner_tr')
    for r in range(1, 8): P(0, r, 'ar_wall_l'); P(15, r, 'ar_wall_r')
    P(0, 8, 'ar_gate_l'); P(15, 8, 'ar_gate_r')
    for c in range(16): P(c, 12, 'deck_clamp' if c in (4, 11) else 'deck_m'); P(c, 13, 'post_mid' if c in (4, 11) else 'ph' if c in (0, 15) else 'biglog')
    # the perches hang on the wall-mounted pods (the pods are bolted to the wall cells over the gates)
    R.row('play', 1, 9, 'ow_pod_l ow_m ow_r'); R.row('play', 12, 9, 'ow_l ow_m ow_pod_r')
    R.put('trim', 1, 8, 'pod_l_on'); R.put('trim', 14, 8, 'pod_r_off')
    # what you see through the bays: the forest, the canopy, a generator tree
    canopy(R, 0, range(1, 15), layer='far', fringe=2, r0=2)
    trunk(R, 12, 2, 7, layer='far'); generator(R, 12, 4, layer='far', up=True)
    for r in (2, 3): R.put('bg2', 13, r, 'tray_v') if False else None
    # background: the station's back wall, two framed bays, the dim emblem over a shut glass door, the nest cradle
    for r in range(1, 12):
        for c in range(1, 15):
            nm = 'back_post' if c in (5, 10) else 'back_sh' if r == 1 else 'back_rail' if r == 8 else 'back_h' if r > 8 else 'back'
            R.put('bg', c, r, nm)
    for c0 in (2, 11):
        building(R, c0, 2, ['bay_tl bay_t bay_tr', 'bay_l bay_c bay_r', 'bay_l . bay_r', 'bay_l . bay_r', 'bay_bl bay_b bay_br'])
        for r in (3, 4, 5): R.L['bg'].pop((c0 + 1, r), None)
        R.put('bg', c0 + 1, 3, 'bay_c')
    R.row('bg', 7, 6, 'bg_emblem_tl bg_emblem_tr'); R.row('bg', 7, 7, 'bg_emblem_bl bg_emblem_br')
    R.row('bg', 6, 9, 'bg_gdoor_tl bg_gdoor_tm bg_gdoor_tm bg_gdoor_tr'); R.row('bg', 6, 10, 'bg_gdoor_ml bg_gdoor_mm bg_gdoor_mm bg_gdoor_mr'); R.row('bg', 6, 11, 'bg_gdoor_bl bg_gdoor_bm bg_gdoor_bm bg_gdoor_br')
    R.row('bg2', 5, 4, 'bg_deck_l bg_deck_m bg_deck_m bg_deck_m bg_deck_m bg_deck_r')
    for c in (5, 10): R.col('bg2', c, 1, 'hang_top hang hang')
    for c in (3, 12): R.col('bg2', c, 10, 'strut strut_base')
    # the cable-vines come down the wall from the ceiling's light channel and plug into the pods
    for c in (1, 14):
        for r in range(1, 7): R.put('bg2', c, r, 'tray_v')
        R.put('bg2', c, 7, 'plug_dn')
    R.put('trim', 6, 1, 'lamp_cord'); R.put('trim', 9, 1, 'lamp_cord')
    R.backdrop(300); R.layer('far'); R.layer('bg'); R.layer('bg2'); R.layer('play'); R.layer('trim')
    bird_in(R, 1, 8)
    gate(R, -1); gate(R, 15)
    B = 4 * 16 + 6
    R.stamp(draft('mother_r2/1x/great_nest.png'), 96, B - 22, 'entity')
    f = (t // 300) % 2
    mo = draft('mother_r2/1x/mother_perch_idle.png', (f * 64, 0, f * 64 + 64, 64)); R.stamp(mo, 96, px.on_ground(draft('mother_r2/1x/mother_perch_idle.png', (0, 0, 64, 64)), B - 12), 'entity')
    R.stamp(draft('mother_r2/1x/great_nest_lip.png'), 96, B - 6, 'entity')
    R.stamp(draft('mother_r2/1x/poop_puddle_full.png', (0, 0, 48, 12)), 9 * 16 + 8, 192 - 12, 'entity')
    m = mm('stand_shoot'); R.sprite(m, 6 * 16 + 4, px.on_ground(m, 192), reflect=-6)
    m = px.flip(mm('jump')); R.sprite(m, 12 * 16 - 8, 9 * 16 - 40)
    R.layer('fg')
    return R


# ====================================================================== room15
def hall(t=0):
    R = Room('room15', 16, title='room15: the pre-boss hall, under the canopy (16 x 14)', t=t).load(rows_of('room15'))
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
    # what you see through the bays: the forest under the canopy, a generator tree
    canopy(R, 0, range(2, 14), layer='far', fringe=2, r0=4)
    trunk(R, 4, 4, 8, layer='far'); generator(R, 4, 5, layer='far', up=True)
    # background: the hall's back wall, two framed bays on the forest, a shut glass door, log racks, checkpoint beacons
    for r in range(1, 12):
        for c in range(1 if r > 8 else 2, 15 if r > 8 else 14):
            nm = 'back_post' if c in (7,) and r < 9 else 'back_sh' if r == 1 else 'back_rail' if r == 8 else 'back_h' if r > 8 else 'back'
            if (c, r) in R.L['play']: nm = None
            if nm: R.put('bg', c, r, nm)
    for c0 in (3, 8):
        building(R, c0, 4, ['bay_tl bay_t bay_t bay_tr', 'bay_l bay_c . bay_r', 'bay_l . . bay_r', 'bay_bl bay_b bay_b bay_br'])
        for r in (5, 6):
            for c in (c0 + 1, c0 + 2): R.L['bg'].pop((c, r), None)
        R.put('bg', c0 + 2, 5, 'bay_c')
    R.row('bg', 8, 9, 'bg_gdoor_tl bg_gdoor_tm bg_gdoor_tr'); R.row('bg', 8, 10, 'bg_gdoor_ml bg_gdoor_mm bg_gdoor_mr'); R.row('bg', 8, 11, 'bg_gdoor_bl bg_gdoor_bm bg_gdoor_br')
    for c in (2, 3): R.col('bg2', c, 10, 'bg_logs bg_logs')
    R.put('bg2', 13, 11, 'bg_logs')
    R.col('bg2', 7, 10, 'check_t check_b'); R.col('bg2', 11, 10, 'check_t check_b')
    for r in (1, 2): R.put('bg2', 5, r, 'tray_v')
    R.put('bg2', 5, 3, 'tray_v')
    R.put('trim', 5, 1, 'lamp_cord') if False else None
    R.put('trim', 2, 1, 'lamp_cord'); R.put('trim', 8, 1, 'lamp_cord')
    R.backdrop(420); R.layer('far'); R.layer('bg'); R.layer('bg2'); R.layer('play'); R.layer('trim')
    gate(R, -1); gate(R, 15)
    m = mm('stand'); R.sprite(m, 9 * 16 - 16, px.on_ground(m, 192), reflect=-6)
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
