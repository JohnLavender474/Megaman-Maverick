"""The transition strips of the Gator: short in-between frames that join the round 6 strips. Same frame (48x32, art faces
left, ground = row 31), parts and palette as ../../scripts. Nothing in round 6 changes."""
import os, sys
HERE_T = os.path.dirname(os.path.abspath(__file__)); TOUT = os.path.dirname(HERE_T)
sys.path.insert(0, os.path.join(os.path.dirname(TOUT), 'scripts'))
from lib import *
from parts import *
import build as b
from build import (leg, head, torso, tail, shadow, stand, wheel, curl, fx, shear, recolor, over, EYES,
                   NFX, NHX, BX, BY, HX, HY, FTOP)

# ---- helpers ----------------------------------------------------------------------------------------------------
def hub(f, dx=0, e=None, cy=21):
    """The hub is never sheared or squashed: the round wheel's hub is copied over, or an eye part sits in it."""
    cx = 24 + dx
    if e is None:
        keep = list(EYES); t = frame(); wheel(t, 0); EYES[:] = keep
        for y in range(16, 27):
            for x in range(19, 30):
                if math.hypot(x + .5 - 24, y + .5 - 21) <= 4.7:
                    q = (x + dx, y + cy - 21); f.putpixel(q, t.getpixel((x, y)))
        EYES.append((cx - 3, cy - 3, cx + 4, cy + 4, 'red'))
    else:
        for y in range(cy - 5, cy + 5):
            for x in range(cx - 5, cx + 5):
                r = math.hypot(x + .5 - cx, y + .5 - cy)
                if r <= 4.9: f.putpixel((x, y), COL['K' if r > 4 else 'S'])
        stamp(f, e, cx - 3, cy - 3); EYES.append((cx - 3, cy - 3, cx + 3, cy + 4, 'plain'))

def lean_wheel(f, th, lean=0., ax=10., ay=10., teeth=2.3, e=None, cx=24.):
    """The saw wheel, leaned by whole-pixel row steps around the ground line (+ = the top goes right)."""
    t = frame(); wheel(t, th, ax=ax, ay=ay, cx=cx, teeth=teeth); EYES.pop()
    o = frame(); off = lambda y: int(round((31 - y) * lean))
    for y in range(FH):
        r = t.crop((0, y, FW, y + 1)); o.paste(r, (off(y), y), r)
    f.alpha_composite(o); cy = int(round(31 - ay)); hub(f, int(round(cx - 24)) + off(cy), e, cy)

PLUME_S = """
...S..
.SWWS.
SWWWWS
"""
PLUME_L = """
.....SS..
..S.SWWS.
.SWSWWWWS
SWWWWWSWS
SWWWWWWWS
"""
SPARKS = """
....Y..
.Y...W.
...W...
W.Y....
"""
def put(f, part, x, y, hflip=False): stamp(f, part, x, y, hflip=hflip)

# ---- 1. spin -> dizzy -------------------------------------------------------------------------------------------
def dz_head(f, skull=-.2, jaw=.12, dy=0, e=EYE_DZ_A, tongue=TONGUE_A, x0=3):
    """build.dz_head with a free tilt: the upside-down head swings around the neck (column x0 + 17)."""
    pv = x0 + 17
    sk = frame(); stamp(sk, DZ_SKULL, x0, 21 + dy); sk = shear(sk, skull, pv)
    jw = frame(); stamp(jw, DZ_JAW, x0, 15 + dy); jw = shear(jw, jaw, pv)
    ps, pj, pf = sk.load(), jw.load(), f.load()
    for x in range(x0 + 1, x0 + 16):
        top = max((y for y in range(FH) if pj[x, y][3]), default=None); bot = min((y for y in range(FH) if ps[x, y][3]), default=None)
        if top is None or bot is None: continue
        for y in range(top + 1, bot): pf[x, y] = COL['K' if x - x0 >= 12 else 'R']
    f.alpha_composite(jw); f.alpha_composite(sk)
    ey = 25 + dy + int(round(-3 * (skull + .2)))
    stamp(f, e, x0 + 11, ey); EYES.append((x0 + 11, ey, x0 + 17, ey + 7, 'plain'))
    if tongue: stamp(f, tongue, x0 - 3, 22 + dy - int(round(14 * (skull + .2))))

