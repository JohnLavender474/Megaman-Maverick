"""4x animated preview. Motion is choreographed in this script (no simulated inputs); numbers from the game code:
- Mega Man climbs at MegamanValues.CLIMB_VEL = 5 tiles/s (80 NES px/s), "climb" = 2 frames x 0.125 s
  (MegamanAnimationDefs), "climb_still" = 1 frame; body 1 x 1.5 tiles (BodyComponent.kt), sprite 3 tiles (48 NES px),
  drawn bottom-centered on the body (approximation: exact sprite anchor not ported).
- The shot is Projectiles1/Bullet/default at 10 tiles/s (CanonHopper.BULLET_SPEED), body 0.5 x 0.35 tiles (Bullet.kt).
- The spark is art only: `bot/spark.png` replaces the rest frame of the tail segment for 0.225 s, at times set here.
- Round 4: both vines hang under a branch that this script draws (ctx.branch, a stand-in in the trunk's colors: the
  stage has no branch art yet; it is NOT vine art). `top_grip` is drawn over the branch tile above each `top`.
  The short vine ends in the plug (`bot`); the sparks are at its prongs. The second shot passes at the plug's height.
Approximations: he enters and leaves through the bottom edge of the view (no jump or grab is shown); the camera is
fixed; the vine states are the proposed ones from vine_notes.md, not existing game code.
"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image, ImageDraw
import vine as V, ctx

REPO = os.path.abspath(os.path.join(V.OUT, '..', '..', '..', '..'))
FPS = 50; DT = 1 / FPS; SC = 4
OFFSET = 0.15                      # breeze: seconds of idle delay per segment, top to bottom
GROW = 8                           # rustle reach: body bounds grown by half a tile up and down (hands, feet)
CW, CH = 128, 160                  # NES px (8 x 10 tiles)
BR_ROW = 2                         # tile row of the drawn branch; the vines start one row below
def bg():
    r = ctx.room().crop((32, 0, 32 + CW, CH))
    r.alpha_composite(ctx.branch(92, end_l=True, end_r=False), (4, BR_ROW * 16))   # from the big trunk to the left
    return r
FR = {n: {s: V.frames(n, s) for s in V.STATES} for n in V.ALL}
FR['bot']['spark'] = V.frames('bot', 'spark')
SPARKS = [1.0, 3.4, 7.5, 9.7]      # s; each inside the 1.5 s rest frame of the tail segment's idle loop
DUR = {s: V.durs(s) for s in V.STATES}
def frame_at(durs, t, loop):
    tot = sum(durs)
    if loop: t %= tot
    elif t >= tot: return None
    for i, d in enumerate(durs):
        if t < d: return i
        t -= d
    return len(durs) - 1
class Vine:
    def __init__(self, col, row, names):
        self.x = col * 16; self.y = row * 16; self.names = names
        self.mode = ['idle'] * len(names); self.t = [0.0] * len(names); self.rt = [0.0] * len(names)
    def rect(self, i): return (self.x, self.y + i * 16, self.x + 16, self.y + i * 16 + 16)
    def brush(self, i, direction):
        if self.mode[i] in ('idle', 'settle'): self.mode[i] = 'brushed_' + direction; self.t[i] = 0.0
    def update(self, dt, body, moving):
        for i in range(len(self.names)):
            x0, y0, x1, y1 = self.rect(i)
            held = body is not None and body[0] < x1 and body[2] > x0 and body[1] < y1 and body[3] > y0
            if held:
                if self.mode[i] != 'rustled': self.mode[i] = 'rustled'; self.rt[i] = 0.0
                elif moving: self.rt[i] += dt
            elif self.mode[i] == 'rustled': self.mode[i] = 'settle'; self.t[i] = 0.0
            elif self.mode[i] != 'idle':
                self.t[i] += dt
                if frame_at(DUR[self.mode[i]], self.t[i], False) is None: self.mode[i] = 'idle'
        self.moving = moving
    def draw(self, im, now):
        for i, n in enumerate(self.names):
            m = self.mode[i]
            if m == 'idle':
                f = frame_at(DUR['idle'], now - i * OFFSET + 100 * sum(DUR['idle']), True)
                if n == 'bot' and f == 0:
                    for ts in SPARKS:
                        sf = frame_at(V.SPARK_DUR, now - ts, False) if now >= ts else None
                        if sf is not None: m, f = 'spark', sf
            elif m == 'rustled': f = frame_at(DUR['rustled'], self.rt[i], True) if self.moving else 1
            else: f = frame_at(DUR[m], self.t[i], False)
            if i == 0: im.alpha_composite(FR['top_grip']['idle'][0], (self.x, self.y - 16))
            im.alpha_composite(FR[n][m][f], (self.x, self.y + i * 16))
def main(out='vine_preview_4x.gif'):
    back = bg()
    mm = os.path.join(REPO, 'assets/sprites/frames/Megaman')
    climb = Image.open(os.path.join(mm, 'Climb.png')).convert('RGBA'); climb = [climb.crop((i * 48, 0, i * 48 + 48, 48)) for i in range(2)]
    still = Image.open(os.path.join(mm, 'StillClimb.png')).convert('RGBA')
    bullet = Image.open(os.path.join(REPO, 'assets/sprites/frames/Projectiles1/Bullet/default.png')).convert('RGBA')
    va = Vine(3, BR_ROW + 1, ['top', 'm1', 'm3', 'm2', 'm5', 'm4', 'm2', 'm1'])     # runs out of the view at the bottom
    vb = Vine(1, BR_ROW + 1, ['top', 'm4', 'm1', 'm5', 'm2', 'bot'])                # ends in the plug
    vines = [vb, va]
    # choreography
    shots = [dict(t0=3.2, x0=-8.0, y=5 * 16 + 8, vx=160.0), dict(t0=4.7, x0=CW + 8.0, y=8 * 16 + 9, vx=-160.0)]
    T_IN, Y_START, Y_STOP, HOLD = 6.0, CH + 30.0, 100.0, 0.7
    t_up = (Y_START - Y_STOP) / 80.0
    END = T_IN + t_up + HOLD + t_up + 2.6
    caps = [(0, 'idle wind (breeze: %.2f s per segment) + spark at the plug' % OFFSET), (3.2, 'brushed: shot from the left'), (4.7, 'brushed: shot from the right kicks the plug'),
            (T_IN, 'rustled: climbing'), (T_IN + t_up, 'rustled: holding still'), (T_IN + t_up + HOLD, 'rustled: climbing down'),
            (T_IN + 2 * t_up + HOLD - 0.3, 'settle, then idle')]
    frames = []
    n = int(END * FPS)
    for k in range(n):
        t = k * DT
        body = None; moving = False; spr = None
        if t >= T_IN:
            u = t - T_IN
            if u < t_up: by = Y_START - 80 * u; moving = True
            elif u < t_up + HOLD: by = Y_STOP
            else: by = Y_STOP + 80 * (u - t_up - HOLD); moving = True
            if by < CH + 40:
                cx = va.x + 8
                body = (cx - 8, by - 24 - GROW, cx + 8, by + GROW)
                spr = (climb[int(u / 0.125) % 2] if moving else still, (int(round(cx - 24)), int(round(by - 48))))
        im = back.copy()
        live = []
        for s in shots:
            if t >= s['t0']:
                bx = s['x0'] + s['vx'] * (t - s['t0'])
                if -20 < bx < CW + 20:
                    live.append((bx, s['y']))
                    for v in vines:
                        for i in range(len(v.names)):
                            x0, y0, x1, y1 = v.rect(i)
                            if bx - 4 < x1 and bx + 4 > x0 and s['y'] - 3 < y1 and s['y'] + 3 > y0 and not s.get(('hit', id(v), i)):
                                s[('hit', id(v), i)] = True; v.brush(i, 'r' if s['vx'] > 0 else 'l')
        for v in vines:
            v.update(DT if k else 0, body if v is va else None, moving); v.draw(im, t)
        if spr: im.alpha_composite(spr[0], spr[1])
        for bx, by_ in live: im.alpha_composite(bullet, (int(round(bx)) - 16, int(round(by_)) - 16))
        big = Image.new('RGBA', (CW * SC, CH * SC + 20), (0, 0, 0, 255))
        big.paste(im.resize((CW * SC, CH * SC), Image.NEAREST), (0, 0))
        cap = [c for tc, c in caps if t >= tc][-1]
        ImageDraw.Draw(big).text((6, CH * SC + 4), cap, fill=(248, 248, 248))
        frames.append(big.convert('RGB'))
    # one shared palette
    cols = []
    seen = set()
    for f in frames[::5] + frames:
        for _, c in f.getcolors(100000):
            if c not in seen: seen.add(c); cols.append(c)
    assert len(cols) <= 256, len(cols)
    pal = Image.new('P', (1, 1)); flat = [v for c in cols for v in c]; pal.putpalette(flat + [0] * (768 - len(flat)))
    pf = [f.quantize(palette=pal, dither=Image.Dither.NONE) for f in frames]
    pf[0].save(os.path.join(V.OUT, out), save_all=True, append_images=pf[1:], duration=int(1000 / FPS), loop=0, optimize=False, disposal=1)
    print(out, len(pf), 'frames', len(cols), 'colors', os.path.getsize(os.path.join(V.OUT, out)) // 1024, 'KB')
    return frames
if __name__ == '__main__':
    fr = main()
    if len(sys.argv) > 1:   # stills for critique: times in s
        ts = [float(a) for a in sys.argv[2:]]
        w, h = fr[0].size
        box = (0, 16 * SC, 104 * SC, 152 * SC)   # both vines
        cw, ch = box[2] - box[0], box[3] - box[1]
        st = Image.new('RGB', (cw * len(ts), ch))
        for i, t in enumerate(ts): st.paste(fr[int(t * FPS)].crop(box), (i * cw, 0))
        st.save(os.path.join(V.OUT, 'passes', sys.argv[1] + '_stills.png'))
