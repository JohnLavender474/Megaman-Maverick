"""Review helper: chosen frames at a big scale next to CanonHopper (same scale), plus a 1x and 2x row.
usage: zoom.py out.png S key:i key:i ..."""
import sys
from lib import *
from build import all_frames
A = all_frames()
S = int(sys.argv[2]); items = []
for a in sys.argv[3:]:
    k, i = a.split(':'); items.append((a, A[k][int(i)]))
items.append(('CanonHopper', ref('Enemies1/CanonHopper/stand.png', 32, 32)))
cols = max(1, 1200 // (48 * S + 8))
sh = row_sheet(items, S, sys.argv[1], cols=cols)
# add the 1x / 2x rows under it
W = sh.width; ex = Image.new('RGBA', (W, sh.height + 32 + 64 + 24), (80, 48, 0, 255)); ex.paste(sh, (0, 0))
x = 8
for _, im in items:
    ex.alpha_composite(im, (x, sh.height + 4 + 32 - im.height)); ex.alpha_composite(up(im, 2), (x * 2, sh.height + 44 + 64 - im.height * 2)); x += im.width + 4
ex.save(sys.argv[1])
