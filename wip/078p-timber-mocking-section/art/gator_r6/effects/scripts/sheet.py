"""Writes the effect strips (1x, 2x), the GIFs and the contact sheet: python3 sheet.py && python3 check.py"""
import importlib.util
from fx import *
import build, mud
from mud import scene, placed
_sp = importlib.util.spec_from_file_location('r6sheet', os.path.join(os.path.dirname(os.path.abspath(mud.__file__)), 'sheet.py'))
r6 = importlib.util.module_from_spec(_sp); _sp.loader.exec_module(r6)
EOUT = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); r6.OUT = EOUT      # r6.gif writes to effects/gifs
A, TIME, pick, LURK, SWIM = r6.A, r6.TIME, r6.pick, r6.LURK, r6.SWIM
DT = .05; SPLASH = ref('Environs1/MudSplash.png', 160, 128)
for d in ('strips/1x', 'strips/2x', 'gifs'): os.makedirs(os.path.join(EOUT, d), exist_ok=True)
# Anchors, art px, facing left. Gator frame = 48 x 32, its left edge X, its top Y.
SNOUT = {'bite': (1, 19), 'leap': (1, 14)}        # the closed snout tip in the frame
def snap(cx, w): return int(math.floor((cx - w / 2) / 16 + .5)) * 16

class Shot:
    """One spawned effect; a (cx, y) that does not move, or a follower that gives its place each step."""
    def __init__(s, name, t0, at, follow=False): s.name, s.t0, s.at, s.follow = name, t0, at, follow
    def draw(s, o, t, wave, pos):
        fn, (w, h), n, times, loop, kind = FX[s.name]; e = t - s.t0
        if e < -1e-6: return
        if loop: e = (e + 1e-6) % sum(times)
        a = 0
        for i, d in enumerate(times):
            a += d
            if e < a - 1e-6: break
        else: return
        x, y = pos if s.follow else s.at
        im = Image.new('RGBA', o.size); im.paste(get(s.name, i, wave), (x, y)); o.alpha_composite(im)

def place(name, X, Y, top, key='bite'):
    """Top-left of an effect for a gator frame at (X, Y) and the mud top row."""
    w, h = FX[name][1]
    if name == 'bite_burst': return X + SNOUT[key][0] - 24, Y + SNOUT[key][1] - 16
    if name == 'bite_surge': return snap(X - 4, w), top + 5 - h
    if name == 'dive_splash': return snap(X + 24, w), top + 5 - h
    if name == 'dive_gust': return X + 24 - 40, top - h + 1
    if name == 'swim_bulge': return X - 4, top + 5 - h
    if name == 'swim_wake': return snap(X + 52, w), top + 5 - h
    if name == 'swim_streaks': return X + 47, Y + 10
def splash(o, cx, top, e, wave):
    """The live MudSplash."""
    if 0 <= e < .375:
        i = int(e / .075 + 1e-6); im = Image.new('RGBA', o.size); im.paste(SPLASH.crop((i * 32, wave * 32, i * 32 + 32, wave * 32 + 32)), (snap(cx, 32), top + 5 - 32)); o.alpha_composite(im)

