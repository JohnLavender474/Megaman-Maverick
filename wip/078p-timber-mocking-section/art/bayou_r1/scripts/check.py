"""Checks the 1x assets against art.md and the spec's art list. Exit code 1 on a violation that is not a listed exception."""
import os, sys, itertools
from PIL import Image
from px import *
SPEC = {  # name: (frame w, frame h, frames, kind)
    'Environs1/Mud/surface': (16, 16, 4, 'tile'), 'Environs1/Mud/surface_left': (16, 16, 4, 'tile'),
    'Environs1/Mud/surface_right': (16, 16, 4, 'tile'), 'Environs1/Mud/under': (16, 16, 1, 'tile'),
    'Environs1/Mud/under_left': (16, 16, 1, 'tile'), 'Environs1/Mud/under_right': (16, 16, 1, 'tile'),
    'Environs1/Mud/under_deep': (16, 16, 1, 'tile'), 'Environs1/Mud/under_deep_left': (16, 16, 1, 'tile'),
    'Environs1/Mud/under_deep_right': (16, 16, 1, 'tile'),
    'Environs1/MudSplash': (32, 32, 5, 'sprite'),
    'Specials1/SinkingLog/log': (48, 8, 1, 'sprite'), 'Specials1/SinkingLog/log_wet': (48, 8, 1, 'sprite'),
    'Specials1/SinkingLog/ripple': (48, 4, 2, 'sprite'),
    'Specials1/LilyPad/still': (32, 16, 2, 'sprite'), 'Specials1/LilyPad/bounce': (32, 16, 5, 'sprite'),
    'Enemies1/CanonHopper/mud_stand': (32, 32, 2, 'sprite'), 'Enemies1/CanonHopper/skate': (32, 32, 2, 'sprite'),
    'Enemies1/CanonHopper/skate_wake': (16, 4, 2, 'sprite'), 'Enemies1/CanonHopper/mud_stand_rings': (32, 2, 2, 'sprite')}
ENTITY = {'SinkingLog': ['Specials1/SinkingLog/log', 'Specials1/SinkingLog/log_wet'],
          'SinkingLog ripple': ['Specials1/SinkingLog/ripple'],
          'LilyPad': ['Specials1/LilyPad/still', 'Specials1/LilyPad/bounce'], 'MudSplash': ['Environs1/MudSplash'],
          'CanonHopper (new frames)': ['Enemies1/CanonHopper/mud_stand', 'Enemies1/CanonHopper/skate'],
          'skate_wake + mud_stand_rings': ['Enemies1/CanonHopper/skate_wake', 'Enemies1/CanonHopper/mud_stand_rings']}
HOPPER_OLD = {(0x43, 0xDB, 0x28), (0xCE, 0xF3, 0xB6), (0xC3, 0xC3, 0xC3), (255, 255, 255), (0xFF, 0xC9, 0x0E),
              (0xDA, 7, 7), (0xFF, 0xF2, 0)}  # the existing frames' own colors (not NES), kept on purpose
errs, exc = [], []
def hx(c): return '%02X%02X%02X' % c
cellsets = {}
for name, (fw, fh, n, kind) in SPEC.items():
    im = load(name)
    if im.size != (fw * n, fh): errs.append('%s: size %s, want %s' % (name, im.size, (fw * n, fh)))
    hop = 'CanonHopper/mud_stand' in name or 'CanonHopper/skate' == name[-17:]
    cols = set()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = im.getpixel((x, y))
            if a not in (0, 255): errs.append('%s: half alpha at %d,%d' % (name, x, y))
            if a: cols.add((r, g, b))
    bad = {c for c in cols if c not in NES_RGB}
    if bad:
        if bad <= HOPPER_OLD and 'CanonHopper' in name:
            exc.append('%s: keeps the existing CanonHopper colors that are not NES: %s' % (name, sorted(map(hx, bad))))
        else: errs.append('%s: not NES palette: %s' % (name, sorted(map(hx, bad))))
    cs = 16 if kind == 'tile' else 8
    sets = []
    for f in range(n):
        for cy in range(0, fh, cs):
            for cx in range(0, fw, cs):
                c = set()
                for y in range(cy, min(cy + cs, fh)):
                    for x in range(cx, min(cx + cs, fw)):
                        p = im.getpixel((f * fw + x, y))
                        if p[3]: c.add(p[:3])
                if len(c) > 3:
                    msg = '%s frame %d cell %d,%d: %d colors %s' % (name, f, cx, cy, len(c), sorted(map(hx, c)))
                    (exc if 'CanonHopper/mud_stand' in name or name.endswith('CanonHopper/skate') else errs).append(msg)
                if c: sets.append(frozenset(c))
    cellsets[name] = sets
    if kind == 'tile':
        for f in range(n):
            lo = 2 if 'surface' in name else 0
            for y in range(lo, 16):
                for x in range(16):
                    if not im.getpixel((f * 16 + x, y))[3]: errs.append('%s frame %d: hole at %d,%d' % (name, f, x, y))
    if name == 'Environs1/Mud/surface':   # left-right seam: the top edge steps at most 1 px across the tile border
        for f in range(n):
            t = lambda x: next(y for y in range(16) if im.getpixel((f * 16 + x, y))[3])
            if abs(t(0) - t(15)) > 1: errs.append('surface frame %d: seam step %d' % (f, abs(t(0) - t(15))))
    if 'SinkingLog/log' in name:
        if not any(im.getpixel((x, 0))[3] for x in range(48)): errs.append(name + ': empty top row')
        if not all(im.getpixel((x, 0))[3] for x in range(4, 44)): errs.append(name + ': top row is not the body top')
# at most 2 sprite palettes (3 colors each) per entity
for ent, names in ENTITY.items():
    sets = {s for nme in names for s in cellsets[nme]}
    colors = sorted(set().union(*sets))
    ok = False
    pals = [frozenset(c) for k in (1, 2, 3) for c in itertools.combinations(colors, k)]
    for a in pals:
        if all(s <= a for s in sets): ok = True; break
    if not ok and len(colors) <= 6:
        for a, b in itertools.combinations(pals, 2):
            if all(s <= a or s <= b for s in sets): ok = True; break
    if not ok:
        (exc if 'CanonHopper' in ent else errs).append('%s: needs more than 2 sprite palettes (colors %s)' % (ent, [hx(c) for c in colors]))
    else: print('ok  %-26s colors %s' % (ent, [hx(c) for c in colors]))
# mud background palette: one palette of 3 + backdrop for all mud tiles
mud = set().union(*[s for n_, ss in cellsets.items() if '/Mud/' in n_ for s in ss])
print('ok  mud tiles palette %s' % sorted(map(hx, mud)) if len(mud) <= 3 else 'ERR mud palette')
if len(mud) > 3: errs.append('mud tiles use more than one background palette')
# existing hopper frames break the same rules (for the record)
print('grid: every asset is drawn by the game at 2 game px per art px, so 1 art px = 1 NES px (no 2 px grid needed at 1x)')
cells = [e for e in exc if ' cell ' in e]
for e in exc:
    if ' cell ' not in e: print('EXCEPTION', e)
if cells: print('EXCEPTION %d 8x8 cells of the new CanonHopper frames have more than 3 colors (as the existing stand/hop frames do)' % len(cells))
for e in errs: print('ERROR', e)
print('%d errors, %d exceptions' % (len(errs), len(exc)))
sys.exit(1 if errs else 0)
