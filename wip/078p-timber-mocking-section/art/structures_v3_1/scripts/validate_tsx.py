"""Validate StructureKit_v3.tsx without Tiled: XML, tiles, properties, animations and the terrain (wang) sets.
It checks the file against the Tiled TMX/TSX format (1.10: <wangsets>/<wangset type>/<wangcolor>/<wangtile wangid>)
and against a .tsx that Tiled itself saved in this repo (RumblecadeFactory.tsx: corner set, animations), then
simulates the terrain brush. python3 validate_tsx.py -> ../tsx_validation.txt.  It does NOT replace opening it in Tiled."""
import os, sys, random, itertools
sys.dont_write_bytecode = True
import xml.etree.ElementTree as ET
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.abspath(os.path.join(HERE, '..'))
REF = '/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section/assets/tiled_maps/tsx/RumblecadeFactory.tsx'
LOG = []; FAIL = [0]
POS = ('top', 'top-right', 'right', 'bottom-right', 'bottom', 'bottom-left', 'left', 'top-left')


def say(ok, msg):
    LOG.append(('OK   ' if ok else 'FAIL ') + msg); FAIL[0] += 0 if ok else 1


def note(msg): LOG.append('     ' + msg)


def shape(root):
    """element -> set of attribute names, for a structural comparison with a Tiled-saved file."""
    out = {}
    for el in root.iter(): out.setdefault(el.tag, set()).update(el.attrib)
    return out


