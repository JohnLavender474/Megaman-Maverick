"""Short loops at 2x: the mill (wheel, saw, water, lantern, lamps) and the village (lamps, lantern, water)."""
from px import *
import village, mill

def save(frames, name, ms):
    frames = [f.resize((512, 448), Image.NEAREST).convert('RGB') for f in frames]
    cols = []
    for f in frames:
        for n, c in f.getcolors(100000):
            if c not in cols:
                cols.append(c)
    assert len(cols) <= 256
    pal = Image.new('P', (1, 1)); flat = []
    for c in cols: flat += list(c)
    flat += [0] * (768 - len(flat)); pal.putpalette(flat)
    q = [f.quantize(palette=pal, dither=Image.Dither.NONE) for f in frames]
    for f in q: f.putpalette(flat)
    q[0].save(os.path.join(OUT, name), save_all=True, append_images=q[1:], duration=ms, loop=0, optimize=False, disposal=1,
              palette=bytes(flat))

save([mill.build(step=s).im for s in range(8)], 'mill_anim.gif', 110)
save([village.build(light_step=s // 2, lantern_f=[0, 0, 1, 0, 2, 0, 0, 1][s], phase=-s * 2).im for s in range(8)], 'village_anim.gif', 150)
