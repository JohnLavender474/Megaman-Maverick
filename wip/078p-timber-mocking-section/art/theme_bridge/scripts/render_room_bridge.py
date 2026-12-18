"""COPY of temp/.../render_room.py for theme_bridge (the original and the TMX are not edited).
Adds --bridge: draws a few expansion pieces (kit.py, 2 game px per NES px) over the live room, see BRIDGE below.

Usage: python3 render_room_bridge.py <map.tmx> <room name | x,y,w,h in tiles> <out.png> [--bridge] [--blocks] [--grid] [--no-sprites]
"""
import sys, os, xml.etree.ElementTree as ET
from PIL import Image, ImageDraw

REPO = '/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section'
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
FR = os.path.join(REPO, 'assets/sprites/frames')

# name -> (frame file, frames in strip (vertical), draw size in game px, anchor)
SPRITES = {
    'MockingByte': ('Enemies1/MockingByte/sleep.png', 1, 48, 'bottom'),
    'MockingByteNest': ('Decorations1/MockingByteNest.png', 1, 48, 'bottom'),
    'MockingBit': ('Enemies1/MockingBit/spin.png', 2, 48, 'center'),
    'LumberJoe': ('Enemies1/LumberJoe', None, 64, 'bottom'),
    'CanonHopper': ('Enemies1/CanonHopper', None, 64, 'bottom'),
    'CannoHoney': ('Enemies1/CannoHoney', None, 64, 'center'),
    'Bat': ('Enemies1/Bat', None, 48, 'center'),
}


