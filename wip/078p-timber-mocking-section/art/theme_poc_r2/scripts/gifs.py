"""Short GIFs of each screen (8 frames, one shared palette each): light strips blink, belts move, the saw and the
turbine turn, water runs, screens update."""
from screens import *
for n, fn in SCREENS:
    fr = []
    for f in range(8):
        im = fn(f); flat = Image.new('RGBA', im.size, (0, 0, 0, 255)); flat.alpha_composite(im); fr.append(up(flat, 2).convert('RGB'))
    cols = sorted({c for f in fr for c in set(f.getdata())})
    assert len(cols) <= 256, len(cols)
    idx = {c: i for i, c in enumerate(cols)}
    flatpal = [v for c in cols for v in c] + [0] * (768 - 3 * len(cols))
    q = []
    for f in fr:
        p = Image.new('P', f.size); p.putpalette(flatpal); p.putdata([idx[c] for c in f.getdata()]); q.append(p)
    q[0].save(os.path.join(OUT, n + '_anim.gif'), save_all=True, append_images=q[1:], duration=130, loop=0, optimize=False)
    # verify the palette kept every color exactly
    for a, b in zip(fr, q): assert a.tobytes() == b.convert('RGB').tobytes(), n
    print(n, 'gif ok')
