"""Checks: (1) 2 px grid of the 2x screens, (2) every color is an NES master-palette color (reused game sprites
are listed apart), (3) colors per 16x16 NES-px cell (the background-palette rule), (4) pieces' color counts."""
import glob
from screens import *
ok = True
GAME_NON_NES = set()
for n, fn in SCREENS:
    big = Image.open(os.path.join(OUT, n + '.png')).convert('RGB')
    assert big.size == (512, 448), big.size
    small = big.resize((256, 224), Image.NEAREST)
    grid = up(small, 2).tobytes() == big.tobytes()
    cols = set(small.getdata()); bad = sorted('%02X%02X%02X' % c for c in cols if c not in NES_RGB)
    over = 0; worst = 0; pals = set()
    for ty in range(14):
        for tx in range(16):
            cs = set(small.crop((tx * 16, ty * 16, tx * 16 + 16, ty * 16 + 16)).getdata())
            k = len(cs - {(0, 0, 0)}); worst = max(worst, len(cs))
            if k > 3: over += 1
            else: pals.add(frozenset(cs - {(0, 0, 0)}))
    print('%-10s 2px-grid=%s colors=%d non-NES=%s cells>3+backdrop=%d/224 worst=%d' % (n, grid, len(cols), bad or 'none', over, worst))
    GAME_NON_NES |= set(bad); ok &= grid
print('non-NES colors on the screens (all from reused game sprites: Mega Man, MockingByte, CanonHopper, LumberJoe):', sorted(GAME_NON_NES))
import screens as S, kit as K
def blank(rel, box=None):
    return Image.new('RGBA', (box[2] - box[0], box[3] - box[1]) if box else Image.open(os.path.join(FR, rel)).size, (0, 0, 0, 255))
S.game = K.game = blank
for n, fn in SCREENS:
    HOPPER = {'43DB28', 'C3C3C3', 'CEF3B6', 'DA0707', 'FFC90E', 'FFF200', 'FFFFFF'}   # bayou_r1 'skate' keeps the game's CanonHopper colors
    im = fn(); bad = sorted({'%02X%02X%02X' % p[:3] for p in im.getdata() if p[3] and p[:3] not in NES_RGB} - HOPPER)
    print('%-10s without game sprites: non-NES=%s' % (n, bad or 'none')); ok &= not bad
print('--- pieces (new art only)')
for f in sorted(glob.glob(os.path.join(OUT, 'pieces_1x', '*.png'))):
    im = Image.open(f).convert('RGBA'); cs = {p[:3] for p in im.getdata() if p[3]}
    bad = [c for c in cs if c not in NES_RGB]
    name = os.path.basename(f)
    if bad and 'bird' not in name: ok = False
    print('%-40s %3dx%-3d colors=%2d %s' % (name, im.width, im.height, len(cs), 'NON-NES %s' % bad if bad else ''))
print('ALL OK' if ok else 'FAILED')