def first_frame(path, n):
    full = os.path.join(FR, path)
    if os.path.isdir(full):
        pngs = sorted(f for f in os.listdir(full) if f.endswith('.png'))
        if not pngs:
            return None
        full = os.path.join(full, pngs[0])
    if not os.path.exists(full):
        return None
    im = Image.open(full).convert('RGBA')
    w, h = im.size
    if n is None:
        n = max(1, h // w)
    fh = h // n
    return im.crop((0, 0, w, fh))


def load_tilesets(root, tmx_dir):
    sets = []
    for ts in root.findall('tileset'):
        first = int(ts.get('firstgid'))
        src = os.path.normpath(os.path.join(tmx_dir, ts.get('source')))
        t = ET.parse(src).getroot()
        img = t.find('image')
        im = Image.open(os.path.normpath(os.path.join(os.path.dirname(src), img.get('source')))).convert('RGBA')
        sets.append((first, int(t.get('columns')), int(t.get('tilewidth')), im))
    sets.sort()
    return sets


def tile_image(sets, gid, cache):
    if gid in cache:
        return cache[gid]
    flags = gid & 0xE0000000
    g = gid & 0x1FFFFFFF
    s = None
    for st in sets:
        if st[0] <= g:
            s = st
    first, cols, tw, im = s
    i = g - first
    t = im.crop(((i % cols) * tw, (i // cols) * tw, (i % cols) * tw + tw, (i // cols) * tw + tw))
    if flags & 0x80000000:
        t = t.transpose(Image.FLIP_LEFT_RIGHT)
    if flags & 0x40000000:
        t = t.transpose(Image.FLIP_TOP_BOTTOM)
    cache[gid] = t
    return t


# ---------------------------------------------------------------- theme_bridge swaps (room px = game px)
# room -> list of (piece, tile column, tile row[, args]) in tiles of the room; pieces come from kit.py.
BRIDGE = {
    'room13': [
        ('collar', 7, 6), ('collar', 22, 5), ('collar', 40, 7), ('collar_port_l', 53, 3), ('collar', 66, 8),
        ('panel', 7, 7.5), ('panel', 40, 4),
        # a pipe from trunk 53's port to the left, down into the ground plateau (a cable tray)
        ('pipe_h', 52, 3), ('pipe_e', 51, 3), ('pipe_v', 51, 4), ('pipe_v', 51, 5),
        # a log deck on a stilt as a step below the plateau (columns 60-62)
        ('deck_m', 60, 9), ('deck_pier', 61, 9), ('deck_r', 62, 9),
        ('pier_cap', 61, 10), ('pier_boot', 61, 11), ('boot_in_grass', 61, 12),
    ],
}


def bridge_tiles(img, room):
    import kit
    P = {'collar': lambda: kit.collar(), 'collar_port_r': lambda: kit.collar_port(), 'collar_port_l': lambda: kit.collar_port(left=True),
         'panel': lambda: kit.panel(), 'pipe_h': lambda: kit.pipe('h'), 'pipe_f': lambda: kit.pipe('f'), 'pipe_e': lambda: kit.pipe('e'),
         'pipe_v': lambda: kit.pipe('v'), 'deck_l': lambda: kit.deck('l'), 'deck_m': lambda: kit.deck('m'), 'deck_r': lambda: kit.deck('r'), 'deck_pier': lambda: kit.deck('p'),
         'pier_cap': lambda: kit.pier('c'), 'pier_boot': lambda: kit.pier('b'), 'boot_in_grass': lambda: kit.boot_ground()}
    for name, c, r in BRIDGE[room]:
        t = P[name](); t = t.resize((t.width * 2, t.height * 2), Image.NEAREST)
        dx = 16 if name == 'panel' else 0
        img.alpha_composite(t, (int(c * 32) + dx, int(r * 32)))


def bridge_nest(img, n, cx, bottom):
    """A MockingByteNest becomes a nest pod (drawn where the twig nest was); a sleeping MockingByte keeps only its
    bird rows and sits in the pod's bay."""
    import kit
    if n == 'MockingByteNest':
        t = kit.pod(); t = t.resize((64, 64), Image.NEAREST)
        px_, py_ = int(cx - 32) // 2 * 2, max(8, int(bottom - 56) // 2 * 2)
        v = kit.pipe('v'); v = v.resize((32, 32), Image.NEAREST)          # the pod hangs on a length of his pipe
        for yy in range(py_ + 6 - 32, -32, -32): img.alpha_composite(v, (px_ + 16, yy)) if yy >= 0 else img.alpha_composite(v.crop((0, -yy, 32, 32)), (px_ + 16, 0))
        img.alpha_composite(t, (px_, py_))
    else:
        b = kit.bird_asleep(); b = b.resize((b.width * 2, b.height * 2), Image.NEAREST)
        img.alpha_composite(b, (int(cx - 32) // 2 * 2 + 12, max(8, int(bottom - 56) // 2 * 2) + 24))


def main():
    tmx, room, out = sys.argv[1:4]
    opts = sys.argv[4:]
    root = ET.parse(tmx).getroot()
    T = int(root.get('tilewidth'))
    mw = int(root.get('width'))
    if ',' in room:
        x, y, w, h = [int(v) * T for v in room.split(',')]
    else:
        r = [o for og in root.iter('objectgroup') if og.get('name') == 'game_rooms' for o in og if o.get('name') == room][0]
        x, y, w, h = [int(float(r.get(k))) for k in ('x', 'y', 'width', 'height')]
    img = Image.new('RGBA', (w, h), (0, 0, 0, 255))
    # background: tile the first background image horizontally
    for og in root.iter('objectgroup'):
        if og.get('name') == 'backgrounds':
            for o in og:
                p = os.path.join(FR, 'Backgrounds3', o.get('name') + '.png')
                if os.path.exists(p):
                    bg = Image.open(p).convert('RGBA')
                    bg = bg.resize((bg.width * 2, bg.height * 2), Image.NEAREST) if bg.height * 2 <= h + 64 else bg
                    for bx in range(0, w, bg.width):
                        img.alpha_composite(bg, (bx, max(0, h - bg.height)))
                break
    sets = load_tilesets(root, os.path.dirname(tmx))
    cache = {}
    for layer in root.iter('layer'):
        data = [int(v) for v in layer.find('data').text.replace('\n', '').split(',')]
        for ty in range(y // T, (y + h) // T):
            for tx in range(x // T, (x + w) // T):
                gid = data[ty * mw + tx]
                if gid:
                    img.alpha_composite(tile_image(sets, gid, cache), (tx * T - x, ty * T - y))
    bridge = '--bridge' in opts and room in BRIDGE
    if bridge: bridge_tiles(img, room)
    d = ImageDraw.Draw(img)
    if '--no-sprites' not in opts:
        for og in root.iter('objectgroup'):
            for o in og:
                n = o.get('name')
                if n not in SPRITES or og.get('name') == 'game_rooms':
                    continue
                ox, oy = float(o.get('x')), float(o.get('y'))
                ow, oh = float(o.get('width', 0)), float(o.get('height', 0))
                if not (x <= ox < x + w and y <= oy < y + h):
                    continue
                if bridge and n in ('MockingByteNest', 'MockingByte'):
                    bridge_nest(img, n, ox + ow / 2 - x, oy + oh - y)
                    continue
                f = first_frame(SPRITES[n][0], SPRITES[n][1])
                if f is None:
                    continue
                size = SPRITES[n][2]
                f = f.resize((size, int(size * f.height / f.width)), Image.NEAREST)
                cx = ox + ow / 2 - x
                if SPRITES[n][3] == 'bottom':
                    py = oy + oh - y - f.height
                else:
                    py = oy + oh / 2 - y - f.height / 2
                img.alpha_composite(f, (int(cx - f.width / 2), int(py)))
                if 'hard_mode_only' in [p.get('name') for p in o.iter('property')]:
                    d.text((int(cx - 6), int(py) - 10), 'H', fill=(255, 80, 80, 255))
    if '--blocks' in opts:
        for og in root.iter('objectgroup'):
            if og.get('name', '').startswith('blocks'):
                for o in og:
                    ox, oy = float(o.get('x')) - x, float(o.get('y')) - y
                    ow, oh = float(o.get('width', 0)), float(o.get('height', 0))
                    if ox + ow < 0 or oy + oh < 0 or ox > w or oy > h:
                        continue
                    d.rectangle((ox, oy, ox + ow - 1, oy + oh - 1), outline=(0, 255, 255, 255))
    if '--grid' in opts:
        for gx in range(0, w, T * 4):
            d.line((gx, 0, gx, h), fill=(255, 255, 255, 60))
            d.text((gx + 2, 2), str(gx // T), fill=(255, 255, 255, 200))
    img.convert('RGB').save(out)
    print(out, img.size)


if __name__ == '__main__':
    main()