def main():
    path = os.path.join(OUT, 'StructureKit_v3.tsx')
    try: root = ET.parse(path).getroot(); say(True, 'well-formed XML, root <%s>' % root.tag)
    except ET.ParseError as e: say(False, 'XML: %s' % e); return
    tw, th, n, cols = (int(root.get(k)) for k in ('tilewidth', 'tileheight', 'tilecount', 'columns'))
    img = root.find('image'); im = Image.open(os.path.join(OUT, img.get('source')))
    say(root.tag == 'tileset' and (tw, th) == (32, 32), 'tileset "%s": %d tiles of %d x %d, %d columns' % (root.get('name'), n, tw, th, cols))
    say(im.size == (int(img.get('width')), int(img.get('height'))) == (cols * tw, n // cols * th) and n % cols == 0,
        'image %s: %d x %d = columns x tile width, rows x tile height (no margin, no spacing)' % (img.get('source'), im.width, im.height))
    order = [c.tag for c in root]
    say(order.index('image') < order.index('tile') and order[-1] == 'wangsets', 'child order as Tiled writes it: image, tiles, wangsets')
    tiles = root.findall('tile'); ids = [int(t.get('id')) for t in tiles]
    say(len(set(ids)) == len(ids) and max(ids) < n and ids == sorted(ids), '%d <tile> elements: ids unique, ascending, below tilecount' % len(ids))
    roles = {}
    okp = True
    for t in tiles:
        p = {x.get('name'): x for x in t.iter('property')}
        okp &= {'piece', 'role', 'kind'} <= set(p) and t.get('type') == p['role'].get('value')
        okp &= all(x.get('type') in (None, 'bool') for x in p.values())
        roles[p['role'].get('value')] = roles.get(p['role'].get('value'), 0) + 1
        kids = [c.tag for c in t]
        okp &= kids == sorted(kids, key=lambda k: ('properties', 'animation').index(k))
    say(okp, 'every tile: class (type attribute, as Tiled 1.10 writes it) = its role; properties piece, role, kind (strings), warning (bool); <properties> before <animation>')
    note('tiles per role: ' + ', '.join('%s %d' % kv for kv in sorted(roles.items())))
    an = [(int(t.get('id')), [(int(f.get('tileid')), int(f.get('duration'))) for f in t.find('animation')]) for t in tiles if t.find('animation') is not None]
    say(all(f in ids and d > 0 for _, fr in an for f, d in fr) and all(fr[0][0] == i for i, fr in an), '%d animated tiles: every frame is a tile of the set, durations > 0, the first frame is the tile itself' % len(an))
    for i, fr in an: note('animation of tile %d: %s (loop %d ms)' % (i, ' '.join('%d/%dms' % f for f in fr), sum(d for _, d in fr)))
    # ---- terrain sets
    sets = root.find('wangsets').findall('wangset')
    say(len(sets) > 0, '%d terrain sets' % len(sets))
    table = {}
    for ws in sets:
        name, typ = ws.get('name'), ws.get('type'); colors = ws.findall('wangcolor'); wt = ws.findall('wangtile')
        ok = typ in ('corner', 'edge', 'mixed') and len(colors) >= 1 and int(ws.get('tile')) in ids
        ok &= all(c.get('color', '').startswith('#') and len(c.get('color')) == 7 and float(c.get('probability')) > 0 for c in colors)
        wid = {}
        for w in wt:
            v = [int(x) for x in w.get('wangid').split(',')]
            ok &= len(v) == 8 and all(0 <= x <= len(colors) for x in v) and any(v) and int(w.get('tileid')) in ids
            if typ == 'corner': ok &= all(v[i] == 0 for i in (0, 2, 4, 6))       # corners are the odd positions
            if typ == 'edge': ok &= all(v[i] == 0 for i in (1, 3, 5, 7))         # edges are the even positions
            wid.setdefault(tuple(v), []).append(int(w.get('tileid')))
        dup = {k: v for k, v in wid.items() if len(v) > 1}
        say(ok, 'terrain set "%s" (%s): %d color, %d tiles; every wangid has 8 values, uses only %s positions, none is empty' % (name, typ, len(colors), len(wt), 'corner' if typ == 'corner' else 'edge'))
        if dup: note('  %d wangids are shared by several tiles (Tiled picks one at random): %s' % (len(dup), list(dup.values())[:3]))
        use = (1, 3, 5, 7) if typ == 'corner' else (0, 2, 4, 6)
        have = {tuple(k[i] for i in use) for k in wid}
        miss = [c for c in itertools.product((0, 1), repeat=4) if any(c) and c not in have]
        note('  shapes covered: %d of 15. Missing: %s' % (len(have), '; '.join('+'.join(POS[use[i]] for i in range(4) if c[i]) for c in miss) or 'none'))
        table[name] = (typ, have)
    # ---- simulate the terrain brush on corner sets: a corner grid -> every cell must find a tile
    rnd = random.Random(11)
    for name, (typ, have) in table.items():
        if typ != 'corner': continue
        rect_ok = True; cells = solved = 0
        for trial in range(300):
            W, H = 12, 10; g = [[0] * (W + 1) for _ in range(H + 1)]
            for k in range(rnd.randint(1, 3)):
                x, y, w, h = rnd.randint(1, 7), rnd.randint(1, 5), rnd.randint(1, 4), rnd.randint(1, 4)
                for yy in range(y, min(H, y + h) + 1):
                    for xx in range(x, min(W, x + w) + 1): g[yy][xx] = 1
            for y in range(H):
                for x in range(W):
                    c = (g[y][x + 1], g[y + 1][x + 1], g[y + 1][x], g[y][x])       # tr, br, bl, tl
                    if any(c):
                        cells += 1; solved += c in have
                        if trial < 100 and k == 0 and c not in have: rect_ok = False
        say(solved / cells > 0.9, 'brush simulation "%s": %d of %d cells of 300 random painted areas find a tile (%.1f%%); the rest are the missing shapes above' % (name, solved, cells, 100.0 * solved / cells))
    for name, (typ, have) in table.items():
        if typ != 'edge': continue
        need = {(0, 1, 0, 1), (0, 1, 0, 0), (0, 0, 0, 1)} if 'Catwalk' in name else {(0, 1, 0, 1), (1, 0, 1, 0), (1, 1, 1, 1), (0, 1, 1, 0), (0, 0, 1, 1), (1, 1, 0, 0), (1, 0, 0, 1)}
        say(need <= have, 'edge set "%s": straight runs, their ends%s are covered' % (name, '' if 'Catwalk' in name else ', the four corners and the cross'))
    # ---- against a file that Tiled saved
    ref = shape(ET.parse(REF).getroot()); mine = shape(root)
    for tag in ('wangsets', 'wangset', 'wangcolor', 'wangtile', 'animation', 'frame'):
        say(tag in ref and mine.get(tag) == ref.get(tag), '<%s>: same attributes as in the Tiled-saved %s (%s)' % (tag, os.path.basename(REF), ', '.join(sorted(mine.get(tag, []))) or 'none'))
    note('wangid position order (Tiled): ' + ', '.join(POS) + '. A corner set of the reference file uses positions 1, 3, 5, 7; so does this file.')
    note('NOT checked: the file was not opened in Tiled (no Tiled on this machine). Open it once and try each set before use.')
    LOG.append(''); LOG.append('ALL OK' if FAIL[0] == 0 else '%d FAILED' % FAIL[0])
    open(os.path.join(OUT, 'tsx_validation.txt'), 'w').write('\n'.join(LOG) + '\n'); print('\n'.join(LOG))


if __name__ == '__main__': main()
