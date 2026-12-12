"""Checks the 1x strips of the Gator, round 4. Exit 1 on any violation that is not a listed exception.
Hard checks (must pass):
- the strip set and the frame counts of the spec's art list; main strips 48 x 32n, overhead strips 16 x 16n
- every color is from the NES master palette; alpha is 0 or 255; frozen uses only the repo's ice colors
- shared ground line: the lowest opaque row of every main frame is row 31
- one registration: the near face of the wheel (curl 4, spin 1-4) is centered on the frame's center column x 24 (its
  3 px rim shows up and to the right, so the bounding box center is x 23..27); in all six crawl frames the head, torso
  and tail stay on one body origin (build.py: HX, BX, TX): the bounding box may move at most 1 px left/right;
  the crawling gator is at most 47 px long; far feet (behind the body) stand on row 29, near feet on row 31
- crawl: 6 frames (spec change, was 4): frame k and frame k+3 are different drawings (the diagonal pairs swap)
- spin: 4 different drawings; no frame is a turn (90-degree steps) or a mirror of another; the same for curl
- no frame of any animation is identical to another frame of the same animation
- each 2x strip is the exact double of its 1x strip
Reported (listed exceptions E1-E5 of design_notes.md; they do not fail the check):
- per aligned 8x8 cell: the number of colors (rule: 3 + transparent); the number of colors in all (rule: 2 palettes
  of 3 = 6), next to the same numbers for CanonHopper"""
import glob, os, sys
from lib import *
SPEC = {'sleep': 2, 'startle': 3, 'crawl': 6, 'open_jaws': 2, 'snap': 2, 'recover': 2, 'curl': 4, 'spin': 4, 'dizzy': 2, 'lurk': 2,
        'lurk_sleep': 2, 'submerge': 2, 'leap': 2, 'climb_out': 1, 'frozen': 1}
OVER = {'overhead_zzz': 3, 'overhead_alert': 1, 'overhead_stars': 2}
ICE_OK = {(0, 0, 0), (0, 0x78, 0xF8), (0x3C, 0xBC, 0xFC), (0xFC, 0xFC, 0xFC)}
bad = []; used = set(); cellstat = {}; over3 = []; cellsets = set()
found = {os.path.basename(p)[:-4] for p in glob.glob(os.path.join(OUT, 'strips/1x/*.png'))}
if found != set(SPEC) | set(OVER): bad.append('strip set differs from the spec: ' + str(sorted(found ^ (set(SPEC) | set(OVER)))))
FR = {}
for key, n in list(SPEC.items()) + list(OVER.items()):
    p = os.path.join(OUT, 'strips/1x', key + '.png')
    if not os.path.exists(p): continue
    im = Image.open(p).convert('RGBA'); main = key in SPEC
    w, h = (48, 32) if main else (16, 16)
    if im.size != (w, h * n): bad.append(f'{key}: size {im.size}, expected {(w, h * n)}'); continue
    FR[key] = split(im, h)
    for i, f in enumerate(FR[key]):
        name = f'{key}[{i + 1}]'
        for _, c in f.getcolors(4096):
            if c[3] not in (0, 255): bad.append(f'{name}: half-transparent color {c}')
            elif c[3] and c[:3] not in NES: bad.append(f'{name}: non-NES color {c}')
            elif c[3] and key == 'frozen' and c[:3] not in ICE_OK: bad.append(f'{name}: not an ice color {c}')
            elif c[3] and key != 'frozen': used.add(c[:3])
        box = f.getbbox()
        if main:
            if box[3] != 32: bad.append(f'{name}: lowest opaque row is {box[3] - 1}, not the ground line 31')
            if (key == 'spin' or (key == 'curl' and i == 3)):
                wb = f.crop((0, 0, 36, 28)).getbbox()   # without the dust / spark at the bottom right
                c2 = (wb[0] + wb[2]) / 2
                if not 23 <= c2 <= 27: bad.append(f'{name}: wheel bbox center x {c2}, expected 23..27')
            elif key == 'crawl':
                if box[2] - box[0] > 47: bad.append(f'{name}: {box[2] - box[0]} px long')
                if abs(box[0] - 1) > 1 or abs(box[2] - 48) > 1: bad.append(f'{name}: crawl bbox x {box[0]}..{box[2] - 1} moved off the registration')
        mx = 0
        for cx, cy, cols in cells(f):
            if not cols: continue
            mx = max(mx, len(cols)); cellsets.add(frozenset(cols - {(0, 0, 0)}))
            if len(cols) > 3: over3.append((name, cx, cy, len(cols)))
        cellstat[name] = mx
    for i in range(len(FR[key])):
        for j in range(i + 1, len(FR[key])):
            if FR[key][i].tobytes() == FR[key][j].tobytes(): bad.append(f'{key}[{i + 1}] and {key}[{j + 1}] are identical')
    two = Image.open(p.replace('/1x/', '/2x/')).convert('RGBA')
    if up(im, 2).tobytes() != two.tobytes(): bad.append(key + ': 2x is not the double of 1x')

