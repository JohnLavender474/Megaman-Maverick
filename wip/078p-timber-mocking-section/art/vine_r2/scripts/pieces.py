"""Piece definitions (the hand-set part of the art). Coordinates are NES px in a 16x16 segment.
A = lit vine stem (key points give its center x), B = the cable: dark rubber, 3 px (key points give its left px).
Round 2 ("vines made of wires"): each piece carries ONE small wire detail in the accent color X, always in a right
8x8 cell (x 8-15) that has no lit green, and never in rows 0 or 15 (the seam rows)."""
import sys
v = sys.modules.get('vine') or sys.modules['__main__']
PIECES, P = v.PIECES, v.P
def L(stem, side, y, size='S', pose='flat', **kw): return dict(stem=stem, side=side, y=y, size=size, pose=pose, **kw)

# m1: full braid -- A crosses over the cable to the right, then back under it. Wire detail: a sleeve band low on B.
PIECES['m1'] = P(
    A=[(0, 6), (2, 6), (6, 10), (9, 10), (13, 6), (15, 6)],
    B=[(0, 9), (2, 9), (6, 5), (9, 5), (13, 9), (15, 9)],
    front=lambda y: 'A' if y < 8 else 'B',
    texB={12: 'DXX', 13: 'XXX'},
    leaves=[L('B', 'L', 8, 'M', 'flat'), L('A', 'R', 5, 'M', 'flat')],
)
# m2: the eye -- stems part, a tendril curls in the gap. Wire detail: the rubber is worn off, twisted bare copper.
PIECES['m2'] = P(
    A=[(0, 6), (3, 6), (6, 4), (10, 4), (13, 6), (15, 6)],
    B=[(0, 9), (3, 9), (6, 11), (10, 11), (13, 9), (15, 9)],
    texB={8: 'XDX', 9: 'DXD', 10: 'XDX', 11: 'DXD'},
    tendrils=[[[(7, 5, 'G'), (8, 6, 'G'), (8, 7, 'G'), (7, 8, 'D'), (7, 9, 'G')],
               [(7, 5, 'G'), (8, 6, 'G'), (9, 7, 'G'), (8, 8, 'D'), (8, 9, 'G')]]],
    leaves=[L('A', 'L', 9, 'S', 'droop'), L('B', 'R', 5, 'S', 'flat')],
)
# m3: the wrap -- A hangs straight with a burl, the cable winds around it. Wire detail: a cable tie with its tail.
PIECES['m3'] = P(
    A=[(0, 6), (15, 6)],
    B=[(0, 9), (1, 9), (7, 3), (8, 3), (14, 9), (15, 9)],
    front=lambda y: 'B' if y < 8 else 'A',
    texA={7: 'GGDD', 8: 'GDGD'},
    texB={2: 'DXX'}, wire=[(8, 0)],
    tendrils=[[[(11, 2, 'X'), (12, 2, 'X'), (13, 3, 'X'), (14, 4, 'X')], [(11, 2, 'X'), (12, 2, 'X'), (13, 3, 'X'), (14, 3, 'X')]]],
    leaves=[L('A', 'R', 10, 'M', 'droop'), L('B', 'L', 6, 'S', 'droop')],
)
# m4: parallel S-wave; a thin loose wire loop hangs off the left. Wire detail: a plug "leaf" on the cable.
LOOP = [(4, 3, 'G'), (3, 3, 'G'), (2, 4, 'D'), (1, 5, 'G'), (1, 6, 'G'), (1, 7, 'D'), (1, 8, 'G'), (2, 9, 'G'), (3, 10, 'D'), (4, 10, 'G')]
LOOP2 = [(4, 3, 'G'), (3, 3, 'G'), (2, 4, 'D'), (2, 5, 'G'), (1, 6, 'G'), (1, 7, 'D'), (1, 8, 'G'), (1, 9, 'G'), (2, 10, 'D'), (3, 10, 'G'), (4, 10, 'G')]
PIECES['m4'] = P(
    A=[(0, 6), (3, 6), (6, 7), (10, 5), (13, 6), (15, 6)],
    B=[(0, 9), (3, 9), (6, 10), (10, 8), (13, 9), (15, 9)],
    tendrils=[[LOOP, LOOP2]],
    leaves=[L('B', 'R', 5, 'M', 'flat'), L('B', 'R', 11, 'P', 'flat', dx=1)],
)
# m5: the knot -- both stems tie into a burl, held by a twist tie (wire detail: its two copper ends); moss at the left
def moss(x, y, n, sway=0, pat=None):
    """a hanging moss strand: n dashed px down from (x, y); the lower half sways by `sway`."""
    return [(x + (sway if i >= n // 2 else 0), y + i, 'G' if i == n - 1 else 'D') for i in range(n)]
KNOT = ['.KKKKK..',
        'KGGGDXK.',
        'GGDDDDXK',
        'GDDKGDDK',
        'GDKGGDDK',
        'KDDGDDK.',
        '.KDDDK..']
TIE = [(11, 5, 'X'), (12, 4, 'X'), (13, 3, 'X'), (12, 6, 'X'), (13, 7, 'X')]
TIE2 = [(11, 5, 'X'), (12, 4, 'X'), (13, 4, 'X'), (12, 6, 'X'), (13, 6, 'X')]
PIECES['m5'] = P(
    A=[(0, 6), (15, 6)], B=[(0, 9), (15, 9)],
    over=[(KNOT, 4, 4)],
    tendrils=[[moss(3, 11, 3) + TIE, moss(3, 11, 3, 1) + TIE2]],
    leaves=[L('A', 'L', 8, 'M', 'droop', dx=-1), L('B', 'R', 11, 'S', 'flat')],
)
# top: the vine stem grips upward (a holdfast under a branch or ledge); the cable hangs from a ribbed ceramic
# insulator (brown glaze); both are bound by a wrap; moss at the left
WRAP = ['GDGGDGG',
        'DKDDKDD']
INSUL = ['KXXXXXK',
         'KKDDDKK',
         'KXXXXDK',
         '.KDDDK.',
         '.KXXDK.']
PIECES['top'] = P(
    A=[(0, 2), (4, 6), (15, 6)], B=[(0, 9), (15, 9)], shear='top', shear_from=7, taut=False,
    over=[(WRAP, 5, 7), (INSUL, 7, 0)],
    tendrils=[[moss(1, 3, 5), moss(1, 3, 5, 1)]],
    leaves=[L('A', 'L', 10, 'M', 'droop'), L('B', 'R', 11, 'S', 'flat')],
)
# bot: the vine stem tapers into a curl; the cable ends frayed, its copper strands fanned out (the spark sits here)
FRAY = [(11, 10, 'X'), (12, 10, 'X'), (13, 10, 'X'), (10, 11, 'X'), (12, 11, 'X'), (14, 11, 'X'), (9, 12, 'X'), (12, 12, 'X'), (14, 12, 'X'), (13, 13, 'X')]
FRAY2 = [(11, 10, 'X'), (12, 10, 'X'), (13, 10, 'X'), (11, 11, 'X'), (12, 11, 'X'), (14, 11, 'X'), (10, 12, 'X'), (13, 12, 'X'), (15, 12, 'X'), (14, 13, 'X')]
PIECES['bot'] = P(
    A=[(0, 6), (4, 6), (9, 5), (13, 4)], B=[(0, 9), (3, 10), (6, 11), (9, 11)], shear='free', tail_from=9, taut=False,
    wA=lambda y: 3 if y < 6 else 2 if y < 10 else 1,
    tendrils=[[[(4, 14, 'D'), (5, 14, 'G'), (6, 13, 'G')]], [FRAY, FRAY2]],
    leaves=[L('A', 'L', 5, 'S', 'droop'), L('A', 'L', 9, 'M', 'droop'), L('B', 'R', 4, 'S', 'flat')],
)
# spark at the frayed end: px in X over idle frame 0 of bot
SPARK = [[(11, 13)],
         [(11, 13), (10, 14), (12, 14), (11, 15)],
         [(9, 14), (13, 15), (11, 15)],
         [(8, 15), (14, 15)]]
