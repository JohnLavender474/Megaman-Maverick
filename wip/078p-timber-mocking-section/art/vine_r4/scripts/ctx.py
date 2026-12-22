"""Stage context for the sheets and the preview (NOT vine art): the mud wall and the trunk cut from the room13
render, and a drawn branch in the trunk's colors. The stage has no branch art yet; this one is a stand-in."""
import os
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.abspath(os.path.join(HERE, '..'))
def room():
    r = Image.open(os.path.join(OUT, '..', '..', 'before', 'room13.png')).convert('RGBA')
    return r.resize((r.width // 2, r.height // 2), Image.NEAREST)
def ctx_tiles():
    r = room()
    return r.crop((0, 16, 48, 16 + 176)), r.crop((7 * 16, 32, 10 * 16, 32 + 176))   # mud wall + root column, big trunk
LIGHT, DARK, BLACK = (195, 113, 0, 255), (121, 65, 0, 255), (0, 0, 0, 255)   # the trunk's colors in the render
def branch(w, end_l=False, end_r=True):
    """a horizontal branch, 16 NES px thick (1 tile), w px long; a tapered broken end on request."""
    im = Image.new('RGBA', (w, 16), (0, 0, 0, 0))
    for x in range(w):
        for y in range(16):
            c = LIGHT if y < 10 else DARK
            if y in (0, 15): c = BLACK
            # bark grain: dark dashes that run along the branch, lighter flecks in the shadow side
            if 1 <= y < 10 and (x * 3 + y * 7) % 23 < 6 and y % 3 == 1: c = DARK
            if y == 9 and (x + 2) % 5 < 3: c = DARK
            if 10 <= y < 15 and (x * 5 + y * 3) % 29 < 4 and y % 2 == 0: c = LIGHT
            if 3 <= y <= 12 and (x * 7 + y * 11) % 61 == 0: c = BLACK
            im.putpixel((x, y), c)
    def taper(xs):
        for i, x in enumerate(xs):
            cut = [7, 5, 3, 2, 1, 0][i] if i < 6 else 0
            for y in range(16):
                if y < cut or y > 15 - cut: im.putpixel((x, y), (0, 0, 0, 0))
                elif y in (cut, 15 - cut) or i == 0: im.putpixel((x, y), BLACK)
    if end_r: taper(range(w - 1, w - 7, -1))
    if end_l: taper(range(0, 6))
    return im
