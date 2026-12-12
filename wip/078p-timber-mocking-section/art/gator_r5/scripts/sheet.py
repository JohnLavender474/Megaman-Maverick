"""Writes the deliverables of round 5: strips (1x, 2x), the 4x labeled sheet with the references and the 1x/2x
line-ups, the 4x preview GIFs (one shared palette per GIF, the spec's timings), and scripts/eye_boxes.json (where
each frame's eye is and whether it is a red one; check.py reads it)."""
import os, json, warnings
warnings.simplefilter('ignore')
from lib import *
import build
from build import all_frames
A = all_frames()
MAIN = [k for k in A if not k.startswith('overhead')]
TIME = {'sleep': [.8, .6], 'startle': [.1, .3, .2], 'crawl': [.1] * 6, 'open_jaws': [.1, .3], 'snap': [.075] * 2, 'recover': [.25] * 2,
        'curl': [.125] * 4, 'spin': [.05] * 4, 'dizzy': [.15] * 2, 'lurk': [.2] * 2, 'lurk_sleep': [.8, .6], 'submerge': [.25] * 2,
        'leap': [.1, .6], 'climb_out': [1], 'frozen': [1], 'overhead_zzz': [.3] * 3, 'overhead_alert': [1], 'overhead_stars': [.15] * 2}
MUD = (0x50, 0x30, 0x00, 255)
font = ImageFont.load_default()

def strips():
    json.dump({'angry_states': list(build.ANGRY), 'eyes': build.EYE_LOG}, open(os.path.join(HERE, 'eye_boxes.json'), 'w'), indent=0)
    for key, fr in A.items():
        w, h = fr[0].size
        s = Image.new('RGBA', (w, h * len(fr)), (0, 0, 0, 0))
        for i, im in enumerate(fr): s.paste(im, (0, i * h))
        s.save(os.path.join(OUT, 'strips/1x', key + '.png')); up(s, 2).save(os.path.join(OUT, 'strips/2x', key + '.png'))

def gif(name, frames, times, S=4):
    """frames: RGBA images of one size. One palette for all frames; solid mud-brown ground."""
    cols = [MUD[:3]]
    for im in frames:
        for _, c in im.getcolors(4096):
            if c[3] and c[:3] not in cols: cols.append(c[:3])
    pal = [v for c in cols for v in c] + [0] * (768 - 3 * len(cols))
    out = []
    for im in frames:
        bg = Image.new('RGBA', im.size, MUD); bg.alpha_composite(im); bg = up(bg, S)
        p = Image.new('P', bg.size); p.putpalette(pal)
        idx = {c: i for i, c in enumerate(cols)}
        p.putdata([idx[c[:3]] for c in bg.getdata()]); out.append(p)
    out[0].save(os.path.join(OUT, 'gifs', name + '.gif'), save_all=True, append_images=out[1:], loop=0,
                duration=[max(20, int(round(t * 100)) * 10) for t in times], disposal=1, optimize=False)

def with_over(key, okey):
    """Main animation with the overhead sprite 24 px above the body top, toward the snout (as the spec places it)."""
    res = []; times = []
    mt, ot = TIME[key], TIME[okey]
    total = max(sum(mt), sum(ot)) if key != 'startle' else sum(mt)
    t = 0; step = 0.05
    def at(fr, tm, t):
        t = t % sum(tm); a = 0
        for f, d in zip(fr, tm):
            a += d
            if t < a - 1e-9: return f
        return fr[-1]
    n = int(round(max(total, 2.8 if key != 'startle' else total) / step))
    for i in range(n):
        f = Image.new('RGBA', (48, 48), (0, 0, 0, 0))
        f.alpha_composite(at(A[key], mt, i * step), (0, 16)); f.alpha_composite(at(A[okey], ot, i * step), (10, 6))
        res.append(f); times.append(step)
    return res, times

