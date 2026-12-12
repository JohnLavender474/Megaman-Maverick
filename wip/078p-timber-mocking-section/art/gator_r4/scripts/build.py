"""Gator round 4: builds every frame of the spec's art list (specs/gator.md, section 8) from the parts.
48x32 frames. Ground line = row 31 (near feet, belly when lying); far feet stand on row 29 (3/4 view: behind the body).
One registration (body origin fixed, the gator faces left). Nothing is rotated: tilted bodies and the hinged jaws
are column-sheared by whole pixels (pixels stay square), the saw wheel is rasterized per turn step with fixed
top-left light. Draw order = depth: far legs, tail, torso, head, near legs."""
import math, sys
from lib import *
from parts import *

HX, HY = 1, 14      # head origin (crawl)
BX, BY = 21, 10      # torso origin
TX, TY = 35, 16     # tail origin
NFX, NHX = 15, 29   # near front / near hind limb sprite x
FDX, FDY = -6, 2    # far limbs: 6 px toward the head, feet 2 px higher (behind the body)

def recolor(im):
    out = im.copy(); px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            p = px[x, y]
            if p[3] and NAME[p[:3]] in FAR: px[x, y] = COL[FAR[NAME[p[:3]]]]
    return out

def leg(f, part, x, lift=0, far=False, base=FH, hflip=False):
    """Stamps a limb pose with its feet on row base-1-lift. Far limbs: darker, shifted (FDX, -FDY)."""
    g = grid(part); tmp = frame()
    if far: x += FDX; base -= FDY
    stamp(tmp, part, x, base - len(g) - lift, hflip=hflip)
    f.alpha_composite(recolor(tmp) if far else tmp)

def tail(f, dx=0, dy=0, wave=(0, 0, 0)):
    g = grid(TAIL)
    for (c0, c1), w in reversed(list(zip(((0, 4), (4, 9), (9, 13)), wave))):
        stamp(f, '\n'.join(r[c0:c1] for r in g), TX + dx + c0, TY + dy + w)

def eye(f, e, x, y):
    if e is EYE_POP: stamp(f, e, x + 12, y + 2)
    elif e: stamp(f, e, x + 13, y + 4)

def head(f, dx=0, dy=0, e=EYE_OPEN, ajar=0):
    x, y = HX + dx, HY + dy
    if ajar:
        g = grid(HEAD)
        stamp(f, '\n'.join(g[10:]), x, y + 10 + ajar)
        for j in range(ajar): stamp(f, "KRRRRRRRRRRRMMMK", x, y + 10 + j)
        stamp(f, "KWKWKWKWKWKWKWKK", x, y + 10 + ajar - 1) if ajar > 1 else None
        stamp(f, '\n'.join(g[:10]), x, y)
    else: stamp(f, HEAD, x, y)
    eye(f, e, x, y)

def torso(f, dx=0, dy=0, breathe=0, cap=0):
    g = grid(TORSO)
    if breathe:  # shells rise 1 px: the plates move up, one flank row is doubled, the stack gets 1 px shorter
        g = g[:3] + g[4:13] + [g[12]] + g[13:]
    stamp(f, '\n'.join(g), BX + dx, BY + dy)
    if cap:      # the rain cap flips open
        stamp(f, "______\n______\n______", BX + dx + 6, BY + dy)
        stamp(f, ".KK..\nKSNK.\n.KSNK\n..KK.", BX + dx + 10, BY + dy - 2); stamp(f, "KKKK\nKTTK", BX + dx + 7, BY + dy + 1)

def fx(f, part, x, y): stamp(f, part, x, y)

