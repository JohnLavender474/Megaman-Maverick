"""Color comparison (critique only): the first 6 demo segments + bot for several cord B / shine candidates, on the
dark forest, the mud wall and the trunk of room13, at 1x (top strip) and 4x. usage: xcmp.py <pass-name>"""
import os, sys, subprocess, json
HERE = os.path.dirname(os.path.abspath(__file__))
CANDS = [('teal/white', 'F8F8F8', '004058,008888,F8F8F8'), ('cyan', 'F8F8F8', '008888,00E8D8,F8F8F8'), ('blue', 'F8F8F8', '0000BC,0058F8,F8F8F8'),
         ('black rubber', 'F8F8F8', '000000,7C7C7C,F8F8F8'), ('grey', 'F8F8F8', '7C7C7C,BCBCBC,F8F8F8'), ('teal/cyan shine', 'B8F8B8', '004058,008888,00E8D8'),
         ('seagreen', 'F8F8F8', '004058,00A844,F8F8F8'), ('slate', 'F8F8F8', '004058,6888FC,F8F8F8')]
if len(sys.argv) > 2 and sys.argv[1] == '--one':
    sys.path.insert(0, HERE)
    import vine as V
    V.column(['top', 'm1', 'm3', 'm2', 'm5', 'm4', 'bot'], lambda i, n: V.frames(n, 'idle')[0]).save(sys.argv[2]); sys.exit()
from PIL import Image, ImageDraw
OUT = os.path.abspath(os.path.join(HERE, '..'))
r = Image.open(os.path.join(OUT, '..', '..', 'before', 'room13.png')).convert('RGBA'); r = r.resize((r.width // 2, r.height // 2), Image.NEAREST)
bgs = [Image.new('RGBA', (20, 112), (0, 0, 0, 255)), r.crop((66, 16, 86, 128)), r.crop((14, 16, 34, 128)), r.crop((7 * 16 + 14, 32, 7 * 16 + 34, 144))]
cols = []
for name, a, b in CANDS:
    tmp = os.path.join(OUT, 'passes', '_x.png')
    subprocess.check_call([sys.executable, os.path.abspath(__file__), '--one', tmp], env=dict(os.environ, VINE_A=a, VINE_B=b))
    cols.append((name, Image.open(tmp).convert('RGBA'))); os.remove(tmp)
w = len(bgs) * 22 + 6
sh = Image.new('RGBA', (w * len(cols), 112), (30, 30, 40, 255))
for i, (name, c) in enumerate(cols):
    for j, b in enumerate(bgs):
        sh.paste(b, (i * w + j * 22, 0)); sh.alpha_composite(c, (i * w + j * 22 + 2, 0))
big = sh.resize((sh.width * 4, sh.height * 4), Image.NEAREST)
out = Image.new('RGBA', (big.width, big.height + 112 + 24), (30, 30, 40, 255))
out.paste(sh, (0, 0)); out.paste(big, (0, 112 + 24))
d = ImageDraw.Draw(out)
for i, (name, c) in enumerate(cols): d.text((i * w * 4 + 4, 112 + 8), name, fill=(248, 248, 248))
out.save(os.path.join(OUT, 'passes', sys.argv[1] + '_xcmp.png'))
