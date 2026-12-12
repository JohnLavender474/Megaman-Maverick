"""Deliverable renders and the preview GIFs of round 2. python3 preview.py
  ../renders/room13_before.png (original art), room13_r1.png (round 1 stand-in), room13_after.png (round 2 stand-in:
      variant rule + the EXTRA limbs/vines of render_room.py), room13_after_edits_only.png (1:1 tileset swap only)
  ../trees_room13_preview.gif  room13, game scale, 4800 ms loop, a frame at every light change
  ../trees_scene_mock.png      the mock scene at 2x (t = 0)
  ../trees_scene_preview.gif   the mock scene at 2x, 20 fps, 4800 ms loop: lights + Mega Man on the wire vine

Mega Man in the scene GIF: motion is choreographed here (no simulated input). From the game code (as vine_r4's
preview): CLIMB_VEL = 5 tiles/s (80 NES px/s), `climb` = 2 frames x 0.125 s, `climb_still` 1 frame, body 1 x 1.5
tiles, the real Climb.png / StillClimb.png frames (48 NES px), drawn bottom-centered on the body (the exact sprite
anchor is not ported). Vine states (rustled / settle / idle with the 0.15 s breeze offset per segment) are the
proposal of vine_r4/vine_notes.md, taken from vine_r4's own frames and timing code (scripts/preview.py, read only).
Approximations: the GIF samples at 50 ms (the 62.5 ms rustle frames and 125 ms climb frames land on the nearest
step); he starts and ends on the vine (no jump or grab shown); the camera is fixed; no spark at the plug.
"""
import os, sys, importlib.util
from PIL import Image
import trees, render_room as R, scene
OUT = trees.OUT
VS = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'vine_r4', 'scripts'))
sys.path.append(VS)
spec = importlib.util.spec_from_file_location('vine_r4_preview', os.path.join(VS, 'preview.py'))
VP = importlib.util.module_from_spec(spec); spec.loader.exec_module(VP)
LOOP = 4800

def gif(frames, durs, path):
    cols = set()
    for f in frames: cols |= {c for n, c in f.convert('RGB').getcolors(1 << 20)}
    assert len(cols) <= 256, len(cols)
    pal = Image.new('P', (1, 1)); flat = [v for c in sorted(cols) for v in c]; pal.putpalette(flat + [0] * (768 - len(flat)))
    ps = [f.convert('RGB').quantize(palette=pal, dither=Image.NONE) for f in frames]
    ps[0].save(path, save_all=True, append_images=ps[1:], duration=durs, loop=0, optimize=False, disposal=1)
    print(path, len(frames), 'frames', len(cols), 'colors', os.path.getsize(path) // 1024, 'KB')

def light_times():
    times = {0}
    for name, an in trees.ANIMS.items():
        for ph in range(4):
            t = 0
            while t < LOOP:
                for j in range(4):
                    times.add(t % LOOP); t += an[(ph + j) % 4][0]
    return sorted(t for t in times if t < LOOP)

# --- the scene with Mega Man ---------------------------------------------------------------------------------
STEP = 50                                   # ms per GIF frame
Y_LOW, Y_HIGH = 138.0, 66.0                 # NES px: bottom of his body at the low / high stop (top of `top` = 32)
T_UP, T_HOLD, T_DOWN = 0.6, 1.5, 3.0        # s: start climbing, reach the top (0.9 s later), start down
def body_y(t):
    """(bottom of the body in NES px, moving?) at time t (s) of the loop."""
    d = (Y_LOW - Y_HIGH) / 80.0
    if t < T_UP: return Y_LOW, False
    if t < T_UP + d: return Y_LOW - 80 * (t - T_UP), True
    if t < T_DOWN: return Y_HIGH, False
    if t < T_DOWN + d: return Y_HIGH + 80 * (t - T_DOWN), True
    return Y_LOW, False
def scene_frames():
    mm = os.path.join(trees.WT, 'assets/sprites/frames/Megaman')
    climb = Image.open(os.path.join(mm, 'Climb.png')).convert('RGBA'); climb = [climb.crop((i * 48, 0, i * 48 + 48, 48)) for i in range(2)]
    still = Image.open(os.path.join(mm, 'StillClimb.png')).convert('RGBA').crop((0, 0, 48, 48))
    vines = [VP.Vine(vx, vy, names) for vx, vy, names in scene.VINES]
    out = []
    # two passes over the loop: the first only warms up the vine states so that the loop closes
    for k in range(2 * LOOP // STEP):
        t = (k * STEP % LOOP) / 1000.0
        by, moving = body_y(t)
        cx = vines[0].x + 8
        body = (cx - 8, by - 24 - VP.GROW, cx + 8, by + VP.GROW)
        for i, v in enumerate(vines): v.update(STEP / 1000.0 if k else 0, body if i == 0 else None, moving)
        if k < LOOP // STEP: continue
        im = scene.backdrop(int(t * 1000))
        for v in vines:
            for i, n in enumerate(v.names):
                m = v.mode[i]
                if m == 'idle': f = VP.frame_at(VP.DUR['idle'], t + i * 0 - i * VP.OFFSET + 100 * sum(VP.DUR['idle']), True)
                elif m == 'rustled': f = VP.frame_at(VP.DUR['rustled'], v.rt[i], True) if moving else 1
                else: f = VP.frame_at(VP.DUR[m], v.t[i], False) or 0
                im.alpha_composite(VP.FR[n][m][f].resize((32, 32), Image.NEAREST), (v.x * 2, (v.y + i * 16) * 2))
        spr = climb[int((t - (T_UP if t < T_DOWN else T_DOWN)) / 0.125) % 2] if moving else still
        im.alpha_composite(spr.resize((96, 96), Image.NEAREST), (int(round(cx - 24)) * 2, int(round(by - 48)) * 2))
        out.append(im)
    return out

if __name__ == '__main__':
    os.makedirs(os.path.join(OUT, 'renders'), exist_ok=True)
    rd = os.path.join(OUT, 'renders')
    R.render('room13', ['--orig'])[0].convert('RGB').save(os.path.join(rd, 'room13_before.png'))
    R.render('room13', [])[0].convert('RGB').save(os.path.join(rd, 'room13_after_edits_only.png'))
    R.R1 = True; R.render('room13', ['--variants'])[0].convert('RGB').save(os.path.join(rd, 'room13_r1.png')); R.R1 = False
    R.render('room13', ['--variants'])[0].convert('RGB').save(os.path.join(rd, 'room13_after.png'))
    times = light_times(); durs = [b - a for a, b in zip(times, times[1:] + [LOOP])]
    gif([R.render('room13', ['--variants'], t)[0] for t in times], durs, os.path.join(OUT, 'trees_room13_preview.gif'))
    fr = scene_frames()
    gif([f.resize((f.width * 2, f.height * 2), Image.NEAREST) for f in fr], STEP, os.path.join(OUT, 'trees_scene_preview.gif'))
    scene.scene(0).resize((960, 640), Image.NEAREST).convert('RGB').save(os.path.join(OUT, 'trees_scene_mock.png'))
    if len(sys.argv) > 1:   # stills for critique: python3 preview.py <name> <frame index> ...
        idx = [int(a) for a in sys.argv[2:]]
        st = Image.new('RGB', (480 * len(idx), 320))
        for i, k in enumerate(idx): st.paste(fr[k].convert('RGB'), (i * 480, 0))
        st.resize((st.width * 2, st.height * 2), Image.NEAREST).save(os.path.join(OUT, 'passes', sys.argv[1] + '_stills.png'))
