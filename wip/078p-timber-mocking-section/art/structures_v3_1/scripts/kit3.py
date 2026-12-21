"""StructureKit v3: v2's 187 tiles (same ids) redrawn with depth, + the tree-power pieces, glass doors, framed bays,
real roofs, the dark trunk and limb, the canopy, nest pods and the pod perch (ids 187+).

kit1.py = v1's generator with beveled boards, proud stiles and the cast-shadow helper `shade`; kit2.py = v2's
generator (it loads kit1.py). This file redraws tiles by name and appends the new ones. 1 px = 1 NES px.
Light from the top left. Depth rules (after Ansimuz's pipe_forest tiles, see ../design_notes.md):
  1. every board and plate has a lit left/top edge and a shade right/bottom edge, then a black gap;
  2. a part that stands proud (rail, stile, lintel, sill, eave) casts a shadow: the 2 px below / right of it go one
     tone down (`shade`);
  3. openings have a reveal: a black line, then a shadowed band on the top and left inside;
  4. the back plane is darker: background walls use 794100 with 503000 seams, black only for cast shadows."""
import os, sys, math
sys.dont_write_bytecode = True
from PIL import Image
import kit2
from kit2 import *          # noqa: F401,F403
from kit2 import v1, px, P, blank, plate, fill, rect, hl, vl, new, RGB, CL, T, add, TILES, INDEX
shade = v1.shade
for _k, _h in (('q', '00262D'),): px.HEX[_k] = _h; RGB[_k] = px.rgb(_h)
kit2.BG_OK = set('kdort5e') | set('qc') | set('GHBC') | set('TL8W')    # + deep brown, glass, cords; small lights and instrument faces
BG_NATURE = ('can_', 'trunk_', 'limb_')                               # nature: the canopy keeps Ansimuz's leaf tones (495900 8A8A00 EBD320)
kit2.FG_OK = set('kdoe')
INSTRUMENT = ('gen_tl', 'gen_tr', 'gen_tl_f1', 'gen_tl_f2', 'gen_tr_f1', 'gen_tr_f2', 'gen_tr_up', 'gen_tr_up_f1', 'gen_tr_up_f2')   # v3.1: the top row of the meter (dial, lamps)
INSTRUMENT_LIGHT_MAX = 128   # v3.1: px of white / grey / green a tile of the meter's top row may carry (owner 2026-12-12: the dial is the brightest thing)
BG_LIGHT_MAX = 56            # px of T/L a background tile may carry (a lamp, a LED, a glint)
V3_FIRST = len(TILES)
REDRAWN = set()


def setim(name, im, note=None, role=None, rename=None, dep=None):
    t = TILES[INDEX[name]]
    assert im.size == (16, 16), name
    t['im'] = im; REDRAWN.add(rename or name)
    if note: t['note'] = note
    if role: t['role'] = role
    if dep is not None: t['dep'] = dep
    if rename:
        i = INDEX.pop(name); INDEX[rename] = i; t['name'] = rename; t['was'] = name


def art(rows): return px.art(rows)


