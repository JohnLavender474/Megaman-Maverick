"""Bayou wire vine (round 2): builds every segment frame from stem paths + leaf stamps.

Approximations / method (recorded here on purpose):
- Each 16x16 segment is two stems (A = lit front stem, 3 px; B = dark stem, 2 px) that follow hand-set key points,
  leaves that are hand-drawn stamps in 5 poses, hand-set tendril pixels and hand-drawn overlays (knot, tail).
- Animation frames are NOT redrawn by hand: a state changes (1) the leaf pose, (2) the stem "amp" (1 = rest braid,
  <1 = pulled taut toward the seam columns), (3) a per-row shear (rows shift by whole px, 0 at the seam rows) and
  (4) the tendril pose. Rows 0 and 15 never move, so every frame of every piece joins every other frame.
- Round 2: stem B is an insulated cable (flat dark rubber, no lit px). Its wire details (sleeve bands, bare copper,
  tie tails, plug, insulator, frayed end) use the one accent color X of palette 2 (K, D, X). An 8x8 cell holds
  either G or X: fix_palette() keeps the more common of the two and turns the other into D, so a leaf that swings
  into a wire cell goes dark for that frame instead of breaking the NES limit.
- The spark (bot only) is hand-set px drawn over idle frame 0 of `bot` (SPARK below).
"""
import math, os
from PIL import Image

OUT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
T = (0, 0, 0, 0)
K = (0, 0, 0, 255)
D = (0x00, 0x58, 0x00, 255)   # NES 005800 dark green
G = (0x00, 0xA8, 0x00, 255)   # NES 00A800 mid green
XHEX = os.environ.get('VINE_X', 'F87858')
S = tuple(int(XHEX[i:i + 2], 16) for i in (0, 2, 4)) + (255,)   # NES F87858 copper / sleeve salmon (palette 2: K, D, X)
COL = {'G': G, 'D': D, 'K': K, 'X': S, '.': None}
W = H = 16
DARK = os.environ.get('VINE_DARK', '1') == '1'   # darker A stem (pass 7 choice)
AX, BX = 6, 9                 # seam columns: A center, B left px

# ---------------------------------------------------------------- leaves
# stamps for a leaf on the LEFT of a stem (tip points left); (rows, anchor x, anchor y); mirrored for the right
LEAF = {
    'S': {'fold':  (['.GD', 'GDD', 'GD.', 'D..'], 2, 0),
          'droop': (['..GD', 'GGDD', 'GD..'], 3, 0),
          'flat':  (['.GG.', 'GGDD', '.DD.'], 3, 1),
          'up':    (['G...', 'GGG.', '.DDD'], 3, 2),
          'vert':  (['.G.', 'GD.', 'GDD', '.DD'], 2, 3)},
    'M': {'fold':  (['.GGD', 'GGDD', 'GGD.', 'GGD.', '.D..'], 3, 0),
          'droop': (['...GGD', '.GGGDD', 'GGGDD.', 'GDD...'], 5, 0),
          'flat':  (['..GGG.', '.GGGGD', 'GGDDDD', '.DDD..'], 5, 2),
          'up':    (['GG....', 'GGGG..', '.GGDD.', '..DDDD'], 5, 3),
          'vert':  (['.G..', 'GGD.', 'GGD.', 'GGDD', '.GDD'], 3, 4)},
}
# P = the plug leaf: a leaf-shaped connector, dark body with two copper prongs (tip left)
LEAF['P'] = {'fold':  (['DDD', 'DDD', 'X.X', 'X.X'], 2, 0),
             'droop': (['XXDD', '..DD', 'XXDD'], 3, 0),
             'flat':  (['XXDD', '..DD', 'XXDD'], 3, 1),
             'up':    (['XXDD', '..DD', 'XXDD'], 3, 2),
             'vert':  (['X.X', 'X.X', 'DDD', 'DDD'], 2, 3)}
ORDER = ['fold', 'droop', 'flat', 'up', 'vert']
def shift(pose, n): return ORDER[max(0, min(4, ORDER.index(pose) + n))]

# ---------------------------------------------------------------- pieces
def P(**kw): return kw
PIECES = {}
ORDER_MID = ['m1', 'm2', 'm3', 'm4', 'm5']
import pieces  # noqa: E402  (fills PIECES)

# ---------------------------------------------------------------- states
# each frame: amp, shear k, leaf rule, tendril pose index, duration
def idle_leaf(f):
    def rule(leaf):
        up = leaf['y'] < 8
        tip = (f == 1 and up) or (f == 2 and not up)
        return shift(leaf['pose'], 1) if tip else leaf['pose']
    return rule
def side_rule(lpose, rpose):
    """pose by side; an int means 'shift the base pose by n'."""
    def rule(leaf):
        p = lpose if leaf['side'] == 'L' else rpose
        return shift(leaf['pose'], p) if isinstance(p, int) else p
    return rule