def hunt(silhouette=True, depth=SWIM, fx=True):
    """The round 6 hunt with the effects: lurk, dive, swim, bite, rise, lurk."""
    man = ref('Megaman/Stand.png', 48, 48).transpose(Image.FLIP_LEFT_RIGHT); W, H, top = 224, 80, 34
    x = 164.; out = []; n = 0; shots = []; lastwake = None
    for st, dur in (('lurk', .8), ('dive', .4), ('swim', 1.2), ('bite', .6), ('rise', .4), ('lurk2', .6)):
        for j in range(int(round(dur / DT))):
            t = j * DT; now = n * DT; key = {'lurk2': 'lurk', 'rise': 'dive'}.get(st, st); i = pick(key, t)
            if st == 'rise': i = 3 - i
            q = {'lurk': 0, 'lurk2': 0, 'dive': t / dur, 'rise': 1 - t / dur}.get(st, 1); surf = LURK + (depth - LURK) * q
            lunge = st == 'bite' and t < .2 - 1e-6
            x -= DT * 16 * {'lurk': 2, 'swim': 3, 'bite': 8 if lunge else 0, 'lurk2': 0}.get(st, 0)
            X, Y = int(round(x)), int(round(top - surf)); wave = int(now / .2 + 1e-6) % 4
            def spawn(name, **k): shots.append(Shot(name, now, place(name, X, Y, top), **k))
            if st == 'dive' and j == 2: spawn('dive_splash'); spawn('dive_gust')
            if st == 'bite' and j == 4: (depth >= 0 and spawn('bite_surge')); spawn('bite_burst')
            if st in ('lurk', 'swim') or lunge:
                cell = place('swim_wake', X, Y, top)[0]
                if cell != lastwake:
                    if lastwake is not None: spawn('swim_wake')
                    lastwake = cell
            if st == 'rise' and j == 4: spawn('swim_wake')
            big = placed([(man, 4, top - 16), (A[key][i], X, Y)], W, H)
            o = scene(big, top, wave) if silhouette else r6.on(big)
            if not silhouette:
                for a in range(0, W, 16):
                    if a < W: o.alpha_composite(tile('surface_waves_outline', wave), (a, top))
            if fx:
                for s in sorted(shots, key=lambda s: s.name != 'swim_wake'): s.draw(o, now, wave, None)
                if st == 'swim' or lunge:
                    Shot('swim_streaks', 0, None, True).draw(o, now, wave, place('swim_streaks', X, Y, top))
                    Shot('swim_bulge', 0, None, True).draw(o, now, wave, place('swim_bulge', X, Y, top))
            out.append(o); n += 1
    return out

