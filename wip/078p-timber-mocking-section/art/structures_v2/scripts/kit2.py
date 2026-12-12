"""StructureKit v2: v1's 99 tiles (same ids, same pixels except 3 background tiles) + level-design modules and a
gameplay-read role on every tile.

1 px here = 1 NES px (= 2 game px); the sheet is saved at 2x. Palette and helpers come from
../../theme_bridge/scripts/px.py and ../../structures/scripts/kit.py (both read only; no bytecode is written there).

role (the .tsx property of every tile):
  solid       a block: you stand on it, you bump into it
  oneway      a jump-through catwalk: you stand on its top, you pass through from below
  climb       a ladder cell
  hazard      it hurts
  background  drawn behind the play layer, never a body
  foreground  drawn in front of the play layer, never a body
  trim        a thin fitting that hangs on a solid (lamp, brace, pulley), never a body
"""
import os, sys, math, importlib.util
sys.dont_write_bytecode = True
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.abspath(os.path.join(HERE, '..'))
ART = os.path.abspath(os.path.join(OUT, '..'))
sys.path.insert(0, os.path.join(ART, 'theme_bridge', 'scripts'))
import px  # noqa: E402
from px import new, rect, hl, vl, RGB  # noqa: E402
_spec = importlib.util.spec_from_file_location('kit_v1', os.path.join(ART, 'structures', 'scripts', 'kit.py'))
v1 = importlib.util.module_from_spec(_spec); _spec.loader.exec_module(v1)
from PIL import Image  # noqa: E402

S, COLS = 16, 10
P, blank, plate, fill, hazard = v1.P, v1.blank, v1.plate, v1.fill, v1.hazard
timber_v, timber_h, rail_full, rail_thin, log_end, disc = v1.timber_v, v1.timber_h, v1.rail_full, v1.rail_thin, v1.log_end, v1.disc
pat_pv, pat_ph, stile_l, stile_r, saw_logo = v1.pat_pv, v1.pat_ph, v1.stile_l, v1.stile_r, v1.saw_logo
CL = (0, 0, 0, 0)

# colors a tile of a role may use (the read rule, checked by check.py)
BG_OK = set('kdort5')          # background: shade tones only
FG_OK = set('kdo')              # foreground: darker still
NAME_OF = {v: k for k, v in RGB.items() if k != '.'}

TILES = []      # dict(name, role, im, note, warn, dep)
INDEX = {}


def add(name, role, im, note='', warn=False, dep=''):
    assert im.size == (S, S), name
    assert name not in INDEX, name
    INDEX[name] = len(TILES)
    TILES.append(dict(name=name, role=role, im=im, note=note, warn=warn, dep=dep))
    return im


def T(name): return TILES[INDEX[name]]['im']


def clear(im, x0, y0, x1, y1):
    for y in range(max(0, y0), min(S, y1 + 1)):
        for x in range(max(0, x0), min(S, x1 + 1)): im.putpixel((x, y), CL)


