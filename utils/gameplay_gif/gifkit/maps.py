"""Map sources for a scenario: a room of a TMX map, or a text layout.

TMX (render logic from temp/.../render_room.py): the `blocks` object group becomes static blocks (CollideDownOnlyBlock
and LadderTop are one-way; WoodCrate is solid and draws its idle frame), objects whose name is a registered entity
spawn like in the game (spawn_type spawn_room at once, others when their rectangle enters the camera), objects with a
look in STATIC_LOOKS draw one still frame, everything else is listed in the sidecar as not drawn. Objects with
`hard_mode_only` are skipped unless hard mode is on.

Layout (render logic from temp/.../render_schematic.py), one char per tile, first line = top row:
  X solid block (Timber Woman grass and dirt tiles)   - one-way block   M Mega Man spawn (stands on the cell bottom)
  ' ' or '.' air
"""
from . import assets
from .sources import S
from .world import ENTITY_TYPES, World

# name -> (atlas, region, size in tiles, rows, cols, anchor); still frames for entities with no port
STATIC_LOOKS = {
    'CanonHopper': ('Enemies1', 'CanonHopper/stand', 2, 1, 1, 'bottom_center'),
    'CannoHoney': ('Enemies1', 'CannoHoney/idle', (2, 3.5), 2, 1, 'center'),
    'Bat': ('Enemies1', 'Bat/Hang', 1.5, 1, 1, 'center'),
}

ONE_WAY_BLOCKS = {'CollideDownOnlyBlock', 'LadderTop'}
ENTITY_GROUPS = ('enemies', 'decorations', 'specials', 'hazards', 'items')


class MapInfo:
    def __init__(self):
        self.tiles = None        # RGBA image, Tiled orientation, room size
        self.background = None   # RGBA image (art px) or None
        self.source = ''
        self.not_drawn = []      # (name, x tiles, y tiles)
        self.static = []
        self.player_spawns = {}  # name -> (x, y) bottom center in room px


def load_tmx(tmx_path, room_name, hard_mode=False):
    room = assets.TmxRoom(tmx_path, room_name)
    world = World(room.w, room.h)
    info = MapInfo()
    info.source = f'{tmx_path} room {room_name}'
    info.tiles = room.render_tiles()
    bg = room.background_name()
    info.background = assets.background(bg) if bg else None
    ppm = world.ppm
    for _, o, props in room.objects('blocks'):
        x, y, w, h = room.obj_rect(o)
        name = o.get('name') or 'Block'
        sprite = None
        if name == 'WoodCrate':
            size = S('WOOD_CRATE_SPRITE') * ppm
            sprite = (assets.region('Platforms1', 'WoodCrate/idle'), (size, size))
            world.touch(['WOOD_CRATE_SPRITE'], ['BLOCKS_STATIC'])
        elif name != 'Block':
            world.touch(approx=['BLOCKS_STATIC'])
        world.add_block(x, y, w, h, one_way=name in ONE_WAY_BLOCKS, name=name, sprite=sprite)
    for _, o, props in room.objects('player'):
        x, y, w, h = room.obj_rect(o)
        info.player_spawns[o.get('name')] = (x + w / 2, y)
    for group in ENTITY_GROUPS:
        for _, o, props in room.objects(group):
            name = o.get('name')
            x, y, w, h = room.obj_rect(o)
            if props.get('hard_mode_only') == 'true' and not hard_mode:
                info.not_drawn.append((name + ' (hard mode only)', x / ppm, y / ppm))
                continue
            if name in ENTITY_TYPES:
                eprops = dict(props)
                eprops['rect'] = (x, y, w, h)
                eprops['id'] = o.get('id')
                rps = []
                for k in sorted(props):
                    if k.startswith('return_position'):
                        _, ro, _ = room.object_by_id(props[k])
                        rx, ry, rw, rh = room.obj_rect(ro)
                        rps.append((rx + rw / 2, ry + rh / 2))
                if rps:
                    eprops['return_positions'] = rps
                if props.get('spawn_type') == 'spawn_room':
                    world.spawn(name, eprops)
                else:
                    from .physics import Rect
                    world.pending_spawners.append((Rect(x, y, w, h), name, eprops))
                    world.touch(approx=['ENEMY_SPAWN_CAMERA'])
            elif name in STATIC_LOOKS:
                atlas, reg, size, rows, cols, anchor = STATIC_LOOKS[name]
                ax, ay = (x + w / 2, y) if anchor == 'bottom_center' else (x + w / 2, y + h / 2)
                world.spawn('StaticSprite', {'atlas': atlas, 'region': reg, 'size': size, 'rows': rows,
                                             'cols': cols, 'x': ax, 'y': ay, 'anchor': anchor, 'name': name})
                info.static.append((name, x / ppm, y / ppm))
            else:
                info.not_drawn.append((name, x / ppm, y / ppm))
    world.touch(approx=['TILES_LAYERS_FLAT'])
    return world, info


# Anokolisa_Swamp_Tileset gids used by Timber Woman's room13 (firstgid 1): grass top 6/7/8, dirt 16, walls 11/13
SWAMP_TSX = 'Anokolisa_Swamp_Tileset.tsx'
GRASS_LEFT, GRASS, GRASS_RIGHT, DIRT, WALL_LEFT, WALL_RIGHT = 6, 7, 8, 16, 11, 13


def load_layout(text, background='ForestBKG_v2'):
    from PIL import Image
    rows = [r for r in text.strip('\n').split('\n')]
    width = max(len(r) for r in rows)
    rows = [r.ljust(width) for r in rows]
    T = int(S('PPM'))
    h = len(rows)
    world = World(width * T, h * T)
    info = MapInfo()
    info.source = 'text layout'
    info.background = assets.background(background)
    tiles = Image.new('RGBA', (width * T, h * T), (0, 0, 0, 0))

    def solid(cx, cy):
        # the map edges count as solid, so the ground runs on past the screen
        if cx < 0 or cx >= width:
            return 0 <= cy < h and rows[cy][min(max(cx, 0), width - 1)] == 'X'
        return 0 <= cy < h and rows[cy][cx] == 'X'

    for ty, row in enumerate(rows):
        tx = 0
        while tx < width:
            c = row[tx]
            if c in 'X-':
                end = tx
                while end < width and row[end] == c:
                    end += 1
                y_up = (h - ty - 1) * T
                world.add_block(tx * T, y_up, (end - tx) * T, T, one_way=(c == '-'),
                                name='Block' if c == 'X' else 'CollideDownOnlyBlock')
                tx = end
                continue
            if c == 'M':
                info.player_spawns['M'] = (tx * T + T / 2, (h - ty - 1) * T)
            tx += 1
        for tx, c in enumerate(row):
            if c == 'X':
                if not solid(tx, ty - 1):
                    gid = GRASS_LEFT if not solid(tx - 1, ty) else GRASS_RIGHT if not solid(tx + 1, ty) else GRASS
                else:
                    gid = WALL_LEFT if not solid(tx - 1, ty) else WALL_RIGHT if not solid(tx + 1, ty) else DIRT
            elif c == '-':
                gid = GRASS
            else:
                continue
            tiles.alpha_composite(assets.tileset_tile(SWAMP_TSX, gid - 1), (tx * T, ty * T))
    info.tiles = tiles
    world.touch(approx=['LAYOUT_TILES', 'TILES_LAYERS_FLAT'])
    return world, info
