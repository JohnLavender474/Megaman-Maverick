"""Before/after sheet at 4x of the tile files (1 NES px = 8 px here). python3 sheet.py"""
import os
from PIL import Image, ImageDraw
import trees
S = 4
src, ed, rows = trees.build()
L0 = trees.light_map({'1': 0, '2': 0, '3': 1, 'r': 0})
BG = (0, 0, 0, 255); CHK = (28, 52, 36, 255)
def tile(r, lm=None, bg=BG):
    im = Image.new('RGBA', (32, 32), bg); im.alpha_composite(trees.to_img(r, lm)); return im
def strip(ts):
    im = Image.new('RGBA', (32 * len(ts), 32), BG)
    for i, t in enumerate(ts): im.alpha_composite(t, (32 * i, 0))
    return im
o = Image.new('RGBA', (1760, 1300), (24, 24, 32, 255)); d = ImageDraw.Draw(o)
def put(im, x, y, label):
    o.alpha_composite(im.resize((im.width * S, im.height * S), Image.NEAREST), (x, y + 14)); d.text((x, y), label, fill=(255, 255, 255, 255))
d.text((10, 6), 'Robotic trees r1 - Anokolisa_Swamp_Tileset trunk tiles, before (left) / after (right), 4x. Pairs shown joined as in the map.', fill=(255, 255, 255, 255))
y = 30
for (l, r, nm) in [(8, 9, 'trunk top'), (13, 14, 'trunk mid'), (18, 19, 'trunk base')]:
    i = [(8, 9), (13, 14), (18, 19)].index((l, r))
    put(strip([tile(trees.tile_rows(src, l)), tile(trees.tile_rows(src, r))]), 10 + i * 580, y, 'tiles %d|%d %s - before' % (l, r, nm))
    put(strip([tile(ed[l]), tile(ed[r])]), 10 + i * 580 + 276, y, 'after')
y += 170
d.text((10, y), 'New variant tiles (TimberRoboTrees_new.png), each beside the tile(s) it stands in for; lights in step 0.', fill=(255, 255, 255, 255))
y += 20
mid = strip([tile(ed[13]), tile(ed[14])]); base = strip([tile(ed[18]), tile(ed[19])])
items = [(mid, 'edited 13|14'), (strip([tile(rows['peel_l'], L0), tile(rows['peel_r'], L0)]), 'peel_l|peel_r'),
         (strip([tile(rows['hatch_l'], L0), tile(rows['hatch_r'], L0)]), 'hatch_l|hatch_r'),
         (strip([tile(rows['small_l'], L0), tile(rows['small_r'], L0)]), 'small_l|small_r'),
         (strip([tile(ed[13]), tile(rows['conduit_r'])]), '13|conduit_r')]
for i, (im, lb) in enumerate(items): put(im, 10 + i * 280, y, lb)
y += 170
items = [(base, 'edited 18|19'), (strip([tile(rows['stump_l'], L0, CHK), tile(rows['stump_r'], L0, CHK)]), 'stump_l|stump_r'),
         (strip([tile(rows['join_l']), tile(rows['join_r'])]), 'join_l|join_r (limb roots)'),
         (strip([tile(rows['branch_end'], None, CHK), tile(rows['branch_cable'], None, CHK), tile(rows['branch_mid'], None, CHK)]), 'branch_end, branch_cable, branch_mid')]
x = 10
for im, lb in items: put(im, x, y, lb); x += im.width * S + 24
y += 170
d.text((10, y), 'Light animations: the 4 steps of each animated tile (ms under each step). Tile row k in the TSX starts at step k.', fill=(255, 255, 255, 255))
y += 20
x = 10
for name in ['peel', 'hatch', 'small_l', 'small_r', 'stump']:
    an = trees.ANIMS[name]
    for k, (ms, st) in enumerate(an):
        lm = trees.light_map(st)
        if name in ('peel', 'hatch', 'stump'):
            im = strip([tile(rows[name + '_l'], lm, CHK if name == 'stump' else BG), tile(rows[name + '_r'], lm, CHK if name == 'stump' else BG)])
        else: im = tile(rows[name], lm)
        px = 10 + k * (im.width * 2 + 8) + (0 if name in ('peel', 'small_l') else 0)
        col = {'peel': 0, 'hatch': 1, 'stump': 2, 'small_l': 0, 'small_r': 1}[name]
        rowy = y if name in ('peel', 'hatch', 'stump') else y + 110
        colx = 10 + col * 580
        o.alpha_composite(im.resize((im.width * 2, im.height * 2), Image.NEAREST), (colx + k * (im.width * 2 + 8), rowy + 14))
        d.text((colx + k * (im.width * 2 + 8), rowy + 14 + 66), '%d' % ms, fill=(200, 200, 200, 255))
        if k == 0: d.text((colx, rowy), '%s (loop %d ms)' % (name, sum(a[0] for a in an)), fill=(255, 255, 255, 255))
y += 230
import scene
d.text((10, y), 'Mock scene (not a map edit): limb + vine_r4 wire vine at branch_cable, hatch, stump; ForestBKG_v2 with steel clamps. 2x NES px.', fill=(255, 255, 255, 255))
sc = scene.scene(0); o.alpha_composite(sc, (10, y + 16))
bg0 = Image.open(trees.BKG).convert('RGBA').crop((190, 84, 340, 118)); bg1, _ = trees.edited_bkg(); bg1 = bg1.crop((190, 84, 340, 118))
put(bg0, 520, y + 20, 'ForestBKG_v2 before (4x of the file)'); put(bg1, 520, y + 190, 'after: steel clamps, a dim light on every second clamp')
o = o.crop((0, 0, 1760, y + 16 + 330))
o.convert('RGB').save(os.path.join(trees.OUT, 'trees_before_after_4x.png')); print(o.size)
