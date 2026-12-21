"""Animated previews of the four screens: 8 frames, 2x, ONE exact shared palette per GIF (no dither).
Approximations: only the tile animations run (light strips blink, the belt and the saw turn, the flume flows,
screens update); sprites stay on one frame."""
from screens import *


def gif(name, fn, n=8, ms=140):
    frames = []
    for f in range(n):
        im = fn(f); flat = Image.new('RGBA', im.size, (0, 0, 0, 255)); flat.alpha_composite(im)
        frames.append(up(flat, 2).convert('RGB'))
    cols = sorted({c for fr in frames for c in set(fr.getdata())})
    assert len(cols) <= 256, len(cols)
    idx = {c: i for i, c in enumerate(cols)}; flat_pal = [v for c in cols for v in c] + [0] * (768 - 3 * len(cols))
    q = []
    for fr in frames:
        p = Image.new('P', fr.size); p.putpalette(flat_pal); p.putdata([idx[c] for c in fr.getdata()]); q.append(p)
    q[0].save(os.path.join(OUT, name + '_anim.gif'), save_all=True, append_images=q[1:], duration=ms, loop=0, optimize=False, disposal=1)
    print(name, len(cols), 'colors')


if __name__ == '__main__':
    for n, fn in SCREENS: gif(n, fn)
