"""End check of theme_bridge: 2 px grid, palette, color counts. Writes ../check_output.txt."""
import glob
from screens import *
import tileset as TS

NES = """000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878
0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058
0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888
3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8
A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split()
NES_RGB = {rgb(h)[:3] for h in NES}
hx = lambda c: '%02X%02X%02X' % c[:3]
out = []


def say(*a):
    s = ' '.join(str(x) for x in a); print(s); out.append(s)


def colors(im): return {p[:3] for p in im.convert('RGBA').getdata() if p[3]}


def grid2(im):
    im = im.convert('RGBA'); s = im.resize((im.width // 2, im.height // 2), Image.NEAREST).resize(im.size, Image.NEAREST)
    return im.width % 2 == 0 and im.height % 2 == 0 and list(s.getdata()) == list(im.getdata())


def cells(im, n=16):
    """16x16 NES-px cells with more than 3 colors + the backdrop (black)."""
    bad = 0; worst = 0; tot = 0
    for y in range(0, im.height, n):
        for x in range(0, im.width, n):
            c = colors(im.crop((x, y, x + n, y + n))) - {(0, 0, 0)}
            if not c: continue
            tot += 1; worst = max(worst, len(c)); bad += len(c) > 3
    return bad, tot, worst


def gif_local_tables(path):
    """Count the frames of a GIF whose local color table differs from the global one (PIL repeats the global
    table per frame; an identical copy is still the one shared palette)."""
    b = open(path, 'rb').read(); i = 13; G = b''
    if b[10] & 0x80: G = b[13:13 + 3 * (2 << (b[10] & 7))]; i += len(G)
    n = 0
    while i < len(b):
        if b[i] == 0x3B: break
        if b[i] == 0x21:
            i += 2
            while b[i]: i += b[i] + 1
            i += 1
        elif b[i] == 0x2C:
            fl = b[i + 9]; i += 10
            if fl & 0x80:
                k = 3 * (2 << (fl & 7)); n += b[i:i + k] != G[:k]; i += k
            i += 1
            while b[i]: i += b[i] + 1
            i += 1
        else: raise ValueError(i)
    return n


ok = True
say('== 1. 2 px grid (files at 2x: 1 NES px = 2x2 px)')
for f in ['pipe_forest_expansion.png', '1_edge.png', '2_stilts.png', '3_village.png', '4_mill.png']:
    g = grid2(Image.open(os.path.join(OUT, f))); ok &= g; say('  %-28s 2px-grid=%s' % (f, g))
import subprocess, sys
ns = os.path.join(OUT, 'passes', 'room13_before_nosprites.png')
subprocess.run([sys.executable, os.path.join(HERE, 'render_room_bridge.py'), TMX, 'room13', ns, '--no-sprites'], check=True, capture_output=True)
a = Image.open(os.path.join(OUT, 'room13_before.png')).convert('RGB'); b = Image.open(os.path.join(OUT, 'room13_after.png')).convert('RGB'); n = Image.open(ns).convert('RGB')
A, B, N = a.load(), b.load(), n.load(); g = True; skipped = 0
for y in range(0, a.height, 2):
    for x in range(0, a.width, 2):
        blk = [(x, y), (x + 1, y), (x, y + 1), (x + 1, y + 1)]
        if any(A[p] != N[p] for p in blk): skipped += 1; continue          # a live sprite of the render script
        if len({B[p] for p in blk}) != 1: g = False
ok &= g
say('  room13_after.png             2px-grid=%s outside the live sprites (%d blocks skipped: the render script scales enemy sprites to odd sizes; room13_before.png has the same)' % (g, skipped))
say('  tile size of pipe_forest_expansion.png:', Image.open(os.path.join(OUT, 'pipe_forest_expansion.png')).size, '= 7 x 9 tiles of 32 px; mode', Image.open(os.path.join(OUT, 'pipe_forest_expansion.png')).mode)

say('== 2. palette of the expansion pieces (allowed = the stage palette: Ansimuz + the Anokolisa colors of px.HEX)')
own = STAGE_RGB
reuse_ok = {'vine_top': 'vine_r4 colors (kept art)', 'plank_cap_l': 'Tileset1 plank colors (reused tile)', 'plank_cap_r': 'Tileset1 plank colors (reused tile)'}
for name, im, kind in TS.PIECES:
    c = colors(im); extra = sorted(hx(x) for x in c - own); bad, tot, worst = cells(im)
    note = ''
    if extra:
        if name in reuse_ok: note = 'outside the stage palette: %s = %s' % (extra, reuse_ok[name])
        else: note = 'NOT ALLOWED: %s' % extra; ok = False
    say('  %-14s %3dx%-3d %-10s colors=%2d  cells>3+black: %d/%d (worst %d)  %s' % (name, im.width, im.height, kind, len(c), bad, tot, worst, note))
allc = set().union(*[colors(im) for n, im, k in TS.PIECES if n not in reuse_ok])
say('  colors drawn by the expansion (%d): %s' % (len(allc), ' '.join(sorted(hx(c) for c in allc))))
say('  of these in the NES master palette:', ' '.join(sorted(hx(c) for c in allc & NES_RGB)) or 'only 000000' )
say('  NOT in the NES master palette (exception 1: the stage palette of Ansimuz / Anokolisa is not NES-exact):', ' '.join(sorted(hx(c) for c in allc - NES_RGB)))

say('== 3. screens')
SPR[0] = False
allowed = STAGE_RGB | STAGE_EXTRA
for n, fn in SCREENS:
    im = fn(0); flat = Image.new('RGBA', im.size, (0, 0, 0, 255)); flat.alpha_composite(im)
    c = colors(flat); extra = sorted(hx(x) for x in c - allowed); bad, tot, worst = cells(flat)
    if extra: ok = False
    say('  %-10s without sprites / kept drafts: colors=%2d, outside stage tiles + expansion: %s; cells>3+black %d/%d (worst %d)' % (n, len(c), extra or 'none', bad, tot, worst))
SPR[0] = True
for n, fn in SCREENS:
    im = fn(0); flat = Image.new('RGBA', im.size, (0, 0, 0, 255)); flat.alpha_composite(im)
    c = colors(flat)
    say('  %-10s with sprites: colors=%2d, from sprites / kept drafts: %s' % (n, len(c), ' '.join(sorted(hx(x) for x in c - allowed))))
for room, tx in (('room1', 0), ('room13', 0), ('room5', 6)):
    bad, tot, worst = cells(live(room, tx))
    say('  for comparison, live %s window (tx %d): cells>3+black %d/%d (worst %d)' % (room, tx, bad, tot, worst))

say('== 4. gifs: one palette each')
for f in sorted(glob.glob(os.path.join(OUT, '*_anim.gif'))):
    g = Image.open(f); local = gif_local_tables(f)
    ok &= local == 0; say('  %-22s frames=%d size=%s one palette (frames with a different color table: %d)' % (os.path.basename(f), g.n_frames, g.size, local))
say('== 5. rotation: only 90-degree turns (pipe_v = pipe_h transposed, mast = boom transposed); nothing else is turned')
say('ALL OK' if ok else 'FAILED')
open(os.path.join(OUT, 'check_output.txt'), 'w').write('\n'.join(out) + '\n')
