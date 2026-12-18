"""Draw recorded frames and write the GIF with one shared palette.

- One GIF px = one game px times `scale` (default 1: 512 x 448, the NES screen at 2x; scale 0.5 = 256 x 224).
- Sprites: square art frames scaled with NEAREST to their game size (GameSprite.setSize), flipped, rotated about
  their center (libGDX: counter-clockwise degrees), sorted by DrawingPriority (section, value) then by spawn order.
- The background image is drawn at 2x and scrolls at DEFAULT_PARALLAX_X (TILES_LAYERS_FLAT).
- The GIF samples the 60 Hz sim at `fps` (25 by default: a 4 cs delay, which GIF can store exactly) and uses ONE
  palette for all frames, so colors never shift between frames.
"""
from PIL import Image, ImageDraw, ImageFont

from .sources import S

CAPTION_H = 28


def _sprite_image(item):
    w, h = max(1, int(round(item.size[0]))), max(1, int(round(item.size[1])))
    im = item.image.resize((w, h), Image.NEAREST)
    if item.tint is not None:
        flat = Image.new('RGBA', im.size, tuple(item.tint) + (255,))
        flat.putalpha(im.getchannel('A'))
        im = flat
    if item.alpha < 1.0:
        im = im.copy()
        im.putalpha(im.getchannel('A').point(lambda a: int(a * item.alpha)))
    if item.flip_x:
        im = im.transpose(Image.FLIP_LEFT_RIGHT)
    if item.rotation:
        im = im.rotate(item.rotation, resample=Image.NEAREST, expand=True)
    return im


def render_frame(world, info, record, caption=None):
    cam_x, cam_y = record.camera
    cw, ch = int(world.camera.w), int(world.camera.h)
    img = Image.new('RGBA', (cw, ch), (0, 0, 0, 255))
    if info.background is not None:
        bg = info.background.resize((info.background.width * 2, info.background.height * 2), Image.NEAREST)
        off = int(round(cam_x * S('DEFAULT_PARALLAX_X'))) % bg.width
        top = ch - bg.height
        for bx in range(-off, cw, bg.width):
            img.alpha_composite(bg, (bx, max(0, top)))
    if info.tiles is not None:
        left = int(round(cam_x))
        top = int(round(world.room_h - (cam_y + ch)))
        img.alpha_composite(info.tiles.crop((left, top, left + cw, top + ch)))
    items = sorted(enumerate(record.items), key=lambda p: (p[1].priority, p[0]))
    placed = []

    def to_screen(x, y):
        """Room game px (y up) to canvas px (y down)."""
        return x - cam_x, ch - (y - cam_y)

    for _, it in items:
        if it.custom is not None:
            it.custom(img, placed, to_screen)
            continue
        if it.alpha <= 0:
            continue
        w, h = it.size
        if it.anchor == 'bottom_center':
            cx, cy = it.x, it.y + h / 2
        else:
            cx, cy = it.x, it.y
        sp = _sprite_image(it)
        px = int(round(cx - cam_x - sp.width / 2))
        py = int(round(ch - (cy - cam_y) - sp.height / 2))
        layer = Image.new('RGBA', img.size, (0, 0, 0, 0))
        layer.paste(sp, (px, py))
        img.alpha_composite(layer)
        placed.append((it, sp, px, py))
    if caption is not None:
        out = Image.new('RGBA', (cw, ch + CAPTION_H), (0, 0, 0, 255))
        out.paste(img, (0, 0))
        d = ImageDraw.Draw(out)
        try:
            font = ImageFont.load_default(size=16)
        except TypeError:
            font = ImageFont.load_default()
        d.text((8, ch + 5), caption, fill=(252, 252, 252, 255), font=font)
        img = out
    return img.convert('RGB')


def shared_palette(frames):
    """One palette for all frames: the exact colors if there are <= 256, else a median cut of a montage."""
    colors = set()
    exact = True
    for f in frames:
        c = f.getcolors(1 << 16)
        if c is None:
            exact = False
            break
        colors.update(rgb for _, rgb in c)
        if len(colors) > 256:
            exact = False
            break
    pal = Image.new('P', (1, 1))
    if exact:
        flat = []
        for rgb in sorted(colors):
            flat.extend(rgb)
        flat.extend([0] * (768 - len(flat)))
        pal.putpalette(flat)
        return pal
    step = max(1, len(frames) // 24)
    sample = frames[::step]
    w, h = sample[0].size
    montage = Image.new('RGB', (w, h * len(sample)))
    for i, f in enumerate(sample):
        montage.paste(f, (0, i * h))
    return montage.quantize(colors=256, method=Image.Quantize.MEDIANCUT)


def write_gif(path, frames, fps):
    pal = shared_palette(frames)
    q = [f.quantize(palette=pal, dither=Image.Dither.NONE) for f in frames]
    # an explicit `palette` makes Pillow write it once as the global color table and no local tables
    q[0].save(path, save_all=True, append_images=q[1:], duration=int(round(1000 / fps)), loop=0, optimize=False,
              palette=bytes(pal.getpalette()[:768]))
