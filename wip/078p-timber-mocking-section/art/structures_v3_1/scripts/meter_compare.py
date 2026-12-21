"""v3.1: the before / after sheets of the generator meter (v3 is read from ../../structures_v3, nothing is written there).
  meter_before_after_4x.png               the meter on its trunk, v3 and v3.1 (three frames), 4 px per NES px, and at game scale
  mother_room_window_before_after_4x.png  the bay of mother_room with the generator tree, v3 and v3.1, 4 px per NES px
  meter_in_rooms_before_after_4x.png      the same for room15 and room14 S6
"""
import os
from PIL import Image, ImageDraw
import kit3

HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.abspath(os.path.join(HERE, '..')); V3 = os.path.abspath(os.path.join(OUT, '..', 'structures_v3'))
BG = (24, 24, 40); FG = (235, 235, 235)
T = kit3.T


def old_tiles():
    im = Image.open(os.path.join(V3, 'StructureKit_v3_1x.png')).convert('RGBA')
    names = [ln.split('`')[1] for ln in open(os.path.join(V3, 'tiles.md')) if ln.startswith('| ') and '`' in ln]
    return {n: im.crop(((i % 10) * 16, (i // 10) * 16, (i % 10) * 16 + 16, (i // 10) * 16 + 16)) for i, n in enumerate(names)}


def tree(get, tl, tr, bl='gen_bl', br='gen_br'):
    g = Image.new('RGBA', (32, 80), (0, 0, 0, 255))
    rows = (('trunk_strap_l', 'trunk_strap_r'), (tl, tr), (bl, br), ('trunk_l', 'trunk_r'), ('trunk_strap_l', 'trunk_strap_r'))
    for j, (a, b) in enumerate(rows): g.paste(get(a), (0, j * 16)); g.paste(get(b), (16, j * 16))
    tv = get('tray_v'); g.alpha_composite(tv, (0, 48))
    return g


def sheet(title, cells, path, pad=12):
    """cells: rows of (label, image)."""
    w = max(sum(im.width + pad for _, im in row) for row in cells) + pad
    h = 30 + sum(max(im.height for _, im in row) + 22 + pad for row in cells)
    out = Image.new('RGB', (w, h), BG); d = ImageDraw.Draw(out); d.text((pad, 8), title, fill=FG)
    y = 30
    for row in cells:
        x = pad
        for lab, im in row:
            d.text((x, y), lab, fill=FG); out.paste(im.convert('RGB'), (x, y + 16)); x += im.width + pad
        y += max(im.height for _, im in row) + 22 + pad
    out.save(path)


def up(im, s): return im.resize((im.width * s, im.height * s), Image.NEAREST)


def crop_room(folder, name, box):
    """box in NES px of the room picture; the _2x.png has 2 px per NES px. Returns the crop at 4 px per NES px."""
    im = Image.open(os.path.join(folder, 'mockups', name + '_2x.png')).convert('RGB')
    return up(im.crop(tuple(v * 2 for v in box)), 2)


def main():
    old = old_tiles(); og = lambda n: old[n]
    a = tree(og, 'gen_tl', 'gen_tr'); b = [tree(T, 'gen_tl', 'gen_tr'), tree(T, 'gen_tl_f1', 'gen_tr_f1'), tree(T, 'gen_tl_f2', 'gen_tr_f2'), tree(T, 'gen_tl', 'gen_tr_up', br='gen_br_on')]
    sheet('Generator meter: v3 (before) and v3.1 (after). Top: 4 px per NES px. Bottom: game scale (2 px per NES px). Ids unchanged (222-233).',
          [[('v3', up(a, 4)), ('v3.1 rest', up(b[0], 4)), ('v3.1 frame 1', up(b[1], 4)), ('v3.1 frame 2', up(b[2], 4)), ('v3.1 gland + 2nd plug', up(b[3], 4))],
           [('v3', up(a, 2)), ('v3.1', up(b[0], 2)), ('f1', up(b[1], 2)), ('f2', up(b[2], 2)), ('gland', up(b[3], 2))]],
          os.path.join(OUT, 'meter_before_after_4x.png'))
    box = (160, 16, 240, 128)
    sheet('mother_room, the right bay: v3 (before) and v3.1 (after), 4 px per NES px',
          [[('v3', crop_room(V3, 'mother_room', box)), ('v3.1', crop_room(OUT, 'mother_room', box))]], os.path.join(OUT, 'mother_room_window_before_after_4x.png'))
    b15 = (16, 48, 128, 160); b14 = (128, 16, 208, 128)
    sheet('room15 (the bay) and room14 S6 (the generator tree by the pump house): v3 and v3.1, 4 px per NES px',
          [[('room15 v3', crop_room(V3, 'room15', b15)), ('room15 v3.1', crop_room(OUT, 'room15', b15))],
           [('room14 S6 v3', crop_room(V3, 'room14_s6', b14)), ('room14 S6 v3.1', crop_room(OUT, 'room14_s6', b14))]], os.path.join(OUT, 'meter_in_rooms_before_after_4x.png'))


if __name__ == '__main__':
    main()
