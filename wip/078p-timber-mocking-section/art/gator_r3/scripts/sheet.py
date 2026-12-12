"""Writes the deliverables of round 3: strips (1x, 2x), the 4x labeled sheet with the references and the 1x/2x
line-ups, and the 4x preview GIFs (one shared palette per GIF, the spec's timings)."""
import os
from lib import *
from build import all_frames
A = all_frames()
MAIN = [k for k in A if not k.startswith('overhead')]
TIME = {'sleep': [.8, .6], 'startle': [.1, .3, .2], 'crawl': [.1] * 4, 'open_jaws': [.1, .3], 'snap': [.075] * 2, 'recover': [.25] * 2,
        'curl': [.125] * 4, 'spin': [.05] * 4, 'dizzy': [.15] * 2, 'lurk': [.2] * 2, 'lurk_sleep': [.8, .6], 'submerge': [.25] * 2,
        'leap': [.1, .6], 'climb_out': [1], 'frozen': [1], 'overhead_zzz': [.3] * 3, 'overhead_alert': [1], 'overhead_stars': [.15] * 2}
MUD = (0x50, 0x30, 0x00, 255)
font = ImageFont.load_default()

def strips():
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
    r1 = os.path.join(T, 'art/gator_r1/poses/1x'); r2 = os.path.join(T, 'art/gator_r2/strips/1x')
    def o(p): return Image.open(p).convert('RGBA')
    refs = [('round 1: walk', o(r1 + '/gator_walk_1.png')), ('round 1: jaws open', o(r1 + '/gator_jaws_open.png')),
            ('round 1: asleep', o(r1 + '/gator_sleep_1.png')), ('round 1: spin', o(r1 + '/gator_spin_1.png')),
            ('round 2: crawl', split(o(r2 + '/crawl.png'), 32)[1]), ('round 2: open jaws', split(o(r2 + '/open_jaws.png'), 32)[1]),
            ('round 2: sleep', split(o(r2 + '/sleep.png'), 32)[0]), ('round 2: spin', split(o(r2 + '/spin.png'), 32)[0]),
            ('ROUND 3: crawl', A['crawl'][1]), ('ROUND 3: open jaws', A['open_jaws'][1]), ('ROUND 3: sleep', A['sleep'][1]),
            ('ROUND 3: spin', A['spin'][0]),
            ('ref: CanonHopper stand', ref('Enemies1/CanonHopper/stand.png', 32, 32)), ('ref: CanonHopper hop', ref('Enemies1/CanonHopper/hop.png', 32, 32)),
            ('ref: Mega Man', ref('Megaman/Stand.png', 48, 48).crop((8, 16, 40, 48))), ('ref: MockingByte', ref('Enemies1/MockingByte/hover.png', 24, 24))]
    W = cols * cw + 8
    H = 8 + rows * chh + 20 + 2 * chh + 2 * chh + 16 * S + 28 + 20 + 40 + 24 + 72 + 40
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
    d.text((8, y), 'Same scale (4x): round 1, round 2, round 3, references', fill=(255, 255, 0, 255), font=font); y += 14
    for k, (name, im) in enumerate(refs):
        cell(sh, d, im, 8 + (k % cols) * cw, y + (k // cols) * chh, name, w=48, h=32)
    y += ((len(refs) + cols - 1) // cols) * chh
    line = [ref('Megaman/Stand.png', 48, 48).crop((8, 16, 40, 48)), o(r1 + '/gator_walk_1.png'), split(o(r2 + '/crawl.png'), 32)[1], A['crawl'][1], A['sleep'][0],
            A['open_jaws'][1], A['spin'][1], A['dizzy'][0], A['leap'][0], ref('Enemies1/CanonHopper/stand.png', 32, 32),
            ref('Enemies1/MockingByte/hover.png', 24, 24)]
    for S2, lab in ((1, '1x (NES pixels): Mega Man, round 1, round 2, round 3 crawl / sleep / open jaws / spin / dizzy / leap, CanonHopper, MockingByte'), (2, '2x (game scale)')):
        d.text((8, y), lab, fill=(255, 255, 255, 255), font=font); y += 14
        d.rectangle([8, y, W - 9, y + 32 * S2 + 7], fill=MUD); x = 16
        for im in line:
            u = up(im, S2); sh.alpha_composite(u, (x, y + 4 + 32 * S2 - u.height)); x += u.width + 6 * S2
        y += 32 * S2 + 14
    d.text((8, y), 'Gator round 3 "Dredge Gator". Colors (NES): 000000 00A800 B8F8B8 006800 FCFCFC BCBCBC 7C7C7C F83800 A81000 F8B800. Frozen: 0078F8 3CBCFC FCFCFC.', fill=(200, 200, 200, 255), font=font)
    sh = sh.crop((0, 0, W, y + 18)); sh.save(os.path.join(OUT, 'gator_concept_sheet.png'))
    # separate line-up file
    lw = sum(i.width for i in line) + 6 * len(line) + 16
    lu = Image.new('RGBA', (lw * 2, 32 + 64 + 28), MUD); x = 8
    for im in line:
        lu.alpha_composite(im, (x, 4 + 32 - im.height)); lu.alpha_composite(up(im, 2), (x * 2, 44 + 64 - im.height * 2)); x += im.width + 6
    lu.save(os.path.join(OUT, 'lineup_1x_2x.png'))

if __name__ == '__main__':
    strips(); gifs(); sheet(); print('strips', len(A), '| gifs', len(os.listdir(os.path.join(OUT, 'gifs'))))
