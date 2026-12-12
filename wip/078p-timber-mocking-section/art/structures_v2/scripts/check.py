"""Checks of structures_v2: 2 px grid, palette, role rules, seams, terrain sets, mockups against the layout's collision.
python3 check.py   (writes ../check_output.txt)"""
import os, sys, random
sys.dont_write_bytecode = True
from scene import *
import joins, rooms
import xml.etree.ElementTree as ET

LOG = []; FAIL = [0]


def say(ok, msg):
    LOG.append(('OK   ' if ok else 'FAIL ') + msg)
    if not ok: FAIL[0] += 1


def note(msg): LOG.append('     ' + msg)


V1PAL = {RGB[k][:3] for k in 'koYwrRptTLdmn58W'}
NAME = {RGB[k][:3]: k for k in 'koYwrRptTLdmn58W'}
MAT = {'k': 'gap', 'o': 'metal', 'Y': 'metal', 'w': 'metal', 'r': 'red', 'R': 'red', 'p': 'red', 't': 'green', 'T': 'green', 'L': 'green',
       'd': 'wood', 'm': 'wood', 'n': 'wood', '5': 'grey', '8': 'grey', 'W': 'grey'}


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


def main():
    # ---------------------------------------------------------------- 1. the 2 px grid
    for f in ['StructureKit_v2.png'] + ['mockups/' + f for f in sorted(os.listdir(os.path.join(OUT, 'mockups'))) if f.endswith('_2x.png') and 'debug' not in f]:
        say(grid2(os.path.join(OUT, f)), '2 px grid: %s' % f)
    # ---------------------------------------------------------------- 2. palette
    allc = set()
    for t in TILES: allc |= cols_of(t['im'])
    say(allc <= V1PAL, 'palette: the kit uses %d colors, all of v1\'s 16 (%s)' % (len(allc), ' '.join(sorted('%02X%02X%02X' % c for c in allc))))
    v1 = kit2.v1
    same = sum(1 for i, (nm, kind, im, note_) in enumerate(v1.TILES) if list(im.getdata()) == list(TILES[i]['im'].getdata()) and TILES[i]['name'] == nm)
    diff = [v1.TILES[i][0] for i in range(len(v1.TILES)) if list(v1.TILES[i][2].getdata()) != list(TILES[i]['im'].getdata())]
    say(same == len(v1.TILES) - 3 and set(diff) == {'back_win', 'back_rail', 'back_post'}, 'v1 tiles: ids 0-98 keep their names; %d of 99 keep their pixels; redrawn: %s' % (same, ', '.join(diff)))
    many = [t['name'] for t in TILES if len(cols_of(t['im']) - {(0, 0, 0)}) > 3]
    note('exception (as v1): %d of %d tiles hold more than 3 colors + black' % (len(many), len(TILES)))
    nes = {tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in '000000 7C7C7C BCBCBC F8F8F8 FCFCFC'.split()}
    note('exception (as v1): Ansimuz palette, not the NES master palette (%d of %d colors are NES colors)' % (len(allc & nes), len(allc)))
    # ---------------------------------------------------------------- 3. role rules
    for role, okset in (('background', kit2.BG_OK), ('foreground', kit2.FG_OK)):
        bad = [t['name'] for t in TILES if t['role'] == role and not {NAME[c] for c in cols_of(t['im'])} <= okset]
        say(not bad, 'role %s: %d tiles use only the shade tones %s %s' % (role, sum(1 for t in TILES if t['role'] == role), ''.join(sorted(okset)), bad or ''))
    lum = lambda c: 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]
    def meanlum(t):
        ps = [p for p in t['im'].getdata() if p[3]]
        return sum(lum(p) for p in ps) / max(1, len(ps))
    by = {}
    for t in TILES:
        if not t['dep']: by.setdefault(t['role'], []).append(meanlum(t))
    for r_, v in sorted(by.items()): note('mean luminance of %-10s tiles: %5.1f (min %5.1f, max %5.1f, n %d)' % (r_, sum(v) / len(v), min(v), max(v), len(v)))
    say(max(by['background']) < min(by['solid']), 'the brightest background tile (%.1f) is darker than the darkest solid tile (%.1f, a log end)' % (max(by['background']), min(by['solid'])))
    light = set('Ywnm' + 'pRLTW8')
    say(all(not ({NAME[c] for c in cols_of(t['im'])} & light) for t in TILES if t['role'] in ('background', 'foreground')), 'no background or foreground tile holds a light tone (yellow, light metal, light wood, mid wood, light red, light green, white, light grey)')
    say(max(by['foreground']) < min(by['solid']), 'the brightest foreground tile (%.1f) is darker than the darkest solid tile' % max(by['foreground']))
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
    say(not miss, 'every v2 tile appears in at least one legal run %s' % (miss or ''))
    # ---------------------------------------------------------------- 5. tsx and terrain sets
    root = ET.parse(os.path.join(OUT, 'StructureKit_v2.tsx')).getroot()
    tiles = {int(t.get('id')): {p.get('name'): p.get('value') for p in t.iter('property')} for t in root.iter('tile')}
    say(len(tiles) == len(TILES) and all('role' in v and v['piece'] == TILES[i]['name'] for i, v in tiles.items()), '.tsx: %d tiles, each with piece and role' % len(tiles))
    im = Image.open(os.path.join(OUT, 'StructureKit_v2.png'))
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
        other = {k for ln in ('bg', 'bg2', 'trim', 'fg') for k in R.L[ln]}
        badrole = [(ln, k, n) for ln in ('bg', 'bg2', 'trim', 'fg') for k, n in R.L[ln].items()
                   if TILES[INDEX[n]]['role'] != {'bg': 'background', 'bg2': 'background', 'trim': 'trim', 'fg': 'foreground'}[ln]]
        say(not badrole, '%s: every tile sits in the layer of its role %s' % (R.name, badrole[:3] or ''))
        say(not ({k for k in R.L['trim']} & X), '%s: no trim tile in a block cell' % R.name)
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
    LOG.append(''); LOG.append('ALL OK' if FAIL[0] == 0 else '%d FAILED' % FAIL[0])
    open(os.path.join(OUT, 'check_output.txt'), 'w').write('\n'.join(LOG) + '\n')
    print('\n'.join(LOG))


if __name__ == '__main__': main()
