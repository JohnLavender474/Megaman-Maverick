"""Round 6 effects: bite burst and surge, dive splash and gust, swim bulge, wake and streaks. 1 art px = 1 NES px = 2 game px.
Each effect is its own strip, drawn above the mud fill, silhouettes and outline (priority 23). All are drawn facing left.
Surface strips: the mud top is row H-5 of the frame (the frame bottom is 10 game px under the mud top, as MudSplash)."""
import math, os, sys, random
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'scripts'))
from lib import *
from mud import curve, tile
M, D_, L_, W_, S_ = _M = [tuple(bytes.fromhex(h)) + (255,) for h in ('AC7C00', '503000', 'F8D878', 'FCFCFC', 'BCBCBC')]
DEPTH = 5

def wave_line(k):
    """Row of the pale line for each column of a 16 px tile, in wave frame k."""
    t = tile('surface_foreground', k); return [next(y for y in range(16) if t.getpixel((x, y))[3]) for x in range(16)]
WAVE = [wave_line(k) for k in range(4)]

class Canvas:
    def __init__(s, w, h): s.im = frame(w, h); s.w, s.h = w, h
    def put(s, x, y, c):
        x, y = int(x), int(y)
        if 0 <= x < s.w and 0 <= y < s.h: s.im.putpixel((x, y), c)
    def get(s, x, y): return s.im.getpixel((x, y)) if 0 <= x < s.w and 0 <= y < s.h else (0, 0, 0, 0)

    def swell(s, k, hs, flip=False):
        """Lifts the wave line by h(x) px and redraws it in the wave style: pale line, dark line, mud down to the old dark line.
        Columns with no lift stay empty, so the strip joins the live wave without a seam."""
        top = s.h - DEPTH
        ys = []
        for x in range(s.w):
            h = int(round(sum(a * max(0, 1 - ((x - c) / w) ** 2) ** 1.5 for c, w, a in hs)))
            ys.append((top + WAVE[k][x % 16] - h, h))
        for _ in range(3):                                           # no one-px teeth on the crest
            ys = [(sorted(ys[i][0] for i in (x - 1, x, x + 1))[1] if 0 < x < s.w - 1 and h > 0 else y, h) for x, (y, h) in enumerate(ys)]
        ys = [(y, top + WAVE[k][x % 16] - y) for x, (y, h) in enumerate(ys)]
        for x, (y, h) in enumerate(ys):
            if h <= 0: continue
            for q in range(y, min(s.h, y + h + 2)): s.put(x, q, M)
            nb = [ys[i][0] for i in (x - 1, x + 1) if 0 <= i < s.w]; lo = max([y] + [n - 1 for n in nb])
            for q in range(y, min(lo, y + 3) + 1): s.put(x, q, L_)
            s.put(x, min(lo, y + 3) + 1, D_)

    def goo(s, k, shapes, base=True):
        """Mud lumps in the MudSplash style: flat mud, dark right and under edges, a pale glint top left on each ball.
        shapes: (x0, y0, r0, x1, y1, r1) tapered fingers with a ball at the far end, (x, y, r) drops; y = px above the mud top."""
        top = s.h - DEPTH; m = set(); glint = []
        for sh in shapes:
            if len(sh) == 3: segs = [(sh[0], sh[1], sh[2])]; tip = sh
            else:
                x0, y0, r0, x1, y1, r1 = sh; n = 40; tip = (x1, y1, r1)
                segs = [(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, r0 + (r1 * .72 - r0) * (i / n) ** .6) for i in range(n)] + [tip]
            for x in range(s.w):
                for y in range(s.h):
                    if any((x + .5 - a) ** 2 + (y + .5 - (top - b)) ** 2 <= r * r for a, b, r in segs): m.add((x, y))
            if tip[2] >= 1.3: glint.append((tip[0] - tip[2] * .5, top - tip[1] - tip[2] * .5, tip[2]))
        for x in {x for x, _ in m}:        # roots: cover the wave lines under the lump
            if k is None: break
            wy = top + WAVE[k][x % 16]; low = max(y for a, y in m if a == x)
            if low >= wy - 1:
                for y in range(low, min(s.h, wy + 2)): m.add((x, y))
                for y in range(wy + 2, s.h): m.discard((x, y))
        for x, y in m: s.put(x, y, M)
        for x, y in m:
            rooted = k is not None and y >= top + WAVE[k][x % 16]
            if not rooted and ((x + 1, y) not in m or ((x, y + 1) not in m)) and ((x - 1, y) in m or (x, y - 1) in m): s.put(x, y, D_)
        for x, y, r in glint:
            s.put(x, y, L_)
            if r >= 2.2: s.put(x + 1, y, L_); s.put(x, y + 1, L_)

    def line(s, pts, colors, thick=1, shade=None, gaps=()):
        """A stepped line along a curve; colors = list spread over the length; gaps = (from, to) fractions left open."""
        C = curve([(x, y, 0) for x, y in pts], 40); seen = []
        for i, (x, y, _) in enumerate(C):
            t = i / (len(C) - 1); p = (int(math.floor(x)), int(math.floor(y)))
            if any(a <= t < b for a, b in gaps) or (seen and seen[-1][0] == p): continue
            seen.append((p, colors[min(len(colors) - 1, int(t * len(colors)))], t))
        while True:                                                  # drop the corner px of each step
            z = next((i for i in range(1, len(seen) - 1) if abs(seen[i - 1][0][0] - seen[i + 1][0][0]) == 1 == abs(seen[i - 1][0][1] - seen[i + 1][0][1])), None)
            if z is None: break
            del seen[z]
        if shade:
            for (x, y), _, _ in seen: s.put(x + shade[0], y + shade[1], D_)
        for (x, y), c, t in seen:
            s.put(x, y, c)
            if thick > 1 and .2 < t < .8: s.put(x + 1, y, c)

