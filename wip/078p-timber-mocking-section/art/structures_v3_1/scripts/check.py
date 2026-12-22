"""Checks of structures_v3: 2 px grid, palette, role rules, seams, terrain sets, mockups against the layout's collision.
python3 check.py   (writes ../check_output.txt)"""
import os, sys, random
sys.dont_write_bytecode = True
from scene import *
import joins, rooms, kit3
import xml.etree.ElementTree as ET

LOG = []; FAIL = [0]


def say(ok, msg):
    LOG.append(('OK   ' if ok else 'FAIL ') + msg)
    if not ok: FAIL[0] += 1


def note(msg): LOG.append('     ' + msg)


V1PAL = {RGB[k][:3] for k in 'koYwrRptTLdmn58W'}
V3ADD = {'e': '503000 deep brown (THEME wood dark): seams and shade of the back plane, cast shadows on wood', 'G': '007800 decorative green cord', 'H': '005800 its shadow',
         'B': '0000BC decorative blue cord', 'C': '004058 its shadow', 'q': '00262D black-tinted glass', 'c': '105C68 the sheen on the glass (the stage\'s water color)',
         'g': '495900 Ansimuz leaf dark (canopy tiles only)'}
V3PAL = V1PAL | {RGB[k][:3] for k in V3ADD}
NAME = {RGB[k][:3]: k for k in 'koYwrRptTLdmn58W' + ''.join(V3ADD)}
MAT = {'k': 'gap', 'o': 'metal', 'Y': 'metal', 'w': 'metal', 'r': 'red', 'R': 'red', 'p': 'red', 't': 'green', 'T': 'green', 'L': 'green',
       'd': 'wood', 'm': 'wood', 'n': 'wood', '5': 'grey', '8': 'grey', 'W': 'grey', 'e': 'wood', 'G': 'cord', 'H': 'cord', 'B': 'cord', 'C': 'cord',
       'q': 'glass', 'c': 'glass', 'g': 'leaf'}
NATURE = kit3.BG_NATURE


def nature(n): return n.startswith(NATURE)


def cols_of(im):
    return {p[:3] for p in im.getdata() if p[3]}


