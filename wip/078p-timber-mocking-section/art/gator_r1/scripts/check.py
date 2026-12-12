"""Check the 1x Gator poses: NES colors, no half-transparent pixel, each aligned 8x8 cell fits one of the
two sprite palettes (3 colors + transparent), and each 2x PNG is the exact double of its 1x PNG."""
import glob, os, sys
from lib import *
bad = []; used = set()
files = sorted(glob.glob(os.path.join(OUT, 'poses/1x/*.png')))
for p in files:
    im = Image.open(p).convert('RGBA'); n = os.path.basename(p)
    bad += check(im, n)
    used |= {c[:3] for c in set(im.get_flattened_data() if hasattr(im, 'get_flattened_data') else im.getdata()) if c[3]}
    two = Image.open(p.replace('/1x/', '/2x/')).convert('RGBA')
    if list(up(im, 2).tobytes()) != list(two.tobytes()): bad.append(n + ': 2x is not the double of 1x')
print(len(files), 'files; colors used:', ' '.join('%02X%02X%02X' % c for c in sorted(used)))
print('palette A:', ' '.join('%02X%02X%02X' % c for c in sorted(PAL_A)), '| palette B:', ' '.join('%02X%02X%02X' % c for c in sorted(PAL_B)))
print('\n'.join(bad) if bad else 'ALL CHECKS PASS')
sys.exit(1 if bad else 0)