def cut4(big, names, role, note, **kw):
    for i, nm in enumerate(names):
        add(nm, role, big.crop(((i % 2) * 16, (i // 2) * 16, (i % 2) * 16 + 16, (i // 2) * 16 + 16)), note, **kw)


# ================================================================ v1, ids 0..98
V1_WARN = {'post_haz', 'beam_haz', 'sill_l', 'sill_m', 'sill_r', 'sill_lamp', 'haz_band', 'door_bl', 'door_br'}
V1_DEP = {'rail_l': 'bgrail_l', 'rail_m': 'bgrail_m', 'rail_r': 'bgrail_r', 'awn_l': '', 'awn_m': '', 'awn_r': ''}
V1_BG = {'back', 'back_win', 'back_h', 'back_rail', 'back_post'}


def v1_tiles():
    for name, kind, im, note in v1.TILES:
        im = im.copy()
        role = {'solid': 'solid', 'climb': 'climb'}.get(kind, 'background' if name in V1_BG else 'trim')
        if name == 'back_win':          # v2: no mid or light green in a background tile
            im = v1.T('back').copy(); rect(im, 3, 3, 10, 10, 'k'); rect(im, 4, 4, 8, 8, 'o'); rect(im, 5, 5, 6, 6, 't')
            vl(im, 8, 5, 6, 'o'); hl(im, 5, 8, 6, 'o')
        if name == 'back_rail':
            im = v1.T('back').copy(); hl(im, 0, 11, 16, 'k'); hl(im, 0, 12, 16, 'o'); hl(im, 0, 13, 16, 'd'); hl(im, 0, 14, 16, 'k'); hl(im, 0, 15, 16, 'd')
        if name == 'back_post':
            im = blank()
            for y in range(16):
                for x in range(16): P(im, x, y, 'd')
                P(im, 2, y, 'k'); P(im, 13, y, 'k'); P(im, 3, y, 'o'); P(im, 12, y, 'k'); P(im, 11, y, 'k')
        dep = ''
        if name in V1_DEP: dep = 'v1 only: bright and wide, reads as a ledge' + ('; use ' + V1_DEP[name] if V1_DEP[name] else '')
        add(name, role, im, note, warn=name in V1_WARN, dep=dep)


# ================================================================ v2
def post(seed=0):
    im = blank('k'); timber_v(im, 1, 14, seed=seed); return im


def lights_v(im, x, y0=0, y1=15):      # a 2 px slot with light dashes, vertical
    for y in range(y0, y1 + 1):
        on = y % 8 in (1, 2, 3, 4)
        P(im, x, y, 'L' if on else 'k'); P(im, x + 1, y, 'T' if on else 'k')


def lights_h(im, y, x0=0, x1=15):
    for x in range(x0, x1 + 1):
        on = x % 8 in (1, 2, 3, 4)
        P(im, x, y, 'L' if on else 'k'); P(im, x, y + 1, 'T' if on else 'k')


def ow(kind):
    """One-way catwalk: a thin lip with green pass lights, an open truss under it (you see through it)."""
    im = blank()
    for x in range(16):
        P(im, x, 0, 'w'); P(im, x, 1, 'Y'); P(im, x, 2, 'k' if x % 4 == 3 else 'L'); P(im, x, 3, 'o')
        v = min(x, 15 - x)
        P(im, x, 4 + v, 'Y'); P(im, x, 5 + v, 'o')
        P(im, x, 12, 'o')
    if kind in ('l', '1', 'wl'):
        for y in range(13): P(im, 0, y, 'w'); P(im, 1, y, 'Y')
        P(im, 0, 2, 'w'); P(im, 1, 2, 'Y')
    if kind in ('r', '1', 'wr'):
        for y in range(13): P(im, 14, y, 'Y'); P(im, 15, y, 'o')
    if kind == 'sup':                   # clamp over a strut
        rect(im, 4, 4, 8, 9, 'k'); plate(im, 5, 4, 10, 12, rivets=False); P(im, 7, 8, 'k'); P(im, 8, 8, 'k')
    if kind == 'wl':                    # bracket to a wall on the left
        for y in range(16):
            for x, c in enumerate('wYYo'): P(im, x, y, c)
        P(im, 1, 3, 'k'); P(im, 1, 12, 'k')
        for i in range(3): P(im, 4 + i, 13 + i, 'o')
    if kind == 'wr':
        for y in range(16):
            for x, c in enumerate('wYYo'): P(im, 12 + x, y, c)
        P(im, 14, 3, 'k'); P(im, 14, 12, 'k')
        for i in range(3): P(im, 11 - i, 13 + i, 'o')
    return im


def strut(kind='m'):
    im = blank()
    for y in range(16): P(im, 6, y, 'o'); P(im, 7, y, 'd'); P(im, 8, y, 'd'); P(im, 9, y, 'k')
    if kind == 'base':
        hl(im, 3, 12, 10, 'k'); hl(im, 3, 13, 10, 'o'); hl(im, 3, 14, 10, 'd'); hl(im, 3, 15, 10, 'd')
    if kind == 'mud':
        hl(im, 4, 10, 8, 'k'); hl(im, 4, 11, 8, 'o'); hl(im, 4, 12, 8, 'd'); hl(im, 4, 13, 8, 'k')
        hl(im, 2, 15, 12, 'd'); P(im, 3, 14, 'd'); P(im, 4, 14, 'd'); P(im, 11, 14, 'd'); P(im, 12, 14, 'd')
    if kind == 'x':                     # cross tie between two struts (spans one tile to the right)
        for i in range(16):
            P(im, i, i, 'd'); P(im, 15 - i, i, 'd')
        for y in range(16): P(im, 6, y, 'o'); P(im, 7, y, 'd'); P(im, 8, y, 'd'); P(im, 9, y, 'k')
    return im


def stilt(kind='m'):
    im = blank()
    for y in range(16):
        P(im, 4, y, 'k'); P(im, 5, y, 'o')
        for x in range(6, 11): P(im, x, y, 'd')
        P(im, 11, y, 'k')
    for x, y, n in ((7, 2, 4), (9, 7, 5), (8, 12, 3)):
        for i in range(n): P(im, x, (y + i) % 16, 'k')
    if kind == 'cap':
        rect(im, 3, 0, 10, 5, 'k'); hl(im, 3, 0, 10, 'o'); rect(im, 3, 1, 10, 3, 'd'); P(im, 5, 2, 'k'); P(im, 10, 2, 'k')
    if kind == 'band':
        rect(im, 3, 5, 10, 5, 'k'); hl(im, 3, 6, 10, 'o'); rect(im, 3, 7, 10, 2, 'd')
    if kind == 'mud':
        rect(im, 3, 8, 10, 6, 'k'); hl(im, 3, 9, 10, 'o'); rect(im, 3, 10, 10, 3, 'd'); P(im, 5, 11, 'k'); P(im, 10, 11, 'k')
        hl(im, 1, 15, 14, 'd'); hl(im, 2, 14, 2, 'd'); hl(im, 12, 14, 2, 'd')
    if kind == 'base':
        rect(im, 2, 10, 12, 6, 'k'); hl(im, 2, 11, 12, 'o'); rect(im, 2, 12, 12, 4, 'd'); P(im, 4, 13, 'k'); P(im, 11, 13, 'k')
    return im


def soffit(st=None, lamp=False):
    im = fill(pat_pv)
    if st: st(im)
    for i, c in enumerate('kwYYYok'): hl(im, 0, 9 + i, 16, c)
    for x in range(16):
        if x % 8 in (2, 3, 4, 5): P(im, x, 12, 'k'); P(im, x, 13, 'w')
    if lamp:
        rect(im, 3, 10, 10, 5, 'k'); rect(im, 4, 11, 8, 3, 'L'); hl(im, 4, 13, 8, 'T'); P(im, 4, 11, 'W'); P(im, 5, 11, 'W')
    return im


def way(right=True):
    im = fill(pat_pv); plate(im, 1, 2, 14, 13, rivets=False, gap=True); rect(im, 3, 4, 10, 8, 'k')
    for x0, c in ((4, 'T'), (8, 'L')):
        for i, dx in enumerate((0, 1, 2, 2, 1, 0)):
            for t in (0, 1):
                x = x0 + dx + t
                P(im, x if right else 15 - x, 5 + i, c)
    return im


def bgfill():
    im = blank()
    for y in range(16):
        for x in range(16): P(im, x, y, 'k' if x % 8 == 7 else 'd')
    return im


def build_v2():
    A = add
    # ---------------------------------------------------------------- one-way catwalk
    n = 'one-way catwalk (jump up through it): lip with green pass lights over an open truss'
    A('ow_l', 'oneway', ow('l'), n + '; left end'); A('ow_m', 'oneway', ow('m'), n + '; middle')
    A('ow_r', 'oneway', ow('r'), n + '; right end'); A('ow_1', 'oneway', ow('1'), n + '; one tile wide')
    A('ow_sup', 'oneway', ow('sup'), n + '; middle with the clamp of a support (every 3 or 4 tiles)')
    A('ow_wall_l', 'oneway', ow('wl'), n + '; end on a wall to its left (perch)')
    A('ow_wall_r', 'oneway', ow('wr'), n + '; end on a wall to its right (perch)')
    im = v1.T('ladder').copy()
    for x in range(4, 12):
        P(im, x, 0, 'w'); P(im, x, 1, 'Y'); P(im, x, 2, 'k' if x % 4 == 3 else 'L'); P(im, x, 3, 'o')
    for x in (0, 15): P(im, x, 0, 'w'); P(im, x, 1, 'Y'); P(im, x, 2, 'L'); P(im, x, 3, 'o')
    A('ladder_ow', 'climb', im, 'ladder top in a catwalk: the lip runs on between the rails')
    # ---------------------------------------------------------------- supports (background): struts, hangers, stilts
    A('strut', 'background', strut(), 'thin support of a catwalk: dark, never a body')
    A('strut_base', 'background', strut('base'), 'strut on ground or deck')
    A('strut_mud', 'background', strut('mud'), 'strut that stands in mud: put it in the cell above the mud surface')
    A('strut_x', 'background', strut('x'), 'strut with a cross tie')
    im = blank()
    for y in range(16): P(im, 7, y, 'o' if y % 4 == 0 else 'd'); P(im, 8, y, 'k')
    A('hang', 'background', im, 'hanger rod of a catwalk (from a beam, a branch or the canopy)')
    im = im.copy(); rect(im, 4, 0, 8, 4, 'k'); hl(im, 4, 0, 8, 'o'); rect(im, 4, 1, 8, 2, 'd'); P(im, 5, 1, 'k'); P(im, 10, 1, 'k')
    A('hang_top', 'background', im, 'hanger rod, top: anchor plate under a solid')
    A('stilt', 'background', stilt(), 'stilt pier (dark log, 8 px): carries a walkway, you walk and wade in front of it')
    A('stilt_cap', 'background', stilt('cap'), 'stilt under a deck: clamp')
    A('stilt_band', 'background', stilt('band'), 'stilt with a strap (every 3 tiles)')
    A('stilt_mud', 'background', stilt('mud'), 'stilt that meets mud: boot and a ring; the cell above the mud surface')
    A('stilt_base', 'background', stilt('base'), 'stilt on dry ground: shoe')
    # ---------------------------------------------------------------- solid additions
    im = post(1)
    for i, c in enumerate('kwYYo'): hl(im, 0, 8 + i, 16, c)
    P(im, 3, 10, 'k'); P(im, 12, 10, 'k'); hl(im, 0, 13, 16, 'k'); hl(im, 0, 14, 16, 'd'); hl(im, 0, 15, 16, 'd')
    for x in (1, 2, 7, 8, 12, 13): P(im, x, 14, 'm')
    A('post_mud', 'solid', im, 'solid pier that meets mud: metal boot, mud laps at it; the cell above the mud surface')
    for nm, st in (('soffit_l', stile_l), ('soffit_m', None), ('soffit_r', stile_r)):
        im = soffit(st)
        if nm == 'soffit_l': vl(im, 0, 10, 5, 'w')
        if nm == 'soffit_r': vl(im, 15, 10, 5, 'o')
        A(nm, 'solid', im, 'hanging bottom of a wall, door header: metal lip with slots (v2: no hazard stripe)')
    A('soffit_lamp', 'solid', soffit(lamp=True), 'door header with a lamp')
    A('way_r', 'solid', way(True), 'wall plate: the way on is to the right (beside or over a gate)')
    A('way_l', 'solid', way(False), 'wall plate: the way on is to the left')
    for nm in ('step_r', 'step_l'):
        im = v1.T('cap_m').copy()
        x0 = 10 if nm == 'step_r' else 0
        rect(im, x0 - 1 if nm == 'step_r' else x0, 0, 7, 10, 'k'); plate(im, x0 if nm == 'step_r' else 0, 0, x0 + 5 if nm == 'step_r' else 5, 8, rivets=False)
        P(im, x0 + 2 if nm == 'step_r' else 2, 6, 'k'); P(im, x0 + 3 if nm == 'step_r' else 3, 6, 'k')
        A(nm, 'solid', im, 'stair tread: the rail ends in a clamp at the riser (%s = the stair climbs to the %s)' % (nm, 'right' if nm == 'step_r' else 'left'))
    im = fill(pat_pv); stile_l(im); stile_r(im); rail_full(im); vl(im, 0, 1, 7, 'w'); vl(im, 15, 1, 7, 'o'); P(im, 2, 6, 'k'); P(im, 13, 6, 'k')
    for i, c in enumerate('kwYYYo'): hl(im, 0, 10 + i, 16, c)
    P(im, 3, 13, 'k'); P(im, 12, 13, 'k')
    A('block1', 'solid', im, 'one-tile block (bollard): rail, stiles, plinth')
    # inner corners of a wall mass: a gusset in the open corner
    for nm, (cx, cy) in (('in_tl', (0, 0)), ('in_tr', (1, 0)), ('in_bl', (0, 1)), ('in_br', (1, 1))):
        im = fill(pat_pv); x0 = 0 if cx == 0 else 10; y0 = 0 if cy == 0 else 10
        rect(im, x0 - 1, y0 - 1, 8, 8, 'k'); plate(im, x0, y0, x0 + 5, y0 + 5, rivets=False); P(im, x0 + 2, y0 + 2, 'k'); P(im, x0 + 3, y0 + 3, 'k')
        A(nm, 'solid', im, 'inner corner of a wall mass (the open cell lies diagonally at the %s): gusset' % nm[3:])
    im = v1.T('deck_m').copy(); rect(im, 3, 1, 10, 4, 'k'); rect(im, 4, 1, 8, 3, 'L'); hl(im, 4, 3, 8, 'T'); P(im, 4, 1, 'W'); P(im, 5, 1, 'W')
    A('deck_check', 'solid', im, 'checkpoint plate in a floor deck: a green lamp in the rail')
    # v2 hatch bottom without stripes
    d = new(32, 16, 'k'); plate(d, 0, 0, 31, 15, rivets=False); rect(d, 3, 0, 26, 16, 'k')
    for x0 in (4, 17):
        rect(d, x0, 0, 11, 15, 'Y'); vl(d, x0, 0, 15, 'w'); vl(d, x0 + 10, 0, 15, 'o')
        hl(d, x0 + 2, 1, 7, 'k'); hl(d, x0 + 2, 2, 7, 'w'); rect(d, x0 + 2, 7, 7, 5, 'o'); hl(d, x0 + 2, 7, 7, 'k'); hl(d, x0 + 2, 12, 7, 'w')
    hl(d, 4, 14, 24, 'o'); hl(d, 3, 15, 26, 'k'); hl(d, 0, 15, 3, 'o'); hl(d, 29, 15, 3, 'o')
    A('door2_bl', 'solid', d.crop((0, 0, 16, 16)), 'sliding hatch, bottom row with a kick plate (v2: no hazard stripe); under door_tl')
    A('door2_br', 'solid', d.crop((16, 0, 32, 16)), 'sliding hatch, bottom row; under door_tr')
    # ---------------------------------------------------------------- arena frame
    im = blank('k'); timber_v(im, 1, 9)
    P(im, 11, 0, 'w')
    for y in range(16): P(im, 11, y, 'w'); P(im, 14, y, 'Y'); P(im, 15, y, 'o')
    lights_v(im, 12)
    A('ar_wall_l', 'solid', im, 'arena wall, left side of the room: timber with a light channel on the inner face')
    im = blank('k'); timber_v(im, 6, 14)
    for y in range(16): P(im, 0, y, 'w'); P(im, 1, y, 'Y'); P(im, 4, y, 'o')
    lights_v(im, 2)
    A('ar_wall_r', 'solid', im, 'arena wall, right side of the room')
    im = blank('k'); timber_h(im, 1, 9)
    for x in range(16): P(im, x, 11, 'w'); P(im, x, 14, 'Y'); P(im, x, 15, 'o')
    lights_h(im, 12)
    A('ar_top', 'solid', im, 'arena ceiling: timber with a light channel on the under side')
    for nm in ('ar_corner_tl', 'ar_corner_tr'):
        im = blank('k'); plate(im, 0, 0, 15, 15, rivets=True)
        if nm == 'ar_corner_tl':
            log_end(im, 5.5, 5.5, 3.6); rect(im, 12, 12, 4, 2, 'k'); rect(im, 12, 12, 2, 4, 'k'); P(im, 11, 11, 'w')
            P(im, 14, 14, 'Y'); P(im, 15, 14, 'Y'); P(im, 14, 15, 'Y'); P(im, 15, 15, 'o')
        else:
            log_end(im, 9.5, 5.5, 3.6); rect(im, 0, 12, 4, 2, 'k'); rect(im, 2, 12, 2, 4, 'k'); P(im, 0, 14, 'Y'); P(im, 1, 14, 'Y'); P(im, 0, 15, 'w'); P(im, 1, 15, 'Y')
        A(nm, 'solid', im, 'arena frame corner: joint plate, the light channel turns')
    for nm, src in (('ar_gate_l', 'ar_wall_l'), ('ar_gate_r', 'ar_wall_r')):
        im = T(src).copy()
        for i, c in enumerate('kwYYYok'): hl(im, 0, 9 + i, 16, c)
        rect(im, 3, 10, 10, 5, 'k'); rect(im, 4, 11, 8, 3, 'L'); hl(im, 4, 13, 8, 'T'); P(im, 4, 11, 'W'); P(im, 5, 11, 'W')
        A(nm, 'solid', im, 'arena wall end over a gate: header with a lamp')
    big = new(32, 16, 'k')
    big.paste(T('ar_top'), (0, 0)); big.paste(T('ar_top'), (16, 0))
    rect(big, 1, 0, 30, 16, 'k'); plate(big, 2, 0, 29, 15, rivets=False); rect(big, 4, 2, 24, 12, 'r'); hl(big, 4, 13, 24, 'p'); vl(big, 27, 2, 12, 'p')
    tmp = new(32, 32); saw_logo(tmp, 15.5, 14.5, 10.5, 12)
    sub = tmp.crop((4, 15, 28, 27)); big.alpha_composite(sub, (4, 2))
    A('crest_l', 'solid', big.crop((0, 0, 16, 16)), 'arena crest in the ceiling (2 wide): the half saw of the emblem')
    A('crest_r', 'solid', big.crop((16, 0, 32, 16)), 'arena crest, right half')
    # ---------------------------------------------------------------- hazard
    for nm in ('saw_up', 'saw_dn'):
        im = blank()
        for x in range(16):
            v = x % 8; h = 8 - 2 * abs(v - 3.5) if True else 0
            top = int(9 - (4 - abs(v - 3.5)) * 2)
            for y in range(max(0, top), 10): P(im, x, y, 'W' if v < 3 else '8' if v < 6 else '5')
        hl(im, 0, 10, 16, 'k'); hazard(im, 0, 11, 15, 14); hl(im, 0, 15, 16, 'o')
        clear(im, 0, 0, 0, 9); clear(im, 15, 0, 15, 9); vl(im, 0, 11, 4, 'w'); vl(im, 15, 11, 4, 'o')
        if nm == 'saw_dn': im = im.transpose(Image.FLIP_TOP_BOTTOM); hl(im, 0, 0, 16, 'w')
        A(nm, 'hazard', im, 'saw teeth (%s) on a hazard-striped base: it hurts' % ('up' if nm == 'saw_up' else 'down'))
    # ---------------------------------------------------------------- background facades
    b = bgfill()
    im = b.copy(); vl(im, 0, 0, 16, 'o'); vl(im, 1, 0, 16, 'd'); vl(im, 2, 0, 16, 'd'); vl(im, 3, 0, 16, 'k')
    A('bg_wall_l', 'background', im, 'facade wall, left edge (the middle is `back`)')
    im = b.copy(); vl(im, 12, 0, 16, 'k'); vl(im, 13, 0, 16, 'd'); vl(im, 14, 0, 16, 'd'); vl(im, 15, 0, 16, 'k')
    A('bg_wall_r', 'background', im, 'facade wall, right edge')
    for nm in ('bg_roof_l', 'bg_roof_m', 'bg_roof_r'):
        im = blank()
        hl(im, 0, 3, 16, 'o')
        for y in range(4, 12):
            for x in range(16): P(im, x, y, 'k' if x % 4 == 3 else 'r')
        hl(im, 0, 12, 16, 'k'); hl(im, 0, 13, 16, 'o'); hl(im, 0, 14, 16, 'd'); hl(im, 0, 15, 16, 'k')
        for y in range(3, 13):
            c_ = (12 - y) // 2
            for i in range(c_):
                if nm == 'bg_roof_l': im.putpixel((i, y), CL)
                if nm == 'bg_roof_r': im.putpixel((15 - i, y), CL)
        A(nm, 'background', im, 'facade roof: dark red sheet, eave')
    saw = new(32, 16)
    for x in range(28):
        top = 15 - (x * 13) // 27
        P(saw, x, top, 'o')
        for y in range(top + 1, 16): P(saw, x, y, 'k' if x % 4 == 3 else 'r')
    for y in range(2, 16): P(saw, 28, y, 'o'); P(saw, 29, y, 't'); P(saw, 30, y, 't'); P(saw, 31, y, 'k')
    for y in (5, 9, 13): P(saw, 29, y, 'k'); P(saw, 30, y, 'k')
    A('bg_saw_a', 'background', saw.crop((0, 0, 16, 16)), 'sawtooth mill roof, low half (a + b = one tooth, repeat)')
    A('bg_saw_b', 'background', saw.crop((16, 0, 32, 16)), 'sawtooth mill roof, high half with the glazed drop')
    for nm, st in (('bg_base_l', 'bg_wall_l'), ('bg_base', None), ('bg_base_r', 'bg_wall_r')):
        im = (T(st) if st else b).copy(); hl(im, 0, 11, 16, 'k'); hl(im, 0, 12, 16, 'o'); rect(im, 0, 13, 16, 3, 'd')
        A(nm, 'background', im, 'facade wall on the ground: dark plinth')
    im = b.copy(); rect(im, 2, 2, 12, 14, 'k'); rect(im, 3, 3, 10, 13, 'o'); rect(im, 4, 4, 8, 12, 'k'); rect(im, 6, 6, 4, 2, 't')
    A('bg_door_t', 'background', im, 'facade door, top (1 wide, 2 high)')
    im = b.copy(); rect(im, 2, 0, 12, 16, 'k'); rect(im, 3, 0, 10, 16, 'o'); rect(im, 4, 0, 8, 15, 'k'); hl(im, 3, 15, 10, 'o')
    for y in (4, 8, 12): hl(im, 5, y, 6, 'd')
    A('bg_door_b', 'background', im, 'facade door, bottom')
    big = new(32, 32, 'k')
    for y in range(32):
        for x in range(32): P(big, x, y, 'k' if x % 8 == 7 else 'd')
    rect(big, 2, 2, 28, 28, 'k'); rect(big, 3, 3, 26, 26, 'o'); rect(big, 5, 5, 22, 22, 'r')
    for y in range(32):
        for x in range(32):
            dd = math.hypot(x - 15.5, y - 15.5)
            if 8.5 < dd <= 10.5 and (math.atan2(y - 15.5, x - 15.5) * 12 / (2 * math.pi)) % 1 < 0.5: P(big, x, y, '5')
    disc(big, 15.5, 15.5, 8.5, 'k'); disc(big, 15.5, 15.5, 7.5, '5'); disc(big, 15.5, 15.5, 4.5, 'k'); disc(big, 15.5, 15.5, 3.5, 'd'); P(big, 15, 15, 'k')
    cut4(big, ('bg_emblem_tl', 'bg_emblem_tr', 'bg_emblem_bl', 'bg_emblem_br'), 'background', 'the emblem on a back wall, dim (2x2)')
    for nm in ('bg_tank_t', 'bg_tank_m', 'bg_tank_b'):
        im = blank()
        for y in range(16):
            P(im, 2, y, 'o'); P(im, 13, y, 'k')
            for x in range(3, 13): P(im, x, y, 'd')
            P(im, 10, y, 'k')
        if nm == 'bg_tank_t':
            clear(im, 0, 0, 15, 4)
            for y, (a, c) in enumerate(((6, 9), (4, 11), (3, 12), (2, 13))):
                for x in range(a, c + 1): P(im, x, 1 + y, 'o' if y == 0 or x == a else 'd')
            hl(im, 2, 8, 12, 'k')
        if nm == 'bg_tank_m': hl(im, 2, 7, 12, 'k'); hl(im, 2, 8, 12, 'o')
        if nm == 'bg_tank_b':
            hl(im, 2, 9, 12, 'k'); clear(im, 0, 10, 15, 15)
            for x in (3, 4, 11, 12):
                for y in range(10, 16): P(im, x, y, 'd' if x in (4, 12) else 'o')
        A(nm, 'background', im, 'silo behind the play layer (1 wide): top / middle / legs')
    im = blank('k')
    for cx, cy in ((3.5, 3.5), (11.5, 3.5), (3.5, 11.5), (11.5, 11.5)):
        disc(im, cx, cy, 3.6, 'd'); disc(im, cx, cy, 1.6, 'k'); P(im, int(cx), int(cy), 'd'); P(im, int(cx) - 2, int(cy) - 2, 'o')
    A('bg_logs', 'background', im, 'log rack behind the play layer: dim log ends')
    for nm in ('bg_deck_l', 'bg_deck_m', 'bg_deck_r'):
        im = blank(); hl(im, 0, 0, 16, 'o'); rect(im, 0, 1, 16, 3, 'd'); hl(im, 0, 4, 16, 'k'); hl(im, 0, 5, 16, 'd')
        for x in (3, 11): P(im, x, 2, 'k')
        if nm == 'bg_deck_l': clear(im, 0, 0, 0, 5); vl(im, 1, 0, 6, 'o')
        if nm == 'bg_deck_r': clear(im, 15, 0, 15, 5); vl(im, 14, 0, 6, 'k')
        A(nm, 'background', im, 'far walkway behind the play layer (on stilts)')
    for nm in ('bgrail_l', 'bgrail_m', 'bgrail_r'):
        im = blank(); hl(im, 0, 7, 16, 'd'); hl(im, 0, 8, 16, 'k')
        for bx in (3, 11): vl(im, bx, 9, 7, 'd')
        if nm == 'bgrail_l': clear(im, 0, 0, 0, 15); vl(im, 1, 5, 11, 'o'); vl(im, 2, 6, 10, 'd')
        if nm == 'bgrail_r': clear(im, 15, 0, 15, 15); vl(im, 13, 5, 11, 'o'); vl(im, 14, 6, 10, 'd')
        A(nm, 'background', im, 'railing, dark (replaces v1 rail_*): stands behind the player')
    im = blank(); rect(im, 3, 2, 10, 10, 'k'); rect(im, 4, 3, 8, 8, 'o'); rect(im, 5, 4, 6, 6, 'k'); rect(im, 6, 5, 4, 4, 't')
    for y in range(12, 16): P(im, 7, y, 'o'); P(im, 8, y, 'd')
    A('check_t', 'background', im, 'checkpoint beacon, head (behind the player; the bright part is deck_check)')
    im = blank()
    for y in range(16): P(im, 7, y, 'o' if y % 4 == 0 else 'd'); P(im, 8, y, 'd')
    hl(im, 4, 13, 8, 'k'); hl(im, 4, 14, 8, 'o'); hl(im, 4, 15, 8, 'd')
    A('check_b', 'background', im, 'checkpoint beacon, pole and foot')
    # ---------------------------------------------------------------- foreground framing
    im = blank()
    for y in range(16): P(im, 6, y, 'k'); P(im, 7, y, 'd'); P(im, 8, y, 'd'); P(im, 9, y, 'k')
    A('fg_post', 'foreground', im, 'foreground post: 4 px, in front of the player, hides at most 2 px of anything')
    im = im.copy(); rect(im, 5, 6, 6, 4, 'k'); hl(im, 6, 7, 4, 'o'); hl(im, 6, 8, 4, 'd')
    A('fg_post_band', 'foreground', im, 'foreground post with a band (every 3 or 4 tiles)')
    im = blank(); hl(im, 0, 0, 16, 'k'); hl(im, 0, 1, 16, 'd'); hl(im, 0, 2, 16, 'd'); hl(im, 0, 3, 16, 'k')
    A('fg_beam', 'foreground', im, 'foreground beam: 4 px, along the top of the view only')
    im = im.copy()
    for y in range(16): P(im, 6, y, 'k'); P(im, 7, y, 'd'); P(im, 8, y, 'd'); P(im, 9, y, 'k')
    rect(im, 5, 0, 6, 5, 'k'); rect(im, 6, 1, 4, 3, 'o'); P(im, 7, 2, 'k'); P(im, 8, 2, 'k')
    A('fg_node', 'foreground', im, 'foreground post under the foreground beam: joint')
    im = blank()
    for y in range(16): P(im, 6, y, 'k'); P(im, 7, y, 'd'); P(im, 8, y, 'd'); P(im, 9, y, 'k')
    rect(im, 3, 11, 10, 5, 'k'); hl(im, 4, 12, 8, 'o'); rect(im, 4, 13, 8, 3, 'd')
    A('fg_post_base', 'foreground', im, 'foreground post, foot')
    # duplicates of the node for the Lines terrain set (one tile can hold one terrain id)
    for nm, what in (('node_rb', 'corner: right + down'), ('node_lb', 'corner: left + down'), ('node_tr', 'corner: up + right'), ('node_tl', 'corner: up + left'),
                     ('node_t_d', 'T: left + right + down'), ('node_t_u', 'T: left + right + up'), ('node_t_r', 'T: up + down + right'), ('node_t_l', 'T: up + down + left')):
        A(nm, 'solid', v1.T('node').copy(), 'the node again, for the Lines terrain set (' + what + '); same pixels as `node`')


v1_tiles()
build_v2()
ID = {t['name']: i for i, t in enumerate(TILES)}

if __name__ == '__main__':
    for i, t in enumerate(TILES): print(i, t['name'], t['role'], 'WARN' if t['warn'] else '', t['dep'])
