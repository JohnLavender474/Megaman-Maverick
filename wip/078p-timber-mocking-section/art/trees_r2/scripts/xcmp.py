"""Critique view: candidate palettes for the decorative cords, in the mock scene (upper left part) at 2x and 1x of
game scale. The scene is rebuilt in a temp dir per candidate; nothing in this folder's art files changes.
python3 xcmp.py <out.png>"""
import sys, os, subprocess, tempfile
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__))
CANDS = [('A 005800/004058 + 0000BC/004058', '005800,004058,0000BC,004058'),
         ('B 007800/005800 + 0000FC/0000BC', '007800,005800,0000FC,0000BC'),
         ('C 007800/005800 + 0000BC/004058', '007800,005800,0000BC,004058'),
         ('D 006800/004058 + 0000BC/004058', '006800,004058,0000BC,004058'),
         ('E 007800/004058 + 4428BC/0000BC', '007800,004058,4428BC,0000BC')]
code = '''
import sys, os; sys.path.insert(0, %r)
import trees
trees.OUT = sys.argv[1]
trees.main()
import scene
scene.scene(0).convert('RGB').save(os.path.join(sys.argv[1], 's.png'))
''' % HERE
box = (0, 0, 12 * 32, 8 * 32)
o = Image.new('RGB', (len(CANDS) * (box[2] + 8), box[3] * 2 + box[3] // 1 + 30), (40, 0, 40)); d = ImageDraw.Draw(o)
for i, (lab, pal) in enumerate(CANDS):
    with tempfile.TemporaryDirectory() as td:
        subprocess.run([sys.executable, '-c', code, td], check=True, env=dict(os.environ, DECO=pal), stdout=subprocess.DEVNULL)
        im = Image.open(os.path.join(td, 's.png')).crop(box)
    x = i * (box[2] + 8)
    o.paste(im, (x, 16)); d.text((x + 2, 2), lab, fill=(255, 255, 255))
    o.paste(im.crop((64, 0, 64 + 192, 128 + 32)).resize((384, 320), Image.NEAREST), (x, 16 + box[3] + 8))
o.save(sys.argv[1]); print(o.size)
