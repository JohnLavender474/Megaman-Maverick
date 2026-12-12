"""Piece definitions (the hand-set part of the art). Coordinates are NES px in a 16x16 segment.
C = key points (row, left px) of the 5 px twisted cable; the seam column is 5 (cable on x 5..9).
Round 3: the stem IS the wire: two insulated cords (green, teal) twisted in a regular helix, with a shine px per
turn and a shadow side. No colored spots. Copper appears only as metal: the plug prongs and the stripped ends."""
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
# top: a two-prong plug pushed up into the branch / ceiling; strain relief; the cable starts from it
PLUG = ['.KCcK.KCcK.',
        '.KCcK.KCcK.',
        'KKCcKKKCcKK',
        'KWWWWWWWWpK',
        'KWPPPPPPPpK',
        'KWPPPPPPPpK',
        'KPPPPPPPppK',
        'KKPPPPPPpKK',
        '.KKPPPPpKK.',
        '..KpppppK..',
        '..KPWPPpK..']
PIECES['top'] = P(
    C=[(11, 5), (15, 5)], shear='top', shear_from=10, taut=False,
    over=[(PLUG, 2, 0)],
    tendrils=[[moss(0, 0, 6), moss(0, 0, 6, 1)]],
    front=[[[(11, 10, 'G'), (12, 9, 'G'), (12, 8, 'D'), (11, 7, 'G')]]],
    leaves=[L('L', 12, 'M', 'droop'), L('R', 13, 'S', 'flat')],
)
# top_wall_l: a right-angle plug pushed into a wall on the LEFT (prongs on x 0-1); the cable leaves it downward
PLUG_WL = ['...KKKKKKKK.',
           'KKKWWWWWWWpK',
           'CCKWPPPPPPpK',
           'ccKWPPPPPPpK',
           'KKKWPPPPPPpK',
           'KKKWPPPPPPpK',
           'CCKPPPPPPPpK',
           'ccKPPPPPPppK',
           'KKKKPPPPppKK',
           '....KpppppK.',
           '....KPWPPpK.']
PIECES['top_wall_l'] = P(
    C=[(11, 5), (15, 5)], shear='top', shear_from=10, taut=False,
    over=[(PLUG_WL, 0, 0)],
    front=[[[(11, 10, 'G'), (12, 9, 'G'), (12, 8, 'D'), (13, 7, 'G')]]],
    leaves=[L('L', 12, 'S', 'droop'), L('R', 13, 'M', 'flat')],
)
# top_wall_r: the same plug for a wall on the RIGHT (prongs on x 13-15: one px longer, the cable is not centered)
PLUG_WR = [r[::-1] + r[0] for r in PLUG_WL]
PIECES['top_wall_r'] = P(
    C=[(11, 5), (15, 5)], shear='top', shear_from=10, taut=False,
    over=[(PLUG_WR, 3, 0)],
    tendrils=[[moss(1, 2, 5), moss(1, 2, 5, 1)]],
    leaves=[L('L', 12, 'M', 'droop'), L('R', 13, 'S', 'flat')],
)
# bot: the cords untwist; the teal cord is a short hooked stub, the green one hangs longer; both end stripped,
# with bare copper (the spark sits at the longer end)
ENDS = {6: [(0, 'Tt'), (3, 'GD')], 7: [(-1, 'Tt'), (3, 'GD')], 8: [(-2, 'It'), (4, 'GD')], 9: [(-5, 'cCTt'), (4, 'HD')],
        10: [(4, 'GD')], 11: [(5, 'GD')], 12: [(5, 'GD')], 13: [(5, 'Cc')], 14: [(5, 'c')], 15: []}
PIECES['bot'] = P(
    shear='free', tail_from=6, taut=False, split=ENDS,
    leaves=[L('L', 3, 'S', 'droop'), L('R', 2, 'M', 'flat')],
)
# spark at the longer bare end: px (x, y, color) over idle frame 0 of bot
SPARK = [[(11, 15, 'W')],
         [(11, 15, 'W'), (9, 14, 'C'), (12, 14, 'W'), (8, 15, 'W')],
         [(8, 13, 'C'), (13, 13, 'W'), (7, 15, 'W'), (13, 15, 'C')],
         [(6, 14, 'C'), (14, 15, 'C')]]
