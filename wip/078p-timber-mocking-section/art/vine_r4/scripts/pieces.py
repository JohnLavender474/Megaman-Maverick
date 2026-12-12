"""Piece definitions (the hand-set part of the art). Coordinates are NES px in a 16x16 segment.
C = key points (row, left px) of the 5 px twisted cable; the seam column is 5 (cable on x 5..9).
Round 3: the stem IS the wire: two insulated cords (green, blue since round 4) twisted in a regular helix, with a shine px per
turn and a shadow side. No colored spots. Copper appears only as metal: the prongs of the plug (bottom) and the bare tips of the frayed strands (tops).
Round 4: the tops are the tangle where the vine joins the wood; the plug hangs at the bottom."""
import sys
v = sys.modules.get('vine') or sys.modules['__main__']
PIECES, P, CX = v.PIECES, v.P, v.CX
def L(side, y, size='S', pose='flat', **kw): return dict(side=side, y=y, size=size, pose=pose, **kw)
def moss(x, y, n, sway=0):
    """a hanging moss strand: n dashed px down from (x, y); the lower half sways by `sway`."""
    return [(x + (sway if i >= n // 2 else 0), y + i, 'G' if i == n - 1 else 'D') for i in range(n)]

# m1: the plain twist, a slight sway, two big leaves
PIECES['m1'] = P(
    C=[(0, 5), (3, 5), (7, 6), (11, 5), (15, 5)],
    tendrils=[[[(12, 2, 'G'), (13, 2, 'G'), (14, 3, 'D'), (14, 4, 'G'), (13, 5, 'D'), (12, 4, 'G')],
               [(12, 2, 'G'), (13, 2, 'G'), (14, 3, 'D'), (14, 4, 'G'), (14, 5, 'D'), (13, 6, 'G')]]],
    leaves=[L('L', 5, 'M', 'flat'), L('R', 11, 'M', 'flat')],
)
# m2: the eye -- one turn is undone: the two cords part and meet again; a sprout grows through the gap
EYE = {2: [(0, 'GD'), (3, 'Tt')], 3: [(-1, 'GD'), (4, 'Tt')], 4: [(-2, 'HD'), (5, 'Tt')], 5: [(-2, 'GD'), (5, 'It')],
       6: [(-2, 'GD'), (5, 'Tt')], 7: [(-2, 'GD'), (5, 'Tt')], 8: [(-1, 'GD'), (4, 'Tt')], 9: [(0, 'GD'), (3, 'Tt')]}
EYE_TAUT = {2: [(0, 'GD'), (3, 'Tt')], 3: [(0, 'GD'), (3, 'Tt')], 4: [(-1, 'HD'), (4, 'Tt')], 5: [(-1, 'GD'), (4, 'It')],
            6: [(-1, 'GD'), (4, 'Tt')], 7: [(-1, 'GD'), (4, 'Tt')], 8: [(0, 'GD'), (3, 'Tt')], 9: [(0, 'GD'), (3, 'Tt')]}
PIECES['m2'] = P(
    split=EYE, split_taut=EYE_TAUT,
    leaves=[L('L', 12, 'S', 'droop'), L('R', 13, 'S', 'flat')],
)
# m3: a snag -- a loose loop of thin wire hangs off the right
LOOP = [(11, 3, 'T'), (12, 3, 'T'), (13, 4, 'T'), (14, 5, 't'), (14, 6, 'T'), (14, 7, 'T'), (14, 8, 't'), (13, 9, 'T'), (12, 10, 'T'), (11, 10, 't')]
LOOP2 = [(11, 3, 'T'), (12, 3, 'T'), (13, 4, 'T'), (13, 5, 't'), (14, 6, 'T'), (14, 7, 'T'), (14, 8, 't'), (14, 9, 'T'), (13, 10, 'T'), (12, 11, 't'), (11, 11, 'T')]
PIECES['m3'] = P(
    tendrils=[[LOOP, LOOP2]],
    leaves=[L('L', 4, 'M', 'droop'), L('L', 11, 'S', 'flat'), L('R', 13, 'S', 'droop')],
)
# m4: S-wave
PIECES['m4'] = P(
    C=[(0, 5), (3, 5), (6, 7), (10, 3), (13, 5), (15, 5)],
    leaves=[L('R', 4, 'M', 'flat'), L('L', 10, 'M', 'droop')],
)
# m5: the coil -- the cable is wound around itself three times (a hitch); moss at the left
KNOT = ['KGHGGGGDK',
        'KDDDDDDDK',
        'KTITTTTtK',
        'KtttttttK',
        'KGHGGGGDK',
        'KDDDDDDDK']
PIECES['m5'] = P(
    over=[(KNOT, 3, 5)],
    tendrils=[[moss(2, 11, 3), moss(2, 11, 3, 1)]],
    leaves=[L('L', 3, 'S', 'droop'), L('R', 12, 'M', 'flat')],
)
# ---------------------------------------------------------------- round 4: strands (tops) and the plug (bottom)
def strand(pts, body, shadow=None, shine=(), tip=None):
    """a cord or thin strand along the polyline pts [(x, y), ...], px by px (Bresenham). `shadow` adds a second px
    beside each body px: to the right on a steep run, below on a flat run. shine: indexes of path px that take the
    cord's shine color. tip: color of the last px (bare copper)."""
    path = []
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = max(abs(x1 - x0), abs(y1 - y0))
        flat = abs(x1 - x0) > abs(y1 - y0)
        for i in range(n + 1):
            q = (int(round(x0 + (x1 - x0) * i / n)), int(round(y0 + (y1 - y0) * i / n)))
            if not path or path[-1][0] != q: path.append((q, flat))
    out = []
    if shadow:
        out += [(x + (0 if flat else 1), y + (1 if flat else 0), shadow) for (x, y), flat in path]
    hi = {'G': 'H', 'T': 'I'}[body]
    out += [(x, y, hi if i in shine else body) for i, ((x, y), _) in enumerate(path)]
    if tip: out[-1] = (out[-1][0], out[-1][1], tip)
    return out
def mir(pts):
    """mirror a polyline about the cable center (x -> 14 - x); a point on the left edge goes on to the right edge."""
    out = []
    for x, y in pts:
        out.append((14 - x, y))
        if x == 0: out.append((15, y))
    return out

# top: under a branch. The twisted pair parts at row 9 (green left, blue right) and fans out into two cords and
# two thin strands that cross (the tangle) and reach the underside of the branch at x 1-2, 5, 9, 13-14;
# two frayed strands with a bare copper tip hang loose at the sides (they sway: 2 poses).
PIECES['top'] = P(
    C=[(9, 5), (15, 5)], shear='top', shear_from=10, taut=False,
    strands=[strand([(5, 9), (4, 7), (2, 4), (1, 2), (1, 0)], 'G', 'D', shine=(6,)),
             strand([(8, 9), (9, 7), (11, 5), (13, 2), (13, 0)], 'T', 't', shine=(6,)),
             strand([(8, 8), (7, 6), (6, 4), (5, 2), (5, 0)], 'T', 't'),
             strand([(6, 8), (7, 7), (8, 5), (9, 3), (9, 0)], 'G', 'D'),
             [strand([(14, 3), (15, 4), (15, 8)], 'T', tip='c'), strand([(14, 3), (15, 4), (15, 6), (14, 8)], 'T', tip='c')]],
    leaves=[L('L', 12, 'M', 'droop'), L('R', 13, 'S', 'flat')],
)
# top_grip: optional overlay for the branch tile ABOVE `top` (a branch 1 tile thick): the four cords go on up
# around the branch: the outer two lean out, the inner two cross in an X (a lashing); all end at the top edge
# (they pass over the branch). It has no motion: every frame is the same.
PIECES['top_grip'] = P(
    C=[], shear='none', taut=False,
    strands=[strand([(5, 15), (5, 13), (9, 5), (9, 0)], 'T', 't', shine=(12,)),
             strand([(9, 15), (9, 13), (5, 5), (5, 0)], 'G', 'D', shine=(3,)),
             strand([(1, 15), (1, 8), (0, 6), (0, 0)], 'G', 'D', shine=(4,)),
             strand([(13, 15), (13, 8), (14, 6), (14, 0)], 'T', 't', shine=(11,))],
)
# top_wall_l: the wall is at the LEFT edge. The cords fan out sideways like fingers: the blue cord arcs up and over,
# a blue strand runs inside its arc, a green strand and the green cord take the short way; one frayed strand
# with a bare tip hangs at the open side.
WALL = dict(
    arc=[(8, 9), (9, 6), (8, 3), (5, 1), (0, 0)],                    # outer cord: up and over, to the wall at rows 0-1
    thin_b=[(7, 6), (6, 5), (4, 4), (0, 4)],                         # strand off the outer cord, inside its arc, rows 4-5
    thin_a=[(4, 8), (3, 7), (0, 7)],                                 # strand off the short cord, rows 7-8
    short=[(5, 9), (4, 10), (2, 11), (0, 11)],                       # inner cord: sags the short way, rows 11-12
    fray=[[(10, 5), (11, 4), (12, 4), (13, 5), (13, 8)], [(10, 5), (11, 4), (12, 4), (13, 5), (13, 7), (12, 8)]])
PIECES['top_wall_l'] = P(
    C=[(9, 5), (15, 5)], shear='top', shear_from=10, taut=False,
    strands=[strand(WALL['short'], 'G', 'D'), strand(WALL['arc'], 'T', 't', shine=(7,)),
             strand(WALL['thin_b'], 'T', 't'), strand(WALL['thin_a'], 'G', 'D'),
             [strand(WALL['fray'][0], 'T', tip='c'), strand(WALL['fray'][1], 'T', tip='c')]],
    leaves=[L('R', 12, 'M', 'flat')],
)
# top_wall_r: the wall is at the RIGHT edge. Drawn from the mirrored paths, with the roles of the cords changed
# (the blue cord is the right one, so it takes the short way and the green cord arcs over).
PIECES['top_wall_r'] = P(
    C=[(9, 5), (15, 5)], shear='top', shear_from=10, taut=False,
    strands=[strand(mir(WALL['short']), 'T', 't'), strand(mir(WALL['arc']), 'G', 'D', shine=(7,)),
             strand(mir(WALL['thin_b']), 'G', 'D'), strand(mir(WALL['thin_a']), 'T', 't'),
             [strand(mir(WALL['fray'][0]), 'G', tip='c'), strand(mir(WALL['fray'][1]), 'G', tip='c')]],
    leaves=[L('L', 12, 'M', 'flat')],
)
# bot: the vine ends in a dangling two-prong plug: 5 rows of cable, a ribbed strain relief (dark, light, dark
# ring), the grey body, two copper prongs pointing down (highlight on their left px)
PLUG = ['..KpppppK..',
        '..KPWPPpK..',
        '..KpppppK..',
        '.KWPPPPPpK.',
        'KWPPPPPPPpK',
        'KWPPPPPPPpK',
        'KPppppppppK',
        'KKCcKKKCcKK',
        '.KCcK.KCcK.',
        '.KCcK.KCcK.',
        '..KK...KK..']
PIECES['bot'] = P(
    C=[(0, 5), (5, 5)], shear='plug', plug_from=5, prongs_from=12, taut=False,
    over=[(PLUG, 2, 5)],
    leaves=[L('L', 2, 'S', 'flat'), L('R', 1, 'S', 'flat')],
)
# spark between and beside the prongs: px (x, y, color) over idle frame 0 of bot
SPARK = [[(7, 14, 'W')],
         [(6, 13, 'W'), (7, 14, 'C'), (8, 13, 'W'), (7, 15, 'W')],
         [(2, 14, 'C'), (12, 13, 'W'), (7, 15, 'W'), (3, 15, 'W'), (13, 15, 'C')],
         [(1, 15, 'C'), (14, 14, 'C')]]
