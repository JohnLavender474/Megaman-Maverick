"""Gator round 3: builds every frame of the spec's art list (specs/gator.md, section 8) from the parts.
Kept in code: fixed 48x32 frame, ground line = row 31, one registration (body origin fixed, the gator faces left),
nothing is rotated: tilted bodies are column-sheared by whole pixels (pixels stay square), and the saw wheel is
rasterized per turn step from its geometry with fixed top-left light (no frame is a turn or mirror of another)."""
import math, sys
from lib import *
from parts import *

HX, HY = 2, 15      # skull origin, crawl pose
BX, BY = 20, 13     # torso origin
TX, TY = 35, 19     # tail origin
LF, LB = 20, 28     # front / back leg x

def eye(f, e, dx=0, dy=0):
    if e is EYE_POP: stamp(f, e, HX + dx + 8, HY + dy + 2)
    elif e: stamp(f, e, HX + dx + 9, HY + dy + 4)

def head(f, dx=0, dy=0, e=EYE_OPEN, ajar=0):
    stamp(f, JAW, HX + dx, HY + dy + 11 + ajar)
    if ajar:  # dark mouth gap behind the teeth
        for j in range(ajar): stamp(f, "KRRRRRRRRRRMMK", HX + dx + 1, HY + dy + 11 + j)
        stamp(f, JAW.strip().split('\n')[0], HX + dx, HY + dy + 11 + ajar)
    stamp(f, SKULL, HX + dx, HY + dy); eye(f, e, dx, dy)

def torso(f, dx=0, dy=0, breathe=0, cap=0):
    g = grid(TORSO)
    if breathe:  # shells rise 1 px: the shell rows move up, the lowest shell row is doubled
        g = g[:4] + g[5:13] + [g[12]] + g[13:]
        g[3] = '......KWSK....K..'
    stamp(f, '\n'.join(g), BX + dx, BY + dy)
    if cap:  # rain cap flips open
        stamp(f, "____", BX + dx + 7, BY + dy); stamp(f, "KK.\n.KK\n..K", BX + dx + 10, BY + dy - 2)

def tail(f, tip=0, dx=0, dy=0):
    g = grid(TAIL)
    stamp(f, '\n'.join(r[5:] for r in g), TX + dx + 5, TY + dy + tip)
    stamp(f, '\n'.join(r[:5] for r in g), TX + dx, TY + dy)
    if tip > 0: stamp(f, "K" , TX + dx + 5, TY + dy + 2)

def leg(f, part, x, lift=0):
    g = grid(part); off = {id(LEG_FWD): -2}.get(id(part), 0)
    stamp(f, part, x + off, FH - len(g) - lift)

def fx(f, part, x, y): stamp(f, part, x, y)

# ---- land poses -------------------------------------------------------------------------------------------------
def crawl(k, e=EYE_OPEN):
    f = frame()
    bob = (0, 1, 0, 1)[k]
    fl, bl = ((LEG_FWD, LEG_BACK), (LEG, LEG_LIFT), (LEG_BACK, LEG_FWD), (LEG_LIFT, LEG))[k]
    tail(f, (0, -1, 0, 1)[k]); leg(f, bl, LB, 1 if bl is LEG_LIFT else 0)
    torso(f, dy=bob); head(f, dy=bob, e=e)
    leg(f, fl, LF, 1 if fl is LEG_LIFT else 0)
    return f

def sleep(k):
    """Flat on the belly, shutter down. Frame 2: shells rise 1 px (breath in), the jaw sags open, the nostril bubble
    grows and the stack's rain cap pops a snore puff."""
    f = frame()
    tail(f, 1, dy=3); stamp(f, LEG_FLAT, LB + 1, 28)
    torso(f, dy=3, breathe=k, cap=k)
    if k: head(f, dy=1, e=EYE_SHUT, ajar=1); fx(f, BUB_L, 0, 15); fx(f, PUFF_S, 29, 10)
    else: head(f, dy=2, e=EYE_SHUT); fx(f, BUB_S, 0, 19)
    stamp(f, LEG_FLAT, LF, 28)
    return f

def startle(k):
    f = frame()
    if k == 0:   # jolt: legs straight, eye pops, jaw drops, the stack blows its cap
        tail(f, -2, dy=-3); leg(f, LEG_STRAIGHT, LB)
        torso(f, dy=-3, cap=1); head(f, dy=-4, e=EYE_POP, ajar=2)
        leg(f, LEG_STRAIGHT, LF); fx(f, PUFF_L, 28, 3)
    elif k == 1:  # head-shake
        tail(f, 1, dy=-1); leg(f, LEG, LB)
        torso(f, dy=-1); head(f, dx=-1, dy=-1, e=EYE_SQUINT)
        leg(f, LEG, LF)
        fx(f, "W\nW", 0, 12); fx(f, "W\n.\nW", 20, 11); fx(f, "W.\n.W", 6, 11)
    else:
        return crawl(0, EYE_ANGRY)
    return f

