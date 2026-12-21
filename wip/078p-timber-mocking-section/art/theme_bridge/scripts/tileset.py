"""Builds the expansion tileset (32 px tiles, 7 columns, as Ansimuz's pipe_forest.png / .tsx), the 1x pieces and
the labeled 4x sheet that shows each original next to the piece grown from it.
python3 tileset.py [tag]"""
import sys
from PIL import ImageDraw
from kit import *

COLS = 7


def side(a, b):
    t = new(a.width + b.width, max(a.height, b.height)); put(t, a, 0, 0); put(t, b, a.width, 0); return t


def stack(*ims):
    t = new(max(i.width for i in ims), sum(i.height for i in ims)); y = 0
    for i in ims: put(t, i, 0, y); y += i.height
    return t


def row(*ims):
    t = new(sum(i.width for i in ims), max(i.height for i in ims)); x = 0
    for i in ims: put(t, i, x, 0); x += i.width
    return t


def crane_sample():
    t = new(64, 16)
    for i in range(4): put(t, boom(), i * 16, 0)
    return t


# name, image (multiple of 16), kind (new / transition)
PIECES = [
    ('deck_l', deck('l'), 'new'), ('deck_m', deck('m'), 'new'), ('deck_pier', deck('p'), 'transition'), ('deck_r', deck('r'), 'new'),
    ('deck_m_lit', deck('m', True), 'new'), ('rail_lit', rail(True), 'new'), ('rail_dark', rail(False), 'new'),
    ('pier_cap', pier('c'), 'transition'), ('pier_post', pier('m'), 'new'), ('pier_strap', pier('s'), 'new'), ('pier_boot', pier('b'), 'new'),
    ('boot_in_grass', boot_ground(), 'transition'), ('grass_on_rail', grass_rail(), 'transition'), ('pipe_flange', pipe('f'), 'transition'),
    ('collar', collar(), 'transition'), ('collar_port_r', collar_port(), 'transition'), ('collar_port_l', collar_port(left=True), 'transition'),
    ('pipe_h', pipe('h'), 'new'),
    ('pipe_v', pipe('v'), 'new'), ('pipe_elbow', pipe('e'), 'new'), ('panel', panel(), 'new'), ('nest_pod', pod(), 'new'),
    ('flume_m', flume('m'), 'new'), ('flume_end', flume('e'), 'new'),
    ('belt_l', belt('l'), 'new'), ('belt_m', belt('m'), 'new'), ('belt_r', belt('r'), 'new'),
    ('gauge', gauge(), 'new'), ('screen_bars', screen(0), 'new'), ('screen_tree', screen(1), 'new'),
    ('boom', boom(), 'new'), ('mast', mast(), 'new'), ('hook', hook(1), 'new'),
    ('vine_top', vine_top(), 'new'),
    ('plank_cap_l', plank_cap(), 'transition'), ('plank_cap_r', plank_cap(True), 'transition'),
    ('saw', saw(), 'new'),
]


LAYOUT = [
    ['deck_l', 'deck_m', 'deck_pier', 'deck_r', 'deck_m_lit', 'rail_lit', 'rail_dark'],
    ['pier_cap', 'pier_post', 'pier_strap', 'pier_boot', 'boot_in_grass', 'grass_on_rail', 'pipe_flange'],
    ['collar', None, 'collar_port_r', None, 'collar_port_l', None, 'pipe_h'],
    ['pipe_v', 'pipe_elbow', 'flume_m', 'flume_end', 'belt_l', 'belt_m', 'belt_r'],
    ['gauge', 'screen_bars', 'screen_tree', 'boom', 'mast', 'vine_top', 'plank_cap_l'],
    ['panel', 'nest_pod', None, 'saw', None, None, None],
    [None, None, None, None, None, None, None],
    ['plank_cap_r', 'hook', None, None, None, None, None],
    [None, None, None, None, None, None, None],
]


