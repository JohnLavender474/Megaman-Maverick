# helper: shear the closed head to get a first draft of the open-jaw head, printed as ASCII for hand editing
from lib import grid
from parts import HEAD
g = grid(HEAD)
sh = lambda c: 7 if c <= 2 else 6 if c <= 4 else 5 if c <= 6 else 4 if c <= 8 else 3 if c <= 15 else 2 if c == 16 else 1 if c == 17 else 0
H = 27; off = 8
out = [['.'] * 19 for _ in range(H)]
for r in range(0, 12):
    for c in range(19):
        ch = g[r][c]
        if ch == '.': continue
        if r >= 9 and c >= 13: continue
        out[r - sh(c) + off][c] = ch
# lower jaw rows 12..14 tilt down
dn = lambda c: 3 if c <= 3 else 2 if c <= 7 else 1 if c <= 11 else 0
for r in range(12, 15):
    for c in range(19):
        ch = g[r][c]
        if ch == '.': continue
        out[r + dn(c) + off][c] = ch
for r in range(9, 12):
    for c in range(13, 19):
        out[r + off][c] = g[r][c]
for i, row in enumerate(out): print('%3d ' % (i - off) + ''.join(row))
