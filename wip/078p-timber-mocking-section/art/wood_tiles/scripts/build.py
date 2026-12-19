"""Build the TimberWood sheets, the .tsx files and the labeled sheets. Usage: python3 build.py"""
import os
from PIL import Image, ImageDraw
import wood
from wood import up, new, put, turn, flipv, t1, OUT, COLS, MAPPING, NAMES, EXTRAS

PURPLE = (60, 0, 60, 255)
REPO_PNG = '/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section/assets/tiled_maps/png'


def sheet(tiles, cols):
    rows = (len(tiles) + cols - 1) // cols
    im = Image.new('RGBA', (cols * 16, rows * 16), (0, 0, 0, 0))
    for i, t in enumerate(tiles): im.paste(t, ((i % cols) * 16, (i // cols) * 16))
    return im


def tsx(name, png, w, h, count, cols, props):
    lines = ['<?xml version="1.0" encoding="UTF-8"?>',
             '<tileset version="1.10" tiledversion="1.12.2" name="%s" tilewidth="32" tileheight="32" tilecount="%d" columns="%d">' % (name, count, cols),
             ' <image source="%s" width="%d" height="%d"/>' % (png, w, h)]
    for i, pr in sorted(props.items()):
        lines.append(' <tile id="%d">' % i); lines.append('  <properties>')
        for k, v in pr: lines.append('   <property name="%s" value="%s"/>' % (k, v))
        lines.append('  </properties>'); lines.append(' </tile>')
    lines.append('</tileset>')
    open(os.path.join(OUT, name + '.tsx'), 'w').write('\n'.join(lines) + '\n')


def rot(t): return flipv(turn(t))          # the map's rotation (flags V+D): 90 degrees counter-clockwise


def main():
    tiles = wood.tiles()
    inv = {v: k for k, v in MAPPING.items()}
    # 1. compact sheet (8 columns, 1 row; ids 6 and 7 are empty)
    s = sheet(tiles, COLS); up(s, 2).save(os.path.join(OUT, 'TimberWood.png'))
    tsx('TimberWood', 'TimberWood.png', s.width * 2, s.height * 2, COLS, COLS,
        {i: [('piece', NAMES[i]), ('replaces', 'Tileset1 %d' % inv[i])] for i in range(len(tiles))})
    # 2. drop-in sheet: the same tiles at Tileset1's own positions (32 columns, 1024 tiles), the rest transparent
    d = Image.new('RGBA', (512, 512), (0, 0, 0, 0))
    for old, n in MAPPING.items(): d.paste(tiles[n], ((old % 32) * 16, (old // 32) * 16))
    up(d, 2).save(os.path.join(OUT, 'TimberWood_Tileset1Layout.png'))
    tsx('TimberWood_Tileset1Layout', 'TimberWood_Tileset1Layout.png', 1024, 1024, 1024, 32,
        {old: [('piece', NAMES[n])] for old, n in MAPPING.items()})
    # 3. extras
    ex = [f() for _, f, _ in EXTRAS]
    e = sheet(ex, COLS); up(e, 2).save(os.path.join(OUT, 'TimberWood_extras.png'))
    tsx('TimberWood_extras', 'TimberWood_extras.png', e.width * 2, e.height * 2, (len(ex) + COLS - 1) // COLS * COLS, COLS,
        {i: [('piece', EXTRAS[i][0]), ('kind', 'extra'), ('note', EXTRAS[i][2])] for i in range(len(ex))})

    # 4. before / after sheet, 4x of the game px (8x of the NES px)
    Z = 8
    W, H = 1500, 1350
    im = Image.new('RGBA', (W, H), (24, 24, 36, 255)); dr = ImageDraw.Draw(im)
    dr.text((12, 8), 'TimberWood: each Tileset1 tile the map places (left) next to its replacement (right). 4x game px. '
                     'Purple = transparent.', fill=(235, 211, 32))
    dr.text((12, 22), 'Made by Claude Fable 5.2 (AI), directed by the developer; in the palette and style of Ansimuz (pipe forest).',
            fill=(160, 160, 160))
    y = 48
    for old in (122, 123, 124, 130, 99, 870):
        n = MAPPING[old]
        dr.text((12, y), 'Tileset1 %d  ->  TimberWood %d  (%s)' % (old, n, NAMES[n]), fill=(113, 227, 146))
        for k, t in enumerate((t1(old), tiles[n])):
            bg = Image.new('RGBA', (16, 16), PURPLE); bg.alpha_composite(t)
            im.paste(up(bg, Z), (12 + k * (16 * Z + 16), y + 14))
        y += 16 * Z + 26
    x0 = 330; y = 48
    dr.text((x0, y), 'The beam (122 123 124), as placed: flat', fill=(113, 227, 146))
    a = sheet([t1(122), t1(123), t1(124)], 3); b = sheet(tiles[:3], 3)
    im.paste(up(a, Z), (x0, y + 14)); im.paste(up(b, Z), (x0 + 48 * Z + 16, y + 14))
    y += 16 * Z + 30
    dr.text((x0, y), 'Turned by the map (flags V+D): 124 on top, 122 at the bottom', fill=(113, 227, 146))
    va = Image.new('RGBA', (16, 48)); vb = Image.new('RGBA', (16, 48))
    for j, (o, nn) in enumerate(((124, 2), (123, 1), (122, 0))):
        va.paste(rot(t1(o)), (0, j * 16)); vb.paste(rot(tiles[nn]), (0, j * 16))
    im.paste(up(va, Z), (x0, y + 14)); im.paste(up(vb, Z), (x0 + 16 * Z + 16, y + 14))
    # a small wall: 2 flat beams over 3 turned ones over 1 flat (as room6), before and after
    def wall(tl):
        wimg = Image.new('RGBA', (96, 96), (0, 0, 0, 255))
        for r in (0, 16, 80):
            for c in range(6): wimg.paste(tl[c % 3], (c * 16, r))
        for c in range(6):
            for j in range(3): wimg.paste(rot(tl[2 - j]), (c * 16, 32 + j * 16))
        return wimg
    xw = x0 + 2 * (16 * Z + 16) + 20
    dr.text((xw, y), 'Stacked as in room6 (2x game px = half of the tiles above)', fill=(113, 227, 146))
    im.paste(up(wall([t1(122), t1(123), t1(124)]), 4), (xw, y + 14)); im.paste(up(wall(tiles[:3]), 4), (xw + 96 * 4 + 16, y + 14))
    y += 48 * Z + 30
    dr.text((x0, y), 'Extras in a run (each replaces one middle tile)', fill=(113, 227, 146))
    y += 14
    y2 = 16 * Z * 6 + 26 * 6 + 60
    dr.text((12, y2), 'Extras (TimberWood_extras.png; not placed by the map, for variety):', fill=(235, 211, 32))
    for i, (nm, f, note) in enumerate(EXTRAS):
        bg = Image.new('RGBA', (16, 16), PURPLE); bg.alpha_composite(ex[i])
        xx = 12 + (i % 5) * 290; yy = y2 + 18 + (i // 5) * (16 * Z + 44)
        im.paste(up(bg, Z), (xx, yy)); dr.text((xx, yy + 16 * Z + 2), '%d %s' % (i, nm), fill=(113, 227, 146))
        dr.text((xx, yy + 16 * Z + 14), note[:46], fill=(160, 160, 160))
    # the extras in use: a beam run with variants
    run = Image.new('RGBA', (16 * 12, 32), (0, 0, 0, 255))
    seq = [tiles[0], ex[0], tiles[2], tiles[0], ex[2], tiles[2], tiles[0], ex[4], tiles[2], tiles[0], ex[3], tiles[2]]
    seq2 = [tiles[0], tiles[1], tiles[2], tiles[0], ex[1], tiles[2], tiles[0], ex[5], tiles[2], tiles[0], ex[6], tiles[2]]
    for i, t in enumerate(seq): run.paste(t, (i * 16, 0))
    for i, t in enumerate(seq2): run.paste(t, (i * 16, 16))
    im.paste(up(run, 4), (x0, y))
    im.convert('RGB').save(os.path.join(OUT, 'before_after_4x.png'))
    print('built', len(tiles), 'tiles +', len(ex), 'extras')


if __name__ == '__main__':
    main()