def long(part, n=3):
    """A stretched limb: the shin row is repeated."""
    g = grid(part); return '\n'.join(g[:5] + [g[4]] * n + g[5:])
def short(part, n): return '\n'.join(grid(part)[:n])

def dz_body(f, legs, tail_y=26, dy=0):
    """legs = (far front, far hind, near front, near hind), each (part, x, y). The torso hides the roots."""
    for part, x, y in legs[:2]:
        t = frame(); stamp(t, part, x, y); f.alpha_composite(recolor(t))
    stamp(f, DZ_TAIL, 39, tail_y); stamp(f, DZ_TORSO, 22, 21 + dy)
    for part, x, y in legs[2:]: stamp(f, part, x, y)

def dizzy_in(k):
    f = frame(); A, B = DZ_LEG_A, DZ_LEG_B
    if k == 0:      # the wheel wobbles and cracks open: the swirl is in the hub, the snout and the tail tip pop out
        shadow(f, 6, 44)
        stamp(f, '\n'.join(r[:12] for r in grid(DZ_SKULL)[:6]), 4, 21)
        stamp(f, '\n'.join(r[4:] for r in grid(DZ_TAIL)), 37, 24)
        lean_wheel(f, -14, -.08, ax=11.5, ay=9.4, teeth=2., e=EYE_DZ_A, cx=25.)
        put(f, PUFF_S, 2, 15); put(f, "W.\n.W", 11, 8); put(f, ".W\nW.", 38, 8)
    elif k == 1:    # rolled out on his back: head and tail still in the air, the limbs folded over the hatch
        shadow(f, 14, 42)
        dz_body(f, ((short(A, 6), 27, 15), (short(B, 6), 36, 15), (short(B, 6), 22, 17), (short(A, 6), 32, 17)), tail_y=21)
        dz_head(f, skull=.22, jaw=.42, dy=-2, e=EYE_DZ_B, tongue=None)
    else:           # the flop: the head hits the ground, the jaw bounces wide, the limbs fly up, dust on both sides
        shadow(f, 1, 46)
        dz_body(f, ((long(B), 25, 9), (long(A), 36, 9), (long(A), 21, 10), (long(B), 34, 10)))
        dz_head(f, jaw=.3, e=EYE_DZ_A, tongue=TONGUE_B)
        put(f, DUST_A, 0, 18); put(f, PUFF_S, 43, 20)
    return f

# ---- 2. dizzy -> crawl ------------------------------------------------------------------------------------------
SIDE_TORSO = """
..KKKKKKKKKKKKKK..
.KLLLLLLKLLLLLLGK.
KLLLLLLLKLLLLLLLGK
KGGGGGGGKGGGGGGGDK
KKKKKKKKKKKKKKKKKK
KSKYYYWWYYKYYYYKNK
KSKYWYYYYYKYYYYKNK
KSKYYYYYYYKYYYNKNK
KSKYYYYYYYKYYNNKNK
KKKKKKKKKKKKKKKKKK
KDDDDDDDKDDDDDDDDK
.KKKKKKKKKKKKKKKK.
"""
def low_torso(f, dy, n):
    """The torso with only n of the 6 stack rows over the shell."""
    g = grid(TORSO); t = frame(); stamp(t, '\n'.join(g), BX, BY + dy)
    for y in range(BY + dy, BY + dy + 6):
        for x in range(BX + 6, BX + 12): t.putpixel((x, y), (0, 0, 0, 0))
    if n:
        stamp(t, '\n'.join(r[6:12] for r in g[:min(n, 6)]), BX + 6, BY + dy + 6 - n)
    else: stamp(t, 'KKKK', BX + 7, BY + dy + 6)
    f.alpha_composite(t)

