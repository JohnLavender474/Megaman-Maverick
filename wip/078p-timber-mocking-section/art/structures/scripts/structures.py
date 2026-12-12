"""The designed structures: stamps on top of the autotile (map coordinates, in tiles)."""
import layout

# name -> (title, (x, y, w, h) window in tiles)
VIEWS = {}


def fort(p):
    VIEWS['room13_fort'] = ('room13: the yard gate (fort)', (458, 35, 16, 14))
    # the pylon: a sign post hanging from the gantry
    p.col(462, 35, ['node', 'post_mid', 'post_collar', 'post_emblem', 'post_haz', 'post_pend'])
    # the gantry beam with the sign
    p.row(466, 35, ['sign_l', 'sign_m', 'sign_r'])
    # the control booth
    p.grid(467, 41, [['roof_l', 'roof_r'], ['win_tl', 'win_tr'], ['win_bl', 'win_br'], ['cha_l', 'chb_r'], ['chb_l', 'cha_r'], ['foot_l', 'foot_r']])
    # the gate tower (left half of the gatehouse over the boss door)
    p.grid(472, 35, [['beam_m3', 'beam_m'], ['emblem_tl', 'emblem_tr'], ['emblem_bl', 'emblem_br'], ['pvb_l', 'pvb'], ['pv_l', 'win_s'],
                     ['pv_l', 'pv'], ['pvb_l', 'pvb'], ['cha_l', 'chb'], ['sill_l', 'sill_lamp']])
    p.dec(463, 36, 'brace_r', 'tiles0'); p.dec(471, 36, 'brace_l', 'tiles0')
    p.dec(465, 36, 'lamp_hang', 'tiles0'); p.dec(469, 36, 'lamp_hang', 'tiles0')


def hall(p):
    VIEWS['room14_hall'] = ('room14: the hall before the boss', (474, 35, 16, 14))
    p.grid(474, 35, [['beam_m', 'beam_m2'], ['pv', 'pv_r'], ['win_tl', 'win_tr'], ['win_ml', 'win_mr'], ['win_bl', 'win_br'],
                     ['pv', 'pv_r'], ['pvb', 'pvb_r'], ['cha', 'chb_r'], ['sill_lamp', 'sill_r']])
    p.grid(488, 35, [['beam_m2', 'beam_m'], ['pv_l', 'pv'], ['win_tl', 'win_tr'], ['win_ml', 'win_mr'], ['win_bl', 'win_br'],
                     ['pv_l', 'pv'], ['pvb_l', 'pvb'], ['cha_l', 'chb'], ['sill_l', 'sill_lamp']])
    p.put(479, 35, 'node'); p.put(484, 35, 'node')
    # the inside of the hall: a dark back wall (decor, layer tiles2), two back posts, dim windows, the emblem
    for y in range(36, 47):
        for x in range(475, 489):
            if (x, y) in p.m.wood: continue
            if x in (475, 488) and y < 44: continue
            n = 'back'
            if x in (479, 484): n = 'back_post'
            elif y == 41 and x in (477, 486): n = 'back_win'
            elif y == 44: n = 'back_rail'
            elif y > 44: n = 'back_h'
            p.dec(x, y, n)
    p.decor[('tiles2', 481, 38)] = 'emblem_tl'; p.decor[('tiles2', 482, 38)] = 'emblem_tr'
    p.decor[('tiles2', 481, 39)] = 'emblem_bl'; p.decor[('tiles2', 482, 39)] = 'emblem_br'
    p.dec(477, 36, 'lamp_hang', 'tiles0'); p.dec(486, 36, 'lamp_hang', 'tiles0')


def boss(p):
    VIEWS['boss_room'] = ('boss room: the felling yard under the crane', (490, 35, 16, 14))
    p.col(490, 35, ['node', 'post_mid', 'post_collar', 'post_emblem', 'post_mid2', 'post_collar', 'post_mid', 'post_haz', 'post_pend'])
    # the crane beam: drop-zone hazard sleeves, two pulleys, the sign between two emblem plates
    p.row(491, 35, ['beam_m', 'beam_haz', 'node', 'beam_haz', 'emblem_s', 'sign_l', 'sign_m', 'sign_r', 'emblem_s', 'beam_haz', 'node',
                    'beam_haz', 'beam_m', 'beam_m2'])
    p.dec(493, 36, 'pulley', 'tiles0'); p.dec(493, 37, 'rope', 'tiles0'); p.dec(493, 38, 'hook', 'tiles0')
    p.dec(501, 36, 'pulley', 'tiles0'); p.dec(501, 37, 'hook', 'tiles0')
    p.dec(491, 36, 'brace_r', 'tiles0')


