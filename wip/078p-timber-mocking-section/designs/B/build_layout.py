"""Builds layout.txt for Design B (scratch generator; the layout.txt is the deliverable)."""
import os
H = 14
def room(w):
    return [[' '] * w for _ in range(H)]
def fill(g, x0, x1, y0, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            g[y][x] = c
def put(g, x, y, c):
    g[y][x] = c
def text(g):
    return '\n'.join(''.join(r) for r in g)

out = []
out.append('# Design B "Gator Hollow" -- the bayou fights back. 1 char = 1 tile (32 px). Screen = 16x14.')
out.append('# Chars: see render_schematic.py. Custom: Q = CannoHoney (+ its Scanner), S = snag/stump top (decor block).')
out.append('legend: Q=CannoHoney')
out.append('legend: S=Stump (solid block)')

# ---------------- room13a  Mist Shallows (48x14) ----------------
w = 48; g = room(w)
fill(g, 0, 1, 0, 13, 'X')                     # left wall
fill(g, 2, 13, 10, 13, 'X')                   # start bank
for y in range(10, 13): put(g, 2, y, 'L')     # ladder up from room12
put(g, 2, 13, '\\')
put(g, 4, 9, '5')                             # section start spawn (as today)
# cypress 1 with a sleeping byte, over the start of the mud
fill(g, 13, 13, 5, 9, 'T'); put(g, 13, 4, 'N'); put(g, 6, 0, 'r'); put(g, 17, 0, 'r')
# shallow mud pool A: mud rows 10-11, floor row 12, submerged stump step at x21
fill(g, 14, 21, 10, 11, 'm'); fill(g, 14, 21, 12, 13, 'X'); put(g, 21, 11, 'X')
# island
fill(g, 22, 25, 10, 13, 'X'); put(g, 23, 9, 'S')
fill(g, 24, 24, 4, 9, 'T'); put(g, 24, 3, 'N'); put(g, 20, 0, 'r'); put(g, 29, 0, 'r')
# lily pond: deep mud rows 10-12 over brambles row 13 ; pads at the surface
fill(g, 26, 41, 10, 12, 'm'); fill(g, 26, 41, 13, 13, '^')
for x0 in (28, 32, 36, 39):
    put(g, x0, 10, 'o'); put(g, x0 + 1, 10, 'o')
fill(g, 34, 34, 5, 9, 'T'); put(g, 34, 4, 'n'); put(g, 31, 0, 'r'); put(g, 38, 0, 'r')
put(g, 33, 3, 'K')                            # hard_mode_only Bat
# far bank + mid checkpoint
fill(g, 42, 47, 10, 13, 'X'); put(g, 44, 9, '6'); put(g, 45, 9, ' ')
fill(g, 47, 47, 0, 6, 'X'); fill(g, 47, 47, 7, 9, '\\')
out.append('\n=== room13a ===\n' + text(g))

# ---------------- room13b  The Flume (60x14) ----------------
w = 60; g = room(w)
fill(g, 0, 0, 0, 6, 'X'); fill(g, 0, 0, 7, 9, '\\')
fill(g, 0, 4, 10, 13, 'X')                    # dock
fill(g, 5, 23, 10, 13, 'W')                   # upper flume floor
put(g, 5, 9, 'W')                             # back lip of the flume
fill(g, 6, 23, 9, 9, 'm')                     # flume channel: a mud Water body (fall off = wade)
put(g, 6, 9, '='); put(g, 7, 9, '=')          # FlumeLog (Cart, 2x1), facing right
fill(g, 24, 53, 12, 13, 'W')                  # lower flume floor (2-tile drop at x24)
fill(g, 24, 53, 11, 11, 'm')
fill(g, 54, 59, 10, 13, 'X')                  # landing bank, the log stops against it
fill(g, 59, 59, 0, 6, 'X'); fill(g, 59, 59, 7, 9, '\\')
# snags with nests along the flume (hovers=1 on the flume nests)
fill(g, 13, 13, 4, 8, 'T'); put(g, 13, 3, 'N')
fill(g, 22, 22, 5, 8, 'T'); put(g, 22, 4, 'n')
fill(g, 31, 31, 4, 10, 'T'); put(g, 31, 3, 'N')
fill(g, 41, 41, 5, 10, 'T'); put(g, 41, 4, 'n')
fill(g, 49, 49, 4, 10, 'T'); put(g, 49, 3, 'n')
for x in (9, 18, 27, 36, 45, 54): put(g, x, 0, 'r')
# LumberJoe on a cypress shelf: his axes cross the flume and the byte flight lines
fill(g, 35, 38, 6, 6, '-'); put(g, 36, 5, 'J')
put(g, 44, 11, 'C')                           # CanonHopper in the lower channel: ram it with the log
put(g, 26, 6, 'K')                            # hard_mode_only Bat
out.append('\n=== room13b ===\n' + text(g))

# ---------------- room13c  Stilt Fort (32x14) ----------------
w = 32; g = room(w)
fill(g, 0, 0, 0, 6, 'X'); fill(g, 0, 0, 7, 9, '\\')
fill(g, 0, 4, 10, 13, 'X')
fill(g, 5, 18, 10, 11, 'm'); fill(g, 5, 18, 12, 13, 'X')     # waist-deep bog
fill(g, 19, 31, 12, 13, 'X')                                  # fort floor
put(g, 19, 11, 'S')                                           # stump step out of the bog
# stilt walkway (one-way) over the bog
fill(g, 7, 9, 7, 7, '-'); fill(g, 12, 15, 6, 6, '-')
fill(g, 8, 8, 8, 9, 'T'); fill(g, 13, 13, 7, 9, 'T')          # stilts (decor)
put(g, 14, 5, 'J')
fill(g, 10, 10, 3, 9, 'T'); put(g, 10, 2, 'N')
fill(g, 17, 17, 3, 9, 'T'); put(g, 17, 2, 'n')
for x in (6, 14, 21): put(g, x, 0, 'r')
# fort
fill(g, 20, 31, 0, 1, 'W'); fill(g, 21, 21, 2, 7, 'W'); fill(g, 21, 26, 8, 8, '-')
put(g, 25, 3, 'Q')
fill(g, 28, 29, 10, 11, 'W')                                  # crate cover vs CannoHoney
fill(g, 31, 31, 2, 8, 'W'); fill(g, 31, 31, 9, 11, '\\')
put(g, 24, 11, 'A')                                           # hard_mode_only AxeJoe
out.append('\n=== room13c ===\n' + text(g))

p = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'layout.txt')
open(p, 'w').write('\n'.join(out) + '\n')
print(open(p).read())