# ---- bite ---------------------------------------------------------------------------------------------------------
def bite_burst(k):
    """32 x 32. The closed snout tip is at (24, 16). A flash, then a pressure front that runs 1.25 tiles ahead and breaks up."""
    c = Canvas(32, 32); X, Y = 24, 16
    def ray(deg, a, b, col=(W_,), **o):
        u, v = -math.cos(math.radians(deg)), math.sin(math.radians(deg))
        c.line([(X + u * a, Y + v * a * .9), (X + u * b, Y + v * b * .9)], list(col), **o)
    def front(r, ry, span, rows, gaps=()):
        """A crescent bowed forward; rows = colors from the outer edge inward. It thins to one px at the horns."""
        for j, y in ((j, y) for j in range(len(rows) - 1, -1, -1) for y in range(32)):
            v = (y + .5 - Y) / ry
            if abs(v) >= math.sin(math.radians(span)) or any(a <= v < b for a, b in gaps): continue
            edge = [int(math.floor(X - r * math.sqrt(1 - q * q))) for q in ((y + .5 - Y) / ry, min(.999, (abs(y + .5 - Y) + 1) / ry))]
            for x in range(edge[0], max(edge[0] + 1, edge[1])):      # keep steep rows joined
                if j == 0 or abs(v) < .75: c.put(x + j, y, rows[j])
                elif j == len(rows) - 1: c.put(x + 1, y, rows[j])
    if k == 0:
        for d in (-64, -32, 0, 32, 64): ray(d, 2, 9 if d % 64 else 11, (W_, W_, L_), shade=(0, 1))
        for x in range(X - 5, X): 
            for y in range(Y - 2, Y + 3):
                if abs(x - X + 2) + abs(y - Y) < 4: c.put(x, y, W_)
    elif k == 1:
        front(13, 11, 70, [L_, W_, W_, D_])
        for d in (-36, 0, 36): ray(d, 3, 8, (L_, W_))
        for q in (-1, 1): c.line([(X + 1, Y + 11 * q), (X + 6, Y + 14 * q)], [W_, L_])
    elif k == 2:
        front(19, 15, 72, [L_, W_, W_, D_], ((-.74, -.6), (.6, .74)))
        front(11, 8, 50, [L_, D_], ((-.2, .2),))
        for x, y in ((14, 7), (15, 24)): c.put(x, y, L_); c.put(x + 1, y, D_); c.put(x, y + 1, D_); c.put(x + 1, y + 1, D_)
    else:
        front(22, 16, 66, [L_, D_], ((-.82, -.62), (-.3, -.08), (.08, .3), (.62, .82)))
        for x, y in ((9, 9), (8, 22), (14, 4), (15, 27)): c.put(x, y, L_); c.put(x, y + 1, D_)
    return c.im

