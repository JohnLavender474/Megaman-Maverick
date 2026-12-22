"""Quick look: the kit at 3x with ids, Ansimuz's pipe_forest tiles on top at the same scale.  python3 preview.py out.png [first [last]]"""
import sys
sys.dont_write_bytecode = True
import kit3 as K
from PIL import Image, ImageDraw
px = K.px
def main(out, a=0, b=None):
    T = K.TILES[a:b]; s = 3; cols = 16; cw, ch = 16 * s + 6, 16 * s + 14
    rows = (len(T) + cols - 1) // cols
    im = Image.new('RGB', (cols * cw + 8, rows * ch + 16 * 3 * s + 30), (70, 20, 70)); d = ImageDraw.Draw(im)
    ref = px._sheet('pipe_forest.png'); bg = Image.new('RGBA', ref.size, (0, 0, 0, 255)); bg.alpha_composite(ref)
    im.paste(bg.resize((ref.width * s, ref.height * s), Image.NEAREST).convert('RGB'), (4, 4))
    y0 = 16 * 3 * s + 16
    for i, t in enumerate(T):
        x, y = 4 + (i % cols) * cw, y0 + (i // cols) * ch
        c = Image.new('RGBA', (16, 16), (110, 30, 110, 255)); c.alpha_composite(t['im'])
        im.paste(c.resize((16 * s, 16 * s), Image.NEAREST).convert('RGB'), (x, y)); d.text((x, y + 16 * s), '%d %s' % (a + i, t['name'][:7]), fill=(230, 230, 120))
    im.save(out)
if __name__ == '__main__':
    main(sys.argv[1], int(sys.argv[2]) if len(sys.argv) > 2 else 0, int(sys.argv[3]) if len(sys.argv) > 3 else None)
