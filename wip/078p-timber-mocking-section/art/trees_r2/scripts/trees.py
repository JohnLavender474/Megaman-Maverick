"""Robotic trees, round 2 (Timber Woman): round 1 + overgrowth (see the ROUND 2 section). Builds every art file of this round from hand-set pixel maps.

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

# =============================================================================================================
# ROUND 2: overgrowth. Bits of DECORATIVE (non-climbable) wire vine on the trunk and limb tiles, and limb / wall
# anchors where the climbable vine_r4 vine grows out of that overgrowth. Everything of round 1 above is unchanged.
#
# The rule (design_notes.md): decorative cords use the SHADOW colors of the climbable cords as their body
# ('d' = 005800, 'v' = 0000BC) with one deeper shadow ('k' = 004058); they have no shine px, they are single thin
# strands (never the 5 px twisted pair), their leaves are slivers, their ends are frayed (never a plug).
# The bright cord colors (G g U u + shine H) appear only where a cord belongs to a climbable vine.
# DECO = green body, green shadow, blue body, blue shadow (env override for the comparison pass, see xcmp.py)
DECO = os.environ.get('DECO', '007800,005800,0000BC,004058').split(',')
PAL.update({'d': rgb(DECO[0]), 'e': rgb(DECO[1]), 'v': rgb(DECO[2]), 'w': rgb(DECO[3]),
            'H': rgb('B8F8B8'),                                        # shine of the climbable cords (anchors only)
            'c': rgb('E45C10')})                                       # bare copper of a frayed end
UNLIT['4'] = CYAN[OFF]
SH = {'d': 'e', 'v': 'w'}

def grid(rows): return [list(r) for r in rows]
def ungrid(g): return [''.join(r) for r in g]
def line(pts):
    """px path along a polyline, with a flag 'flat' per px (as vine_r4's strand)."""
    path = []
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = max(abs(x1 - x0), abs(y1 - y0)); flat = abs(x1 - x0) >= abs(y1 - y0)
        for i in range(n + 1):
            q = (int(round(x0 + (x1 - x0) * i / n)), int(round(y0 + (y1 - y0) * i / n)))
            if not path or path[-1][0] != q: path.append((q, flat))
    return path
def cord(g, pts, body, edge=None, tip=None, rows=(1, 14), shadow=True):
    """a thin decorative cord on a tile grid: a body px and a shadow px (below on a flat run, right on a steep
    run); `edge` adds a black px beyond the shadow. Rows outside `rows` stay as they are (the seams)."""
    path = line(pts)
    def put(x, y, ch):
        if ch and rows[0] <= y <= rows[1] and 0 <= x < len(g[0]): g[y][x] = ch
    for (x, y), flat in path: put(x + (0 if flat else 2), y + (2 if flat else 0), edge)
    if shadow:
        for (x, y), flat in path: put(x + (0 if flat else 1), y + (1 if flat else 0), SH[body])
    for (x, y), flat in path: put(x, y, body)
    if tip: put(path[-1][0][0], path[-1][0][1], tip)
def dots(g, s):
    """'x,y,ch x,y,ch ...' single px."""
    for t in s.split():
        x, y, ch = t.split(','); g[int(y)][int(x)] = ch

# --- trunk variants with overgrowth (stand in for 13|14) ------------------------------------------------------
def wrap1(mid):
    """two cords wound around the trunk (a slanted band), with sliver leaves."""
    g = grid(mid)
    cord(g, [(4, 3), (9, 5), (17, 7), (24, 8), (29, 8)], 'd')
    cord(g, [(5, 7), (10, 9), (17, 11), (24, 12), (29, 12)], 'v')
    dots(g, '9,3,d 10,2,d 11,3,e 19,6,d 20,5,d 21,6,e 13,12,d 12,13,d 13,13,e')
    return ungrid(g)
def wrap2(mid):
    """one sagging cord around the trunk; a strand leaves it, hangs down the bark and ends frayed (bare copper)."""
    g = grid(mid)
    cord(g, [(5, 3), (10, 5), (17, 6), (24, 5), (29, 3)], 'v')
    cord(g, [(13, 6), (12, 9), (13, 11), (13, 13)], 'd', tip='c')
    dots(g, '10,8,d 9,9,d 10,9,e 15,10,d 16,11,d 15,11,e 22,3,d 21,2,d 22,2,e')
    return ungrid(g)
def peel_vine(peel):
    """the big peel + strands: one cord comes round the trunk and tucks under the bark at the plate's edge, one
    hangs out of the seam between the plates and goes back under the bark, one leaves round the shadow side."""
    g = grid(peel)
    cord(g, [(4, 5), (5, 5), (6, 4), (7, 4)], 'd')
    cord(g, [(10, 8), (10, 10), (11, 12), (11, 13)], 'd')
    cord(g, [(21, 13), (23, 12), (26, 12), (29, 10)], 'v')
    dots(g, '25,10,d 26,9,d 26,10,e 13,10,v 13,11,v 14,11,w 13,12,c')
    return ungrid(g)
PLUG_OV = [   # over HATCH: a plug sits in the socket (grey body, link light '4'), its cord leaves round the trunk
    "                                ",
    "                                ",
    "                                ",
    "                                ",
    "                                ",
    "                                ",
    "                                ",
    "                 #mmmmm#        ",
    "                 #MW44m#        ",
    "                 #MMMMm#        ",
    "                 ##mMm##        ",
    "                 M#vw#M         ",
    "                   #vw#         ",
    "                    #vvvv##     ",
    "                     #wwwvvv##  ",
    "                                ",
]
def plug(hatch):
    g = grid(overlay(hatch, PLUG_OV))
    dots(g, '27,13,v 28,13,v 29,12,v 28,14,w 29,13,w 26,11,d 27,10,d 27,11,e')
    return ungrid(g)

# --- limb tiles with overgrowth -------------------------------------------------------------------------------
# contract for a cord that runs along a limb: body 'd' on row 4, shadow 'e' on row 5, at the tile's left/right edge
def branch_over():
    """the cord runs through (a slack wave); a second cord is wound round the limb twice; its end hangs under it."""
    g = grid(BRANCH_MID)
    cord(g, [(0, 4), (2, 4), (4, 5), (9, 5), (11, 4), (15, 4)], 'd', rows=(0, 15))
    for x0 in (3, 9):
        cord(g, [(x0, 3), (x0, 4), (x0 + 4, 12)], 'v', rows=(0, 15))
    cord(g, [(13, 12), (13, 14)], 'v', tip='c', rows=(0, 15))
    dots(g, '6,2,d 7,1,d 7,2,e 12,2,d 11,1,d')
    return ungrid(g)
def branch_run():
    """only the cord runs through (to space out branch_over on a long limb)."""
    g = grid(BRANCH_MID)
    cord(g, [(0, 4), (5, 4), (7, 5), (11, 5), (13, 4), (15, 4)], 'd', rows=(0, 15))
    dots(g, '9,3,d 10,2,d 10,3,e')
    return ungrid(g)
BRANCH_VINE = [   # ANCHOR of a climbable vine: put vine_r4 `top` directly below (no `top_grip` on this tile).
    # The limb's bark is split open (pale rim, steel inside); the limb's dark cords run into the split and the four
    # cords of the vine come out of it bright, cross once and leave the tile at the x of `top` row 0:
    # G g at 1-2 and 9-10, U u at 5-6 and 13-14.
    "                ",
    "    d           ",
    "   pde     p    ",
    "##pb########bp##",
    "dp#MmMMmMMmMm#pd",
    "eGg##Gg##Uu##Uue",
    "#Gg##Gg##Uu##Uu#",
    "#Gg##Gg##Uu##Uu#",
    "#Gg# #Gg#u# #Uu#",
    "#Hg#  #Gg#  #Uu#",
    "#Gg# #U#Gg# #Hu#",
    "#Gg##Uu##Gg##Uu#",
    "#Gg##Uu##Gg##Uu#",
    "#Gg##Uu##Gg##Uu#",
    "#Gg##Uu##Gg##Uu#",
    "#Gg##Uu##Gg##Uu#",
]
STUB_END = [      # stub_vine_r = branch_vine with a sawn end at the right (rows 2-6 differ), no cord at the right edge
    "                ",
    "                ",
    "   pde   p      ",
    "##pb######bp### ",
    "dp#MmMMmMm#pppp#",
    "eGg##Gg##U#pbpp#",
    "#Gg##Gg##U#pppp#",
]
BRANCH_TUCK = [   # the cord ends here: it dives under a flap of bark (contract at the RIGHT edge; flip for the left)
    "                ",
    "                ",
    "                ",
    "      ###       ",
    "     #ppdddddddd",
    "     #a#eeeeeeee",
    "      #         ",
]
def branch_end_over():
    """sawn end + the cord: it crosses the limb, drops off the underside and ends frayed."""
    g = grid(BRANCH_END)
    cord(g, [(15, 4), (12, 4), (10, 6), (10, 12), (11, 14)], 'd', tip='c', rows=(0, 15))
    dots(g, '11,15,c 11,14,d 13,3,d 14,2,d 14,3,e')
    return ungrid(g)
JOIN_L_OVER = [   # join_l + the limb's cord: it comes off the limb and tucks into a bark crack of the trunk
    "                                ",
    "           ##                   ",
    "          #dp#                  ",
    "        #dde#                   ",
    "ddddddddde                      ",
    "eeeeeeeee#                      ",
]
JOIN_R_OVER = [
    "                                ",
    "                                ",
    "                                ",
    "                     ##         ",
    "                    #pdddddddddd",
    "                    ##eeeeeeeeee",
]
# --- free pieces (transparent tiles; decorative, NOT climbable) ------------------------------------------------
DECO_HANG = [   # under a limb: a short strand with a frayed end, and a shorter one beside it
    "......de....v...",
    "......de....vw..",
    ".....de.....vw..",
    ".....de......v..",
    "..dd.de......vw.",
    "...edde.......v.",
    ".....de.......c.",
    "......de........",
    "......de.d......",
    "......ded.......",
    ".......d........",
    ".......de.......",
    ".......c........",
    "................",
    "................",
    "................",
]
DECO_LOOP = [   # under a limb: a swag (the cord sags between two points) with a sliver leaf
    ".v............v.",
    ".vw..........vw.",
    ".vw..........vw.",
    "..vw........vw..",
    "..vw....d..vw...",
    "...vvw..devw....",
    "....wvvvvvw.....",
    "......wwww......",
    "......d.........",
    ".....de.........",
    ".....d..........",
    "................",
    "................",
    "................",
    "................",
    "................",
]
# wall anchors: overlays for the wall (or trunk) tile beside vine_r4 `top_wall_l` / `top_wall_r`. Two steel clamps
# hold the four cords at the wall's edge; behind them the cords go on as dark overgrowth and tuck into cracks.
# Written with the wall at the LEFT of the vine (the overlay's right edge meets column 0 of `top_wall_l`); the last
# `stub` columns are the bright cord ends, then the clamp (3 columns), then the dark part.
ANCHOR_DARK = [
    "......#vvvv",
    "......#wwww",
    "...........",
    "...........",
    "....#vvvvvv",
    "....#wwwwww",
    "...........",
    ".......#ddd",
    ".......#eee",
    "...........",
    "...........",
    ".....#ddddd",
    ".....#eeeee",
    "...........",
    "...........",
    "...........",
]
ANCHOR_CLAMP = ["#mM", "#mW", "#mM", "#mM", "#mM", "#mW", "###", "#mM", "#mW", "#mM", "#mM", "#mM", "#mW", "###", "...", "..."]
ANCHOR_CORD = "Uu##Uu#Gg##Gg###"   # per row: the color of top_wall_l's column 0 ('#' = black between the cords)
def anchor(stub):
    out = []
    for y in range(16):
        c = ANCHOR_CORD[y]
        tail = (('#' if c == '#' and y < 13 else c if c != '#' else '.') * stub)
        out.append((ANCHOR_DARK[y] + ANCHOR_CLAMP[y] + tail)[-16:].rjust(16, '.'))
    return out
def mirror_swap(rows):
    sw = {'G': 'U', 'U': 'G', 'g': 'u', 'u': 'g', 'd': 'v', 'v': 'd', 'e': 'w', 'w': 'e'}
    return [''.join(sw.get(c, c) for c in r[::-1]) for r in rows]

ANIMS.update({
    'peel_vine': ANIMS['peel'],
    'plug': [(400, {'r': ON, '4': ON}), (100, {'r': ON, '4': OFF}), (100, {'r': ON, '4': ON}), (1000, {'r': OFF, '4': DIM})],
})
ANIM_COLS2 = ['peel_vine_l', 'peel_vine_r', 'plug_l', 'plug_r']
STATIC2 = ['wrap1_l', 'wrap1_r', 'wrap2_l', 'wrap2_r', 'join_l_over', 'join_r_over', 'branch_over', 'branch_vine',
           'branch_tuck', 'branch_end_over', 'stub_vine_r', 'deco_hang', 'deco_loop', 'anchor_l', 'anchor_r', 'anchor_r_trunk', 'branch_run']
ROWS = 12   # 0-3 anim block A, 4 static A (round 1); 5-8 anim block B, 9-11 static B (round 2)

def build2():
    src, ed, rows = build()
    mid = [a + b for a, b in zip(ed[13], ed[14])]
    pl = [a + b for a, b in zip(rows['peel_l'], rows['peel_r'])]
    ht = [a + b for a, b in zip(rows['hatch_l'], rows['hatch_r'])]
    rows['wrap1_l'], rows['wrap1_r'] = split(wrap1(mid))
    rows['wrap2_l'], rows['wrap2_r'] = split(wrap2(mid))
    rows['peel_vine_l'], rows['peel_vine_r'] = split(peel_vine(pl))
    rows['plug_l'], rows['plug_r'] = split(plug(ht))
    rows['join_l_over'] = split(overlay(overlay(mid, JOIN_L), JOIN_L_OVER))[0]
    rows['join_r_over'] = split(overlay(overlay(mid, JOIN_R), JOIN_R_OVER))[1]
    rows['branch_over'] = branch_over()
    rows['branch_run'] = branch_run()
    rows['branch_vine'] = overlay(BRANCH_MID, BRANCH_VINE)
    rows['branch_tuck'] = overlay(BRANCH_MID, BRANCH_TUCK)
    rows['branch_end_over'] = branch_end_over()
    rows['stub_vine_r'] = overlay(rows['branch_vine'][:2] + ['.' * 16] + rows['branch_vine'][3:], STUB_END)
    rows['deco_hang'], rows['deco_loop'] = DECO_HANG, DECO_LOOP
    # anchor_l: flush wall, or the RIGHT side of a trunk (bark ends 2 px before the tile edge);
    # anchor_r: a flush wall at the right of the vine; anchor_r_trunk: the LEFT side of a trunk (bark starts at x 4)
    rows['anchor_l'], rows['anchor_r'], rows['anchor_r_trunk'] = anchor(2), mirror_swap(anchor(2)), mirror_swap(anchor(4))
    return src, ed, rows

def anim_of(name): return ANIMS[name[:-2] if name[:-2] in ANIMS else name]
def tile_pos(name, step=0):
    """(col, row) of a tile in TimberRoboTrees_new.png; step = animation step of an animated tile."""
    if name in ANIM_COLS: return ANIM_COLS.index(name), step
    if name in STATIC: return STATIC.index(name), 4
    if name in ANIM_COLS2: return ANIM_COLS2.index(name), 5 + step
    i = STATIC2.index(name); return i % NEW_COLS, 9 + i // NEW_COLS
def is_anim(name): return name in ANIM_COLS or name in ANIM_COLS2

def main():
    src, ed, rows = build2()
    out = src.copy()
    for i, r in ed.items():
        out.paste(to_img(r), ((i % COLS) * 32, (i // COLS) * 32))
    out.save(os.path.join(OUT, 'Anokolisa_Swamp_Tileset.png'))
    new = Image.new('RGBA', (NEW_COLS * 32, ROWS * 32), (0, 0, 0, 0))
    os.makedirs(os.path.join(OUT, 'frames'), exist_ok=True)
    for name in ANIM_COLS + ANIM_COLS2:
        for k, (ms, st) in enumerate(anim_of(name)):
            im = to_img(rows[name], light_map(st)); c, r = tile_pos(name, k)
            new.paste(im, (c * 32, r * 32))
            im.save(os.path.join(OUT, 'frames', '%s_f%d.png' % (name, k)))
    for name in STATIC + STATIC2:
        c, r = tile_pos(name); im = to_img(rows[name]); new.paste(im, (c * 32, r * 32))
        if name in STATIC2: im.save(os.path.join(OUT, 'frames', name + '.png'))
    new.save(os.path.join(OUT, 'TimberRoboTrees_new.png'))
    x = ['<?xml version="1.0" encoding="UTF-8"?>',
         '<tileset version="1.10" tiledversion="1.11.1" name="TimberRoboTrees_new" tilewidth="32" tileheight="32" '
         'tilecount="%d" columns="%d">' % (NEW_COLS * ROWS, NEW_COLS),
         ' <image source="TimberRoboTrees_new.png" width="%d" height="%d"/>' % (NEW_COLS * 32, ROWS * 32)]
    for block, r0 in ((ANIM_COLS, 0), (STATIC, 4), (ANIM_COLS2, 5), (STATIC2, 9)):
        if r0 in (4, 9):
            for name in block:
                c, r = tile_pos(name); x.append(' <tile id="%d" type="%s"/>' % (r * NEW_COLS + c, name))
            continue
        for k in range(4):
            for c, name in enumerate(block):
                x.append(' <tile id="%d" type="%s">' % ((r0 + k) * NEW_COLS + c, name))
                x.append('  <animation>')
                for j in range(4):
                    s = (k + j) % 4
                    x.append('   <frame tileid="%d" duration="%d"/>' % ((r0 + s) * NEW_COLS + c, anim_of(name)[s][0]))
                x.append('  </animation>')
                x.append(' </tile>')
    x.append('</tileset>')
    open(os.path.join(OUT, 'TimberRoboTrees_new.tsx'), 'w').write('\n'.join(x) + '\n')
    bg, n = edited_bkg()
    bg.save(os.path.join(OUT, 'ForestBKG_v2.png'))
    print('ok; background clamps:', n)

if __name__ == '__main__':
    main()
