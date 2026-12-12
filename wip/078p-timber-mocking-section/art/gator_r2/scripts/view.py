"""Study view: python3 view.py out.png key:frame ... (frames at 8x on the mud color, no grid)."""
import sys
from build import *
F = frames(ANIMS); F.update(frames(OVER))
names = sys.argv[2:]
ims = [F[n.split(':')[0]][int(n.split(':')[1]) - 1] for n in names]
S = 8; cols = int(os.environ.get('COLS', 2))
w = max(i.width for i in ims); h = max(i.height for i in ims)
sh = Image.new('RGBA', (cols * (w * S + 4) + 4, ((len(ims) + cols - 1) // cols) * (h * S + 4) + 4), (40, 44, 60, 255))
for i, im in enumerate(ims):
    x = 4 + (i % cols) * (w * S + 4); y = 4 + (i // cols) * (h * S + 4)
    ImageDraw.Draw(sh).rectangle([x, y, x + w * S - 1, y + h * S - 1], fill=(80, 48, 0, 255))
    sh.alpha_composite(up(im, S), (x, y))
sh.save(sys.argv[1])
