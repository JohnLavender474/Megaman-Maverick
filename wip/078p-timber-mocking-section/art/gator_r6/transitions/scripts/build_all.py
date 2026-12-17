"""Writes strips (1x, 2x), eye_boxes.json, the joined GIFs and the contact sheet of the transitions.
The GIFs step at 0.02 s with the speeds of Gator.kt (1 tile = 16 art px); equal frames are merged."""
import json
from trans import *
import mud
T_, E_ = frames(); A = dict(b.all_frames()); A.update(T_)
TM = {k: v[0] for k, v in STRIPS.items()}
TM.update({'sleep': [.8, .6], 'startle': [.1, .3, .2], 'crawl': [.1] * 6, 'open_jaws': [.1, .3], 'snap': [.075] * 2, 'recover': [.25] * 2, 'curl': [.125] * 4,
           'spin': [.05] * 4, 'dizzy': [.15] * 2, 'lurk': [.2] * 2, 'climb_out': [1.], 'frozen': [1.]})
DT = .02; BG, FLOOR, EDGE = (0x00, 0x40, 0x58, 255), (0x50, 0x30, 0x00, 255), (0xAC, 0x7C, 0x00, 255)
for d in ('strips/1x', 'strips/2x', 'gifs'): os.makedirs(os.path.join(TOUT, d), exist_ok=True)

def strips():
    json.dump(E_, open(os.path.join(HERE_T, 'eye_boxes.json'), 'w'))
    for key, fr in T_.items():
        s = Image.new('RGBA', (48, 32 * len(fr)))
        for i, im in enumerate(fr): s.paste(im, (0, i * 32))
        s.save(f'{TOUT}/strips/1x/{key}.png'); up(s, 2).save(f'{TOUT}/strips/2x/{key}.png')

def pick(key, t, loop):
    tm = TM[key]; t = t % sum(tm) if loop else min(t, sum(tm) - 1e-6); a = 0
    for i, d in enumerate(tm):
        a += d
        if t < a - 1e-6: return i
    return len(tm) - 1
LOOPS = ('sleep', 'crawl', 'spin', 'dizzy', 'lurk')

class Act:
    """face: 1 = left (as drawn), -1 = right. x = the frame's left edge, y = its height over the base line, in art px."""
    def __init__(s, W, x, face=1, H=48, mud_top=None, bank=None, y=0.):
        s.W, s.H, s.x, s.y, s.face, s.fr, s.mud, s.bank, s.v = W, H, x, y, face, [], mud_top, bank, 0.
    def run(s, key, dur=None, v=0., to=None, vy=None, g=22.5, over=None, start=0., sink=None, floor=0., face2=None):
        """v, to: start and end speed in tiles/s toward the left; vy: a hop; sink: (target y, tiles/s); face2 = (time, way)."""
        dur = sum(TM[key]) if dur is None else dur; n = int(round(dur / DT))
        for j in range(n):
            t = j * DT; vv = v if to is None else v + (to - v) * (j + .5) / n
            if face2 and t >= face2[0] - 1e-6: s.face = face2[1]
            s.draw(key, pick(key, t + start, key in LOOPS), over, t)
            s.x -= vv * 16 * DT
            if vy is not None:
                s.y = max(floor, s.y + vy * 16 * DT); vy -= g * DT
            if sink: s.y += max(-sink[1] * 16 * DT, min(sink[1] * 16 * DT, sink[0] - s.y))
        return s
    def draw(s, key, i, over, t):
        im = A[key][i]; im = im.transpose(Image.FLIP_LEFT_RIGHT) if s.face < 0 else im
        base = s.H - 8 if s.mud is None else s.mud; X, Y = int(round(s.x)), int(round(base - 32 - s.y)); items = [(im, X, Y)]
        if over:
            o = A['overhead_' + over]; o = o[int(t / (.3 if over == 'zzz' else .15)) % len(o)]
            items.append((o, X + 16 - 8 * s.face, Y - 8))
        big = mud.placed(items, s.W, s.H)
        if s.mud is None:
            c = Image.new('RGBA', (s.W, s.H), BG); d = ImageDraw.Draw(c); d.rectangle([0, s.H - 8, s.W, s.H], fill=FLOOR); d.line([0, s.H - 8, s.W, s.H - 8], fill=EDGE)
            c.alpha_composite(big)
        else:
            c = mud.scene(big, s.mud, int(len(s.fr) * DT / .2))
            if s.bank:
                d = ImageDraw.Draw(c); x0, x1, h = s.bank; d.rectangle([x0, s.mud - h, x1, s.H], fill=FLOOR); d.line([x0, s.mud - h, x1, s.mud - h], fill=EDGE)
                if s.y >= h - 1: c.alpha_composite(mud.placed(items, s.W, s.H))
        s.fr.append(c)
    def save(s, name, S=4, slow=1):
        out, tm = [], []
        for im in s.fr:
            if out and im.tobytes() == out[-1].tobytes(): tm[-1] += 20 * slow
            else: out.append(im); tm.append(20 * slow)
        cols = sorted({c[:3] for im in out for _, c in im.getcolors(65536)}); pal = [v for c in cols for v in c]; idx = {c: i for i, c in enumerate(cols)}; P = []
        for im in out:
            p = Image.new('P', im.size); p.putpalette(pal + [0] * (768 - len(pal))); p.putdata([idx[c[:3]] for c in im.getdata()]); P.append(p.resize((im.width * S, im.height * S), Image.NEAREST))
        P[0].save(f'{TOUT}/gifs/{name}.gif', save_all=True, append_images=P[1:], loop=0, duration=tm, disposal=1, optimize=False)

