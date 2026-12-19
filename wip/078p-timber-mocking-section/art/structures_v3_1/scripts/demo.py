"""demo.py out.png scale 'row;row;...'  -> the named tiles laid as a grid on black ('.' = empty). A quick look."""
import sys
sys.dont_write_bytecode = True
import kit3 as K
from PIL import Image
def grid(text, s=5, bg=(0, 0, 0, 255)):
    rows = [r.split() for r in text.strip().split(';')]
    w = max(len(r) for r in rows)
    im = Image.new('RGBA', (w * 16, len(rows) * 16), bg)
    for j, r in enumerate(rows):
        for i, nm in enumerate(r):
            if nm != '.': im.alpha_composite(K.T(nm), (i * 16, j * 16))
    return im.resize((im.width * s, im.height * s), Image.NEAREST)
if __name__ == '__main__':
    grid(sys.argv[3], int(sys.argv[2])).convert('RGB').save(sys.argv[1])
