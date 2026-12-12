"""Piece definitions (the hand-set part of the art). Coordinates are NES px in a 16x16 segment.
A = lit stem (key points give its center x), B = dark stem (key points give its left px)."""
import sys
v = sys.modules.get('vine') or sys.modules['__main__']
PIECES, P = v.PIECES, v.P
def L(stem, side, y, size='S', pose='flat', **kw): return dict(stem=stem, side=side, y=y, size=size, pose=pose, **kw)

# m1: full braid -- A crosses over B to the right, then back under it
PIECES['m1'] = P(
    A=[(0, 6), (2, 6), (6, 10), (9, 10), (13, 6), (15, 6)],
    B=[(0, 9), (2, 9), (6, 5), (9, 5), (13, 9), (15, 9)],
    front=lambda y: 'A' if y < 8 else 'B',
    leaves=[L('B', 'L', 8, 'M', 'flat'), L('A', 'R', 6, 'M', 'droop')],
)
# m2: the eye -- stems part, a tendril curls in the gap
PIECES['m2'] = P(
    A=[(0, 6), (3, 6), (6, 4), (10, 4), (13, 6), (15, 6)],
    B=[(0, 9), (3, 9), (6, 11), (10, 11), (13, 9), (15, 9)],
    tendrils=[[[(7, 5, 'G'), (8, 6, 'G'), (8, 7, 'G'), (7, 8, 'D'), (7, 9, 'G')],
               [(7, 5, 'G'), (8, 6, 'G'), (9, 7, 'G'), (8, 8, 'D'), (8, 9, 'G')]]],
    leaves=[L('A', 'L', 9, 'S', 'droop'), L('B', 'R', 6, 'S', 'flat')],
)
# m3: the wrap -- A hangs straight with a burl, B winds around it
PIECES['m3'] = P(
    A=[(0, 6), (15, 6)],
    B=[(0, 9), (1, 9), (7, 3), (8, 3), (14, 9), (15, 9)],
    front=lambda y: 'B' if y < 8 else 'A',
    texA={7: 'GGDD', 8: 'GDGD'},
    tendrils=[[[(13, 11, 'D'), (13, 12, 'G'), (13, 13, 'D'), (11, 12, 'D'), (11, 13, 'D')], [(13, 11, 'D'), (14, 12, 'G'), (14, 13, 'D'), (11, 12, 'D'), (12, 13, 'D')]]],
    leaves=[L('A', 'R', 9, 'M', 'flat'), L('B', 'L', 6, 'S', 'droop')],
)
# m4: parallel S-wave; a thin loose loop hangs off the left
LOOP = [(4, 3, 'G'), (3, 3, 'G'), (2, 4, 'D'), (1, 5, 'G'), (1, 6, 'G'), (1, 7, 'D'), (1, 8, 'G'), (2, 9, 'G'), (3, 10, 'D'), (4, 10, 'G')]
LOOP2 = [(4, 3, 'G'), (3, 3, 'G'), (2, 4, 'D'), (2, 5, 'G'), (1, 6, 'G'), (1, 7, 'D'), (1, 8, 'G'), (1, 9, 'G'), (2, 10, 'D'), (3, 10, 'G'), (4, 10, 'G')]
PIECES['m4'] = P(
    A=[(0, 6), (3, 6), (6, 7), (10, 5), (13, 6), (15, 6)],
    B=[(0, 9), (3, 9), (6, 10), (10, 8), (13, 9), (15, 9)],
    tendrils=[[LOOP, LOOP2]],
    leaves=[L('B', 'R', 6, 'M', 'flat'), L('B', 'R', 10, 'S', 'droop')],
)
# m5: the knot -- both stems tie into a burl; moss hangs at the sides
def moss(x, y, n, sway=0, pat=None):
    """a hanging moss strand: n dashed px down from (x, y); the lower half sways by `sway`."""
    return [(x + (sway if i >= n // 2 else 0), y + i, 'G' if i == n - 1 else 'D') for i in range(n)]
KNOT = ['.KKKKK..',
        'KGGGDDK.',
        'GGDDDDDK',
        'GDDKGDDK',
        'GDKGGDDK',
        'KDDGDDK.',
        '.KDDDK..']
PIECES['m5'] = P(
    A=[(0, 6), (15, 6)], B=[(0, 9), (15, 9)],
    over=[(KNOT, 4, 4)],
    tendrils=[[moss(3, 11, 3) + moss(13, 9, 4), moss(3, 11, 3, 1) + moss(13, 9, 4, 1)]],
    leaves=[L('A', 'L', 8, 'M', 'droop', dx=-1), L('B', 'R', 6, 'S', 'up', dx=1)],
)
# top: the two stems spread and grip upward (a holdfast under a branch or ledge), bound by a wrap; moss at the sides
WRAP = ['GDGGDGG',
        'DKDDKDD']
PIECES['top'] = P(
    A=[(0, 2), (4, 6), (15, 6)], B=[(0, 12), (3, 9), (15, 9)], shear='top', shear_from=7, taut=False,
    over=[(WRAP, 5, 5)],
    tendrils=[[moss(1, 3, 5) + moss(14, 2, 4), moss(1, 3, 5, 1) + moss(14, 2, 4, 1)]],
    leaves=[L('A', 'L', 9, 'M', 'droop'), L('B', 'R', 10, 'S', 'flat')],
)
# bot: stems taper; A ends in a curl, B in a leaf
PIECES['bot'] = P(
    A=[(0, 6), (4, 6), (8, 7), (12, 8)], B=[(0, 9), (3, 10), (7, 10)], shear='free', tail_from=9, taut=False,
    wA=lambda y: 3 if y < 6 else 2 if y < 10 else 1,
    wB=lambda y: 3 if y < 3 else 2 if y < 6 else 1,
    tendrils=[[[(9, 13, 'G'), (9, 14, 'D'), (8, 14, 'G'), (7, 13, 'G')]]],
    leaves=[L('B', 'R', 7, 'M', 'droop'), L('A', 'L', 5, 'S', 'droop')],
)
