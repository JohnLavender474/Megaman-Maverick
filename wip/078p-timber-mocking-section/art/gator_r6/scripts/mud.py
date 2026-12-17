"""Round 6: the mud states submerge, dive, swim, bite and the new leap. Body and tail are rasterized along a spine curve (pixels
stay square, light stays top-left), the head and the limbs are ASCII parts. The frame bottom (row 31) is the body
bottom, the body is rows 16..31, as in every other frame; the CODE moves the body down in submerge and dive."""
import math
from lib import *
from parts import *
from mud_parts import *
import build as b
from build import recolor, shear, EYES, over

def curve(pts, n=24):
    """Catmull-Rom through (x, y, half thickness) points."""
    P = [pts[0]] + list(pts) + [pts[-1]]; out = []
    for i in range(1, len(P) - 2):
        for j in range(n):
            t = j / n
            out.append(tuple(.5 * (2 * P[i][a] + (P[i + 1][a] - P[i - 1][a]) * t + (2 * P[i - 1][a] - 5 * P[i][a] + 4 * P[i + 1][a] - P[i + 2][a]) * t * t
                                   + (3 * P[i][a] - P[i - 1][a] - 3 * P[i + 1][a] + P[i + 2][a]) * t ** 3) for a in range(3)))
    out.append(tuple(pts[-1])); return out

def body(f, pts, seams=(), fins=(), steel=99, cap=None):
    """Shells and tail along a spine (head end first). seams, fins, cap, steel: arc lengths. fins = (s, height, width)."""
    C = curve(pts); S = [0]
    for p, q in zip(C, C[1:]): S.append(S[-1] + math.hypot(q[0] - p[0], q[1] - p[1]))
    N = []
    for i in range(len(C)):
        p, q = C[max(0, i - 1)], C[min(len(C) - 1, i + 1)]; L = math.hypot(q[0] - p[0], q[1] - p[1]) or 1
        tx, ty = (q[0] - p[0]) / L, (q[1] - p[1]) / L; N.append((tx, ty, ty, -tx))      # normal = toward the back (up)
    m = {}
    for y in range(FH):
        for x in range(FW):
            X, Y = x + .5, y + .5
            i = min(range(len(C)), key=lambda i: (C[i][0] - X) ** 2 + (C[i][1] - Y) ** 2)
            tx, ty, nx, ny = N[i]; dx, dy = X - C[i][0], Y - C[i][1]
            d = dx * nx + dy * ny; t = dx * tx + dy * ty; h = C[i][2]; s = S[i] + t
            if abs(t) > 1.2 and i in (0, len(C) - 1): continue
            if abs(d) <= h:
                if any(abs(s - q) < .55 for q in seams): c = 'K'
                elif s > steel: c = 'W' if d > 0 else 'N'
                elif d > h * .35: c = 'L'
                elif d < -h * .45: c = 'D'
                else: c = 'G'
                m[x, y] = c
            elif d > 0:
                for q, fh, fw in fins:       # hooked teeth: the front edge slants back, the back edge is upright
                    e = d - h
                    if e <= fh and q - fw + fw * e / fh <= s <= q + .5: m[x, y] = 'W' if s < q - .4 else 'S'
                if cap is not None and d - h <= 2.2 and abs(s - cap) < 2.6: m[x, y] = 'W' if s < cap else 'S'
    px = f.load()
    for (x, y), c in m.items(): px[x, y] = COL[c]
    for (x, y) in m:
        for q in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if q not in m and 0 <= q[0] < FW and 0 <= q[1] < FH: px[q] = COL['K']
    return f

def eye(f, e, x, y):
    g = grid(e); stamp(f, e, x, y); EYES.append((x, y, x + len(g[0]), y + len(g), 'red' if e in b.RED_EYES else 'plain'))

def swim_head(f, x, y, tilt=0., gap=.1, e=EYE_ANGRY):
    """Jaws a hair apart: the slit is transparent at the snout, so the mouth line shows in the silhouette."""
    pv = x + 17
    jw = frame(); stamp(jw, JAW_S, x, y + 9); f.alpha_composite(shear(jw, tilt - gap, pv))
    sk = frame(); stamp(sk, SKULL_S, x, y); f.alpha_composite(shear(sk, tilt, pv))
    eye(f, e, x + 11, y + int(round(-3 * tilt)))