def dizzy_out(k):
    f = frame(); A, B = DZ_LEG_A, DZ_LEG_B
    if k == 0:      # rocks: all four limbs swing one way, the head lifts off the ground
        shadow(f, 12, 44)
        dz_body(f, ((A, 22, 11), (A, 33, 11), (A, 18, 14), (A, 29, 14)), tail_y=23)
        dz_head(f, skull=.02, jaw=.12, dy=-1, e=EYE_SQUINT, tongue=None)
    elif k == 1:    # the head is up first, the body is on its side: the hatch faces us for the last time
        shadow(f, 3, 45)
        for x in (25, 35):
            t = frame(); stamp(t, short(DZ_LEG_A, 7), x, 12); f.alpha_composite(recolor(t))
        tail(f, dy=4, wave=(0, 0, -2)); stamp(f, SIDE_TORSO, BX, 17)
        head(f, dy=3, e=EYE_SQUINT)
        leg(f, F_FLAT, NFX + 5, base=FH); leg(f, H_FLAT, NHX + 7, base=FH)
    elif k == 2:    # flop on the belly: the limbs splay, dust, the stack is still down
        shadow(f, 2, 46)
        leg(f, F_FLAT, NFX + 3, far=True, base=FH); leg(f, H_FLAT, NHX + 9, far=True, base=FH)
        tail(f, dy=5, wave=(0, -1, -3)); low_torso(f, 5, 2); head(f, dy=5, e=EYE_SQUINT)
        leg(f, H_FLAT, NHX + 8, base=FH); leg(f, F_FLAT, NFX + 2, base=FH)
        put(f, DUST_A, 0, 15); put(f, DUST_B, 42, 17)
    else:           # pushes up and shakes his head: the stack pops out with a puff
        stand(f, dy=2, hdx=1, hdy=0, e=EYE_SQUINT, tw=(0, 1, 2))
        put(f, "W\nW", 0, 13); put(f, "W.\n.W", 6, 11); put(f, PUFF_S, 30, 6)
    return f

# ---- 3. the spin brakes -----------------------------------------------------------------------------------------
def spin_turn(k):
    """The code flips the sprite when the brake starts, so the frame faces the NEW way and slides to the right."""
    f = frame(); shadow(f, 10, 40)
    if k == 0:   lean_wheel(f, 14, .12); put(f, PLUME_S, 38, 28); put(f, SPARKS, 39, 22)
    elif k == 1: lean_wheel(f, -8, .22, ax=10.6, ay=9.4); put(f, PLUME_L, 38, 26); put(f, SPARKS, 40, 19)
    elif k == 2: lean_wheel(f, -20, 0, ax=11.4, ay=8.8); put(f, PLUME_L, 37, 26); put(f, PLUME_S, 5, 28)
    else:        lean_wheel(f, 24, -.16, ax=10.6, ay=9.6); put(f, PLUME_L, 36, 26); put(f, SPARKS, 38, 20)
    return f

def spin_stop(k):
    """Still faces the way it rolls (left): the dust piles up in front of it."""
    f = frame(); shadow(f, 8, 38)
    if k == 0:   lean_wheel(f, 20, -.12); put(f, PLUME_S, 4, 28, True); put(f, SPARKS, 2, 22, True)
    elif k == 1: lean_wheel(f, 38, -.22, ax=10.6, ay=9.4); put(f, PLUME_L, 1, 26, True); put(f, SPARKS, 1, 19, True)
    else:        lean_wheel(f, 44, .1, ay=9.8); put(f, PLUME_S, 3, 27, True)
    return f

def spin_bump(k):
    """The wall is behind it (right): the sprite has already flipped to the new way."""
    f = frame(); shadow(f, 11, 37)
    if k == 0: lean_wheel(f, -4, 0, ax=8.2, ay=10.8, cx=26.); put(f, SPARK_L, 38, 15); put(f, "W", 37, 11); put(f, "Y", 38, 25)
    else:      lean_wheel(f, 26, -.1, ax=11.2, ay=9.2); put(f, SPARK_S, 40, 17)
    return f

