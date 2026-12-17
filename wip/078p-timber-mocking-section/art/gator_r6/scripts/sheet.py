"""Writes the deliverables of round 6: all strips (1x, 2x; the round 5 strips are rebuilt unchanged), scripts/eye_boxes.json, the GIFs
(4x) of the mud states and the contact sheet."""
import json, os, math
from lib import *
import build, mud
from mud import scene, placed
A = build.all_frames()
GLOW = {k: [mud.glow(f, e) for f, e in zip(A[k], build.EYE_LOG[k])] for k in mud.GLOW}
NEW = ('submerge', 'dive', 'swim', 'bite', 'leap')
TIME = {'lurk': [.2] * 2, 'submerge': [.25] * 2, 'dive': [.1] * 4, 'swim': [.1] * 6, 'bite': [.05, .15, .15, .25], 'leap': [.3, .2, .3]}
BROWN = (0x50, 0x30, 0x00, 255); LURK = 22; SWIM = 8; SUB = 12     # the mud top as a frame row: body top 0.375 tiles above / 0.5 / 0.25 tiles under it
DEEP = -24
R5LEAP = split(Image.open(os.path.join(T, 'art/gator_r5/strips/1x/leap.png')).convert('RGBA'), 32)
for d_ in ('strips/1x', 'strips/2x', 'gifs', 'study'): os.makedirs(os.path.join(OUT, d_), exist_ok=True)

def strips():
    json.dump({'angry_states': list(build.ANGRY), 'eyes': build.EYE_LOG}, open(os.path.join(HERE, 'eye_boxes.json'), 'w'), indent=0)
    for key, fr in list(A.items()) + [(k + '_glow', g) for k, g in GLOW.items()]:
        w, h = fr[0].size; s = Image.new('RGBA', (w, h * len(fr)))
        for i, im in enumerate(fr): s.paste(im, (0, i * h))
        s.save(os.path.join(OUT, 'strips/1x', key + '.png')); up(s, 2).save(os.path.join(OUT, 'strips/2x', key + '.png'))

def gif(name, frames, times, S=4):
    cols = []
    for im in frames:
        for _, c in im.getcolors(65536):
            if c[:3] not in cols: cols.append(c[:3])
    pal = [v for c in cols for v in c] + [0] * (768 - 3 * len(cols)); idx = {c: i for i, c in enumerate(cols)}; out = []
    for im in frames:
        g = up(im, S); p = Image.new('P', g.size); p.putpalette(pal); p.putdata([idx[c[:3]] for c in g.getdata()]); out.append(p)
    out[0].save(os.path.join(OUT, 'gifs', name + '.gif'), save_all=True, append_images=out[1:], loop=0,
                duration=[int(round(t * 100)) * 10 for t in times], disposal=1, optimize=False)

def on(im, c=BROWN):
    o = Image.new('RGBA', im.size, c); o.alpha_composite(im); return o
def game(key, i, surf, wave=0, glow=True):
    """One frame in the mud, 64 x 40. surf = the mud top as a frame row."""
    g = [(GLOW[key][i], 8, 4)] if glow and key in GLOW else ()
    return scene(placed([(A[key][i], 8, 4)], 64, 40), surf + 4, wave, g)
def game_im(im, surf): return scene(placed([(im, 8, 4)], 64, 40), surf + 4)

def pick(key, t, loop=True):
    tm = TIME[key]; t = t % sum(tm) if loop else min(t, sum(tm) - 1e-6); a = 0
    for i, d in enumerate(tm):
        a += d
        if t < a - 1e-6: return i
    return len(tm) - 1

DT = .05
def hunt():
    """lurk 0.8 -> dive 0.4 -> swim 1.2 at 3 tiles/s -> bite 0.2 at 8 tiles/s + 0.4 recover -> rise 0.4 -> lurk. 1 tile = 16 art px."""
    man = ref('Megaman/Stand.png', 48, 48); W, H, top = 208, 64, 20
    x = 152.; out = []; t = 0.; n = 0
    for st, dur in (('lurk', .8), ('dive', .4), ('swim', 1.2), ('bite', .6), ('rise', .4), ('lurk2', .4)):
        for j in range(int(round(dur / DT))):
            t = j * DT; key = {'lurk2': 'lurk', 'rise': 'dive'}.get(st, st); i = pick(key, t)
            if st == 'rise': i = 3 - i
            q = {'lurk': 0, 'lurk2': 0, 'dive': t / dur, 'rise': 1 - t / dur}.get(st, 1); surf = LURK + (SWIM - LURK) * q
            x -= DT * 16 * {'lurk': 2, 'swim': 3, 'bite': 8 if t < .2 - 1e-6 else 0}.get(st, 0)
            X, Y = int(round(x)), int(round(top - surf))
            g = [(GLOW[key][i], X, Y)] if key in GLOW else ()
            out.append(scene(placed([(man.transpose(Image.FLIP_LEFT_RIGHT), 4, 4), (A[key][i], X, Y)], W, H), top, int(n * DT / .2), g)); n += 1
    return out