def open_head(f, x, y, up, down, e=EYE_ANGRY, tongue=True):
    """Jaws wide. Red lining only in the back half and as a tongue on the jaw; the front of the mouth is see-through."""
    pv = x + 17
    sk = frame(); stamp(sk, SKULL_O, x, y); sk = shear(sk, up, pv, repair=False)
    jw = frame(); stamp(jw, JAW_OPEN, x, y + 8); jw = shear(jw, -down, pv, repair=False)
    gum = frame(); stamp(gum, '\n'.join(grid(SKULL_O)[:10]), x, y); gum = shear(gum, up, pv)
    lip = frame(); stamp(lip, '\n'.join(grid(JAW_OPEN)[2:]), x, y + 10); lip = shear(lip, -down, pv)
    pg, pl, pf = gum.load(), lip.load(), f.load()
    for X in range(max(0, x + 6), min(FW, x + 18)):
        top = max((q for q in range(FH) if pg[X, q][3]), default=None); bot = min((q for q in range(FH) if pl[X, q][3]), default=None)
        if top is None or bot is None: continue
        for q in range(top + 1, bot):
            c = X - x
            if c >= 14: pf[X, q] = COL['K']
            elif c >= 11 or (tongue and q >= bot - 2): pf[X, q] = COL['R']
    for im in (jw, lip, sk, gum): f.alpha_composite(im)
    eye(f, e, x + 11, y + int(round(-3 * up)))

def limb(f, part, x, y, far=False):
    t = frame(); stamp(t, part, x, y); f.alpha_composite(recolor(t) if far else t)

# shoulder / hip box inside each drawing: the offset of its top-left
ANC = {SF_FWD: (6, 0), SF_DOWN: (0, 0), SF_BACK: (0, 0), SF_TRAIL: (0, 0), SF_TUCK: (2, 0),
       SH_FWD: (6, 0), SH_DOWN: (2, 0), SH_BACK: (1, 0), SH_TRAIL: (1, 0), SH_TUCK: (4, 0)}
def at(f, part, x, y, far=False): limb(f, part, x - ANC[part][0], y - ANC[part][1], far)

FS = [SF_FWD, SF_DOWN, SF_BACK, SF_TRAIL, SF_TRAIL, SF_TUCK]
HS = [SH_DOWN, SH_BACK, SH_TRAIL, SH_TRAIL, SH_TUCK, SH_FWD]
SEAMS = (8, 15.5, 21); FINS = ((5, 3, 2.6), (10, 3, 2.6), (15, 3, 2.6), (20, 2.6, 2.4), (24.5, 2.2, 2.2))

def swim(k):
    """6 frames. Power stroke on 3, glide on 2, recover on 1. The hind stroke leads the front one by a beat (kick, then glide): strokes
    half a cycle apart bunch the limbs into one blob under the belly in the silhouette. The far limb of a pair is 2 px
    ahead of the near one, so the claws line up and the silhouette shows two legs, not four.
    The wave runs to the tail tip and grows."""
    f = frame(); p = 2 * math.pi * k / 6
    w = lambda c, a: a * math.sin(p - c)
    sp = [(17, 20, 3.4), (22, 20 + w(0, .3), 4.4), (29, 20 + w(.6, .6), 3.9), (34, 20 + w(1.2, 1.3), 2.8),
          (40, 19.5 + w(2.1, 2.8), 1.7), (46.8, 19 + w(3.1, 4.6), .6)]
    at(f, FS[k % 6], 17, 20, far=True); at(f, HS[k % 6], 27, 19, far=True)
    body(f, sp, SEAMS, FINS, steel=26)
    swim_head(f, 0, 14 + int(round(w(-.6, .6))), gap=.18)
    at(f, HS[k % 6], 29, 20); at(f, FS[k % 6], 19, 21)
    return f

def stack(f, x, y, h):
    """The snore stack slides down into the shell: h rows of it still stand above y."""
    g = grid(TORSO)[:7]; stamp(f, '\n'.join(r[6:12] for r in g[:h]), x, y - h)