def bite_surge(k, w):
    """32 x 32 on the mud surface over the snout, tile-snapped. The shock lifts the surface and throws it forward."""
    c = Canvas(32, 32)
    if k == 0: c.swell(w, [(13, 11, 6)])
    elif k == 1:
        c.swell(w, [(14, 14, 5)]); c.goo(w, [(15, 1, 4.5, 6, 13, 2), (17, 1, 4, 15, 17, 2.3), (19, 1, 3, 24, 9, 1.6)])
    elif k == 2:
        c.swell(w, [(8, 7, 3), (21, 8, 3)]); c.goo(w, [(14, 0, 3.4, 12, 8, 1.4), (3, 12, 1.8), (11.5, 18, 2.2), (27, 9, 1.4)])
    elif k == 3:
        c.swell(w, [(5, 5, 2), (26, 5, 2)]); c.goo(w, [(2, 5, 1.3), (10, 11, 1.6), (29, 5, 1.1)])
    return c.im

# ---- dive ---------------------------------------------------------------------------------------------------------
def dive_splash(k, w):
    """64 x 32 on the mud surface, body center at x 32, tile-snapped. The nose punches in on the left, the tail slaps down on the right."""
    c = Canvas(64, 32)
    if k == 0: c.swell(w, [(14, 12, 5)]); c.goo(w, [(11, 1, 3, 5, 7, 1.6), (20, 1, 3, 24, 7, 1.5)])
    elif k == 1:
        c.swell(w, [(15, 15, 4)]); c.goo(w, [(13, 1, 4.4, 3, 12, 2), (16, 1, 4, 13, 18, 2.3), (19, 1, 3.6, 27, 12, 1.8)])
    elif k == 2:
        c.swell(w, [(9, 9, 3), (24, 8, 2), (47, 12, 5)])
        c.goo(w, [(14, 0, 3.4, 13, 10, 1.4), (2, 11, 1.8), (12.5, 20, 2.2), (28, 12, 1.6), (45, 1, 3, 40, 8, 1.6), (50, 1, 3, 56, 8, 1.7)])
    elif k == 3:
        c.swell(w, [(6, 6, 2), (27, 7, 2), (48, 15, 4)])
        c.goo(w, [(2, 4, 1.3), (12, 15, 1.8), (29, 5, 1.3), (45, 1, 3.8, 37, 13, 1.8), (48, 1, 4.2, 49, 20, 2.4), (51, 1, 4, 60, 13, 2)])
    elif k == 4:
        c.swell(w, [(38, 8, 2), (57, 7, 3)]); c.goo(w, [(12, 6, 1.4), (48, 0, 3.4, 49, 9, 1.4), (35, 10, 1.6), (49.5, 19, 2.1), (61.5, 11, 1.6)])
    else:
        c.swell(w, [(34, 6, 1), (59, 5, 2)]); c.goo(w, [(34, 4, 1.1), (49.5, 10, 1.6), (62, 4, 1.1)])
    return c.im

