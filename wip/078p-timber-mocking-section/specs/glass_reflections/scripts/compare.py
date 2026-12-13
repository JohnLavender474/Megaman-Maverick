"""Comparison still of reflection looks (offset, mirror, translucency): ../compare_looks.png.

Each panel runs the same choreography (ported physics) and draws the frame at the same time with another look.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import glass  # noqa: E402,F401
from gifkit import render  # noqa: E402
from gifkit.scene import Scene  # noqa: E402
from PIL import Image, ImageDraw  # noqa: E402

sys.path.insert(0, os.path.join(HERE, 'scenarios'))
import glass_door  # noqa: E402

VARIANTS = [
    ('A same place (hidden)', dict(mirror=False, dx=0, dy=0)),
    ('B mirrored, same place', dict(mirror=True, dx=0, dy=0)),
    ('C -12/+4 px, checker (chosen)', dict(mirror=False, dx=-12, dy=4)),
    ('D C mirrored', dict(mirror=True, dx=-12, dy=4)),
    ('E mirrored, +12/+4 px', dict(mirror=True, dx=12, dy=4)),
    ('F C in solid 7C7C7C', dict(mirror=False, dx=-12, dy=4, dither='none')),
    ('G C at alpha 0.4 (off palette)', dict(mirror=False, dx=-12, dy=4, dither='none', alpha=0.4)),
    ('H C, jump at the window', dict(mirror=False, dx=-12, dy=4)),
]
TIMES = [1.7] * 7 + [4.35]


def panel(label, variant, t):
    s = Scene('cmp')
    s.layout(glass_door.LAYOUT)
    s.world.spawn('ReflectiveGlassFacade', {'x': 5 * 32, 'y': 32, 'variant': variant})
    mm = s.megaman(spawn='M')
    mm.run_to(6.3, at=0.4)
    mm.shoot(at=1.9)
    mm.run_to(9.2, at=3.4)
    mm.jump(at=3.4, at_x=8.6)
    s.camera(x=8, y=7)
    s.world.run(t + 0.05)
    rec = [r for r in s.world.records if r.t <= t][-1]
    im = render.render_frame(s.world, s.info, rec).crop((150, 230, 362, 420))
    im = im.resize((im.width * 2, im.height * 2), Image.NEAREST)
    out = Image.new('RGB', (im.width, im.height + 22), (0, 0, 0))
    out.paste(im, (0, 0))
    ImageDraw.Draw(out).text((6, im.height + 4), label, fill=(252, 252, 252))
    return out


def main():
    ps = [panel(l, v, t) for (l, v), t in zip(VARIANTS, TIMES)]
    w, h = ps[0].size
    sheet = Image.new('RGB', (w * 4 + 12, h * 2 + 4), (40, 40, 40))
    for i, p in enumerate(ps):
        sheet.paste(p, ((i % 4) * (w + 4), (i // 4) * (h + 4)))
    sheet.save(os.path.join(HERE, '..', 'compare_looks.png'))


if __name__ == '__main__':
    main()
