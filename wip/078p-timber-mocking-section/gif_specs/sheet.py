"""Contact sheet of a GIF: every Nth frame, scaled down, with the frame time. Usage: sheet.py <gif> <every> <out>"""
import sys

from PIL import Image, ImageDraw, ImageSequence

gif, every, out = sys.argv[1], int(sys.argv[2]), sys.argv[3]
scale = float(sys.argv[4]) if len(sys.argv) > 4 else 0.5
fr = [f.convert('RGB') for f in ImageSequence.Iterator(Image.open(gif))]
pick = list(range(0, len(fr), every))
w, h = int(fr[0].width * scale), int(fr[0].height * scale)
cols = 4
rows = (len(pick) + cols - 1) // cols
sheet = Image.new('RGB', (cols * w, rows * (h + 14)), (40, 40, 40))
d = ImageDraw.Draw(sheet)
for k, i in enumerate(pick):
    x, y = (k % cols) * w, (k // cols) * (h + 14)
    sheet.paste(fr[i].resize((w, h), Image.NEAREST), (x, y + 14))
    d.text((x + 2, y), f'{i / 25:.2f}s', fill=(255, 255, 0))
sheet.save(out)
print(len(fr), 'frames ->', out)
