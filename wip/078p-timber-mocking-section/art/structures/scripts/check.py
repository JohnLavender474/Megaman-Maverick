"""Checks of art/structures: 2 px grid, palette, color counts, seams of the tile families, and the footprint proof
(solid kit tiles sit exactly on the cells that hold a plank tile today; decor only on cells that are empty)."""
import os, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import kit, layout, structures, render_room_struct as R  # noqa: E402
import px  # noqa: E402

OUT = os.path.abspath(os.path.join(HERE, '..'))
ok = True


def say(flag, msg):
    global ok
    ok = ok and flag
    print(('OK   ' if flag else 'FAIL ') + msg)


# 1. the sheet: 2 px grid and palette
im = Image.open(os.path.join(OUT, 'StructureKit.png')).convert('RGBA')
bad = 0
for y in range(0, im.height, 2):
    for x in range(0, im.width, 2):
        c = im.getpixel((x, y))
        if not (c == im.getpixel((x + 1, y)) == im.getpixel((x, y + 1)) == im.getpixel((x + 1, y + 1))): bad += 1
say(bad == 0, '1. StructureKit.png %dx%d: every aligned 2x2 block is one color (%d bad)' % (im.width, im.height, bad))
pxl = list(im.get_flattened_data()) if hasattr(im, 'get_flattened_data') else list(im.getdata())
cols = {c[:3] for c in pxl if c[3]}
semi = sum(1 for c in pxl if c[3] not in (0, 255))
say(semi == 0, '   no half-transparent pixel')
names = {px.rgb(v)[:3]: k for k, v in px.HEX.items()}
say(cols <= set(names), '2. palette: %d colors, all of the stage (Ansimuz + Anokolisa): %s' % (len(cols), ' '.join(sorted(px.HEX[names[c]] for c in cols))))
nes = set()
for ln in ('000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878 0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058 '
           '0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888 3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 '
           'FCA044 F8B800 B8F818 58D854 58F898 00E8D8 A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8').split():
    nes.add(px.rgb(ln)[:3])
print('NOTE    colors that are exact NES master colors: %d of %d (exception 1: the brief asks for Ansimuz\'s palette)' % (len(cols & nes), len(cols)))
# 3. colors per tile (art.md: 3 + backdrop per 16x16 NES px)
over = []
for nm, kind, t, note in kit.TILES:
    n = len({t.getpixel((x, y))[:3] for x in range(16) for y in range(16) if t.getpixel((x, y))[3] and t.getpixel((x, y))[:3] != (0, 0, 0)})
    if n > 3: over.append('%s %d' % (nm, n))
print('NOTE 3. tiles with more than 3 colors + black: %d of %d (exception 2): %s' % (len(over), len(kit.TILES), ', '.join(over)))


# 4. seams of the families that must continue pixel for pixel
def edge(t, side):
    w, h = t.size
    if side == 'l': return [t.getpixel((0, y)) for y in range(h)]
    if side == 'r': return [t.getpixel((w - 1, y)) for y in range(h)]
    if side == 't': return [t.getpixel((x, 0)) for x in range(w)]
    return [t.getpixel((x, h - 1)) for x in range(w)]


