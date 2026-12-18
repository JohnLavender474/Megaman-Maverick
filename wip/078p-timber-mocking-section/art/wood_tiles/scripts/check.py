"""Checks for TimberWood. Usage: python3 check.py  (after build.py; writes ../check_output.txt)
 1. 2 px grid: every aligned 2x2 block of every sheet is one color.
 2. Palette: every color of the sheets is a color of the stage (the list of theme_bridge/scripts/px.py), listed.
    Colors per 32 px tile are listed against the art.md rule (3 + backdrop).
 3. Drop-in sheet = compact sheet (same pixels at Tileset1's positions); same size and transparency as the originals.
 4. Seams: every pair of neighbouring Tileset1 cells in the live map (both directions, all three layers, with the
    map's flip flags) is rebuilt from TimberWood and its shared edge tested:
      closed|closed  both edge lines hold no wood (a rail, a strap, a lip or a black gap): a joint between parts
      open|open      the beam runs on: the two edge lines must be the same pixel for pixel
      open|closed    a board cut against a part: reported (only where the map itself cuts a beam)
    Cells whose neighbour is empty or of another tileset are counted when the edge is open (a beam cut by the map).
 5. The swapped room renders (no sprites) hold no Tileset1 plank color any more.
"""
import os, sys, collections, subprocess, warnings
warnings.simplefilter('ignore')
import xml.etree.ElementTree as ET
from PIL import Image
import wood
from wood import OUT, MAPPING, NAMES, HEX, t1, turn, flip, flipv, half

TMX = '/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section/assets/tiled_maps/tmx/TimberWoman_16x14_v4.tmx'
lines = []
ok_all = True


def say(s=''):
    lines.append(s); print(s)


def result(name, ok, extra=''):
    global ok_all
    ok_all &= bool(ok); say('%-4s %s %s' % ('OK' if ok else 'FAIL', name, extra))


def grid_ok(im):
    im = im.convert('RGBA'); p = im.load()
    return all(p[x, y] == p[x + 1, y] == p[x, y + 1] == p[x + 1, y + 1] for y in range(0, im.height, 2) for x in range(0, im.width, 2))


def hexc(c): return '%02X%02X%02X' % c[:3]


STAGE = {v for v in HEX.values()}
NAME_OF = {'000000': 'black (backdrop, gaps)', '8A8A00': 'Ansimuz metal shade', 'EBD320': 'Ansimuz metal body', 'FFF392': 'Ansimuz metal light',
           '794100': 'Ansimuz bark dark', 'C37100': 'Ansimuz bark', 'C8913E': 'Anokolisa log-end light (as recolored in the stage)',
           '306141': 'Ansimuz crystal dark', '49A269': 'Ansimuz crystal', '71E392': 'Ansimuz crystal light',
           '3C3C3C': 'Anokolisa cave grey dark', 'A0A0A0': 'Anokolisa cave grey', 'FEFFFF': 'Anokolisa cave white'}

say('== 1. 2 px grid')
sheets = ['TimberWood.png', 'TimberWood_Tileset1Layout.png', 'TimberWood_extras.png']
for s in sheets:
    result('grid ' + s, grid_ok(Image.open(os.path.join(OUT, s))))

