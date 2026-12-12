"""Checks the 1x strips of the Gator, round 2. Exit 1 on any violation.
- frame sizes: main strips 48 x 32n with n = the spec's frame count; overhead strips 16 x 16n
- NES master palette only; alpha is 0 or 255
- each aligned 8x8 cell of each frame uses palette A or palette B (3 colors + transparent); 2 palettes in total
  (frozen.png: the same two palettes swapped to the ice colors)
- shared ground line: the lowest opaque row of every main frame is row 31
- one registration: the red lens stays in the cell column of the steel head; crawl length is reported
- spin: no frame is a turn or a mirror of another frame
- each 2x strip is the exact double of its 1x strip"""
import glob, os, sys
from lib import *
SPEC = {'sleep': 2, 'startle': 3, 'crawl': 4, 'open_jaws': 2, 'snap': 2, 'recover': 2, 'curl': 4, 'spin': 4, 'dizzy': 2, 'lurk': 2,
        'lurk_sleep': 2, 'submerge': 2, 'leap': 2, 'climb_out': 1, 'frozen': 1}
OVER = {'overhead_zzz': 3, 'overhead_alert': 1, 'overhead_stars': 2}
bad = []; used = set()
def split(im, h): return [im.crop((0, i * h, im.width, (i + 1) * h)) for i in range(im.height // h)]
found = {os.path.basename(p)[:-4] for p in glob.glob(os.path.join(OUT, 'strips/1x/*.png'))}
if found != set(SPEC) | set(OVER): bad.append('strip set differs from the spec: ' + str(sorted(found ^ (set(SPEC) | set(OVER)))))
for key, n in list(SPEC.items()) + list(OVER.items()):
    p = os.path.join(OUT, 'strips/1x', key + '.png')
    if not os.path.exists(p): continue
    im = Image.open(p).convert('RGBA'); main = key in SPEC
    w, h = (48, 32) if main else (16, 16)
    if im.size != (w, h * n): bad.append(f'{key}: size {im.size}, expected {(w, h * n)}'); continue
    pals = (PAL_A_ICE, PAL_B_ICE) if key == 'frozen' else ((PAL_A, PAL_B) if main else (PAL_B,))
    for i, f in enumerate(split(im, h)):
        name = f'{key}[{i + 1}]'
        bad += check(f, name, pals)
        used |= {c[:3] for _, c in f.getcolors(4096) if c[3]}
        box = f.getbbox()
        if main and box[3] != 32: bad.append(f'{name}: lowest opaque row is {box[3] - 1}, not the ground line 31')
        if main and key != 'frozen':
            reds = [x for y in range(32) for x in range(48) if f.getpixel((x, y))[:3] == COL['R'][:3] and f.getpixel((x, y))[3]]
            if reds and max(reds) > 31: bad.append(f'{name}: red at x {max(reds)} (outside the head / belly cells)')
    two = Image.open(p.replace('/1x/', '/2x/')).convert('RGBA')
    if up(im, 2).tobytes() != two.tobytes(): bad.append(key + ': 2x is not the double of 1x')
sp = split(Image.open(os.path.join(OUT, 'strips/1x/spin.png')).convert('RGBA'), 32)
wh = [f.crop((12, 9, 36, 32)) for f in sp]
def variants(im):
    sq = Image.new('RGBA', (24, 24)); sq.paste(im, (0, 0))
    out = []
    for r in (0, 90, 180, 270):
        t = sq.rotate(r); out += [t.tobytes(), t.transpose(Image.FLIP_LEFT_RIGHT).tobytes()]
    return out
for i in range(4):
    for j in range(i + 1, 4):
        sq = Image.new('RGBA', (24, 24)); sq.paste(wh[j], (0, 0))
        if sq.tobytes() in variants(wh[i]): bad.append(f'spin[{i + 1}] and spin[{j + 1}] are turns/mirrors of one drawing')
cr = split(Image.open(os.path.join(OUT, 'strips/1x/crawl.png')).convert('RGBA'), 32)[1].getbbox()
print('strips:', len(found), '| frames:', sum(SPEC.values()), 'main +', sum(OVER.values()), 'overhead')
print('colors used:', ' '.join('%02X%02X%02X' % c for c in sorted(used)))
print('palette A: 000000 00A800 FCFCFC | palette B: 000000 F83800 FCFCFC | frozen swap: 3CBCFC / 0078F8')
print('crawl[2] bbox x %d..%d = %d px long, y %d..%d' % (cr[0], cr[2] - 1, cr[2] - cr[0], cr[1], cr[3] - 1))
print('\n'.join(bad) if bad else 'ALL CHECKS PASS')
sys.exit(1 if bad else 0)
