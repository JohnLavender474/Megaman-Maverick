"""Build a GIF scene from a room of layout2/layout.txt (the planned rooms of the bayou and the Mother arena).

`load(scene, room, col0, col1)` loads columns [col0, col1) of the room (all 14 rows) through the util's text layout
(X solid with the Timber Woman swamp tiles, - one-way), then places the planned objects:
  m  mud cells: one Mud per connected pool (spec)          =  SinkingLog, 3 wide, top 0.25 above the mud (spec)
  o  LilyPad, 2 wide on the mud surface (spec)             C  CanonHopperMud on the mud surface (spec + real code)
  G  gator, 2 wide, asleep, facing left (spec)             N  MockingByteNest (rise 2) on a cypress trunk T
  r  return positions of the nests (nearest pair)          V  vine (GrowingVine not ported: a still drawing)
  \\  a gate: drawn and solid as a wall here; H (a pickup) is not drawn
Hard-mode-only marks (k, c, Q) are left out, as in the game's normal mode.
Returns a dict of what was placed, in tiles (x from the slice's left edge, y up from the bottom).
"""
import specbase as sb  # noqa: F401
import bayou  # noqa: F401

from gifkit import maps
from gifkit.assets import frames
from gifkit.world import DrawItem, Entity, PLAYGROUND, register

ROWS = 14


def room_rows(name):
    lines = open(sb.LAYOUT).read().split('\n')
    i = [k for k, l in enumerate(lines) if l.startswith(f'=== {name} ')][0]
    rows = lines[i + 1:i + 1 + ROWS]
    w = max(len(r) for r in rows)
    return [r.ljust(w) for r in rows]


@register('LayoutStill')
class LayoutStill(Entity):
    """A still drawing for a planned object with no port (layout2 vine, trunk, pickup); see the sidecar notes."""
    APPROX = ['SPRITE_FIRST_FRAME_STATIC']

    def draw(self, dt):
        p = self.props
        return [DrawItem(p['img'], p['size'], p['x'], p['y'], p.get('anchor', 'bottom_center'),
                         priority=p.get('priority', (PLAYGROUND, -5)))]


def _components(cells):
    cells = set(cells)
    out = []
    while cells:
        stack = [cells.pop()]
        comp = []
        while stack:
            c = stack.pop()
            comp.append(c)
            for d in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                n = (c[0] + d[0], c[1] + d[1])
                if n in cells:
                    cells.remove(n)
                    stack.append(n)
        out.append(comp)
    return out


def _runs(row, ch, col0, col1):
    out, c = [], col0
    while c < col1:
        if row[c] == ch:
            e = c
            while e < col1 and row[e] == ch:
                e += 1
            out.append((c, e))
            c = e
        else:
            c += 1
    return out