def stop_dizzy(a, new=True, dizzy=1., back=None):
    """The brake at the screen edge, DIZZY, and the crawl after it. back = the new facing, set as dizzy_out 2 starts."""
    if new:
        a.run('spin_stop', v=8 * a.face, to=0); a.run('dizzy_in'); a.run('dizzy', dizzy - .42, over='stars')
        a.run('dizzy_out', face2=(.06, back or a.face))
    else:
        a.run('spin', .34, v=8 * a.face, to=0); a.run('dizzy', dizzy, over='stars'); a.face = back or a.face
def about(a, new=True):
    """CRAWL turns: the facing flips, turn plays over the first 0.12 s of the new way."""
    a.face = -a.face
    if new: a.run('turn', v=2.5 * a.face)

def full(new):
    a = Act(336, 200, 1, H=64)
    a.run('sleep', 1.4, over='zzz'); a.run('startle', vy=6, over='alert')
    a.run('crawl', .9, v=2.5); a.run('open_jaws'); a.run('snap', .16, v=8.33); a.run('recover'); a.run('crawl', .7, v=2.5)
    a.run('curl'); a.run('spin', .6, v=8)
    a.face = -1                                  # the player jumped over it: the code flips the sprite, the wheel still slides left
    if new: a.run('spin_turn', v=8, to=-4); a.run('spin', .16, v=-4, to=-8)
    else: a.run('spin', .66, v=8, to=-8)
    a.run('spin', .8, v=-8); stop_dizzy(a, new, back=1); a.run('crawl', 1.2, v=2.5)
    a.save('act_land_full' if new else 'act_land_full_before', 3)

def gifs():
    W = 128
    full(True); full(False)
    for new in (True, False):
        n = '' if new else '_before'
        a = Act(192, 130); a.run('spin', .5, v=8); stop_dizzy(a, new, back=-1); a.run('crawl', .7, v=-2.5); a.save('join_stop_dizzy_crawl' + n)
    a = Act(W, 70); a.run('spin', .3, v=8); a.run('dizzy_in'); a.run('dizzy', .58, over='stars'); a.run('dizzy_out'); a.run('crawl', .6, v=2.5); a.save('join_spin_dizzy_crawl')
    a = Act(W, 40); a.run('dizzy', .12, over='stars'); a.run('dizzy_in'); a.run('dizzy', .18, over='stars'); a.run('dizzy_out'); a.run('crawl', .6, v=2.5)
    a.fr = a.fr[6:]; a.save('join_dizzy_hard_mode')
    a = Act(208, 150); a.run('spin', .5, v=8); a.face = -1; a.run('spin_turn', v=8, to=-4); a.run('spin', .16, v=-4, to=-8); a.run('spin', .5, v=-8); a.save('join_spin_turn')
    a = Act(160, 100); a.run('spin', .62, v=8); a.face = -1; a.run('spin_bump', v=-8, vy=4); a.run('spin', .6, v=-8, vy=1.75); a.save('join_spin_bump')
    a = Act(W, 60); a.run('crawl', .8, v=2.5); about(a); a.run('crawl', .8, v=-2.5); about(a); a.save('join_crawl_turn')
    a = Act(W, 40)
    a.run('dizzy', .6, over='stars'); a.run('frozen_dizzy', 1.); a.run('dizzy', .6, over='stars'); a.save('join_frozen_dizzy')
    a = Act(W, 40, mud_top=24, H=56, y=-10)
    a.run('lurk', .6); a.run('frozen_lurk', 1.); a.run('lurk', .6); a.save('join_frozen_lurk')
    a = Act(160, 110, mud_top=34, H=64, y=-14); a.run('spin', .8, v=6); a.run('uncurl_mud', sink=(-10, 4)); a.run('lurk', .8, v=2); a.save('join_mud_spin_lurk')
    a = Act(W, 50, mud_top=30, H=60, y=-10); a.run('lurk', .6, v=2); a.face = -1; a.run('lurk_turn', v=-2); a.run('lurk', .6, v=-2); a.save('join_lurk_turn')
    a = Act(160, 68, mud_top=46, H=72, y=-10, bank=(0, 60, 10)); a.run('lurk', .6, v=.8); a.run('climb_start', v=1.5, vy=8)
    a.run('climb_out', .36, v=1.5, vy=8 - 22.5 * .12, floor=-99); a.y = 10; a.run('land', v=2.5); a.run('crawl', .6, v=2.5); a.save('join_climb_out_crawl')
    a = Act(192, 130, mud_top=46, H=72, y=10, bank=(124, 191, 10)); a.run('crawl', .9, v=2.5); a.run('crawl', .24, v=2.5, vy=0, floor=-99)
    a.run('mud_in', sink=(-10, 4)); a.run('lurk', .8, v=2, sink=(-10, 4)); a.save('join_crawl_mud_in_lurk')