def dive(k):
    """Lurk -> swim, 0.4 s. The eyes go angry and the stack starts down; the nose tips down and the tail comes up; the limbs kick;
    the body levels out into swim 1. The frame itself does not sink: the code lowers the body."""
    f = frame()
    if k == 0:      # the lurk pose, lens red, the stack half way in, the limbs open
        at(f, SF_TUCK, 20, 23, far=True); at(f, SH_TRAIL, 27, 23, far=True)
        body(f, [(17, 23, 3.8), (23, 23, 5), (30, 23, 4.5), (35, 23.5, 3.2), (41, 24.5, 2), (46.8, 25, .7)], SEAMS, FINS[:1] + FINS[3:], steel=26)
        stack(f, 26, 19, 6)
        swim_head(f, 0, 16, gap=0.06); at(f, SH_TRAIL, 29, 24); at(f, SF_TUCK, 21, 24)
    elif k == 1:    # nose down, tail up
        at(f, SF_DOWN, 19, 21, far=True); at(f, SH_TRAIL, 27, 17, far=True)
        body(f, [(17, 21.5, 3.8), (22, 19.5, 4.6), (29, 17, 4.1), (34, 14.5, 3), (40, 11, 1.8), (45.5, 6.5, .6)], SEAMS, FINS, steel=26)
        swim_head(f, 0, 16, tilt=-.14, gap=.06); at(f, SH_TRAIL, 29, 18); at(f, SF_DOWN, 20, 22)
    elif k == 2:    # steepest: the tail whips over, the hind limbs kick back
        at(f, SF_BACK, 18, 21, far=True); at(f, SH_BACK, 27, 15, far=True)
        body(f, [(17, 21, 3.6), (22, 18.5, 4.5), (28.5, 15, 4), (34, 12, 2.9), (40, 10.5, 1.8), (46.5, 12, .6)], SEAMS, FINS, steel=26)
        swim_head(f, 0, 17, tilt=-.25, gap=.08); at(f, SH_BACK, 29, 16); at(f, SF_BACK, 20, 22)
    else:           # levels out, limbs trail
        at(f, SF_TRAIL, 17, 21, far=True); at(f, SH_TRAIL, 27, 18, far=True)
        body(f, [(17, 20.5, 3.5), (22, 19.5, 4.4), (29, 18, 3.9), (34, 18, 2.8), (40, 19.5, 1.7), (46.8, 22.5, .6)], SEAMS, FINS, steel=26)
        swim_head(f, 0, 15, tilt=-.1, gap=.12); at(f, SH_TRAIL, 29, 19); at(f, SF_TRAIL, 19, 22)
    return f

def submerge(k):
    """Lurk -> leap, 0.5 s: the body winds up like a spring. 1: the lens turns red, the stack is half way in, the limbs open. 2: the stack is
    in, the nose tips up, the back arches, the hind limbs are under the hips and the tail hooks down to kick. The frame does not sink: the
    code lowers the body by 0.625 tiles. The bubbles lie over the mud top for as long as their frame shows (they would turn black under it)."""
    f = frame()
    if k == 0:
        at(f, SF_TUCK, 20, 23, far=True); at(f, SH_DOWN, 28, 20, far=True)
        body(f, [(17, 22.5, 3.8), (23, 22, 5), (30, 22, 4.5), (35, 23, 3.2), (41, 25, 2), (46.8, 27.5, .7)], SEAMS, FINS[:1] + FINS[3:], steel=26)
        stack(f, 26, 18, 5)
        swim_head(f, 0, 16, gap=0.06); at(f, SH_DOWN, 30, 20); at(f, SF_TUCK, 21, 24)
        stamp(f, BUB_S, 1, 14); stamp(f, BUB_S, 32, 8)
    else:
        at(f, SF_DOWN, 18, 21, far=True); at(f, SH_FWD, 28, 19, far=True)
        body(f, [(17, 21, 3.8), (22, 20.7, 4.8), (28.5, 21, 4.5), (34, 23, 3.2), (39, 26.3, 2), (45.5, 29.3, .7)], SEAMS, FINS, steel=26)
        swim_head(f, 0, 15, tilt=.12, gap=.08); at(f, SH_FWD, 31, 20); at(f, SF_DOWN, 20, 22)
        stamp(f, BUB_L, 2, 10); stamp(f, BUB_S, 9, 7); stamp(f, BUB_L, 26, 6); stamp(f, BUB_S, 33, 9)
    return f