STATES = {
    'idle': [dict(amp=1, k=0, leaf=idle_leaf(0), t=0, tail=0, dur=1.5),
             dict(amp=1, k=0, leaf=idle_leaf(1), t=0, tail=0, dur=0.2),
             dict(amp=1, k=0, leaf=idle_leaf(2), t=1, tail=1, dur=0.2),
             dict(amp=1, k=0, leaf=idle_leaf(3), t=1, tail=1, dur=0.3)],
    # hit from the left, shoved to the right
    'brushed_r': [dict(amp=1, k=1, leaf=side_rule('up', 'flat'), t=1, tail=1, dur=0.05),
                  dict(amp=1, k=2, leaf=side_rule('vert', 'droop'), t=1, tail=2, dur=0.075),
                  dict(amp=1, k=-1, leaf=side_rule('droop', 'up'), t=0, tail=-1, dur=0.075),
                  dict(amp=1, k=0, leaf=side_rule(1, 1), t=0, tail=0, dur=0.1)],
    'brushed_l': [dict(amp=1, k=-1, leaf=side_rule('flat', 'up'), t=0, tail=-1, dur=0.05),
                  dict(amp=1, k=-2, leaf=side_rule('droop', 'vert'), t=0, tail=-2, dur=0.075),
                  dict(amp=1, k=1, leaf=side_rule('up', 'droop'), t=1, tail=1, dur=0.075),
                  dict(amp=1, k=0, leaf=side_rule(1, 1), t=0, tail=0, dur=0.1)],
    'rustled': [dict(amp=0.45, k=-1, leaf=side_rule('fold', 'droop'), t=0, tail=-1, dur=0.0625),
                dict(amp=0.45, k=0, leaf=side_rule('fold', 'fold'), t=0, tail=0, dur=0.0625),
                dict(amp=0.45, k=1, leaf=side_rule('droop', 'fold'), t=1, tail=1, dur=0.0625),
                dict(amp=0.45, k=0, leaf=side_rule('fold', 'fold'), t=1, tail=0, dur=0.0625)],
    'settle': [dict(amp=1, k=1, leaf=side_rule('up', 'up'), t=1, tail=1, dur=0.075),
               dict(amp=1, k=-1, leaf=side_rule(1, 1), t=0, tail=-1, dur=0.075),
               dict(amp=1, k=0, leaf=side_rule(-1, -1), t=0, tail=0, dur=0.1)],
}

# ---------------------------------------------------------------- render
def path(keys, y):
    for (y0, x0), (y1, x1) in zip(keys, keys[1:]):
        if y0 <= y <= y1:
            return x0 if y1 == y0 else x0 + (x1 - x0) * (y - y0) / (y1 - y0)
    return None
def rnd(v): return int(math.floor(v + 0.5))
def outline(layer):
    """black on every empty px that touches a colored px of this layer (4-neighbours)."""
    out = dict(layer)
    for (x, y), c in layer.items():
        if c == K: continue
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if q not in layer: out[q] = K
    return out
def stem_layer(pc, which, amp):
    keys = pc[which]; seam = AX if which == 'A' else BX
    wfun = pc.get('w' + which)
    tex = pc.get('tex' + which, {})
    px = {}; edges = {}
    for y in range(H):
        v = path(keys, y)
        if v is None: continue
        cx = rnd(seam + (v - seam) * amp)
        if which == 'A':
            w = wfun(y) if wfun else 3
            cols = {3: [(-1, 'G'), (0, ('G' if y % 5 in (0, 1) else 'D') if DARK else ('D' if y % 5 == 3 else 'G')), (1, 'D')], 2: [(-1, 'G' if y % 3 else 'D'), (0, 'D')], 1: [(0, 'G' if y % 2 else 'D')], 0: []}[w]
            t = tex.get(y)
            if t: cols = [(i - 1, c) for i, c in enumerate(t)]
        else:
            w = wfun(y) if wfun else 3
            cols = {3: [(0, 'D'), (1, 'D'), (2, 'D')], 2: [(0, 'D'), (1, 'D')], 1: [(0, 'D')], 0: []}[w]
            t = tex.get(y)
            if t: cols = [(i, c) for i, c in enumerate(t)]
        for dx, c in cols: px[(cx + dx, y)] = COL[c]
        if cols: edges[y] = (cx + cols[0][0], cx + cols[-1][0])
    return outline(px), edges