def open_jaws(k):
    f = frame()
    tail(f, -1 if k else 0); leg(f, LEG_BACK, LB)
    torso(f, dx=1 - k)
    if k: stamp(f, HEAD_WIDE, HX - 1, HY - 5)
    else: stamp(f, HEAD_HALF, HX + 1, HY)
    leg(f, LEG, LF)
    return f

def snap(k):
    f = frame()
    tail(f, -1, dx=0); leg(f, LEG_BACK, LB + 1)
    torso(f, dx=-1); head(f, dx=-2 + k, e=EYE_ANGRY)
    leg(f, LEG_BACK, LF - 1)
    if k == 0: fx(f, SPARK_L, 0, 22)
    else: fx(f, SPARK_S, 0, 23)
    return f

def recover(k):
    f = frame()
    tail(f, 1 - k); leg(f, LEG, LB); torso(f)
    if k == 0:
        head(f, dx=1, e=EYE_SQUINT); fx(f, "W\nW", 0, 14); fx(f, "W.\n.W", 6, 12)
    else: head(f, e=EYE_OPEN, ajar=1)
    leg(f, LEG, LF)
    return f

# ---- the saw wheel ----------------------------------------------------------------------------------------------
def wheel(f, th0, ax=10.0, ay=10.0, cx=24.0, hub=True, teeth=2.3):
    """Rasterizes the curled gator: 4 armor shells and 4 hooked steel saw teeth around a steel hub with the lens.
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
                elif lit > 0.25 and 7.6 < r < 9.2: c = 'L'
                elif lit < -0.75 and r > 8.2: c = 'D'
                elif arc(ph - 31) < 0.6 and abs(r - 6.6) < 0.6: c = 'W' if lit > -0.5 else 'L'
                else: c = 'G'
            elif r > 3.7: c = 'K'
            elif not hub: c = 'N' if lit < 0 else 'S'
            else:
                if r <= 2.4: c = 'R' if lit > -1.5 else 'M'
                else: c = 'W' if lit > 0.1 else 'S'
            body[x, y] = c
    for (x, y), c in body.items(): px[x, y] = COL[c]
    for (x, y) in list(body):
        for ddx, ddy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + ddx, y + ddy)
            if q not in body and 0 <= q[0] < FW and 0 <= q[1] < FH: px[q] = COL['K']
    if hub:
        gx, gy = int(cx - 1), int(cy - 1)
        px[gx, gy] = COL['W']
    return f

STEP = 22.5
def spin(k):
    f = frame(); wheel(f, 8 + k * STEP)
    fx(f, (DUST_A, DUST_B, DUST_A, DUST_B)[k], 36 + (k % 2) * 2 + (k // 2), 29)
    return f

def curl(k):
    f = frame()
    if k == 0:    # crouch: the head ducks, the tail swings under, the shells start to close
        tail(f, 2, dx=-2, dy=2); leg(f, LEG_FLAT, LB - 1)
        torso(f, dx=-1, dy=1); head(f, dx=3, dy=2, e=EYE_ANGRY)
        leg(f, LEG_FLAT, LF + 1)
    elif k == 1:  # squashed ball: shells close over the top, the snout and the tail tip are still out
        g = grid(SKULL); j = grid(JAW); t = grid(TAIL)
        stamp(f, '\n'.join(r[:13] for r in g[3:]), 3, 20); stamp(f, '\n'.join(r[:13] for r in j), 3, 28)
        stamp(f, '\n'.join(r[5:] for r in t[1:7]), 38, 25)
        wheel(f, -36, ax=12.5, ay=8.8, cx=26.5, teeth=1.8)
    elif k == 2:  # almost round: only the snout tip is still out
        g = grid(SKULL); j = grid(JAW)
        stamp(f, '\n'.join(r[:9] for r in g[3:]), 8, 20); stamp(f, '\n'.join(r[:9] for r in j), 8, 28)
        wheel(f, -22, ax=11.0, ay=9.6, cx=25, teeth=2.0)
    else:
        wheel(f, 8 - STEP / 2); fx(f, SPARK_S, 35, 26)
    return f

# ---- dizzy ------------------------------------------------------------------------------------------------------
def dizzy(k):
    f = frame()
    stamp(f, DZ_TAIL, 34, 25)
    la, lb = (DZ_LEG_A, DZ_LEG_B) if k == 0 else (DZ_LEG_B, DZ_LEG_A)
    stamp(f, lb, 28, 13 + k); stamp(f, la, 21, 13 + (1 - k))
    stamp(f, DZ_TORSO, 20, 20)
    stamp(f, DZ_HEAD, 2, 17); stamp(f, DZ_EYE_B if k else DZ_EYE_A, 10, 27)
    stamp(f, TONGUE, 0, 22)
    return f

# ---- mud poses --------------------------------------------------------------------------------------------------
def lurk(k, e=EYE_OPEN, breathe=0):
    f = frame()
    tail(f, (-1, 1)[k], dy=2); stamp(f, LEG_TUCK, LB + 1 + k, 27)
    torso(f, dy=2, breathe=breathe); head(f, dy=2, e=e)
    stamp(f, LEG_TUCK, LF + 1 - k, 27)
    return f

def lurk_sleep(k):
    f = lurk(0, EYE_SHUT, breathe=k)
    fx(f, BUB_L if k else BUB_S, 0, 15 if k else 19)
    return f

def shift(im, dx, dy):
    out = frame(); out.alpha_composite(im, (dx, dy)) if dy >= 0 and dx >= 0 else out.paste(im, (dx, dy))
    return out

def submerge(k):
    """The lurk pose sinks (the frame bottom = the body bottom, so the sprite is cut at row 31); bubbles rise."""
    f = shift(lurk(k, EYE_ANGRY), 0, (3, 7)[k])
    if k == 0: fx(f, BUB_S, 6, 13); fx(f, BUB_S, 30, 10)
    else: fx(f, BUB_L, 5, 12); fx(f, BUB_S, 13, 8); fx(f, BUB_L, 29, 9); fx(f, BUB_S, 36, 15)
    return f

def shear(im, slope, pivot):
    """Column shear by whole pixels: column x moves down by round((x - pivot) * slope). Pixels stay square."""
    out = frame()
    for x in range(FW):
        d = int(round((x - pivot) * slope))
        col = im.crop((x, 0, x + 1, FH)); out.alpha_composite(col, (x, 0)) if d == 0 else out.paste(col, (x, d), col)
    # outline repair: where a shear step opened the black outline, close it (only next to non-black pixels)
    px = out.load(); add = []
    for y in range(FH):
        for x in range(FW):
            if px[x, y][3] and px[x, y] != COL['K']:
                for ddx, ddy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    q = (x + ddx, y + ddy)
                    if 0 <= q[0] < FW and 0 <= q[1] < FH and not px[q][3]: add.append(q)
    for q in add: px[q] = COL['K']
    return out

def leap(k):
    f = frame()
    if k == 0:   # rising: body nose-up, jaws wide open
        b = frame(); tail(b, 1, dy=-3); torso(b, dy=-3)
        f = shear(b, 0.5, 35)
        stamp(f, LEG_HANG, 29, 24); stamp(f, LEG_HANG, 21, 18)
        stamp(f, HEAD_WIDE, 1, 1)
    else:        # apex / falling: jaws shut, nose dipping
        b = frame(); tail(b, -1, dy=1); torso(b, dy=1)
        f = shear(b, -0.25, 20)
        stamp(f, LEG_TUCK, 30, 22); stamp(f, LEG_TUCK, 21, 25)
        head(f, dy=2, e=EYE_ANGRY)
    return f

def climb_out():
    b = frame(); tail(b, 1); torso(b)
    f = shear(b, 0.34, 39)
    back = frame(); leg(back, LEG_STRAIGHT, LB); back.alpha_composite(f); f = back
    head(f, dy=-8, e=EYE_OPEN)
    stamp(f, LEG_FWD, 16, 17)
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
    A['crawl'] = [crawl(k) for k in range(4)]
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
    only = sys.argv[2].split(',') if len(sys.argv) > 2 else None
    items = []
    for key, fr in A.items():
        if only and key not in only: continue
        for i, im in enumerate(fr):
            if im.size != (48, 32):
                big = frame(); big.alpha_composite(im, (16, 8)); im = big
            items.append((f'{key} {i + 1}/{len(fr)}', im))
    items.append(('CanonHopper', ref('Enemies1/CanonHopper/stand.png', 32, 32)))
    S = int(sys.argv[3]) if len(sys.argv) > 3 else 4
    row_sheet(items, S, sys.argv[1] if len(sys.argv) > 1 else OUT + '/study/review.png', cols=6 if S <= 4 else 3)
