"""Three ways to draw the bubbles of `submerge`: A in the gator frames (now), B a strip on the mud surface, A+B a strip that starts at the body
and ends at the surface. Writes the strips (1x, 2x), the GIFs (4x art px, as the r6 GIFs), the contact sheet, and checks them.
Run: python3 bubbles.py. It only writes in gator_r6/bubbles/."""
import os, sys
sys.dont_write_bytecode = True
HERE_ = os.path.dirname(os.path.abspath(__file__)); BOUT = os.path.dirname(HERE_)
sys.path.insert(0, os.path.join(BOUT, '..', 'scripts'))
from lib import *
import mud, sheet as r6
from mud import scene, placed
A, GLOW = r6.A, r6.GLOW; LURK, SUB, DT = r6.LURK, r6.SUB, r6.DT
M, D_, L_, W_ = [tuple(bytes.fromhex(h)) + (255,) for h in ('AC7C00', '503000', 'F8D878', 'FCFCFC')]
C = {'W': W_, 'L': L_, 'M': M, 'D': D_}
N, FD = 5, .1                           # 5 frames of 0.1 s = the 0.5 s of submerge
OFF = 8                                 # the gator frame starts at x 8 of a 64 px effect frame (both centered on the body)

# Surface bubbles: mud blisters with a white skin. Each covers the wave lines with a closed outline, so it fits each wave frame and any x.
BLIS = {1: ['.WWW.', 'WMMMW', 'DWWWD'],
        2: ['..WWW..', '.WMMMW.', 'WMWMMMW', 'WMMMMMW', 'DWMMMWD', '.DWWWD.'],
        3: ['...WWW...', '.WWMMMWW.', '.WMWMMMW.', 'WMWMMMMMW', 'WMMMMMMMW', 'WMMMMMMMW', 'DWMMMMMWD', '.DWWWWWD.']}
SINK = {1: 1, 2: 2, 3: 2}               # rows under the mean wave row
POP = ['.....W.....', '.W.......W.', '..W.....W..', '...........', 'WW.......WW', '...........', '..WMMMMMW..', '...DWWWD...']
POP2 = ['L.........L', '...........', '...........', '...........', '.L.......L.', '...........', '...........', '...WWWWW...']
SMALL = {'s': ['.W.', 'W.W', '.W.'], 'd': ['W']}
WAVE_Y = 2                              # mean row of the pale wave line under the mud top

def art(f, rows, x, y):
    for j, r in enumerate(rows):
        for i, c in enumerate(r):
            if c != '.' and 0 <= x + i < f.width and 0 <= y + j < f.height: f.putpixel((x + i, y + j), C[c])
