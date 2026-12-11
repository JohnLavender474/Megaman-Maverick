"""Art and maps: libGDX atlases (the same regions the game loads), the animation timing of the engine, TMX rooms.

- Atlases: `assets/sprites/sprite_sheets/<Name>.txt` (libGDX TextureAtlas format). A region is split into
  `rows x cols` frames, row by row, like `TextureRegion.splitAndFlatten` in `Animation(region, rows, cols, ...)`.
- Animation timing: port of `engine/.../animations/Animation.kt` `update` and of `Animator.animate` (a key change
  resets the old animation).
- TMX: the room's tile layers (render logic of `temp/.../render_room.py`), its blocks and its objects, converted to
  room-local game px with y up.
"""
import os
import xml.etree.ElementTree as ET

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
SHEETS = os.path.join(REPO, 'assets', 'sprites', 'sprite_sheets')
FRAMES = os.path.join(REPO, 'assets', 'sprites', 'frames')

_atlases = {}


def _parse_atlas(name):
    path = os.path.join(SHEETS, name if name.endswith('.txt') else name + '.txt')
    regions, page, cur = {}, None, None
    with open(path) as f:
        lines = f.read().split('\n')
    for line in lines:
        if not line.strip():
            continue
        if not line.startswith(' ') and line.strip().endswith('.png'):
            page = Image.open(os.path.join(SHEETS, line.strip())).convert('RGBA')
            cur = None
            continue
        if not line.startswith(' ') and ':' not in line:
            cur = {'page': page}
            regions[line.strip()] = cur
            continue
        if cur is not None and ':' in line:
            k, v = line.strip().split(':', 1)
            cur[k.strip()] = v.strip()
    out = {}
    for rname, r in regions.items():
        if 'bounds' in r:   # the newer libGDX atlas format (e.g. SMB3_Specials.txt)
            x, y, w, h = (int(v) for v in r['bounds'].split(','))
        else:
            x, y = (int(v) for v in r['xy'].split(','))
            w, h = (int(v) for v in r['size'].split(','))
        if r.get('rotate', 'false') != 'false':
            raise ValueError(f'rotated region {rname} in {name} is not supported')
        idx = int(r.get('index', '-1'))
        key = rname if idx < 0 else f'{rname}#{idx}'
        out[key] = r['page'].crop((x, y, x + w, y + h))
    return out


def region(atlas, name):
    if atlas not in _atlases:
        _atlases[atlas] = _parse_atlas(atlas)
    try:
        return _atlases[atlas][name]
    except KeyError:
        raise KeyError(f'no region {name!r} in atlas {atlas}') from None


def frames(atlas, name, rows=1, cols=1):
    im = region(atlas, name)
    fw, fh = im.width // cols, im.height // rows
    return [im.crop((c * fw, r * fh, c * fw + fw, r * fh + fh)) for r in range(rows) for c in range(cols)]


class Animation:
    """engine Animation: durations per frame; loop or hold the last frame."""

    def __init__(self, frame_list, durations, loop=True):
        if not isinstance(durations, (list, tuple)):
            durations = [durations] * len(frame_list)
        assert len(durations) == len(frame_list)
        self.frames, self.durations, self.loop = frame_list, list(durations), loop
        self.elapsed, self.index = 0.0, 0

    @property
    def duration(self):
        return sum(self.durations)

    def finished(self):
        return not self.loop and self.elapsed >= self.duration

    def reset(self):
        self.elapsed = 0.0  # Animation.reset keeps currentIndex; the next update sets it

    def update(self, dt):
        self.elapsed += dt
        d = self.duration
        while self.elapsed >= d:
            if self.loop:
                self.elapsed -= d
            else:
                self.elapsed = d
                self.index = len(self.frames) - 1
                return
        t, i = self.elapsed, 0
        while i < len(self.frames) and t > self.durations[i]:
            t -= self.durations[i]
            i += 1
        self.index = min(i, len(self.frames) - 1)

    def current(self):
        return self.frames[self.index]


class Chain:
    """Two animations, the first played once (MegamanAnimations.buildStandAnimation: run_trans then stand)."""

    def __init__(self, first, second):
        self.first, self.second = first, second

    def reset(self):
        self.first.reset()
        self.second.reset()
        self.first.index = 0

    def update(self, dt):
        (self.first if not self.first.finished() else self.second).update(dt)

    def current(self):
        return self.first.current() if not self.first.finished() else self.second.current()

    def finished(self):
        return False


class Animator:
    """engine Animator: a key supplier picks the animation; on a key change the old one resets."""

    def __init__(self, animations):
        self.animations = animations
        self.key = None

    def animate(self, key, dt):
        if key != self.key:
            if self.key is not None:
                self.animations[self.key].reset()
            self.key = key
        a = self.animations[key]
        a.update(dt)
        return a.current()


# ---- TMX -----------------------------------------------------------------------------------------------------------

def _props(o):
    return {p.get('name'): p.get('value') for p in o.iter('property')}