def gifs():
    for key, fr in A.items():
        fr2 = fr
        if key == 'leap': pass
        gif(key, fr2, TIME[key])
    for key, okey in (('sleep', 'overhead_zzz'), ('startle', 'overhead_alert'), ('dizzy', 'overhead_stars')):
        fr, tm = with_over(key, okey); gif(key + '_with_' + okey.split('_')[1], fr, tm)
    # the whole act in order
    seq = ['sleep', 'sleep', 'startle', 'crawl', 'crawl', 'open_jaws', 'snap', 'recover', 'crawl', 'curl', 'spin', 'spin', 'spin', 'spin',
           'dizzy', 'dizzy', 'dizzy', 'crawl']
    fr = []; tm = []
    for k in seq: fr += A[k]; tm += TIME[k]
    gif('all_land', fr, tm)

def cell(sh, d, im, x, y, name, S=4, bg=MUD, w=None, h=None):
    w = w or im.width; h = h or im.height
    d.rectangle([x, y, x + w * S - 1, y + h * S - 1], fill=bg)
    u = up(im, S); sh.alpha_composite(u, (x + (w * S - u.width) // 2, y + h * S - u.height))
    d.text((x, y + h * S + 2), name, fill=(255, 255, 255, 255), font=font)

def sheet():
    S = 4; cw, chh = 48 * S + 8, 32 * S + 20; cols = 6
    items = [(f'{k} {i + 1}/{len(A[k])}', im) for k in MAIN for i, im in enumerate(A[k])]
    rows = (len(items) + cols - 1) // cols
    r4 = os.path.join(T, 'art/gator_r4/strips/1x')
    def o(p): return Image.open(p).convert('RGBA')
    def r4f(k, i): return split(o(r4 + '/' + k + '.png'), 32)[i]
    refs = [('round 4: crawl', r4f('crawl', 1)), ('round 4: open jaws', r4f('open_jaws', 1)), ('round 4: sleep', r4f('sleep', 1)),
            ('round 4: spin', r4f('spin', 0)), ('round 4: dizzy', r4f('dizzy', 0)), ('round 4: leap', r4f('leap', 0)),
            ('ROUND 5: crawl', A['crawl'][1]), ('ROUND 5: open jaws', A['open_jaws'][1]), ('ROUND 5: sleep', A['sleep'][1]),
            ('ROUND 5: spin', A['spin'][0]), ('ROUND 5: dizzy', A['dizzy'][0]), ('ROUND 5: leap', A['leap'][0]),
            ('ref: CanonHopper stand', ref('Enemies1/CanonHopper/stand.png', 32, 32)), ('ref: CanonHopper hop', ref('Enemies1/CanonHopper/hop.png', 32, 32)),
            ('ref: Mega Man', ref('Megaman/Stand.png', 48, 48).crop((8, 16, 40, 48))), ('ref: MockingByte', ref('Enemies1/MockingByte/hover.png', 24, 24))]
    # the eye states at 8x: a 16 x 12 crop around the eye of one frame per state, and CanonHopper's eye
    def eyecrop(key, i):
        x0, y0, x1, y1, _ = build.EYE_LOG[key][i][0]; cx, cy = (x0 + x1) // 2, (y0 + y1) // 2
        x = min(max(cx - 8, 0), 32); y = min(max(cy - 6, 0), 20); return A[key][i].crop((x, y, x + 16, y + 12))
    eyes = [('awake (crawl)', eyecrop('crawl', 1)), ('asleep: lid shut', eyecrop('sleep', 0)), ('startle: pops', eyecrop('startle', 0)),
            ('head-shake: squint', eyecrop('startle', 1)), ('ANGRY: red (snap)', eyecrop('snap', 0)), ('ANGRY: flash (jaws 2)', eyecrop('open_jaws', 1)),
            ('ANGRY: wheel hub', eyecrop('spin', 0)), ('dizzy: spiral a', eyecrop('dizzy', 0)), ('dizzy: spiral b', eyecrop('dizzy', 1)),
            ('ref: CanonHopper eye', ref('Enemies1/CanonHopper/stand.png', 16, 12, 1, 11))]
    W = cols * cw + 8
    H = 8 + rows * chh + 20 + 3 * chh + 2 * chh + 16 * S + 28 + 20 + 40 + 24 + 72 + 40 + 2 * (12 * 8 + 24) + 20
    sh = Image.new('RGBA', (W, H), (40, 44, 60, 255)); d = ImageDraw.Draw(sh)
    for k, (name, im) in enumerate(items):
        cell(sh, d, im, 8 + (k % cols) * cw, 8 + (k // cols) * chh, name)
    y = 8 + rows * chh
    x = 8
    for key in ('overhead_zzz', 'overhead_alert', 'overhead_stars'):
        for i, im in enumerate(A[key]):
            cell(sh, d, im, x, y, f'{key[9:]} {i + 1}/{len(A[key])}'); x += 16 * S + 8
    # in-context: overhead over the gator
    for key, okey, i, j in (('sleep', 'overhead_zzz', 1, 2), ('startle', 'overhead_alert', 0, 0), ('dizzy', 'overhead_stars', 0, 0)):
        f = Image.new('RGBA', (48, 48), (0, 0, 0, 0)); f.alpha_composite(A[key][i], (0, 16)); f.alpha_composite(A[okey][j], (10, 6))
        d.rectangle([x, y - 0, x + 48 * S - 1, y + 48 * S - 1], fill=MUD); sh.alpha_composite(up(f, S), (x, y))
        d.text((x, y + 48 * S + 2), key + ' + ' + okey[9:], fill=(255, 255, 255, 255), font=font); x += 48 * S + 8
    y += 48 * S + 20
    d.text((8, y), 'Eye states (8x). Red ONLY in the angry states: open_jaws, snap, curl, spin, submerge, leap.', fill=(255, 255, 0, 255), font=font); y += 14
    for k, (name, im) in enumerate(eyes):
        cell(sh, d, im, 8 + (k % 5) * (16 * 8 + 104), y + (k // 5) * (12 * 8 + 24), name, S=8)
    y += 2 * (12 * 8 + 24)
    d.text((8, y), 'Same scale (4x): round 4, round 5, references', fill=(255, 255, 0, 255), font=font); y += 14
    for k, (name, im) in enumerate(refs):
        cell(sh, d, im, 8 + (k % cols) * cw, y + (k // cols) * chh, name, w=48, h=32)
    y += ((len(refs) + cols - 1) // cols) * chh
    line = [ref('Megaman/Stand.png', 48, 48).crop((8, 16, 40, 48)), r4f('crawl', 1), A['crawl'][1], A['crawl'][4], A['sleep'][0],
            A['open_jaws'][1], A['spin'][1], A['dizzy'][0], A['leap'][0], ref('Enemies1/CanonHopper/stand.png', 32, 32),
            ref('Enemies1/MockingByte/hover.png', 24, 24)]
    for S2, lab in ((1, '1x (NES pixels): Mega Man, round 4 crawl, round 5 crawl x2 / sleep / open jaws / spin / dizzy / leap, CanonHopper, MockingByte'), (2, '2x (game scale)')):
        d.text((8, y), lab, fill=(255, 255, 255, 255), font=font); y += 14
        d.rectangle([8, y, W - 9, y + 32 * S2 + 7], fill=MUD); x = 16
        for im in line:
            u = up(im, S2); sh.alpha_composite(u, (x, y + 4 + 32 * S2 - u.height)); x += u.width + 6 * S2
        y += 32 * S2 + 14
    d.text((8, y), 'Gator round 5 "Dredge Gator". 9 colors (NES): ' + ' '.join('%02X%02X%02X' % c[:3] for c in COL.values()) + '. Frozen: 0078F8 3CBCFC FCFCFC.', fill=(200, 200, 200, 255), font=font)
    sh = sh.crop((0, 0, W, y + 18)); sh.save(os.path.join(OUT, 'gator_concept_sheet.png'))
    # separate line-up file
    lw = sum(i.width for i in line) + 6 * len(line) + 16
    lu = Image.new('RGBA', (lw * 2, 32 + 64 + 28), MUD); x = 8
    for im in line:
        lu.alpha_composite(im, (x, 4 + 32 - im.height)); lu.alpha_composite(up(im, 2), (x * 2, 44 + 64 - im.height * 2)); x += im.width + 6
    lu.save(os.path.join(OUT, 'lineup_1x_2x.png'))

if __name__ == '__main__':
    strips(); gifs(); sheet(); print('strips', len(A), '| gifs', len(os.listdir(os.path.join(OUT, 'gifs'))))