def mill(p):
    VIEWS['room6_mill'] = ('room6: the mill', (180, 8, 32, 25))
    VIEWS['room5_mill_west'] = ('room5, right part: the west face of the mill', (164, 19, 16, 14))
    VIEWS['mill_facade'] = ('the whole mill facade (no single screen shows it)', (169, 7, 19, 27))
    posts = (171, 175, 180, 185)
    for y0 in (9, 13, 17, 21):
        for x in posts:
            if (x, y0) in p.m.wood: p.col(x, y0, ['post_mid', 'post_mid2', 'post_mid'])
    for y in (8, 12, 16, 20, 24):
        for x in posts:
            if (x, y) in p.m.wood: p.put(x, y, 'node')
    # east part (room6): windows, emblem, herringbone, hatch
    p.grid(182, 9, [['win_tl', 'win_tr'], ['win_ml', 'win_mr'], ['win_bl', 'win_br']])
    p.grid(181, 13, [['pv', 'emblem_tl', 'emblem_tr', 'pv'], ['pv', 'emblem_bl', 'emblem_br', 'pv'], ['vent', 'pv', 'pv', 'vent']])
    for y in (17, 18, 19): p.row(181, y, ['cha', 'chb', 'cha', 'chb'])
    p.grid(181, 21, [['pv', 'pv', 'pv', 'pv'], ['lamp', 'door_tl', 'door_tr', 'lamp'], ['pv', 'door_bl', 'door_br', 'pv']])
    # west part (room5 sees rows 19-24): lumber racks
    for y in (21, 22, 23):
        p.row(172, y, ['logs', 'logs_strap', 'logs']); p.row(176, y, ['stack', 'stack', 'stack', 'stack'])
    for y in (17, 18, 19):
        p.row(172, y, ['pv', 'win_s' if y == 18 else 'pv', 'pv']); p.row(176, y, ['cha', 'chb', 'cha', 'chb'])
    p.row(172, 14, [None, 'win_s', None]); p.row(176, 14, [None, 'win_s', 'win_s', None])
    # the floor: a log retaining wall between posts
    for x in range(171, 205):
        if x in (175, 180, 186, 198):
            p.put(x, 28 if x < 192 else 27, 'deck_clamp'); p.col(x, 29, ['post_mid', 'post_mid2', 'post_mid', 'post_mid2'])
            if x >= 192: p.put(x, 28, 'post_mid')
        elif x != 192:
            p.col(x, 29, ['biglog', 'biglog'])
    p.put(183, 31, 'vent'); p.put(189, 31, 'vent'); p.put(195, 31, 'vent'); p.put(201, 31, 'vent')
    p.put(192, 28, 'post_collar')
    for x in (190, 198, 206): p.dec(x, 10, 'lamp_hang', 'tiles0')
    # accents on the two long posts of the room: the emblem at eye height, a hazard sleeve near the foot
    p.put(204, 19, 'post_emblem'); p.put(204, 25, 'post_haz'); p.put(211, 14, 'post_emblem'); p.put(211, 30, 'post_haz')


def stilt(p):
    VIEWS['room5_stilt'] = ('room5, left part: the deck over the shaft', (122, 19, 18, 14))
    # Only a railing. The cells under the deck are empty in the map but lie inside block objects (124,29 11x5 and
    # 135,29 5x14), so no brace or lamp goes there: decor never sits in a solid cell.
    for x in range(126, 135): p.dec(x, 28, 'rail_l' if x == 126 else 'rail_r' if x == 134 else 'rail_m')


def plan():
    p = layout.Plan()
    fort(p); hall(p); boss(p); mill(p); stilt(p)
    return p