def shear(im, slope, pivot, repair=True):
    """Column shear by whole pixels: column x moves down by round((x - pivot) * slope). Pixels stay square."""
    out = frame(im.width, im.height)
    for x in range(im.width):
        d = int(round((x - pivot) * slope))
        col = im.crop((x, 0, x + 1, im.height)); out.paste(col, (x, d), col)
    if repair:  # where a shear step opened the black outline, close it
        px = out.load(); add = []
        for y in range(out.height):
            for x in range(out.width):
                if px[x, y][3] and px[x, y] != COL['K']:
                    for ddx, ddy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        q = (x + ddx, y + ddy)
                        if 0 <= q[0] < out.width and 0 <= q[1] < out.height and not px[q][3]: add.append(q)
        for q in add: px[q] = COL['K']
    return out

def open_head(f, dx=0, dy=0, up=0.2, down=0.2, e=EYE_ANGRY):
    """Jaws apart: the skull tips up and the bucket jaw drops around the hinge (x = head column 17). The mouth is
    filled: red lining, dark palate and throat, and the FAR rows of teeth in grey (the 3/4 view into the mouth)."""
    x0, y0 = HX + dx, HY + dy; pv = x0 + 17
    g = grid(HEAD)
    sk = frame(); stamp(sk, '\n'.join(g[:10]), x0, y0); eye(sk, e, x0, y0); sk = shear(sk, up, pv)
    jw = frame(); stamp(jw, JAW_O, x0, y0 + 10); jw = shear(jw, -down, pv)
    ps, pj, pf = sk.load(), jw.load(), f.load()
    for x in range(max(0, x0), x0 + 16):
        top = max((y for y in range(FH) if ps[x, y][3]), default=None); bot = min((y for y in range(FH) if pj[x, y][3]), default=None)
        if top is None or bot is None: continue
        n = bot - top - 1
        for i, y in enumerate(range(top + 1, bot)):
            c_ = x - x0; deep = c_ >= 11
            if c_ < 2: continue                                      # the mouth's open front
            c = 'M' if (deep or i == 0) else 'R'
            if n >= 4 and not deep:
                if i == 0: c = 'N' if (x - x0) % 2 else 'M'          # far upper teeth
                if i == n - 1: c = 'N' if (x - x0) % 2 else 'M'      # far lower teeth
            pf[x, y] = COL[c]
    f.alpha_composite(jw); f.alpha_composite(sk)

# ---- land poses -------------------------------------------------------------------------------------------------
FSEQ = [(F_REACH, 0), (F_MID, 0), (F_PUSH, 0), (F_PUSH, 1), (F_LIFT, 2), (F_REACH, 1)]
HSEQ = [(H_REACH, 0), (H_MID, 0), (H_PUSH, 0), (H_PUSH, 1), (H_LIFT, 2), (H_REACH, 1)]
def wv(k, lag, amp=1.0):
    return int(round(amp * math.sin(2 * math.pi * (k / 6 - lag))))

def crawl(k, e=EYE_OPEN):
    """6-frame reptile walk. Diagonal pair A = near front + far hind (phase k), pair B = far front + near hind (phase
    k + 3): three frames planted (reach, mid, push), three in the air (lift off, swing with the elbow high, reach).
    A wave runs from the head to the tail tip: head, shoulders, hips, tail base, tail middle, tail tip each a beat later."""
    f = frame()
    a, b = k % 6, (k + 3) % 6
    leg(f, FSEQ[b][0], NFX, FSEQ[b][1], far=True)
    leg(f, HSEQ[a][0], NHX, HSEQ[a][1], far=True)
    tail(f, wave=(wv(k, .5), wv(k, .67, 1.5), wv(k, .83, 2)))
    torso(f, dy=wv(k, .25, 0.7)); head(f, dy=wv(k, 0), e=e)
    leg(f, HSEQ[b][0], NHX, HSEQ[b][1])
    leg(f, FSEQ[a][0], NFX, FSEQ[a][1])
    return f