def dive_gust(k):
    """80 x 32, body center at x 40, bottom row = the row above the mud top. Air dragged down by the tail, then pushed out along the surface."""
    c = Canvas(80, 32); a = [S_, W_, W_, W_]; z = [W_, W_, S_]
    if k == 0:     # the tail goes up: lines follow it
        c.line([(43, 20), (51, 12), (60, 8)], a); c.line([(51, 23), (60, 16), (68, 14)], a); c.line([(34, 17), (39, 11), (45, 7)], a)
    elif k == 1:   # it whips over: a big crescent
        c.line([(34, 12), (46, 5), (60, 7), (69, 16), (71, 25)], a, 2); c.line([(45, 12), (55, 11), (62, 17), (64, 24)], a, gaps=((.45, .55),))
    elif k == 2:   # the slap: air is pushed out to both sides and curls up
        c.line([(60, 25), (69, 24), (75, 20), (74, 15), (70, 16)], z); c.line([(63, 29), (71, 29), (78, 27)], z)
        c.line([(20, 25), (11, 24), (5, 20), (6, 15), (10, 16)], z); c.line([(17, 29), (9, 29), (2, 27)], z)
    else:          # it thins out along the surface
        for m in (0, 1):
            f = lambda *p: [(79 - x if m else x, y) for x, y in p]
            c.line(f((12, 25), (6, 23), (1, 19)), [S_, W_, S_]); c.line(f((9, 29), (2, 28)), [S_]); c.line(f((8, 17), (4, 13)), [S_])
    return c.im

# ---- swim ---------------------------------------------------------------------------------------------------------
def swim_bulge(k):
    """40 x 16, loop. The hump he pushes along: it moves with him, so it cannot know the wave. Its ends sit on the middle wave row
    and its root covers both wave lines."""
    c = Canvas(40, 16); top = 16 - DEPTH; p = 2 * math.pi * k / 4; ys = []
    for x in range(40):
        u = x + .5
        h = 7 * math.exp(-((u - 14) / (5 if u < 14 else 9)) ** 2) + max(0, min(1, (u - 18) / 8)) * max(0, min(1, (39 - u) / 8)) * (1.3 + 1.3 * math.sin(u * 2 * math.pi / 13 - p))
        ys.append(int(round(top + max(0, 3 - u, u - 37) - h)))
    for _ in range(2): ys = [sorted(ys[max(0, x - 1):x + 2])[1] for x in range(40)]
    for x in range(40):
        y = ys[x]; lo = max([y] + [ys[i] - 1 for i in (x - 1, x + 1) if 0 <= i < 40])
        for q in range(y, top + 5): c.put(x, q, M)
        for q in range(y, lo + 1): c.put(x, q, L_)
        c.put(x, lo + 1, D_)
    d = [((4, 5, 1.2), ), ((3, 8, 1.5),), ((1.5, 7, 1.3), (6, 8, 1.1)), ((5, 10, 1.4),)][k]
    c.goo(None, list(d)); return c.im

def wake(k, w):
    """32 x 16 on the mud surface, tile-snapped, left behind him. Two ripples run apart and sink back into the wave. No facing."""
    c = Canvas(32, 16)
    if k == 0: c.swell(w, [(16, 9, 5)]); c.goo(w, [(12, 8, 1.2), (21, 9, 1.4)])
    elif k == 1: c.swell(w, [(10, 7, 4), (22, 7, 4)])
    elif k == 2: c.swell(w, [(7, 6, 3), (25, 6, 3)])
    else: c.swell(w, [(5, 5, 1.6), (27, 5, 1.6)])
    return c.im

