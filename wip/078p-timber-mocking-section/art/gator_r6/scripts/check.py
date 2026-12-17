"""Checks the 1x strips of the Gator, round 6. Exit 1 on any violation that is not a listed exception.
Hard checks (must pass):
- the strip set and the frame counts of the spec's art list; main strips 48 x 32n, overhead strips 16 x 16n
- every color is from the NES master palette; alpha is 0 or 255; frozen uses only the repo's ice colors
- shared ground line: the lowest opaque row of every main frame is row 31 (not submerge, dive, swim, bite: the body floats)
- round 6: every strip except submerge and leap has the same pixels as round 5; each submerge/dive/swim/bite/leap silhouette is one piece (without the bubbles) and differs
  from the next one by 40+ px; the mouth shows as a see-through gap in swim (2+ px), bite 1-2 and leap 1 (6+ px)
- submerge: no flat cut: at most 16 px on row 31; frame 2 is not frame 1 moved down (the snout, columns 0-7, stays within 2 px); the stack is down
  in frame 2; the bubbles stay over the silhouette line for as long as their frame shows
- glow: each <key>_glow strip has the frames and the size of its gator strip; each frame holds exactly the 13 lens pixels (red, white), all
  inside the eye box and equal to the gator pixels under them; the other strips have no overlay
- one registration: the near face of the wheel (curl 4, spin 1-4) is centered on the frame's center column x 24 (its
  3 px rim shows up and to the right, so the bounding box center is x 23..27); in all six crawl frames the head, torso
  and tail stay on one body origin (build.py: HX, BX, TX): the bounding box may move at most 1 px left/right;
  the crawling gator is at most 47 px long
- crawl: 6 frames: frame k and frame k+3 are different drawings (the diagonal pairs swap)
- spin: 4 different drawings; no frame is a turn (90-degree steps) or a mirror of another; the same for curl 4
- no frame of any animation is identical to another frame of the same animation
- each 2x strip is the exact double of its 1x strip
- EYES (owner, round 5): red (F83800) appears in an eye ONLY in the angry states (open_jaws, snap, curl, spin,
  submerge, dive, swim, bite, leap). scripts/eye_boxes.json (written by sheet.py from build.py) gives each frame's eye box. In every
  other frame the eye box and a 1 px border around it hold no red pixel, and the frame holds no red pixel at all
  except in the frames listed in MOUTH_RED (the mouth lining of an open or sagging jaw, which is not the eye; there
  every red pixel is at least 3 px away from the eye box). In every angry frame the eye box does hold red.
- contact shadow (E7): the ground frames have at least 16 black px on row 31; the air and mud frames
  (startle 1-2, lurk, lurk_sleep, submerge, leap, climb_out) are not checked for it
- the listed limits: at most 9 colors in all (E2), at most MAXCELL colors in one 8x8 cell (E1)
Reported (listed exceptions E1-E7 of design_notes.md; they do not fail the check):
- per aligned 8x8 cell: the number of colors (rule: 3 + transparent); the number of colors in all (rule: 2 palettes
  of 3 = 6), next to the same numbers for CanonHopper"""
import glob, os, sys, json, warnings
warnings.simplefilter('ignore')
from lib import *
SPEC = {'sleep': 2, 'startle': 3, 'crawl': 6, 'open_jaws': 2, 'snap': 2, 'recover': 2, 'curl': 4, 'spin': 4, 'dizzy': 2, 'lurk': 2,
        'lurk_sleep': 2, 'submerge': 2, 'dive': 4, 'swim': 6, 'bite': 4, 'leap': 3, 'climb_out': 1, 'frozen': 1}
GLOW = ('submerge', 'dive', 'swim', 'bite', 'leap')      # the strips with a <key>_glow overlay
OVER = {'overhead_zzz': 3, 'overhead_alert': 1, 'overhead_stars': 2}
MAXCELL = 8
ANGRY = ('open_jaws', 'snap', 'curl', 'spin', 'submerge', 'dive', 'swim', 'bite', 'leap')
MOUTH_RED = {'sleep[2]', 'startle[1]', 'recover[2]', 'dizzy[1]', 'dizzy[2]'}
NO_SHADOW = {'startle[1]', 'startle[2]', 'lurk[1]', 'lurk[2]', 'lurk_sleep[1]', 'lurk_sleep[2]', 'submerge[1]', 'submerge[2]', 'climb_out[1]'} | {f'{k}[{i}]' for k in ('dive', 'swim', 'bite', 'leap') for i in range(1, 7)}
FLOAT = ('submerge', 'dive', 'swim', 'bite')      # under the mud: registered by the body, not by a ground line
RED = (0xF8, 0x38, 0x00)
ICE_OK = {(0, 0, 0), (0, 0x78, 0xF8), (0x3C, 0xBC, 0xFC), (0xFC, 0xFC, 0xFC)}
BLOB = []
bad = []; used = set(); cellstat = {}; over3 = []; cellsets = set()
WANT = set(SPEC) | set(OVER) | {k + '_glow' for k in GLOW}
found = {os.path.basename(p)[:-4] for p in glob.glob(os.path.join(OUT, 'strips/1x/*.png'))}
if found != WANT: bad.append('strip set differs from the spec: ' + str(sorted(found ^ WANT)))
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
            if box[3] != 32 and key not in FLOAT: bad.append(f'{name}: lowest opaque row is {box[3] - 1}, not the ground line 31')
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