def stand(f, dx=0, dy=0, hdx=0, hdy=0, e=EYE_OPEN, ajar=0, legs=(F_MID, H_MID, F_REACH, H_PUSH), tw=(0, 0, 1), hd=True, ldx=0):
    """Planted on all four: near (front, hind), far (front, hind)."""
    leg(f, legs[2], NFX + ldx, far=True); leg(f, legs[3], NHX + ldx, far=True)
    tail(f, dx, dy, tw); torso(f, dx, dy)
    if hd: head(f, dx + hdx, dy + hdy, e, ajar)
    leg(f, legs[1], NHX + ldx); leg(f, legs[0], NFX + ldx)

def sleep(k):
    """Flat on the belly, limbs splayed flat, shutter down. Frame 2: shells rise 1 px (breath in), the jaw sags open,
    the nostril bubble grows and the stack's rain cap pops a snore puff."""
    f = frame()
    leg(f, F_FLAT, NFX + 1, far=True); leg(f, H_FLAT, NHX + 2, far=True)
    tail(f, dy=5, wave=(0, 0, 0)); torso(f, dy=5, breathe=k, cap=k)
    if k: head(f, dy=3, e=EYE_SHUT, ajar=1); fx(f, BUB_L, 0, 15); fx(f, PUFF_S, 30, 9)
    else: head(f, dy=4, e=EYE_SHUT); fx(f, BUB_S, 0, 19)
    leg(f, H_FLAT, NHX + 3); leg(f, F_FLAT, NFX + 1)
    return f

def startle(k):
    f = frame()
    if k == 0:    # jolt: all four legs straight, eye pops, jaw drops, the stack blows its cap
        leg(f, STRAIGHT, NFX + 1, far=True); leg(f, STRAIGHT, NHX + 1, far=True)
        tail(f, dy=-3, wave=(0, -1, -3)); torso(f, dy=-3, cap=1); head(f, dy=-4, e=EYE_POP, ajar=2)
        leg(f, STRAIGHT, NHX + 1); leg(f, STRAIGHT, NFX)
        fx(f, PUFF_L, 30, 0)
    elif k == 1:  # head-shake
        stand(f, hdx=-1, hdy=-1, e=EYE_SQUINT, tw=(0, 1, 2))
        fx(f, "W\nW", 0, 10); fx(f, "W\n.\nW", 22, 9); fx(f, "W.\n.W", 6, 9)
    else:
        stand(f, e=EYE_ANGRY, legs=(F_REACH, H_MID, F_MID, H_REACH), tw=(0, 0, -1))
    return f

def open_jaws(k):
    f = frame()
    if k == 0:
        stand(f, dx=1, hd=False, legs=(F_MID, H_MID, F_REACH, H_PUSH), tw=(0, 0, 0)); open_head(f, dx=1, up=0.12, down=0.2, e=EYE_ANGRY)
    else:
        stand(f, dx=1, dy=-1, hd=False, legs=(F_REACH, H_MID, F_REACH, H_PUSH), tw=(0, -1, -2)); open_head(f, dx=1, dy=-2, up=0.3, down=0.3, e=EYE_FLASH)
    return f

def snap(k):
    f = frame()
    stand(f, dx=-1 + k, hdx=0, e=EYE_ANGRY, legs=(F_PUSH, H_PUSH, F_MID, H_PUSH), tw=(0, -1, -1), ldx=-1)
    fx(f, SPARK_S if k else SPARK_L, 0, 22 if k else 21)
    return f

def recover(k):
    f = frame()
    if k == 0:
        stand(f, hdx=1, e=EYE_SQUINT, tw=(0, 1, 1)); fx(f, "W\nW", 0, 12); fx(f, "W.\n.W", 6, 10)
    else: stand(f, e=EYE_OPEN, ajar=1, tw=(0, 0, 0))
    return f

