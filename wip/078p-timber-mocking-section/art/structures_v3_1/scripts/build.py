"""Build StructureKit_v3.png (+ 1x), .tsx (role property, terrain sets), the labeled 4x sheet, tiles.md, the legend
sheet, the modules sheet and the seam matrix.   python3 build.py [tag]"""
import os, sys
sys.dont_write_bytecode = True
from scene import *
import joins
import kit3

BG = (24, 24, 36); INK = (235, 211, 32); INK2 = (200, 200, 210)
ROLE_INK = {'solid': (120, 170, 255), 'oneway': (255, 225, 60), 'climb': (90, 230, 120), 'hazard': (255, 90, 90), 'background': (160, 160, 180),
            'foreground': (225, 130, 245), 'trim': (255, 170, 90)}
N = len(TILES); COLS = kit2.COLS; ROWS = (N + COLS - 1) // COLS


def wangid(spec, kind):
    w = [0] * 8
    pos = {'t': 0, 'tr': 1, 'r': 2, 'br': 3, 'b': 4, 'bl': 5, 'l': 6, 'tl': 7}
    for k in spec.split(): w[pos[k]] = 1
    return ','.join(map(str, w))


def sheet():
    one = Image.new('RGBA', (COLS * 16, ROWS * 16), (0, 0, 0, 0))
    for i, t in enumerate(TILES): one.paste(t['im'], ((i % COLS) * 16, (i // COLS) * 16))
    one.save(os.path.join(OUT, 'StructureKit_v3_1x.png'))
    two = one.resize((one.width * 2, one.height * 2), Image.NEAREST); two.save(os.path.join(OUT, 'StructureKit_v3.png'))
    x = ['<?xml version="1.0" encoding="UTF-8"?>',
         '<tileset version="1.10" tiledversion="1.11.0" name="StructureKit_v3" tilewidth="32" tileheight="32" tilecount="%d" columns="%d">' % (ROWS * COLS, COLS),
         ' <image source="StructureKit_v3.png" width="%d" height="%d"/>' % (two.width, two.height)]
    for i, t in enumerate(TILES):
        kind = {'solid': 'solid', 'hazard': 'solid', 'oneway': 'solid', 'climb': 'climb'}.get(t['role'], 'decor')
        x += [' <tile id="%d" type="%s">' % (i, t['role']), '  <properties>', '   <property name="piece" value="%s"/>' % t['name'],
              '   <property name="role" value="%s"/>' % t['role'], '   <property name="kind" value="%s"/>' % kind]
        if t['warn']: x.append('   <property name="warning" type="bool" value="true"/>')
        if t['dep']: x.append('   <property name="deprecated" value="%s"/>' % t['dep'])
        if t.get('was'): x.append('   <property name="v2_name" value="%s"/>' % t['was'])
        x += ['  </properties>']
        if t['name'] in kit3.ANIM:
            x.append('  <animation>')
            for fn, dur in kit3.ANIM[t['name']]: x.append('   <frame tileid="%d" duration="%d"/>' % (ID[fn], dur))
            x.append('  </animation>')
        x += [' </tile>']
    x.append(' <wangsets>')
    for kind, sets in (('corner', joins.CORNER_SETS), ('edge', joins.EDGE_SETS)):
        for name, color, rep, tiles in sets:
            x += ['  <wangset name="%s" type="%s" tile="%d">' % (name, kind, ID[rep]),
                  '   <wangcolor name="%s" color="%s" tile="%d" probability="1"/>' % (name.split(' (')[0].split(',')[0].lower(), color, ID[rep])]
            for nm, spec in sorted(tiles.items(), key=lambda kv: ID[kv[0]]):
                x.append('   <wangtile tileid="%d" wangid="%s"/>' % (ID[nm], wangid(spec, kind)))
            x.append('  </wangset>')
    x += [' </wangsets>', '</tileset>']
    open(os.path.join(OUT, 'StructureKit_v3.tsx'), 'w').write('\n'.join(x) + '\n')
    s = 4; cw, chh = 16 * s + 52, 16 * s + 26
    lab = Image.new('RGB', (COLS * cw + 16, ROWS * chh + 60), BG); d = ImageDraw.Draw(lab)
    d.text((8, 6), 'StructureKit v3: %d tiles (4x). Ids 0-98 = v1, 99-186 = v2 (same ids, redrawn with depth), %d+ = v3. Label color = role; magenta = transparent. ! = warning stripe (only beside a hazard). x = v1 only, do not use in new rooms.' % (N, kit3.V3_FIRST), fill=INK)
    xx = 8
    for k, c in ROLE_INK.items():
        d.rectangle((xx, 24, xx + 10, 34), fill=c); d.text((xx + 14, 23), k, fill=INK2); xx += int(d.textlength(k)) + 34
    for i, t in enumerate(TILES):
        x0, y0 = 8 + (i % COLS) * cw, 46 + (i // COLS) * chh
        cell = Image.new('RGBA', (16, 16), (110, 30, 110, 255)); cell.alpha_composite(t['im'])
        lab.paste(cell.resize((16 * s, 16 * s), Image.NEAREST).convert('RGB'), (x0, y0))
        d.text((x0, y0 + 16 * s + 1), '%d %s' % (i, t['name']), fill=ROLE_INK[t['role']])
        d.text((x0 + 16 * s + 3, y0), ('!' if t['warn'] else '') + ('x' if t['dep'] else ''), fill=(255, 90, 90))
    lab.save(os.path.join(OUT, 'StructureKit_v3_sheet_4x.png'))


def tiles_md():
    L = ['# StructureKit v3: the tiles', '', 'Written by `scripts/build.py`. Tile ids as in `StructureKit_v3.tsx` (10 columns, 32 px tiles). Ids 0-98 are v1, 99-186 v2 (all redrawn or re-shaded in v3), %d and up are new in v3. Renamed in v3 (same id): `bg_saw_a` -> `bg_up_a`, `bg_saw_b` -> `bg_up_b`, `bg_door_t` -> `bg_shutter_t`, `bg_door_b` -> `bg_shutter_b`.' % kit3.V3_FIRST,
         '`warning` = carries a hazard stripe: use it only on a solid beside something that hurts. `v1 only` = kept so that v1 grids stay valid; not for new rooms.', '',
         '| id | piece | role | what |', '|---|---|---|---|']
    for i, t in enumerate(TILES):
        note = t['note'] + (' **warning**' if t['warn'] else '') + (' **' + t['dep'] + '**' if t['dep'] else '')
        L.append('| %d | `%s` | %s | %s |' % (i, t['name'], t['role'], note))
    open(os.path.join(OUT, 'tiles.md'), 'w').write('\n'.join(L) + '\n')


def panel(w, h, fn, backdrop=True, shift=0):
    R = Room('panel', w, h)
    if backdrop: R.backdrop(shift)
    fn(R)
    return R


def titled(parts, cols, s, head, sub=(), dbg=False):
    """parts: [(title, lines, Room)] -> one sheet at scale s."""
    pad = 18; widths = [0] * cols; ys = [0] * cols; place = []
    for i, (t, lines, R) in enumerate(parts):
        c = ys.index(min(ys))
        hh = R.h * 16 * s * (2 if dbg else 1) + 22 + 13 * len(lines) + 14
        place.append((c, ys[c])); ys[c] += hh; widths[c] = max(widths[c], R.w * 16 * s, 300)
    W = sum(widths) + pad * (cols + 1); H = max(ys) + 50 + 14 * len(sub)
    out = Image.new('RGB', (W, H), BG); d = ImageDraw.Draw(out)
    d.text((pad, 8), head, fill=INK)
    for i, ln in enumerate(sub): d.text((pad, 24 + 14 * i), ln, fill=INK2)
    for (t, lines, R), (c, y) in zip(parts, place):
        x0 = pad + sum(widths[:c]) + pad * c; y0 = 34 + 14 * len(sub) + y
        d.text((x0, y0), t, fill=INK)
        for i, ln in enumerate(lines): d.text((x0, y0 + 14 + 13 * i), ln, fill=INK2)
        yy = y0 + 18 + 13 * len(lines)
        out.paste(R.flat().convert('RGB').resize((R.w * 16 * s, R.h * 16 * s), Image.NEAREST), (x0, yy))
        if dbg: out.paste(R.debug().resize((R.w * 16 * s, R.h * 16 * s), Image.NEAREST), (x0, yy + R.h * 16 * s + 2))
    return out


def P(R, layer, text, c=0, r=0):
    for j, ln in enumerate(text.strip('\n').split('\n')): R.row(layer, c, r + j, ln)


def ground(R, r, c0=0, c1=None):
    R.earth |= {(c, rr) for c in range(c0, (c1 if c1 is not None else R.w - 1) + 1) for rr in range(r, R.h)}


def megaman(R, c, floor_r, name='stand', i=0, dx=0, flip_=False):
    m = mm(name, i)
    if flip_: m = px.flip(m)
    R.stamp(m, c * 16 - 16 + dx, px.on_ground(m, floor_r * 16), 'entity')


def finish(R, mmat=None, mud=False):
    for ln in ('bg', 'bg2'): R.layer(ln)
    R.draw_earth(2); R.layer('play'); R.layer('trim')
    if mmat: megaman(R, *mmat)
    if mud: R.draw_mud()
    R.layer('fg')
    return R


# ------------------------------------------------------------------------------------------ legend sheet
def legend():
    def solid(R):
        ground(R, 6); P(R, 'play', '''
. . . . . . . .
. beam_l beam_m beam_r . . . .
. . . . . cap_l cap_m cap_r
. . . . . pv_l win_s pv_r
block1 . . . . foot_l foot_m foot_r
''', 0, 1); finish(R, (3, 6))

    def oneway(R):
        ground(R, 6); P(R, 'play', '''
. . . . . . . .
. . . . ow_l ow_m ow_m ow_r
. . . . . . . .
ow_l ow_sup ow_r . . . . .
''', 0, 1)
        P(R, 'bg', 'strut\nstrut_base', 1, 5); finish(R, (5, 6, 'jump', 0, 0))

    def climb(R):
        ground(R, 6); P(R, 'play', '''
ow_l ladder_ow ow_r . . cap_l cap_m
. ladder . . . pv_l pv
. ladder . . . pv_l pv
. ladder . . . pv_l pv
''', 0, 2)
        P(R, 'play', 'ladder_top\nladder', 6, 0) if False else None
        finish(R)
        R.tile(tree('anchor_r'), 5, 2, 'background')
        for i, p in enumerate(('top_wall_r', 'm1', 'm3', 'bot')): R.tile(vinepiece(p), 4, 2 + i, 'climb')
        megaman(R, 1, 5, 'climb', 0, 8)

    def hazard(R):
        ground(R, 6); P(R, 'play', '''
soffit_m soffit_r saw_dn saw_dn soffit_l soffit_m soffit_m
. . . . . . .
. . . . . . .
. . . . . . .
deck_m deck_r saw_up saw_up deck_l deck_m deck_m
''', 0, 1); finish(R, (6, 5))

    def background(R):
        ground(R, 6)
        P(R, 'bg', '''
bg_roof_l bg_roof_m bg_roof_r . . . .
bg_wall_l back_win bg_wall_r bg_deck_l bg_deck_m bg_deck_m bg_deck_r
bg_wall_l bg_shutter_t bg_wall_r . stilt_cap . .
bg_base_l bg_shutter_b bg_base_r . stilt_base . .
''', 0, 2); P(R, 'bg', 'bgrail_l bgrail_m bgrail_m bgrail_r', 3, 2)
        finish(R, (5, 6))

    def foreground(R):
        ground(R, 6)
        P(R, 'fg', '''
fg_beam fg_beam fg_node fg_beam fg_beam fg_beam fg_beam
. . fg_post . . . .
. . fg_post_band . . . .
. . fg_post . . . .
. . fg_post . . . .
. . fg_post_base . . . .
''', 0, 0)
        P(R, 'play', 'beam_l beam_m beam_r', 4, 3); P(R, 'trim', 'lamp_hang', 5, 4); P(R, 'trim', 'brace_r', 4, 4) if False else None
        finish(R, (2, 6, 'run', 1, 6))

    def allroles(R):
        ground(R, 9, 0, 5); ground(R, 9, 13, 21)
        for c in range(6, 13):
            for r in (9, 10): R.coll[(c, r)] = 'm'
            R.earth.add((c, 11))
        R.mass({(c, r) for c in (0, 1) for r in range(0, 6)}, hung=True)
        P(R, 'play', 'way_r pv_r\nsoffit_lamp soffit_r', 0, 4)
        P(R, 'play', 'ow_l ow_m ow_sup ow_m ladder_ow ow_r', 6, 4)
        for r in range(5, 9): R.put('play', 10, r, 'ladder')
        P(R, 'bg', 'strut\nstrut\nstrut\nstrut_mud', 8, 5)
        R.mass({(c, r) for c in range(14, 18) for r in range(5, 9)}); P(R, 'play', 'pv_l win_s pv pv_r', 14, 6)
        P(R, 'play', 'deck_l haz_band saw_up saw_up haz_band deck_r', 16, 9) if False else None
        R.mass({(c, 2) for c in range(13, 20)}); R.put('play', 16, 2, 'beam_m2')
        P(R, 'play', 'post_mid\npost_mud', 12, 7) if False else None
        P(R, 'bg', 'bg_roof_l bg_roof_m bg_roof_r\nbg_wall_l back_win bg_wall_r\nbg_base_l bg_base bg_base_r', 2, 6)
        P(R, 'fg', 'fg_node\nfg_post\nfg_post_band\nfg_post\nfg_post\nfg_post\nfg_post\nfg_post\nfg_post_base', 19, 0) if False else None
        P(R, 'fg', 'fg_post\nfg_post_band\nfg_post\nfg_post_base', 19, 5)
        P(R, 'trim', 'lamp_hang', 15, 3)
        P(R, 'play', 'saw_up saw_up', 20, 8); P(R, 'play', 'haz_band', 19, 9) if False else None
        for ln in ('bg', 'bg2'): R.layer(ln)
        R.draw_earth(2); R.layer('play'); R.layer('trim')
        megaman(R, 4, 9); megaman(R, 8, 4, 'run', 1)
        R.draw_mud()
        R.stamp(draft('bayou_r1/1x/Specials1/SinkingLog/log.png'), 6 * 16 + 4, 9 * 16 - 4, 'moving')
        R.stamp(tbs_lily(), 11 * 16 - 8, 9 * 16 + 2 - 16, 'bounce')
        R.layer('fg')

    parts = [
        ('SOLID: you stand on it, you bump into it', ['Bright frame (yellow metal, light wood) on black gaps; a full tile.', 'Every top you can stand on carries the yellow rail.',
                                                       'A wall ends in a stile, a plinth or a soffit: never in raw boards.'], panel(8, 8, solid, shift=40)),
        ('ONE-WAY: jump up through it, stand on it', ['A thin lip with green pass lights; under it an OPEN truss.', 'You see the background through it: see-through = jump-through.',
                                                       'Supports (struts, hangers) are background pieces.'], panel(8, 8, oneway, shift=120)),
        ('CLIMB: ladder, cable vine', ['Ladder: two wood rails, bright metal rungs, nothing behind them.', 'Cable vine (vine_r4): the bright twisted cords, only on a vine',
                                       'you can climb; it hangs from an anchor (trees_r2).'], panel(8, 8, climb, shift=200)),
        ('HAZARD: it hurts', ['Grey saw teeth on a hazard-striped base.', 'Yellow-black stripes appear ONLY on and beside a hazard', '(haz_band, post_haz, beam_haz, sill_*): never as decoration.'],
         panel(8, 8, hazard, shift=280)),
        ('BACKGROUND: buildings behind the play layer', ['Shade tones only (dark brown, olive, dark red, dark green):', 'no yellow, no light wood, no white, no light edge.',
                                                          'You walk in front of it; it never has a body.'], panel(8, 8, background, shift=360)),
        ('FOREGROUND and TRIM', ['Foreground posts and beams: black-edged, 4 px, dark; they', 'hide at most 2 px of anything. Trim (lamp, brace, pulley):',
                                 'thin, hangs on a solid, has no flat top.'], panel(8, 8, foreground, shift=440)),
    ]
    a = titled(parts, 3, 3, 'StructureKit v3: the read rules (legend sheet, 3x; under each picture the same picture with the roles tinted)',
               ['blue = solid, yellow = one-way, green = climb, red = hazard, grey = background, magenta = foreground, orange = trim. Rules in kit_rules.md.'], dbg=True)
    R = panel(22, 12, allroles, shift=60)
    b = titled([('All roles in one scene (2x), and its tint: gate header, bank, mud with a log and a pad, catwalk on a strut with a ladder, a house (solid) before a booth (background), saw teeth, a foreground post', [], R)], 1, 2, '', dbg=True)
    out = Image.new('RGB', (max(a.width, b.width), a.height + b.height + 34), BG); out.paste(a, (0, 0)); out.paste(b, (0, a.height))
    out.paste(legend_bar(out.width), (0, out.height - 34))
    out.save(os.path.join(OUT, 'legend_sheet.png'))


def tbs_lily():
    return Image.open(os.path.join(OUT, 'LilyPad', 'still.png')).convert('RGBA').crop((0, 0, 32, 16))


# ------------------------------------------------------------------------------------------ modules sheet
def modules():
    def plat(R):
        ground(R, 6); x = 1
        for w in (1, 2, 3, 5):
            R.mass({(x + i, 4) for i in range(w)}); R.mass({(x + i, r) for i in range(w) for r in (1, 2)}); x += w + 1
        finish(R)

    def cat(R):
        ground(R, 6)
        P(R, 'play', 'ow_1 . ow_l ow_r . ow_l ow_sup ow_m ow_m ow_m ow_sup ow_r', 0, 2)
        for c in (6, 10): P(R, 'bg', 'strut\nstrut\nstrut_base', c, 3)
        P(R, 'bg', 'strut_x', 6, 4) if False else None
        P(R, 'play', 'cap_r ow_m ow_m ow_m cap_l', 3, 0) if False else None
        finish(R, (8, 2, 'run', 2))

    def walls(R):
        ground(R, 7); x = 1
        for hgt in (1, 2, 3, 5): R.mass({(x, 6 - i) for i in range(hgt)}); x += 2
        for hgt in (2, 4): R.mass({(x + j, 6 - i) for i in range(hgt) for j in (0, 1)}); x += 3
        R.put('play', 7, 4, 'post_collar')
        finish(R)

    def stairs(R):
        ground(R, 6)
        cells = {(c, r) for c in range(0, 5) for r in range(5 - c, 6)} | {(c, r) for c in range(5, 8) for r in range(1, 6)} | {(c, r) for c in range(8, 11) for r in range(c - 6, 6)}
        R.mass(cells)
        for c in range(0, 4): R.put('play', c, 5 - c, 'step_r' if c else 'cap_l') if False else None
        for c in range(1, 5): R.put('play', c, 5 - c, 'cap_l')
        R.put('play', 0, 5, 'cap_l')
        for c in range(1, 5): R.put('play', c, 6 - c, 'in_tl') if c < 5 else None
        finish(R, (6, 1))

    def stairs2(R):
        ground(R, 6)
        for c in range(0, 4):
            R.mass({(2 * c + i, r) for i in (0, 1) for r in range(5 - c, 6)} )
        cells = {(1 + 2 * c + i, r) for c in range(4) for i in (0, 1) for r in range(5 - c, 6)}
        R.L['play'].clear(); R.mass(cells)
        for c in range(0, 3): R.put('play', 2 * c + 2, 5 - c, 'step_r')
        finish(R, (8, 2))

    def door(R):
        ground(R, 7)
        wall = {(c, r) for c in range(0, 9) for r in range(1, 7)} - {(c, r) for c in (3, 4) for r in (5, 6)} - {(7, r) for r in (5, 6)}
        R.mass(wall)
        P(R, 'play', 'soffit_lamp soffit_m', 3, 4); R.put('play', 7, 4, 'soffit_lamp'); R.put('play', 2, 3, 'way_r'); R.put('play', 5, 3, 'way_l')
        P(R, 'bg', 'back_sh back_sh\nback_h back_h', 3, 5); P(R, 'bg', 'back_sh\nback_h', 7, 5)
        finish(R, (4, 7))

    def gateframe(R):
        ground(R, 7)
        R.mass({(c, r) for c in (0, 1) for r in range(0, 4)}, hung=True); R.mass({(c, r) for c in (6, 7) for r in range(0, 4)}, hung=True)
        P(R, 'play', 'beam_m beam_m sign_l sign_m sign_r beam_m beam_m beam_m', 0, 0) if False else None
        P(R, 'play', 'emblem_tl emblem_tr\nemblem_bl emblem_br\nway_r pv_r\nsoffit_lamp soffit_r', 0, 0)
        P(R, 'play', 'pv_l pv\npv_l win_s\npv_l way_r\nsoffit_l soffit_lamp', 6, 0)
        R.stamp(game('Gates/standard/closed.png').resize((32, 48), Image.NEAREST), 0, 4 * 16, 'entity')
        R.stamp(game('Gates/standard/closed.png').resize((32, 48), Image.NEAREST), 6 * 16, 4 * 16, 'entity')
        finish(R, (4, 7))

    def piers(R):
        for c in range(0, 10):
            R.coll[(c, 5)] = 'm'; R.coll[(c, 6)] = 'm'; R.earth.add((c, 7))
        P(R, 'play', 'beam_l node beam_m beam_m2 node beam_r', 0, 1)
        for c in (1, 4): P(R, 'play', 'post_mid\npost_collar\npost_mud', c, 2)
        P(R, 'play', 'ow_l ow_sup ow_m ow_r', 6, 1) if False else None
        P(R, 'bg', 'bg_deck_l bg_deck_m bg_deck_m bg_deck_r', 6, 2); P(R, 'bg', 'stilt_cap\nstilt_mud', 7, 3); P(R, 'bg', 'stilt_cap\nstilt_mud', 9, 3) if False else None
        P(R, 'bg', 'stilt_cap\nstilt_mud', 8, 3)
        finish(R, mud=True)

    def hung(R):
        ground(R, 7)
        R.mass({(c, r) for c in range(0, 7) for r in (0, 1)} | {(c, r) for c in (2, 3, 4) for r in (2,)}, hung=True)
        P(R, 'trim', 'lamp_hang', 0, 2); P(R, 'trim', 'pulley\nrope\nhook', 6, 2)
        R.mass({(8, r) for r in range(0, 4)}, hung=True)
        finish(R, (5, 7))

    def arena(R):
        P(R, 'play', 'ar_corner_tl ar_top ar_top crest_l crest_r ar_top ar_top ar_corner_tr', 0, 0)
        for r in (1, 2, 3): R.put('play', 0, r, 'ar_wall_l'); R.put('play', 7, r, 'ar_wall_r')
        R.put('play', 0, 4, 'ar_gate_l'); R.put('play', 7, 4, 'ar_gate_r')
        P(R, 'play', 'ow_wall_l ow_r . . . . ow_l ow_wall_r', 0, 5) if False else None
        P(R, 'play', 'ow_wall_l ow_r', 1, 5); P(R, 'play', 'ow_l ow_wall_r', 5, 5)
        P(R, 'play', 'deck_m deck_m deck_clamp deck_m deck_m deck_clamp deck_m deck_m', 0, 8)
        for r in range(1, 8):
            for c in range(1, 7): R.put('bg', c, r, 'back_rail' if r == 5 else 'back_h' if r > 5 else 'back')
        P(R, 'bg', 'bg_emblem_tl bg_emblem_tr\nbg_emblem_bl bg_emblem_br', 3, 2)
        finish(R, (4, 8))
        for c in (-1, 7): R.stamp(game('Gates/standard/closed.png').resize((32, 48), Image.NEAREST), c * 16, 5 * 16, 'entity')

    def facades(R):
        ground(R, 7)
        P(R, 'bg', 'bg_pk_l bg_pk_r\nbg_wall_sh_l bg_wall_sh_r\nbg_base_l bg_base_r', 0, 4)
        P(R, 'bg', 'bg_up_a bg_up_b bg_dn_a bg_dn_b\nbg_wall_l back_win_lit back_win bg_wall_r\nbg_wall_l bg_gdoor_tl bg_gdoor_tr bg_wall_r\nbg_base_l bg_gdoor_bl bg_gdoor_br bg_base_r', 3, 3)
        P(R, 'bg', 'bg_roof_l bg_roof_m bg_roof_m bg_roof_m bg_roof_r\nbg_wall_sh_l back_sh back_sh back_sh bg_wall_sh_r\nbg_wall_l bg_shutter_t back_win bg_gvent bg_wall_r\nbg_base_l bg_shutter_b bg_base bg_base bg_base_r', 9, 3)
        P(R, 'bg', 'bg_tank_t\nbg_tank_m\nbg_tank_m\nbg_tank_b', 8, 3)
        P(R, 'bg', 'bg_logs bg_logs', 17, 6)
        finish(R, (3, 7))

    def fg(R):
        ground(R, 7)
        P(R, 'fg', 'fg_beam fg_node fg_beam fg_beam fg_beam fg_node fg_beam', 0, 0)
        for c in (1, 5): P(R, 'fg', 'fg_post\nfg_post\nfg_post_band\nfg_post\nfg_post\nfg_post_base', c, 1)
        P(R, 'play', 'cap_l cap_m cap_r\nfoot_l foot_m foot_r', 2, 5) if False else None
        finish(R, (5, 7, 'run', 1, 4))

    def lines(R):
        ground(R, 7)
        P(R, 'play', '''
node_rb beam_m node_t_d beam_m2 node_lb . beam_l beam_m beam_r
post_mid . post_mid . post_mid . . . .
node_t_r beam_m node beam_m node_t_l . post_cap . .
post_mid . post_mid . post_mid . post_mid . .
post_base . post_base . post_base . post_base . .
''', 0, 2); finish(R)

    def check(R):
        ground(R, 6, 0, 1); ground(R, 6, 8, 9)
        R.mass({(c, r) for c in range(2, 8) for r in (6, 7)}, top='deck', body='ph')
        R.put('play', 4, 6, 'deck_check'); R.put('play', 5, 6, 'deck_check')
        P(R, 'bg', 'check_t\ncheck_b', 3, 4); P(R, 'bg', 'check_t\ncheck_b', 6, 4)
        finish(R, (4, 6))

    parts = [
        ('1. Platform caps, widths 1, 2, 3, 5 (N): thin (beam) and 2 thick', ['beam_l beam_m.. beam_r | cap_l cap_m.. cap_r over foot_*; 1 wide: block1, post_cap', 'Laid by the terrain rules of autotile.md.'], panel(16, 7, plat, shift=30)),
        ('2. One-way catwalk spans, a support every 4 tiles', ['ow_1 | ow_l ow_r | ow_l ow_sup ow_m ow_m ow_m ow_sup ow_r on struts (background)'], panel(12, 7, cat, shift=90)),
        ('3. Wall columns: 1 wide heights 1, 2, 3, 5; 2 wide heights 2, 4', ['post_cap / post_mid (post_collar every 3) / post_base; cap_* / pv_* / foot_*'], panel(15, 8, walls, shift=150)),
        ('4. Stairs: 1-tile steps', ['Every tread is cap_l (the riser below it is pv_l with in_tl in the corner).'], panel(11, 7, stairs, shift=210)),
        ('5. Stairs: 2-tile treads with step_r', ['step_r = the rail ends in a clamp at the next riser.'], panel(10, 7, stairs2, shift=240)),
        ('6. Doorways in a wall: 2 tiles of clearance', ['soffit_lamp / soffit_m over the opening, way_r / way_l beside it,', 'the dark inside (back, back_h) behind it.'], panel(9, 8, door, shift=270)),
        ('7. Room-transition gates (3 high, the game\'s Gate sprite)', ['Gatehouse above the gate: emblem or window, way plate, soffit_lamp.'], panel(8, 8, gateframe, shift=330)),
        ('8. Piers that meet mud: solid (post_mud) and background (stilt_mud)', ['The pier tile sits in the cell above the mud surface.'], panel(10, 8, piers, shift=390)),
        ('9. Hanging masses: ceiling with soffit, pylon, trim', ['Terrain set "Mass, hanging": cap or room edge on top, soffit_* below.'], panel(9, 8, hung, shift=450)),
        ('10. Arena frame (mini): corners, ceiling with the crest, walls, gate heads, perches', ['ar_* + crest_l crest_r + ow_wall_l / ow_wall_r; back wall with the dim emblem.'], panel(8, 9, arena, shift=500)),
        ('11. Background buildings: peak booth, gable house with a glass door, front-roof shed; silo; log rack', ['Roofs: bg_pk_* (2 wide), bg_up_a..bg_dn_b (gable, 4 wide), bg_roof_* (any width).'], panel(19, 8, facades, shift=560)),
        ('12. Foreground frame: posts and a top beam', ['Only 4 px wide; the player stays readable behind it.'], panel(7, 8, fg, shift=600)),
        ('13. Lines: beams and posts with nodes (terrain set "Lines")', ['node_* = the node for each corner and T (same pixels).'], panel(9, 8, lines, shift=640)),
        ('14. Checkpoint: deck_check plates (player 1 and 2) and two beacons', [], panel(10, 8, check, shift=20)),
    ]
    titled(parts, 3, 3, 'StructureKit v3: the modules a level designer stretches (3x). Every picture is built from kit tiles; masses are laid by the terrain rules.',
           ['Mega Man is the game sprite at game scale. Tile names in tiles.md; how to paint them in Tiled: autotile.md.']).save(os.path.join(OUT, 'modules_sheet.png'))


# ------------------------------------------------------------------------------------------ seam matrix
def seams():
    s = 3; rowh = 16 * s + 20
    # A: every run of joins.py
    wA = max(len(t.split()) for _, t, _ in joins.H) * 16 * s + 330
    A = Image.new('RGB', (wA, len(joins.H) * rowh + 30), BG); d = ImageDraw.Draw(A)
    d.text((8, 6), 'A. Horizontal joins: every legal run (joins.py H). Neighbours in a run are legal joins.', fill=INK)
    for i, (nm, tiles, rows) in enumerate(joins.H):
        y = 26 + i * rowh; names = tiles.split()
        im = Image.new('RGBA', (len(names) * 16, 16), (0, 0, 0, 255))
        for j, n in enumerate(names): im.alpha_composite(T(n), (j * 16, 0))
        A.paste(im.resize((im.width * s, 16 * s), Image.NEAREST).convert('RGB'), (320, y))
        d.text((8, y + 4), '%d. %s' % (i + 1, nm), fill=INK2); d.text((8, y + 18), tiles[:52], fill=(130, 130, 150))
    colw = 16 * s + 150; hmax = max(len(t.split()) for _, t, _ in joins.V) * 16 * s
    per = 10; nrow = (len(joins.V) + per - 1) // per
    B = Image.new('RGB', (per * colw + 16, nrow * (hmax + 40) + 30), BG); d = ImageDraw.Draw(B)
    d.text((8, 6), 'B. Vertical joins: every legal stack (joins.py V), top to bottom.', fill=INK)
    for i, (nm, tiles, cols) in enumerate(joins.V):
        x = 8 + (i % per) * colw; y = 26 + (i // per) * (hmax + 40); names = tiles.split()
        im = Image.new('RGBA', (16, len(names) * 16), (0, 0, 0, 255))
        for j, n in enumerate(names): im.alpha_composite(T(n), (0, j * 16))
        B.paste(im.resize((16 * s, im.height * s), Image.NEAREST).convert('RGB'), (x, y + 16))
        d.text((x, y), ('%d. %s' % (i + 1, nm))[:26], fill=INK2)
        for j, n in enumerate(names): d.text((x + 16 * s + 4, y + 16 + j * 16 * s + 16), n, fill=(130, 130, 150))
    core = ['cap_m', 'deck_m', 'deck_check', 'step_r', 'beam_m', 'node', 'block1', 'pv', 'ph', 'in_tr', 'soffit_m', 'soffit_lamp', 'foot_m', 'way_r', 'post_mid', 'post_mud',
            'ar_top', 'ar_wall_l', 'crest_l', 'ow_m', 'ow_sup', 'ow_wall_l', 'ladder_ow', 'saw_up', 'back', 'bg_roof_m', 'bg_deck_m', 'stilt', 'strut', 'fg_post']
    n = len(core); gap = 4; cw, chh = 32 + gap, 16 + gap
    hm = Image.new('RGBA', (n * cw + 8, n * chh + 8), (0, 0, 0, 255))
    for j, a in enumerate(core):
        for i, b in enumerate(core):
            hm.alpha_composite(T(a), (4 + i * cw, 4 + j * chh)); hm.alpha_composite(T(b), (20 + i * cw, 4 + j * chh))
    vm = Image.new('RGBA', (n * (16 + gap) + 8, n * (32 + gap) + 8), (0, 0, 0, 255))
    for j, a in enumerate(core):
        for i, b in enumerate(core):
            vm.alpha_composite(T(a), (4 + i * (16 + gap), 4 + j * (32 + gap))); vm.alpha_composite(T(b), (4 + i * (16 + gap), 20 + j * (32 + gap)))
    C = Image.new('RGB', (hm.width * 2 + vm.width * 2 + 40, max(hm.height, vm.height) * 2 + 60), BG); d = ImageDraw.Draw(C)
    d.text((8, 6), 'C. Stress matrix (2x): 30 v2 core tiles, each beside each (left) and each over each (right), legal or not: a part either continues or ends in a gap or a closed edge.', fill=INK)
    d.text((8, 20), 'Order: ' + ', '.join(core), fill=INK2)
    C.paste(hm.resize((hm.width * 2, hm.height * 2), Image.NEAREST).convert('RGB'), (8, 40)); C.paste(vm.resize((vm.width * 2, vm.height * 2), Image.NEAREST).convert('RGB'), (hm.width * 2 + 24, 40))
    W = max(A.width, B.width, C.width); out = Image.new('RGB', (W, A.height + B.height + C.height + 20), BG)
    out.paste(A, (0, 0)); out.paste(B, (0, A.height + 6)); out.paste(C, (0, A.height + B.height + 12))
    out.save(os.path.join(OUT, 'seam_matrix.png'))
    return A, B


if __name__ == '__main__':
    tag = sys.argv[1] if len(sys.argv) > 1 else None
    sheet(); tiles_md(); legend(); modules(); seams()
    if tag:
        import shutil
        for f in ('legend_sheet.png', 'modules_sheet.png', 'StructureKit_v3_sheet_4x.png'): shutil.copy(os.path.join(OUT, f), os.path.join(OUT, 'passes', '%s_%s' % (tag, f)))
    print('tiles', N)