def bite(k):
    """0.2 s lunge (jaws wide, limbs swept back, tail whipping) + 0.4 s recover (slam shut, then coast open into swim)."""
    f = frame()
    if k == 0:      # rears: nose up, the tail cocked down
        at(f, SF_DOWN, 19, 20, far=True); at(f, SH_DOWN, 28, 20, far=True)
        body(f, [(17, 17.5, 3.6), (22, 19, 4.5), (29, 21, 4), (34, 22.5, 2.9), (40, 24.5, 1.8), (46.5, 23, .6)], SEAMS, FINS, steel=26)
        open_head(f, 0, 11, .3, .3); at(f, SH_DOWN, 30, 21); at(f, SF_DOWN, 20, 20)
    elif k == 1:    # full stretch: widest jaws, everything else streams back
        at(f, SF_TRAIL, 18, 20, far=True); at(f, SH_TRAIL, 27, 20, far=True)
        body(f, [(17, 17.5, 3.5), (22, 19, 4.3), (29, 20.5, 3.8), (34, 20, 2.7), (40, 17.5, 1.7), (46.8, 13.5, .6)], SEAMS, FINS, steel=26)
        open_head(f, 0, 12, .36, .4); at(f, SH_TRAIL, 29, 21); at(f, SF_TRAIL, 20, 21)
    elif k == 2:    # slam: shut, nose still up, limbs brake forward
        at(f, SF_FWD, 18, 20, far=True); at(f, SH_DOWN, 28, 19, far=True)
        body(f, [(17, 18, 3.6), (22, 18.5, 4.6), (29, 19.5, 4), (34, 20, 2.9), (40, 18, 1.8), (46.5, 14.5, .6)], SEAMS, FINS, steel=26)
        swim_head(f, 0, 12, tilt=.08, gap=0); at(f, SH_DOWN, 30, 20); at(f, SF_FWD, 20, 21)
    else:           # coast back to the swim pose
        at(f, SF_DOWN, 17, 20, far=True); at(f, SH_DOWN, 27, 19, far=True)
        body(f, [(17, 19.5, 3.4), (22, 19.5, 4.4), (29, 20, 3.9), (34, 20.5, 2.8), (40, 21.5, 1.7), (46.8, 20, .6)], SEAMS, FINS, steel=26)
        swim_head(f, 0, 14, tilt=.03, gap=.06); at(f, SH_DOWN, 29, 20); at(f, SF_DOWN, 19, 21)
    return f

def leap(k):
    """A breach. 1: straight up out of the mud, jaws wide, limbs hanging clear of the belly, tail last out of the mud. 2: the jaws slam at the top, body arched.
    3: nose down, back into the mud. The code picks the frame by vy."""
    f = frame()
    if k == 0:
        at(f, SF_DOWN, 15, 16, far=True); at(f, SH_DOWN, 24, 19, far=True)
        body(f, [(15, 11.5, 4.2), (20, 14.5, 5.6), (27, 19.5, 5), (32.5, 24, 3.4), (37.5, 27.5, 2.1), (45, 29.8, .7)], SEAMS, FINS, steel=26)
        open_head(f, 0, 9, .62, .12); at(f, SH_DOWN, 27, 20); at(f, SF_DOWN, 18, 17)
    elif k == 1:
        at(f, SF_TUCK, 19, 16, far=True); at(f, SH_DOWN, 26, 17, far=True)
        body(f, [(17, 12.5, 3.8), (22, 12.5, 4.8), (29, 15, 4.3), (34, 18.5, 3.1), (39, 23.5, 2), (44, 29, .7)], SEAMS, FINS, steel=26)
        swim_head(f, 0, 7, tilt=.12, gap=0); at(f, SH_DOWN, 29, 18); at(f, SF_TUCK, 21, 17)
    else:
        at(f, SF_TRAIL, 19, 18, far=True); at(f, SH_TRAIL, 27, 13, far=True)
        body(f, [(17, 20, 3.8), (22, 17.5, 4.8), (28.5, 14, 4.3), (34, 11, 3.1), (40, 8, 2), (46, 3.5, .7)], SEAMS, FINS, steel=26)
        swim_head(f, 0, 16, tilt=-.25, gap=0); at(f, SH_TRAIL, 29, 14); at(f, SF_TRAIL, 20, 19)
    s = FH - f.getbbox()[3]                                        # bottom-aligned as in round 5
    EYES[:] = [(a, b_ + s, c, d + s, t) for a, b_, c, d, t in EYES]
    return b.shift(f, 0, s)

