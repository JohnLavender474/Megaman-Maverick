"""Pixel kit for the Timber Woman theme proof of concept (bayou edge, mud and stilts).
All art is drawn in NES pixels (1 unit = 1 NES px = 2 game px); screens are 256x224 and exported at 2x and 4x.
Colors: THEME.md palette, plus the listed exceptions (see design_notes.md)."""
import os, random
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.dirname(HERE)
ART = os.path.abspath(os.path.join(OUT, '..', '..'))                  # $T/art
REPO = os.path.abspath(os.path.join(ART, '..', '..', '..'))
WT = os.path.join(REPO, '.worktrees', 'mega-refactor-078p-timber-mocking-section')
FR = os.path.join(WT, 'assets', 'sprites', 'frames')

PAL = {
    'k': '000000',
    'd': '503000', 'm': 'AC7C00', 'l': 'FCA044', 'c': 'FCE0A8',      # wood dark / mid / light / cut face
    'G': '005800', 'g': '00A800', 'h': '58D854',                      # foliage and moss
    'y': 'F8B800',                                                    # brass body (with m and c)
    'R': 'A81000', 'r': 'F83800',                                     # painted red
    'B': '0000BC', 'b': '0058F8', 's': '3CBCFC',                      # painted blue, cool lights
    'S': '7C7C7C', 'a': 'BCBCBC', 'w': 'FCFCFC',                      # steel
    'u': 'F8D878',                                                    # mud light
    # --- exceptions to the THEME table (all NES colors) ---
    'o': 'E45C10',                                                    # copper (as vine_r4's prongs)
    'e': '007800',                                                    # decorative cable green (trees_r2 rule)
    't': '004058',                                                    # decorative cable blue shadow; far forest
    'q': '008888',                                                    # morning mist
    'v': 'B8F8B8',                                                    # cable shine (vine_r4)
}
RGB = {k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for k, v in PAL.items()}
W, H = 256, 224


def new(w, h, fill=None):
    return Image.new('RGBA', (w, h), RGB[fill] if fill else (0, 0, 0, 0))


def px(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), RGB[c] if isinstance(c, str) else c)