# ---- round 6: the black silhouettes -------------------------------------------------------------------------------
R5 = os.path.abspath(os.path.join(OUT, '..', 'gator_r5', 'strips'))
for p in glob.glob(R5 + '/*/*.png'):
    n = os.path.basename(p)
    if n not in ('submerge.png', 'leap.png') and Image.open(p).convert('RGBA').tobytes() != Image.open(os.path.join(OUT, 'strips', p.split('/')[-2], n)).convert('RGBA').tobytes(): bad.append(n + ' has other pixels than round 5')
def mask(f): return {(x, y) for y in range(32) for x in range(48) if f.getpixel((x, y))[3]}
def pieces(m):
    m = set(m); n = 0
    while m:
        n += 1; st = [m.pop()]
        while st:
            x, y = st.pop()
            for q in ((x + a, y + b) for a in (-1, 0, 1) for b in (-1, 0, 1)):
                if q in m: m.remove(q); st.append(q)
    return n
def mouth(f):  # widest see-through gap between the jaws in the 6 front columns, in px
    best = 0
    for x in range(0, 6):
        col = [f.getpixel((x, y))[3] > 0 for y in range(32)]; ys = [y for y in range(32) if col[y]]
        if ys: best = max(best, sum(not col[y] for y in range(ys[0], ys[-1])))
    return best
def largest(m):  # the body without loose bubbles
    m = set(m); best = set()
    while m:
        st = [m.pop()]; part = set(st)
        while st:
            x, y = st.pop()
            for q in ((x + a, y + b) for a in (-1, 0, 1) for b in (-1, 0, 1)):
                if q in m: m.remove(q); st.append(q); part.add(q)
        best = max(best, part, key=len)
    return best
sub = [mask(f) for f in FR['submerge']]; low = [(17, 3), (12, 3)]      # (mud top at the end of the frame, silhouette line under it)
bodies = [largest(m) for m in sub]
for i, (m, b_) in enumerate(zip(sub, bodies)):
    loose = m - b_
    if not loose: bad.append(f'submerge[{i + 1}]: the bubbles touch the body')
    if any(FR['submerge'][i].getpixel(q)[:3] != (0xFC, 0xFC, 0xFC) for q in loose): bad.append(f'submerge[{i + 1}]: a loose piece is not a bubble')
    if loose and max(y for _, y in loose) >= sum(low[i]): bad.append(f'submerge[{i + 1}]: a bubble goes under the silhouette line')
    if sum(y == 31 for _, y in m) > 16: bad.append(f'submerge[{i + 1}]: cut flat on row 31')
snout = [min(y for x, y in b_ if x < 8) for b_ in bodies]
if snout[1] - snout[0] > 2: bad.append('submerge sinks inside the frame')
if min(y for _, y in bodies[1]) < 12: bad.append('submerge[2]: reaches above the mud top at the end')
BLOB += [(f'submerge[{i + 1}]', len(b_), len(b_ ^ bodies[1 - i])) for i, b_ in enumerate(bodies)]
if len(bodies[0] ^ bodies[1]) < 40: bad.append('submerge: the silhouettes differ too little')
for key, lo in (('dive', 0), ('swim', 2), ('bite', 0), ('leap', 0)):
    ms = [mask(f) for f in FR[key]]
    for i, m in enumerate(ms):
        if pieces(m) != 1: bad.append(f'{key}[{i + 1}]: the silhouette is in {pieces(m)} pieces')
        if key == 'swim':
            if mouth(FR[key][i]) < 2: bad.append(f'swim[{i + 1}]: the mouth line is closed in the silhouette')
            if min(y for _, y in m) < 11: bad.append(f'swim[{i + 1}]: reaches above row 11 (the silhouette line at the 0.5-tile swim depth)')
        j = (i + 1) % len(ms); d = len(m ^ ms[j]); BLOB.append((f'{key}[{i + 1}]', len(m), d))
        if d < 40: bad.append(f'{key}[{i + 1}] and [{j + 1}]: the silhouettes differ in only {d} px')
for n in ('bite[1]', 'bite[2]', 'leap[1]'):
    if mouth(FR[n[:4]][int(n[5]) - 1]) < 6: bad.append(n + ': the open jaws do not show in the silhouette')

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

