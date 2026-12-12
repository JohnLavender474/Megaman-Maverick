"""Critique view: trunk pairs before/after and the new tiles at 6x. python3 zoom.py <out.png>"""
import sys
from PIL import Image
import trees
src, ed, rows = trees.build()
S = 6
L0 = trees.light_map({'1': 0, '2': 0, '3': 0, 'r': 0})
def pr(l, r): 
    im = Image.new('RGBA', (64, 32), (0, 0, 0, 255)); im.alpha_composite(trees.to_img(l, L0), (0, 0)); im.alpha_composite(trees.to_img(r, L0), (32, 0)); return im
def one(t, bg=(0, 0, 0, 255)):
    im = Image.new('RGBA', (32, 32), bg); im.alpha_composite(trees.to_img(t)); return im
items = [pr(trees.tile_rows(src, 8), trees.tile_rows(src, 9)), pr(ed[8], ed[9]),
         pr(trees.tile_rows(src, 13), trees.tile_rows(src, 14)), pr(ed[13], ed[14]),
         pr(trees.tile_rows(src, 18), trees.tile_rows(src, 19)), pr(ed[18], ed[19]),
         pr(rows['peel_l'], rows['peel_r']), pr(rows['hatch_l'], rows['hatch_r']), pr(rows['small_l'], rows['small_r']),
         pr(ed[13], rows['conduit_r']), pr(rows['stump_l'], rows['stump_r']), pr(rows['join_l'], rows['join_r']),
         one(rows['branch_mid'], (30, 60, 30, 255)), one(rows['branch_cable'], (30, 60, 30, 255)), one(rows['branch_end'], (30, 60, 30, 255))]
W = 6
o = Image.new('RGBA', (W * 70 * S, ((len(items) + W - 1) // W) * 36 * S), (60, 0, 60, 255))
for i, im in enumerate(items):
    o.alpha_composite(im.resize((im.width * S, im.height * S), Image.NEAREST), ((i % W) * 70 * S, (i // W) * 36 * S))
o.save(sys.argv[1])
