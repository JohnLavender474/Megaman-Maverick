"""Build StructureKit.png (+ 1x copy), StructureKit.tsx, the labeled sheet, the concept sheet and the seam matrix."""
import os, sys
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import kit, layout  # noqa: E402

OUT = os.path.abspath(os.path.join(HERE, '..'))
BG = (24, 24, 36, 255)
INK = (235, 211, 32)
INK2 = (190, 190, 200)


def sheet():
    n = len(kit.TILES); cols = kit.COLS; rows = (n + cols - 1) // cols
    one = Image.new('RGBA', (cols * 16, rows * 16), (0, 0, 0, 0))
    for i, (nm, kind, im, note) in enumerate(kit.TILES): one.paste(im, ((i % cols) * 16, (i // cols) * 16))
    one.save(os.path.join(OUT, 'StructureKit_1x.png'))
    two = one.resize((one.width * 2, one.height * 2), Image.NEAREST)
    two.save(os.path.join(OUT, 'StructureKit.png'))
    x = ['<?xml version="1.0" encoding="UTF-8"?>',
         '<tileset version="1.10" tiledversion="1.11.0" name="StructureKit" tilewidth="32" tileheight="32" tilecount="%d" columns="%d">' % (rows * cols, cols),
         ' <image source="StructureKit.png" width="%d" height="%d"/>' % (two.width, two.height)]
    for i, (nm, kind, im, note) in enumerate(kit.TILES):
        x += [' <tile id="%d">' % i, '  <properties>', '   <property name="piece" value="%s"/>' % nm,
              '   <property name="kind" value="%s"/>' % kind, '  </properties>', ' </tile>']
    x.append('</tileset>')
    open(os.path.join(OUT, 'StructureKit.tsx'), 'w').write('\n'.join(x) + '\n')
    # labeled sheet, 4x
    s = 4; cw, chh = 16 * s + 44, 16 * s + 26
    lab = Image.new('RGBA', (cols * cw + 16, rows * chh + 40), BG)
    d = ImageDraw.Draw(lab)
    d.text((8, 6), 'StructureKit: %d tiles (4x). id name; magenta = transparent; s = solid, d = decor (never on a solid cell), c = climb' % n, fill=INK)
    for i, (nm, kind, im, note) in enumerate(kit.TILES):
        x0, y0 = 8 + (i % cols) * cw, 28 + (i // cols) * chh
        cell = Image.new('RGBA', (16, 16), (110, 30, 110, 255)); cell.alpha_composite(im)
        lab.paste(cell.resize((16 * s, 16 * s), Image.NEAREST), (x0, y0))
        d.text((x0, y0 + 16 * s + 1), '%d %s' % (i, nm), fill=INK2 if kind == 'solid' else (120, 230, 150))
        d.text((x0 + 16 * s + 3, y0), kind[0], fill=INK2)
    lab.convert('RGB').save(os.path.join(OUT, 'StructureKit_sheet_4x.png'))
    return n


def compose(rows, scale=1):
    """rows: lists of tile names ('.' = empty) -> RGBA image at 1x."""
    w = max(len(r) for r in rows)
    im = Image.new('RGBA', (w * 16, len(rows) * 16), (0, 0, 0, 0))
    for j, r in enumerate(rows):
        for i, nm in enumerate(r):
            if nm != '.': im.alpha_composite(kit.T(nm), (i * 16, j * 16))
    return im


def G(text):
    return [ln.split() for ln in text.strip().split('\n')]


CONCEPTS = [
    ('1. Gatehouse: two towers under one gantry beam, the sign, the emblem, lamps', G('''
beam_l    beam_m    beam_m2 beam_m  sign_l    sign_m sign_r    beam_m  beam_m2 beam_m beam_r
emblem_tl emblem_tr brace_r .       lamp_hang .      lamp_hang .       brace_l win_tl win_tr
emblem_bl emblem_br .       .       .         .      .         .       .       win_ml win_mr
pvb_l     pvb_r     .       .       .         .      .         .       .       win_bl win_br
pv_l      win_s     .       .       .         .      .         .       .       pvb_l  pvb_r
cha_l     chb_r     .       .       .         .      .         .       .       cha_l  chb_r
foot_l    foot_r    .       .       .         .      .         .       .       foot_l foot_r
''')),
    ('2. Lookout: a post tower with a catwalk, railing, ladder', G('''
.       rail_l  rail_m  rail_m     rail_r  .
beam_l  node    beam_m  ladder_top node    beam_r
brace_l post_mid .      ladder     post_mid brace_r
.       post_collar . ladder     post_collar .
.       post_emblem . ladder     post_mid .
.       post_base . ladder     post_base .
''')),
    ('3. Stilt hut: a booth with a roof on a deck on posts', G('''
.       roof_l  roof_m   roof_r   .
.       pv_l    win_s    pv_r     .
.       foot_l  foot_m   foot_r   .
beam_l  node    beam_m2  node     beam_r
brace_l post_mid lamp_hang post_mid brace_r
.       post_base .      post_base .
''')),
    ('4. Mill wall: bays between posts, floor lines, hatch, vents', G('''
node     beam_m  beam_m2 beam_m  beam_m  node     beam_m  beam_m2 node
post_mid cha     chb     cha     chb     post_mid win_tl  win_tr  post_mid
post_mid2 cha    chb     cha     chb     post_mid2 win_bl win_br  post_mid2
node     beam_m  beam_m2 beam_m  beam_m  node     beam_m  beam_m2 node
post_mid lamp    door_tl door_tr lamp    post_mid vent    pv      post_mid
post_mid2 pv     door_bl door_br pv      post_mid2 pv     pv      post_mid2
deck_m   deck_m  deck_m  deck_m  deck_m  deck_clamp deck_m deck_m deck_m
''')),
    ('5. Log retaining wall under a deck', G('''
deck_l  deck_m deck_clamp deck_m deck_m deck_clamp deck_m deck_r
ph_l    biglog post_mid   biglog biglog post_mid   biglog ph_r
ph_l    biglog post_mid2  biglog biglog post_mid2  biglog ph_r
ph_l    ph     post_mid   vent   ph     post_mid   ph     ph_r
''')),
    ('6. Lumber yard: crates and stacks as platforms', G('''
.        .        .     .     crate      .          .
crate_tl crate_tr .     stack stack      logs_strap logs
crate_bl crate_br crate stack stack      logs       logs_strap
''')),
    ('7. Crane gantry: hazard rail, pulley, hook; hanging pylon; awning', G('''
node      beam_m beam_haz node   beam_haz beam_m2 node        beam_m beam_r
post_mid  awn_l  awn_m    pulley awn_r    .       post_collar .      .
post_haz  .      .        rope   .        .       post_emblem .      .
post_pend .      .        hook   .        .       post_haz    .      .
.         .      .        .      .        .       post_pend   .      .
''')),
    ('8. Truss roof (a beam two tiles deep) with lamps', G('''
beam_l  beam_m  beam_m2 beam_m  beam_m  beam_m2 beam_m  beam_r
truss_a truss_b truss_a truss_b truss_a truss_b truss_a truss_b
.       lamp_hang .     .       lamp_hang .     .       lamp_hang
''')),
    ('9. Hall interior (decor layer): back wall, back posts, dado, emblem', G('''
beam_m    node      beam_m    beam_m    beam_m    node      beam_m
back      back_post back      back      back      back_post back
back_win  back_post emblem_tl emblem_tr back      back_post back_win
back      back_post emblem_bl emblem_br back      back_post back
back_rail back_post back_rail back_rail back_rail back_post back_rail
back_h    back_post back_h    back_h    back_h    back_post back_h
''')),
]


def concept():
    s = 4; pad = 24
    ims = [(t, compose(r)) for t, r in CONCEPTS]
    colw = [0, 0]; colh = [0, 0]; place = []
    for k, (t, im) in enumerate(ims):
        c = 0 if colh[0] <= colh[1] else 1
        place.append((c, colh[c]))
        colh[c] += im.height * s + 44; colw[c] = max(colw[c], im.width * s)
    W = colw[0] + colw[1] + pad * 3; H = max(colh) + 70
    out = Image.new('RGBA', (W, H), BG); d = ImageDraw.Draw(out)
    d.text((pad, 10), "Timber Woman's lumber facility: the design language of the structures (concept sheet, 4x; every piece is a StructureKit tile)", fill=INK)
    d.text((pad, 26), 'Made by Claude Fable 5.2 (AI), directed by the developer; in the style and palette of Ansimuz (Mega Bot / pipe forest); wood tones of the Anokolisa tiles.', fill=INK2)
    for (t, im), (c, y) in zip(ims, place):
        x0 = pad + (colw[0] + pad if c else 0); y0 = 56 + y
        d.text((x0, y0), t, fill=INK)
        blk = Image.new('RGBA', im.size, (0, 0, 0, 255)); blk.alpha_composite(im)
        out.paste(blk.resize((im.width * s, im.height * s), Image.NEAREST), (x0, y0 + 16))
    out.convert('RGB').save(os.path.join(OUT, 'concept_sheet_4x.png'))


class Fake:
    """A tiny map for the autotiler: V = turned beam cell, H = flat beam cell, # = ground block."""

    def __init__(self, text):
        self.wood = {}; self.ground = set(); self.ladders = set()
        for y, ln in enumerate(text.strip('\n').split('\n')):
            for x, ch in enumerate(ln):
                if ch in 'VH': self.wood[(x, y)] = (ch, 'rml'[y % 3] if ch == 'V' else 'lmr'[x % 3])
                if ch == '#': self.ground.add((x, y))
        self.size = (max(len(l) for l in text.strip('\n').split('\n')), len(text.strip('\n').split('\n')))

    def solid(self, x, y): return (x, y) in self.ground


SHAPES = '''
V..HHHHH..VV..VVV..HHHHHH..V.....V..HHHH...HHHHHHH
V..V...V..VV..VVV..HHHHHH..HHHHHHH..HHHH...V..V..V
V..V...V..VV..VVV..........V.....V..HHHH...V..V..V
V..V...V..VV..VVV..HHHHHH..V.....V..HHHH...HHHHHHH
V......V..VV..VVV..HHHHHH..HHHHHHH.........V..V..V
V......V..........HHHHHHH..V.....V..VVHHH..V..V..V
##################.HHHHHH.##################.#####
'''


def seam_matrix():
    s = 2
    core = ['post_mid', 'post_collar', 'node', 'beam_m', 'beam_m2', 'beam_haz', 'sign_m', 'truss_a', 'truss_b', 'pv', 'pvb', 'ph',
            'cha', 'chb', 'cap_m', 'deck_m', 'sill_m', 'foot_m', 'roof_m', 'logs', 'biglog', 'stack', 'win_s', 'vent', 'crate']
    n = len(core); gap = 4
    cw, chh = 32 + gap, 16 + gap
    hm = Image.new('RGBA', (n * cw + 20, n * chh + 20), (0, 0, 0, 255))
    for j, a in enumerate(core):
        for i, b in enumerate(core):
            hm.alpha_composite(kit.T(a), (20 + i * cw, 20 + j * chh)); hm.alpha_composite(kit.T(b), (36 + i * cw, 20 + j * chh))
    cw2, ch2 = 16 + gap, 32 + gap
    vm = Image.new('RGBA', (n * cw2 + 20, n * ch2 + 20), (0, 0, 0, 255))
    for j, a in enumerate(core):
        for i, b in enumerate(core):
            vm.alpha_composite(kit.T(a), (20 + i * cw2, 20 + j * ch2)); vm.alpha_composite(kit.T(b), (20 + i * cw2, 36 + j * ch2))
    f = Fake(SHAPES); cells = layout.autotile(f)
    sh = Image.new('RGBA', (f.size[0] * 16, f.size[1] * 16), (0, 0, 0, 255))
    for (l, x, y), nm in cells.items(): sh.alpha_composite(kit.T(nm), (x * 16, y * 16))
    for (x, y) in f.ground: sh.alpha_composite(Image.new('RGBA', (16, 16), (40, 60, 40, 255)), (x * 16, y * 16))
    W = max(hm.width, vm.width + sh.width + 30) * s + 40
    out = Image.new('RGBA', (W, (hm.height + max(vm.height, sh.height + 40)) * s + 130), BG); d = ImageDraw.Draw(out)
    d.text((16, 8), 'Seam matrix (2x). A: every core tile (row) with every core tile to its right (column). Tiles: ' + ', '.join(core[:13]), fill=INK)
    d.text((16, 22), '   ' + ', '.join(core[13:]) + '. Parts either continue pixel for pixel or end in a black gap / a closed metal edge.', fill=INK)
    out.paste(hm.resize((hm.width * s, hm.height * s), Image.NEAREST), (16, 40))
    y2 = 40 + hm.height * s + 30
    d.text((16, y2 - 16), 'B: every core tile (column) with every core tile below it (row order as A)', fill=INK)
    out.paste(vm.resize((vm.width * s, vm.height * s), Image.NEAREST), (16, y2))
    x2 = 16 + vm.width * s + 40
    d.text((x2, y2 - 16), 'C: shapes laid by the autotiler alone (scripts/layout.py): post, portal, walls 2 and 3 wide, decks, trusses, frames, a 3-deep mass, a grid', fill=INK)
    out.paste(sh.resize((sh.width * s, sh.height * s), Image.NEAREST), (x2, y2))
    out.convert('RGB').save(os.path.join(OUT, 'seam_matrix.png'))


def tiles_md():
    L = ['# StructureKit: the tiles', '', 'Written by `scripts/build.py`. Tile ids as in `StructureKit.tsx` (10 columns, 32 px tiles).', '',
         '| id | piece | kind | what |', '|---|---|---|---|']
    for i, (nm, kind, im, note) in enumerate(kit.TILES): L.append('| %d | `%s` | %s | %s |' % (i, nm, kind, note))
    open(os.path.join(OUT, 'tiles.md'), 'w').write('\n'.join(L) + '\n')


if __name__ == '__main__':
    print('tiles', sheet()); concept(); seam_matrix(); tiles_md()