def breach():
    """submerge 0.5 -> leap 2.5 tiles -> back into the mud -> lurk. Gravity 22.5 tiles/s2."""
    W, H, top = 112, 88, 66; vy0 = math.sqrt(2 * 22.5 * 2.5); out = []; x = 44.; b0 = float(SUB)
    def add(key, i, surf):
        X, Y = int(round(x)), int(round(top - surf))
        out.append(scene(placed([(A[key][i], X, Y)], W, H), top, int(len(out) * DT / .2), [(GLOW[key][i], X, Y)] if key in GLOW else ()))
    for j in range(6): add('lurk', pick('lurk', j * DT), LURK)
    for j in range(10): add('submerge', j // 5, LURK + (SUB - LURK) * j / 10)
    t = 0
    while True:
        h = (vy0 * t - 11.25 * t * t) * 16; v = vy0 - 22.5 * t
        if t and h <= 0: break
        add('leap', 0 if v > 2.5 else 1 if v > -2.5 else 2, b0 + h); x -= 1.2 * 16 * DT; t += DT
    for j in range(3): add('dive', 3 - j, b0 + (LURK - b0) * j / 3)
    for j in range(8): add('lurk', pick('lurk', j * DT), LURK)
    return out

def gifs():
    for key in NEW:
        gif(key + '_color', [on(im) for im in A[key]], TIME[key])
        n = int(round(sum(TIME[key]) / DT)); reps = {'swim': 4, 'bite': 4}.get(key, 1); fr = []
        for j in range(n * reps):
            end = {'submerge': SUB}.get(key, SWIM)
            surf = {'swim': SWIM, 'bite': 4, 'leap': DEEP}.get(key, LURK + (end - LURK) * (j % n) / n)
            fr.append(game(key, pick(key, j * DT), int(round(surf)), int(j * DT / .2)))
        gif(key + '_mud', fr, [DT] * len(fr))
    for name, fr in (('act_hunt_mud', hunt()), ('act_leap_mud', breach())): gif(name, fr, [DT] * len(fr), 3)

lab = lambda k, i: f'{k} {i + 1}/{len(A[k])}  {TIME[k][i]:.2f} s'
col = lambda im: on(placed([(im, 8, 6)], 64, 40))
def write_sheet(rows, path, cols, foot=()):
    S = 4; font = ImageFont.load_default(); cw, ch = 64 * S + 8, 40 * S + 22
    W = max(cols * cw, len(foot) * 132) + 8; H = len(rows) * (ch + 20) + 14 + (112 if foot else 0)
    sh = Image.new('RGBA', (W, H), (40, 44, 60, 255)); d = ImageDraw.Draw(sh); y = 6
    for title, cells in rows:
        d.text((8, y), title, fill=(255, 255, 0, 255), font=font); y += 18
        for k, (name, im) in enumerate(cells):
            sh.paste(up(im, S), (8 + k * cw, y)); d.text((8 + k * cw, y + 40 * S + 2), name, fill=(255, 255, 255, 255), font=font)
        y += ch + 2
    if foot:
        d.text((8, y), 'Game scale (2x): ' + ', '.join(f'{k} {i + 1}' for k, i, _ in foot), fill=(255, 255, 0, 255), font=font); y += 18
        for n, (k, i, s) in enumerate(foot): sh.paste(up(game(k, i, s), 2), (8 + n * 132, y))
    sh.save(os.path.join(OUT, path))

def sheet():
    R = lambda title, k, f: (title, [(lab(k, i), f(i)) for i in range(len(A[k]))])
    rows = [
        ('ROUND 5 lurk, color, and in the game', [(lab('lurk', i), col(A['lurk'][i])) for i in range(2)] + [(lab('lurk', i), game('lurk', i, LURK)) for i in range(2)]),
        ('ROUND 6 submerge, color, and in the game (the code lowers the body 0.625 tiles over the 0.5 s)', [(lab('submerge', i), col(A['submerge'][i])) for i in range(2)] + [(lab('submerge', i), game('submerge', i, (19, 14)[i])) for i in range(2)]),
        R('ROUND 6 dive, color', 'dive', lambda i: col(A['dive'][i])),
        R('ROUND 6 dive, in the game (the code lowers the body 0.875 tiles over the 0.4 s)', 'dive', lambda i: game('dive', i, 22 - 14 * i // 3)),
        R('ROUND 6 swim, color (loop)', 'swim', lambda i: col(A['swim'][i])),
        R('ROUND 6 swim, in the game (body top 0.5 tiles under the surface, the shallowest swim)', 'swim', lambda i: game('swim', i, SWIM, i // 2)),
        R('ROUND 6 bite, color (1-2 = the 0.2 s lunge, 3-4 = the 0.4 s recover)', 'bite', lambda i: col(A['bite'][i])),
        R('ROUND 6 bite, in the game', 'bite', lambda i: game('bite', i, 2, i)),
        ('ROUND 6 leap, color, and the round 5 leap', [(n, col(im)) for n, im in zip(('leap 1/3  rising', 'leap 2/3  top', 'leap 3/3  falling'), A['leap'])] + [(f'round 5: leap {i + 1}/2', col(im)) for i, im in enumerate(R5LEAP)]),
        ('ROUND 6 leap, silhouette, and the round 5 leap', [(f'leap {i + 1}/3', game('leap', i, DEEP)) for i in range(3)] + [(f'round 5: leap {i + 1}/2', game_im(im, DEEP)) for i, im in enumerate(R5LEAP)]),
        ('ROUND 6 leap, in the game: leaving the mud, the top, going back in', [('leap 1/3, leaving', game('leap', 0, 18)), ('leap 2/3, top', game('leap', 1, 60)), ('leap 3/3, entering', game('leap', 2, 19))])]
    write_sheet(rows, 'gator_r6_contact_sheet.png', 6, [('lurk', 0, 22)] + [('dive', i, 22 - 14 * i // 3) for i in range(4)] + [('swim', i, SWIM) for i in (0, 1, 2, 4)] + [('bite', i, 2) for i in range(3)])

def small_sheet():
    """The two accepted items only: the new submerge, and the glow of each strip."""
    r5 = split(Image.open(os.path.join(T, 'art/gator_r5/strips/1x/submerge.png')).convert('RGBA'), 32); AT = (19, 14)
    over = lambda k, i: on(placed([(GLOW[k][i], 8, 6)], 64, 40), (0x00, 0x00, 0x00, 255))
    rows = [('BEFORE: round 5 submerge, color, silhouette', [(f'submerge {i + 1}/2', col(im)) for i, im in enumerate(r5)] + [(f'submerge {i + 1}/2', game_im(im, DEEP)) for i, im in enumerate(r5)]),
            ('NOW: submerge, color, silhouette', [(lab('submerge', i), col(A['submerge'][i])) for i in range(2)] + [(f'submerge {i + 1}/2', game('submerge', i, DEEP, 0, False)) for i in range(2)]),
            ('NOW: in the game, with the glow: start and end of frame 1, start and end of frame 2', [(f'submerge {i + 1}/2, {t:.2f} s', game('submerge', i, s)) for i, s, t in ((0, 22, 0), (0, 17, .25), (1, 17, .25), (1, 12, .5))]),
            ('submerge_glow, dive_glow 1 and 4 (overlay strips on black)', [(f'{k}_glow {i + 1}', over(k, i)) for k, i in (('submerge', 0), ('submerge', 1), ('dive', 0), ('dive', 3))]),
            ('dive, in the game', [(lab('dive', i), game('dive', i, 22 - 14 * i // 3)) for i in range(4)]),
            ('swim 1, 2, 4, 6, in the game', [(lab('swim', i), game('swim', i, SWIM)) for i in (0, 1, 3, 5)]),
            ('bite, in the game', [(lab('bite', i), game('bite', i, 2, i)) for i in range(4)]),
            ('leap leaving the mud and going back in', [(n, game('leap', i, s)) for n, i, s in (('leap 1/3, start', 0, 12), ('leap 1/3', 0, 18), ('leap 3/3', 2, 19), ('leap 3/3, end', 2, 12))])]
    write_sheet(rows, 'gator_r6_submerge_glow_sheet.png', 4, [('submerge', 0, 19), ('submerge', 1, 14), ('dive', 3, SWIM), ('swim', 0, SWIM), ('swim', 2, SWIM), ('bite', 1, 2), ('leap', 0, 12)])

if __name__ == '__main__':
    strips(); gifs(); sheet(); small_sheet()
