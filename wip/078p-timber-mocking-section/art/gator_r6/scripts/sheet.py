"""Writes the deliverables of round 6: all strips (1x, 2x; the round 5 strips are rebuilt unchanged), scripts/eye_boxes.json, the GIFs
(4x) of the mud states and the contact sheet."""
import json, os, math
from lib import *
import build, mud
from mud import scene, placed
A = build.all_frames()
NEW = ('dive', 'swim', 'bite', 'leap')
TIME = {'lurk': [.2] * 2, 'submerge': [.25] * 2, 'dive': [.1] * 4, 'swim': [.1] * 6, 'bite': [.05, .15, .15, .25], 'leap': [.3, .2, .3]}
BROWN = (0x50, 0x30, 0x00, 255); LURK = 22; SWIM = 8     # the mud top as a frame row: body top 0.375 tiles above / 0.5 tiles under it
DEEP = -24
R5LEAP = split(Image.open(os.path.join(T, 'art/gator_r5/strips/1x/leap.png')).convert('RGBA'), 32)
for d_ in ('strips/1x', 'strips/2x', 'gifs', 'study'): os.makedirs(os.path.join(OUT, d_), exist_ok=True)

def strips():
    json.dump({'angry_states': list(build.ANGRY), 'eyes': build.EYE_LOG}, open(os.path.join(HERE, 'eye_boxes.json'), 'w'), indent=0)
    for key, fr in A.items():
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
def game(im, surf, wave=0, glow=False, key=None, i=0):
    """One frame in the mud, 64 x 40. surf = the mud top as a frame row."""
    g = [(x + 8, y + 4) for x, y in lens(key, i)] if glow else ()
    return scene(placed([(im, 8, 4)], 64, 40), surf + 4, wave, g)
def lens(key, i):
    """The red and white pixels of the angry lens."""
    f = A[key][i]; res = []
    for x0, y0, x1, y1, kind in build.EYE_LOG[key][i]:
        res += [(x, y) for y in range(y0, min(32, y1)) for x in range(x0, x1) if kind == 'red' and f.getpixel((x, y))[:3] in (COL['R'][:3], COL['W'][:3]) and f.getpixel((x, y))[3]]
    return res

def pick(key, t, loop=True):
    tm = TIME[key]; t = t % sum(tm) if loop else min(t, sum(tm) - 1e-6); a = 0
    for i, d in enumerate(tm):
        a += d
        if t < a - 1e-6: return i
    return len(tm) - 1

DT = .05
def hunt(glow=False):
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
            g = [(a + X, b + Y) for a, b in lens(key, i)] if glow else ()
            out.append(scene(placed([(man.transpose(Image.FLIP_LEFT_RIGHT), 4, 4), (A[key][i], X, Y)], W, H), top, int(n * DT / .2), g)); n += 1
    return out

