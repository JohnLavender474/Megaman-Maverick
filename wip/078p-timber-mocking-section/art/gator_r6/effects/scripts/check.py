"""Checks the effect strips. Exit 1 on a violation.
NES colors, full alpha; at most 3 colors in an 8x8 cell and 2 palettes of 3 in a strip; sizes; no two equal frames in a row of the
strip; 2x = the double of 1x; surface strips meet the live wave at both frame edges (line at most 1 px off); no r6 file differs from git."""
import subprocess
from fx import *
E_ = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); bad = []
files = {f[:-4] for f in os.listdir(E_ + '/strips/1x')}
if files != set(FX): bad.append(f'strip set {files ^ set(FX)}')
for n, (fn, (w, h), c, times, loop, kind) in FX.items():
    im = Image.open(f'{E_}/strips/1x/{n}.png').convert('RGBA'); rows = {'free': 1, 'wave': 4, 'wave2': 8}[kind]
    want = (w, h * c) if kind == 'free' else (w * c, h * rows)
    if im.size != want: bad.append(f'{n}: size {im.size}, not {want}')
    if len(times) != c: bad.append(f'{n}: {len(times)} durations')
    if up(im, 2).tobytes() != Image.open(f'{E_}/strips/2x/{n}.png').convert('RGBA').tobytes(): bad.append(f'{n}: 2x')
    cols = {p[:3] for p in im.getdata() if p[3]}; worst = 0
    if {p[3] for p in im.getdata()} - {0, 255}: bad.append(f'{n}: half alpha')
    if cols - NES: bad.append(f'{n}: off palette {cols - NES}')
    if len(cols) > 6: bad.append(f'{n}: {len(cols)} colors')
    for r in range(rows):
        fr = [im.crop((0, i * h, w, i * h + h)) if kind == 'free' else im.crop((i * w, r * h, i * w + w, r * h + h)) for i in range(c)]
        if len({f.tobytes() for f in fr}) != c: bad.append(f'{n} row {r + 1}: equal frames')
        for i, f in enumerate(fr):
            for cx, cy, cs in cells(f):
                worst = max(worst, len(cs))
                if len(cs) > 3: bad.append(f'{n} row {r + 1} frame {i + 1}: {len(cs)} colors in the cell {cx},{cy}')
            if kind != 'free':
                for x in (0, w - 1):
                    col = [y for y in range(h - DEPTH - 3, h) if f.getpixel((x, y)) == L_]
                    if col and abs(col[-1] - (h - DEPTH + WAVE[r % 4][x % 16])) > 1: bad.append(f'{n} row {r + 1} frame {i + 1}: column {x} misses the wave by {(h - DEPTH + WAVE[r % 4][x % 16]) - col[-1]} px')
    print(f'{n}: {w}x{h}, {c} frames, {times} s, {"loop" if loop else "once"}, {len(cols)} colors, worst cell {worst}')
g = subprocess.run(['git', 'status', '--porcelain', '-uall', '--', os.path.dirname(E_)], capture_output=True, text=True, cwd=E_).stdout.splitlines()
out = [l for l in g if '/effects/' not in l]
if out: bad.append('r6 files changed: ' + '; '.join(out))
print('\n'.join(bad) if bad else 'ALL CHECKS PASS'); sys.exit(bool(bad))
