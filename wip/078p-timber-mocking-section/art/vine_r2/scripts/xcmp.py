"""Accent color comparison: the 10-segment vine at 4x on the room backdrop for several NES colors. usage: xcmp.py <name> HEX..."""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image
out = []
for hx in sys.argv[2:]:
    os.environ['VINE_X'] = hx
    for m in ('vine', 'pieces', 'sheet'): sys.modules.pop(m, None)
    import vine as V, sheet
    wall, trunk = sheet.ctx_tiles()
    col = V.column(V.DEMO, lambda i, n: V.frames(n, 'idle')[0])
    a = Image.new('RGBA', (48 * 3 + 8, 160), (0, 0, 0, 255))
    a.alpha_composite(col, (16, 0)); a.alpha_composite(wall.crop((0, 0, 48, 160)), (52, 0)); a.alpha_composite(col, (68, 0))
    a.alpha_composite(trunk.crop((0, 0, 48, 160)), (104, 0)); a.alpha_composite(col, (120, 0))
    out.append(a)
w = Image.new('RGB', (sum(o.width for o in out) * 4, 640))
x = 0
for o in out: w.paste(o.resize((o.width * 4, 640), Image.NEAREST).convert('RGB'), (x, 0)); x += o.width * 4
w.save(os.path.join(V.OUT, 'passes', sys.argv[1] + '_xcmp.png'))