def cut(big, names, role, note, cols=2, **kw):
    for i, nm in enumerate(names):
        im = big.crop(((i % cols) * 16, (i // cols) * 16, (i % cols) * 16 + 16, (i // cols) * 16 + 16))
        if nm in INDEX: setim(nm, im, note, role)
        else: add(nm, role, im, note, **kw)


def recol(im, mp):
    out = im.copy(); m = {RGB[a]: RGB[b] for a, b in mp.items()}
    out.putdata([m.get(p, p) for p in out.getdata()]); return out


TO_BG = {'w': 'o', 'Y': 'd', 'o': 'e', 'n': 'd', 'm': 'd', 'R': 'r', 'p': 'r', 'W': '5', '8': '5', 'L': 'T', 'T': 't'}


# ====================================================================== 1. solids: cast shadows under every rail
def solids():
    for nm in ('cap_l', 'cap_m', 'cap_r', 'deck_l', 'deck_m', 'deck_r', 'deck_clamp', 'deck_check', 'step_l', 'step_r', 'block1'):
        im = T(nm).copy(); hl(im, 0, 8, 16, 'k') if False else None
        shade(im, 0, 8, 15, 9); setim(nm, im)
    for nm in ('pvb', 'pvb_l', 'pvb_r'):
        im = T(nm).copy(); shade(im, 0, 4, 15, 5); setim(nm, im)
    for nm in ('beam_m', 'beam_m2', 'beam_m3', 'beam_l', 'beam_r'):
        im = T(nm).copy(); shade(im, 0, 4, 15, 4); setim(nm, im)
    # fittings set in a wall stand proud: shadow on the boards below and right of the plate
    for nm, (x0, y0, x1, y1) in (('vent', (3, 3, 12, 12)), ('lamp', (4, 4, 11, 11)), ('way_r', (1, 2, 14, 13)), ('way_l', (1, 2, 14, 13))):
        im = T(nm).copy(); shade(im, x0 + 1, y1 + 2, x1 + 2, y1 + 3); shade(im, x1 + 2, y0 + 1, x1 + 3, y1 + 1); setim(nm, im)
    # ---- roof of a booth (play layer): a plank roof with thickness: metal ridge, planks, a metal-edged eave, its underside
    for nm in ('roof_l', 'roof_m', 'roof_r'):
        im = blank()
        for i, c in enumerate('wYok'): hl(im, 0, i, 16, c)                       # ridge cap
        for y in range(4, 11):
            for x in range(16):
                i = x % 8; P(im, x, y, 'k' if i == 7 else 'p' if i == 0 else 'r' if i == 6 else 'R')
        hl(im, 0, 4, 16, 'r')                                                    # shadow of the ridge cap
        for i, c in enumerate('kwYoe'): hl(im, 0, 11 + i, 16, c)                 # eave: gap, metal edge, underside
        if nm == 'roof_l':
            for y in range(16):
                im.putpixel((0, y), CL)
                if y < 11: im.putpixel((1, y), CL); P(im, 2, y, 'w' if y < 3 else 'p')
            vl(im, 1, 12, 3, 'w')
        if nm == 'roof_r':
            for y in range(16):
                im.putpixel((15, y), CL)
                if y < 11: im.putpixel((14, y), CL); P(im, 13, y, 'o' if y < 3 else 'r')
            vl(im, 14, 12, 3, 'o')
        setim(nm, im, 'booth roof (walkable): metal ridge cap, beveled planks, a metal-edged eave with its underside; put a wall row under it')

    # ---- lit window, 2 wide (top / middle / bottom): lintel, jambs, mullion, a sill that stands proud, reveal, glint
    def window(h):
        w = new(32, h, 'k')
        plate(w, 0, 0, 31, h - 1, rivets=False)
        hl(w, 1, 1, 30, 'w'); vl(w, 1, 1, h - 2, 'w')                            # 2 px bevel, as his big frames
        hl(w, 1, h - 2, 30, 'o'); vl(w, 30, 1, h - 2, 'o')
        rect(w, 4, 5, 24, h - 11, 'k')                                           # opening
        rect(w, 5, 6, 22, h - 13, 'T')                                           # glass
        for y in range(6, h - 7):
            for x in range(5, 27):
                if (x + y) % 16 in (0, 1, 2, 5): P(w, x, y, 'L')                 # glare bands
        rect(w, 5, 6, 22, 2, 't'); rect(w, 5, 6, 2, h - 13, 't')                 # reveal: shadowed band top and left
        P(w, 9, 9, 'W'); P(w, 10, 9, 'W'); P(w, 9, 10, 'W'); P(w, 21, 9, 'W')    # glints
        for x, c in ((14, 'k'), (15, 'w'), (16, 'Y'), (17, 'o'), (18, 'k')): vl(w, x, 5, h - 11, c)    # mullion
        rect(w, 17, 6, 0, 0, 'k'); vl(w, 19, 6, h - 13, 't')
        # sill: 5 rows, 1 px proud of the frame's face, lit top, shade under
        y = h - 6
        for i, c in enumerate('kwwYo'): hl(w, 2, y + i, 28, c)
        hl(w, 0, h - 1, 32, 'k'); hl(w, 1, h - 1, 30, 'e')
        P(w, 3, 2, 'k'); P(w, 28, 2, 'k')
        return w
    w3 = window(48)
    for i, nm in enumerate(('win_tl', 'win_tr', 'win_ml', 'win_mr', 'win_bl', 'win_br')):
        im = w3.crop(((i % 2) * 16, (i // 2) * 16, (i % 2) * 16 + 16, (i // 2) * 16 + 16))
        if i in (2, 3):
            x0, x1 = (4, 15) if i == 2 else (0, 11)
            for j, c in enumerate('kwYok'): hl(im, x0, 6 + j, x1 - x0 + 1, c)    # transom
            hl(im, x0 + 1, 11, x1 - x0, 't')
        setim(nm, im, 'lit window, 2 wide (top / middle: repeat or leave out / bottom): frame with a 2 px bevel, mullion, shadowed reveal, glints, a sill that stands proud')
    # small window: black-tinted glass in a frame with lintel and sill
    im = fill(v1.pat_pv)
    rect(im, 1, 2, 14, 13, 'k'); plate(im, 2, 3, 13, 12, rivets=False)
    rect(im, 4, 5, 8, 5, 'q'); hl(im, 4, 5, 8, 'k'); vl(im, 4, 5, 5, 'k')
    for x, y in ((9, 6), (8, 7), (7, 8), (10, 8), (9, 9)): P(im, x, y, 'c')
    for i, c in enumerate('kwYo'): hl(im, 1, 11 + i, 14, c)
    shade(im, 2, 15, 15, 15); shade(im, 15, 4, 15, 14)
    setim('win_s', im, 'small window (1 tile): black-tinted glass with a sheen, frame, sill, reveal')


# ====================================================================== 2. glass doors (owner, 2026-12-12 19:00)
GLASS = []          # (tile name, box of the glass in the tile) for the reflection mock and the notes


def glass_door(wide=2, tall=2):
    """A shut sliding glass door, `wide` tiles wide and `tall` (2 or 3) high, one leaf per tile: metal frame with a
    2 px bevel, a slide rail housing with a red lock lamp, pull bars at the meeting seam, black-tinted glass (one flat
    color, 00262D) with thin sheen streaks (105C68), a kick rail, a threshold that stands proud."""
    W = wide * 16; H = tall * 16
    d = new(W, H, 'k'); plate(d, 0, 0, W - 1, H - 1, rivets=False)
    hl(d, 1, 1, W - 2, 'w'); vl(d, 1, 1, H - 2, 'w'); vl(d, W - 2, 1, H - 2, 'o')
    rect(d, 3, 2, W - 6, H - 6, 'k')
    hl(d, 3, 3, W - 6, 'o'); hl(d, 3, 4, W - 6, 'e'); hl(d, 3, 5, W - 6, 'o')                 # slide rail housing
    for t in range(wide): rect(d, t * 16 + 7, 3, 2, 2, 'w'); P(d, t * 16 + 8, 4, 'Y')          # rollers
    for xs in ([W // 2 - 1] if wide % 2 == 0 else [15, W - 17]):
        rect(d, xs - 1, 2, 4, 5, 'k'); rect(d, xs, 3, 2, 3, 'R'); P(d, xs, 3, 'p')             # lock lamp: red = shut
    panes = []
    for t in range(wide):
        bx = t * 16
        x0 = bx + 4 if t == 0 else bx + 1; x1 = bx + 12 if t == wide - 1 else bx + 15
        if t == 0: x1 = bx + 15
        plate(d, x0, 7, x1, H - 5, rivets=False)
        g0, g1 = x0 + (2 if t == 0 else 1), x1 - (2 if t == wide - 1 else 1)
        if wide == 2: g0, g1 = (bx + 6, bx + 14) if t == 0 else (bx + 2, bx + 10)
        for x in range(x0 + 1, g0): vl(d, x, 8, H - 13, 'Y')
        for x in range(g1 + 1, x1): vl(d, x, 8, H - 13, 'Y')
        rect(d, g0, 8, g1 - g0 + 1, H - 16, 'q'); panes.append((g0, 8, g1, H - 9))
        gw = g1 - g0 + 1
        for i in range(6): P(d, g0 + gw - 3 - i, 9 + i, 'c')                                   # sheen, 2 thin streaks
        for i in range(3): P(d, g0 + gw - 2 - i, 13 + i, 'c')
        if tall == 3:
            for i in range(4): P(d, g0 + gw - 3 - i, 19 + i, 'c')                              # a third streak in the middle row
        hl(d, x0 + 1, H - 8, x1 - x0 - 1, 'Y'); hl(d, x0 + 1, H - 7, x1 - x0 - 1, 'k'); hl(d, x0 + 1, H - 6, x1 - x0 - 1, 'w')   # kick rail
        if t > 0: vl(d, bx, 7, H - 11, 'k')
    for t in range(wide - 1):                                                                  # pull bars at each meeting seam
        vl(d, t * 16 + 13, H - 14, 5, 'k'); vl(d, t * 16 + 14, H - 14, 5, 'w'); P(d, t * 16 + 14, H - 10, 'o')
        vl(d, t * 16 + 19, H - 14, 5, 'k'); vl(d, t * 16 + 18, H - 14, 5, 'w'); P(d, t * 16 + 18, H - 10, 'o')
    for i, c in enumerate('kwYo'): hl(d, 0, H - 4 + i, W, c)                                   # threshold
    return d, panes


def doors():
    d, panes = glass_door(2)
    n = 'shut sliding glass door in a wall (2 x 2): frame with a 2 px bevel, slide rail with a red lock lamp, pull bars, black-tinted glass (flat 00262D) with a sheen, threshold. Not an entrance'
    for i, nm in enumerate(('door_tl', 'door_tr', 'door2_bl', 'door2_br')):
        setim(nm, d.crop(((i % 2) * 16, (i // 2) * 16, (i % 2) * 16 + 16, (i // 2) * 16 + 16)), n)
    for i, nm in ((0, 'door_bl'), (1, 'door_br')):                                             # v1's warning variant keeps its stripe
        im = d.crop((i * 16, 16, i * 16 + 16, 32)); v1.hazard(im, 0, 13, 15, 14, ph=4 * i); hl(im, 0, 12, 16, 'k'); hl(im, 0, 15, 16, 'o')
        setim(nm, im, 'glass door, bottom row with a warning threshold: only beside a hazard')
    b3, p3 = glass_door(3); b3 = recol(b3, TO_BG)
    n = 'background glass door, shut, 2 high: _tl _tr over _bl _br (2 wide), or with the fixed pane _tm / _bm between them (3 or more wide). Dark frame, slide rail, red lock lamp, black-tinted glass (flat 00262D) with a sheen. Not an entrance'
    cut(b3, ('bg_gdoor_tl', 'bg_gdoor_tm', 'bg_gdoor_tr', 'bg_gdoor_bl', 'bg_gdoor_bm', 'bg_gdoor_br'), 'background', n, cols=3)


def tall_doors():
    b3, _ = glass_door(3, 3); b3 = recol(b3, TO_BG)
    for i, nm in enumerate(('bg_gdoor_tl', 'bg_gdoor_tm', 'bg_gdoor_tr')): assert list(b3.crop((i * 16, 0, i * 16 + 16, 16)).getdata()) == list(T(nm).getdata()), nm
    for i, nm in enumerate(('bg_gdoor_bl', 'bg_gdoor_bm', 'bg_gdoor_br')): assert list(b3.crop((i * 16, 32, i * 16 + 16, 48)).getdata()) == list(T(nm).getdata()), nm
    for i, nm in enumerate(('bg_gdoor_ml', 'bg_gdoor_mm', 'bg_gdoor_mr')):
        add(nm, 'background', b3.crop((i * 16, 16, i * 16 + 16, 32)), 'background glass door, middle ROW (all glass): between the top and the bottom row for a door 3 tiles high (the best size for the reflection)')
    s3, _ = glass_door(2, 3)
    for i, nm in enumerate(('door_ml', 'door_mr')):
        add(nm, 'solid', s3.crop((i * 16, 16, i * 16 + 16, 32)), 'glass door in a solid wall, middle row: between door_t* and door2_b* for a door 3 tiles high')


# ====================================================================== 3. background: walls with depth, roofs, bays
def bgpat_v(x, y):
    i = x % 8
    if i == 7: return 'k'
    if i == 6: return 'e'
    if (x % 16, y % 16) in v1._GRAIN_V: return 'e'
    return 'd'


def bgpat_h(x, y):
    i = y % 8
    if i == 7: return 'k'
    if i == 6: return 'e'
    if (x % 16, y % 16) in v1._GRAIN_H: return 'e'
    return 'd'


def cornerpost(im, left):
    """The corner post of a facade: it stands proud of the boards (lit edge, cast shadow). The wall is inset 3 px
    from the tile edge, so that the roof's eave can overhang it."""
    for y in range(16):
        if left:
            for x in range(3): im.putpixel((x, y), CL)
            for x, c in zip(range(3, 9), 'koddek'): P(im, x, y, c)
        else:
            for x in range(13, 16): im.putpixel((x, y), CL)
            for x, c in zip(range(7, 13), 'koddek'): P(im, x, y, c)
    if left: shade(im, 9, 0, 10, 15)
    return im


def plinth(im):
    for i, c in enumerate('koddee'): hl(im, 0, 10 + i, 16, c)
    for x in (3, 12): P(im, x, 13, 'k')
    return im


def roofline(W, top, wall_from, wall_to, under=True):
    """A thick roof seen from its gable end, W px wide: `top(x)` is its top row. From the top: metal edge (olive),
    two rows of plank (dark red), the underside (black); then the gable wall with a 2 px cast shadow."""
    im = new(W, 16)
    for x in range(W):
        y = top(x)
        if under and wall_from <= x <= wall_to:
            for yy in range(max(0, y + 4), 16): P(im, x, yy, bgpat_v(x, yy))
            for yy in range(max(0, y + 4), min(16, y + 7)):
                c = bgpat_v(x, yy); P(im, x, yy, 'k' if c in 'ke' else 'e')
        for i, c in enumerate('orrk'):
            if 0 <= y + i < 16: P(im, x, y + i, c)
    return im


def background():
    wall = fill(bgpat_v)
    n_w = 'facade / back wall: 8 px boards with a shade edge and a seam (the back plane: 794100, 503000, black)'
    setim('back', wall.copy(), n_w)
    im = wall.copy(); shade(im, 0, 0, 15, 2); hl(im, 0, 0, 16, 'k')
    add('back_sh', 'background', im, 'back wall right under a ceiling, a beam or an eave: the cast shadow')
    setim('back_h', fill(bgpat_h), 'back wall, horizontal boards with staggered joints (lower wall, wainscot)')
    im = wall.copy()
    for i, c in enumerate('kooddek'): hl(im, 0, 7 + i, 16, c)
    shade(im, 0, 14, 15, 15)
    setim('back_rail', im, 'back wall with a dado rail that stands proud (lit top, cast shadow)')
    im = wall.copy()
    for y in range(16):
        for x, c in zip(range(2, 13), 'kooddddddek'): P(im, x, y, c)
    shade(im, 13, 0, 14, 15)
    for y in (3, 11): P(im, 5, y, 'k'); P(im, 9, y, 'k')
    setim('back_post', im, 'back wall pilaster (10 px): lit edge, cast shadow, bolts')
    # ---- 1-tile window: black-tinted glass in a frame with lintel, sill and reveal
    im = wall.copy(); rect(im, 1, 1, 14, 14, 'k')
    rect(im, 2, 2, 12, 10, 'd'); hl(im, 2, 2, 12, 'o'); vl(im, 2, 2, 10, 'o'); hl(im, 2, 11, 12, 'e'); vl(im, 13, 2, 10, 'e')
    rect(im, 4, 4, 8, 6, 'q'); hl(im, 4, 4, 8, 'k'); vl(im, 4, 4, 6, 'k')
    for x, y in ((9, 5), (8, 6), (7, 7), (10, 7), (9, 8)): P(im, x, y, 'c')
    vl(im, 8, 4, 0, 'k')
    for i, c in enumerate('kode'): hl(im, 1, 11 + i, 14, c)
    hl(im, 1, 15, 14, 'k')
    setim('back_win', im, 'window in a back wall (1 tile): frame with lintel, a sill that stands proud, reveal, black-tinted glass with a sheen')
    im2 = im.copy(); rect(im2, 5, 5, 7, 5, 'T'); P(im2, 5, 5, 't'); hl(im2, 5, 5, 7, 't'); P(im2, 9, 6, 'L'); P(im2, 8, 7, 'L'); P(im2, 10, 8, 'L')
    add('back_win_lit', 'background', im2, 'the same window, lit from inside (green): a building that is plugged in')
    # ---- facade edges, plinth
    setim('bg_wall_l', cornerpost(wall.copy(), True), 'facade wall, left edge: corner post, the wall is inset 3 px under the eave')
    setim('bg_wall_r', cornerpost(wall.copy(), False), 'facade wall, right edge')
    for nm, lr in (('bg_wall_sh_l', True), ('back_sh2', None), ('bg_wall_sh_r', False)):
        pass
    for nm, src in (('bg_base_l', 'bg_wall_l'), ('bg_base', 'back'), ('bg_base_r', 'bg_wall_r')):
        im = plinth(T(src).copy())
        if nm == 'bg_base_l':
            for y in range(10, 16):
                for x in range(2): im.putpixel((x, y), CL)
            vl(im, 2, 11, 5, 'o'); P(im, 2, 10, 'k')
        if nm == 'bg_base_r':
            for y in range(10, 16):
                for x in range(14, 16): im.putpixel((x, y), CL)
            vl(im, 13, 11, 5, 'e'); P(im, 13, 10, 'k')
        setim(nm, im, 'facade wall on the ground or on a deck: plinth that stands proud')
    im = cornerpost(wall.copy(), True); shade(im, 9, 0, 15, 2)
    add('bg_wall_sh_l', 'background', im, 'facade wall, left edge, right under an eave (cast shadow)')
    im = cornerpost(T('back_sh').copy(), False)
    add('bg_wall_sh_r', 'background', im, 'facade wall, right edge, right under an eave')
    # ---- roof 1: front view, any width: ridge cap, plank roof plane, metal-edged eave with its underside
    for nm in ('bg_roof_l', 'bg_roof_m', 'bg_roof_r'):
        im = blank()
        hl(im, 0, 2, 16, 'o'); hl(im, 0, 3, 16, 'd'); hl(im, 0, 4, 16, 'k')
        for y in range(5, 12):
            for x in range(16): P(im, x, y, 'k' if x % 8 == 7 else 'e' if x % 8 == 6 or y == 5 else 'r')
        for i, c in enumerate('odek'): hl(im, 0, 12 + i, 16, c)
        if nm != 'bg_roof_m':
            for y in range(2, 12):
                n_ = (11 - y) // 3 + 1
                for i in range(n_ + 1):
                    x = i if nm == 'bg_roof_l' else 15 - i
                    if i < n_: im.putpixel((x, y), CL)
                    else: P(im, x, y, 'o' if nm == 'bg_roof_l' else 'e')
        setim(nm, im, 'roof seen from the front (any width; sheds, walkway covers): ridge cap, plank roof plane, metal-edged eave and its underside. The wall row under it is back_sh / bg_wall_sh_*')
    # ---- roof 2: gable, slope 1:2, 4 tiles wide (or stacked for wider gables)
    g = roofline(64, lambda x: max(0, 14 - min(x, 63 - x) // 2), 3, 60)
    for x in (31, 32): P(g, x, 0, 'o'); P(g, x, 1, 'd')
    setim('bg_saw_a', g.crop((0, 0, 16, 16)), 'gable roof, slope 1:2, 4 tiles: bg_up_a bg_up_b bg_dn_a bg_dn_b. Metal edge, plank thickness, underside, the gable wall in its shadow; the eave overhangs the wall', rename='bg_up_a')
    setim('bg_saw_b', g.crop((16, 0, 32, 16)), 'gable roof, second tile (up to the ridge)', rename='bg_up_b')
    add('bg_dn_a', 'background', g.crop((32, 0, 48, 16)), 'gable roof, third tile (down from the ridge)')
    add('bg_dn_b', 'background', g.crop((48, 0, 64, 16)), 'gable roof, fourth tile (the right eave)')
    g = roofline(32, lambda x: max(0, 15 - min(x, 31 - x)), 3, 28)
    add('bg_pk_l', 'background', g.crop((0, 0, 16, 16)), 'peaked roof, slope 1:1, 2 tiles: bg_pk_l bg_pk_r (booths, silos, pods)')
    add('bg_pk_r', 'background', g.crop((16, 0, 32, 16)), 'peaked roof, right half')
    im = wall.copy(); rect(im, 3, 3, 10, 10, 'k'); rect(im, 4, 4, 8, 8, 'd'); hl(im, 4, 4, 8, 'o'); vl(im, 4, 4, 8, 'o'); hl(im, 4, 11, 8, 'e'); vl(im, 11, 4, 8, 'e')
    for y in (6, 8): hl(im, 6, y, 4, 'k'); hl(im, 6, y + 1, 4, 'e')
    add('bg_gvent', 'background', im, 'louvre in a gable or a wall (where a door would read worse)')
    # ---- the shuttered panel (ids of v2's 1-wide door): not a door any more
    sh = new(16, 32); sh.paste(wall, (0, 0)); sh.paste(wall, (0, 16))
    rect(sh, 2, 3, 12, 27, 'k'); rect(sh, 3, 4, 10, 25, 'd'); vl(sh, 3, 4, 25, 'o'); hl(sh, 3, 4, 10, 'o'); vl(sh, 12, 4, 25, 'e')
    for y in range(7, 27, 3): hl(sh, 5, y, 6, 'k'); hl(sh, 5, y + 1, 6, 'e')
    for i, c in enumerate('kode'): hl(sh, 1, 28 + i, 14, c)
    setim('bg_door_t', sh.crop((0, 0, 16, 16)), 'roller shutter panel, top (1 wide, 2 high): a closed service panel, not a door', rename='bg_shutter_t')
    setim('bg_door_b', sh.crop((0, 16, 16, 32)), 'roller shutter panel, bottom', rename='bg_shutter_b')
    # ---- framed bay (a window you see the forest through): 9-slice + mullion + glint. The inside is transparent.
    B = new(48, 48)
    for y in range(48):
        for x in range(48): P(B, x, y, bgpat_v(x, y))
    rect(B, 1, 1, 46, 46, 'k')
    rect(B, 2, 2, 44, 44, 'd'); hl(B, 2, 2, 44, 'o'); hl(B, 2, 3, 44, 'o'); vl(B, 2, 2, 44, 'o'); hl(B, 3, 45, 43, 'e'); vl(B, 45, 3, 43, 'e')   # frame face
    hl(B, 4, 6, 40, 'e'); vl(B, 5, 6, 36, 'e')                                                    # inner edge in shade
    for y in range(8, 40):
        for x in range(7, 41): B.putpixel((x, y), CL)
    rect(B, 7, 8, 34, 2, 'k'); rect(B, 7, 8, 1, 32, 'k')                                         # reveal: shadowed top and left
    vl(B, 41, 8, 32, 'o')                                                                        # the lit inner face of the right jamb
    # sill: 7 rows, proud, wider than the opening
    for i, c in enumerate('kooddek'): hl(B, 1, 39 + i, 46, c)
    hl(B, 0, 40, 48, 'o'); hl(B, 0, 41, 48, 'o'); hl(B, 0, 42, 48, 'd'); hl(B, 0, 43, 48, 'd'); hl(B, 0, 44, 48, 'e'); hl(B, 0, 45, 48, 'k')
    for y in (46, 47):
        for x in range(48):
            c = bgpat_v(x, y); P(B, x, y, 'k' if c in 'ke' else 'e')
    names = ('bay_tl', 'bay_t', 'bay_tr', 'bay_l', 'bay_c', 'bay_r', 'bay_bl', 'bay_b', 'bay_br')
    for i, nm in enumerate(names):
        im = B.crop(((i % 3) * 16, (i // 3) * 16, (i % 3) * 16 + 16, (i // 3) * 16 + 16))
        if nm == 'bay_c':
            for i_ in range(7): P(im, 11 - i_, 2 + i_, 't')
            for i_ in range(4): P(im, 13 - i_, 7 + i_, 't')
            P(im, 11, 2, 'T')
        add(nm, 'background', im, 'framed bay, a window onto the forest (9-slice, any size from 2 x 2): frame with a lit face, lintel, a proud sill, shadowed reveal; the inside is see-through' + ('; bay_c = pane with a glint' if nm == 'bay_c' else ''))
    im = blank()
    for x, c in zip(range(5, 11), 'koddek'): vl(im, x, 0, 16, c)
    add('bay_mv', 'background', im, 'bay mullion, vertical (in place of bay_c or over it)')
    im = blank()
    for y, c in zip(range(5, 11), 'koddek'): hl(im, 0, y, 16, c)
    add('bay_mh', 'background', im, 'bay transom, horizontal')
    im = T('bay_mv').copy()
    for y, c in zip(range(5, 11), 'koddek'): hl(im, 0, y, 16, c)
    rect(im, 6, 6, 4, 4, 'd'); P(im, 6, 6, 'o')
    add('bay_mx', 'background', im, 'bay mullion crossing a transom')
    # ---- dim emblem, tank, logs: depth passes
    for nm in ('bg_emblem_tl', 'bg_emblem_tr', 'bg_emblem_bl', 'bg_emblem_br'):
        pass
    # walkway deck: lit top edge is forbidden for a background (it would read as a ledge): keep, add the under shadow
    for nm in ('bg_deck_l', 'bg_deck_m', 'bg_deck_r'):
        im = T(nm).copy(); setim(nm, im)


# ====================================================================== 4. the tree-power pieces
CORD_X = ((6, 'B'), (7, 'C'), (9, 'G'), (10, 'H'))       # the cable-vine in a tray: blue + its shadow, green + its shadow


def cords_v(im, y0=0, y1=15):
    for x, c in CORD_X: vl(im, x, y0, y1 - y0 + 1, c)


def cords_h(im, x0=0, x1=15):
    for y, c in CORD_X: hl(im, x0, y, x1 - x0 + 1, c)


def tray(kind):
    """A cable tray pinned flat to bark or boards: two thin dark rails, a clip every 8 px, the decorative
    cable-vine in it (trees_r2's decorative colors: single strands, no shine), slivers of leaf."""
    im = blank()
    if kind in ('v', 'vc'):
        vl(im, 4, 0, 16, 'e'); vl(im, 12, 0, 16, 'e'); cords_v(im)
        for y in (3, 11): hl(im, 3, y, 11, 'o'); hl(im, 3, y + 1, 11, 'k')
        P(im, 11, 7, 'G'); P(im, 13, 6, 'G'); P(im, 13, 7, 'H'); P(im, 5, 14, 'G'); P(im, 3, 13, 'G'); P(im, 3, 14, 'H')
    if kind == 'h':
        hl(im, 0, 4, 16, 'e'); hl(im, 0, 12, 16, 'e'); cords_h(im)
        for x in (3, 11): vl(im, x, 3, 11, 'o'); vl(im, x + 1, 3, 11, 'k')
        P(im, 7, 11, 'G'); P(im, 6, 13, 'G'); P(im, 7, 13, 'H'); P(im, 14, 5, 'G'); P(im, 13, 3, 'G'); P(im, 14, 3, 'H')
    if kind in ('dr', 'dl', 'ur', 'ul'):
        for x, c in CORD_X:
            ys = range(x, 16) if kind[0] == 'd' else range(0, x + 1)
            for y in ys: P(im, x, y, c)
            xs = range(x, 16) if kind[1] == 'r' else range(0, x + 1)
            for xx in xs: P(im, xx, x, c)
        cx, cy = (8, 8)
        rect(im, 4, 4, 9, 9, 'k') if False else None
        for (x, y) in ((4, 4), (12, 4), (4, 12), (12, 12)): P(im, x, y, 'o')      # four pins
    return im


def plug(kind):
    """The end of a plugged cable-vine: strain relief, a grey plug, two prongs that reach the tile edge (they go into
    the socket of the thing in the next cell). dn: the vine comes from above, the thing is below. r / l: the vine
    comes from the side, the thing is at the right / left. dr / dl: the vine comes from above and turns to the thing
    at the right / left."""
    im = blank()
    if kind == 'dn':
        cords_v(im, 0, 6); rect(im, 5, 7, 7, 2, 'k'); hl(im, 6, 7, 5, '5'); hl(im, 6, 8, 5, '5')
        rect(im, 4, 9, 9, 5, 'k'); rect(im, 5, 9, 7, 4, '5'); hl(im, 5, 9, 7, '8')
        for x in (6, 10): vl(im, x, 14, 2, 'o')
        return im
    if kind in ('r', 'l'):
        cords_h(im, 0, 6)
    else:
        cords_v(im, 0, 5)
        for x, c in CORD_X:                     # the quarter turn into the strain relief
            for y in range(6, x + 1): P(im, x, y, c)
            for xx in range(x, 8): P(im, xx, x, c)
        rect(im, 5, 5, 3, 1, 'k') if False else None
    rect(im, 7, 5, 2, 7, 'k'); vl(im, 7, 6, 5, '5'); vl(im, 8, 6, 5, '5')
    rect(im, 9, 4, 5, 9, 'k'); rect(im, 9, 5, 4, 7, '5'); hl(im, 9, 5, 4, '8')
    for y in (6, 10): hl(im, 14, y, 2, 'o')
    if kind in ('l', 'dl'): im = im.transpose(Image.FLIP_LEFT_RIGHT)
    if kind == 'dl':                            # keep the strand order of a tray above it: redraw the drop
        for y in range(0, 6):
            for x in range(16): im.putpixel((x, y), CL)
        cords_v(im, 0, 5)
        for x in range(4, 13): im.putpixel((x, 6), CL) if im.getpixel((x, 6)) not in (RGB['k'], RGB['8'], RGB['5']) else None
        for x, c in CORD_X: P(im, x, 6, c)
    return im


def socket(kind):
    """A socket plate, an overlay for the trim layer (bright, on a solid) or a background layer (dark)."""
    im = blank(); dark = kind.startswith('bg')
    k = kind.split('_', 1)[1] if dark else kind
    f, hi, lo = ('d', 'o', 'e') if dark else ('Y', 'w', 'o')
    if k == 'off':                              # empty: two slots, a dark LED
        rect(im, 3, 3, 10, 10, 'k'); rect(im, 4, 4, 8, 8, f); hl(im, 4, 4, 8, hi); vl(im, 4, 4, 8, hi); hl(im, 4, 11, 8, lo); vl(im, 11, 4, 8, lo)
        rect(im, 6, 6, 4, 4, '5'); rect(im, 6, 7, 1, 2, 'k'); rect(im, 9, 7, 1, 2, 'k'); P(im, 10, 10, 't'); P(im, 5, 10, 'k')
    else:                                       # live: a plate at the tile's edge that a plug in the next cell goes into
        x0 = 0 if k == 'l' else 11
        rect(im, x0, 3, 5, 11, 'k'); rect(im, x0 + (0 if k == 'l' else 1), 4, 4, 9, f)
        xa = x0 + (0 if k == 'l' else 1)
        hl(im, xa, 4, 4, hi); vl(im, xa, 4, 9, hi); hl(im, xa, 12, 4, lo); vl(im, xa + 3, 4, 9, lo)
        rect(im, xa + 1, 6, 2, 5, '5'); P(im, xa + 1, 11, 'L'); P(im, xa + 2, 11, 'T')
    return im


def trunk_tiles():
    DK = {'C37100': 'd', '794100': 'e'}
    n = 'tree trunk, 2 tiles wide (scenery, no body): Anokolisa\'s trunk one tone down (794100 / 503000), so that it is darker than every solid'
    for nm, i in (('trunk_top_l', 8), ('trunk_top_r', 9), ('trunk_l', 13), ('trunk_r', 14), ('trunk_base_l', 18), ('trunk_base_r', 19)):
        add(nm, 'background', px.recolor(px.sw(i), DK), n + {'top': '; top (under the canopy)', 'base': '; base with roots'}.get(nm.split('_')[1], ''))
    for nm, src in (('trunk_strap_l', 'trunk_l'), ('trunk_strap_r', 'trunk_r')):
        im = T(src).copy()
        for i, c in enumerate('koodek'): hl(im, 0, 5 + i, 16, c)
        for x in range(2, 16, 4): P(im, x, 7, 'k')
        shade(im, 0, 11, 15, 12)
        if nm.endswith('_l'): rect(im, 0, 5, 1, 6, 'k') if px.sw(13).getpixel((0, 8))[3] == 0 else None
        add(nm, 'background', im, 'trunk with a metal collar (his strap: a line, a slotted band, a line); above and below a generator panel, or every 4 tiles')


def generator():
    """The generator meter (v3.1), 2 x 2 on a trunk: a steel instrument box bolted to the bark with four bracket ears.
    A big white dial (ticks, a green and a red zone, a red needle) is the brightest thing on it; beside it three lamps
    (green, green, amber: the amber one blinks) and a bolt plate, under it a bar meter, then the socket strip that the
    cable-vines leave from.  v3's panel was brown as the bark with a 9 px dial: it read as a dark round thing."""
    def panel(frame, br_on, tr_up):
        g = new(32, 32)
        g.paste(T('trunk_l'), (0, 0)); g.paste(T('trunk_r'), (16, 0)); g.paste(T('trunk_l'), (0, 16)); g.paste(T('trunk_r'), (16, 16))
        shade(g, 28, 3, 30, 31)                                                         # the box stands proud: its shadow on the bark
        for y0 in (4, 17):                                                              # bracket ears, bolted to the bark
            for x0 in (1, 27):
                rect(g, x0 - (1 if x0 == 1 else 0), y0, 5, 5, 'k'); rect(g, x0 + (0 if x0 == 1 else 1), y0 + 1, 3, 3, 'o'); P(g, x0 + (1 if x0 == 1 else 2), y0 + 2, 'k')
        rect(g, 3, 0, 26, 25, 'k'); rect(g, 4, 1, 24, 23, '5')                          # the steel box, a black gap around it
        hl(g, 4, 1, 24, '8'); vl(g, 4, 1, 23, '8'); hl(g, 5, 2, 22, '8'); vl(g, 5, 2, 21, '8')    # 2 px bevel: lit top / left
        hl(g, 6, 23, 22, 'k'); vl(g, 27, 3, 21, 'k'); P(g, 5, 23, '5'); P(g, 27, 2, '5')            # the shade line bottom / right
        for (x, y) in ((6, 3), (25, 3), (25, 22)): P(g, x, y, 'k')                      # rivets
        # the dial: a black ring, a white face
        v1.disc(g, 13, 10, 7, 'k'); v1.disc(g, 13, 10, 6, 'W')
        for y in range(14, 17):                                                         # the foot of the dial is covered: a fan scale over a pivot, not a clock
            for x in range(6, 21):
                if g.getpixel((x, y)) == RGB['W']: P(g, x, y, 'k')
        for (x, y) in ((13, 4), (13, 5), (7, 10), (8, 10), (19, 10), (18, 10)): P(g, x, y, 'k')   # ticks
        for (x, y) in ((8, 8), (8, 7), (9, 6), (10, 5)): P(g, x, y, 'r')                # the red zone: low
        for (x, y) in ((18, 8), (18, 7), (17, 6), (16, 5)): P(g, x, y, 'T')             # the green zone: the tree gives power
        # the needle rests in the green zone and trembles (its tip crosses x = 16: gen_tl and gen_tr step together)
        nd = (((14, 12), (15, 11), (16, 10), (16, 9), (17, 8)), ((13, 12), (14, 11), (14, 10), (15, 9), (15, 8)), ((14, 12), (15, 12), (16, 11), (17, 10), (18, 10)))[frame % 3]
        for (x, y) in nd: P(g, x, y, 'r')
        hl(g, 12, 13, 3, 'k')                                                           # the pivot
        # three lamps: green, green, amber (the amber one blinks)
        for i, yy in enumerate((5, 9, 13)):
            on = (i != 2) or frame == 0
            c1, c2 = (('L', 'T') if i < 2 else ('o', 'o')) if on else (('t', 't') if i < 2 else ('e', 'e'))   # amber = his metal shade (no yellow in the back plane)
            rect(g, 21, yy - 1, 5, 4, 'k'); rect(g, 22, yy, 3, 2, c1); hl(g, 22, yy + 1, 3, c2); P(g, 22, yy, 'W' if on else c1)
            hl(g, 21, yy - 1, 5, '5') if i else None
        # the bolt plate: power
        rect(g, 21, 18, 5, 5, 'k')
        for (x, y) in ((24, 18), (23, 19), (22, 20), (23, 20), (24, 20), (23, 21), (22, 22)): P(g, x, y, 'W')
        # the bar meter under the dial: three of four segments lit
        rect(g, 6, 19, 14, 4, 'k')
        for i, x in enumerate((7, 10, 13, 16)): rect(g, x, 20, 2, 2, 'L' if i < 3 else 't')
        # socket strip under the box: three sockets on a grey bar
        rect(g, 3, 25, 26, 6, 'k'); rect(g, 4, 26, 24, 4, '5'); hl(g, 4, 26, 24, '8')
        for cx, st in ((8, 'on'), (16, 'off'), (24, 'on' if br_on else 'off')):
            if st == 'off':
                rect(g, cx - 2, 27, 2, 2, 'k'); rect(g, cx + 1, 27, 2, 2, 'k'); P(g, cx + 3, 28, 't') if cx < 20 else P(g, cx - 4, 28, 't')
            else:
                rect(g, cx - 4, 26, 8, 5, 'k'); rect(g, cx - 3, 27, 6, 3, '5'); hl(g, cx - 3, 27, 6, '8')
                P(g, cx + 5 if cx < 20 else cx - 6, 27, 'L')
                for x, c in CORD_X: vl(g, cx - 8 + x, 30, 2, c)
        if tr_up:                                                                       # a gland on top: a hard-wired cable-vine goes up
            rect(g, 20, 0, 9, 3, 'k'); hl(g, 21, 1, 7, '5'); hl(g, 21, 2, 7, '5')
            for x, c in CORD_X: P(g, 16 + x, 0, c)
        return g
    n = 'generator meter bolted to a trunk (2 x 2, on trunk_l / trunk_r; redrawn in v3.1): a steel box on four bracket ears, a big white dial, three lamps (green, green, amber), a bolt plate, a bar meter, the socket strip; the left plug is in and its cable-vine leaves down (continue with tray_v, tray_u* or plug_*)'
    base = panel(0, False, False)
    cut(base, ('gen_tl', 'gen_tr', 'gen_bl', 'gen_br'), 'background', n)
    add('gen_br_on', 'background', panel(0, True, False).crop((16, 16, 32, 32)), 'generator meter, bottom right with a second plug in: its cable-vine leaves down')
    add('gen_tr_up', 'background', panel(0, False, True).crop((16, 0, 32, 16)), 'generator meter, top right with a gland: a cable-vine leaves up')
    for f in (1, 2):
        p_ = panel(f, False, True)
        add('gen_tl_f%d' % f, 'background', p_.crop((0, 0, 16, 16)), 'generator meter, top left, animation frame %d (the needle)' % f)
        add('gen_tr_f%d' % f, 'background', panel(f, False, False).crop((16, 0, 32, 16)), 'generator meter, top right, animation frame %d (the amber lamp blinks)' % f)
        add('gen_tr_up_f%d' % f, 'background', p_.crop((16, 0, 32, 16)), 'generator meter, top right with the gland, animation frame %d' % f)


# v3.1: the needle trembles around its rest (rest, back, rest, forward), the amber lamp blinks with it; the three tiles step together
ANIM = {'gen_tl': (('gen_tl', 600), ('gen_tl_f1', 600), ('gen_tl', 600), ('gen_tl_f2', 600)),
        'gen_tr': (('gen_tr', 600), ('gen_tr_f1', 600), ('gen_tr', 600), ('gen_tr_f2', 600)),
        'gen_tr_up': (('gen_tr_up', 600), ('gen_tr_up_f1', 600), ('gen_tr_up', 600), ('gen_tr_up_f2', 600))}


def power():
    trunk_tiles(); generator()
    n = 'cable tray with the decorative cable-vine (dark single strands, no shine: never climbable), pinned flat; background'
    for k, what in (('v', 'vertical'), ('h', 'horizontal'), ('dr', 'corner: down and right'), ('dl', 'corner: down and left (the strands cross: a twist)'),
                    ('ur', 'corner: up and right (the strands cross)'), ('ul', 'corner: up and left')):
        add('tray_' + k, 'background', tray(k), n + '; ' + what)
    add('plug_dn', 'background', plug('dn'), 'a plugged cable-vine: it comes from above and ends in a grey plug whose prongs go into what stands below (pod, machine, lamp)')
    add('plug_r', 'background', plug('r'), 'a plugged cable-vine from the left; the prongs go into the thing at the right (give that tile a sock_l / wsock_l overlay)')
    add('plug_l', 'background', plug('l'), 'a plugged cable-vine from the right; the thing is at the left (sock_r / wsock_r on it)')
    add('plug_dr', 'background', plug('dr'), 'a plugged cable-vine from above that turns to the thing at the right')
    add('plug_dl', 'background', plug('dl'), 'a plugged cable-vine from above that turns to the thing at the left')
    add('sock_off', 'background', socket('bg_off'), 'an EMPTY socket (two slots, dark LED), overlay on a trunk, a post or a back wall: put one near the dangling plug of a climbable vine')
    add('sock_l', 'background', socket('bg_l'), 'a live socket plate (LED green) on the left edge of a background tile: a plug_r / plug_dr in the cell to its left goes into it')
    add('sock_r', 'background', socket('bg_r'), 'a live socket plate on the right edge of a background tile (plug_l / plug_dl at its right)')
    add('wsock_off', 'trim', socket('off'), 'an EMPTY socket on a solid wall (overlay, trim layer): near the dangling plug of a climbable vine')
    add('wsock_l', 'trim', socket('l'), 'a live socket plate on the left edge of a solid wall tile (overlay); a plug_r / plug_dr in the cell to its left goes into it')
    add('wsock_r', 'trim', socket('r'), 'a live socket plate on the right edge of a solid wall tile (overlay); plug_l / plug_dl at its right')
    # pendant lamp on its cable-vine
    im = blank(); cords_v(im, 0, 3); rect(im, 5, 4, 7, 2, 'k'); hl(im, 6, 4, 5, '8'); hl(im, 6, 5, 5, '5')
    hl(im, 6, 6, 4, 'o'); hl(im, 5, 7, 6, 'Y'); hl(im, 4, 8, 8, 'Y'); P(im, 4, 8, 'w'); P(im, 5, 7, 'w'); hl(im, 4, 9, 8, 'o')
    hl(im, 5, 10, 6, 'L'); hl(im, 6, 11, 4, 'T'); P(im, 5, 10, 'W')
    add('lamp_cord', 'trim', im, 'pendant lamp plugged into its cable-vine (the vine comes down from a tray_h or a ceiling); replaces lamp_hang where the power story should show')
    # ---- limb (dark, no lit top: a limb is scenery, not a ledge) and the trellis bracket a climbable vine hangs from
    def limb():
        im = blank()
        for x in range(16):
            for y, c in zip(range(4, 12), 'kdddddek'): P(im, x, y, c)
        for (x, y) in ((2, 6), (3, 6), (4, 6), (9, 8), (10, 8), (11, 8), (13, 6), (6, 9), (7, 9)): P(im, x, y, 'e')
        return im
    add('limb_run', 'background', limb(), 'tree limb, horizontal (scenery, no body): dark, no lit top edge')
    for nm in ('limb_end_l', 'limb_end_r'):
        im = limb()
        for i in range(8):
            for y in range(16):
                if y < 4 + (7 - i + 1) // 2 or y > 11 - (7 - i) // 2: im.putpixel((i, y), CL)
            ys = [y for y in range(16) if im.getpixel((i, y))[3]]
            if ys: P(im, i, ys[0], 'k'); P(im, i, ys[-1], 'k')
        P(im, 0, 7, 'k'); P(im, 0, 8, 'k')
        if nm == 'limb_end_r': im = im.transpose(Image.FLIP_LEFT_RIGHT)
        add(nm, 'background', im, 'tree limb, free end')
    for nm in ('limb_root_l', 'limb_root_r'):
        im = limb()
        for i in range(6):
            x = 15 - i
            for y in range(4 - (6 - i) // 2, 4): P(im, x, y, 'd')
            P(im, x, 3 - (6 - i) // 2, 'k')
            for y in range(12, 12 + (6 - i) // 2): P(im, x, y, 'e')
            P(im, x, 12 + (6 - i) // 2 - (0 if (6 - i) // 2 else 1) + (1 if (6 - i) // 2 else 0), 'k')
        if nm == 'limb_root_l': im = im.transpose(Image.FLIP_LEFT_RIGHT)
        add(nm, 'background', im, 'tree limb where it leaves the trunk (%s = the trunk is on its %s)' % (nm, 'left' if nm.endswith('_l') else 'right'))
    im = limb()
    for x, c in zip(range(4, 12), 'koddddek'): vl(im, x, 3, 10, c)                       # collar round the limb
    P(im, 6, 5, 'k'); P(im, 9, 5, 'k'); P(im, 6, 10, 'k'); P(im, 9, 10, 'k')
    for i, c in enumerate('kode'): hl(im, 0, 12 + i, 16, c)                              # the trellis bar the vine's four cords grip
    for x in (0, 15): vl(im, x, 11, 2, 'k')
    add('limb_vine', 'background', im, 'limb with a collar and a trellis bar: the anchor of a climbable vine (vine_r4 `top` hangs in the cell below)')
    im = blank()
    for i, c in enumerate('kode'): hl(im, 0, 12 + i, 16, c)
    for x in (3, 12): vl(im, x, 0, 12, 'e'); vl(im, x + 1, 0, 12, 'k')
    add('trellis', 'background', im, 'trellis bar on two rods (under a ceiling, a catwalk or the canopy): the anchor of a climbable vine where there is no limb')


# ====================================================================== 5. nest pods and the pod perch
def pods():
    rows = ["......kkkk......",
            "....kkwwYYkk....",
            "..kkwwYYYYYokk..",
            "kkwwYYYYYYYYYokk",
            "kwYYYYYYYYYYYYok",
            "kkkkkkkkkkkkkkkk",
            ".kwLLLLLLLLLLok.",
            ".knkkkkkkkkkkdk.",
            ".knkkkkkkkkkkdk.",
            ".knkkkkkkkkkkdk.",
            ".knkkkkkkkkkkdk.",
            ".knkkkkkkkkkkdk.",
            ".knnmnmmnmnmmdk.",
            ".kwYYYYYYYYYYok.",
            ".kooooooooooook.",
            "..kYk......kYk.."]
    base = art(rows)
    def var(on, wall):
        im = base.copy()
        if not on:
            for x in range(3, 13): P(im, x, 6, 't')
        else: P(im, 3, 6, 'W')
        if wall == 'l':                                     # bolted to a wall on its left
            for y in range(5, 15): P(im, 0, y, 'Y' if y % 4 else 'k')
            P(im, 0, 5, 'w')
        if wall == 'r':
            for y in range(5, 15): P(im, 15, y, 'o' if y % 4 else 'k')
        return im
    n = 'nest pod of a MockingByte (1 tile, the art of the MockingByteNest): metal peak roof, light strip (lit = a byte is in), the nest hole, a base on two feet. '
    add('pod_on', 'trim', var(True, None), n + 'Stands on a catwalk or a deck; put plug_dn over it')
    add('pod_off', 'trim', var(False, None), n + 'Empty: strip dark')
    add('pod_l_on', 'trim', var(True, 'l'), n + 'Bolted to the wall on its left; the perch below hangs on its feet (ow_pod_l)')
    add('pod_l_off', 'trim', var(False, 'l'), n + 'Wall on its left, empty')
    add('pod_r_on', 'trim', var(True, 'r'), n + 'Bolted to the wall on its right (ow_pod_r below)')
    add('pod_r_off', 'trim', var(False, 'r'), n + 'Wall on its right, empty')
    for nm, src in (('ow_pod_l', 'ow_l'), ('ow_pod_r', 'ow_r')):
        im = T('ow_m').copy()
        for x0 in (1, 10):
            rect(im, x0, 1, 5, 7, 'k'); plate(im, x0 + 1, 1, x0 + 3, 6, rivets=False); P(im, x0 + 2, 4, 'k'); hl(im, x0 + 1, 0, 3, 'w')
        for y in range(1, 16): im.putpixel((0 if nm == 'ow_pod_l' else 15, y), CL)
        add(nm, 'oneway', im, 'one-way perch end under a wall-mounted pod (%s): two clamps hold the lip to the pod\'s feet, so the perch hangs on the wall above the gate, not on the gate' % ('pod_l_*' if nm.endswith('_l') else 'pod_r_*'))


# ====================================================================== 6. canopy (Ansimuz's leaf crown, from the stage's ForestBKG_v2)
def canopy_tiles():
    b = px.bkg()
    blk = b.crop((240, 12, 272, 60)).convert('RGBA')
    n = 'canopy mass (2 x 3 block, repeats every 2 tiles across and 3 down): the leaf crown of the stage\'s forest background (Ansimuz), opaque'
    for j in range(3):
        for i in range(2): add('can_%d%s' % (j, 'ab'[i]), 'background', blk.crop((i * 16, j * 16, i * 16 + 16, j * 16 + 16)), n)
    fr = b.crop((240, 60, 272, 92)).convert('RGBA')
    fr.putdata([(0, 0, 0, 0) if p[:3] == (0, 0, 0) else p for p in fr.getdata()])
    # keep black inside the leaf mass of the first fringe row (the gaps between leaves), clear it below the leaves
    for j in range(2):
        for i in range(2):
            add('can_f%d%s' % (j, 'ab'[i]), 'background', fr.crop((i * 16, j * 16, i * 16 + 16, j * 16 + 16)),
                'canopy fringe, row %d of 2 under the mass (see-through between the leaf tips)' % (j + 1))


def late():
    """Found by validate_tsx.py: the Floor terrain set had no bottom row, so a painted floor that does not run to the
    map bottom found no tile. Three plinth tiles on horizontal boards close it."""
    for nm, st in (('phf_l', v1.stile_l), ('phf_m', None), ('phf_r', v1.stile_r)):
        im = fill(v1.pat_ph)
        if st: st(im)
        for i, c in enumerate('kwYYYo'): hl(im, 0, 10 + i, 16, c)
        P(im, 3, 13, 'k'); P(im, 12, 13, 'k')
        add(nm, 'solid', im, 'bottom of a floor mass or crib that stands on ground (horizontal boards over a metal plinth); the bottom row of the Floor terrain set')


def bg_depth():
    """v2's remaining background pieces get the same light: a shade side on round and square members, a beveled frame."""
    D, E, O = RGB['d'], RGB['e'], RGB['o']
    for nm in ('stilt', 'stilt_cap', 'stilt_band', 'stilt_mud', 'stilt_base', 'bg_tank_t', 'bg_tank_m', 'bg_tank_b'):
        im = T(nm).copy(); n = 2 if nm.startswith('stilt') else 3
        for y in range(16):
            xs = [x for x in range(16) if im.getpixel((x, y)) == D]
            for x in xs[-n:] if len(xs) > n + 1 else []: im.putpixel((x, y), E)      # the side away from the light
        setim(nm, im)
    names = ('bg_emblem_tl', 'bg_emblem_tr', 'bg_emblem_bl', 'bg_emblem_br')
    big = new(32, 32)
    for i, nm in enumerate(names): big.paste(T(nm), ((i % 2) * 16, (i // 2) * 16))
    for y in range(32):
        for x in range(32):
            if big.getpixel((x, y)) == O and x + y >= 34 and (x >= 26 or y >= 26): big.putpixel((x, y), E)   # the frame's shade sides
    for i, nm in enumerate(names): setim(nm, big.crop(((i % 2) * 16, (i // 2) * 16, (i % 2) * 16 + 16, (i // 2) * 16 + 16)))
    for nm in ('bg_deck_l', 'bg_deck_m', 'bg_deck_r'):
        im = T(nm).copy()
        ys = [y for y in range(16) if any(im.getpixel((x, y))[3] for x in range(16))]
        for x in range(16):
            if im.getpixel((x, ys[-1])) == D: im.putpixel((x, ys[-1]), E)              # the underside
        setim(nm, im)


solids(); doors(); background(); power(); pods(); canopy_tiles(); late(); tall_doors(); bg_depth()
ID = {t['name']: i for i, t in enumerate(TILES)}
kit2.ID.clear(); kit2.ID.update(ID); ID = kit2.ID
