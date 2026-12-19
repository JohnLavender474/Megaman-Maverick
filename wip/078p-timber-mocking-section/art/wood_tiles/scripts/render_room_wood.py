"""Copy of temp/.../render_room.py for art/wood_tiles: adds --wood (swap Tileset1 tiles for TimberWood.png) and
honors Tiled's diagonal flip flag (rotated tiles).

Render one room (or a tile rect) of a TMX map to PNG: background, tile layers, sprites of known entities,
optional block outlines and grid. Game px (32 px per tile).

Usage: python3 render_room.py <map.tmx> <room name | x,y,w,h in tiles> <out.png> [--blocks] [--grid] [--no-sprites] [--wood] [--extras]
"""
import sys, os, xml.etree.ElementTree as ET
from PIL import Image, ImageDraw

REPO = '/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section'
HERE = os.path.dirname(os.path.abspath(__file__))
SWAP = {}   # Tileset1 tile id -> replacement image (filled by --wood)
T1_FIRST = 71
EXTRA = {}  # --extras: a few middle tiles become extras (mockup of the variants; the map is not edited)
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
    if first == T1_FIRST and i in SWAP:
        t = SWAP[i]
    # Tiled flip flags, in Tiled's order: diagonal first, then horizontal, then vertical (the original script
    # ignored the diagonal flag, so the rotated planks were drawn unrotated)
    if flags & 0x20000000:
        t = t.transpose(Image.TRANSPOSE)
    if flags & 0x80000000:
        t = t.transpose(Image.FLIP_LEFT_RIGHT)
    if flags & 0x40000000:
        t = t.transpose(Image.FLIP_TOP_BOTTOM)
    cache[gid] = t
    return t


def main():
    tmx, room, out = sys.argv[1:4]
    opts = sys.argv[4:]
    if '--wood' in opts:
        # swap the Tileset1 tiles for TimberWood.png by mapping.md's table (same ids as wood.MAPPING); no TMX edit
        sys.path.insert(0, HERE)
        import wood
        sheet = Image.open(os.path.join(HERE, '..', 'TimberWood.png')).convert('RGBA')
        for old, new in wood.MAPPING.items():
            c = wood.COLS
            SWAP[old] = sheet.crop(((new % c) * 32, (new // c) * 32, (new % c) * 32 + 32, (new // c) * 32 + 32))
        if '--extras' in opts:
            ex = Image.open(os.path.join(HERE, '..', 'TimberWood_extras.png')).convert('RGBA')
            for k, i in {0: 0, 4: 1, 9: 2, 13: 0, 17: 4, 20: 3, 6: 1}.items():   # knot, butt, plate, knot, light, vent, butt
                EXTRA[k] = ex.crop((i * 32, 0, i * 32 + 32, 32))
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
                    t = tile_image(sets, gid, cache)
                    if EXTRA and (gid & 0x1FFFFFFF) == T1_FIRST + 123:
                        k = (tx * 7 + ty * 13) % 23           # a fixed, sparse choice per cell (mockup only)
                        if k in EXTRA:
                            t = EXTRA[k]
                            if gid & 0x20000000: t = t.transpose(Image.TRANSPOSE)
                            if gid & 0x80000000: t = t.transpose(Image.FLIP_LEFT_RIGHT)
                            if gid & 0x40000000: t = t.transpose(Image.FLIP_TOP_BOTTOM)
                    img.alpha_composite(t, (tx * T - x, ty * T - y))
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
