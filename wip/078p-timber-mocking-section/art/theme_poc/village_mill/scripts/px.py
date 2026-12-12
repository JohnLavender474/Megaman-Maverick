"""Pixel helpers. Everything is painted in NES-pixel space (256x224 per screen);
the output is scaled x2 (game px, so the 2 px grid holds by construction) and x4 (review)."""
import os, random
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.dirname(HERE)
T = os.path.abspath(os.path.join(OUT, '..', '..', '..'))
REPO = os.path.abspath(os.path.join(T, '..', '..'))
WT = os.path.join(REPO, '.worktrees', 'mega-refactor-078p-timber-mocking-section')
FR = os.path.join(WT, 'assets', 'sprites', 'frames')


def h(s):
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), 255)


# THEME.md palette (names used by every piece)
K = h('000000')
WD, WM, WL, WC = h('503000'), h('AC7C00'), h('FCA044'), h('FCE0A8')   # wood dark/mid/light/cut face
GD, GM, GL = h('005800'), h('00A800'), h('58D854')                     # foliage
BR, BL = h('F8B800'), h('FCE0A8')                                      # brass (with WM as its shadow)
RD, RL = h('A81000'), h('F83800')                                      # painted red
BD, BM, BC = h('0000BC'), h('0058F8'), h('3CBCFC')                     # painted blue / cool light
SD, SM, SL = h('7C7C7C'), h('BCBCBC'), h('FCFCFC')                     # steel
MUDL = h('F8D878')
# decorative cable rule (trees_r2): darker, no shine
DG, DB, DBS = h('007800'), h('0000BC'), h('004058')
# far layer (village) and sunset (mill)
FAR, FARL = h('004058'), h('008888')
SK1, SK2, SK3, SK4 = h('E45C10'), h('F87858'), h('FCA044'), h('F8D878')
SIL1, SIL2 = h('881400'), h('503000')

NES = set(h(x) for x in """000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878
0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058
0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888
3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8
A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split())


class Cv:
    def __init__(self, w, hh, bg=None):
        self.im = Image.new('RGBA', (w, hh), bg or (0, 0, 0, 0))
        self.p = self.im.load()
        self.w, self.h = w, hh

    def px(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h and c is not None:
            self.p[x, y] = c

    def get(self, x, y):
        if 0 <= x < self.w and 0 <= y < self.h:
            return self.p[x, y]
        return None

    def rect(self, x, y, w, hh, c):
        for j in range(y, y + hh):
            for i in range(x, x + w):
                self.px(i, j, c)

    def hl(self, x, y, w, c):
        self.rect(x, y, w, 1, c)

    def vl(self, x, y, hh, c):
        self.rect(x, y, 1, hh, c)

    def box(self, x, y, w, hh, fill, edge=K):
        self.rect(x, y, w, hh, edge)
        self.rect(x + 1, y + 1, w - 2, hh - 2, fill)

    def line(self, x0, y0, x1, y1, c):
        dx, dy = abs(x1 - x0), abs(y1 - y0)
        sx = 1 if x0 < x1 else -1
        sy = 1 if y0 < y1 else -1
        e = dx - dy
        while True:
            self.px(x0, y0, c)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * e
            if e2 > -dy:
                e -= dy; x0 += sx
            if e2 < dx:
                e += dx; y0 += sy

    def disc(self, cx, cy, r, c, test=None):
        """filled disc; cx,cy may be .5 values"""
        for y in range(int(cy - r - 1), int(cy + r + 2)):
            for x in range(int(cx - r - 1), int(cx + r + 2)):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r and (test is None or test(x, y)):
                    self.px(x, y, c)

    def art(self, x, y, rows, leg):
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch in leg and leg[ch] is not None:
                    self.px(x + i, y + j, leg[ch])

    def paste(self, im, x, y):
        self.im.alpha_composite(im, (x, y)) if x >= 0 and y >= 0 else self._paste_clip(im, x, y)
        self.p = self.im.load()

    def _paste_clip(self, im, x, y):
        cx, cy = max(0, -x), max(0, -y)
        im = im.crop((cx, cy, im.width, im.height))
        self.im.alpha_composite(im, (max(0, x), max(0, y)))

    def outline(self, c=K, box=None):
        """1 px outline round all opaque pixels (in box) on transparent neighbours"""
        x0, y0, x1, y1 = box or (0, 0, self.w, self.h)
        add = []
        for y in range(y0, y1):
            for x in range(x0, x1):
                if self.p[x, y][3] == 0:
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        q = self.get(x + dx, y + dy)
                        if q and q[3]:
                            add.append((x, y)); break
        for x, y in add:
            self.p[x, y] = c

    def save(self, name, scales=(2, 4)):
        for s in scales:
            self.im.resize((self.w * s, self.h * s), Image.NEAREST).save(
                os.path.join(OUT, name if s == 2 else name.replace('.png', '_%dx.png' % s)))


LEG = {'.': None, 'k': K, 'd': WD, 'm': WM, 'l': WL, 'c': WC, 'G': GD, 'g': GM, 'h': GL,
       'b': BR, 'B': BL, 'R': RD, 'r': RL, 'N': BD, 'n': BM, 'y': BC, 'S': SD, 's': SM, 'w': SL,
       'u': MUDL, 'e': DG, 'f': DB, 't': DBS}


def frame(path, idx=0, fw=None, fh=None, vertical=None):
    """a frame of a game strip (frames stacked vertically or laid horizontally)"""
    im = Image.open(path).convert('RGBA')
    if fw is None:
        fw = fh = min(im.size)
    if vertical is None:
        vertical = im.height > im.width
    if vertical:
        return im.crop((0, idx * fh, fw, idx * fh + fh))
    return im.crop((idx * fw, 0, idx * fw + fw, fh))


def flip(im):
    return im.transpose(Image.FLIP_LEFT_RIGHT)


FONT = {
    '0': ['111', '101', '101', '101', '111'], '1': ['010', '110', '010', '010', '111'],
    '2': ['111', '001', '111', '100', '111'], '3': ['111', '001', '011', '001', '111'],
    '4': ['101', '101', '111', '001', '001'], '5': ['111', '100', '111', '001', '111'],
    '6': ['111', '100', '111', '101', '111'], '7': ['111', '001', '010', '010', '010'],
    '8': ['111', '101', '111', '101', '111'], '9': ['111', '101', '111', '001', '111'],
    'M': ['10001', '11011', '10101', '10001', '10001'], 'I': ['111', '010', '010', '010', '111'],
    'L': ['100', '100', '100', '100', '111'], ' ': ['000'] * 5,
    'Y': ['101', '101', '010', '010', '010'], 'A': ['010', '101', '111', '101', '101'],
    'R': ['110', '101', '110', '101', '101'], 'D': ['110', '101', '101', '101', '110'],
}


def text(cv, x, y, s, c):
    for ch in s:
        g = FONT[ch]
        for j, row in enumerate(g):
            for i, b in enumerate(row):
                if b == '1':
                    cv.px(x + i, y + j, c)
        x += len(g[0]) + 1
    return x
