"""The comparison sheets of structures_v3: mud beside the game's water, the glass doors with and without the mock
reflection, the tree-power story, v2 / v3 / Ansimuz at one scale, and the before(v2) / after(v3) pairs of the mockups.
python3 sheets.py [tag]"""
import os, sys
sys.dont_write_bytecode = True
from scene import *
import rooms
import mud as M
from PIL import ImageDraw
BG = (24, 24, 36); INK = (235, 211, 32); INK2 = (205, 205, 215)
V2 = os.path.join(ART, 'structures_v2')


def up(im, s): return im.resize((im.width * s, im.height * s), Image.NEAREST)


def text_sheet(blocks, head, sub=(), cols=1, pad=14):
    """blocks: [(title, [lines], PIL image)] stacked in `cols` columns."""
    colw = [0] * cols; coly = [0] * cols; place = []
    for i, (t, lines, im) in enumerate(blocks):
        c = coly.index(min(coly)); place.append((c, coly[c]))
        coly[c] += im.height + 20 + 13 * len(lines) + pad; colw[c] = max(colw[c], im.width, 360)
    W = sum(colw) + pad * (cols + 1); H = max(coly) + 34 + 14 * len(sub)
    out = Image.new('RGB', (W, H), BG); d = ImageDraw.Draw(out); d.text((pad, 8), head, fill=INK)
    for i, ln in enumerate(sub): d.text((pad, 24 + 14 * i), ln, fill=INK2)
    for (t, lines, im), (c, y) in zip(blocks, place):
        x0 = pad + sum(colw[:c]) + pad * c; y0 = 30 + 14 * len(sub) + y
        d.text((x0, y0), t, fill=INK)
        for i, ln in enumerate(lines): d.text((x0, y0 + 14 + 13 * i), ln, fill=INK2)
        out.paste(im.convert('RGB'), (x0, y0 + 18 + 13 * len(lines)))
    return out


