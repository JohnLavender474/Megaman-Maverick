"""Before / after renders at game scale, block-outline proofs and tile-id grids for every designed structure."""
import os, sys
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import kit, layout, structures, render_room_struct as R  # noqa: E402

OUT = os.path.abspath(os.path.join(HERE, '..'))
FIRSTGID = 1116 + 88           # after Anokolisa_Cave_Tileset (firstgid 1116, 88 tiles): the next free gid of the map
ORDER = ['room13_fort', 'room14_hall', 'boss_room', 'room6_mill', 'room5_mill_west', 'room5_stilt', 'mill_facade']
AUTO = ['room1_end', 'room2', 'room3', 'room4', 'room7', 'room8_start']
AUTO_VIEW = {'room1_end': (106, 61, 16, 14), 'room8_start': (212, 35, 16, 14)}


def pair(a, b, vertical):
    gap = 8
    if vertical:
        m = Image.new('RGB', (a.width, a.height * 2 + gap), (90, 0, 90)); m.paste(a, (0, 0)); m.paste(b, (0, a.height + gap))
    else:
        m = Image.new('RGB', (a.width * 2 + gap, a.height), (90, 0, 90)); m.paste(a, (0, 0)); m.paste(b, (a.width + gap, 0))
    return m


def grid_text(p, name, title, view):
    x0, y0, w, h = view
    cells = p.all()
    L = ['# %s' % title, '',
         'Window: tiles x %d..%d, y %d..%d of `TimberWoman_16x14_v4.tmx`. Numbers are StructureKit tile ids (`StructureKit.tsx`); '
         'the gid in the map is id + firstgid (%d if the tileset is added after the four that the map lists). `.` = leave the cell as it is. '
         'No kit tile is flipped or turned: clear the flip flags of the cell.' % (x0, x0 + w - 1, y0, y0 + h - 1, FIRSTGID), '']
    used = set()
    for layer, what in (('tiles1', 'the solid layer: every number replaces a plank tile (Tileset1 122-124) in the same cell'),
                        ('tiles2', 'decor behind the play layer: cells that are empty in this layer today; nothing here is solid'),
                        ('tiles0', 'decor and ladders in front: ladder cells replace Tileset1 130; the rest are empty cells today')):
        rows = []
        any_ = False
        for y in range(y0, y0 + h):
            r = []
            for x in range(x0, x0 + w):
                nm = cells.get((layer, x, y))
                if nm: any_ = True; used.add(nm)
                r.append('%3d' % kit.INDEX[nm] if nm else '  .')
            rows.append('%3d |' % y + ' '.join(r))
        if not any_: continue
        L += ['## Layer `%s` (%s)' % (layer, what), '', '```text', '  y |' + ' '.join('%3d' % (x % 1000) for x in range(x0, x0 + w)) + '   <- x'] + rows + ['```', '']
    L += ['## Legend', '', '| id | piece | kind |', '|---|---|---|']
    for nm in sorted(used, key=lambda n: kit.INDEX[n]): L.append('| %d | `%s` | %s |' % (kit.INDEX[nm], nm, kit.TILES[kit.INDEX[nm]][1]))
    open(os.path.join(OUT, 'grids', name + '.md'), 'w').write('\n'.join(L) + '\n')


def main():
    p = structures.plan()
    assert not p.errors, p.errors
    for d in ('renders', 'proofs', 'grids', 'renders/auto'): os.makedirs(os.path.join(OUT, d), exist_ok=True)
    for k, name in enumerate(ORDER):
        title, view = structures.VIEWS[name]
        vert = view[2] >= 30
        a = R.render(view); b = R.render(view, p)
        pair(a, b, vert).save(os.path.join(OUT, 'renders', '%02d_%s_before_after.png' % (k, name)))
        b.save(os.path.join(OUT, 'renders', '%02d_%s_after.png' % (k, name)))
        pa = R.render(view, None, blocks=True, sprites=False); pb = R.render(view, p, blocks=True, marks=True, sprites=False)
        pair(pa, pb, vert).save(os.path.join(OUT, 'proofs', '%02d_%s_blocks_before_after.png' % (k, name)))
        grid_text(p, '%02d_%s' % (k, name), title, view)
    for name in AUTO:
        view = AUTO_VIEW.get(name, name)
        pair(R.render(view), R.render(view, p), False).save(os.path.join(OUT, 'renders', 'auto', name + '_before_after.png'))
    print('renders, proofs, grids written')


if __name__ == '__main__':
    main()
