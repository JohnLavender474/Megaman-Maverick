"""Close-up critique: one frame of each piece at 12x in a row on the stage's dark forest color, plus the same row
at 1x and 2x. usage big.py <name> [state frame]"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image
import vine as V
st = sys.argv[2] if len(sys.argv) > 2 else 'idle'; f = int(sys.argv[3]) if len(sys.argv) > 3 else 0
row = Image.new('RGBA', (len(V.ALL) * 18 + 2, 20), (40, 40, 56, 255))
for i, n in enumerate(V.ALL):
    bg = Image.new('RGBA', (16, 16), (0, 0, 0, 255)); bg.alpha_composite(V.frames(n, st)[f]); row.paste(bg, (2 + i * 18, 2))
big = row.resize((row.width * 12, row.height * 12), Image.NEAREST)
out = Image.new('RGBA', (big.width, big.height + 50), (0, 0, 0, 255))
out.paste(big, (0, 0)); out.paste(row, (4, big.height + 4)); out.paste(row.resize((row.width * 2, row.height * 2), Image.NEAREST), (row.width + 12, big.height + 4))
os.makedirs(os.path.join(V.OUT, 'passes'), exist_ok=True)
out.save(os.path.join(V.OUT, 'passes', sys.argv[1] + '_big.png'))