def render(name, fr):
    pc = PIECES[name]
    amp = fr['amp'] if pc.get('taut', True) else 1
    la, ea = stem_layer(pc, 'A', amp)
    lb, eb = stem_layer(pc, 'B', amp)
    img = {}
    front = pc.get('front', lambda y: 'A')
    for y in range(H):
        order = (lb, la) if front(y) == 'A' else (la, lb)
        for lay in order:
            for (x, yy), c in lay.items():
                if yy == y: img[(x, y)] = c
    seam = {q: c for q, c in img.items() if q[1] in (0, H - 1)}   # stems only: what the seam rows must stay
    def stamp(px, full=False):
        o = outline(px)
        for q, c in o.items():
            if c == K and not full and q in img and img[q] != K: continue
            img[q] = c
    # overlays drawn before leaves (knots, moss) -- list of (x, y, rows) per tendril pose
    for ov in pc.get('under', []):
        rows, ox, oy = ov[fr['t'] % len(ov)] if isinstance(ov, list) else ov
        px = {(ox + x, oy + y): COL[c] for y, r in enumerate(rows) for x, c in enumerate(r) if c != '.'}
        for q, c in px.items(): img[q] = c
    # tendrils: list of poses, each a list of (x, y, color)
    for td in pc.get('tendrils', []):
        pose = td[fr['t'] % len(td)]
        stamp({(x, y): COL[c] for x, y, c in pose})
    for lf in pc.get('leaves', []):
        e = (ea if lf['stem'] == 'A' else eb).get(lf['y'])
        if e is None: continue
        rows, ax, ay = LEAF[lf['size']][fr['leaf'](lf)]
        px = {}
        for y, r in enumerate(rows):
            for x, c in enumerate(r):
                if c == '.': continue
                if lf['side'] == 'L': X = e[0] + (x - ax)
                else: X = e[1] - (x - ax)
                px[(X + lf.get('dx', 0), lf['y'] + y - ay)] = COL[c]
        stamp(px, lf.get('full', True))
    for ov in pc.get('over', []):
        rows, ox, oy = ov[fr['t'] % len(ov)] if isinstance(ov, list) else ov
        for y, r in enumerate(rows):
            for x, c in enumerate(r):
                if c != '.': img[(ox + x, oy + y)] = COL[c]
    # seam rows hold the stems only (a leaf or tail outline must not reach them); free ends are exempt
    keep = [y for y in (0, H - 1) if not (name == 'top' and y == 0) and not (name == 'bot' and y == H - 1)]
    img = {q: c for q, c in img.items() if q[1] not in keep}
    img.update({q: c for q, c in seam.items() if q[1] in keep})
    # shear: whole rows shift; pinned at the seam rows (or free tail for the bottom piece)
    im = Image.new('RGBA', (W, H), T)
    prof = pc.get('shear', 'pinned')
    for (x, y), c in img.items():
        if prof == 'pinned': dx = rnd(fr['k'] * math.sin(math.pi * y / 15))
        elif prof == 'top': dx = rnd(fr['k'] * math.sin(math.pi * max(0, y - pc.get('shear_from', 0)) / (15 - pc.get('shear_from', 0))))
        else: dx = rnd((fr['k'] * 0.5 + fr['tail'] * 0.5) * math.sin(math.pi / 2 * y / 15) + (fr['tail'] if y >= pc.get('tail_from', 99) else 0) * 0.5)
        X = x + dx
        if 0 <= X < W and 0 <= y < H: im.putpixel((X, y), c)
    return fix_palette(im, pc.get('wire', ()))
def fix_palette(im, wire=()):
    """Per 8x8 cell: palette 1 = K,D,G; palette 2 = K,D,X. A cell with both G and X keeps the more common one;
    the other becomes D. `wire` lists cells (x, y of the corner) where X always wins."""
    px = im.load()
    for cy in (0, 8):
        for cx in (0, 8):
            cnt = {G: 0, S: 0}
            for y in range(cy, cy + 8):
                for x in range(cx, cx + 8):
                    if px[x, y] in cnt: cnt[px[x, y]] += 1
            if cnt[G] and cnt[S]:
                lose = S if cnt[G] >= cnt[S] and (cx, cy) not in wire else G
                for y in range(cy, cy + 8):
                    for x in range(cx, cx + 8):
                        if px[x, y] == lose: px[x, y] = D
    return im
# spark: px (x, y) in color X drawn over idle frame 0 of `bot`; separate one-shot animation (art only)
SPARK = []          # filled by pieces.py: list of px lists
SPARK_DUR = [0.05, 0.05, 0.05, 0.075]
def spark_frames():
    out = []
    for pxs in pieces.SPARK:
        im = render('bot', STATES['idle'][0])
        for x, y in pxs: im.putpixel((x, y), S)
        out.append(im)
    return out
def frames(name, state):
    if state == 'spark': return spark_frames()
    return [render(name, fr) for fr in STATES[state]]
def durs(state): return SPARK_DUR if state == 'spark' else [fr['dur'] for fr in STATES[state]]
def strip(fs):
    s = Image.new('RGBA', (W * len(fs), H), T)
    for i, f in enumerate(fs): s.paste(f, (i * W, 0))
    return s
ALL = ['top'] + ORDER_MID + ['bot']
DEMO = ['top', 'm1', 'm3', 'm2', 'm5', 'm4', 'm2', 'm1', 'm3', 'bot']
def column(names, pick):
    """pick(i, name) -> frame image."""
    im = Image.new('RGBA', (W, H * len(names)), T)
    for i, n in enumerate(names): im.alpha_composite(pick(i, n), (0, i * H))
    return im
def export():
    for n in ALL:
        for st in STATES:
            p = os.path.join(OUT, '1x', n, st + '.png'); os.makedirs(os.path.dirname(p), exist_ok=True)
            strip(frames(n, st)).save(p)
    strip(spark_frames()).save(os.path.join(OUT, '1x', 'bot', 'spark.png'))
    column(DEMO, lambda i, n: frames(n, 'idle')[0]).save(os.path.join(OUT, '1x', 'vine_10_segments.png'))
if __name__ == '__main__':
    export()
