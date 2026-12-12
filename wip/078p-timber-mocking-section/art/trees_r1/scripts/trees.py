"""Robotic trees, round 1 (Timber Woman). Builds every art file of this round from hand-set pixel maps.

  python3 trees.py   -> ../Anokolisa_Swamp_Tileset.png (edited copy, same layout as the original)
                        ../TimberRoboTrees_new.png + ../TimberRoboTrees_new.tsx (new variant tiles, light frames)
                        ../frames/<name>_f<k>.png (light animation frames, one tile each)

All art is drawn at 1 art px = 1 NES px (16x16 per tile) and doubled to the 2 px grid of the tilesets.
Nothing in the repo is written; the original tileset is only read.
"""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.abspath(os.path.join(HERE, '..'))
REPO = os.path.abspath(os.path.join(OUT, '..', '..', '..', '..'))
WT = os.path.join(REPO, '.worktrees', 'mega-refactor-078p-timber-mocking-section')
SRC = os.path.join(WT, 'assets/tiled_maps/png/Anokolisa_Swamp_Tileset.png')
COLS = 5

def rgb(h): return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)

# --- colors -------------------------------------------------------------------------------------------------
# '#', 'a', 'b' are the ORIGINAL tileset's colors (not exact NES values; old art keeps its look). All others NES.
PAL = {
    '.': (0, 0, 0, 0),
    '#': rgb('000000'),
    'a': rgb('794100'),   # bark shadow (original)
    'b': rgb('C37100'),   # bark light (original)
    'm': rgb('7C7C7C'),   # metal mid
    'M': rgb('BCBCBC'),   # metal light
    'W': rgb('F8F8F8'),   # glint, rivet head, socket face
    'p': rgb('FCE0A8'),   # pale inner bark: the thickness of the peeled bark, cut wood
    'G': rgb('00A800'), 'g': rgb('005800'),   # green cord (vine_r4)
    'U': rgb('0058F8'), 'u': rgb('0000BC'),   # blue cord (vine_r4)
}
CYAN = (rgb('00E8D8'), rgb('008888'), rgb('004058'))   # on, dim, off
RED = (rgb('F83800'), rgb('A81000'), rgb('A81000'))    # on, dim, off (hatch warning light; off = dim)
ON, DIM, OFF = 0, 1, 2
UNLIT = {'1': CYAN[OFF], '2': CYAN[OFF], '3': CYAN[OFF], 'r': RED[OFF]}

# --- helpers ------------------------------------------------------------------------------------------------
def load_src(): return Image.open(SRC).convert('RGBA')