def breach(frames=None, pickf=None):
    """submerge 0.5 -> leap 2.5 tiles -> back into the mud -> lurk. Gravity 22.5 tiles/s2."""
    frames = frames or A['leap']; W, H, top = 112, 88, 66; vy0 = math.sqrt(2 * 22.5 * 2.5); out = []; n = 0; x = 44.; b0 = 12.
    def add(im, surf):
        nonlocal n
        out.append(scene(placed([(im, int(round(x)), int(round(top - surf)))], W, H), top, int(n * DT / .2))); n += 1
    for j in range(6): add(A['lurk'][pick('lurk', j * DT)], LURK)
    for j in range(10): add(A['submerge'][j // 5], LURK + (12 - LURK) * j / 10)
    t = 0
    while True:
        h = (vy0 * t - 11.25 * t * t) * 16; v = vy0 - 22.5 * t
        if t and h <= 0: break
        add(frames[pickf(v) if pickf else (0 if v > 2.5 else 1 if v > -2.5 else 2)], b0 + h); x -= 1.2 * 16 * DT; t += DT
    for j in range(3): add(A['dive'][3 - j], b0 + (LURK - b0) * j / 3)
    for j in range(8): add(A['lurk'][pick('lurk', j * DT)], LURK)
    return out

def gifs():
    for key in NEW:
        gif(key + '_color', [on(im) for im in A[key]], TIME[key])
        n = int(round(sum(TIME[key]) / DT)); reps = {'swim': 4, 'bite': 4, 'leap': 1, 'dive': 1}[key]; fr = []
        for j in range(n * reps):
            i = pick(key, j * DT); surf = {'swim': SWIM, 'bite': 4, 'leap': DEEP}.get(key, LURK + (SWIM - LURK) * (j % n) / n)
            fr.append(game(A[key][i], int(round(surf)), int(j * DT / .2)))
        gif(key + '_mud', fr, [DT] * len(fr))
    fr = [game(A['swim'][pick('swim', j * DT)], SWIM, int(j * DT / .2), True, 'swim', pick('swim', j * DT)) for j in range(48)]
    gif('swim_mud_eye_glow', fr, [DT] * 48)
    for name, fr in (('act_hunt_mud', hunt()), ('act_hunt_mud_eye_glow', hunt(True)), ('act_leap_mud', breach()),
                     ('act_leap_mud_r5_pose', breach(R5LEAP, lambda v: 0 if v > 0 else 1))): gif(name, fr, [DT] * len(fr), 3)

def sheet():
    S = 4; font = ImageFont.load_default(); cw, ch = 64 * S + 8, 40 * S + 22; rows = []
    def row(title, cells): rows.append((title, cells))
    lab = lambda k, i: f'{k} {i + 1}/{len(A[k])}  {TIME[k][i]:.2f} s'
    col = lambda im: on(placed([(im, 8, 6)], 64, 40))
    row('ROUND 5 lurk and submerge, color (unchanged)', [(lab(k, i), col(A[k][i])) for k in ('lurk', 'submerge') for i in range(2)])
    row('ROUND 5 lurk and submerge, in the game', [(lab(k, i), game(A[k][i], {'lurk': 22, 'submerge': (20, 15)[i]}[k])) for k in ('lurk', 'submerge') for i in range(2)])
    row('ROUND 6 dive, color', [(lab('dive', i), col(im)) for i, im in enumerate(A['dive'])])
    row('ROUND 6 dive, in the game (the code lowers the body 0.875 tiles over the 0.4 s)', [(lab('dive', i), game(im, 22 - 14 * i // 3)) for i, im in enumerate(A['dive'])])
    row('ROUND 6 swim, color (loop)', [(lab('swim', i), col(im)) for i, im in enumerate(A['swim'])])
    row('ROUND 6 swim, in the game (body top 0.5 tiles under the surface, the shallowest swim)', [(lab('swim', i), game(im, SWIM, i // 2)) for i, im in enumerate(A['swim'])])
    row('ROUND 6 bite, color (1-2 = the 0.2 s lunge, 3-4 = the 0.4 s recover)', [(lab('bite', i), col(im)) for i, im in enumerate(A['bite'])])
    row('ROUND 6 bite, in the game', [(lab('bite', i), game(im, 2, i)) for i, im in enumerate(A['bite'])])
    row('ROUND 6 leap, color, and the round 5 leap', [(n, col(im)) for n, im in zip(('leap 1/3  rising', 'leap 2/3  top', 'leap 3/3  falling'), A['leap'])] + [(f'round 5: leap {i + 1}/2', col(im)) for i, im in enumerate(R5LEAP)])
    row('ROUND 6 leap, silhouette, and the round 5 leap', [(f'leap {i + 1}/3', game(im, DEEP)) for i, im in enumerate(A['leap'])] + [(f'round 5: leap {i + 1}/2', game(im, DEEP)) for i, im in enumerate(R5LEAP)])
    row('ROUND 6 leap, in the game: leaving the mud, the top, going back in', [('leap 1/3, leaving', game(A['leap'][0], 18)), ('leap 2/3, top', game(A['leap'][1], 60)), ('leap 3/3, entering', game(A['leap'][2], 19))])
    row('MOCKUP, open idea: the lens shows through the mud', [('swim 1, as now', game(A['swim'][0], SWIM))] + [(n, game(A[k][i], s, 0, True, k, i)) for n, k, i, s in (('swim 1, glow', 'swim', 0, SWIM), ('swim 4, glow', 'swim', 3, SWIM), ('dive 4, glow', 'dive', 3, SWIM), ('bite 2, glow', 'bite', 1, 2))])
    W = 6 * cw + 8; H = len(rows) * (ch + 20) + 2 * 40 + 60
    sh = Image.new('RGBA', (W, H), (40, 44, 60, 255)); d = ImageDraw.Draw(sh); y = 6
    for title, cells in rows:
        d.text((8, y), title, fill=(255, 255, 0, 255), font=font); y += 18
        for k, (name, im) in enumerate(cells):
            sh.paste(up(im, S), (8 + k * cw, y)); d.text((8 + k * cw, y + 40 * S + 2), name, fill=(255, 255, 255, 255), font=font)
        y += ch + 2
    d.text((8, y), 'Game scale (2x): lurk, dive 1-4, swim 1, 2, 3, 5, bite 1-3', fill=(255, 255, 0, 255), font=font); y += 18; x = 8
    for k, i, s in [('lurk', 0, 22)] + [('dive', i, 22 - 14 * i // 3) for i in range(4)] + [('swim', i, SWIM) for i in (0, 1, 2, 4)] + [('bite', i, 2) for i in range(3)]:
        sh.paste(up(game(A[k][i], s), 2), (x, y)); x += 132
    sh.crop((0, 0, max(W, x), y + 88)).save(os.path.join(OUT, 'gator_r6_contact_sheet.png'))

if __name__ == '__main__':
    strips(); gifs(); sheet()
