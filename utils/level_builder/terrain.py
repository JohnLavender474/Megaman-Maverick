"""Paint terrain tiles (for example cave rock) from a Tiled Wang set, for the `paint-terrain` command.

A cell is solid when a block covers most of it. The tile of a solid cell is the Wang tile whose wangid
matches the cell's neighbours exactly (solid neighbour: the solid colour, other neighbour: the open
colour). Wang data cannot express a 2x2 pattern, so a tile whose `role` property ends in
`<even|odd>_row_<even|odd>_col` is used only on cells of that parity, in Tiled coordinates (column from
the left, row from the top of the map). A cell with no matching tile is reported and left as it is.
"""
import random
import re
import xml.etree.ElementTree as ET
from dataclasses import dataclass, field
from pathlib import Path

TILE = 32
FLIP_BITS = 0xF0000000
GID_MASK = 0x0FFFFFFF

# wangid order: top, top-right, right, bottom-right, bottom, bottom-left, left, top-left
NEIGHBOURS = ((0, -1), (1, -1), (1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1))
EDGE_INDEXES = (0, 2, 4, 6)
CORNER_INDEXES = (1, 3, 5, 7)
USED_INDEXES = {'edge': EDGE_INDEXES, 'corner': CORNER_INDEXES, 'mixed': tuple(range(8))}

PARITY_RE = re.compile(r'(even|odd)_row_(even|odd)_col$')


@dataclass
class WangTile:
    tile_id: int
    wangid: tuple
    probability: float = 1.0
    role: str = ''
    parity: tuple = None  # (col % 2, row % 2) or None when the tile fits any cell


@dataclass
class WangSet:
    name: str
    type: str
    colours: dict  # colour name -> index (from 1)
    tiles: list = field(default_factory=list)

    @property
    def tile_ids(self):
        return {t.tile_id for t in self.tiles}


def parse_parity(role):
    match = PARITY_RE.search(role or '')
    if not match:
        return None
    row, col = match.groups()
    return (0 if col == 'even' else 1, 0 if row == 'even' else 1)


def load_wangset(tileset_root, name=None):
    """Return the named Wang set of a parsed `<tileset>` element, or None."""
    probabilities, roles = {}, {}
    for tile in tileset_root.findall('tile'):
        tid = int(tile.get('id'))
        probabilities[tid] = float(tile.get('probability', '1'))
        for prop in tile.findall('properties/property'):
            if prop.get('name') == 'role':
                roles[tid] = prop.get('value', '')
    for ws in tileset_root.findall('wangsets/wangset'):
        if name is not None and ws.get('name') != name:
            continue
        colours = {c.get('name'): i + 1 for i, c in enumerate(ws.findall('wangcolor'))}
        result = WangSet(ws.get('name'), ws.get('type', 'mixed'), colours)
        for wt in ws.findall('wangtile'):
            tid = int(wt.get('tileid'))
            wangid = tuple(int(v) for v in wt.get('wangid').split(','))
            role = roles.get(tid, '')
            result.tiles.append(WangTile(tid, wangid, probabilities.get(tid, 1.0), role,
                                         parse_parity(role)))
        return result
    return None


def find_map_wangset(tmx_path, root, name=None):
    """Find the Wang set in the map's tilesets. Returns (wangset, firstgid, tilecount)."""
    for ts in root.findall('tileset'):
        firstgid = int(ts.get('firstgid'))
        source = ts.get('source')
        ts_root = ET.parse(Path(tmx_path).parent / source).getroot() if source else ts
        wangset = load_wangset(ts_root, name)
        if wangset is not None:
            return wangset, firstgid, int(ts_root.get('tilecount', '0'))
    return None, None, None


def block_cells(root, width, height, layer='blocks', include_names=()):
    """Cells that a block covers by more than half. Unnamed rectangles count, plus `include_names`."""
    cells = set()
    group = next((g for g in root.findall('objectgroup') if g.get('name') == layer), None)
    if group is None:
        raise ValueError(f'no object layer named "{layer}"')
    for obj in group.findall('object'):
        name = obj.get('name')
        if name and name not in include_names:
            continue
        if obj.find('polygon') is not None or obj.find('polyline') is not None \
                or obj.find('ellipse') is not None:
            continue
        x, y, w, h = (float(obj.get(k, '0')) / TILE for k in ('x', 'y', 'width', 'height'))
        for r in range(max(0, int(y)), min(height, int(y + h) + 1)):
            for c in range(max(0, int(x)), min(width, int(x + w) + 1)):
                cover = (min(r + 1, y + h) - max(r, y)) * (min(c + 1, x + w) - max(c, x))
                if cover > 0.5:
                    cells.add((c, r))
    return cells