def tile_rows(src, i):
    """a tile of the original tileset as 16 strings (reads every second px; the sheet is on the 2 px grid)."""
    inv = {v: k for k, v in PAL.items() if k in '#ab'}
    rows = []
    for y in range(16):
        s = ''
        for x in range(16):
            c = src.getpixel(((i % COLS) * 32 + x * 2, (i // COLS) * 32 + y * 2))
            s += '.' if c[3] == 0 else inv[c]
        rows.append(s)
    return rows

def pair(src, l, r): return [a + b for a, b in zip(tile_rows(src, l), tile_rows(src, r))]

def overlay(base, ov, y0=0):
    """ov: strings as wide as base; ' ' keeps the base px."""
    out = list(base)
    for j, row in enumerate(ov):
        assert len(row) == len(base[0]), (len(row), row)
        out[y0 + j] = ''.join(b if o == ' ' else o for b, o in zip(out[y0 + j], row))
    return out

def split(rows): return [r[:16] for r in rows], [r[16:] for r in rows]

def to_img(rows, lights=None):
    lights = lights or UNLIT
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            im.putpixel((x, y), lights[ch] if ch in lights else PAL[ch])
    return im.resize((32, 32), Image.NEAREST)

# --- edits of the existing trunk tiles (ids of Anokolisa_Swamp_Tileset) --------------------------------------
# steel shows in the bark cracks of every trunk tile (mid 13|14 repeats up the trunk, so the touch is small)
CRACKS = [
    "                                ",
    "                                ",
    "                                ",
    "                                ",
    "                                ",
    "          m                     ",
    "          M           m         ",
    "          m           m         ",
    "                                ",
    "                   m            ",
    "                   m            ",
]
# top 8|9: a riveted steel collar shows between strips of bark (echo of the bands on the background trunks)
TOP = [
    "     ###########################",   # r10
    "     MMMMMaaMMMM#MMmmmamm#mmmm##",   # r11
    "     mWmmmaamWmm#ammWmaam#mmWm##",   # r12
    "     ####a#######a###aa#########",   # r13
]
# base 18|19: a bolted steel foot under peeled bark, and one root that is a ribbed conduit
BASE = [
    "        ##a####                 ",   # r9
    "       #MMaMMMmp                ",   # r10
    "       #MWMMMWmp                ",   # r11
    "      ##MMMMMMmp             ## ",   # r12
    "      #MMMMMMMmpp           #Mm#",   # r13
    "      #MWMMMMWmpa           #mm#",   # r14
    "      #Mmmmmmmmpa           #Mm#",   # r15
]

def edited_tiles(src):
    mid = overlay(pair(src, 13, 14), CRACKS)
    top = overlay(pair(src, 8, 9), TOP, 10)
    base = overlay(overlay(pair(src, 18, 19), CRACKS), BASE, 9)
    out = {}
    out[13], out[14] = split(mid)
    out[8], out[9] = split(top)
    out[18], out[19] = split(base)
    return out

# --- new variant tiles --------------------------------------------------------------------------------------
# trunk variants are overlays on the edited mid pair (13|14); '1' '2' '3' 'r' are the light slots
PEEL = [   # big peeled patch: riveted plates, panel seams, a column of three lights; bark splinters and a hanging strip
    "                                ",
    "          ##a###                ",
    "        ###MaMMm####            ",
    "       ##MMMaMMm#mmm##a         ",
    "       #MWMWMMMm#mmmMm#p        ",
    "      b#bbMWMMMm#m11mmpp        ",
    "      ####MWMMMm#m11mmp         ",
    "      #Mmmmmmmmm#mmmmmp         ",
    "      ###########m22mmpp        ",
    "      ##MMMWMMMm#m22mmmp        ",
    "       #MMMWMMMm#mmmaap         ",
    "       #MWMMMMMm#m33m#p         ",
    "       bpMMMMbMm#m33mp          ",
    "        ppbMMbmm#bMpp           ",
    "        #pa#pbpppbpp            ",
    "         pa                     ",
]
HATCH = [  # junction box: hinged door, a red warning light, a socket for a vine plug
    "                                ",
    "                                ",
    "         ####a########          ",
    "        #mmmmammmmmmmmmp        ",
    "        #mMMMMMMM#mrrmmp        ",
    "        #mMWMMMMM#mrrmmp        ",
    "       ##mMMMMMMM#mmmmmpp       ",
    "       #mmMMMMMmM#MMMMMmp       ",
    "       #mmMMMMMmM#M#M#Mmp       ",
    "       ##mMMMMMMM#M#M#Mp        ",
    "        #mMWMMMMM#M#M#Mp        ",
    "        #mMMMMMMm#MMMMMp        ",
    "        #mmmmmmmmmmmmmbp        ",
    "        pppbpppppppppbp         ",
    "            pa                  ",
    "                                ",
]
SMALL_L = [  # left tile only: a small peel with one light
    "                                ",
    "                                ",
    "                                ",
    "                                ",
    "         ####                   ",
    "        #MMMm#                  ",
    "        #M11mp                  ",
    "        #M11mp                  ",
    "        #MMmmp                  ",
    "        #MWmmp                  ",
    "         pppp                   ",
    "          pa                    ",
]
SMALL_R = [  # right tile only (the shadow side): a slit with a light and a rivet
    "                                ",
    "                                ",
    "                      ###       ",
    "                     #mmm#      ",
    "                     #m22p      ",
    "                     #m22p      ",
    "                     #mmmp      ",
    "                     #mMmp      ",
    "                      ppp       ",
]
CONDUIT = [  # right tile only: a long split with a ribbed conduit inside (static)
    "                                ",
    "                        ##      ",
    "                       #Mm#     ",
    "                       #Mmp     ",
    "                       #WMp     ",
    "                       #Mmp     ",
    "                       #Mmp     ",
    "                       #mmp     ",
    "                       #Mmp     ",
    "                       #Mmp     ",
    "                       #WMp     ",
    "                       #Mmp     ",
    "                       #Mmp     ",
    "                        pp      ",
]
# stump: an overlay on the edited base pair (18|19); the saw cut shows pale wood rings and a steel core with a light
STUMP = [
    "................................",
    ".........##############.........",
    "......###pppppppppppppp###......",
    ".....#pppppbbbbbbbbbbpppppp#....",
    "....#ppppbbp##mmmmmm##pbbppp#...",
    "....#pppbpp#mMW1111Mmm#ppbpp#...",
    "....#ppppbbp##mmmmmm##pbbppp#...",
    "....#apppppbbbbbbbbbbppppppa#...",
    ".aa##aaapppppppppppppppppaaaa#..",
    "         aaaaaaaaaaaaaaaa       ",
]
# branch (new; the stage had no branch art): 16 px tiles, transparent around the limb
BRANCH_MID = [
    "................",
    "................",
    "................",
    "################",
    "bbbbbbbabbbbbbbb",
    "bbabbbbbbbbbabbb",
    "bbbbbb###bbbbbbb",
    "abbbbbbbbbab##bb",
    "aaabbbaaaaaaaaab",
    "a##aaaaaaa#aaaaa",
    "aaaaaa#aaaaaaaaa",
    "aa#aaaaaaaaa##aa",
    "################",
    "................",
    "................",
    "................",
]
BRANCH_CABLE = [   # the wiring leaves the limb here: four cords at the x of vine_r4 `top` (1-2, 5-6, 9-10, 13-14)
    "................",
    "................",
    "................",
    "################",
    "bbbbbbbabbbbbbbb",
    "bb##########abbb",
    "b#MWMMMMMMWMp#bb",
    "a#mmmmmmmmmmp#bb",
    "##Gg##Uu##Gg##Uu",
    "#GGg#UUu#GGg#UUu",
    "#Gg##Uu##Gg##Uu#",
    "#Gg##Uu##Gg##Uu#",
    "#Gg##Uu##Gg##Uu#",
    "#Gg##Uu##Gg##Uu#",
    "#Gg##Uu##Gg##Uu#",
    "#Gg##Uu##Gg##Uu#",
]
BRANCH_END = [     # sawn end (left end; flip for a right end): wood rings around a steel core
    "................",
    "................",
    "................",
    "....############",
    "..##pp#bbbbbbbbb",
    ".#pppp#bbbabbbbb",
    ".#pmMpp#bbbbbbbb",
    "#ppMWMp#bbbbabbb",
    "#ppmMmp#aaaaaaaa",
    ".#pmmpp#aaa#aaaa",
    ".#pppp#aaaaaaaaa",
    "..##pp#aaaaa##aa",
    "....############",
    "................",
    "................",
    "................",
]
JOIN_L = [   # on the left trunk tile: a limb grows out to the left (cols 0-6)
    "                                ",
    "                                ",
    "                                ",
    "#######                         ",
    "bbbbbbba                        ",
    "bbabbbbba                       ",
    "bbbbbbbbb                       ",
    "abbbbbabb                       ",
    "aaabbbaab                       ",
    "a##aaaaab                       ",
    "aaaaaa#aa                       ",
    "aa#aaaaa                        ",
    "######a                         ",
]
JOIN_R = [   # on the right trunk tile: a limb grows out to the right
    "                                ",
    "                                ",
    "                                ",
    "                          ######",
    "                         abbbbbb",
    "                        aabbbabb",
    "                        aaabbbbb",
    "                        aaaabbbb",
    "                        aaaaaaab",
    "                        #aaaa#aa",
    "                        aaaaaaaa",
    "                         aa#aaaa",
    "                          ######",
]

# light animations: name -> 4 steps of (duration ms, {slot: state}). Loops: peel 1200, hatch 1600, small_l 1600,
# small_r 800, stump 1600 ms; all of them fit a common loop of 4800 ms (the preview GIF).
ANIMS = {
    'peel':    [(200, {'1': ON, '2': DIM, '3': OFF}), (200, {'1': OFF, '2': ON, '3': DIM}),
                (200, {'1': DIM, '2': OFF, '3': ON}), (600, {'1': DIM, '2': DIM, '3': DIM})],
    'hatch':   [(700, {'r': ON}), (200, {'r': OFF}), (200, {'r': ON}), (500, {'r': OFF})],
    'small_l': [(500, {'1': ON}), (150, {'1': DIM}), (800, {'1': OFF}), (150, {'1': DIM})],
    'small_r': [(100, {'2': ON}), (100, {'2': OFF}), (100, {'2': ON}), (500, {'2': OFF})],
    'stump':   [(300, {'1': ON}), (300, {'1': DIM}), (700, {'1': OFF}), (300, {'1': DIM})],
}

def light_map(states):
    m = dict(UNLIT)
    for slot, st in states.items():
        m[slot] = (RED if slot == 'r' else CYAN)[st]
    return m

# layout of the new tileset: 8 columns. Rows 0-3 = animation steps 0-3 of the tile in that column; row 4 static.
NEW_COLS = 8
ANIM_COLS = ['peel_l', 'peel_r', 'hatch_l', 'hatch_r', 'small_l', 'small_r', 'stump_l', 'stump_r']
STATIC = ['join_l', 'join_r', 'branch_mid', 'branch_cable', 'branch_end', 'conduit_r']

def build():
    src = load_src()
    ed = edited_tiles(src)
    mid = ed[13] and [a + b for a, b in zip(ed[13], ed[14])]
    base = [a + b for a, b in zip(ed[18], ed[19])]
    rows = {}
    rows['peel_l'], rows['peel_r'] = split(overlay(mid, PEEL))
    rows['hatch_l'], rows['hatch_r'] = split(overlay(mid, HATCH))
    rows['small_l'] = split(overlay(mid, SMALL_L))[0]
    rows['small_r'] = split(overlay(mid, SMALL_R))[1]
    rows['conduit_r'] = split(overlay(mid, CONDUIT))[1]
    rows['stump_l'], rows['stump_r'] = split(overlay(overlay(overlay(pair(src, 18, 19), CRACKS), [r[:20] + ' ' * 4 + r[24:] if False else ' ' * 26 + r[26:] for r in BASE], 9), STUMP))
    rows['join_l'] = split(overlay(mid, JOIN_L))[0]
    rows['join_r'] = split(overlay(mid, JOIN_R))[1]
    rows['branch_mid'], rows['branch_cable'], rows['branch_end'] = BRANCH_MID, BRANCH_CABLE, BRANCH_END
    return src, ed, rows

# --- background (optional light touch) ------------------------------------------------------------------------
BKG = os.path.join(WT, 'assets/sprites/frames/Backgrounds3/ForestBKG_v2.png')
def edited_bkg():
    """ForestBKG_v2 (1 px = 1 NES px; the game draws it at 2x): each strap on the far trunks becomes a steel clamp
    (dim grey), and every second clamp carries one dim cyan light. Static; nothing else changes."""
    bg = Image.open(BKG).convert('RGBA')
    a, k = PAL['a'], PAL['#']
    sig = 'aaa#aaa#a'
    def ch(x, y):
        c = bg.getpixel((x, y)); return 'a' if c == a else '#' if c == k else '?'
    n = 0
    for y in range(1, bg.height - 3):
        for x in range(bg.width - len(sig)):
            if all(''.join(ch(x + i, y + j) for i in range(len(sig))) == sig for j in range(3)) \
                    and ch(x, y - 1) == '#' and ch(x, y + 3) == '#' and ch(x - 1, y) == '#':
                for j in range(3):
                    for i in (0, 1, 2, 4, 5, 6):
                        bg.putpixel((x + i, y + j), PAL['m'])
                if n % 2 == 0: bg.putpixel((x + 5, y + 1), CYAN[DIM])
                n += 1
    return bg, n

def anim_of(name): return ANIMS[name[:-2] if name[:-2] in ANIMS else name]

def main():
    src, ed, rows = build()
    # 1. edited copy of the tileset
    out = src.copy()
    for i, r in ed.items():
        out.paste(to_img(r), ((i % COLS) * 32, (i // COLS) * 32))
    out.save(os.path.join(OUT, 'Anokolisa_Swamp_Tileset.png'))
    # 2. new tileset + frames
    new = Image.new('RGBA', (NEW_COLS * 32, 5 * 32), (0, 0, 0, 0))
    os.makedirs(os.path.join(OUT, 'frames'), exist_ok=True)
    for c, name in enumerate(ANIM_COLS):
        for k, (ms, st) in enumerate(anim_of(name)):
            im = to_img(rows[name], light_map(st))
            new.paste(im, (c * 32, k * 32))
            im.save(os.path.join(OUT, 'frames', '%s_f%d.png' % (name, k)))
    for c, name in enumerate(STATIC):
        new.paste(to_img(rows[name]), (c * 32, 4 * 32))
    new.save(os.path.join(OUT, 'TimberRoboTrees_new.png'))
    # 3. TSX: the tile in row k of an animated column starts its loop at step k (a phase offset for free)
    x = ['<?xml version="1.0" encoding="UTF-8"?>',
         '<tileset version="1.10" tiledversion="1.11.1" name="TimberRoboTrees_new" tilewidth="32" tileheight="32" '
         'tilecount="%d" columns="%d">' % (NEW_COLS * 5, NEW_COLS),
         ' <image source="TimberRoboTrees_new.png" width="%d" height="160"/>' % (NEW_COLS * 32)]
    for k in range(4):
        for c, name in enumerate(ANIM_COLS):
            x.append(' <tile id="%d" type="%s">' % (k * NEW_COLS + c, name))
            x.append('  <animation>')
            for j in range(4):
                s = (k + j) % 4
                x.append('   <frame tileid="%d" duration="%d"/>' % (s * NEW_COLS + c, anim_of(name)[s][0]))
            x.append('  </animation>')
            x.append(' </tile>')
    for c, name in enumerate(STATIC):
        x.append(' <tile id="%d" type="%s"/>' % (4 * NEW_COLS + c, name))
    x.append('</tileset>')
    open(os.path.join(OUT, 'TimberRoboTrees_new.tsx'), 'w').write('\n'.join(x) + '\n')
    bg, n = edited_bkg()
    bg.save(os.path.join(OUT, 'ForestBKG_v2.png'))
    print('ok; background clamps:', n)

if __name__ == '__main__':
    main()