def surf_bub(f, top, cx, st):
    rows = BLIS.get(st) or (POP if st == 'P' else POP2); base = top + WAVE_Y + SINK.get(st, 1) + 1
    art(f, rows, cx + OFF - len(rows[0]) // 2, base - len(rows))
def rise_bub(f, top, cx, y, st): r = SMALL[st]; n = len(r) // 2; art(f, r, cx + OFF - n, top + y - n)

# x = column of the gator frame (0 = snout tip, 47 = tail tip), one stage for each frame: 1-3 = size, P / p = pop, 0 = none
B_SITES = [(2, (1, 2, 3, 'P', 'p')), (20, (0, 1, 2, 3, 'P')), (31, (1, 3, 'P', 'p', 1)), (41, (0, 0, 1, 2, 'P')), (6, (0, 0, 0, 1, 3))]
AB_SITES = [(1, (0, 0, 2, 3, 'P')), (19, (0, 0, 0, 2, 3)), (30, (0, 1, 3, 'P', 'p')), (40, (0, 0, 1, 2, 'P'))]
# (x, y under the mud top, size) for each frame: small bubbles leave the mouth, the claws and the hip, rise 3-4 px a frame and become a surface bubble
AB_RISE = [[(3, 10, 's'), (30, 8, 's'), (39, 13, 'd'), (5, 14, 'd')],
           [(1, 6, 's'), (21, 13, 'd'), (40, 9, 's'), (5, 11, 'd')],
           [(20, 10, 's'), (4, 13, 's'), (33, 14, 'd')],
           [(3, 9, 's'), (32, 10, 's'), (23, 15, 'd')],
           [(2, 6, 's'), (31, 6, 's'), (22, 11, 's'), (5, 14, 'd')]]
TOP = {'surface_bubbles': 11, 'body_to_surface_bubbles': 11}; H_ = {'surface_bubbles': 16, 'body_to_surface_bubbles': 32}
def effect(name, i):
    f = frame(64, H_[name]); top = TOP[name]
    if name == 'body_to_surface_bubbles':
        for b in AB_RISE[i]: rise_bub(f, top, *b)
    for cx, st in (B_SITES if name == 'surface_bubbles' else AB_SITES):
        if st[i]: surf_bub(f, top, cx, st[i])
    return f
FX = {n: [effect(n, i) for i in range(N)] for n in TOP}

def clean_frames():
    """submerge without the bubbles: the same drawing code with empty bubble stamps."""
    old = mud.BUB_S, mud.BUB_L; mud.BUB_S = mud.BUB_L = '\n.\n'
    try: fr = [mud.submerge(k) for k in range(2)]
    finally: mud.BUB_S, mud.BUB_L = old
    for k, n in ((0, 8), (1, 34)):
        a, b = A['submerge'][k], fr[k]; diff = [(x, y) for y in range(FH) for x in range(FW) if a.getpixel((x, y)) != b.getpixel((x, y))]
        assert len(diff) == n and all(a.getpixel(p) == COL['W'] and b.getpixel(p)[3] == 0 for p in diff), (k, len(diff))
    return fr
CLEAN = clean_frames()

W, H, X, TOPY = 80, 48, 16, 23
def shot(opt, key, i, surf, wave, e=None):
    Y = int(round(TOPY - surf)); im = CLEAN[i] if key == 'submerge' and opt != 'a' else A[key][i]
    o = scene(placed([(im, X, Y)], W, H), TOPY, wave, [(GLOW[key][i], X, Y)] if key in GLOW else ())
    if opt != 'a' and e is not None:
        n = {'b': 'surface_bubbles', 'ab': 'body_to_surface_bubbles'}[opt]
        o.alpha_composite(placed([(FX[n][min(N - 1, int(e / FD + 1e-6))], X - OFF, TOPY - TOP[n])], W, H))
    return o
def sequence(opt):
    """lurk 0.4 s, submerge 0.5 s, the last step held for 0.5 s."""
    out = []; w = lambda: int(len(out) * DT / .2 + 1e-6) % 4
    for j in range(8): out.append(shot(opt, 'lurk', r6.pick('lurk', j * DT), LURK, w()))
    for j in range(10): out.append(shot(opt, 'submerge', j // 5, LURK + (SUB - LURK) * j / 10, w(), j * DT))
    return out, [DT] * 17 + [DT + .5]

FONT = ImageFont.load_default()
def text(s, z=2, c=(255, 255, 255, 255)):
    w = FONT.getsize(s)[0] + 2; t = Image.new('RGBA', (w, 12)); d = ImageDraw.Draw(t); d.fontmode = '1'; d.text((1, 0), s, fill=c, font=FONT); return up(t, z)
def save_gif(name, frames, times):
    cols = []
    for im in frames:
        for _, c in im.getcolors(1 << 20):
            if c[:3] not in cols: cols.append(c[:3])
    assert len(cols) < 256; idx = {c: i for i, c in enumerate(cols)}; pal = [v for c in cols for v in c] + [0] * (768 - 3 * len(cols)); out = []
    for im in frames:
        p = Image.new('P', im.size); p.putpalette(pal); p.putdata([idx[c[:3]] for c in im.getdata()]); out.append(p)
    path = os.path.join(BOUT, name + '.gif')
    out[0].save(path, save_all=True, append_images=out[1:], loop=0, duration=[int(round(t * 1000)) for t in times], disposal=1, optimize=False)
    g = Image.open(path); tot = 0
    for i in range(g.n_frames): g.seek(i); tot += g.info['duration']
    assert tot == round(sum(times) * 1000), (name, tot); print(name, g.size, g.n_frames, 'frames', tot, 'ms')

OPT = [('a', 'bubbles_current', 'A: CURRENT'), ('b', 'bubbles_b', 'B: SURFACE ONLY'), ('ab', 'bubbles_a_b', 'A + B: BODY TO SURFACE')]
BG = (40, 44, 60, 255)
def main():
    for d in ('strips/1x', 'strips/2x'): os.makedirs(os.path.join(BOUT, d), exist_ok=True)
    for n, fr in list(FX.items()) + [('submerge_no_bubbles', CLEAN)]:
        h = fr[0].height; s = frame(fr[0].width, h * len(fr))
        for i, f in enumerate(fr): s.paste(f, (0, i * h))
        assert all(c[3] in (0, 255) and (not c[3] or c[:3] in NES) for _, c in s.getcolors(4096)), n
        s.save(os.path.join(BOUT, 'strips/1x', n + '.png')); up(s, 2).save(os.path.join(BOUT, 'strips/2x', n + '.png'))
    seq = {}
    for o, n, _ in OPT: seq[o], times = sequence(o); save_gif(n, [up(f, 4) for f in seq[o]], times)
    S = 4; cw = W * S + 8; side = []
    for j in range(len(times)):
        im = Image.new('RGBA', (3 * cw + 8, H * S + 40), BG)
        for k, (o, _, lab) in enumerate(OPT): im.alpha_composite(text(lab), (8 + k * cw, 6)); im.paste(up(seq[o][j], S), (8 + k * cw, 32))
        side.append(im)
    save_gif('bubbles_side_by_side', side, times)
    ks = [8, 10, 12, 13, 15, 17]; S = 3; cw = W * S + 8; rh = H * S + 30
    sh = Image.new('RGBA', (len(ks) * cw + 8, 3 * rh + 30 + 2 * (32 * S + 30)), BG); y = 6
    for k, j in enumerate(ks): sh.alpha_composite(text(f't = {(j - 8) * DT:.2f} s'), (8 + k * cw, y))
    y += 26
    for o, _, lab in OPT:
        sh.alpha_composite(text(lab, 2, (255, 255, 0, 255)), (8, y))
        for k, j in enumerate(ks): sh.paste(up(seq[o][j], S), (8 + k * cw, y + 24))
        y += rh
    for n, fr in FX.items():
        sh.alpha_composite(text(f'{n}: 64 x {H_[n]} art px, 5 x 0.1 s', 2, (255, 255, 0, 255)), (8, y))
        for i, f in enumerate(fr):
            bg = Image.new('RGBA', f.size, mud.SKY); bg.paste(M, (0, TOP[n] + WAVE_Y, 64, f.height)); bg.alpha_composite(f); sh.paste(up(bg, S), (8 + i * (64 * S + 8), y + 24))
        y += H_[n] * S + 30
    sh.crop((0, 0, sh.width, y)).save(os.path.join(BOUT, 'bubbles_contact_sheet.png'))
if __name__ == '__main__': main()
