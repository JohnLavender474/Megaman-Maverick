"""Bayou wire vine (round 4): builds every segment frame from a twisted-cable path + leaf stamps + hand overlays.

Approximations / method (recorded here on purpose):
- The stem of each 16x16 segment is ONE cable of two insulated cords twisted around each other (a twisted pair):
  cord A = green insulation (D shadow, G body, H shine), cord B = second insulation color (t shadow, T body, I shine).
  The twist is the hand-set 5 px x 8 row texture TWIST, indexed by the row (y mod 8), so it runs on through every
  seam: a segment is exactly two turns. The cable's left px follows hand-set key points (pc['C']).
- `split` rows: the two cords part (the eye of m2, the loose ends of bot). They are hand-set px offsets per row.
  A split may start only after a row where the texture has the cords side by side (y mod 8 = 1: A left, B right;
  y mod 8 = 5: B left, A right) and an eye must be 8 rows (one undone turn) so that the twist continues below it.
- Animation frames are NOT redrawn by hand: a state changes (1) the leaf pose, (2) the path "amp" (1 = rest,
  <1 = pulled taut toward the seam column), (3) a per-row shear (rows shift by whole px, 0 at the seam rows),
  (4) the tendril / overlay pose. Rows 0 and 15 never move, so every frame of every piece joins every other frame.
- Overlays (the plug with its strain relief at the bottom, the coil of m5) are hand-drawn char grids.
- Round 4: the tops are a fan of cords and strands (`strands`: hand-set polylines, drawn px by px with a body and
  a shadow px, stamped in order so that a later strand passes over an earlier one). The fan rows never move (they
  grip the wood); only the frayed strands (2 poses), the cable below and the leaves move.
- Round 4: `bot` ends in a dangling plug. The plug is rigid: its rows shift together by whole px (shear profile
  'plug'); on a hard kick (2 px) the prongs trail 1 px more, which reads as a small tilt. No rotation is drawn.
- The spark (bot only) is hand-set px drawn over idle frame 0 of `bot`, at the prongs.
"""
import math, os
from PIL import Image

OUT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..'))
T = (0, 0, 0, 0)
def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
K = rgb('000000')
D = rgb('005800')   # dark green: leaf shadow, cord A shadow
G = rgb('00A800')   # mid green: leaf, cord A body
# overridable for the comparison passes: VINE_A = cord A shine; VINE_B = cord B shadow,body,shine
AH = os.environ.get('VINE_A', 'B8F8B8')
BS, BB, BH = os.environ.get('VINE_B', '0000BC,0058F8,B8F8B8').split(',')
PS, PB, PH = os.environ.get('VINE_P', '7C7C7C,BCBCBC,F8F8F8').split(',')   # plug shadow, body, shine
MS, MH = os.environ.get('VINE_M', 'E45C10,FCE0A8').split(',')              # copper, copper highlight
COL = {'K': K, 'D': D, 'G': G, 'H': rgb(AH), 't': rgb(BS), 'T': rgb(BB), 'I': rgb(BH),
       'p': rgb(PS), 'P': rgb(PB), 'W': rgb(PH), 'c': rgb(MS), 'C': rgb(MH), '.': None}
NAMES = {'K': 'outline', 'D': 'dark green', 'G': 'green', 'H': 'cord A shine', 't': 'cord B shadow', 'T': 'cord B body',
         'I': 'cord B shine', 'p': 'plug shadow', 'P': 'plug body', 'W': 'plug shine / spark', 'c': 'copper', 'C': 'copper shine'}
W = H = 16
CX = 5                        # seam column: left px of the 5 px cable (x 5..9, outline at 4 and 10)

# the twist: 5 px wide, 8 rows per turn. Cord A in front on rows 0-2 (runs down-left), cord B on rows 4-6.
TWIST = os.environ.get('VINE_TWIST', 'GHGDt,GGDTt,GDTTt,DTITt,TITtD,TTtGD,TtGGD,tGHGD').split(',')
assert len(TWIST) == 8 and all(len(r) == 5 for r in TWIST)

# ---------------------------------------------------------------- leaves
# stamps for a leaf on the LEFT of the cable (tip points left); (rows, anchor x, anchor y); mirrored for the right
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
ORDER = ['fold', 'droop', 'flat', 'up', 'vert']
def shift(pose, n): return ORDER[max(0, min(4, ORDER.index(pose) + n))]

# ---------------------------------------------------------------- pieces
def P(**kw): return kw
PIECES = {}
ORDER_MID = ['m1', 'm2', 'm3', 'm4', 'm5']
TOPS = ['top', 'top_wall_l', 'top_wall_r']
GRIPS = ['top_grip']          # optional overlay drawn on the branch tile above `top` (the cords wrap the branch)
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
def cable_layer(pc, amp, taut):
    """-> (px with outline, {y: (left, right)} of the colored px)."""
    keys = pc.get('C', [(0, CX), (15, CX)])
    split = pc.get('split', {})
    if taut and 'split_taut' in pc: split = pc['split_taut']
    px = {}; edges = {}
    for y in range(H):
        v = path(keys, y)
        if v is None: continue
        cx = rnd(CX + (v - CX) * amp)
        if y in split:
            cells = [(cx + dx + i, ch) for dx, s in split[y] for i, ch in enumerate(s) if ch != '.']
        else:
            cells = [(cx + i, ch) for i, ch in enumerate(TWIST[y % 8]) if ch != '.']
        for x, ch in cells: px[(x, y)] = COL[ch]
        if cells: edges[y] = (min(x for x, _ in cells), max(x for x, _ in cells))
    return outline(px), edges