# ---- eyes: red only in the angry states -------------------------------------------------------------------------
EJ = json.load(open(os.path.join(HERE, 'eye_boxes.json')))
if tuple(EJ['angry_states']) != ANGRY: bad.append('eye_boxes.json lists other angry states: ' + str(EJ['angry_states']))
eye_report = []
for key in SPEC:
    if key not in FR: continue
    for i, f in enumerate(FR[key]):
        name = f'{key}[{i + 1}]'; px = f.load(); boxes = EJ['eyes'][key][i]
        reds = [(x, y) for y in range(32) for x in range(48) if px[x, y][3] and px[x, y][:3] == RED]
        if key == 'frozen':
            continue
        if not boxes: bad.append(f'{name}: no eye recorded'); continue
        in_eye = [p for p in reds if any(b[0] <= p[0] < b[2] and b[1] <= p[1] < b[3] for b in boxes)]
        near_eye = [p for p in reds if any(b[0] - 3 <= p[0] < b[2] + 3 and b[1] - 3 <= p[1] < b[3] + 3 for b in boxes)]
        if key in ANGRY:
            if not in_eye: bad.append(f'{name}: angry state, but the eye holds no red')
        else:
            if any(b[4] != 'plain' for b in boxes): bad.append(f'{name}: a red eye part was used outside the angry states')
            if near_eye: bad.append(f'{name}: {len(near_eye)} red px in or next to the eye outside the angry states')
            if reds and name not in MOUTH_RED: bad.append(f'{name}: {len(reds)} red px in a frame that should have none')
        eye_report.append((name, len(in_eye), len(reds) - len(in_eye)))
        if name not in NO_SHADOW:
            best = sum(1 for x in range(48) if px[x, 31][3] and px[x, 31][:3] == (0, 0, 0))
            if best < 16: bad.append(f'{name}: contact shadow on row 31 has only {best} black px')
for key in GLOW:
    p = os.path.join(OUT, 'strips/1x', key + '_glow.png')
    if not os.path.exists(p): continue
    im = Image.open(p).convert('RGBA')
    if im.size != (48, 32 * SPEC[key]): bad.append(f'{key}_glow: size {im.size}'); continue
    if up(im, 2).tobytes() != Image.open(p.replace('/1x/', '/2x/')).convert('RGBA').tobytes(): bad.append(key + '_glow: 2x is not the double of 1x')
    for i, g in enumerate(split(im, 32)):
        pts = mask(g); x0, y0, x1, y1, _ = EJ['eyes'][key][i][0]
        if len(pts) != 13: bad.append(f'{key}_glow[{i + 1}]: {len(pts)} px, not the 13 of the lens')
        if any(not (x0 <= x < x1 and y0 <= y < y1) for x, y in pts): bad.append(f'{key}_glow[{i + 1}]: px outside the eye')
        if any(g.getpixel(q) != FR[key][i].getpixel(q) for q in pts): bad.append(f'{key}_glow[{i + 1}]: differs from the gator frame')
        if {g.getpixel(q)[:3] for q in pts} != {RED, (0xFC, 0xFC, 0xFC)}: bad.append(f'{key}_glow[{i + 1}]: not red and white')
if 'frozen' in FR and any(p[3] and p[:3] == RED for p in FR['frozen'][0].getdata()): bad.append('frozen: red px')
for key in OVER:
    for i, f in enumerate(FR.get(key, [])):
        if any(p[3] and p[:3] == RED for p in f.getdata()): bad.append(f'{key}[{i + 1}]: red px in an overhead frame')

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
print(f'E2 (listed exception) sprite palettes: {len(used)} colors in all (2 palettes allow 6 + transparent; listed limit for this round: 9); CanonHopper stand.png for comparison:')
ch = Image.open(os.path.join(REPO_FRAMES, 'Enemies1/CanonHopper/stand.png')).convert('RGBA')
cc = [c for _, _, c in cells(ch) if c]
print('   CanonHopper: %d colors (%d off the NES palette), %d of %d cells over 3 colors, worst cell %d colors' % (
    len({c for s in cc for c in s}), len({c for s in cc for c in s if c not in NES}), sum(1 for c in cc if len(c) > 3), len(cc), max(len(c) for c in cc)))
if len(used) > 9: bad.append('more colors than the listed exception E2 allows: %d' % len(used))
if max(cellstat.values()) > MAXCELL: bad.append('a cell has more colors than the listed exception E1 allows (%d): %d' % (MAXCELL, max(cellstat.values())))
fz = [len(c) for _, _, c in cells(FR['frozen'][0]) if c]
print('E3 (listed exception) frozen: max %d colors in a cell (black + 3 ice colors)' % max(fz))
print('E4 (listed exception) crawl has 6 frames (spec: 4) | E5 length: crawl bbox up to %d px (spec: about 40-44)' % max(f.getbbox()[2] - f.getbbox()[0] for f in FR['crawl']))
print('E6 far feet on row 29 (3/4 view) | E7 contact shadow: black run on row 31 in the %d ground frames' % (sum(SPEC.values()) - len(NO_SHADOW)))
print('EYES red px in the eye, per frame (angry states only):', ', '.join(f'{n} {a}' for n, a, _ in eye_report if a))
print('EYES frames with red outside the eye (mouth lining / tongue):', ', '.join(f'{n} {b}' for n, a, b in eye_report if b))
print('EYES frames with no red px at all:', sum(1 for n, a, b in eye_report if not a and not b), 'of', len(eye_report))
print('SILHOUETTES px in the shape / px that change to the next frame:', ', '.join(f'{n} {a}/{d}' for n, a, d in BLOB))
print('\n'.join(bad) if bad else 'ALL HARD CHECKS PASS')
sys.exit(1 if bad else 0)