# A tile joins a family when its edge on the joining side equals the edge of the family's base tile on that side. The base
# tiles are periodic by construction (a profile along the member, or a pattern whose period divides 16), so base | base
# is seamless, and any member can stand where the base stands.
H_FAM = {   # base: {member: sides that join ('l' = its left edge joins, 'r' = its right edge joins)}
    'beam_m': {'beam_m2': 'lr', 'beam_m3': 'lr', 'beam_l': 'r', 'beam_r': 'l', 'sign_l': 'l', 'sign_r': 'r'},
    'pv': {'pvb': '', 'vent': 'lr', 'lamp': 'lr', 'win_s': 'lr', 'pv_l': 'r', 'pv_r': 'l'},
    'pvb': {'pvb_l': 'r', 'pvb_r': 'l'}, 'ph': {'ph_l': 'r', 'ph_r': 'l', 'haz_band': ''},
    'cha': {'cha_l': 'r', 'cha_r': 'l'}, 'chb': {'chb_l': 'r', 'chb_r': 'l'},
    'cap_m': {'cap_l': 'r', 'cap_r': 'l'}, 'deck_m': {'deck_l': 'r', 'deck_r': 'l', 'deck_clamp': 'lr'},
    'sill_m': {'sill_l': 'r', 'sill_r': 'l', 'sill_lamp': 'lr'}, 'foot_m': {'foot_l': 'r', 'foot_r': 'l'},
    'roof_m': {'roof_l': 'r', 'roof_r': 'l'}, 'back': {'back_win': 'lr'}, 'rail_m': {'rail_l': 'r', 'rail_r': 'l'},
    'awn_m': {'awn_l': 'r', 'awn_r': 'l'},
}
V_FAM = {   # 't' = its top edge joins, 'b' = its bottom edge joins
    'post_mid': {'post_mid2': 'tb', 'post_collar': 'tb', 'post_cap': 'b', 'post_base': 't', 'post_pend': 't'},
    'pv': {'vent': 'tb', 'lamp': 'tb', 'win_s': 'tb', 'pvb': 'b', 'cap_m': 'b', 'sill_m': 't', 'sill_lamp': 't', 'foot_m': 't'},
    'pv_l': {'pvb_l': 'b', 'cap_l': 'b', 'sill_l': 't', 'foot_l': 't'}, 'pv_r': {'pvb_r': 'b', 'cap_r': 'b', 'sill_r': 't', 'foot_r': 't'},
    'ph': {'deck_m': 'b', 'deck_clamp': 'b'}, 'ph_l': {'deck_l': 'b'}, 'ph_r': {'deck_r': 'b'},
    'ladder': {'ladder_top': 'b'}, 'rope': {'pulley': 'b', 'hook': 't'}, 'back': {'back_win': 'tb', 'back_rail': 't'}, 'back_h': {},
}
PROFILE_H = ['beam_m', 'beam_m2', 'beam_m3', 'ph', 'back_h', 'truss_a', 'truss_b']   # left edge = right edge
PROFILE_V = ['post_mid', 'post_mid2', 'post_collar', 'pv', 'pv_l', 'pv_r', 'ladder', 'rope', 'back', 'back_post']        # top edge = bottom edge
n_pairs = 0; fails = []
for nm in PROFILE_H:
    n_pairs += 1
    if nm.startswith('truss'):
        ta, tb = kit.T('truss_a'), kit.T('truss_b')     # one drawing that wraps: the gusset plates cross both seams
        if any(ta.getpixel((15, y)) != tb.getpixel((0, y)) for y in (1, 2, 12, 13, 14)) or any(tb.getpixel((15, y)) != ta.getpixel((0, y)) for y in (8, 9, 12, 13, 14)): fails.append('truss a | b')
    elif edge(kit.T(nm), 'l') != edge(kit.T(nm), 'r'): fails.append(nm + ' | itself')
for nm in PROFILE_V:
    n_pairs += 1
    if edge(kit.T(nm), 't') != edge(kit.T(nm), 'b'): fails.append(nm + ' / itself')
for fam, sides in ((H_FAM, 'lr'), (V_FAM, 'tb')):
    for base, members in fam.items():
        for nm, ss in members.items():
            for sd in ss:
                n_pairs += 1
                if edge(kit.T(nm), sd) != edge(kit.T(base), sd): fails.append('%s side %s vs base %s' % (nm, sd, base))
# the timber stile of a wall edge runs through every left / right edge tile
for suf, xs in (('_l', range(0, 5)), ('_r', range(11, 16))):
    for nm in ('pv', 'pvb', 'ph', 'cha', 'chb', 'sill', 'foot', 'cap', 'deck'):
        t = kit.T(nm + suf); ref = kit.T('pv' + suf)
        rows = range(8, 16) if nm in ('cap', 'deck') else range(0, 7) if nm in ('sill',) else range(4, 10) if nm in ('pvb', 'foot') else range(16)
        n_pairs += 1
        if any(t.getpixel((x, y)) != ref.getpixel((x, y)) for x in xs for y in rows): fails.append('stile of ' + nm + suf)