# ---- the saw wheel ----------------------------------------------------------------------------------------------
def wheel(f, th0, ax=10.0, ay=10.0, cx=24.0, hub=True, teeth=2.3, rim=3):
    """Rasterizes the curled gator: 4 armor shells and 4 hooked steel saw teeth around a steel hub with the lens, and
    (3/4 view) the wheel's thickness: the tread and the far face show as a rim along the top edge.
    th0 = turn in degrees (counter-clockwise = rolling left). The light stays top-left in every step."""
    cy = 31.0 - ay
    px = f.load(); body = {}
    for y in range(FH):
        for x in range(FW):
            nx, ny = (x + .5 - cx) / ax, (y + .5 - cy) / ay
            r = math.hypot(nx, ny) * 10
            if r > 13: continue
            th = math.degrees(math.atan2(-ny, nx)); ph = (th - th0) % 90
            lit = -nx - ny
            arc = lambda a: abs(a) * math.pi / 180 * r
            tooth = ph >= 62
            rt = 10 + teeth * (ph - 62) / 28
            if r > 10:
                if tooth and r <= rt: body[x, y] = 'W' if lit > -0.2 else 'S'
                continue
            if r > 4.7:
                if arc(ph) < 0.62 or (arc(ph - 62) < 0.62 and r > 6.3): c = 'K'
                elif tooth and r > 6.3: c = 'W' if (lit > 0 and r > 8) else ('N' if lit < -0.9 else 'S')
                elif tooth and r > 5.5: c = 'K'
                elif lit > 0.55 and 7.4 < r < 9.2: c = 'L'
                elif lit > -0.1 and r > 6.2: c = 'B'
                elif lit < -0.95 and r > 7.6: c = 'T'
                elif lit < -0.5 and r > 6.0: c = 'D'
                elif arc(ph - 31) < 0.6 and abs(r - 6.6) < 0.6: c = 'W' if lit > -0.5 else 'S'
                else: c = 'G'
            elif r > 3.7: c = 'K'
            elif not hub: c = 'N' if lit < 0 else 'S'
            else:
                if r <= 2.4: c = 'R' if lit > -1.5 else 'M'
                else: c = 'W' if lit > 0.1 else ('S' if lit > -0.8 else 'N')
            body[x, y] = c
    rimp = {}
    for (x, y), c in body.items():       # the thickness: the silhouette pushed 1..rim px up and a little to the right
        for d in range(1, rim + 1):
            q = (x + d, y - d)
            if q in body or q in rimp or not (0 <= q[0] < FW and 0 <= q[1] < FH): continue
            steel = c in 'WSN'; top = y < cy - 3 and x < cx + 6
            rimp[q] = ('T' if d == 1 else ('S' if top else 'N')) if steel else ('D' if d == 1 else ('B' if top else 'T'))
    allp = dict(rimp); allp.update(body)
    for (x, y), c in allp.items(): px[x, y] = COL[c]
    for (x, y) in list(allp):
        for ddx, ddy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + ddx, y + ddy)
            if q not in allp and 0 <= q[0] < FW and 0 <= q[1] < FH: px[q] = COL['K']
    for (x, y) in rimp:                  # the edge between the near face and the tread
        if (x - 1, y + 1) in body and (x, y + 1) in body and body[x, y + 1] != 'K' and y < cy - 4 and (x + y) % 3 == 0: pass
    if hub:
        gx, gy = int(cx - 1), int(cy - 1)
        px[gx, gy] = COL['W']
    return f

