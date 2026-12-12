"""Checks the exported art in ../1x and the preview GIF. Exit code 1 on any violation."""
import os, sys, itertools
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image
import vine as V
NES = set("""000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878
0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058
0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888
3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8
A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split())
bad = []
frames = {}   # (piece, state) -> [frames]
cell_pals = set()
STATES = list(V.STATES) + ['spark']
for n in V.ALL:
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
                    if a and '%02X%02X%02X' % (r, g, b) not in NES: bad.append('%s/%s[%d] non-NES color %02X%02X%02X' % (n, st, fi, r, g, b))
            for cy in (0, 8):
                for cx in (0, 8):
                    cols = frozenset(px[x, y][:3] for y in range(cy, cy + 8) for x in range(cx, cx + 8) if px[x, y][3])
                    if len(cols) > 3: bad.append('%s/%s[%d] cell %d,%d has %d colors' % (n, st, fi, cx, cy, len(cols)))
                    cell_pals.add(cols)
            if not any(px[x, y][3] for y in range(16) for x in range(16)): bad.append('%s/%s[%d] empty frame' % (n, st, fi))
# at most 2 palettes of 3 colors must cover every cell
allc = sorted(set().union(*cell_pals))
ok2 = False
for a in itertools.combinations(allc, min(3, len(allc))):
    rest = [c for c in cell_pals if not c <= set(a)]
    if not rest: ok2 = True; break
    for b in itertools.combinations(allc, min(3, len(allc))):
        if all(c <= set(b) for c in rest): ok2 = True; break
    if ok2: break
if not ok2: bad.append('cells need more than 2 sprite palettes: colors %s' % allc)
# seams: every frame of every upper piece vs every frame of every lower piece, in every order
def row(f, y): return [f.getpixel((x, y)) for x in range(16)]
uppers = ['top'] + V.ORDER_MID; lowers = V.ORDER_MID + ['bot']
pairs = 0
for u in uppers:
    for l in lowers:
        for su in STATES:
            for fu in frames.get((u, su), []):
                ru = row(fu, 15)
                for sl in STATES:
                    for fl in frames.get((l, sl), []):
                        pairs += 1
                        if ru != row(fl, 0): bad.append('seam %s/%s over %s/%s differs' % (u, su, l, sl)); break
# the seam rows carry both stems
r = row(frames[('m1', 'idle')][0], 0)
if sum(1 for p in r if p[3] and p[:3] != (0, 0, 0)) < 5: bad.append('seam row has too few stem px')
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
    print('GIF frames %d size %s' % (im.n_frames, im.size))
else: bad.append('preview GIF missing')
# the two palettes: every cell is a subset of K,D,G or of K,D,X; no cell mixes G and X
KDG = {(0, 0, 0), V.D[:3], V.G[:3]}; KDX = {(0, 0, 0), V.D[:3], V.S[:3]}
for c in cell_pals:
    if not (c <= KDG or c <= KDX): bad.append('cell palette %s is neither vine nor wire palette' % sorted(c))
# the wire accent stays out of the seam rows (not the top row of top, the bottom row of bot)
for (n, st), fs in frames.items():
    for fi, f in enumerate(fs):
        for y in ([15] if n == 'top' else [0] if n == 'bot' else [0, 15]):
            if any(f.getpixel((x, y))[:3] == V.S[:3] and f.getpixel((x, y))[3] for x in range(16)): bad.append('%s/%s[%d] accent in seam row %d' % (n, st, fi, y))
print('pieces %d, states %s, frames %d, colors %s, cell palettes %d, seam pairs checked %d' % (
    len(V.ALL), STATES, sum(len(v) for v in frames.values()), ['%02X%02X%02X' % c for c in allc], len(cell_pals), pairs))
for b in sorted(set(bad))[:40]: print('VIOLATION', b)
print('OK' if not bad else '%d violations' % len(set(bad)))
sys.exit(1 if bad else 0)