def mud_frames():
    return {'submerge': [lambda k=k: submerge(k) for k in range(2)], 'dive': [lambda k=k: dive(k) for k in range(4)], 'swim': [lambda k=k: swim(k) for k in range(6)],
            'bite': [lambda k=k: bite(k) for k in range(4)], 'leap': [lambda k=k: leap(k) for k in range(3)]}

GLOW = ('submerge', 'dive', 'swim', 'bite', 'leap')       # the strips with a <key>_glow overlay
LENS = [(i, j) for j, r in enumerate(grid(EYE_ANGRY)) for i, c in enumerate(r) if c in 'RW']
def glow(f, eyes):
    """The overlay of one gator frame: only the red and white lens pixels, at the same place in a frame of the same size."""
    o = frame()
    for x0, y0, _, _, kind in eyes:
        for i, j in LENS: o.putpixel((x0 + i, y0 + j), f.getpixel((x0 + i, y0 + j)))
    return o

SKY = (0x00, 0x40, 0x58, 255)
_tiles = {}
def tile(n, k=None):
    if (n, k) not in _tiles: _tiles[n, k] = ref('Environs1/Mud/' + n + '.png', 16, 16, *((k % 2 * 16, k // 2 * 16) if k is not None else (0, 0)))
    return _tiles[n, k]

def scene(big, top, wave=0, glow=()):
    """What Mud.kt draws: sprites; the opaque fill over them; each sprite again in flat black from 6 game px (3 art px) under the
    mud top; the wave outline. big = the sprites on a canvas, top = the mud top row. glow = [(overlay, x, y)]: the eye overlays, drawn over
    the silhouettes and cut at the same line as them."""
    W, H = big.size; k = wave % 4; o = Image.new('RGBA', (W, H), SKY)
    def put(t, x, y):
        if -16 < y < H: o.alpha_composite(t.crop((0, max(0, -y), 16, 16)), (x, max(0, y)))
    for x in range(0, W, 16): put(tile('surface_background', k), x, top)
    o.alpha_composite(big)
    for x in range(0, W, 16):
        y = top
        while y < H: put(tile('surface_foreground', k) if y == top else tile('under'), x, y); y += 16
    a, q = big.load(), o.load()
    for y in range(max(0, top + 3), H):
        for x in range(W):
            if a[x, y][3]: q[x, y] = COL['K']
    if glow:
        g = placed(glow, W, H); cut = max(0, top + 3)
        if cut < H: o.alpha_composite(g.crop((0, cut, W, H)), (0, cut))
    for x in range(0, W, 16): put(tile('surface_waves_outline', k), x, top)
    return o

def placed(items, W, H):
    big = Image.new('RGBA', (W, H))
    for im, x, y in items:
        t = Image.new('RGBA', (W, H)); t.paste(im, (x, y)); big.alpha_composite(t)
    return big

if __name__ == '__main__':
    import sys
    A = mud_frames(); keys = sys.argv[2].split(','); S = int(sys.argv[3])
    fr = [(k, i, fn()) for k in keys for i, fn in enumerate(A[k])]; c = 3; rows = (len(fr) + c - 1) // c
    sh = Image.new('RGBA', (c * 64 * S, rows * 72 * S), (80, 48, 0, 255))
    for n, (k, i, im) in enumerate(fr):
        X, Y = n % c * 64 * S, n // c * 72 * S; surf = {'dive': 22 - 14 * i // 3}.get(k, 6)
        sh.alpha_composite(up(im, S), (X + 8 * S, Y)); sh.alpha_composite(up(scene(placed([(im, 8, 4)], 64, 38), surf + 4 if k != 'leap' else -16), S), (X, Y + 33 * S))
    sh.save(sys.argv[1])