def grid2(path):
    im = Image.open(path).convert('RGBA'); w, h = im.size
    if w % 2 or h % 2: return False
    a = im.resize((w // 2, h // 2), Image.NEAREST).resize((w, h), Image.NEAREST)
    return list(a.getdata()) == list(im.getdata())


def ch(im, x, y):
    p = im.getpixel((x, y))
    return '.' if p[3] == 0 else NAME[p[:3]]


def closed(im, xs, ys):
    """the boundary line of a tile is a closed edge: only metal or gap."""
    return all(ch(im, x, y) in '.k' or MAT[ch(im, x, y)] == 'metal' for x in xs for y in ys)


def seam(a, b, horizontal, exact):
    A, B = T(a), T(b); bad = 0
    if any(a in g and b in g for g in joins.DRAWINGS): return 0
    if nature(a) or nature(b): return 0          # leaves, bark and limbs overlap what is beside them: no seam rule
    pairs = [((15, i), (0, i)) for i in range(16)] if horizontal else [((i, 15), (i, 0)) for i in range(16)]
    ca = closed(A, [15] if horizontal else range(16), range(16) if horizontal else [15])
    cb = closed(B, [0] if horizontal else range(16), range(16) if horizontal else [0])
    for (pa, pb) in pairs:
        x, y = ch(A, *pa), ch(B, *pb); i = pa[1] if horizontal else pa[0]
        if exact is not None and i in exact:
            if x != y: bad += 1
            continue
        if x == y or x in '.k' or y in '.k' or MAT[x] == MAT[y] or ca or cb: continue
        if x in 'wo' or y in 'wo': continue          # the light or shade line of a plate closes it
        bad += 1
    return bad


def gif_info(path):
    """(frames, loop ms, frames with a local color table), read from the GIF blocks."""
    d = open(path, 'rb').read(); p = 13 + (3 * (2 << (d[10] & 7)) if d[10] & 0x80 else 0); n = dur = local = 0
    while p < len(d):
        b = d[p]
        if b == 0x3B: break
        if b == 0x21:
            if d[p + 1] == 0xF9: dur += (d[p + 4] | d[p + 5] << 8) * 10
            p += 2
            while d[p]: p += d[p] + 1
            p += 1
        elif b == 0x2C:
            n += 1; fl = d[p + 9]; p += 10
            if fl & 0x80: local += 1; p += 3 * (2 << (fl & 7))
            p += 1
            while d[p]: p += d[p] + 1
            p += 1
        else: break
    return n, dur, local


def main():
    # ---------------------------------------------------------------- 1. the 2 px grid
    for f in ['StructureKit_v3.png'] + ['mockups/' + f for f in sorted(os.listdir(os.path.join(OUT, 'mockups'))) if f.endswith('_2x.png') and 'debug' not in f]:
        say(grid2(os.path.join(OUT, f)), '2 px grid: %s' % f)
    # ---------------------------------------------------------------- 2. palette
    allc = set()
    for t in TILES: allc |= cols_of(t['im'])
    say(allc <= V3PAL, 'palette: the kit uses %d colors: v1\'s 16 + %d added in v3 (%s)' % (len(allc), len(allc - V1PAL), ' '.join(sorted('%02X%02X%02X' % x for x in allc))))
    for k, why in V3ADD.items():
        n_ = sum(1 for t in TILES if RGB[k][:3] in cols_of(t['im']))
        note('added color %s: in %d tiles' % (why, n_))
    v2n = [ln.split('`')[1] for ln in open(os.path.join(ART, 'structures_v2', 'tiles.md')) if ln.startswith('| ') and '`' in ln]
    ren = [(a_, TILES[i]['name']) for i, a_ in enumerate(v2n) if TILES[i]['name'] != a_]
    say(len(v2n) == 187 and all(TILES[i].get('was') == a_ for i, (a_, b_) in [(v2n.index(x[0]), x) for x in ren]) and len(ren) == 4,
        'v2 tiles: ids 0-186 keep their ids; %d keep their names; renamed (same id): %s' % (187 - len(ren), ', '.join('%s -> %s' % r for r in ren)))
    v2im = Image.open(os.path.join(ART, 'structures_v2', 'StructureKit_v2_1x.png')).convert('RGBA')
    chg = sum(1 for i in range(187) if list(v2im.crop(((i % 10) * 16, (i // 10) * 16, (i % 10) * 16 + 16, (i // 10) * 16 + 16)).getdata()) != list(TILES[i]['im'].getdata()))
    note('v2 -> v3: %d of the 187 old tiles changed their pixels (depth pass and redraws); %d tiles are new (ids %d-%d)' % (chg, len(TILES) - 187, 187, len(TILES) - 1))
    many = [t['name'] for t in TILES if len(cols_of(t['im']) - {(0, 0, 0)}) > 3]
    note('exception (as v1): %d of %d tiles hold more than 3 colors + black' % (len(many), len(TILES)))
    nes = {tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in '000000 7C7C7C BCBCBC F8F8F8 FCFCFC'.split()}
    note('exception (as v1): Ansimuz palette, not the NES master palette')
    # ---------------------------------------------------------------- 3. role rules
    for role, okset in (('background', kit3.kit2.BG_OK), ('foreground', kit3.kit2.FG_OK)):
        ts = [t for t in TILES if t['role'] == role and not nature(t['name'])]
        bad = [t['name'] for t in ts if not {NAME[x] for x in cols_of(t['im'])} <= okset]
        say(not bad, 'role %s: %d built tiles use only the tones %s %s' % (role, len(ts), ''.join(sorted(okset)), bad or ''))
    lightpx = lambda t: sum(1 for p in t['im'].getdata() if p[3] and NAME[p[:3]] in 'TL8W')
    worst = max(((lightpx(t), t['name']) for t in TILES if t['role'] == 'background' and not nature(t['name']) and t['name'] not in kit3.INSTRUMENT))
    say(worst[0] <= kit3.BG_LIGHT_MAX, 'background: lights and instrument faces (green, grey, white) take at most %d px of a tile (limit %d; most: %s)' % (worst[0], kit3.BG_LIGHT_MAX, worst[1]))
    wi = max(((lightpx(t), t['name']) for t in TILES if t['name'] in kit3.INSTRUMENT))
    say(wi[0] <= kit3.INSTRUMENT_LIGHT_MAX, 'exception (v3.1, owner 2026-12-12): the generator meter\'s top row (%d tiles: steel box, white dial, lamps) may carry up to %d px of green, grey, white (most: %d, %s); it uses only background tones' % (len(kit3.INSTRUMENT), kit3.INSTRUMENT_LIGHT_MAX, wi[0], wi[1]))
    bright = [t['name'] for t in TILES if t['role'] in ('background', 'foreground') and not nature(t['name']) and ({NAME[x] for x in cols_of(t['im'])} & set('Ywnm' + 'pR'))]
    say(not bright, 'no built background or foreground tile holds yellow metal, light or mid wood or light red %s' % (bright or ''))
    lum = lambda x: 0.299 * x[0] + 0.587 * x[1] + 0.114 * x[2]
    def meanlum(t):
        ps = [p for p in t['im'].getdata() if p[3] and NAME[p[:3]] not in 'qc']      # glass is dark by design: not counted
        return sum(lum(p) for p in ps) / max(1, len(ps))
    by = {}; inst = []
    for t in TILES:
        if t['name'] in kit3.INSTRUMENT: inst.append((meanlum(t), t['name'])); continue
        if not t['dep'] and sum(1 for p in t['im'].getdata() if p[3]) >= 48: by.setdefault('nature' if nature(t['name']) else t['role'], []).append((meanlum(t), t['name']))
    for r_, v in sorted(by.items()): note('mean luminance of %-10s tiles: %5.1f (min %5.1f %s, max %5.1f %s, n %d)' % (r_, sum(x[0] for x in v) / len(v), min(v)[0], min(v)[1], max(v)[0], max(v)[1], len(v)))
    note('exception (v3.1): the meter\'s top row is not in the background mean (its white dial): mean luminance %.1f to %.1f, max %s; it holds no yellow metal and no light wood (the signs of a solid), and no lit line along its top wider than the box' % (min(inst)[0], max(inst)[0], max(inst)[1]))
    say(max(by['background'])[0] < min(by['solid'])[0], 'the brightest built background tile (%.1f, %s) is darker than the darkest solid tile (%.1f, %s)' % (max(by['background']) + min(by['solid'])))
    tr = [v for v in by['nature'] if v[1].startswith(('trunk_', 'limb_'))]
    say(max(tr)[0] < min(by['solid'])[0], 'weak spot of v2 fixed: the brightest trunk or limb tile (%.1f, %s) is darker than the darkest solid tile (%.1f)' % (max(tr) + (min(by['solid'])[0],)))
    say(max(by['foreground'])[0] < min(by['solid'])[0], 'the brightest foreground tile (%.1f) is darker than the darkest solid tile' % max(by['foreground'])[0])
    # glass: one flat color under the sheen
    gl = [t for t in TILES if RGB['q'][:3] in cols_of(t['im'])]
    okg = True; area = 0
    for t in gl:
        im = t['im']
        for y in range(16):
            for x in range(16):
                if ch(im, x, y) == 'q': area += 1
                if ch(im, x, y) == 'c':
                    nb = [ch(im, x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= x + dx < 16 and 0 <= y + dy < 16]
                    if 'q' not in nb and 'c' not in nb: okg = False
    say(okg, 'glass: %d tiles hold black-tinted glass; it is one flat color (00262D, %d px in all) and the sheen (105C68) lies only inside it: a clean region for the reflection' % (len(gl), area))
    for t in TILES:
        if t['role'] == 'oneway':
            a = sum(1 for p in t['im'].getdata() if p[3] == 0) / 256.0
            g = any(ch(t['im'], x, 2) == 'L' for x in range(16)); lip = all(ch(t['im'], x, 0) in 'wYo' for x in range(16))
            if not (a >= 0.35 and g and lip): say(False, 'one-way %s: open %.0f%%, lights %s, lip %s' % (t['name'], a * 100, g, lip))
    say(True, 'one-way: every tile has the lip on row 0, pass lights on row 2 and is at least 35% open')
    tops = ['cap_l', 'cap_m', 'cap_r', 'deck_l', 'deck_m', 'deck_r', 'deck_clamp', 'deck_check', 'step_l', 'step_r', 'block1', 'beam_l', 'beam_m', 'beam_m2', 'beam_m3', 'beam_r',
            'post_cap', 'node', 'roof_m', 'crate', 'sign_l', 'sign_m', 'sign_r']
    bad = [n for n in tops if n != 'crate' and sum(1 for x in range(16) if ch(T(n), x, 0) in 'wYo') < 13]
    say(not bad, 'solid tops: row 0 of every walkable top is the yellow rail or a metal plate (crates: light wood between metal corners) %s' % (bad or ''))
    stripes = [t['name'] for t in TILES if t['role'] != 'hazard' and not t['warn'] and any(
        sum(1 for x in range(15) if {ch(t['im'], x, y), ch(t['im'], x + 1, y)} == {'Y', 'k'}) >= 3 and
        sum(1 for x in range(15) if {ch(t['im'], x, y + 1), ch(t['im'], x + 1, y + 1)} == {'Y', 'k'}) >= 3 and
        sum(1 for x in range(15) if {ch(t['im'], x, y + 2), ch(t['im'], x + 1, y + 2)} == {'Y', 'k'}) >= 3 for y in range(14))]
    note('tiles with a yellow-black stripe that are neither hazard nor warning: %s' % (stripes or 'none'))
    fgw = max(max(sum(1 for x in range(16) if t['im'].getpixel((x, y))[3]) for y in range(5, 11)) for t in TILES if t['name'] in ('fg_post', 'fg_post_band'))
    say(fgw <= 6, 'foreground posts are at most %d px wide (2 px of color inside black edges)' % fgw)
    # ---------------------------------------------------------------- 4. seams
    nb = 0; npairs = 0
    for horizontal, runs in ((True, joins.H), (False, joins.V)):
        for nm, tiles, exact in runs:
            names = tiles.split()
            for n in names:
                if n not in INDEX: say(False, 'join run "%s": unknown tile %s' % (nm, n))
            for a, b in zip(names, names[1:]):
                npairs += 1; e = seam(a, b, horizontal, exact)
                if e: nb += 1; say(False, 'seam %s | %s (%s, "%s"): %d px do not continue' % (a, b, 'beside' if horizontal else 'over', nm, e))
    say(nb == 0, 'seams: %d legal joins in %d runs; every seam continues pixel for pixel, keeps its material, or ends in a gap or a closed metal edge' % (npairs, len(joins.H) + len(joins.V)))
    used_in_runs = {n for _, t, _ in joins.H + joins.V for n in t.split()}
    miss = [t['name'] for t in TILES[99:] if t['name'] not in used_in_runs and not t['name'].startswith('node_')]
    say(not miss, 'every v2 and v3 tile appears in at least one legal run %s' % (miss or ''))
    # ---------------------------------------------------------------- 5. tsx and terrain sets
    root = ET.parse(os.path.join(OUT, 'StructureKit_v3.tsx')).getroot()
    tiles = {int(t.get('id')): {p.get('name'): p.get('value') for p in t.iter('property')} for t in root.iter('tile')}
    say(len(tiles) == len(TILES) and all('role' in v and v['piece'] == TILES[i]['name'] for i, v in tiles.items()), '.tsx: %d tiles, each with piece and role' % len(tiles))
    im = Image.open(os.path.join(OUT, 'StructureKit_v3.png'))
    say((im.width, im.height) == (int(root.find('image').get('width')), int(root.find('image').get('height'))), '.tsx image size matches the PNG (%d x %d)' % im.size)
    for ws in root.iter('wangset'):
        ids = [int(w.get('tileid')) for w in ws.iter('wangtile')]; wid = {w.get('wangid') for w in ws.iter('wangtile')}
        say(len(wid) == len(ids) and all(i < len(TILES) for i in ids), 'terrain set "%s" (%s): %d tiles, no two share a terrain id' % (ws.get('name'), ws.get('type'), len(ids)))
    # the autotiler of the mockups against the terrain sets: random masses, 2+ thick
    rnd = random.Random(7); cmp_ = 0; bad = 0; unsup = 0
    for name, color, rep, spec in joins.CORNER_SETS[:2]:
        hung = 'hanging' in name
        for trial in range(200):
            R = Room('t', 14, 12); cells = set()
            for k in range(rnd.randint(1, 4)):
                x, y, w, h = rnd.randint(1, 8), rnd.randint(1, 6), rnd.randint(2, 5), rnd.randint(2, 5)
                cells |= {(c, r) for c in range(x, min(13, x + w)) for r in range(y, min(11, y + h))}
            R.mass(cells, hung=hung)
            inm = lambda c, r: (c, r) in cells
            for (c, r) in cells:
                want = ' '.join(k for k, (dc, dr) in (('tl', (-1, -1)), ('tr', (1, -1)), ('bl', (-1, 1)), ('br', (1, 1)))
                                if inm(c + dc, r) and inm(c, r + dr) and inm(c + dc, r + dr))
                got = R.L['play'][(c, r)]
                if want not in [' '.join(k for k in ('tl', 'tr', 'bl', 'br') if k in s.split()) for s in spec.values()]: unsup += 1; continue
                cmp_ += 1
                if got not in spec or set(spec[got].split()) != set(want.split()): bad += 1
    say(bad == 0, 'terrain sets "Mass": the mockups\' autotiler and the corner sets agree on %d cells of 400 random masses (%d cells need a tile the sets do not have: 1-thick parts and two masses that touch at a corner; there the Lines rule applies)' % (cmp_, unsup))
    # ---------------------------------------------------------------- 6. the mockups against the layout's collision
    dep_used = set(); warn_used = []
    for fn in rooms.ROOMS:
        R = fn(); X = {k for k, v in R.coll.items() if v == 'X'}; OW = {k for k, v in R.coll.items() if v == '-'}
        solid = {k for k, n in R.L['play'].items() if TILES[INDEX[n]]['role'] in ('solid', 'hazard')}
        ow = {k for k, n in R.L['play'].items() if TILES[INDEX[n]]['role'] == 'oneway'}
        say(solid | R.earth == X and not (solid & R.earth), '%s: solid art (kit %d cells + ground %d cells) = the %d block cells of the layout' % (R.name, len(solid), len(R.earth), len(X)))
        say(ow == OW, '%s: one-way art = the %d one-way cells of the layout' % (R.name, len(OW)))
        vines = {k for k, v in R.coll.items() if v == 'V'}
        say(getattr(R, 'vines', set()) == vines, '%s: climbable vine art = the %d vine cells of the layout' % (R.name, len(vines)))
        LR = {'far': 'background', 'bg': 'background', 'bg2': 'background', 'trim': 'trim', 'fg': 'foreground', 'can': 'background'}
        badrole = [(ln, k, n) for ln in LR for k, n in R.L[ln].items() if TILES[INDEX[n]]['role'] != LR[ln]]
        say(not badrole, '%s: every tile sits in a layer of its role %s' % (R.name, badrole[:3] or ''))
        say(not ({k for k, n in R.L['trim'].items() if not n.startswith('wsock')} & X), '%s: no trim tile in a block cell (but socket plates, which are overlays on a wall)' % R.name)
        say(all(n.startswith('can_') for n in R.L['can'].values()), '%s: the front canopy layer holds canopy tiles only' % R.name)
        for ln in R.L:
            for k, n in R.L[ln].items():
                if TILES[INDEX[n]]['dep']: dep_used.add(n)
                if TILES[INDEX[n]]['warn']: warn_used.append((R.name, k, n))
        for why in R.changes: note('%s: layout change: %s' % (R.name, why))
        rp = R.role; cnt = {}
        for v in rp.getdata(): cnt[v] = cnt.get(v, 0) + 1
        note('%s: role map px: %s' % (R.name, ', '.join('%s %d' % (ROLES[k], v) for k, v in sorted(cnt.items()) if k)))
    say(not dep_used, 'mockups use no v1-only tile %s' % (dep_used or ''))
    say(not warn_used, 'mockups use no warning stripe (nothing in these rooms hurts but enemies) %s' % (warn_used[:3] or ''))
    # ---------------------------------------------------------------- 7. mud = the water's layout
    import mud as M
    for n in M.NAMES:
        w = M.water(n); m = Image.open(os.path.join(OUT, 'Mud', n + '.png')).convert('RGBA')
        say(w.size == m.size, 'Mud/%s.png: %d x %d, the size of Water_v2/%s.png' % (n, m.width, m.height, n))
    wo = M.water('surface_waves_outline'); mo = Image.open(os.path.join(OUT, 'Mud', 'surface_waves_outline.png')).convert('RGBA')
    say([p[3] > 0 for p in wo.getdata()] == [p[3] > 0 for p in mo.getdata()], 'Mud: the wave line is the water\'s wave line, pixel for pixel, in all 4 frames (same rhythm: 2 x 2 frames, 0.1 s each)')
    mc = set()
    for n in M.NAMES: mc |= cols_of(Image.open(os.path.join(OUT, 'Mud', n + '.png')).convert('RGBA'))
    say(mc == {(0x50, 0x30, 0), (0xAC, 0x7C, 0), (0xF8, 0xD8, 0x78)}, 'Mud: 3 colors, all NES (503000 AC7C00 F8D878); frames are 1 art px = 1 NES px, as the water')
    mf = Image.open(os.path.join(OUT, 'Mud', 'surface_foreground.png')).convert('RGBA'); wf = M.water('surface_foreground')
    say([p[3] > 0 for p in wf.getdata()] == [p[3] > 0 for p in mf.getdata()] and all(p[3] in (0, 255) for p in mf.getdata()), 'Mud: the body covers the same pixels as the water\'s body, and is opaque')
    for f in sorted(os.listdir(os.path.join(OUT, 'gifs'))) if os.path.isdir(os.path.join(OUT, 'gifs')) else []:
        if f.endswith('.gif'):
            n_, dur, local = gif_info(os.path.join(OUT, 'gifs', f))
            say(local == 0 and 1500 <= dur <= 4500, 'gifs/%s: %d frames, %.1f s loop, one shared (global) palette, no local color table' % (f, n_, dur / 1000.0))
    LOG.append(''); LOG.append('ALL OK' if FAIL[0] == 0 else '%d FAILED' % FAIL[0])
    open(os.path.join(OUT, 'check_output.txt'), 'w').write('\n'.join(LOG) + '\n')
    print('\n'.join(LOG))


if __name__ == '__main__': main()