def rect(im, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(im, x, y, c)


def hl(im, x0, x1, y, c): rect(im, x0, y, x1, y, c)
def vl(im, x, y0, y1, c): rect(im, x, y0, x, y1, c)


def art(rows):
    """ASCII rows -> RGBA image ('.' or ' ' = transparent)."""
    w = max(len(r) for r in rows)
    im = new(w, len(rows))
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch not in '. ':
                im.putpixel((x, y), RGB[ch])
    return im


def put(dst, src, x, y):
    dst.alpha_composite(src, (x, y)) if (x >= 0 and y >= 0) else _put_clip(dst, src, x, y)


def _put_clip(dst, src, x, y):
    cx, cy = max(0, -x), max(0, -y)
    if cx >= src.width or cy >= src.height: return
    dst.alpha_composite(src.crop((cx, cy, src.width, src.height)), (x + cx, y + cy))


def flip(im): return im.transpose(Image.FLIP_LEFT_RIGHT)


def game(rel, box=None):
    im = Image.open(os.path.join(FR, rel)).convert('RGBA')
    return im.crop(box) if box else im


def draft(rel, box=None):
    im = Image.open(os.path.join(ART, rel)).convert('RGBA')
    return im.crop(box) if box else im


# ---------------------------------------------------------------- wood primitives
def shade_span(im, xl, xr, y, rnd_row, tex=True, lo=0.24, hi=0.68):
    """One row of a round trunk between outline columns xl and xr: light left, mid, dark right."""
    n = xr - xl - 1
    px(im, xl, y, 'k'); px(im, xr, y, 'k')
    a = max(1, int(n * lo + rnd_row)); b = max(a + 1, int(n * hi + rnd_row))
    for i in range(n):
        px(im, xl + 1 + i, y, 'l' if i < a else 'm' if i < b else 'd')


def trunk(im, cx, y0, y1, w, seed=1, flare=0, flare_h=28, knots=()):
    """A tended cypress trunk: smooth cylinder shading, long bark grooves, an optional flared (buttress) base."""
    rnd = random.Random(seed)
    spans = {}
    for y in range(y0, y1 + 1):
        f = 0
        if flare and y > y1 - flare_h:
            t = (y - (y1 - flare_h)) / flare_h
            f = int(round(flare * t * t))
        xl, xr = cx - w // 2 - f, cx + (w - w // 2) - 1 + f
        spans[y] = (xl, xr)
        jit = 1 if ((y // 5 + seed) % 3 == 0) else 0
        shade_span(im, xl, xr, y, jit)
    # bark grooves: long broken vertical lines, one tone darker than the zone they sit in
    n = w - 2
    for i in range(2, n - 1, 3):
        y = y0 + rnd.randint(0, 6)
        col = cx - w // 2 + 1 + i + rnd.randint(0, 1)
        while y < y1:
            ln = rnd.randint(4, 10)
            for yy in range(y, min(y + ln, y1 + 1)):
                xl, xr = spans[yy]
                # follow the flare
                rel = (col - (cx - w // 2)) / w
                x = int(round(xl + rel * (xr - xl)))
                if xl + 1 < x < xr - 1 and 0 <= x < im.width and 0 <= yy < im.height:
                    cur = im.getpixel((x, yy))
                    nxt = {RGB['l']: 'm', RGB['m']: 'd', RGB['d']: 'k'}.get(cur)
                    if nxt: px(im, x, yy, nxt)
            y += ln + rnd.randint(3, 7)
    for (kx, ky) in knots:
        put(im, art(['.dd.', 'dkkd', 'dkkm', '.mm.']), kx, ky)
    return spans


def limb(im, x0, x1, y, th=10, seed=3, taper=0):
    """A horizontal branch: light on top, dark below, black outline; optional taper toward x1 (px thinner)."""
    rnd = random.Random(seed)
    for x in range(x0, x1 + 1):
        t = (x - x0) / max(1, x1 - x0)
        tt = th - int(round(taper * t))
        top = y + (th - tt) // 2
        px(im, x, top, 'k'); px(im, x, top + tt - 1, 'k')
        n = tt - 2
        a = max(1, n * 3 // 10); b = max(a + 1, n * 7 // 10)
        for i in range(n):
            px(im, x, top + 1 + i, 'l' if i < a else 'm' if i < b else 'd')
    for _ in range((x1 - x0) // 7):
        x = rnd.randint(x0 + 2, x1 - 8); yy = y + rnd.randint(2, th - 3)
        cur = im.getpixel((min(max(x, 0), im.width - 1), yy)) if 0 <= yy < im.height else None
        nxt = {RGB['l']: 'm', RGB['m']: 'd', RGB['d']: 'k'}.get(cur)
        if nxt: hl(im, x, x + rnd.randint(3, 6), yy, nxt)


def post(h, w=6, cap=True):
    """A round wooden post / stilt."""
    im = new(w, h)
    for y in range(h):
        row = 'k' + 'l' + 'm' * (w - 4) + 'd' + 'k'
        for x, ch in enumerate(row): px(im, x, y, ch)
    for y in range(3, h - 2, 7):
        px(im, 2, y, 'd'); px(im, 2, y + 1, 'd')
    if cap:
        hl(im, 0, w - 1, 0, 'k'); hl(im, 1, w - 2, 1, 'c')
    return im


def lashing(w=8):
    """Rope lashing around a post (w = post width + 2)."""
    rows = ['k' * w,
            'k' + ''.join('cm'[(i // 1) % 2] for i in range(w - 2)) + 'k',
            'k' + ''.join('mc'[(i // 1) % 2] for i in range(w - 2)) + 'k',
            'k' * w]
    return art(rows)


def deck(w, seam_off=0):
    """Plank walkway, 8 px thick. Row 0 is the black top outline (the surface a body stands on)."""
    im = new(w, 8)
    hl(im, 0, w - 1, 0, 'k')
    for x in range(w):
        seam = (x + seam_off) % 8 == 7
        px(im, x, 1, 'k' if seam else 'c')
        px(im, x, 2, 'k' if seam else 'l')
    hl(im, 0, w - 1, 3, 'k')
    hl(im, 0, w - 1, 4, 'l'); hl(im, 0, w - 1, 5, 'm'); hl(im, 0, w - 1, 6, 'd'); hl(im, 0, w - 1, 7, 'k')
    for x in range(4, w - 2, 16):                       # steel nail heads in a neat row
        px(im, x, 5, 'a')
    vl(im, 0, 0, 7, 'k'); vl(im, w - 1, 0, 7, 'k')
    px(im, 1, 4, 'c'); px(im, 1, 5, 'c'); px(im, 1, 6, 'l')   # cut face of the stringer end
    return im


def brace(dx, dy, th=3):
    """Diagonal brace plank from (0,0) down-right to (dx,dy)."""
    th = max(th, 5)
    im = new(dx + 1, dy + th + 1)
    for x in range(dx + 1):
        y = int(round(x * dy / dx))
        px(im, x, y, 'k'); px(im, x, y + th, 'k')
        px(im, x, y + 1, 'l')
        for i in range(2, th - 1): px(im, x, y + i, 'm')
        px(im, x, y + th - 1, 'd')
    vl(im, 0, 0, th, 'k'); vl(im, dx, dy, dy + th, 'k')
    return im


# ---------------------------------------------------------------- foliage
SCALLOP = art([
    '....hhhhhhhh....',
    '..hhhhhhhhgggg..',
    '.hhhhhgggggggggG',
    'hhhggggggggggGGG',
    'hhgggggggggGGGGG',
    'hggggggGggGGGGGG',
    'gggGGGGGGGGGGGGk',
    'GGGGGGkGGGGGkGGk',
    '.GkkGk.kGGkk.kk.',
])
SCALLOP_B = art([
    '.....hhhhhh.....',
    '...hhhhhhgggg...',
    '..hhhgggggggggG.',
    '.hhgggggggggGGGG',
    'hhggggggggGGGGGG',
    'hgggGgggGGGGGGGk',
    'ggGGGGGGGGGGkGGk',
    '.GGkGGGkkGGk.kk.',
])


def canopy(im, x0, x1, y0, rows, seed=5, ragged=True):
    """Layered leaf clusters, lit from the top left; lower rows are drawn first so upper clusters overlap them."""
    rnd = random.Random(seed)
    for r in range(rows - 1, -1, -1):
        y = y0 + r * 7
        off = -8 if r % 2 else 0
        for x in range(x0 + off, x1 + 1, 14):
            if ragged and r == rows - 1 and rnd.random() < 0.35: continue
            st = SCALLOP if rnd.random() < 0.6 else SCALLOP_B
            put(im, st, x + rnd.randint(-1, 1), y + rnd.randint(-1, 1))


def moss_strand(im, x, y, ln, seed=0):
    """Hanging moss: a 2 px strand, lighter on the left."""
    rnd = random.Random(seed + x * 7)
    for i in range(ln):
        px(im, x, y + i, 'g' if i < ln - 2 else 'G')
        if i % 3 != 2: px(im, x + 1, y + i, 'G')
    px(im, x, y + ln, 'G')


FERN = art([
    '......h.........',
    '.....hg...h.....',
    '..h..hg..hg.....',
    '.hgG.hgG.hgG..h.',
    '..hgGhgGhgG..hgG',
    '...hgggGgG..hgG.',
    'h...hggGG..hgG..',
    'gG...hgG..hgG...',
    '.gGG.hgG.hgG....',
    '..gGGhgGhgG.....',
    '...gGgggGG......',
    '....GgggG.......',
])
REEDS = art([
    '..d......d..',
    '..d..h...d..',
    '..m..g...m..',
    '..m..g..hm..',
    '..g..g..gg..',
    'h.g..g..gg..',
    'g.g.hg..gg.h',
    'g.g.gg..gg.g',
    'gGg.gg.Ggg.g',
    'gGgGggGGggGg',
])
GRASS = art([
    '..h....h..',
    '.hg.h..g.h',
    '.gG.g.hG.g',
    'gGGgGgGGgG',
])


def ground(im, x0, x1, y0, y1, seed=9, left_edge=False, right_edge=False):
    """Mossy bank: bright moss top, dripping fringe, black soil with warm pebbles (echoes the stage's tiles)."""
    rnd = random.Random(seed)
    rect(im, x0, y0, x1, y1, 'k')
    for x in range(x0, x1 + 1):
        r = rnd.random()
        px(im, x, y0, 'k')
        px(im, x, y0 + 1, 'h' if (x // 2 + seed) % 5 != 0 else 'g')
        px(im, x, y0 + 2, 'h' if r < 0.25 else 'g')
        px(im, x, y0 + 3, 'g')
        px(im, x, y0 + 4, 'g' if (x % 4) < 2 else 'G')
        px(im, x, y0 + 5, 'G')
        d = [3, 2, 1, 2, 4, 2, 1, 1][(x + seed) % 8]
        for i in range(d): px(im, x, y0 + 6 + i, 'G' if i < d - 1 or (x % 2) else 'k')
    # soil marks
    for _ in range((x1 - x0) * (y1 - y0) // 60):
        x = rnd.randint(x0 + 2, max(x0 + 2, x1 - 5)); y = rnd.randint(y0 + 12, max(y0 + 12, y1 - 3))
        if y > y1 - 2: continue
        k = rnd.random()
        if k < 0.5: put(im, art(['.dd.', 'd..d', '.dm.']), x, y)
        elif k < 0.8: put(im, art(['dd', '.d']), x, y)
        else: put(im, art(['.mm', 'md.', '.d.']), x, y)
    if left_edge: vl(im, x0, y0, y1, 'k')
    if right_edge: vl(im, x1, y0, y1, 'k')


# ---------------------------------------------------------------- mud (bayou_r1 tiles)
def mud(im, tx0, tx1, ty, th, frame=0, left=True, right=True):
    """Mud body in tiles of 16; surface row at ty. Returns (x0, x1, y_surface)."""
    surf = draft('bayou_r1/1x/Environs1/Mud/surface.png')
    sl = draft('bayou_r1/1x/Environs1/Mud/surface_left.png'); sr = draft('bayou_r1/1x/Environs1/Mud/surface_right.png')
    for j in range(th):
        for tx in range(tx0, tx1 + 1):
            side = '_left' if (left and tx == tx0) else '_right' if (right and tx == tx1) else ''
            if j == 0:
                src = {'': surf, '_left': sl, '_right': sr}[side].crop((frame * 16, 0, frame * 16 + 16, 16))
            else:
                src = draft('bayou_r1/1x/Environs1/Mud/under%s%s.png' % ('_deep' if (j == th - 1 and th > 2) else '', side))
            put(im, src, tx * 16, (ty + j) * 16)
    return tx0 * 16, (tx1 + 1) * 16, ty * 16


def sunk(im, spr, x, y, mud_box):
    """Draw a sprite that stands in the mud: the part below the surface line becomes a black silhouette."""
    x0, x1, ys = mud_box
    clip = ys + 2
    for yy in range(spr.height):
        for xx in range(spr.width):
            p = spr.getpixel((xx, yy))
            if not p[3]: continue
            if y + yy >= clip and x0 <= x + xx < x1: px(im, x + xx, y + yy, 'k')
            else: px(im, x + xx, y + yy, p)


# ---------------------------------------------------------------- the new pieces (style tiles)
def bracket_top():
    """Vine top, 16x16: a carved yoke bolted under the branch and a turned wooden bobbin with a brass band;
    the twisted pair of vine_r4 leaves it at the bottom exactly where m1..m5 begin (x 4..10)."""
    return art([
        'kkkkkkkkkkkkkkkk',
        'kccccccccccccclk',
        'kyllllllllllmmyk',
        'kmmmmmmmmmmmmddk',
        '.kkkkkkkkkkkkkk.',
        '....kclllmdk....',
        '...kcyyyyyymk...',
        '...kkkkkkkkkk...',
        '...kcllllmmdk...',
        '...kcllllmmdk...',
        '..kclllllmmmdk..',
        '..kkkkkkkkkkkk..',
        '....kgGgbBk.....',
        '....kggbvBk.kk..',
        '....kgGbbBkkggk.',
        '....kBgvgGk.kk..',
    ])


def pulley_top():
    """Alternative vine top, 16x16: a rope-and-wood pulley block; the cable hangs from its brass hook."""
    return art([
        'kkkkkkkkkkkkkkkk',
        'kccccccccccccclk',
        'kymmmmmmmmmmmdyk',
        '.kkkkkckmkkkkkk.',
        '....kkckmkk.....',
        '...kclllllmk....',
        '..kcllkkklmmk...',
        '..kllkyyckmmk...',
        '..kllkyykkmdk...',
        '..klmmkkkmmdk...',
        '...kmmmmmddk....',
        '....kkkykkk.....',
        '....kgGybBk.....',
        '....kggbvBk.kk..',
        '....kgGbbBkkggk.',
        '....kBgvgGk.kk..',
    ])


def bark_door(open_=False):
    """A hinged bark door on a trunk, 20x24 (closed) / 26x24 (half open, leaf swung to the left)."""
    w, h = 14, 22
    if not open_:
        im = new(20, 24)
        ox, oy = 3, 1
        rect(im, ox, oy, ox + w - 1, oy + h - 1, 'k')
        rect(im, ox + 1, oy + 1, ox + w - 2, oy + h - 2, 'm')
        hl(im, ox + 1, ox + w - 2, oy + 1, 'l'); vl(im, ox + 1, oy + 1, oy + h - 2, 'l')        # raised panel edge
        hl(im, ox + 1, ox + w - 2, oy + h - 2, 'd'); vl(im, ox + w - 2, oy + 1, oy + h - 2, 'd')
        for (x, y0, y1) in ((4, 4, 9), (7, 6, 14), (10, 3, 8), (5, 13, 18), (9, 15, 19)):        # bark grain of the leaf
            vl(im, ox + x, oy + y0, oy + y1, 'd')
        for y in (4, 15):                                                                         # brass strap hinges
            put(im, art(['kkkkkk.', 'kcyyyyk', 'kymmmk.', 'kkkkk..']), ox - 3, oy + y)
        put(im, art(['.kk.', 'kcyk', 'kymk', '.kk.']), ox + w - 4, oy + 9)                         # knob
        return im
    im = new(26, 24)
    ox, oy = 11, 1                                   # the opening
    rect(im, ox, oy, ox + w - 1, oy + h - 1, 'k')
    rect(im, ox + 1, oy + 1, ox + w - 2, oy + h - 2, 'd')                                         # carved recess
    rect(im, ox + 2, oy + 2, ox + w - 3, oy + h - 3, 'k')
    rect(im, ox + 3, oy + 3, ox + w - 4, oy + h - 4, 'b')                                         # painted panel
    hl(im, ox + 3, ox + w - 4, oy + 3, 's'); vl(im, ox + 3, oy + 3, oy + h - 4, 's')
    hl(im, ox + 3, ox + w - 4, oy + h - 4, 'B'); vl(im, ox + w - 4, oy + 4, oy + h - 4, 'B')
    put(im, art(['.kkkk.', 'kyccyk', 'kcckck', 'kcrkck', 'kyccyk', '.kkkk.']), ox + 4, oy + 4)    # brass gauge
    put(im, art(['kkkk', 'kwrk', 'krRk', 'kkkk']), ox + 5, oy + 11)                                # the one light
    px(im, ox + 4, oy + 16, 'y'); px(im, ox + 6, oy + 16, 'y'); px(im, ox + 8, oy + 16, 'a')       # buttons, a rivet
    px(im, ox + 4, oy + 17, 'm'); px(im, ox + 6, oy + 17, 'm')
    # the leaf, swung out to the left: we see its pale inner face, foreshortened
    leaf = art([
        '......kkk',
        '....kkllk',
        '..kkllllk',
        'kkmlllllk',
        'kdmlllllk',
    ])
    lx = ox - 8
    put(im, leaf, lx, oy - 1)
    for y in range(oy + 4, oy + h + 1):
        for x, ch in enumerate('kdmlllllk'): px(im, lx + x, y, ch)
    for y in (oy + 7, oy + 15): hl(im, lx + 3, lx + 7, y, 'm')                                     # batten lines
    put(im, art(['kkmllllmk', '..kkmllmk', '....kkmmk', '......kkk']), lx, oy + h)
    for y in (5, 16):                                                                             # hinges on the jamb
        put(im, art(['kkkk', 'kcyk', 'kymk', 'kkkk']), ox - 1, oy + y)
    put(im, art(['kk', 'yk', 'kk']), lx, oy + 11)                                                  # knob, edge on
    return im


DIGITS = {'0': ['kkk', 'k.k', 'k.k', 'k.k', 'kkk'], '1': ['.k.', 'kk.', '.k.', '.k.', 'kkk'],
          '2': ['kkk', '..k', 'kkk', 'k..', 'kkk'], '3': ['kkk', '..k', '.kk', '..k', 'kkk'],
          '4': ['k.k', 'k.k', 'kkk', '..k', '..k'], '7': ['kkk', '..k', '.k.', '.k.', '.k.'],
          '8': ['kkk', 'k.k', 'kkk', 'k.k', 'kkk']}


def brass_tag(num='07'):
    """Numbered brass tag, 11x10, on one steel nail."""
    im = new(11, 10)
    rect(im, 0, 1, 10, 9, 'k'); rect(im, 1, 2, 9, 8, 'y')
    hl(im, 1, 9, 2, 'c'); hl(im, 1, 9, 8, 'm')
    px(im, 5, 0, 'k'); px(im, 4, 1, 'k'); px(im, 6, 1, 'k'); px(im, 5, 1, 'a')
    for i, ch in enumerate(num):
        put(im, art([r.replace('k', 'd') for r in DIGITS[ch]]), 2 + i * 4, 3)
    return im


def sap_tap():
    """Sap tap, 22x32: a carved collar with a brass spout on the trunk, a copper tube, a staved bucket (the
    golden sap shows in it) on a mortised shelf with a knee brace. The left 8 columns sit on the trunk."""
    return art([
        '.kkkkkk...............',
        'kcccclmk..............',
        'kclllmmkkkkkkkkk......',
        'kclyyyyyylllllok......',
        'kclyymmmmoooolok......',
        'kclllmmkkkkkklok......',
        'kmmmmmdk....klok......',
        '.kkkkkk.....klok......',
        '............klok......',
        '............kcok......',
        '............klok......',
        '............klok......',
        '............klok......',
        '............kkkk......',
        '.............yy.......',
        '.......kkkkkkkkkkkk...',
        '......kyyyyycyyyyyyk..',
        '......kclllllllmmmdk..',
        '......kSaaaaaaaaSSSk..',
        '......kclllllllmmmdk..',
        '.......kcllllmmmmdk...',
        '.......kSaaaaaaSSSk...',
        '.......kclllllmmmdk...',
        'kkkkkkkkkkkkkkkkkkkkkk',
        'kcccccccccccccccccclmk',
        'kmmmmmmmmmmmmmmmmmmmdk',
        'kkkkkkkkkkkkkkkkkkkkkk',
        '.......klmmmmmmdk.....',
        '.......klmmmmdkk......',
        '.......klmmdkk........',
        '.......klmdk..........',
        '.......kkkk...........',
    ])


def birdhouse(antenna=True):
    """Birdhouse nest box, 40x36: painted blue roof, open front (the MockingByte nest sprite sits inside),
    a brass number plate, a small brass aerial with one cool light (the 'junction box' of THEME.md)."""
    w = 40
    im = new(w, 36)
    cx = w // 2
    for r in range(9):                                   # pitched roof
        y = 4 + r
        x0, x1 = cx - 3 - 2 * r, cx + 2 + 2 * r
        hl(im, x0, x1, y, 'b')
        px(im, x0, y, 'k'); px(im, x0 - 1, y, 'k'); px(im, x1, y, 'k'); px(im, x1 + 1, y, 'k')
        px(im, x0 + 1, y, 's'); px(im, x0 + 2, y, 's')
        px(im, x1 - 1, y, 'B'); px(im, x1 - 2, y, 'B')
        if r % 3 == 2: hl(im, x0 + 3, x1 - 3, y, 'B')    # shingle course lines
    hl(im, cx - 3, cx + 2, 3, 'k')
    hl(im, 0, w - 1, 13, 'k')
    hl(im, 1, w - 2, 12, 'B'); px(im, 0, 12, 'k'); px(im, w - 1, 12, 'k'); px(im, 1, 12, 's')
    # walls
    x0, x1 = 5, w - 6
    for y in range(14, 31):
        for x, ch in enumerate('kclk'): px(im, x0 + x, y, ch)
        for x, ch in enumerate('kmdk'): px(im, x1 - 3 + x, y, ch)
        hl(im, x0 + 4, x1 - 4, y, 'k' if y < 18 else 'd')   # back wall, in the roof's shadow at the top
    # floor / perch board
    hl(im, 2, w - 3, 31, 'k'); hl(im, 3, w - 4, 32, 'c'); hl(im, 3, w - 4, 33, 'm'); hl(im, 2, w - 3, 34, 'k')
    px(im, 2, 32, 'k'); px(im, 2, 33, 'k'); px(im, w - 3, 32, 'k'); px(im, w - 3, 33, 'k'); px(im, w - 4, 33, 'd')
    for x in (4, w - 5): px(im, x, 33, 'y')              # brass nails
    if antenna:
        vl(im, cx + 6, 0, 6, 'k'); vl(im, cx + 8, 0, 7, 'k'); vl(im, cx + 7, 1, 7, 'y')
        px(im, cx + 7, 0, 'k'); px(im, cx + 7, 1, 's'); px(im, cx + 7, 2, 'w')
    return im


def trellis_bracket():
    """Carved clip, 9x3: straps the two decorative cables to their batten / tray with two brass nails."""
    return art(['kkkkkkkkk', 'kyclllmyk', 'kkkkkkkkk'])


def trellis_run(h, seed=0, leaves=True, finial=True):
    """Vertical cable trellis (15 x h; the batten is columns 3..9): a planed batten fitted to the bark, the two
    decorative cables (dark, no shine, never twisted: the trees_r2 rule) lie on its face under carved clips
    every 24 px, and slivers of creeper are trained along it."""
    im = new(15, h)
    for y in range(h):
        for x, ch in enumerate('klelBmk'): px(im, 3 + x, y, ch)
    if finial:
        put(im, art(['..kkk..', '.kclmk.', 'kcllmmk', 'kkkkkkk']), 3, 0)
    rnd = random.Random(seed)
    cl = trellis_bracket()
    for y in range(8, h - 3, 24): put(im, cl, 2, y)
    if leaves:
        for y in range(16, h - 6, 12):
            side = (y // 12 + seed) % 2
            put(im, art(['.hg', 'hgG', '.G.'] if side else ['gh.', 'Ggh', '.G.']), 0 if side else 10, y + rnd.randint(-1, 1))
            px(im, 3 if side else 9, y + 1, 'G')
    return im


def cable_tray(w, end_l=True, end_r=True):
    """Horizontal cable tray (w x 7): the same batten lying on a limb; a carved clip every 24 px."""
    im = new(w, 9)
    for x in range(w):
        for y, ch in enumerate('klelBmk'): px(im, x, 1 + y, ch)
    cl = trellis_bracket().transpose(Image.ROTATE_90)
    for x in range(8, w - 4, 24): put(im, cl, x, 0)
    if end_l: vl(im, 0, 1, 7, 'k')
    if end_r: vl(im, w - 1, 1, 7, 'k')
    return im


def sign():
    """Trail marker, 28x40: an arrow board with a painted red arrow and a small plaque with a tree, on a post."""
    im = new(28, 40)
    put(im, post(38), 8, 2)
    put(im, art([
        '.kkkkkkkkkkkkkkkkkkkk.....',
        'kcccccccccccccccccccck....',
        'kclllllllllllllrllllllk...',
        'kcyllllllllllllrrllllllk..',
        'kcllrrrrrrrrrrrrrrllllllk.',
        'kcllRRRRRRRRRRRRRRlllllmk.',
        'kcyllllllllllllRRllllmk...',
        'kclllllllllllllRllllmk....',
        'kmmmmmmmmmmmmmmmmmmmk.....',
        '.kkkkkkkkkkkkkkkkkkk......',
    ]), 1, 6)
    put(im, art([
        'kkkkkkkkkkkkkkkk',
        'kccccccccccccclk',
        'kcllhllllllllmk.',
        'kclhgGlyyyyllmk.',
        'kchggGGlllllmmk.',
        'kclldllyyylmmk..',
        'kmmmmmmmmmmmmk..',
        'kkkkkkkkkkkkkk..',
    ]), 3, 19)
    return im


def stump():
    """A clean-cut stump with ring marks and a sprouting sapling, 26x21."""
    return art([
        '..........h...............',
        '.........hgG..hh..........',
        '......hh..gGkhggG.........',
        '.....hggGkg.kgGG..........',
        '......GGGkgkGk............',
        '.........kgGk.............',
        '..........gk..............',
        '....kkkkkkgkkkkkkkkk......',
        '..kkcccccckccccccccckk....',
        '.kccclllllllllllllccclk...',
        '.kcclccccccccccccclccmk...',
        '.kkcclllllllllllllcckkk...',
        '.klkkccccccccccccckkmdk...',
        '.kllmkkkkkkkkkkkkkmmddk...',
        '.kllmmmmmmmmmmmmmmmdddk...',
        '.klmmmmdmmmmmmmdmmmdddk...',
        '.kllmmmdmmmmmmmdmmmdddk...',
        '.kllmmmmmmmdmmmmmmmdddk...',
        'kkllmmmmmmmdmmmmmmmmdddkk.',
        'klllmmmmmmmmmmmmmmmmmdddk.',
        'kkkkkkkkkkkkkkkkkkkkkkkkk.',
    ])


def lantern(lit=True):
    """Hanging lantern, 8x13: brass cap and base, a warm glass."""
    return art([
        '...kk...',
        '..kyyk..',
        '.kkkkkk.',
        'kcyyyymk',
        '.kkkkkk.',
        '.kcccyk.',
        '.kcwcyk.' if lit else '.kmmmdk.',
        '.kccyyk.',
        '.kcyyyk.',
        '.kkkkkk.',
        'kcyyyymk',
        '.kkkkkk.',
    ])


def bridge_post(h=14):
    """End post of the first plank bridge: a carved ball top."""
    im = new(8, h)
    put(im, post(h - 4, 6, cap=False), 1, 4)
    put(im, art(['..kkkk..', '.kcllmk.', 'kcllmmdk', 'kllmmddk', '.kkkkkk.']), 0, 0)
    return im


def plank_stack():
    """A neat little stack of planks, 22x8: pale cut ends, stickers between the layers."""
    return art([
        '..kkkkkkkkkkkkkkkkkk..',
        '..kcclllllllllllllmk..',
        '..kkkkkkkkkkkkkkkkkk..',
        'kkkkkkkkkkkkkkkkkkkkkk',
        'kcclllllllllllllllllmk',
        'kkkkkkkkkkkkkkkkkkkkkk',
        'kcclllllllllllllllllmk',
        'kkkkkkkkkkkkkkkkkkkkkk',
    ])


def lily(i=0):
    return draft('bayou_r1/1x/Specials1/LilyPad/still.png', (i * 32, 0, i * 32 + 32, 16))


def far_forest(im, seed=4, trunks=None, canopy_y=44):
    """Far layer: cool silhouettes of cypress trunks under a far canopy with hanging moss."""
    rnd = random.Random(seed)
    trunks = trunks or [(20, 7), (52, 4), (98, 8), (140, 5), (171, 7), (214, 4), (243, 8)]
    for (x, w) in trunks:
        for y in range(0, 210):
            f = 0
            if y > 140: f = ((y - 140) // 9)
            hl(im, x - f, x + w - 1 + f, y, 't')
        for i in range(2):                                  # a dark bark line or two: not flat bars
            xx = x + 1 + rnd.randint(0, max(0, w - 3)); yy = rnd.randint(60, 120)
            vl(im, xx, yy, yy + rnd.randint(8, 18), 'k')
    for x in range(0, 256):                                 # far canopy with a scalloped underside
        d = [0, 2, 3, 4, 4, 3, 2, 0, 0, 1, 2, 2, 1, 0][(x + seed) % 14] + (3 if (x // 14 + seed) % 3 == 0 else 0)
        vl(im, x, 0, canopy_y + d, 't')
    for _ in range(18):                                     # far hanging moss
        x = rnd.randint(0, 255); ln = rnd.randint(6, 20)
        for i in range(ln):
            px(im, x, canopy_y + 3 + i, 't')
            if i % 3 and i < ln - 2: px(im, x + 1, canopy_y + 3 + i, 't')
    return im


def fog(im, base, height, seed=2, color='q', solid=4):
    """Morning mist as the NES would do it: a bank that is solid at its base and breaks into shorter and
    sparser 1 px strokes with height. Painted over the far layer only (call it before the near layer)."""
    rnd = random.Random(seed)
    rect(im, 0, base - solid + 1, 255, base, color)
    for i in range(solid, height):
        y = base - i
        if i % 2 == 0 and i < height * 0.55:
            ln_r, gap_r = (26, 70), (2, 10)
        elif i % 2 == 0:
            ln_r, gap_r = (10, 34), (14, 50)
        elif i < height * 0.3:
            ln_r, gap_r = (8, 30), (10, 40)
        else:
            continue
        x = rnd.randint(-40, 0)
        while x < 256:
            ln = rnd.randint(*ln_r)
            hl(im, max(0, x), min(255, x + ln), y, color)
            x += ln + rnd.randint(*gap_r)


def canopy_back(im, x0, x1, y, seed=1, skip=0.3):
    """A darker row of leaf clusters behind / below the lit canopy (depth)."""
    rnd = random.Random(seed)
    dark = SCALLOP.copy()
    for yy in range(dark.height):
        for xx in range(dark.width):
            p = dark.getpixel((xx, yy))
            if p[3]: dark.putpixel((xx, yy), RGB['G'] if p in (RGB['h'], RGB['g']) else RGB['k'])
    for x in range(x0, x1, 13):
        if rnd.random() < skip: continue
        put(im, dark, x + rnd.randint(-2, 2), y + rnd.randint(-2, 3))


def shade_under(im, x0, x1, y0, y1):
    """Cast shadow of the canopy on a trunk: one tone down, with a scalloped lower edge."""
    mp = {RGB['l']: RGB['m'], RGB['m']: RGB['d'], RGB['c']: RGB['l']}
    for x in range(max(0, x0), min(im.width - 1, x1) + 1):
        d = [0, 1, 2, 3, 3, 2, 1, 0, 0, 1][(x) % 10]
        for y in range(y0, y1 + d + 1):
            p = im.getpixel((x, y))
            if p in mp: im.putpixel((x, y), mp[p])


def limb_end(h=12):
    """A neat pruning cut at the end of a limb: the pale cut face with one ring."""
    im = new(5, h)
    for y in range(h):
        e = y in (0, h - 1)
        row = '..kkk' if e else ('.kcck' if y in (1, h - 2) else 'kcclk' if y in (2, h - 3) else 'kclck')
        for x, ch in enumerate(row):
            if ch != '.': px(im, x, y, ch)
    return im


def save(im, name):
    """Screens are stored at 2x (game px) and 4x (review)."""
    im2 = im.resize((im.width * 2, im.height * 2), Image.NEAREST)
    im2.save(os.path.join(OUT, name + '.png'))
    im.resize((im.width * 4, im.height * 4), Image.NEAREST).save(os.path.join(OUT, name + '_4x.png'))