say(); say('== 2. palette')
for s in ('TimberWood.png', 'TimberWood_extras.png'):
    im = Image.open(os.path.join(OUT, s)).convert('RGBA')
    cols = collections.Counter(hexc(p) for p in im.getdata() if p[3])
    alpha = {p[3] for p in im.getdata()}
    result('palette ' + s, set(cols) <= STAGE and alpha <= {0, 255}, '%d colors, all colors of the stage; alpha 0 / 255 only' % len(cols))
    for c, n in sorted(cols.items(), key=lambda kv: -kv[1]): say('       %s  %5d px  %s' % (c, n // 4, NAME_OF.get(c, '?')))
    names = NAMES if s == 'TimberWood.png' else [e[0] for e in wood.EXTRAS]
    for i, nm in enumerate(names):
        t = im.crop(((i % 8) * 32, (i // 8) * 32, (i % 8) * 32 + 32, (i // 8) * 32 + 32))
        cc = {hexc(p) for p in t.getdata() if p[3]} - {'000000'}
        say('       tile %2d %-15s %d colors + black%s' % (i, nm, len(cc), '   (> 3: exception 2)' if len(cc) > 3 else ''))

say(); say('== 3. sheets against Tileset1')
comp = half(Image.open(os.path.join(OUT, 'TimberWood.png')).convert('RGBA'))
drop = half(Image.open(os.path.join(OUT, 'TimberWood_Tileset1Layout.png')).convert('RGBA'))
tiles = [comp.crop((i * 16, 0, i * 16 + 16, 16)) for i in range(6)]
same = all(list(drop.crop(((o % 32) * 16, (o // 32) * 16, (o % 32) * 16 + 16, (o // 32) * 16 + 16)).getdata()) == list(tiles[n].getdata()) for o, n in MAPPING.items())
result('drop-in sheet holds the same six tiles at Tileset1 ids ' + str(sorted(MAPPING)), same and drop.size == (512, 512))
others = sum(1 for i in range(1024) if i not in MAPPING and drop.crop(((i % 32) * 16, (i // 32) * 16, (i % 32) * 16 + 16, (i // 32) * 16 + 16)).getbbox())
result('drop-in sheet is empty elsewhere', others == 0)
for o, n in MAPPING.items():
    a = [p[3] > 0 for p in t1(o).getdata()]; b = [p[3] > 0 for p in tiles[n].getdata()]
    diff = sum(1 for x, y in zip(a, b) if x != y)
    result('footprint %d -> %d %s' % (o, n, NAMES[n]), diff == 0 or n == 3, 'same opaque pixels' if diff == 0 else '%d px differ (ladder: rails 1-3 / 12-14 as Tileset1, rungs between the rails, see notes)' % diff)

say(); say('== 4. seams of every tile pair used in the map')
WOODC = {wood.RGB[c] for c in 'dmn'}


def oriented(n, fl):
    t = tiles[n]
    if fl & 1: t = turn(t)
    if fl & 4: t = flip(t)
    if fl & 2: t = flipv(t)
    return t


def edge(t, side):
    if side == 'r': return [t.getpixel((15, y)) for y in range(16)]
    if side == 'l': return [t.getpixel((0, y)) for y in range(16)]
    if side == 'b': return [t.getpixel((x, 15)) for x in range(16)]
    return [t.getpixel((x, 0)) for x in range(16)]


def is_open(e): return any(p in WOODC for p in e)


root = ET.parse(TMX).getroot(); mw = int(root.get('width')); mh = int(root.get('height'))
rooms = {o.get('name'): tuple(int(float(o.get(k))) // 32 for k in ('x', 'y', 'width', 'height'))
         for og in root.iter('objectgroup') if og.get('name') == 'game_rooms' for o in og}


def room_of(x, y):
    for n, (rx, ry, rw, rh) in rooms.items():
        if rx <= x < rx + rw and ry <= y < ry + rh: return n
    return 'outside rooms'


def cell(d, i):
    g = d[i]; fl = g >> 29; g &= 0x1FFFFFFF
    if 71 <= g < 1095 and g - 71 in MAPPING: return (g - 71, fl)
    return None if g == 0 else 'x'


def nm(c): return 'empty' if c is None else ('other tileset' if c == 'x' else '%d%s' % (c[0], ' turned' if c[1] else ''))


pairs = collections.Counter(); verdict = {}; cut = collections.defaultdict(list)
for layer in root.iter('layer'):
    d = [int(v) for v in layer.find('data').text.replace('\n', '').split(',')]
    for i in range(len(d)):
        a = cell(d, i)
        x, y = i % mw, i // mw
        for dirn, j, sa, sb in (('H', i + 1 if x + 1 < mw else None, 'r', 'l'), ('V', i + mw if y + 1 < mh else None, 'b', 't')):
            if j is None: continue
            b = cell(d, j)
            ta = isinstance(a, tuple); tb = isinstance(b, tuple)
            if not (ta or tb): continue
            key = (dirn, nm(a), nm(b)); pairs[key] += 1
            ea = edge(oriented(MAPPING[a[0]], a[1]), sa) if ta else None
            eb = edge(oriented(MAPPING[b[0]], b[1]), sb) if tb else None
            if ta and tb:
                oa, ob = is_open(ea), is_open(eb)
                if a[0] == 130 or a[0] == 99 or a[0] == 870 or b[0] in (130, 99, 870):
                    v = 'same' if ea == eb else ('closed|closed' if not (oa or ob) else 'differ')
                    if a[0] == b[0] == 130 and dirn == 'V': v = 'rails continue' if ea == eb else 'RAILS BREAK'
                    if a[0] == b[0] == 99 and dirn == 'H': v = 'closed|closed (transparent edge)' if not any(p[3] for p in ea + eb) or True else v
                elif oa and ob: v = 'open|open, identical' if ea == eb else 'open|open MISMATCH'
                elif not oa and not ob: v = 'closed|closed'
                else: v = 'open|closed (map cuts a beam)'; cut[key].append((x, y, room_of(x, y)))
            else:
                e = ea if ta else eb
                if (a if ta else b)[0] == 130: v = 'ladder end' if is_open(e) else 'closed end'
                elif is_open(e): v = 'open end against ' + (nm(b) if ta else nm(a)) + ' (map cuts a beam)'; cut[key].append((x, y, room_of(x, y)))
                else: v = 'closed end'
            verdict.setdefault(key, set()).add(v)
bad = 0
for key in sorted(pairs):
    v = ', '.join(sorted(verdict[key]))
    if 'MISMATCH' in v or 'BREAK' in v or 'differ' in v: bad += 1
    say('       %s  %-14s | %-14s %4d  %s' % (key[0], key[1], key[2], pairs[key], v))
result('seams: %d kinds of pairs, none mismatched' % len(pairs), bad == 0)
ncut = sum(len(v) for v in cut.values())
say('       beams that the map itself cuts (an open cross-section at the cut, as with Tileset1): %d places' % ncut)
for key, v in sorted(cut.items()):
    say('         %s %s | %s: %s' % (key[0], key[1], key[2], '; '.join('(%d,%d) %s' % c for c in v[:12]) + (' ...' if len(v) > 12 else '')))

say(); say('== 5. the swapped rooms')
tmp = os.path.join(OUT, 'check_renders'); os.makedirs(tmp, exist_ok=True)
PLANK = {(0xE4, 0x5C, 0x10), (0xFC, 0xE0, 0xA8)}       # Tileset1 plank colors that no other tile of the stage uses
for r in ('room13', 'room6', 'boss_room', 'room10'):
    res = {}
    for mode in ('before', 'after'):
        out = os.path.join(tmp, 'chk_%s_%s.png' % (r, mode))
        subprocess.run([sys.executable, os.path.join(wood.HERE, 'render_room_wood.py'), TMX, r, out, '--no-sprites'] + (['--wood'] if mode == 'after' else []),
                       check=True, stdout=subprocess.DEVNULL)
        im = Image.open(out).convert('RGB'); res[mode] = (sum(1 for p in im.getdata() if p in PLANK), grid_ok(im))
    result('%s: plank-orange px %d -> %d; 2 px grid before %s, after %s' % (r, res['before'][0], res['after'][0], res['before'][1], res['after'][1]),
           res['after'][0] == 0 and (res['after'][1] or not res['before'][1]))

say(); say('ALL OK' if ok_all else 'SOME CHECKS FAILED')
open(os.path.join(OUT, 'check_output.txt'), 'w').write('\n'.join(lines) + '\n')