say(not fails, '4. seams: %d edge checks: every member of a family has the edge of its base tile on the side where it joins; bases are '
    'periodic (%s)' % (n_pairs, 'failures: ' + '; '.join(fails) if fails else 'no failure'))
print('NOTE    cut from one drawing, so seamless by construction: sign_l/m/r, emblem 2x2, window 2x3, door 2x2, big crate 2x2')
print('NOTE    closed parts (metal edge or black gap on every side), free to stand beside anything: node, post_haz, post_emblem, emblem_s, beam_haz, crate, biglog')

# 5. the plan: footprints
p = structures.plan()
say(not p.errors, '5. plan errors: %s' % (p.errors or 'none'))
m = p.m
solid_cells = {(x, y) for (l, x, y), nm in p.cells.items() if l == 'tiles1'}
say(solid_cells == set(m.wood), '   solid kit tiles sit on exactly the %d cells that hold a plank tile today (Tileset1 122-124, flat or turned)' % len(m.wood))
kinds = {nm: k for nm, k, _, _ in kit.TILES}
badk = [(c, nm) for c, nm in p.cells.items() if c[0] == 'tiles1' and kinds[nm] != 'solid']
say(not badk, '   every tile on a plank cell is of kind solid (%d wrong)' % len(badk))
lad = {c for c, nm in p.cells.items() if kinds[nm] == 'climb'}
say(lad == m.ladders, '   ladder tiles sit on exactly the %d ladder cells of today (Tileset1 130)' % len(m.ladders))
dec_on_wood = [c for c in p.decor if (c[1], c[2]) in m.wood]
dec_used = [c for c in p.decor if m.layers[c[0]][c[2] * m.w + c[1]]]
say(not dec_on_wood and not dec_used, '   %d decor cells: none on a plank cell, each in a cell that is empty in its layer today' % len(p.decor))
bright = sorted((c, nm) for c, nm in p.decor.items() if kinds[nm] != 'decor')
print('NOTE    decor cells that use a tile of kind solid (exception 4): %s' % ', '.join('%s@%d,%d' % (nm, c[1], c[2]) for c, nm in bright))
in_block = sum(1 for c in p.decor if m.solid(c[1], c[2]))
say(in_block == 0, '   no decor cell lies inside a plain block object (%d do)' % in_block)
nob = sorted(c for c in m.wood if not m.solid(*c))
print('NOTE    plank cells of today that no plain block object covers fully (as before, not changed): %d %s' % (len(nob), nob[:12]))
# 6. the after renders differ from the before renders only inside plank, ladder and decor cells
for name in structures.VIEWS:
    title, view = structures.VIEWS[name]
    a = R.render(view, None, sprites=False); b = R.render(view, p, sprites=False)
    x0, y0, w, h = view
    allowed = {(x, y) for (l, x, y) in p.all()}
    bad = 0
    for ty in range(h):
        for tx in range(w):
            if (x0 + tx, y0 + ty) in allowed: continue
            box = (tx * 32, ty * 32, tx * 32 + 32, ty * 32 + 32)
            if a.crop(box).tobytes() != b.crop(box).tobytes(): bad += 1
    say(bad == 0, '6. %s: no pixel changes outside plank / ladder / decor cells (%d cells differ)' % (name, bad))
    grid = sum(1 for yy in range(0, b.height, 2) for xx in range(0, b.width, 2) if not (b.getpixel((xx, yy)) == b.getpixel((xx + 1, yy)) == b.getpixel((xx, yy + 1)) == b.getpixel((xx + 1, yy + 1))))
    grid0 = sum(1 for yy in range(0, a.height, 2) for xx in range(0, a.width, 2) if not (a.getpixel((xx, yy)) == a.getpixel((xx + 1, yy)) == a.getpixel((xx, yy + 1)) == a.getpixel((xx + 1, yy + 1))))
    say(grid <= grid0, '   %s: 2 px grid blocks broken after %d, before %d (the kit adds none)' % (name, grid, grid0))
orange = {px.rgb(h)[:3] for h in ('E45C10', 'FCA044', 'FCE0A8')}
print('ALL OK' if ok else 'FAILED')