# ---------------------------------------------------------------------------------- mud beside the live water
def liquid_scene(t=0):
    """Two pools in one bank, left the game's water exactly as Water.kt draws it, right the mud. Each pool is 1 tile
    deep at its left (wade) and 2 deep at its right; Mega Man stands in both (still), a log and a pad lie on the mud."""
    R = Room('liquid', 24, 9, t=t)
    E = {(c, r) for c in range(24) for r in (7, 8)} | {(c, r) for c in (0, 1, 10, 11, 12, 13, 22, 23) for r in (5, 6)}
    water = {(c, 6) for c in range(2, 10)} | {(c, 7) for c in range(6, 10)}
    mudc = {(c, 6) for c in range(14, 22)} | {(c, 7) for c in range(18, 22)}
    E -= water | mudc
    R.earth = E
    for k in mudc: R.coll[k] = 'm'
    trunk_cols = (11,)
    for c in trunk_cols: rooms.trunk(R, c, 0, 4, base=True)
    rooms.canopy(R, 1, range(24), fringe=1)
    R.backdrop(96); R.layer('bg'); R.draw_earth(4)
    for k in water: R.coll[k] = 'w'
    m = mm('stand')
    def behind(im): put(im, m, 3 * 16 - 8, px.on_ground(m, 112)); put(im, px.flip(mm('stand_shoot')), 7 * 16 - 8, px.on_ground(mm('stand_shoot'), 128))
    M.draw_liquid(R.im, water, t // 100, 'water', behind=behind)
    R.sprite(m, 15 * 16 - 8, px.on_ground(m, 112), wade=True)
    s2 = px.flip(mm('stand_shoot')); R.sprite(s2, 19 * 16 - 8, px.on_ground(s2, 128), wade=True)
    R.draw_mud()
    rooms.pad(R, 16, 6, 0); R.stamp(draft('bayou_r1/1x/Specials1/SinkingLog/log.png'), 19 * 16 + 8, 6 * 16 - 1, 'moving')
    R.layer('can')
    return R


def mud_vs_water(tag=None):
    strips = []
    for n in M.NAMES:
        fw, fm = M.frames(n, None), M.frames(n)
        row = Image.new('RGBA', (len(fw) * 18 * 2 + 30, 16), (40, 40, 60, 255))
        for i, f in enumerate(fw): row.alpha_composite(Image.new('RGBA', (16, 16), (0, 0, 0, 255)), (i * 18, 0)); row.alpha_composite(f, (i * 18, 0))
        for i, f in enumerate(fm): row.alpha_composite(Image.new('RGBA', (16, 16), (0, 0, 0, 255)), (len(fw) * 18 + 30 + i * 18, 0)); row.alpha_composite(f, (len(fw) * 18 + 30 + i * 18, 0))
        strips.append((n + ('.png: 2 x 2 frames of 16 px, 0.1 s each' if len(fw) == 4 else '.png: 16 x 16, one frame') + '   (left: Water_v2, right: Mud)', [], up(row, 5)))
    comp = []
    for f in range(4):
        R = Room('c', 9, 3); cells = {(c, r) for c in range(0, 4) for r in (1, 2)}; cm = {(c, r) for c in range(5, 9) for r in (1, 2)}
        R.backdrop(200 + 0); M.draw_liquid(R.im, cells, f, 'water'); M.draw_liquid(R.im, cm, f, 'mud'); comp.append(R.flat())
    row = Image.new('RGBA', (4 * (9 * 16 + 6), 48), (40, 40, 60, 255))
    for i, c in enumerate(comp): row.alpha_composite(c, (i * (9 * 16 + 6), 0))
    blocks = strips + [('The 4 frames composed as Water.kt composes them, over the forest background (water: body at alpha 0.2; mud: opaque)', [], up(row, 3)),
                       ('In a room (3x): the game\'s water (left) and the mud (right); 1 deep where Mega Man wades, 2 deep at the right',
                        ['Water: the sprite shows through the 20% body. Mud: opaque; what is under the surface is a flat 503000 silhouette (specs/bayou_terrain.md).',
                         'On the mud: the lily pad with the light body (LilyPad/still.png) and a SinkingLog.'], up(liquid_scene(0).flat(), 3))]
    out = text_sheet(blocks, 'Mud v3 = the water\'s construction in mud colors. Same files, sizes, frame layout and timing as Specials1/Water_v2; the wave line is the water\'s line pixel for pixel.',
                     ['Mud colors (THEME.md, NES): 503000 / AC7C00 / F8D878. What differs from the water: a dark lip under the wave line, an opaque body, a few dark flecks.'])
    out.save(os.path.join(OUT, 'mud_vs_water_sheet.png'))
    if tag: out.save(os.path.join(OUT, 'passes', tag + '_mud_vs_water_sheet.png'))


# ---------------------------------------------------------------------------------- glass doors
def door_panel(kind, reflect, enemy=False):
    R = Room('door', 7, 4)
    for c in range(7): R.earth.add((c, 3))
    if kind == 'solid':
        R.mass({(c, r) for c in range(1, 5) for r in (0, 1, 2)})
        R.row('play', 1, 1, 'pv_l door_tl door_tr pv_r'); R.row('play', 1, 2, 'foot_l door2_bl door2_br foot_r')
    else:
        n = 3 if kind.startswith('bg3') else 2
        mid = ['bg_gdoor_tm'] * (n - 2); midb = ['bg_gdoor_bm'] * (n - 2)
        tall = kind.endswith('t')
        if tall:
            R.row('bg', 0, 0, ['bg_wall_sh_l', 'back_sh', 'bg_gdoor_tl'] + mid + ['bg_gdoor_tr', 'back_sh', 'bg_wall_sh_r'][:7 - 3 - len(mid)])
            R.row('bg', 0, 1, ['bg_wall_l', 'back', 'bg_gdoor_ml'] + ['bg_gdoor_mm'] * (n - 2) + ['bg_gdoor_mr', 'back', 'bg_wall_r'][:7 - 3 - len(mid)])
        else:
            R.row('bg', 0, 0, ['bg_wall_sh_l'] + ['back_sh'] * 5 + ['bg_wall_sh_r'])
            R.row('bg', 0, 1, ['bg_wall_l', 'back', 'bg_gdoor_tl'] + mid + ['bg_gdoor_tr', 'back', 'bg_wall_r'][:7 - 3 - len(mid)])
        R.row('bg', 0, 2, ['bg_base_l', 'bg_base', 'bg_gdoor_bl'] + midb + ['bg_gdoor_br', 'bg_base', 'bg_base_r'][:7 - 3 - len(mid)])
    R.backdrop(130); R.layer('bg'); R.draw_earth(2); R.layer('play')
    if kind != 'solid':
        m = mm('stand'); x = 3 * 16 - 10; R.sprite(m, x, px.on_ground(m, 48), reflect=-6 if reflect else 0)
        if enemy:
            e = game('Enemies1/MockingByte/hover.png').crop((0, 0, 24, 24)); R.sprite(e, 4 * 16 + 2, 12, reflect=-5 if reflect else 0)
    return R


def doors(tag=None):
    blocks = []
    for kind, title in (('bg3t', 'Background door, 3 wide and 3 high (rows _t* / _m* / _b*; the size used in mother_room and room15)'),
                        ('bg2', 'Background door, 2 wide and 2 high (bg_gdoor_tl _tr / _bl _br; the size on the far buildings)')):
        a, b = door_panel(kind, False, kind == 'bg3t').flat(), door_panel(kind, True, kind == 'bg3t').flat()
        pair = Image.new('RGBA', (a.width * 2 + 8, a.height), (40, 40, 60, 255)); pair.alpha_composite(a, (0, 0)); pair.alpha_composite(b, (a.width + 8, 0))
        blocks.append((title + ': without the reflection (left), with the static mock (right)', [], up(pair, 4)))
    s = door_panel('solid', False).flat()
    blocks.append(('Door in a solid wall (door_tl door_tr / door2_bl door2_br): nothing can stand in front of a solid, so it never shows a reflection', [], up(s, 4)))
    out = text_sheet(blocks, 'Glass doors (owner, 2026-12-12 19:00): shut sliding doors, black-tinted glass with a small sheen. Not entrances: red lock lamp, pull bars, no opening.',
                     ['The glass is one flat color, 00262D; the sheen is 105C68 (2 thin streaks per pane). Mock of the reflection: a flat grey (3C3C3C) silhouette of the sprite,',
                      'shifted 6 px (the glass is behind the player), clipped to the glass pixels, under the sheen. Static mock only: the effect itself is the engineer\'s study.'])
    out.save(os.path.join(OUT, 'glass_door_sheet.png'))
    if tag: out.save(os.path.join(OUT, 'passes', tag + '_glass_door_sheet.png'))


# ---------------------------------------------------------------------------------- the tree-power story
def power_scene(t=0):
    R = Room('power', 24, 11, t=t)
    for c in range(24):
        for r in (9, 10): R.earth.add((c, r))
    rooms.trunk(R, 2, 0, 8, straps=(3, 7)); rooms.generator(R, 2, 4, up=True)
    R.put('bg2', 3, 2, 'tray_v'); R.put('bg2', 3, 1, 'tray_v'); R.put('bg2', 3, 3, 'tray_v')
    # plug 1: down and into the machine house (solid) beside the tree
    R.put('bg2', 2, 6, 'tray_ur'); R.put('bg2', 3, 6, 'plug_r')
    R.mass({(c, r) for c in (4, 5, 6) for r in (5, 6, 7, 8)}); R.row('play', 4, 6, 'pv_l vent pv_r'); R.row('play', 4, 7, 'pv_l win_s pv_r'); R.put('trim', 4, 6, 'wsock_l')
    R.put('trim', 2, 9, 'wsock_off') if False else None
    # the canopy carries the vines on: a lamp, a pod on a catwalk, a far house
    for c in (8,): R.put('trim', c, 2, 'lamp_cord')
    R.row('play', 9, 5, 'ow_l ow_m ow_r')
    for c in (9, 11):
        for r in range(2, 5): R.put('bg', c, r, 'hang')
    R.put('trim', 10, 4, 'pod_on'); R.put('bg2', 10, 3, 'plug_dn'); R.put('bg2', 10, 2, 'tray_v')
    rooms.building(R, 13, 5, ['bg_up_a bg_up_b bg_dn_a bg_dn_b', 'bg_wall_l back_win_lit back_win_lit bg_wall_r', 'bg_wall_l bg_gdoor_tl bg_gdoor_tr bg_wall_r', 'bg_base_l bg_gdoor_bl bg_gdoor_br bg_base_r'])
    for r in (2, 3, 4, 5): R.put('bg2', 12, r, 'tray_v')
    R.put('bg2', 12, 6, 'plug_dr'); R.put('bg2', 13, 6, 'sock_l')
    # the unplugged slack: a climbable vine on a limb, its plug dangling; an empty socket waits beside it
    rooms.trunk(R, 21, 0, 8); R.row('bg', 18, 2, 'limb_end_l limb_vine limb_root_r')
    R.put('bg2', 21, 7, 'sock_off')
    rooms.canopy(R, 1, range(24), fringe=1)
    R.backdrop(60); R.layer('bg'); R.layer('bg2'); R.draw_earth(6); R.layer('play'); R.layer('trim')
    rooms.bird_in(R, 10, 4)
    rooms.vine(R, 19, 3, ('top', 'm1', 'm3', 'm2', 'bot'))
    m = mm('stand'); R.sprite(m, 16 * 16, px.on_ground(m, 144))
    R.layer('can')
    return R


def power(tag=None):
    R = power_scene(0)
    blocks = [('The tree-power story in one picture (3x), no text in the art', [
        '1. GENERATOR TREE: a steel meter box bolted to the trunk (white dial with a needle, three lamps, a bolt plate, a bar meter, a socket strip). Collars above and below it.',
        '2. GROWN WIRING: cable-vines (blue + green strands, as the climbable vine, but dark and thin) leave its plugs in trays, up into the canopy and down.',
        '3. PLUGGED IN: a vine ends in a grey plug in a socket with a green LED: the machine house, the nest pod, the far house (lit windows), the lamp.',
        '4. UNPLUGGED SLACK: the bright, leafy vine that hangs free with its plug dangling is the one you climb; an EMPTY socket (dark LED) waits near its plug.'], up(R.flat(), 3))]
    names = ['gen_tl gen_tr_up . tray_dr tray_h tray_dl . plug_dn plug_r plug_l plug_dr plug_dl . sock_off sock_l sock_r . pod_on pod_off pod_l_on pod_r_off',
             'gen_bl gen_br_on . tray_v . tray_v . wsock_off wsock_l wsock_r lamp_cord trellis . limb_end_l limb_vine limb_root_r . trunk_strap_l trunk_strap_r . .',
             'tray_v tray_v . tray_ur tray_h tray_ul . . . . . . . . . . . trunk_l trunk_r . .']
    g = Image.new('RGBA', (21 * 16, 48), (0, 0, 0, 255))
    for j, ln in enumerate(names):
        for i, nm in enumerate(ln.split()):
            if nm != '.': g.alpha_composite(T(nm), (i * 16, j * 16))
    blocks.append(('The pieces (4x): meter, trays, plugs, sockets (empty / live; dark for backgrounds, bright overlays for solid walls), lamp on its vine, trellis, limb anchor, collars, pods', [], up(g, 4)))
    out = text_sheet(blocks, 'Why the vines are wires: the facility runs on tree power (THEME.md). Rules: kit_rules.md, "The tree-power story".')
    out.save(os.path.join(OUT, 'power_story_sheet.png'))
    if tag: out.save(os.path.join(OUT, 'passes', tag + '_power_story_sheet.png'))


# ---------------------------------------------------------------------------------- v2 | v3 | Ansimuz at one scale
def v2tile(i):
    s = Image.open(os.path.join(V2, 'StructureKit_v2_1x.png')).convert('RGBA')
    return s.crop(((i % 10) * 16, (i // 10) * 16, (i % 10) * 16 + 16, (i // 10) * 16 + 16))


def depth_compare(tag=None):
    v2n = [ln.split('`')[1] for ln in open(os.path.join(V2, 'tiles.md')) if ln.startswith('| ') and '`' in ln]
    def grid(rows, v2=False):
        rows = [r.split() for r in rows]; w = max(len(r) for r in rows)
        im = Image.new('RGBA', (w * 16, len(rows) * 16), (0, 0, 0, 255))
        for j, r in enumerate(rows):
            for i, nm in enumerate(r):
                if nm == '.': continue
                im.alpha_composite(v2tile(v2n.index(nm)) if v2 else T(nm), (i * 16, j * 16))
        return im
    ans = Image.new('RGBA', (px._sheet('pipe_forest.png').width, 96 // 2), (0, 0, 0, 255)); ans.alpha_composite(px._sheet('pipe_forest.png'))
    prev = Image.open(os.path.join(px.PNG, 'pipe forest preview.png')).convert('RGBA'); prev = prev.resize((prev.width // 2, prev.height // 2), Image.NEAREST).crop((432, 96, 704, 240))
    sets = [('A wall with a window and a door', ['cap_l cap_m cap_m cap_m cap_m cap_r', 'pv_l win_tl win_tr door_tl door_tr pv_r', 'pv_l win_bl win_br door2_bl door2_br pv_r', 'foot_l foot_m vent way_r foot_m foot_r'], None),
            ('A floor and a crib', ['deck_l deck_m deck_clamp deck_m deck_r', 'ph_l ph biglog ph ph_r'], None),
            ('A background house', ['bg_roof_l bg_roof_m bg_roof_m bg_roof_r', 'bg_wall_l back_win back bg_wall_r', 'bg_wall_l bg_door_t back_win bg_wall_r', 'bg_base_l bg_door_b bg_base bg_base_r'],
             ['bg_up_a bg_up_b bg_dn_a bg_dn_b', 'bg_wall_l back_win_lit back_win bg_wall_r', 'bg_wall_l bg_gdoor_tl bg_gdoor_tr bg_wall_r', 'bg_base_l bg_gdoor_bl bg_gdoor_br bg_base_r']),
            ('A back wall (arena)', ['back back_post back back back', 'back back_post back_win back back', 'back_rail back_post back_rail back_rail back_rail', 'back_h back_post back_h back_h back_h'],
             ['back_sh back_post back_sh back_sh back_sh', 'back back_post back_win back back', 'back_rail back_post back_rail back_rail back_rail', 'back_h back_post back_h back_h back_h'])]
    blocks = [('Ansimuz, pipe_forest.png (his tiles) and a crop of his preview: 2 px bevels, a lit top/left and a shade bottom/right on every part, recessed panels, slots with a light line under them, black gaps', [],
               up(Image.fromarray(__import__('numpy').hstack([__import__('numpy').array(ans.crop((0, 0, 224, 48)).resize((224, 48))), __import__('numpy').zeros((48, 8, 4), 'uint8')])) if False else ans, 4)),
              ('His preview at the same scale', [], up(prev, 4))]
    for title, a, b in sets:
        g2, g3 = grid(a, True), grid(b or a)
        pair = Image.new('RGBA', (g2.width + g3.width + 12, max(g2.height, g3.height)), (40, 40, 60, 255)); pair.alpha_composite(g2, (0, 0)); pair.alpha_composite(g3, (g2.width + 12, 0))
        blocks.append((title + ': v2 (left), v3 (right)', [], up(pair, 4)))
    out = text_sheet(blocks, 'Depth, tile by tile at one scale (4x): Ansimuz | kit v2 | kit v3', ['v3: beveled 8 px boards, proud stiles and rails with cast shadows, framed and recessed openings, a darker back plane, roofs with thickness and eaves.'], cols=2)
    out.save(os.path.join(OUT, 'depth_compare_sheet.png'))
    if tag: out.save(os.path.join(OUT, 'passes', tag + '_depth_compare_sheet.png'))


def before_after():
    d = ImageDraw.Draw(Image.new('RGB', (1, 1)))
    for fn in rooms.ROOMS:
        R = fn(); a = Image.open(os.path.join(V2, 'mockups', R.name + '_2x.png')).convert('RGB'); b = up(R.flat().convert('RGB'), 2)
        out = Image.new('RGB', (max(a.width, b.width, 420), a.height + b.height + 44), BG); d = ImageDraw.Draw(out)
        d.text((6, 4), '%s: BEFORE (kit v2)' % R.name, fill=INK); out.paste(a, (0, 20)); d.text((6, a.height + 24), 'AFTER (kit v3)', fill=INK); out.paste(b, (0, a.height + 40))
        out.save(os.path.join(OUT, 'mockups', R.name + '_before_after.png'))


if __name__ == '__main__':
    tag = sys.argv[1] if len(sys.argv) > 1 else None
    mud_vs_water(tag); doors(tag); power(tag); depth_compare(tag); before_after(); print('sheets done')