def pack():
    """Place the pieces on the 7-column tile grid by LAYOUT; returns (image at 1x, {name: (col, row, w, h)}, rows)."""
    ims = {n: im for n, im, k in PIECES}; pos = {}
    for r, line in enumerate(LAYOUT):
        for c, n in enumerate(line):
            if n: pos[n] = (c, r, ims[n].width // 16, ims[n].height // 16)
    assert set(pos) == set(ims), set(ims) ^ set(pos)
    cells = [(c + i, r + j) for c, r, w, h in pos.values() for i in range(w) for j in range(h)]
    assert len(cells) == len(set(cells)) and all(c < COLS for c, r in cells)
    rows = len(LAYOUT)
    sheet = new(COLS * 16, rows * 16)
    for name, im, kind in PIECES: put(sheet, im, pos[name][0] * 16, pos[name][1] * 16)
    return sheet, pos, rows


def to_indexed(im):
    """RGBA -> palette PNG with index 0 transparent (pipe_forest.png is a palette PNG too)."""
    cols = sorted({p[:3] for p in im.getdata() if p[3]})
    pal = [(255, 0, 255)] + cols
    out = Image.new('P', im.size, 0)
    out.putpalette([v for c in pal for v in c])
    idx = {c: i + 1 for i, c in enumerate(cols)}
    out.putdata([idx[p[:3]] if p[3] else 0 for p in im.getdata()])
    out.info['transparency'] = 0
    return out


def build_tileset():
    sheet, pos, rows = pack()
    for name, im, kind in PIECES: im.save(os.path.join(OUT, 'pieces_1x', name + '.png'))
    to_indexed(up(sheet, 2)).save(os.path.join(OUT, 'pipe_forest_expansion.png'), transparency=0)
    sheet.save(os.path.join(OUT, 'pipe_forest_expansion_1x.png'))
    kinds = {n: k for n, im, k in PIECES}
    lines = ['<?xml version="1.0" encoding="UTF-8"?>',
             '<tileset version="1.10" tiledversion="1.11.0" name="pipe_forest_expansion" tilewidth="32" tileheight="32" tilecount="%d" columns="%d">' % (rows * COLS, COLS),
             ' <image source="pipe_forest_expansion.png" trans="ff00ff" width="%d" height="%d"/>' % (COLS * 32, rows * 32)]
    for name, (c, r, w, h) in sorted(pos.items(), key=lambda kv: (kv[1][1], kv[1][0])):
        for j in range(h):
            for i in range(w):
                part = name if w * h == 1 else '%s_%d_%d' % (name, i, j)
                lines += [' <tile id="%d">' % ((r + j) * COLS + c + i), '  <properties>',
                          '   <property name="kind" value="%s"/>' % kinds[name],
                          '   <property name="piece" value="%s"/>' % part, '  </properties>', ' </tile>']
    lines.append('</tileset>')
    open(os.path.join(OUT, 'pipe_forest_expansion.tsx'), 'w').write('\n'.join(lines) + '\n')
    return sheet, pos


def trunk_sample(h=3, over=None, oy=16):
    t = new(32, 16 * h, 'k')
    for j in range(h): put(t, sw(13), 0, j * 16); put(t, sw(14), 16, j * 16)
    if over is not None: put(t, over, (32 - over.width) // 2 if over.width < 32 else 0, oy)
    return t


def sheet(tag=None):
    tiles, pos = build_tileset()
    b = half(Image.open(os.path.join(PNG, 'pipe_forest_bkg.png')).convert('RGBA'))
    b_trunk = b.crop((126, 0, 146, 62)); b_pipe = b.crop((2, 80, 82, 104)); b_cry = b.crop((80, 68, 160, 120))
    his_frame = new(48, 32, 'k')
    for i, t_ in enumerate((1, 2, 4)): put(his_frame, pf(t_), i * 16, 0)
    for i, t_ in enumerate((8, 9, 11)): put(his_frame, pf(t_), i * 16, 16)
    ours_frame = his_frame.copy(); put(ours_frame, row(deck('l'), deck('m'), deck('r')), 0, -8 + 0)
    ours_frame2 = new(48, 48, 'k'); put(ours_frame2, row(deck('l'), deck('m'), deck('r')), 0, 0)
    for i, t_ in enumerate((8, 9, 11)): put(ours_frame2, pf(t_), i * 16, 16); put(ours_frame2, pf(t_), i * 16, 32)
    pier_s = stack(deck('p'), pier('c'), pier('s'), pier('b'), boot_ground())
    pier_full = new(48, 80, 'k'); put(pier_full, sw(6), 0, 64); put(pier_full, sw(6), 32, 64); put(pier_full, deck('m'), 0, 0); put(pier_full, deck('m'), 32, 0); put(pier_full, pier_s, 16, 0)
    pipes = new(64, 32, 'k'); put(pipes, pipe('f'), 0, 0); put(pipes, pipe('h'), 16, 0); put(pipes, pipe('h'), 32, 0); put(pipes, flip(pipe('e')), 48, 0); put(pipes, flip(pipe('v')), 48, 16)
    tree_port = new(64, 48, 'k'); put(tree_port, trunk_sample(3, collar_port()), 0, 0); put(tree_port, pipe('h'), 32, 16); put(tree_port, pipe('f'), 48, 16)
    belt_s = new(64, 32, 'k'); put(belt_s, row(belt('l'), belt('m'), belt('m'), belt('r')), 0, 0); put(belt_s, a_coil_short(), 8, 16); put(belt_s, a_coil_short(), 40, 16)
    flume_s = row(flume('m'), flume('m'), flume('m'), flume('e'))
    crane = new(80, 64, 'k'); put(crane, crane_sample(), 0, 8); put(crane, a_block_big(), 48, 0); put(crane, mast(), 56, 32); put(crane, mast(), 56, 48); put(crane, hook(1), 16, 21)
    walls = new(80, 32, 'k')
    put(walls, plank_cap(), 0, 0); put(walls, t1(123), 16, 0); put(walls, t1(124), 32, 0); put(walls, t1(122), 48, 0); put(walls, plank_cap(True), 64, 0)
    put(walls, plank_cap(), 0, 16); put(walls, screen(0), 16, 16); put(walls, gauge(), 32, 16); put(walls, screen(1), 48, 16); put(walls, plank_cap(True), 64, 16)
    t1s = row(t1(122), t1(123), t1(124))
    logrow = row(sw(0), sw(1), sw(2))
    grass = new(48, 32, 'k'); put(grass, sw(6), 0, 0); put(grass, grass_rail(), 16, 0); put(grass, deck('m'), 32, 0)
    for i, t_ in enumerate((15, 9, 9)): put(grass, sw(t_) if i == 0 else pf(t_), i * 16, 16)
    vine_s = new(32, 64, 'k'); put(vine_s, pipe('h'), 16, 0); put(vine_s, pipe('e'), 0, 0); put(vine_s, vine(2), 1, 16) if False else None
    vine_s = new(32, 80, 'k'); put(vine_s, pipe('h'), 16, 0); put(vine_s, pipe('e'), 0, 0); put(vine_s, vine(2), 1, 16)

    rows = [
        ('1. His top rail + Anokolisa log ends', row(pf(2), new(8, 16), logrow), 'Log deck on his rail (deck_l / m / r); the rail gap can hold a light', row(deck('l'), deck('m'), deck('m', True), deck('r'), new(8, 16), rail(True))),
        ('2. His frame and rock', his_frame, 'The same frame with the deck as its top (floor of the village and the mill)', ours_frame2),
        ('3. His clamp on the rail; his thin trunk and strap', row(pf(3), new(8, 16), b_trunk), 'Stilt pier: clamp, cap, log post, metal strap, boot, boot seated in the grass', pier_full),
        ('4. His strapped trunk; the Anokolisa trunk', row(b_trunk, new(8, 16), trunk_sample(3)), 'Tree collar = his strap as a metal band with a light; access panel', row(trunk_sample(3, collar()), new(8, 16), trunk_sample(3, panel(), 8))),
        ('5. His background pipes', b_pipe, 'The same double pipe in front (cable tray); flange where it meets metal; port on a collar', row(pipes, new(8, 16), tree_port)),
        ('6. His machine blocks', row(a_block_big(), new(8, 16), a_block_small()), 'Nest pod (open bay, wood-chip tray), gauge, screens: same face, slots, rivets', row(pod(True, bird_asleep()), new(8, 16), stack(row(gauge(), screen(0)), row(screen(1), a_block_small())))),
        ('7. His crystal plants', b_cry, 'Their three greens are every light, screen and the flume water', row(flume_s, new(8, 16), stack(rail(True).crop((0, 0, 16, 8)), rail(False).crop((0, 0, 16, 8))))),
        ('8. His coil column; the Anokolisa log end', row(stack(pf(0), pf(14)), new(8, 16), sw(1)), 'Conveyor: belt in his reds, rollers shaped as the log ends, his short coil as legs', belt_s),
        ('9. His reds and block face; cave greys', row(pf(9), new(8, 16), cv(17)), 'Saw: red guard, grey blade, a head in his block language', saw()),
        ('10. His rail and big block; Anokolisa rope', row(pf(2), a_block_big(), sw(44)), 'Crane: lattice of thin rails, his block as the cab, the rope as the cable', crane),
        ('11. Tileset1 planks (the boss room walls)', t1s, 'Plank wall capped by his post edge; instruments set in the wall', walls),
        ('12. Anokolisa grass cap; his rail', row(sw(6), pf(2)), 'Ground meets his frame: grass over the rail, then the deck', grass),
        ('13. Anokolisa log end and trunk bark; Tileset1 plank', row(sw(1), sw(13), t1(123)), 'Loose lumber (drawn as sprites / decor, not tiles): log pile, sawn log, plank stack', row(log_pile(5, 4), new(8, 16), log(36), new(8, 16), plank_stack(3))),
        ('14. vine_r4 (kept)', vine(1).crop((0, 16, 16, 48)), 'Vine top: his pipe turns down into a clamp and sheave, then vine_r4 unchanged', vine_s),
    ]
    S = 4; pad = 10; LW = 330; col2 = pad + 360
    hts = [max(a.height, b_.height) * S + 34 for _, a, _, b_ in rows]
    Wd = col2 + 20 + max(b_.width for *_, b_ in rows) * S + pad + 20
    Wd = max(Wd, 1180)
    out = Image.new('RGB', (Wd, sum(hts) + 60 + tiles.height * 4 + 60), (24, 24, 36)); d = ImageDraw.Draw(out)
    d.text((pad, 8), 'theme_bridge: the expansion grown out of Ansimuz\'s "pipe forest" set (4x).  LEFT = original tiles of the stage (Ansimuz, Anokolisa, Tileset1)   RIGHT = expansion pieces', fill=(255, 243, 146))
    d.text((pad, 24), 'Made by Claude Fable 5.2 (AI), directed by the developer; builds on the work of Ansimuz (Mega Bot / pipe forest) and Anokolisa (swamp, cave tiles).', fill=(160, 160, 160))
    y = 46
    for (la, a, lb, b_), h in zip(rows, hts):
        d.text((pad, y), la, fill=(113, 227, 146)); d.text((col2, y), lb, fill=(235, 211, 32))
        for im_, x in ((a, pad), (b_, col2)):
            bg = Image.new('RGBA', im_.size, (0, 0, 0, 255)); bg.alpha_composite(im_)
            out.paste(up(bg, S).convert('RGB'), (x, y + 16))
        y += h
    d.text((pad, y + 4), 'pipe_forest_expansion.png (32 px tiles, 7 columns; shown at 2x; purple = transparent)', fill=(200, 200, 200))
    bg = Image.new('RGBA', tiles.size, (90, 0, 90, 255)); bg.alpha_composite(tiles)
    out.paste(up(bg, 4).convert('RGB'), (pad, y + 22))
    orig = _sheet_plain(); out.paste(up(orig, 4).convert('RGB'), (pad + tiles.width * 4 + 40, y + 22))
    d.text((pad + tiles.width * 4 + 40, y + 4), 'pipe_forest.png by Ansimuz (original, unchanged)', fill=(200, 200, 200))
    out = out.crop((0, 0, Wd, y + 22 + max(tiles.height, 48) * 4 + 12))
    out.save(os.path.join(OUT, 'expansion_sheet_4x.png'))
    if tag: out.save(os.path.join(OUT, 'passes', '%s_sheet.png' % tag))


def _sheet_plain():
    return half(Image.open(os.path.join(PNG, 'pipe_forest.png')).convert('RGBA'))


if __name__ == '__main__':
    os.makedirs(os.path.join(OUT, 'pieces_1x'), exist_ok=True)
    sheet(sys.argv[1] if len(sys.argv) > 1 else None)