def breach():
    """The round 6 leap with the live MudSplash and the bite burst when the jaws close at the top."""
    W, H, top = 128, 104, 74; vy0 = math.sqrt(2 * 22.5 * 2.5); out = []; n = 0; x = 52.; b0 = 12.; burst = None; sp = []
    seq = [('lurk', pick('lurk', j * DT), LURK) for j in range(6)] + [('submerge', j // 5, LURK + (12 - LURK) * j / 10) for j in range(10)]; t = 0
    while True:
        h = (vy0 * t - 11.25 * t * t) * 16; v = vy0 - 22.5 * t
        if t and h <= 0: break
        seq.append(('leap', 0 if v > 2.5 else 1 if v > -2.5 else 2, b0 + h)); t += DT
    seq += [('dive', 3 - j, b0 + (LURK - b0) * j / 3) for j in range(3)] + [('lurk', pick('lurk', j * DT), LURK) for j in range(8)]
    prev = None
    for key, i, surf in seq:
        now = n * DT; wave = int(now / .2 + 1e-6) % 4; X, Y = int(round(x)), int(round(top - surf))
        if key == 'leap': x -= 1.2 * 16 * DT
        if (key, i) == ('leap', 1) and prev != ('leap', 1): burst = Shot('bite_burst', now, None, True)
        if (key == 'leap' and prev and prev[0] == 'submerge') or ((key, i) == ('leap', 2) and surf < 34 and len(sp) < 2): sp.append((now, X + 24))
        o = scene(placed([(A[key][i], X, Y)], W, H), top, wave)
        for a, cx in sp: splash(o, cx - 8, top, now - a, wave); splash(o, cx + 8, top, now - a, wave)
        if burst: burst.draw(o, now, wave, place('bite_burst', X, Y, top, 'leap'))
        out.append(o); n += 1; prev = (key, i)
    return out

def close(name, silhouette=True):
    """One effect with its gator state. He stands still in the bite and the dive and swims 3 tiles/s in the swim."""
    W, H, top = (176 if name == 'swim' else 112), 72, 34; x = 34 if name != 'swim' else 124.; out = []; N = {'bite': 20, 'dive': 20, 'swim': 48}[name]; wakes = []; last = None
    for n in range(N):
        t = n * DT; wave = int(t / .2 + 1e-6) % 4; X = int(round(x))
        if name == 'bite': key, i, surf = 'bite', pick('bite', t, False), SWIM
        elif name == 'dive': key, i, surf = ('dive', pick('dive', t), LURK + (SWIM - LURK) * t / .4) if t < .4 - 1e-6 else ('swim', pick('swim', t - .4), SWIM)
        else: key, i, surf = 'swim', pick('swim', t), SWIM; x -= 2.4
        Y = int(round(top - surf)); big = placed([(A[key][i], X, Y)], W, H)
        if silhouette: o = scene(big, top, wave)
        else:
            o = Image.new('RGBA', (W, H), mud.SKY); o.paste(M, (0, top + 2, W, H))
            for a in range(0, W, 16): o.alpha_composite(tile('surface_foreground', wave), (a, top))
            o.alpha_composite(big)
        def s(nm, t0): Shot(nm, t0, place(nm, X, Y, top)).draw(o, t, wave, None)
        if name == 'bite': s('bite_surge', .2); s('bite_burst', .2)
        elif name == 'dive': s('dive_splash', .1); s('dive_gust', .1)
        else:
            p = place('swim_wake', X, Y, top)
            if p != last: wakes.append(Shot('swim_wake', t, p)); last = p
            for q in wakes: q.draw(o, t, wave, None)
            s('swim_streaks', 0); s('swim_bulge', 0)
        out.append(o)
    return out

def strips():
    for n in FX:
        s = strip(n); s.save(os.path.join(EOUT, 'strips/1x', n + '.png')); up(s, 2).save(os.path.join(EOUT, 'strips/2x', n + '.png'))
def gifs():
    for n in ('bite', 'dive', 'swim'):
        for sil in (True, False): f = close(n, sil); r6.gif(f'{n}_fx_' + ('mud' if sil else 'color'), f, [DT] * len(f))
    for n, f in (('act_hunt_mud', hunt()), ('act_hunt_color', hunt(False)), ('act_hunt_mud_deep', hunt(True, -4)), ('act_leap_mud', breach())): r6.gif(n, f, [DT] * len(f), 3)

def sheet():
    S = 3; font = ImageFont.load_default(); rows = []
    for n, (fn, (w, h), c, times, loop, kind) in FX.items():
        cells = []
        for i in range(c):
            bg = Image.new('RGBA', (w, h), mud.SKY if kind != 'free' or n in ('dive_gust', 'swim_bulge') else M)
            if n in ('swim_bulge', ) or kind != 'free':
                for x in range(0, w, 16): bg.alpha_composite(tile('surface_foreground', i % 4).crop((0, 0, 16, 5)), (x, h - 5))
            bg.alpha_composite(get(n, i, i % 4)); cells.append((f'{i + 1}/{c}  {times[i]:g} s', bg))
        rows.append((f'{n}: {w} x {h} art px, {c} frames, {"loop" if loop else "once"}', cells))
    for n, ts in (('dive', (2, 4, 6, 8, 10, 12)), ('swim', (12, 16, 20, 24)), ('bite', (3, 4, 5, 6, 8, 10))):
        for sil in (True, False):
            f = close(n, sil); rows.append((f'{n} with its effects, ' + ('in the game' if sil else 'color (the gator drawn over the mud, for reference only)'), [(f't = {t * DT:.2f} s', f[t]) for t in ts]))
    f = breach(); k = [16, 18, 24, 25, 26, 28]; rows.append(('leap: live MudSplash + bite_burst when the jaws close (option)', [(f't = {t * DT:.2f} s', f[t]) for t in k]))
    f = hunt()
    for q in ((10, 18, 20), (24, 40, 51), (52, 53, 55)): rows.append(('act_hunt_mud', [(f't = {t * DT:.2f} s', f[t]) for t in q]))
    W = max(sum(im.width * S + 8 for _, im in c) for _, c in rows) + 8; H = sum(max(im.height for _, im in c) * S + 42 for _, c in rows) + 8
    sh = Image.new('RGBA', (W, H), (40, 44, 60, 255)); d = ImageDraw.Draw(sh); y = 6
    for title, cells in rows:
        d.text((8, y), title, fill=(255, 255, 0, 255), font=font); y += 16; x = 8
        for name, im in cells:
            sh.paste(up(im, S), (x, y)); d.text((x, y + im.height * S + 2), name, fill=(255, 255, 255, 255), font=font); x += im.width * S + 8
        y += max(im.height for _, im in cells) * S + 26
    sh.save(os.path.join(EOUT, 'gator_r6_effects_sheet.png'))

if __name__ == '__main__': strips(); gifs(); sheet()
