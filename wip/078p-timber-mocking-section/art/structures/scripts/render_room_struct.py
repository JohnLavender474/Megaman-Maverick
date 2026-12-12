"""Copy of temp/.../render_room.py (through art/wood_tiles/scripts/render_room_wood.py) for art/structures.

Render one room (or a tile rect) of the live TMX to PNG at game scale (32 px per tile): background, tile layers,
sprites of known entities. Honors Tiled's diagonal flip flag (rotated tiles), as the game does and as the wood_tiles
copy fixed. New here: --kit draws the StructureKit tiles that layout.py + structures.py plan for the cells (no TMX
edit); --blocks outlines the block objects (cyan = plain blocks, magenta = entity blocks such as WoodCrate and
LadderTop); --marks tints decor cells (the kit tiles that are not on a solid cell).

Usage: python3 render_room_struct.py <room name | x,y,w,h in tiles> <out.png> [--kit] [--blocks] [--marks] [--no-sprites]
"""
import sys, os, xml.etree.ElementTree as ET
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import kit, layout  # noqa: E402

REPO = layout.REPO
FR = os.path.join(REPO, 'assets/sprites/frames')
SPRITES = {
    'MockingByte': ('Enemies1/MockingByte/sleep.png', 1, 48, 'bottom'),
    'MockingByteNest': ('Decorations1/MockingByteNest.png', 1, 48, 'bottom'),
    'LumberJoe': ('Enemies1/LumberJoe', None, 64, 'bottom'),
    'CanonHopper': ('Enemies1/CanonHopper', None, 64, 'bottom'),
    'CannoHoney': ('Enemies1/CannoHoney', None, 64, 'center'),
    'Bat': ('Enemies1/Bat', None, 48, 'center'),
}
_kit2x = {}


def kit_tile(name):
    if name not in _kit2x:
        im = kit.T(name); _kit2x[name] = im.resize((32, 32), Image.NEAREST)
    return _kit2x[name]


