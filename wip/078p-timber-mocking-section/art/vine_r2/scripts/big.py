"""Close-up critique: idle frame 0 of each piece at 14x in a row, plus the first 5 demo segments at 9x. usage big.py <name> [state frame]"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image
import vine as V
st = sys.argv[2] if len(sys.argv) > 2 else 'idle'; f = int(sys.argv[3]) if len(sys.argv) > 3 else 0
row = Image.new('RGBA', (len(V.ALL) * 18 + 2, 20), (40, 40, 56, 255))
for i, n in enumerate(V.ALL):
    bg = Image.new('RGBA', (16, 16), (0, 0, 0, 255)); bg.alpha_composite(V.frames(n, st)[f]); row.paste(bg, (2 + i * 18, 2))
row = row.resize((row.width * 14, row.height * 14), Image.NEAREST)
row.save(os.path.join(V.OUT, 'passes', sys.argv[1] + '_big.png'))
