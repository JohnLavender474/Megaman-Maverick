"""The GIFs of structures_v3: the mud beside the game's water, and each mockup room with its ambient animation.
One shared palette per GIF; a 2.4 s loop of 24 frames at 0.1 s (the water's and the mud's frame time in Water.kt).

Nothing moves through space here: Mega Man, the enemies and the Mother keep their place, so no physics is involved
and utils/gameplay_gif (the repo's real-physics tool for moving characters) is not needed. What animates, and from
which real data:
  mud, water      4 frames x 0.1 s, AnimationDef(2, 2, 0.1f) in Water.kt (the mud reuses it)
  generator meter 4 steps x 0.6 s (the .tsx <animation> of gen_tl / gen_tr / gen_tr_up)
  cable vine      vine_r4 idle, 4 frames: 1.5, 0.2, 0.2, 0.3 s in vine_notes.md. APPROXIMATION: the hold is 1.7 s here
                  (2.4 s in all) so that the loop closes; all segments share one clock, as its breeze rule says
  the Mother      mother_r2 mother_perch_idle, 2 frames x 0.3 s (manifest.json). No separate nest bob exists in
                  mother_r2; the great nest stands still
python3 gifs.py -> ../gifs/*.gif"""
import os, sys
sys.dont_write_bytecode = True
from scene import *
import rooms, sheets

STEP = 100; N = LOOP_MS // STEP


def save_gif(frames, path, scale):
    frames = [f.convert('RGB') for f in frames]
    cols = set()
    for f in frames: cols |= {c for _, c in f.getcolors(1 << 20)}
    assert len(cols) <= 256, len(cols)
    pal = sorted(cols); flat = [v for c in pal for v in c] + [0] * (768 - 3 * len(pal))
    pim = Image.new('P', (1, 1)); pim.putpalette(flat)
    out = []
    for f in frames:
        q = f.quantize(palette=pim, dither=Image.Dither.NONE)
        out.append(q.resize((q.width * scale, q.height * scale), Image.NEAREST))
    # an explicit `palette` makes Pillow write it once as the global color table and no local tables (as utils/gameplay_gif/gifkit/render.py does)
    out[0].save(path, save_all=True, append_images=out[1:], duration=STEP, loop=0, optimize=False, palette=bytes(flat))
    return len(pal)


def main():
    os.makedirs(os.path.join(OUT, 'gifs'), exist_ok=True)
    n = save_gif([sheets.liquid_scene(i * STEP).flat() for i in range(N)], os.path.join(OUT, 'gifs', 'mud_vs_water.gif'), 3)
    print('mud_vs_water.gif', n, 'colors')
    for fn in rooms.ROOMS:
        fr = [fn(i * STEP) for i in range(N)]
        n = save_gif([r.flat() for r in fr], os.path.join(OUT, 'gifs', fr[0].name + '.gif'), 2)
        print(fr[0].name + '.gif', n, 'colors')


if __name__ == '__main__': main()
