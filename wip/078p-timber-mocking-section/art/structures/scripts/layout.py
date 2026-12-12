"""Which kit tile goes in which cell of the live map (no TMX edit: the render script and the grids read this).

1. autotile(): every wood cell of the map (Tileset1 122-124, flat or turned) gets a kit tile from its role:
   a turned cell is part of a vertical member (post or wall), a flat cell of a horizontal one (beam, truss, deck).
2. structures.py stamps the designed parts on top (emblem, windows, sign, door, bays) and adds decor cells.
Solid tiles only ever go on cells that hold a wood tile today, so the picture of what is solid does not move.
"""
import os, sys, xml.etree.ElementTree as ET

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import kit  # noqa: E402

REPO = '/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section'
TMX = os.path.join(REPO, 'assets/tiled_maps/tmx/TimberWoman_16x14_v4.tmx')
T1 = 71
BEAM = {122: 'l', 123: 'm', 124: 'r'}
LADDER = 130


class Map:
    def __init__(self):
        root = ET.parse(TMX).getroot()
        self.root = root
        self.w, self.h = int(root.get('width')), int(root.get('height'))
        self.layers = {l.get('name'): [int(v) for v in l.find('data').text.replace('\n', '').split(',')] for l in root.iter('layer')}
        self.rooms = {o.get('name'): tuple(int(float(o.get(k))) // 32 for k in ('x', 'y', 'width', 'height'))
                      for og in root.iter('objectgroup') if og.get('name') == 'game_rooms' for o in og}
        self.blocks = []
        for og in root.iter('objectgroup'):
            if og.get('name', '').startswith('blocks'):
                for o in og:
                    self.blocks.append(tuple(float(o.get(k, 0)) / 32 for k in ('x', 'y', 'width', 'height')) + (o.get('name'),))
        self.wood = {}      # (x, y) -> (orient, part)
        self.ladders = set()
        d = self.layers['tiles1']
        for i, g in enumerate(d):
            t = (g & 0x1FFFFFFF) - T1
            if t in BEAM:
                self.wood[(i % self.w, i // self.w)] = ('V' if g & 0xE0000000 else 'H', BEAM[t])
        for name, d in self.layers.items():
            for i, g in enumerate(d):
                if (g & 0x1FFFFFFF) - T1 == LADDER: self.ladders.add((name, i % self.w, i // self.w))

    def solid(self, x, y):
        """Is the cell fully inside a plain block object (no entity blocks)?"""
        for bx, by, bw, bh, name in self.blocks:
            if name is None and bx <= x and x + 1 <= bx + bw and by <= y and y + 1 <= by + bh: return True
        return False


def autotile(m):
    W = m.wood
    out = {}

    def o(x, y): return W.get((x, y), (None, None))[0]

    for (x, y), (orient, part) in W.items():
        above, below, left, right = o(x, y - 1), o(x, y + 1), o(x - 1, y), o(x + 1, y)
        if orient == 'V':
            x0 = x
            while o(x0 - 1, y) == 'V': x0 -= 1
            x1 = x
            while o(x1 + 1, y) == 'V': x1 += 1
            n = x1 - x0 + 1
            top = above is None and not m.solid(x, y - 1)
            hang = below is None and not m.solid(x, y + 1)
            stand = below is None and m.solid(x, y + 1)
            if n == 1:
                if top: t = 'post_cap'
                elif hang: t = 'post_pend'
                elif stand: t = 'post_base'
                else: t = {'r': 'post_collar', 'm': 'post_mid', 'l': 'post_mid2'}[part]
            else:
                suf = '_l' if (x == x0 and left is None) else '_r' if (x == x1 and right is None) else ''
                if top: t = 'cap' + (suf or '_m')
                elif hang: t = 'sill' + (suf or '_m')
                elif stand: t = 'foot' + (suf or '_m')
                elif part == 'r' and above == 'V': t = 'pvb' + suf
                else: t = 'pv' + suf
        else:
            k = 0
            while o(x, y - k - 1) == 'H': k += 1
            depth = k + 1
            while o(x, y + (depth - k)) == 'H': depth += 1
            lone_l = left is None and not m.solid(x - 1, y)
            lone_r = right is None and not m.solid(x + 1, y)

            def post_at(yy):
                return o(x, yy) == 'V' and o(x - 1, yy) != 'V' and o(x + 1, yy) != 'V'

            if depth >= 3:
                if k == 0: t = 'deck_l' if lone_l else 'deck_r' if lone_r else 'deck_m'
                else: t = 'ph_l' if lone_l else 'ph_r' if lone_r else 'ph'
            elif depth == 2 and k == 1:
                t = 'truss_a' if x % 2 == 0 else 'truss_b'
            else:
                if post_at(y + 1) or post_at(y - 1): t = 'node'
                elif lone_l: t = 'beam_l'
                elif lone_r: t = 'beam_r'
                else: t = {'l': 'beam_m2', 'm': 'beam_m', 'r': 'beam_m3'}[part]
        out[('tiles1', x, y)] = t
    for (layer, x, y) in m.ladders:
        out[(layer, x, y)] = 'ladder' if (layer, x, y - 1) in m.ladders else 'ladder_top'
    return out


class Plan:
    """The autotiled map plus the stamps of structures.py."""

    def __init__(self):
        self.m = Map()
        self.cells = autotile(self.m)
        self.decor = {}          # (layer, x, y) -> tile name; cells that hold no wood today
        self.errors = []

    def put(self, x, y, name):
        if (x, y) not in self.m.wood: self.errors.append('solid stamp %s on a cell without wood: %d,%d' % (name, x, y)); return
        assert name in kit.INDEX, name
        self.cells[('tiles1', x, y)] = name

    def row(self, x, y, names):
        for i, n in enumerate(names):
            if n: self.put(x + i, y, n)

    def col(self, x, y, names):
        for i, n in enumerate(names):
            if n: self.put(x, y + i, n)

    def grid(self, x, y, rows):
        for j, r in enumerate(rows): self.row(x, y + j, r)

    def dec(self, x, y, name, layer='tiles2'):
        assert name in kit.INDEX, name
        if self.m.layers[layer][y * self.m.w + x]: self.errors.append('decor %s on a used cell of %s: %d,%d' % (name, layer, x, y)); return
        if (x, y) in self.m.wood: self.errors.append('decor %s on a wood cell: %d,%d' % (name, x, y)); return
        self.decor[(layer, x, y)] = name

    def all(self):
        d = dict(self.cells); d.update(self.decor); return d
