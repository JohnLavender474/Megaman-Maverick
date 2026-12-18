"""Mud v3: the same construction as the game's water (assets/sprites/frames/Specials1/Water_v2), in mud colors.

Water.kt draws, per 1-tile cell (16 x 16 art px on 32 game px):
  surface row:  surface_background  (2 x 2 frames of 16 px, 0.1 s each, PLAYGROUND -10, alpha 1)   flecks behind the sprites
                surface_foreground  (2 x 2, 0.1 s, FOREGROUND 10, alpha 0.2)                        the body under the wave line
                surface_waves_outline (2 x 2, 0.1 s, FOREGROUND 20, alpha 1)                        the wave line
  other rows:   under               (16 x 16, one frame, FOREGROUND 10, alpha 0.2)
The mud files have the same names, sizes, frame layout and timing, so `Mud` can reuse Water's sprite code with another
region prefix and another table of alpha / priority (opaque: alpha 1 for surface_foreground and under; specs/bayou_terrain.md).

The wave line is the water's own line, pixel for pixel (same rhythm). What makes it mud: the three mud colors of
THEME.md (503000 / AC7C00 / F8D878), a dark lip under the wave line (a thick, rolled crest), an opaque body, and a few
dark flecks in the body (the water's body is one flat color).   python3 mud.py -> ../Mud/*.png, ../LilyPad/*.png"""
import os, sys
sys.dont_write_bytecode = True
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.abspath(os.path.join(HERE, '..'))
REPO = '/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section'
WATER = os.path.join(REPO, 'assets/sprites/frames/Specials1/Water_v2')
DARK, BODY, LIGHT = (0x50, 0x30, 0x00, 255), (0xAC, 0x7C, 0x00, 255), (0xF8, 0xD8, 0x78, 255)
CLEAR = (0, 0, 0, 0)
NAMES = ('surface_waves_outline', 'surface_background', 'surface_foreground', 'under')
FLECKS = {0: ((3, 9), (4, 9), (11, 12), (12, 12), (13, 12)), 1: ((4, 9), (5, 9), (11, 12), (12, 12)), 2: ((4, 9), (5, 9), (10, 12), (11, 12), (12, 12)), 3: ((3, 9), (4, 9), (10, 12), (11, 12))}
UNDER_FLECKS = ((2, 3), (3, 3), (4, 3), (10, 9), (11, 9), (6, 13), (7, 13), (13, 5))


def water(name): return Image.open(os.path.join(WATER, name + '.png')).convert('RGBA')


def build():
    os.makedirs(os.path.join(OUT, 'Mud'), exist_ok=True)
    wo, wb, wf = water('surface_waves_outline'), water('surface_background'), water('surface_foreground')
    out = {n: Image.new('RGBA', water(n).size, CLEAR) for n in NAMES}
    for f in range(4):
        ox, oy = (f % 2) * 16, (f // 2) * 16
        for y in range(16):
            for x in range(16):
                X, Y = ox + x, oy + y
                if wo.getpixel((X, Y))[3]: out['surface_waves_outline'].putpixel((X, Y), LIGHT)
                if wb.getpixel((X, Y))[3]: out['surface_background'].putpixel((X, Y), LIGHT)
                if wf.getpixel((X, Y))[3]:
                    line = wo.getpixel((X, Y))[3] > 0
                    above = y > 0 and wo.getpixel((X, Y - 1))[3] > 0
                    c = LIGHT if line else DARK if above else BODY          # the dark lip under the wave line
                    if (x, y) in FLECKS[f]: c = DARK
                    out['surface_foreground'].putpixel((X, Y), c)
    u = Image.new('RGBA', (16, 16), BODY)
    for xy in UNDER_FLECKS: u.putpixel(xy, DARK)
    out['under'] = u
    for n, im in out.items():
        assert im.size == water(n).size
        im.save(os.path.join(OUT, 'Mud', n + '.png'))
    # lily pad for this mud: the pad of bayou_r1 with a light body, so that it reads on the mud at 1x
    os.makedirs(os.path.join(OUT, 'LilyPad'), exist_ok=True)
    src = os.path.join(OUT, '..', 'bayou_r1', '1x', 'Specials1', 'LilyPad')
    for nm in ('still', 'bounce'):
        im = Image.open(os.path.join(src, nm + '.png')).convert('RGBA'); o = im.copy()
        for y in range(im.height):
            for x in range(im.width):
                p = im.getpixel((x, y))
                if p[:3] == (0, 0xA8, 0): o.putpixel((x, y), (0x58, 0xD8, 0x54, 255))
                elif p[:3] == (0xF8, 0xD8, 0x78):
                    # a vein if it lies inside the pad (pad pixels left and right of it in its row), else a ripple
                    row = [im.getpixel((xx, y))[:3] for xx in range(x - x % 32, x - x % 32 + 32)]
                    xi = x % 32
                    inside = (0, 0xA8, 0) in row[:xi] and (0, 0xA8, 0) in row[xi + 1:]
                    if inside: o.putpixel((x, y), (0, 0xA8, 0, 255))
        o.save(os.path.join(OUT, 'LilyPad', nm + '.png'))


def frames(name, folder='Mud'):
    """The 4 frames (16 x 16) of a surface sheet, in play order (row by row), or the single frame of `under`."""
    im = (Image.open(os.path.join(OUT, folder, name + '.png')) if folder else water(name)).convert('RGBA')
    if im.size == (16, 16): return [im]
    return [im.crop(((f % 2) * 16, (f // 2) * 16, (f % 2) * 16 + 16, (f // 2) * 16 + 16)) for f in range(4)]


def draw_liquid(dst, cells, frame, kind, behind=None):
    """Draw a body of water or mud on `dst` (1 px = 1 NES px) as Water.kt does. cells: set of (col, row); the top
    cell of each column is its surface. kind: 'water' (Water_v2, alpha 0.2 body) or 'mud' (opaque body).
    behind: called between the background layer and the body (draw the sprites there)."""
    folder = None if kind == 'water' else 'Mud'
    a = 0.2 if kind == 'water' else 1.0
    S = {n: frames(n, folder) for n in NAMES}
    surf = {(c, r) for (c, r) in cells if (c, r - 1) not in cells}
    for (c, r) in sorted(surf): dst.alpha_composite(S['surface_background'][frame % 4], (c * 16, r * 16))
    if behind: behind(dst)
    for (c, r) in sorted(cells):
        t = S['surface_foreground'][frame % 4] if (c, r) in surf else S['under'][0]
        if a < 1:
            t = t.copy(); t.putalpha(t.getchannel('A').point(lambda v: int(v * a)))
        dst.alpha_composite(t, (c * 16, r * 16))
    for (c, r) in sorted(surf): dst.alpha_composite(S['surface_waves_outline'][frame % 4], (c * 16, r * 16))


if __name__ == '__main__':
    build(); print('Mud frames written:', ', '.join(NAMES))
