import subprocess
import xml.etree.ElementTree as ET
from pathlib import Path

import pytest

import terrain

HERE = Path(__file__).parent
TSX = (HERE / '..' / '..' / 'assets' / 'tiled_maps' / 'tsx' / 'desert_man_tileset.tsx').resolve()
WANGSET = 'cave_rock'


def _map_text(width, height, blocks, grid=None, layer_props=False):
    grid = grid or [[0] * width for _ in range(height)]
    csv = ',\n'.join(','.join(str(v) for v in row) for row in grid)
    objects = '\n'.join(
        f'  <object id="{i + 1}" x="{x * 32}" y="{y * 32}" width="{w * 32}" height="{h * 32}"/>'
        for i, (x, y, w, h) in enumerate(blocks))
    props = '  <properties>\n   <property name="k" value="v"/>\n  </properties>\n' if layer_props else ''
    return (f'<?xml version="1.0" encoding="UTF-8"?>\n'
            f'<map version="1.10" tiledversion="1.12.2" orientation="orthogonal" '
            f'renderorder="right-down" width="{width}" height="{height}" tilewidth="32" '
            f'tileheight="32" infinite="0" nextlayerid="4" nextobjectid="{len(blocks) + 1}">\n'
            f' <tileset firstgid="1" source="{TSX}"/>\n'
            f' <layer id="1" name="tiles1" width="{width}" height="{height}">\n{props}'
            f'  <data encoding="csv">\n{csv}\n</data>\n </layer>\n'
            f' <objectgroup id="2" name="game_rooms">\n'
            f'  <object id="99" name="room" x="0" y="0" width="{width * 32}" height="{height * 32}"/>\n'
            f' </objectgroup>\n'
            f' <objectgroup id="3" name="blocks">\n{objects}\n </objectgroup>\n</map>\n')


def _paint(width, height, blocks, grid=None, seed=0):
    text = _map_text(width, height, blocks, grid)
    root = ET.fromstring(text)
    wangset, firstgid, _ = terrain.find_map_wangset(HERE / 'x.tmx', root, WANGSET)
    rows = terrain.read_layer(text, 'tiles1')
    cells = terrain.block_cells(root, width, height)

    def is_solid(c, r):
        return not (0 <= c < width and 0 <= r < height) or (c, r) in cells

    report = terrain.paint(rows, wangset, firstgid, (0, 0, width, height), is_solid, seed=seed)
    return rows, report


@pytest.fixture(scope='module')
def wangset():
    return terrain.load_wangset(ET.parse(TSX).getroot(), WANGSET)


def test_parse_parity_reads_the_role_suffix():
    assert terrain.parse_parity('rock_top_sand_odd_row_even_col') == (0, 1)
    assert terrain.parse_parity('rock_interior_even_row_odd_col') == (1, 0)
    assert terrain.parse_parity('rock_ledge_middle_sand') is None
    assert terrain.parse_parity('') is None


def test_desert_tileset_has_one_tile_per_parity_for_each_wangid(wangset):
    assert wangset.type == 'edge'
    assert wangset.colours == {'rock': 1, 'air': 2}
    by_wangid = {}
    for tile in wangset.tiles:
        assert tile.role.startswith('rock_'), tile
        by_wangid.setdefault(tile.wangid, []).append(tile)
    for wangid, tiles in by_wangid.items():
        free = [t for t in tiles if t.parity is None]
        plain = [t for t in tiles if t.parity is not None and t.probability == 1.0]
        if free:
            assert len(tiles) == 1, wangid
        else:
            assert sorted(t.parity for t in plain) == [(0, 0), (0, 1), (1, 0), (1, 1)], wangid
    assert len(by_wangid) == 13
    interior = by_wangid[(1, 0, 1, 0, 1, 0, 1, 0)]
    assert sorted(t.probability for t in interior) == [0.16] * 4 + [1.0] * 4


def test_paint_block_picks_faces_by_neighbours_and_parity():
    rows, report = _paint(7, 5, [(1, 1, 5, 3)])
    assert report.unmatched == [] and report.foreign == []
    assert rows[0] == [0] * 7
    assert rows[1] == [0, 43, 37, 39, 37, 47, 0]       # odd row: sand top, corners
    assert rows[2][0] == 0 and rows[2][1] == 28 and rows[2][5] == 36 and rows[2][6] == 0
    assert rows[2][2] in (18, 24) and rows[2][3] in (20, 22) and rows[2][4] in (18, 24)
    assert rows[3] == [0, 11, 5, 7, 5, 15, 0]           # odd row: undersides, lower corners
    assert rows[4] == [0] * 7