class TmxRoom:
    """One room of a TMX map, in room-local game px with y up (0 = room bottom)."""

    def __init__(self, tmx_path, room_name):
        self.path = tmx_path
        root = ET.parse(tmx_path).getroot()
        self.T = int(root.get('tilewidth'))
        self.map_w = int(root.get('width'))
        rooms = [o for og in root.iter('objectgroup') if og.get('name') == 'game_rooms' for o in og]
        r = [o for o in rooms if o.get('name') == room_name]
        if not r:
            raise ValueError(f'no room {room_name} in {tmx_path}')
        r = r[0]
        self.name = room_name
        self.rx, self.ry, self.w, self.h = (float(r.get(k)) for k in ('x', 'y', 'width', 'height'))
        self.root = root
        self.objects_by_id = {}
        for og in root.iter('objectgroup'):
            for o in og:
                self.objects_by_id[o.get('id')] = (og.get('name'), o)

    # tiled rect -> room-local y-up rect
    def to_local(self, x, y, w=0.0, h=0.0):
        return x - self.rx, self.ry + self.h - (y + h), w, h

    def obj_rect(self, o):
        return self.to_local(float(o.get('x')), float(o.get('y')), float(o.get('width', 0)), float(o.get('height', 0)))

    def in_room(self, o, margin=0.0):
        x, y = float(o.get('x')), float(o.get('y'))
        w, h = float(o.get('width', 0)), float(o.get('height', 0))
        return (x + w > self.rx - margin and x < self.rx + self.w + margin and
                y + h > self.ry - margin and y < self.ry + self.h + margin)

    def objects(self, group_prefix):
        for og in self.root.iter('objectgroup'):
            if og.get('name', '').startswith(group_prefix):
                for o in og:
                    if self.in_room(o):
                        yield og.get('name'), o, _props(o)

    def object_by_id(self, oid):
        g, o = self.objects_by_id[str(oid)]
        return g, o, _props(o)

    def background_name(self):
        for og in self.root.iter('objectgroup'):
            if og.get('name') == 'backgrounds':
                for o in og:
                    return o.get('name')
        return None

    def render_tiles(self):
        """RGBA image of the room's tile layers (Tiled orientation: row 0 at the top)."""
        T, mw = self.T, self.map_w
        sets = []
        tmx_dir = os.path.dirname(self.path)
        for ts in self.root.findall('tileset'):
            first = int(ts.get('firstgid'))
            src = os.path.normpath(os.path.join(tmx_dir, ts.get('source')))
            t = ET.parse(src).getroot()
            img = t.find('image')
            im = Image.open(os.path.normpath(os.path.join(os.path.dirname(src), img.get('source')))).convert('RGBA')
            sets.append((first, int(t.get('columns')), int(t.get('tilewidth')), im))
        sets.sort(key=lambda s: s[0])
        cache = {}

        def tile(gid):
            if gid in cache:
                return cache[gid]
            g = gid & 0x1FFFFFFF
            s = [st for st in sets if st[0] <= g][-1]
            first, cols, tw, im = s
            i = g - first
            t = im.crop(((i % cols) * tw, (i // cols) * tw, (i % cols) * tw + tw, (i // cols) * tw + tw))
            if gid & 0x80000000:
                t = t.transpose(Image.FLIP_LEFT_RIGHT)
            if gid & 0x40000000:
                t = t.transpose(Image.FLIP_TOP_BOTTOM)
            cache[gid] = t
            return t

        x0, y0 = int(self.rx), int(self.ry)
        img = Image.new('RGBA', (int(self.w), int(self.h)), (0, 0, 0, 0))
        for layer in self.root.iter('layer'):
            data = [int(v) for v in layer.find('data').text.replace('\n', '').split(',')]
            for ty in range(y0 // T, (y0 + int(self.h)) // T):
                for tx in range(x0 // T, (x0 + int(self.w)) // T):
                    gid = data[ty * mw + tx]
                    if gid:
                        img.alpha_composite(tile(gid), (tx * T - x0, ty * T - y0))
        return img


def tileset_tile(tsx_rel, index):
    """One tile of a TSX tileset (index from 0), for text layouts."""
    tsx = os.path.join(REPO, 'assets', 'tiled_maps', 'tsx', tsx_rel)
    t = ET.parse(tsx).getroot()
    img = t.find('image')
    im = Image.open(os.path.normpath(os.path.join(os.path.dirname(tsx), img.get('source')))).convert('RGBA')
    cols, tw = int(t.get('columns')), int(t.get('tilewidth'))
    return im.crop(((index % cols) * tw, (index // cols) * tw, (index % cols) * tw + tw, (index // cols) * tw + tw))


def background(name):
    """A background image from the frames folder (Backgrounds*/<name>.png), or None."""
    for d in sorted(os.listdir(FRAMES)):
        if d.startswith('Backgrounds'):
            p = os.path.join(FRAMES, d, name + '.png')
            if os.path.exists(p):
                return Image.open(p).convert('RGBA')
    return None