def sheet():
    S = 4; cw, ch = 48 * S + 8, 32 * S + 20; font = ImageFont.load_default()
    ROWS = [('SPIN -> DIZZY (over the first 0.18 s of DIZZY)', ['spin:3', 'dizzy_in', 'dizzy:0']),
            ('DIZZY -> CRAWL (over the last 0.24 s of DIZZY; facing is set as frame 2 starts)', ['dizzy:1', 'dizzy_out', 'crawl:0']),
            ('SPIN turn-around (over the 0.67 s brake; it slides to the RIGHT until frame 3)', ['spin:3', 'spin_turn', 'spin:0']),
            ('SPIN brake to a stop at the screen edge (over the 0.33 s brake)', ['spin:3', 'spin_stop', 'dizzy_in:0']),
            ('SPIN wall bounce (over SPIN)', ['spin:3', 'spin_bump', 'spin:0']),
            ('Facing flip in CRAWL, also after STARTLE and RECOVER (over CRAWL)', ['crawl:3*', 'turn', 'crawl:0']),
            ('Facing flip in LURK (over LURK)', ['lurk:0*', 'lurk_turn', 'lurk:0']),
            ('SPIN -> LURK in the mud (over LURK)', ['spin:3', 'uncurl_mud', 'lurk:0']),
            ('LURK -> CLIMB_OUT (over CLIMB_OUT)', ['lurk:0', 'climb_start', 'climb_out:0']),
            ('CLIMB_OUT -> CRAWL, LEAP -> CRAWL (over CRAWL)', ['climb_out:0', 'land', 'crawl:0']),
            ('CRAWL -> LURK, walks into the mud (over LURK)', ['crawl:3', 'mud_in', 'lurk:0']),
            ('FROZEN, by state (replaces the one crawl pose): old, DIZZY, mud states, SLEEP', ['frozen:0', 'frozen_dizzy', 'frozen_lurk', 'frozen_sleep'])]
    sh = Image.new('RGBA', (6 * cw + 8, len(ROWS) * (ch + 22) + 8), (40, 44, 60, 255)); d = ImageDraw.Draw(sh); y = 6
    for title, ks in ROWS:
        d.text((8, y), title, fill=(255, 255, 0, 255), font=font); y += 16; x = 8
        for k in ks:
            old = ':' in k; m = k.endswith('*'); key, _, i = k.rstrip('*').partition(':')
            for j in ([int(i)] if old else range(len(A[key]))):
                im = A[key][j]; im = im.transpose(Image.FLIP_LEFT_RIGHT) if m else im
                c = Image.new('RGBA', (48, 32), (0x28, 0x28, 0x28, 255) if old else (80, 48, 0, 255)); c.alpha_composite(im); sh.paste(up(c, S), (x, y))
                d.text((x, y + 32 * S + 2), ('(r6) ' if key not in T_ else '') + f'{key} {j + 1}' if old else f'{key} {j + 1}/{len(A[key])}' + (f'  {TM[key][j]:.2f} s' if not key.startswith('frozen') else ''), fill=(170, 170, 170, 255) if old else (255, 255, 255, 255), font=font); x += cw
        y += ch + 6
    sh.save(TOUT + '/gator_r6_transitions_sheet.png')

if __name__ == '__main__': strips(); gifs(); sheet()