def cell_wangid(is_solid, c, r, solid, open_):
    return tuple(solid if is_solid(c + dc, r + dr) else open_ for dc, dr in NEIGHBOURS)


def match_tiles(wangset, wangid):
    used = USED_INDEXES[wangset.type]
    return [t for t in wangset.tiles if all(t.wangid[i] == wangid[i] for i in used)]


def choose_tile(candidates, c, r, existing_id=None, seed=0):
    """Pick among tiles of the same wangid: parity first, then keep the existing tile, then by weight.

    Returns None when parity tiles exist but none fits this cell.
    """
    parity = (c % 2, r % 2)
    if any(t.parity is not None for t in candidates):
        candidates = [t for t in candidates if t.parity is None or t.parity == parity]
    if not candidates:
        return None
    for t in candidates:
        if t.tile_id == existing_id:
            return t
    total = sum(t.probability for t in candidates)
    pick = random.Random(f'{seed}:{c}:{r}').random() * total
    for t in candidates:
        pick -= t.probability
        if pick < 0:
            return t
    return candidates[-1]


@dataclass
class PaintReport:
    changed: list = field(default_factory=list)    # (c, r, old raw, new raw)
    unmatched: list = field(default_factory=list)  # (c, r, wangid)
    foreign: list = field(default_factory=list)    # (c, r, raw): a solid cell holds a tile of another set


def paint(grid, wangset, firstgid, rect, is_solid, solid='rock', open_='air', seed=0):
    """Paint `rect` (x, y, w, h in Tiled cells, y from the top) of `grid` (rows of raw gids) in place.

    Solid cells get the matching Wang tile. Open cells that hold a tile of the set are cleared. Cells
    that hold a tile of another set, or a flipped tile, are left alone.
    """
    solid_i, open_i = wangset.colours[solid], wangset.colours[open_]
    ids = wangset.tile_ids
    by_id = {t.tile_id: t for t in wangset.tiles}
    report = PaintReport()
    x0, y0, w, h = rect
    for r in range(y0, y0 + h):
        for c in range(x0, x0 + w):
            raw = grid[r][c]
            local = (raw & GID_MASK) - firstgid if raw else None
            in_set = local in ids
            if raw and (not in_set or raw & FLIP_BITS):
                if is_solid(c, r):
                    report.foreign.append((c, r, raw))
                continue
            if not is_solid(c, r):
                if in_set:
                    grid[r][c] = 0
                    report.changed.append((c, r, raw, 0))
                continue
            wangid = cell_wangid(is_solid, c, r, solid_i, open_i)
            tile = choose_tile(match_tiles(wangset, wangid), c, r,
                               local if in_set else None, seed)
            if tile is None:
                report.unmatched.append((c, r, wangid))
                continue
            new = firstgid + tile.tile_id
            if new != raw:
                grid[r][c] = new
                report.changed.append((c, r, raw, new))
    return report


def role_of(wangset, firstgid, raw):
    tile = next((t for t in wangset.tiles if t.tile_id == (raw & GID_MASK) - firstgid), None)
    return tile.role if tile else ''


# ---- CSV in the TMX text: only the layer's <data> changes, the rest of the file stays byte for byte ----

_LAYER_RE = r'(<layer\b[^>]*\bname="{name}"[^>]*>(?:(?!</layer>).)*?<data encoding="csv">)(.*?)(</data>)'


def read_layer(text, name):
    match = re.search(_LAYER_RE.format(name=re.escape(name)), text, re.S)
    if not match:
        raise ValueError(f'no CSV tile layer named "{name}"')
    rows = [[int(v) for v in line.split(',') if v.strip()]
            for line in match.group(2).strip().split('\n') if line.strip()]
    return rows


def write_layer(text, name, rows):
    body = '\n' + ',\n'.join(','.join(str(v) for v in row) for row in rows) + '\n'
    pattern = re.compile(_LAYER_RE.format(name=re.escape(name)), re.S)
    return pattern.sub(lambda m: m.group(1) + body + m.group(3), text, count=1)
