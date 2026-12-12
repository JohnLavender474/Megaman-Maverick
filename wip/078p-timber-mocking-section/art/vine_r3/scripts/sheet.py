"""4x contact sheet with labels. usage: sheet.py [pass-name]"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image, ImageDraw
import vine as V

REPO = os.path.abspath(os.path.join(V.OUT, '..', '..', '..', '..'))
SC = 4
def ctx_tiles():
    """stage context at NES px: the mud wall and a trunk from the room13 render (32 px tiles -> 16 NES px)."""
    r = Image.open(os.path.join(V.OUT, '..', '..', 'before', 'room13.png')).convert('RGBA')
    r = r.resize((r.width // 2, r.height // 2), Image.NEAREST)
    wall = r.crop((0, 16, 48, 16 + 176))        # mud wall + root column, x 0-3 tiles
    trunk = r.crop((7 * 16, 32, 10 * 16, 32 + 176)) # big trunk
    return wall, trunk
def build():
    V.export()
    states = list(V.STATES) + ['spark']
    pad = 6; lab = 10
    cols = sum(len(V.durs(s)) for s in states)
    wcell = V.W + 2
    left_w = 410
    sheet_w = left_w + 40 + cols * wcell + len(states) * pad + pad
    sheet_h = 30 + len(V.ALL) * 22 + 22
    sh = Image.new('RGBA', (sheet_w, sheet_h), (0, 0, 0, 255))
    wall, trunk = ctx_tiles()
    col = V.column(V.DEMO, lambda i, n: V.frames(n, 'idle')[0])
    # three 10-segment columns: on black, on the mud wall, on the trunk
    x = pad
    sh.alpha_composite(col, (x + 16, 30)); x += 48 + pad
    sh.alpha_composite(wall.crop((0, 0, 48, 160)), (x, 30)); sh.alpha_composite(col, (x + 16, 30)); x += 48 + pad
    sh.alpha_composite(trunk.crop((0, 0, 48, 160)), (x, 30)); sh.alpha_composite(col, (x + 16, 30)); x += 48 + pad
    # rounds 1 and 2 and the old SMB vine for comparison
    for r in ('vine_r1', 'vine_r2'):
        old = Image.open(os.path.join(V.OUT, '..', r, '1x', 'vine_10_segments.png')).convert('RGBA')
        sh.alpha_composite(old, (x, 30)); x += 16 + pad
    smb = Image.open(os.path.join(REPO, 'assets/sprites/sprite_sheets/SMB3_Specials.png')).convert('RGBA').crop((1, 1, 17, 17))
    for i in range(10): sh.alpha_composite(smb, (x, 30 + i * 16))
    x += 16 + pad
    # a random-order column (seam test) and the rustled look as a column
    import random
    rnd = random.Random(7)
    mids = [rnd.choice(V.ORDER_MID) for _ in range(8)]
    sh.alpha_composite(V.column(['top'] + mids + ['bot'], lambda i, n: V.frames(n, 'idle')[0]), (x, 30)); x += 16 + pad
    sh.alpha_composite(V.column(V.DEMO, lambda i, n: V.frames(n, 'rustled')[1]), (x, 30)); x += 16 + pad
    # the wall plugs: a wall tile at the side, the vine below
    wt = wall.crop((16, 32, 32, 48))
    for nm, wx in (('top_wall_l', 0), ('top_wall_r', 32)):
        sh.alpha_composite(wt, (x + wx, 30)); sh.alpha_composite(wt, (x + wx, 46))
        sh.alpha_composite(V.column([nm, 'm4', 'm2', 'bot'], lambda i, n: V.frames(n, 'idle')[0]), (x + 16, 30))
        x += 48 + pad
    # strips
    x0 = left_w + 40
    big = sh.resize((sheet_w * SC, sheet_h * SC), Image.NEAREST)
    d = ImageDraw.Draw(big)
    def text(x, y, s, c=(248, 248, 248)): d.text((x * SC, y * SC), s, fill=c)
    text(pad, 2, '10 segments, no-repeat order:'); text(pad, 12, ' '.join(V.DEMO), (188, 188, 188))
    text(pad, 21, 'on black / on mud wall / on trunk / round 1 / round 2 / old SMB vine / random order / all rustled[1] / wall plugs (left, right)', (188, 188, 188))
    y = 30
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