def swim_streaks(k):
    """40 x 24, loop, in the mud behind the tail (left edge = the tail tip). Each streak moves back 5 px a frame, so at 3 tiles/s it
    stays put in the world while he leaves it; after 20 px it has become the thinner second generation."""
    c = Canvas(40, 24)
    for x0, y, n, ph in ((1, 11, 13, 0), (3, 5, 9, 2), (2, 17, 10, 1), (6, 21, 6, 3), (8, 2, 5, 3)):
        for g in (0, 1):
            j = (k + ph) % 4; x = x0 + 5 * j + 20 * g; age = (j + 4 * g) / 8; m = int(round(n * (1 - age * .75)))
            if x > 38: continue
            off = int(round(math.sin(x / 6.) * 1.2)) if y == 11 else 0
            for i in range(m):
                yy = y + off
                c.put(x + i, yy, L_ if (i < m - 2 and age < .7) or i % 2 == 0 else D_); c.put(x + i + 1, yy + 1, D_)
    for x0, y, ph in ((4, 10, 1), (2, 16, 3)):
        for g in (0, 1):
            j = (k + ph) % 4; x = x0 + 5 * j + 20 * g; yy = y - j - 3 * g
            if x > 36: continue
            if g == 0:
                for a, b in ((1, 0), (2, 0), (0, 1), (0, 2), (3, 1), (3, 2), (1, 3), (2, 3)): c.put(x + a, yy + b, L_)
            else: c.put(x, yy + 2, L_)
    return c.im

# name: (function, size, frames, seconds per frame, loop, rows of the strip)
#   'free'  = one column of frames, flips with the gator    'wave'  = columns are frames, 4 rows are the wave frames, no facing
#   'wave2' = as wave, rows 1-4 face left and rows 5-8 face right (a mirrored wave does not fit the surface)
FX = {'bite_burst': (bite_burst, (32, 32), 4, [.05, .05, .1, .1], False, 'free'),
      'bite_surge': (bite_surge, (32, 32), 4, [.075] * 4, False, 'wave2'),
      'dive_splash': (dive_splash, (64, 32), 6, [.1] * 6, False, 'wave2'),
      'dive_gust': (dive_gust, (80, 32), 4, [.1] * 4, False, 'free'),
      'swim_bulge': (swim_bulge, (40, 16), 4, [.1] * 4, True, 'free'),
      'swim_wake': (wake, (32, 16), 4, [.15] * 4, False, 'wave'),
      'swim_streaks': (swim_streaks, (40, 24), 4, [.1] * 4, True, 'free')}

def mirrored(fn, w, *a):
    """The right-facing drawing: same shapes mirrored, but the light stays top left and the wave is not mirrored."""
    g = globals(); old = g['Canvas']
    class R(old):
        def swell(s, k, hs): old.swell(s, k, [(w - c, ww, h) for c, ww, h in hs])
        def goo(s, k, sh): old.goo(s, k, [(w - q[0],) + q[1:] if len(q) == 3 else (w - q[0], q[1], q[2], w - q[3], q[4], q[5]) for q in sh])
    g['Canvas'] = R
    try: return fn(*a)
    finally: g['Canvas'] = old

_cache = {}
def get(name, i, wave=0, right=False):
    """One frame, ready to draw."""
    fn, (w, h), n, _, _, kind = FX[name]; key = (name, i, wave if kind != 'free' else 0, right)
    if key not in _cache:
        if kind == 'free': im = fn(i).transpose(Image.FLIP_LEFT_RIGHT) if right else fn(i)
        elif kind == 'wave2' and right: im = mirrored(fn, w, i, wave)
        else: im = fn(i, wave)
        _cache[key] = im
    return _cache[key]

def strip(name):
    _, (w, h), n, _, _, kind = FX[name]
    if kind == 'free':
        s = frame(w, h * n)
        for i in range(n): s.paste(get(name, i), (0, i * h))
        return s
    rows = 8 if kind == 'wave2' else 4; s = frame(w * n, h * rows)
    for r in range(rows):
        for i in range(n): s.paste(get(name, i, r % 4, r > 3), (i * w, r * h))
    return s
