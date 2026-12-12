"""Style tile sheet: every new piece alone, at 4x, with labels (labels are review text, not art)."""
from kit import *
from PIL import ImageDraw

BG = h('004058')
cv = Cv(400, 300, BG)
labels = []


def lab(x, y, s):
    labels.append((x, y, s))


# row 1: tree fittings
trunk(cv, 8, 14, 62, 32, seed=11, roots=False); bark_door(cv, 16, 26, 'closed'); lab(4, 64, 'bark door closed 16x22')
trunk(cv, 60, 14, 62, 32, seed=11, roots=False); bark_door(cv, 70, 26, 'open', lights=0b101); lab(56, 64, 'open: panel + leaf')
for n, l in enumerate((0b111, 0b011, 0b110)):
    bark_door(cv, 112 + n * 30, 26, 'open', lights=l)
lab(100, 64, 'light steps (no trunk)')
brass_tag(cv, 196, 20, '07'); brass_tag(cv, 196, 34, '12'); brass_tag(cv, 196, 48, '24'); lab(190, 64, 'brass tags')
cable_tray_v(cv, 226, 14, 48); lab(216, 64, 'tray v 8x16')
cable_tray_h(cv, 246, 22, 48); tray_elbow(cv, 246, 40); clasp_v(cv, 264, 42); lab(244, 64, 'tray h, elbow, clasp')
trellis(cv, 316, 16, 48); lab(300, 64, 'trellis 16x48')
birdhouse(cv, 350, 14, eye=True, light=True); lab(346, 64, 'birdhouse box')
# row 2: vine bracket, flume
limb(cv, 4, 40 + 76, 82, 12, cap='r')
vine_bracket(cv, 12, 94); vine(cv, 12, 110, 1, plug=True); lab(4, 146, 'limb + vine bracket/pulley\n(vine_r4 below, unchanged)')
flume_seg(cv, 60, 84, 64); lab(60, 106, 'flume 32 px tile x2')
flume_seg(cv, 136, 92, 16, cleat=False, x_origin=135); flume_chute(cv, 152, 84, 8); flume_seg(cv, 168, 84, 16, cleat=False, x_origin=167)
lab(136, 114, 'chute (8 px drop)')
flume_log(cv, 66, 118); lab(60, 128, 'log (rides in the water)')
trestle(cv, 196, 84, 48); lab(192, 134, 'trestle')
pulley_block(cv, 232, 84); rope(cv, 236, 96, 12); hook(cv, 234, 108); rope_h(cv, 248, 90, 16)
plank_bundle(cv, 248, 100, 24); lab(228, 118, 'pulley block, rope,\nhook, plank bundle')
for f in range(3):
    lantern(cv, 286 + f * 12, 86, f)
lantern_post(cv, 330, 82, 46, 0); lab(282, 100, 'lantern f0-f2'); lab(322, 130, 'post')
sign(cv, 358, 86, 'MILL', arrow=0); sign(cv, 358, 102, 'YARD', arrow=1); lab(358, 118, 'signs')
# row 3: yard
lumber_stack(cv, 6, 168, cols=3, rows=5); lab(4, 208, 'lumber stack')
sawhorse(cv, 56, 186, 26); lab(54, 208, 'sawhorse')
stump(cv, 92, 188, 18, 12, 'sapling'); stump(cv, 118, 188, 20, 12, 'planter'); stump(cv, 146, 188, 18, 12, 'plain')
lab(90, 208, 'stumps: sapling, planter, plain')
machine_panel(cv, 176, 166, 5, 1); lab(172, 208, 'machine panel')
saw_blade(cv, 236, 186, 22, 0.0, 12); lab(214, 212, 'saw blade')
saw_blade(cv, 292, 190, 22, 0.0, 12); cv.rect(266, 191, 54, 22, BG); saw_guard(cv, 292, 187, 25); cv.hl(264, 190, 58, K)
lab(268, 196, 'blade behind guard')
saw_guard(cv, 356, 190, 25); lab(332, 196, 'saw guard')
# row 4: water wheel frames
for f in range(4):
    water_wheel(cv, 36 + f * 64, 256, 28, 0.1 + f * (2 * math.pi / 16) / 4)
lab(4, 288, 'water wheel: 4 frames (1/4 of a paddle pitch each; loops)')
boardwalk(cv, 264, 328, 234); lab(264, 244, 'boardwalk')
x = 264
for st in range(3):
    pass
grass_ground(cv, 264, 328, 254, 16); lab(264, 272, 'village ground lip')
yard_ground(cv, 336, 396, 254, 16); lab(336, 272, 'yard ground lip')

S = 4
big = cv.im.resize((cv.w * S, cv.h * S), Image.NEAREST)
d = ImageDraw.Draw(big)
for (x, y, s) in labels:
    d.text((x * S, y * S + 2), s, fill=(252, 252, 252, 255))
big.save(os.path.join(OUT, 'style_tiles_4x.png'))
cv.im.save(os.path.join(OUT, 'style_tiles_1x.png'))