STEP = 22.5
def spin(k):
    f = frame(); wheel(f, 8 + k * STEP)
    fx(f, (DUST_A, DUST_B, DUST_A, DUST_B)[k], 37 + (k % 2) * 2 + (k // 2), 29)
    return f

def curl(k):
    f = frame()
    g = grid(HEAD)
    if k == 0:    # crouch: belly down, the head ducks, the tail swings under, limbs fold flat
        leg(f, F_FLAT, NFX + 3, far=True); leg(f, H_FLAT, NHX + 1, far=True)
        tail(f, dx=-2, dy=5, wave=(0, 1, 3)); torso(f, dx=-1, dy=4); head(f, dx=3, dy=4, e=EYE_ANGRY)
        leg(f, H_FLAT, NHX + 1); leg(f, F_FLAT, NFX + 3)
    elif k == 1:  # squashed ball: shells close over the top, the snout and the tail tip are still out
        t = grid(TAIL)
        stamp(f, '\n'.join(r[:14] for r in g[3:]), 2, 21)
        stamp(f, '\n'.join(r[7:] for r in t[2:8]), 41, 25)
        wheel(f, -36, ax=12.5, ay=8.8, cx=27.5, teeth=1.8)
    elif k == 2:  # almost round: only the snout tip is still out
        stamp(f, '\n'.join(r[:10] for r in g[3:]), 8, 21)
        wheel(f, -22, ax=11.0, ay=9.6, cx=25.5, teeth=2.0)
    else:
        wheel(f, 8 - STEP / 2); fx(f, SPARK_S, 36, 26)
    return f

# ---- dizzy ------------------------------------------------------------------------------------------------------
def dizzy(k):
    """Belly-up. The far limbs rise from the far edge of the belly (higher, darker, behind), the near limbs from the
    near edge (over the flank); the brass hatch lies open to the light between them."""
    f = frame()
    la, lb = (DZ_LEG_A, DZ_LEG_B) if k == 0 else (DZ_LEG_B, DZ_LEG_A)
    for part, x, y in ((lb, 24, 12 + k), (la, 38, 13 - k)):      # far limbs, behind
        tmp = frame(); stamp(tmp, part, x, y); f.alpha_composite(recolor(tmp))
    stamp(f, DZ_TAIL, 37, 25)
    stamp(f, DZ_TORSO, 20, 20)
    stamp(f, DZ_HEAD, 2, 18); stamp(f, DZ_EYE_B if k else DZ_EYE_A, 14, 26)
    stamp(f, la, 19, 16 + (1 - k)); stamp(f, lb, 33, 16 + k)     # near limbs
    stamp(f, TONGUE, 0, 21 + k)
    return f

# ---- mud poses --------------------------------------------------------------------------------------------------
def lurk(k, e=EYE_OPEN, breathe=0):
    f = frame()
    leg(f, TUCK, NFX + 5 - k, far=True, base=FH + 1); leg(f, TUCK, NHX + 5 + k, far=True, base=FH + 1)
    tail(f, dy=3, wave=((0, 1, 2), (0, -1, -1))[k]); torso(f, dy=3, breathe=breathe); head(f, dy=2, e=e)
    leg(f, TUCK, NHX + 4 + k); leg(f, TUCK, NFX + 4 - k)
    return f

def lurk_sleep(k):
    f = lurk(0, EYE_SHUT, breathe=k)
    fx(f, BUB_L if k else BUB_S, 0, 13 if k else 17)
    return f

def shift(im, dx, dy):
    out = frame(); out.paste(im, (dx, dy)); return out

def submerge(k):
    """The lurk pose sinks (the frame bottom = the body bottom, so the sprite is cut at row 31); bubbles rise."""
    f = shift(lurk(k, EYE_ANGRY), 0, (3, 7)[k])
    if k == 0: fx(f, BUB_S, 6, 11); fx(f, BUB_S, 31, 8)
    else: fx(f, BUB_L, 5, 11); fx(f, BUB_S, 13, 7); fx(f, BUB_L, 30, 8); fx(f, BUB_S, 37, 14)
    return f

def over(f, g):
    f.alpha_composite(g); return f

def leap(k):
    f = frame()
    if k == 0:   # rising: body nose-up, jaws wide open, all four limbs trailing
        far = frame(); leg(far, F_LIFT, 15, lift=6, far=True); leg(far, H_LIFT, 31, lift=-1, far=True)
        b = frame(); tail(b, dy=-5, wave=(0, 0, 1)); torso(b, dy=-5)
        over(f, far); over(f, shear(b, 0.45, 36))
        open_head(f, dx=0, dy=-12, up=0.3, down=0.25, e=EYE_ANGRY)
        leg(f, H_LIFT, 30, lift=0); leg(f, F_LIFT, 17, lift=6)
    else:        # apex / falling: jaws shut, nose dipping, limbs tucked
        far = frame(); leg(far, TUCK, 22, lift=4, far=True); leg(far, TUCK, 34, lift=7, far=True)
        b = frame(); tail(b, dy=-2, wave=(0, -1, -2)); torso(b, dy=-2)
        over(f, far); over(f, shear(b, -0.2, 22))
        head(f, dy=1, e=EYE_ANGRY)
        leg(f, TUCK, 31, lift=8); leg(f, TUCK, 19, lift=5)
        bb = f.getbbox(); f = shift(f, 0, FH - bb[3])       # bottom-aligned as every frame (the body bottom = the frame bottom)
    return f

def climb_out():
    f = frame()
    far = frame(); leg(far, F_REACH, NFX, lift=8, far=True); leg(far, STRAIGHT, NHX + 2, far=True)
    b = frame(); tail(b, dy=-1, wave=(0, 0, 1)); torso(b, dy=-2)
    over(f, far); over(f, shear(b, 0.34, 40))
    head(f, dy=-10, e=EYE_OPEN)
    leg(f, H_PUSH, NHX - 1); leg(f, F_REACH, NFX + 2, lift=7)
    return f

# ---- overhead 16 x 16 -------------------------------------------------------------------------------------------
def zzz(k):
    f = frame(16, 16)
    if k == 0: stamp(f, Z_S, 1, 9)
    elif k == 1: stamp(f, Z_S, 1, 9); stamp(f, Z_M, 7, 3)
    else: stamp(f, Z_S, 0, 10); stamp(f, Z_L, 6, 0)
    return f

def alert():
    f = frame(16, 16); stamp(f, ALERT, 4, 1); return f

def stars(k):
    f = frame(16, 16)
    if k == 0: stamp(f, STAR_L, 0, 6); stamp(f, STAR_S, 8, 2); stamp(f, STAR_L, 11, 8)
    else: stamp(f, STAR_S, 2, 3); stamp(f, STAR_L, 6, 9); stamp(f, STAR_L, 10, 2)
    return f

def all_frames():
    A = {}
    A['sleep'] = [sleep(0), sleep(1)]
    A['startle'] = [startle(k) for k in range(3)]
    A['crawl'] = [crawl(k) for k in range(6)]
    A['open_jaws'] = [open_jaws(0), open_jaws(1)]
    A['snap'] = [snap(0), snap(1)]
    A['recover'] = [recover(0), recover(1)]
    A['curl'] = [curl(k) for k in range(4)]
    A['spin'] = [spin(k) for k in range(4)]
    A['dizzy'] = [dizzy(0), dizzy(1)]
    A['lurk'] = [lurk(0), lurk(1)]
    A['lurk_sleep'] = [lurk_sleep(0), lurk_sleep(1)]
    A['submerge'] = [submerge(0), submerge(1)]
    A['leap'] = [leap(0), leap(1)]
    A['climb_out'] = [climb_out()]
    A['frozen'] = [ice(crawl(1))]
    A['overhead_zzz'] = [zzz(k) for k in range(3)]
    A['overhead_alert'] = [alert()]
    A['overhead_stars'] = [stars(0), stars(1)]
    return A

if __name__ == '__main__':
    A = all_frames()
    only = sys.argv[2].split(',') if len(sys.argv) > 2 and sys.argv[2] else None
    items = []
    for key, fr in A.items():
        if only and key not in only: continue
        if key.startswith('overhead'): continue
        for i, im in enumerate(fr): items.append((f'{key} {i + 1}/{len(fr)}', im))
    items.append(('CanonHopper', ref('Enemies1/CanonHopper/stand.png', 32, 32)))
    S = int(sys.argv[3]) if len(sys.argv) > 3 else 4
    row_sheet(items, S, sys.argv[1] if len(sys.argv) > 1 else OUT + '/study/review.png', cols=6 if S <= 4 else 4)