# ---- 4. turn around ---------------------------------------------------------------------------------------------
FRONT_BODY = """
.......KKKKKKKKKKKK.......
.....KKLLLLLLLLGGGGKK.....
....KLLLLLLLGGGGGGGGDK....
...KLLLLGGGGGGGGGGGDDDK...
..KKLLGGGGGGGGGGGGGDDDKK..
.KLLKGGGGGGGGGGGGGDDDKLGK.
KLLLKGGGGGGGGGGGGDDDDKLGGK
KLLGKGGGGGGGGGGGDDDDDKLGGK
KLGGKDDDDDDDDDDDDDDDDKGGDK
KLGDKKDDDDDDDDDDDDDDKKLGDK
KLGDK.KKKKKKKKKKKKKK.KLGDK
KLLGKK..............KKLLGK
KWWKWWK............KWWKWWK
KKKKKKKKKKKKKKKKKKKKKKKKKK
"""
FRONT_SNOUT = """
...KKKKKKKK...
..KLLLLLLLGK..
.KLLKLLLKLGGK.
.KLLLLLLLGGGK.
KLLGGGGGGGGGDK
KWWKWWKWWKWWKK
KKKKKKKKKKKKKK
KWWWSSSSSSNNNK
.KSSSSSSSNNNK.
..KKKKKKKKKK..
"""
def cut(part, *ranges):
    """Foreshortening: the columns in the ranges are left out."""
    return '\n'.join(''.join(c for i, c in enumerate(r) if not any(a <= i < z for a, z in ranges)) for r in grid(part))

def front(dy=0, hdy=0, sh=True):
    """Head on: the same frame for both ways (the light stays top-left)."""
    f = frame()
    if sh: shadow(f, 10, 37)
    stamp(f, '\n'.join(r[6:12] for r in grid(TORSO)[:7]), 21, 9 + dy)
    stamp(f, FRONT_BODY, 11, 18 + dy)
    for x in (16, 26): stamp(f, EYE_OPEN, x, 14 + hdy); EYES.append((x, 14 + hdy, x + 6, 21 + hdy, 'plain'))
    stamp(f, "KKKK\nLLGG\nLGGG\nGGGG", 22, 15 + hdy)      # the brow between the eyes
    stamp(f, FRONT_SNOUT, 17, 19 + hdy)
    return f

def quarter(dy=0, hdy=0, mud=False):
    """Three-quarter view of the new way: snout, shells and tail foreshortened."""
    f = frame()
    if not mud: shadow(f, 8, 40); leg(f, F_MID, 9, far=True); leg(f, H_MID, 19, far=True, hind=True, hide=9)
    t = cut(TAIL, (2, 4), (6, 9)); stamp(f, t, 32, 16 + dy)
    stamp(f, cut(TORSO, (3, 5), (14, 16)), 20, BY + dy)
    h = cut(HEAD, (5, 12)); stamp(f, h, 7, HY + hdy)
    stamp(f, EYE_OPEN, 11, HY + hdy); EYES.append((11, HY + hdy, 17, HY + 7 + hdy, 'plain'))
    if mud: leg(f, H_TUCK, 23, base=FH); leg(f, F_TUCK, 14, base=FH)
    else: leg(f, H_MID, 19, hind=True); leg(f, F_MID, 11)
    return f

def turn(k): return quarter() if k else front()
def lurk_turn(k): return quarter(3, 2, True) if k else front(3, 2, False)

# ---- 5. mud and bank --------------------------------------------------------------------------------------------
def uncurl_mud(k):
    """curl 3, 2, 1 backwards with the calm eye (LURK is not an angry state); no contact shadow, the body is in the mud."""
    f = frame(); g = grid(HEAD); t = grid(TAIL)
    if k == 0:
        stamp(f, '\n'.join(r[:10] for r in g[4:]), 8, 21)
        lean_wheel(f, -22, 0, ax=11., ay=9.6, teeth=2., e=EYE_OPEN, cx=25.)
    elif k == 1:
        stamp(f, '\n'.join(r[:14] for r in g[4:]), 2, 21); stamp(f, '\n'.join(r[7:] for r in t[2:8]), 41, 25)
        lean_wheel(f, -36, 0, ax=12.5, ay=8.4, teeth=1.8, e=EYE_OPEN, cx=27.)
    else:
        leg(f, F_TUCK, NFX + 8, far=True, base=FH + 1); leg(f, H_TUCK, NHX + 7, far=True, base=FH + 1)
        tail(f, dx=-1, dy=4, wave=(0, 1, 3)); low_torso(f, 4, 3); head(f, dx=2, dy=3)
        leg(f, H_TUCK, NHX + 7, base=FH); leg(f, F_TUCK, NFX + 8, base=FH)
    return f

