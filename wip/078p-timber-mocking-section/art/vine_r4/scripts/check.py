"""Checks the exported art in ../1x and the preview GIF. Exit code 1 on any violation.
The hard rules (NES colors, no half-transparent px, frame sizes, seams in every order and state, one GIF palette)
have no exception. The per-8x8 and palette-count rules of docs/ways-of-working/art.md are checked against the
exceptions that the owner allowed for this vine and that vine_notes.md lists (EXC below): a result inside the
exception is reported as 'exception', a result outside it is a violation."""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image
import vine as V
NES = set("""000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878
0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058
0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888
3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8
A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split())
def hx(c): return '%02X%02X%02X' % tuple(c[:3])
C = {k: hx(v) for k, v in V.COL.items() if v}
# the 4 palettes of 3 colors that the vine is built from (each is a legal NES sprite palette)
PALS = {'vine': {C['K'], C['D'], C['G']}, 'cord': {C['t'], C['T'], C['H']}, 'plug': {C['p'], C['P'], C['W']}, 'copper': {C['K'], C['c'], C['C']}}
assert C['H'] == C['I'], 'the two cords share one shine color'
# the listed exceptions (vine_notes.md, "Exceptions to the NES rules"): per piece group, the most palettes that one
# 8x8 cell may mix and the most colors it may hold; and the palettes of the whole entity
EXC = {'mid': dict(pals=2, colors=6), 'top': dict(pals=3, colors=7), 'bot': dict(pals=3, colors=9), 'entity_pals': 4}
RULE = dict(pals=1, colors=3, entity_pals=2)
def group(n): return 'top' if n in V.TOPS + V.GRIPS else 'bot' if n == 'bot' else 'mid'
bad = []
frames = {}   # (piece, state) -> [frames]
STATES = list(V.STATES) + ['spark']
stat = {}     # piece -> dict(cells, over3, maxc, maxp)
allc = set(); used_pals = set()
for n in V.ALL:
    st_ = stat.setdefault(n, dict(cells=0, over=0, maxc=0, maxp=0))
    for st in STATES:
        if st == 'spark' and n != 'bot': continue
        p = os.path.join(V.OUT, '1x', n, st + '.png')
        im = Image.open(p).convert('RGBA')
        nf = len(V.durs(st))
        if im.size != (16 * nf, 16): bad.append('%s: size %s, want %s' % (p, im.size, (16 * nf, 16)))
        fs = [im.crop((i * 16, 0, i * 16 + 16, 16)) for i in range(nf)]
        frames[(n, st)] = fs
        for fi, f in enumerate(fs):
            px = f.load()
            for y in range(16):
                for x in range(16):
                    r, g, b, a = px[x, y]
                    if a not in (0, 255): bad.append('%s/%s[%d] semi-transparent px at %d,%d' % (n, st, fi, x, y))
                    if a and hx((r, g, b)) not in NES: bad.append('%s/%s[%d] non-NES color %s' % (n, st, fi, hx((r, g, b))))
            if not any(px[x, y][3] for y in range(16) for x in range(16)): bad.append('%s/%s[%d] empty frame' % (n, st, fi))
            for cy in (0, 8):
                for cx in (0, 8):
                    cols = {hx(px[x, y]) for y in range(cy, cy + 8) for x in range(cx, cx + 8) if px[x, y][3]}
                    if not cols: continue
                    allc |= cols
                    # fewest of the 4 palettes that cover the cell (black is in two of them and is free once one is used)
                    need = None
                    names = list(PALS)
                    for m in range(1, 1 << len(names)):
                        sel = [names[i] for i in range(len(names)) if m >> i & 1]
                        if cols <= set().union(*(PALS[s] for s in sel)) and (need is None or len(sel) < len(need)): need = sel
                    if need is None: bad.append('%s/%s[%d] cell %d,%d: colors %s are outside the 4 palettes' % (n, st, fi, cx, cy, sorted(cols))); continue
                    used_pals |= set(need)
                    st_['cells'] += 1; st_['over'] += len(cols) > RULE['colors'] or len(need) > RULE['pals']
                    st_['maxc'] = max(st_['maxc'], len(cols)); st_['maxp'] = max(st_['maxp'], len(need))
                    e = EXC[group(n)]
                    if len(cols) > e['colors'] or len(need) > e['pals']:
                        bad.append('%s/%s[%d] cell %d,%d: %d colors / %d palettes is outside the listed exception (%d / %d)' % (n, st, fi, cx, cy, len(cols), len(need), e['colors'], e['pals']))
if len(used_pals) > EXC['entity_pals']: bad.append('entity uses %d palettes' % len(used_pals))
# seams: every frame of every upper piece over every frame of every lower piece, in every order and state.
# The twist runs on through the seam: row 15 must be turn row 7 and row 0 turn row 0 of the cable at the seam column.
def row(f, y): return [f.getpixel((x, y)) for x in range(16)]
def want(ty):
    r = [(0, 0, 0, 0)] * 16
    r[V.CX - 1] = r[V.CX + 5] = V.K
    for i, ch in enumerate(V.TWIST[ty]): r[V.CX + i] = V.COL[ch]
    return r
W15, W0 = want(7), want(0)
uppers = V.TOPS + V.ORDER_MID; lowers = V.ORDER_MID + ['bot']
pairs = 0
for u in uppers:
    for l in lowers:
        for su in STATES:
            for fi, fu in enumerate(frames.get((u, su), [])):
                ru = row(fu, 15)
                for sl in STATES:
                    for fj, fl in enumerate(frames.get((l, sl), [])):
                        pairs += 1
                        if ru != W15 or row(fl, 0) != W0: bad.append('seam %s/%s[%d] over %s/%s[%d] breaks the twist' % (u, su, fi, l, sl, fj))
# the grip overlay: every frame is the same, and its row 15 continues into row 0 of `top` in every state and frame
# (the same colors in the same columns), so the cords run on from the vine tile into the branch tile
gp = 0
g0 = list(frames[('top_grip', 'idle')][0].get_flattened_data())
for (n, st), fs in frames.items():
    if n == 'top_grip':
        for fi, f in enumerate(fs):
            if list(f.get_flattened_data()) != g0: bad.append('top_grip/%s[%d] differs from idle[0]' % (st, fi))
    if n == 'top':
        for fi, f in enumerate(fs):
            gp += 1
            if row(f, 0) != row(frames[('top_grip', 'idle')][0], 15): bad.append('top_grip over top/%s[%d]: the cords do not continue' % (st, fi))
# the wall tops reach the wall: colored px on the wall edge column in every frame
for n, x in (('top_wall_l', 0), ('top_wall_r', 15)):
    for st in V.STATES:
        for fi, f in enumerate(frames[(n, st)]):
            if sum(1 for y in range(16) if f.getpixel((x, y))[3] and f.getpixel((x, y)) != V.K) < 6: bad.append('%s/%s[%d] does not reach the wall edge' % (n, st, fi))
# the fan rows of the tops (rows 0-8) stay still except for the frayed strand: checked as 'row 0 never changes'
for n in V.TOPS:
    r0 = row(frames[(n, 'idle')][0], 0)
    for st in V.STATES:
        for fi, f in enumerate(frames[(n, st)]):
            if row(f, 0) != r0: bad.append('%s/%s[%d] row 0 moves' % (n, st, fi))
# metal only where it is metal: copper appears in the tops (bare tips of the frayed strands) and in bot (prongs, spark) only;
# grey only in bot (the plug)
for (n, st), fs in frames.items():
    if group(n) == 'mid':
        for fi, f in enumerate(fs):
            if {hx(p) for p in f.get_flattened_data() if p[3]} & {C['c'], C['C'], C['p'], C['P'], C['W']}: bad.append('%s/%s[%d] has plug or copper colors' % (n, st, fi))
    if group(n) == 'top':
        for fi, f in enumerate(fs):
            if {hx(p) for p in f.get_flattened_data() if p[3]} & {C['p'], C['P'], C['W']}: bad.append('%s/%s[%d] has plug colors' % (n, st, fi))
# preview GIF: one shared palette
g = os.path.join(V.OUT, 'vine_preview_4x.gif')
if os.path.exists(g):
    im = Image.open(g); p0 = None; local = 0
    for i in range(im.n_frames):
        im.seek(i)
        pal = bytes(im.palette.palette) if im.palette else None
        if p0 is None: p0 = pal
        elif pal != p0: local += 1
    if local: bad.append('GIF: %d frames with a different palette' % local)
    print('GIF frames %d size %s, one palette: %s' % (im.n_frames, im.size, not local))
else: bad.append('preview GIF missing')
for f in ('1x/vine_10_segments.png', 'vine_10_segments_4x.png', 'vine_contact_sheet_4x.png', 'vine_notes.md'):
    if not os.path.exists(os.path.join(V.OUT, f)): bad.append('missing ' + f)
print('pieces %d %s' % (len(V.ALL), V.ALL))
print('states %s, frames %d, seam pairs checked %d (every order, state and frame); top_grip over top: %d frames' % (STATES, sum(len(v) for v in frames.values()), pairs, gp))
print('colors (%d, all NES): %s' % (len(allc), ' '.join(sorted(allc))))
print('palettes used: %s' % ', '.join('%s (%s)' % (k, ' '.join(sorted(PALS[k]))) for k in PALS if k in used_pals))
print('rule: 1 palette / 3 colors per 8x8 cell, 2 palettes per entity. Results against the listed exceptions:')
for n in V.ALL:
    s = stat[n]; e = EXC[group(n)]
    print('  %-10s cells %3d, over the rule %3d, max %d colors / %d palettes in a cell  (exception allows %d / %d): %s' % (
        n, s['cells'], s['over'], s['maxc'], s['maxp'], e['colors'], e['pals'], 'inside the exception' if s['maxc'] <= e['colors'] and s['maxp'] <= e['pals'] else 'VIOLATION'))
print('  entity: %d palettes (rule %d, exception allows %d)' % (len(used_pals), RULE['entity_pals'], EXC['entity_pals']))
for b in sorted(set(bad))[:40]: print('VIOLATION', b)
print('OK (no violation outside the listed exceptions)' if not bad else '%d violations' % len(set(bad)))
sys.exit(1 if bad else 0)
