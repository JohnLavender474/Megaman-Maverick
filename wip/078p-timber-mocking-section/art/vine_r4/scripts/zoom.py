"""Critique view: usage zoom.py <pass-name>. Left: the 10-segment column at 5x on black, wall, trunk.
Right: every piece, selected frames at 8x."""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image
import vine as V, sheet
def up(im, s): return im.resize((im.width * s, im.height * s), Image.NEAREST)
def build(name):
    wall, trunk = sheet.ctx_tiles()
    col = V.column(V.DEMO, lambda i, n: V.frames(n, 'idle')[0])
    a = Image.new('RGBA', (48 * 3 + 20, 160), (0, 0, 0, 255))
    a.alpha_composite(col, (16, 0)); a.alpha_composite(wall.crop((0, 0, 48, 160)), (52, 0)); a.alpha_composite(col, (68, 0))
    a.alpha_composite(trunk.crop((0, 0, 48, 160)), (104, 0)); a.alpha_composite(col, (120, 0))
    a = up(a, 5)
    sel = [('idle', 0), ('idle', 1), ('idle', 2), ('brushed_r', 0), ('brushed_r', 1), ('brushed_r', 2), ('rustled', 0), ('rustled', 1), ('rustled', 2), ('settle', 0), ('settle', 1)]
    b = Image.new('RGBA', (len(sel) * 18 + 2, len(V.ALL) * 18 + 2), (40, 40, 56, 255))
    for j, n in enumerate(V.ALL):
        for i, (s, f) in enumerate(sel):
            bg = Image.new('RGBA', (16, 16), (0, 0, 0, 255)); bg.alpha_composite(V.frames(n, s)[f]); b.paste(bg, (2 + i * 18, 2 + j * 18))
    b = up(b, 6)
    out = Image.new('RGBA', (a.width + b.width + 10, max(a.height, b.height)), (20, 20, 28, 255))
    out.paste(a, (0, 0)); out.paste(b, (a.width + 10, 0))
    out.save(os.path.join(V.OUT, 'passes', name + '_zoom.png'))
if __name__ == '__main__': build(sys.argv[1])