def load(scene, room='room14', col0=0, col1=None, gators=True, hoppers=True, nests=True, logs=True, pads=True):
    rows = room_rows(room)
    col1 = col1 or len(rows[0])
    text = []
    for r in rows:
        line = ''
        for c in range(col0, col1):
            ch = r[c]
            line += 'X' if ch in 'X\\' else '-' if ch == '-' else '.'
        text.append(line)
    scene.layout('\n'.join(text))
    w = scene.world
    T = w.ppm
    placed = {'mud': [], 'logs': [], 'pads': [], 'hoppers': [], 'gators': [], 'nests': []}

    def y_of(row):          # bottom of a row, game px
        return (ROWS - 1 - row) * T

    def x_of(col):
        return (col - col0) * T

    # mud pools
    mcells = [(c, r) for r in range(ROWS) for c in range(col0, col1) if rows[r][c] == 'm']
    muds = []
    for comp in _components(mcells):
        cells = [(x_of(c), y_of(r), T, T) for c, r in comp]
        mud = w.spawn('Mud', {'cells': cells})
        w._apply_queues()
        muds.append(mud)
        placed['mud'].append(mud)

    def mud_below(col, row):
        for m in muds:
            for c in m.area.cells:
                if abs(c.x - x_of(col)) < 1 and abs(c.max_y - y_of(row)) < 1:
                    return m
        return None

    for r in range(ROWS):
        if logs:
            for a, b in _runs(rows[r], '=', col0, col1):
                mud = mud_below(a, r)
                if mud is None:
                    continue
                for k in range(a, b, 3):
                    top = mud.top + 0.25 * T
                    log = w.spawn('SinkingLog', {'rect': (x_of(k), top - 0.5 * T, 3 * T, 0.5 * T), 'mud': mud})
                    placed['logs'].append(log)
        if pads:
            for a, b in _runs(rows[r], 'o', col0, col1):
                mud = mud_below(a, r)
                if mud is None:
                    continue
                if mud_below(a + 1, r) is None:
                    # layout.txt draws the 4th S3 pad at cols 54-55, half over the bank (design.md: col 52);
                    # keep it on the mud
                    scene.note(f'LilyPad at col {a} shifted 1 left: layout.txt draws it half over the bank.')
                    a -= 1
                pad = w.spawn('LilyPad', {'rect': (x_of(a), mud.top, 2 * T, 0.5 * T)})
                placed['pads'].append(pad)
        for c in range(col0, col1):
            ch = rows[r][c]
            if ch == 'C' and hoppers:
                mud = mud_below(c, r)
                y = mud.top if mud else y_of(r)
                from gifkit.physics import Rect
                rect = (x_of(c), y, T, T)
                w.pending_spawners.append((Rect(*rect), 'CanonHopperMud', {'rect': rect}))
                placed['hoppers'].append((c - col0 + 0.5, y / T))
            elif ch == 'G' and gators and (c == col0 or rows[r][c - 1] != 'G'):
                placed['gators'].append((c - col0 + 1.0, y_of(r) / T))
            elif ch == 'N' and nests:
                placed['nests'].append((c - col0 + 0.5, y_of(r) / T))
            elif ch == 'V':
                # GrowingVine.kt: SMB3_Specials GrowingVine/vine, 2x1 frames, 1-tile sprites (grown, still here)
                img = frames('SMB3_Specials', 'GrowingVine/vine', 2, 1)[0]
                w.spawn('LayoutStill', {'img': img, 'size': (T, T), 'x': x_of(c) + T / 2, 'y': y_of(r)})
            elif ch == 'T':
                w.spawn('LayoutStill', {'img': _trunk(), 'size': (T, T), 'x': x_of(c) + T / 2, 'y': y_of(r),
                                        'priority': (PLAYGROUND, -6)})
    # nests and return points (each nest gets the r marks of its own room part; the nearest two)
    rets = [((c - col0 + 0.5) * T, y_of(r) + T / 2) for r in range(ROWS) for c in range(col0, col1)
            if rows[r][c] == 'r']
    for i, (nx, ny) in enumerate(placed['nests']):
        near = sorted(rets, key=lambda p: (p[0] - nx * T) ** 2)[:2] or [(nx * T, (ROWS - 0.5) * T)]
        nid = f'nest{i + 1}'
        scene.spawn('MockingByteNest', nx, ny, w=1, h=1, id=nid, rise=2, return_positions=near)
        # N = a nest with its byte: the byte spawns when its rectangle enters the camera (ENEMY_SPAWN_CAMERA)
        from gifkit.physics import Rect
        rect = (nx * T - T / 2, ny * T, T, T)
        w.pending_spawners.append((Rect(*rect), 'MockingByte', {'rect': rect, 'nest': nid}))
    w.touch(approx=['ENEMY_SPAWN_CAMERA'])
    scene.note(f'Map: layout2/layout.txt `{room}`, columns {col0}-{col1 - 1} (the camera stays inside this room; '
               'x in the event log counts from column ' + str(col0) + ').')
    return placed


def _has(atlas, reg):
    try:
        frames(atlas, reg)
        return True
    except KeyError:
        return False


_TRUNK = None


def _trunk():
    """A cypress trunk cell: no art exists yet; a flat placeholder in the stage's bark colors."""
    global _TRUNK
    if _TRUNK is None:
        from PIL import Image, ImageDraw
        im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(im)
        d.rectangle([4, 0, 11, 15], fill=(136, 20, 0, 255))
        d.rectangle([5, 0, 6, 15], fill=(200, 76, 12, 255))
        d.line([9, 2, 9, 6], fill=(0, 0, 0, 255))
        d.line([8, 10, 8, 13], fill=(0, 0, 0, 255))
        _TRUNK = im
    return _TRUNK
