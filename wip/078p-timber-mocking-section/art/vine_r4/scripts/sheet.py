"""4x contact sheet with labels. usage: sheet.py [pass-name]"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image, ImageDraw
import vine as V

REPO = os.path.abspath(os.path.join(V.OUT, '..', '..', '..', '..'))
SC = 4
import ctx
ctx_tiles = ctx.ctx_tiles
def build():
    V.export()
    states = list(V.STATES) + ['spark']
    pad = 6; lab = 10
    cols = sum(len(V.durs(s)) for s in states)
    wcell = V.W + 2
    left_w = 440
    sheet_w = left_w + 40 + cols * wcell + len(states) * pad + pad
    Y = 46                         # the columns hang under a drawn branch on row 30-45 (the branch is not vine art)
    sheet_h = Y + len(V.ALL) * 22 + 22
    sh = Image.new('RGBA', (sheet_w, sheet_h), (0, 0, 0, 255))
    wall, trunk = ctx_tiles()
    col = V.column(V.DEMO, lambda i, n: V.frames(n, 'idle')[0])
    grip = V.frames('top_grip', 'idle')[0]
    def hang(x, c, back=None, g=True):
        if back: sh.alpha_composite(back, (x, Y - 16))
        sh.alpha_composite(ctx.branch(48, end_l=True, end_r=True), (x, Y - 16))
        if g: sh.alpha_composite(grip, (x + 16, Y - 16))
        sh.alpha_composite(c, (x + 16, Y))
    # three 10-segment columns: on black, on the mud wall, on the trunk
    x = pad
    hang(x, col); x += 48 + pad
    hang(x, col, wall.crop((0, 0, 48, 176))); x += 48 + pad
    hang(x, col, trunk.crop((0, 0, 48, 176))); x += 48 + pad
    # round 3 and the old SMB vine for comparison
    old = Image.open(os.path.join(V.OUT, '..', 'vine_r3', '1x', 'vine_10_segments.png')).convert('RGBA')
    sh.alpha_composite(old, (x, Y)); x += 16 + pad
    smb = Image.open(os.path.join(REPO, 'assets/sprites/sprite_sheets/SMB3_Specials.png')).convert('RGBA').crop((1, 1, 17, 17))
    for i in range(10): sh.alpha_composite(smb, (x, Y + i * 16))
    x += 16 + pad
    # a random-order column (seam test, without the grip overlay) and the rustled look as a column
    import random
    rnd = random.Random(7)
    mids = [rnd.choice(V.ORDER_MID) for _ in range(8)]
    hang(x - 8, V.column(['top'] + mids + ['bot'], lambda i, n: V.frames(n, 'idle')[0]), g=False); x += 40 + pad
    hang(x - 8, V.column(V.DEMO, lambda i, n: V.frames(n, 'rustled')[1])); x += 40 + pad
    # the wall tops: the mud wall at the left, the trunk at the right; a short vine with the plug below
    for nm, wx, back in (('top_wall_l', 0, wall.crop((16, 32, 32, 128))), ('top_wall_r', 32, trunk.crop((4, 0, 20, 96)))):
        sh.alpha_composite(back, (x + wx, Y - 16))
        sh.alpha_composite(V.column([nm, 'm4', 'm2', 'bot'], lambda i, n: V.frames(n, 'idle')[0]), (x + 16, Y))
        x += 48 + pad
    assert x <= left_w + 6, x
    # strips
    x0 = left_w + 40
    big = sh.resize((sheet_w * SC, sheet_h * SC), Image.NEAREST)
    d = ImageDraw.Draw(big)
    def text(x, y, s, c=(248, 248, 248)): d.text((x * SC, y * SC), s, fill=c)
    text(pad, 2, '10 segments, no-repeat order:'); text(pad, 12, ' '.join(V.DEMO), (188, 188, 188))
    text(pad, 21, 'on black / on mud wall / on trunk (branch drawn for context, with top_grip) / round 3 / old SMB vine / random order, no top_grip / all rustled[1] / top_wall_l on the mud wall, top_wall_r on the trunk', (188, 188, 188))
    y = Y - 16
    for n in V.ALL:
        text(x0 - 34, y + 4, n)
        x = x0
        for s in states:
            if s == 'spark' and n != 'bot': continue
            fs = V.frames(n, s)
            for i, f in enumerate(fs):
                big.paste((40, 40, 56, 255), (x * SC - 2, y * SC - 2, (x + 16) * SC + 2, (y + 16) * SC + 2))
                bg = Image.new('RGBA', (16, 16), (0, 0, 0, 255)); bg.alpha_composite(f)
                big.paste(bg.resize((16 * SC, 16 * SC), Image.NEAREST), (x * SC, y * SC))
                x += wcell
            x += pad
        y += 16 + 6
    x = x0
    for s in states:
        text(x, 4, s); text(x, 14, ' '.join(('%g' % t) for t in V.durs(s)), (188, 188, 188))
        x += len(V.durs(s)) * wcell + pad
    text(x0, y + 2, 'frame 16x16 NES px (drawn on 1 tile = 32 game px). durations in s. colors: ' + ' '.join(sorted({'%02X%02X%02X' % c[:3] for c in V.COL.values() if c})) + '. spark: bot only, one-shot, art only. brushed_r = hit from the left; brushed_l = hit from the right (do not flip)', (188, 188, 188))
    name = sys.argv[1] if len(sys.argv) > 1 else None
    big.save(os.path.join(V.OUT, 'vine_contact_sheet_4x.png'))
    if name:
        os.makedirs(os.path.join(V.OUT, 'passes'), exist_ok=True)
        big.save(os.path.join(V.OUT, 'passes', name + '.png'))
if __name__ == '__main__':
    build()