def first_frame(path, n):
    full = os.path.join(FR, path)
    if os.path.isdir(full):
        pngs = sorted(f for f in os.listdir(full) if f.endswith('.png'))
        if not pngs: return None
        full = os.path.join(full, pngs[0])
    if not os.path.exists(full): return None
    im = Image.open(full).convert('RGBA')
    w, h = im.size
    if n is None: n = max(1, h // w)
    return im.crop((0, 0, w, h // n))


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
    if gid in cache: return cache[gid]
    flags = gid & 0xE0000000
    g = gid & 0x1FFFFFFF
    s = None
    for st in sets:
        if st[0] <= g: s = st
    first, cols, tw, im = s
    i = g - first
    t = im.crop(((i % cols) * tw, (i // cols) * tw, (i % cols) * tw + tw, (i // cols) * tw + tw))
    # Tiled flip flags, in Tiled's order: diagonal first, then horizontal, then vertical
    if flags & 0x20000000: t = t.transpose(Image.TRANSPOSE)
    if flags & 0x80000000: t = t.transpose(Image.FLIP_LEFT_RIGHT)
    if flags & 0x40000000: t = t.transpose(Image.FLIP_TOP_BOTTOM)
    cache[gid] = t
    return t


_state = {}


def render(room, plan=None, blocks=False, marks=False, sprites=True, grid=False):
    """room: a room name or (x, y, w, h) in tiles. plan: a layout.Plan (the kit) or None (the map as it is)."""
    if 'root' not in _state:
        _state['root'] = ET.parse(layout.TMX).getroot()
        _state['sets'] = load_tilesets(_state['root'], os.path.dirname(layout.TMX))
        _state['cache'] = {}
    root, sets, cache = _state['root'], _state['sets'], _state['cache']
    T = 32
    mw = int(root.get('width'))
    if isinstance(room, str):
        r = [o for og in root.iter('objectgroup') if og.get('name') == 'game_rooms' for o in og if o.get('name') == room][0]
        x, y, w, h = [int(float(r.get(k))) for k in ('x', 'y', 'width', 'height')]
    else:
        x, y, w, h = [v * T for v in room]
    img = Image.new('RGBA', (w, h), (0, 0, 0, 255))
    for og in root.iter('objectgroup'):
        if og.get('name') == 'backgrounds':
            for o in og:
                p = os.path.join(FR, 'Backgrounds3', o.get('name') + '.png')
                if os.path.exists(p):
                    bg = Image.open(p).convert('RGBA')
                    bg = bg.resize((bg.width * 2, bg.height * 2), Image.NEAREST) if bg.height * 2 <= h + 64 else bg
                    for bx in range(0, w, bg.width): img.alpha_composite(bg, (bx, max(0, h - bg.height)))
                break
    cells = plan.all() if plan else {}
    mark = Image.new('RGBA', (T, T), (255, 0, 255, 70))
    for layer in root.iter('layer'):
        name = layer.get('name')
        data = [int(v) for v in layer.find('data').text.replace('\n', '').split(',')]
        for ty in range(y // T, (y + h) // T):
            for tx in range(x // T, (x + w) // T):
                gid = data[ty * mw + tx]
                k = cells.get((name, tx, ty))
                if k:
                    img.alpha_composite(kit_tile(k), (tx * T - x, ty * T - y))
                    if marks and (name, tx, ty) in plan.decor: img.alpha_composite(mark, (tx * T - x, ty * T - y))
                elif gid:
                    img.alpha_composite(tile_image(sets, gid, cache), (tx * T - x, ty * T - y))
    d = ImageDraw.Draw(img)
    if sprites:
        for og in root.iter('objectgroup'):
            for o in og:
                n = o.get('name')
                if n not in SPRITES or og.get('name') == 'game_rooms': continue
                ox, oy = float(o.get('x')), float(o.get('y'))
                ow, oh = float(o.get('width', 0)), float(o.get('height', 0))
                if not (x <= ox < x + w and y <= oy < y + h): continue
                f = first_frame(SPRITES[n][0], SPRITES[n][1])
                if f is None: continue
                size = SPRITES[n][2]
                f = f.resize((size, int(size * f.height / f.width)), Image.NEAREST)
                cx = ox + ow / 2 - x
                py = oy + oh - y - f.height if SPRITES[n][3] == 'bottom' else oy + oh / 2 - y - f.height / 2
                img.alpha_composite(f, (int(cx - f.width / 2), int(py)))
    if blocks:
        for og in root.iter('objectgroup'):
            if og.get('name', '').startswith('blocks'):
                for o in og:
                    ox, oy = float(o.get('x')) - x, float(o.get('y')) - y
                    ow, oh = float(o.get('width', 0)), float(o.get('height', 0))
                    if ox + ow < 0 or oy + oh < 0 or ox > w or oy > h: continue
                    c = (0, 255, 255, 255) if o.get('name') is None else (255, 0, 255, 255)
                    d.rectangle((ox, oy, ox + ow - 1, oy + oh - 1), outline=c)
                    d.rectangle((ox + 1, oy + 1, ox + ow - 2, oy + oh - 2), outline=c)
    if grid:
        for gx in range(0, w, T * 4):
            d.line((gx, 0, gx, h), fill=(255, 255, 255, 60)); d.text((gx + 2, 2), str((x + gx) // T), fill=(255, 255, 255, 200))
    return img.convert('RGB')


if __name__ == '__main__':
    room, out = sys.argv[1:3]
    opts = sys.argv[3:]
    if ',' in room: room = tuple(int(v) for v in room.split(','))
    plan = None
    if '--kit' in opts:
        import structures
        plan = structures.plan()
    im = render(room, plan, '--blocks' in opts, '--marks' in opts, '--no-sprites' not in opts, '--grid' in opts)
    im.save(out); print(out, im.size)