def grid_px(rows, ox, oy):
    return {(ox + x, oy + y): COL[c] for y, r in enumerate(rows) for x, c in enumerate(r) if c != '.'}
def render(name, fr):
    pc = PIECES[name]
    taut = fr['amp'] < 1
    amp = fr['amp'] if pc.get('taut', True) else 1
    img, edges = cable_layer(pc, amp, taut)
    seam = {q: c for q, c in img.items() if q[1] in (0, H - 1)}   # cable only: what the seam rows must stay
    def stamp(px, full=False):
        o = outline(px)
        for q, c in o.items():
            if c == K and not full and q in img and img[q] != K: continue
            img[q] = c
    def pose_of(v): return v[fr['t'] % len(v)] if isinstance(v, list) else v
    for td in pc.get('tendrils', []):            # list of poses, each a list of (x, y, color char)
        stamp({(x, y): COL[c] for x, y, c in pose_of(td)})
    lay = {}
    for sd in pc.get('strands', []):             # ordered: a later strand (with its outline) covers an earlier one
        lay.update(outline({(x, y): COL[c] for x, y, c in (pose_of(sd) if isinstance(sd[0], list) else sd)}))
    for q, c in lay.items():
        if c != K or q not in img or img[q] == K: img[q] = c
    for lf in pc.get('leaves', []):
        e = (lf['x'], lf['x']) if 'x' in lf else edges.get(lf['y'])
        if e is None: continue
        rows, ax, ay = LEAF[lf['size']][fr['leaf'](lf)]
        px = {}
        for y, r in enumerate(rows):
            for x, c in enumerate(r):
                if c == '.': continue
                X = e[0] + (x - ax) if lf['side'] == 'L' else e[1] - (x - ax)
                px[(X + lf.get('dx', 0), lf['y'] + y - ay)] = COL[c]
        stamp(px, lf.get('full', True))
    for ov in pc.get('over', []):                # hand-drawn grids, drawn as they are ('.' = keep what is below)
        rows, ox, oy = pose_of(ov)
        img.update(grid_px(rows, ox, oy))
    for td in pc.get('front', []):               # px over everything (creeper in front of the plug etc.)
        stamp({(x, y): COL[c] for x, y, c in pose_of(td)})
    # seam rows hold the cable only (a leaf or tail outline must not reach them); free ends are exempt
    keep = [y for y in (0, H - 1) if not (name in TOPS and y == 0) and not (name == 'bot' and y == H - 1) and name not in GRIPS]
    img = {q: c for q, c in img.items() if q[1] not in keep}
    img.update({q: c for q, c in seam.items() if q[1] in keep})
    # shear: whole rows shift; pinned at the seam rows (or free tail for the bottom piece)
    im = Image.new('RGBA', (W, H), T)
    prof = pc.get('shear', 'pinned')
    for (x, y), c in img.items():
        if prof == 'none': dx = 0
        elif prof == 'pinned': dx = rnd(fr['k'] * math.sin(math.pi * y / 15))
        elif prof == 'top': dx = rnd(fr['k'] * math.sin(math.pi * max(0, y - pc.get('shear_from', 0)) / (15 - pc.get('shear_from', 0))))
        elif prof == 'plug':                     # the cable bends over rows 1..py-1, the plug below it is rigid
            py, s_ = pc['plug_from'], fr['tail']
            dx = rnd(s_ * y / py - 0.01 * (s_ > 0) + 0.01 * (s_ < 0)) if y < py else s_ + ((s_ > 0) - (s_ < 0)) * (abs(s_) >= 2 and y >= pc['prongs_from'])
        else: dx = rnd((fr['k'] * 0.5 + fr['tail'] * 0.5) * math.sin(math.pi / 2 * y / 15) + (fr['tail'] if y >= pc.get('tail_from', 99) else 0) * 0.5)
        X = x + dx
        if 0 <= X < W and 0 <= y < H: im.putpixel((X, y), c)
    return im
SPARK_DUR = [0.05, 0.05, 0.05, 0.075]
def spark_frames():
    out = []
    for pxs in pieces.SPARK:
        im = render('bot', STATES['idle'][0])
        for x, y, ch in pxs: im.putpixel((x, y), COL[ch])
        out.append(im)
    return out
_cache = {}
def frames(name, state):
    key = (name, state)
    if key not in _cache:
        _cache[key] = spark_frames() if state == 'spark' else [render(name, fr) for fr in STATES[state]]
    return _cache[key]
def durs(state): return SPARK_DUR if state == 'spark' else [fr['dur'] for fr in STATES[state]]
def strip(fs):
    s = Image.new('RGBA', (W * len(fs), H), T)
    for i, f in enumerate(fs): s.paste(f, (i * W, 0))
    return s
ALL = GRIPS + TOPS + ORDER_MID + ['bot']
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
    col = column(DEMO, lambda i, n: frames(n, 'idle')[0])
    col.save(os.path.join(OUT, '1x', 'vine_10_segments.png'))
    col.resize((col.width * 4, col.height * 4), Image.NEAREST).save(os.path.join(OUT, 'vine_10_segments_4x.png'))
if __name__ == '__main__':
    export()