def tilted(slope, hdy, tdy, fr, fry, hi, far_hi, w=(0, 0, 1), sh=False):
    f = frame()
    if sh: shadow(f, 8, 45, 20, 34)
    leg(f, F_REACH, NFX, top=FTOP + fry, far=True); leg(f, far_hi, NHX, far=True, hind=True)
    t = frame(); tail(t, dy=tdy, wave=w); torso(t, dy=tdy); over(f, shear(t, slope, 40))
    head(f, dy=hdy); leg(f, hi, NHX, hind=True); leg(f, fr, NFX + 1, top=FTOP + fry)
    return f

def climb_start(k):
    """The head and one front limb come up out of the lurk pose; frame 2 leads into climb_out."""
    if k: return tilted(.22, -5, -1, F_REACH, -4, H_PUSH, H_MID)
    f = frame()
    leg(f, H_TUCK, NHX + 6, far=True, base=FH + 1)
    t = frame(); tail(t, dy=3, wave=(0, 1, 2)); torso(t, dy=3); over(f, shear(t, .1, 40))
    head(f, dy=-1); leg(f, H_TUCK, NHX + 7, base=FH); leg(f, F_LIFT, NFX, top=FTOP + 1)
    return f

def land(k):
    """climb_out -> crawl: the front feet slap down, then the body dips on its limbs."""
    if k == 0: return tilted(.1, -3, 0, F_REACH, 0, H_PUSH, H_MID, (0, -1, -2), True)
    f = frame(); stand(f, dy=2, hdy=1, legs=(F_REACH, H_MID, F_MID, H_PUSH), tw=(0, 1, 2))
    put(f, DUST_B, 0, 28); return f

def mud_in(k):
    """crawl -> lurk: a belly flop, limbs spread, then folding in."""
    f = frame()
    if k == 0: stand(f, dy=1, hdy=1, legs=(F_AIR, H_AIR, F_LIFT, H_LIFT), tw=(-1, -2, -4), sh=False)
    else:
        leg(f, F_TUCK, NFX + 7, far=True, base=FH + 1); leg(f, H_TUCK, NHX + 7, far=True, base=FH + 1)
        tail(f, dy=2, wave=(0, -1, -2)); torso(f, dy=2); head(f, dy=3)
        leg(f, H_REACH, NHX, hind=True, top=19); leg(f, F_FLAT, NFX + 3, base=FH)
    return f

# ---- 6. ice poses -----------------------------------------------------------------------------------------------
def iced(fn):
    f = ice(fn()); del EYES[:]; return f

STRIPS = {
    'dizzy_in': ([.06] * 3, dizzy_in), 'dizzy_out': ([.06] * 4, dizzy_out),
    'spin_turn': ([.12, .14, .14, .1], spin_turn), 'spin_stop': ([.1, .1, .13], spin_stop), 'spin_bump': ([.05, .05], spin_bump),
    'turn': ([.06, .06], turn), 'lurk_turn': ([.06, .06], lurk_turn),
    'uncurl_mud': ([.06] * 3, uncurl_mud), 'climb_start': ([.06, .06], climb_start), 'land': ([.06, .06], land), 'mud_in': ([.06, .07], mud_in),
    'frozen_dizzy': ([1.], lambda k: iced(lambda: b.dizzy(0))), 'frozen_lurk': ([1.], lambda k: iced(lambda: b.lurk(0))),
    'frozen_sleep': ([1.], lambda k: iced(lambda: b.sleep(0)))}
import math
def frames():
    A, E = {}, {}
    for key, (tm, fn) in STRIPS.items():
        A[key], E[key] = [], []
        for k in range(len(tm)): del EYES[:]; A[key].append(fn(k)); E[key].append(list(EYES))
    return A, E

if __name__ == '__main__':
    A, _ = frames(); keys = sys.argv[2].split(',') if len(sys.argv) > 2 else A
    row_sheet([(f'{k} {i + 1}', im) for k in keys for i, im in enumerate(A[k])], 5, sys.argv[1], cols=5)