def test_paint_thin_ledges_use_the_parity_free_tiles():
    rows, report = _paint(7, 4, [(1, 1, 3, 1), (5, 2, 1, 1)])
    assert report.unmatched == []
    assert rows[1][1:4] == [29, 30, 31]
    assert rows[2][5] == 32


def test_map_edge_counts_as_solid():
    rows, _ = _paint(3, 6, [(0, 4, 3, 2)])
    assert rows[4] == [38, 40, 38]                     # even row: sand top, no side faces
    assert rows[5][0] in (17, 21) and rows[5][1] in (19, 23)


def test_cell_with_no_matching_tile_is_reported_and_left_alone():
    grid = [[0] * 3 for _ in range(5)]
    grid[2][1] = 999
    rows, report = _paint(3, 5, [(1, 1, 1, 3)], grid)  # one tile wide column: no art for it
    assert [(c, r) for c, r, _ in report.unmatched] == [(1, 1), (1, 3)]
    assert rows[1][1] == 0 and rows[3][1] == 0
    assert [(c, r, raw) for c, r, raw in report.foreign] == [(1, 2, 999)]


def test_foreign_and_flipped_tiles_are_kept_and_open_set_tiles_cleared():
    grid = [[0] * 5 for _ in range(4)]
    grid[1][1] = 0x80000000 | 37   # flipped set tile on a solid cell
    grid[1][2] = 56                # tile of another set on a solid cell
    grid[3][4] = 18                # set tile on an open cell
    grid[3][0] = 61                # other tile on an open cell
    rows, report = _paint(5, 4, [(1, 1, 3, 2)], grid)
    assert rows[1][1] == 0x80000000 | 37 and rows[1][2] == 56
    assert rows[3][4] == 0 and rows[3][0] == 61
    assert {(c, r) for c, r, _ in report.foreign} == {(1, 1), (2, 1)}


def test_existing_variant_is_kept_and_seed_is_repeatable():
    grid = [[0] * 5 for _ in range(5)]
    grid[2][2] = 24
    rows, _ = _paint(5, 5, [(1, 1, 3, 3)], grid)
    assert rows[2][2] == 24
    big = [(1, 1, 30, 30)]
    first, _ = _paint(32, 32, big, seed=3)
    again, _ = _paint(32, 32, big, seed=3)
    assert first == again
    interior = [v for row in first[2:30] for v in row[2:30]]
    variants = sum(v in (21, 22, 23, 24) for v in interior)
    assert 0 < variants < len(interior) // 3


def test_layer_csv_round_trip_keeps_the_text(tmp_path):
    grid = [[1, 2, 3], [4, 5, 6]]
    for props in (False, True):
        text = _map_text(3, 2, [(0, 0, 1, 1)], grid, layer_props=props)
        rows = terrain.read_layer(text, 'tiles1')
        assert rows == grid
        assert terrain.write_layer(text, 'tiles1', rows) == text
        rows[1][2] = 9
        assert '4,5,9\n</data>' in terrain.write_layer(text, 'tiles1', rows)


def test_cli_writes_only_the_layer_data(tmp_path):
    src = tmp_path / 'map.tmx'
    out = tmp_path / 'out.tmx'
    src.write_text(_map_text(7, 5, [(1, 1, 5, 3)]), encoding='utf-8')
    result = subprocess.run(
        [str(HERE / 'run.sh'), 'paint-terrain', str(src), '--layer', 'tiles1', '--wangset', WANGSET,
         '--room', 'room', '--out', str(out)], capture_output=True, text=True)
    assert result.returncode == 0, result.stderr
    assert '15 cell(s) changed' in result.stdout
    before, after = src.read_text().split('\n'), out.read_text().split('\n')
    changed = [i for i, (a, b) in enumerate(zip(before, after)) if a != b]
    assert len(before) == len(after) and changed == [6, 7, 8]


def test_cli_rect_uses_bottom_based_rows(tmp_path):
    src = tmp_path / 'map.tmx'
    src.write_text(_map_text(7, 5, [(1, 1, 5, 3)]), encoding='utf-8')
    result = subprocess.run(
        [str(HERE / 'run.sh'), 'paint-terrain', str(src), '--layer', 'tiles1',
         '--col', '1', '--row', '3', '--w', '5', '--h', '1'], capture_output=True, text=True)
    assert result.returncode == 0, result.stderr
    rows = terrain.read_layer(src.read_text(), 'tiles1')
    assert rows[1] == [0, 43, 37, 39, 37, 47, 0] and rows[2] == [0] * 7
