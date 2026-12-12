"""Deliverable renders and the preview GIF. python3 preview.py
  ../renders/room13_before.png, room13_after.png, room1_before.png, room1_after.png  (game scale, 32 px per tile)
  ../trees_room13_preview.gif  (room13, 4800 ms loop, one shared palette, a frame at every light change)
  ../trees_scene_preview.gif   (the mock scene at 2x, same loop)"""
import os
from PIL import Image
import trees, render_room as R, scene
OUT = trees.OUT
os.makedirs(os.path.join(OUT, 'renders'), exist_ok=True)
for room in ('room13', 'room1'):
    R.render(room, ['--orig'])[0].convert('RGB').save(os.path.join(OUT, 'renders', room + '_before.png'))
    R.render(room, ['--variants'])[0].convert('RGB').save(os.path.join(OUT, 'renders', room + '_after.png'))
    R.render(room, [])[0].convert('RGB').save(os.path.join(OUT, 'renders', room + '_after_edits_only.png'))
# event times of the common 4800 ms loop (every phase offset changes only which step is first)
times = {0}
for name, an in trees.ANIMS.items():
    total = sum(a[0] for a in an)
    for ph in range(4):
        t = 0
        while t < 4800:
            for j in range(4):
                times.add(t % 4800); t += an[(ph + j) % 4][0]
times = sorted(t for t in times if t < 4800)
durs = [b - a for a, b in zip(times, times[1:] + [4800])]
def gif(frames, path):
    cols = set()
    for f in frames: cols |= {c for n, c in f.convert('RGB').getcolors(1 << 20)}
    assert len(cols) <= 256, len(cols)
    pal = Image.new('P', (1, 1)); flat = [v for c in sorted(cols) for v in c]; pal.putpalette(flat + [0] * (768 - len(flat)))
    ps = [f.convert('RGB').quantize(palette=pal, dither=Image.NONE) for f in frames]
    ps[0].save(path, save_all=True, append_images=ps[1:], duration=durs, loop=0, optimize=False, disposal=1)
    print(path, len(frames), 'frames', len(cols), 'colors', os.path.getsize(path) // 1024, 'KB')
gif([R.render('room13', ['--variants'], t)[0] for t in times], os.path.join(OUT, 'trees_room13_preview.gif'))
sc = [scene.scene(t) for t in times]
gif([f.resize((f.width * 2, f.height * 2), Image.NEAREST) for f in sc], os.path.join(OUT, 'trees_scene_preview.gif'))
scene.scene(0).resize((960, 640), Image.NEAREST).convert('RGB').save(os.path.join(OUT, 'trees_scene_mock.png'))
print(len(times), 'frames; durations', sorted(set(durs)))