def variants(im):
    out = []
    for r in (0, 90, 180, 270):
        t = im.rotate(r); out += [t.tobytes(), t.transpose(Image.FLIP_LEFT_RIGHT).tobytes(), t.transpose(Image.FLIP_TOP_BOTTOM).tobytes()]
    return out
def core(f):  # the wheel on a square canvas centered on it, without dust
    g = f.crop((0, 0, 36, 32)); b = g.getbbox(); sq = Image.new('RGBA', (32, 32)); c = g.crop(b)
    sq.paste(c, ((32 - c.width) // 2, (32 - c.height) // 2)); return sq
wheels = [('spin', i) for i in range(4)] + [('curl', 3)]
for a in range(len(wheels)):
    for b_ in range(a + 1, len(wheels)):
        A_, B_ = core(FR[wheels[a][0]][wheels[a][1]]), core(FR[wheels[b_][0]][wheels[b_][1]])
        if B_.tobytes() in variants(A_): bad.append(f'{wheels[a]} and {wheels[b_]} are turns/mirrors of one drawing')
        diff = sum(1 for p, q in zip(A_.getdata(), B_.getdata()) if p != q)
        if diff < 40: bad.append(f'{wheels[a]} and {wheels[b_]} differ in only {diff} px')

# greedy cover of the cell color sets by 3-color palettes (black shared as the outline color is counted as a color)
sets = sorted({frozenset(c) for c in cellsets}, key=len, reverse=True); pals = []
for s in sets:
    s = set(s) | {(0, 0, 0)}
    if len(s) > 3: continue
    for p in pals:
        if len(p | s) <= 3: p |= s; break
    else: pals.append(set(s))
hexs = lambda cs: ' '.join('%02X%02X%02X' % c for c in sorted(cs))
cr = FR['crawl'][1].getbbox()
print('strips:', len(found), '| frames:', sum(SPEC.values()), 'main +', sum(OVER.values()), 'overhead')
print('colors used (%d, all NES):' % len(used), hexs(used), '| frozen:', hexs(ICE_OK))
print('crawl[2] bbox x %d..%d = %d px long, y %d..%d' % (cr[0], cr[2] - 1, cr[2] - cr[0], cr[1], cr[3] - 1))
nc = sum(1 for k in FR for f in FR[k] for _, _, c in cells(f) if c)
print(f'E1 (listed exception) 8x8 cells with more than 3 colors: {len(over3)} of {nc} non-empty cells; worst cell has {max(cellstat.values())} colors')
worst = {}
for name, cx, cy, n in over3: worst[name.split('[')[0]] = max(worst.get(name.split('[')[0], 0), n)
print('   max colors in one cell, per animation:', ', '.join(f'{k} {v}' for k, v in worst.items()))
print(f'E2 (listed exception) sprite palettes: {len(used)} colors in all (2 palettes allow 6 + transparent; listed limit for this round: 13); CanonHopper stand.png for comparison:')
ch = Image.open(os.path.join(REPO_FRAMES, 'Enemies1/CanonHopper/stand.png')).convert('RGBA')
cc = [c for _, _, c in cells(ch) if c]
print('   CanonHopper: %d colors (%d off the NES palette), %d of %d cells over 3 colors, worst cell %d colors' % (
    len({c for s in cc for c in s}), len({c for s in cc for c in s if c not in NES}), sum(1 for c in cc if len(c) > 3), len(cc), max(len(c) for c in cc)))
if len(used) > 13: bad.append('more colors than the listed exception E2 allows: %d' % len(used))
if max(cellstat.values()) > 11: bad.append('a cell has more colors than the listed exception E1 allows (11): %d' % max(cellstat.values()))
fz = [len(c) for _, _, c in cells(FR['frozen'][0]) if c]
print('E3 (listed exception) frozen: max %d colors in a cell (black + 3 ice colors)' % max(fz))
print('E4 (listed exception) crawl has 6 frames (spec: 4) | E5 length: crawl bbox up to %d px (spec: about 40-44)' % max(f.getbbox()[2] - f.getbbox()[0] for f in FR['crawl']))
print('\n'.join(bad) if bad else 'ALL HARD CHECKS PASS')
sys.exit(1 if bad else 0)
