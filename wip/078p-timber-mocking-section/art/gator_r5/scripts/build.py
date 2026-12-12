"""Gator round 5: builds every frame of the spec's art list (specs/gator.md, section 8) from the parts.
48x32 frames. Ground line = row 31 (near feet, the contact shadow, the belly when lying); far feet stand on row 29
(3/4 view: behind the body). One registration (body origin fixed, the gator faces left). Nothing is rotated: tilted
bodies and the hinged jaws are column-sheared by whole pixels (pixels stay square), the saw wheel is rasterized per
turn step with fixed top-left light. Draw order = depth: contact shadow, far legs, tail, torso, head, near legs.
Every eye drawn is recorded (EYES) so that check.py can prove: no red in an eye outside the angry states."""
import math, sys, json
from lib import *
from parts import *

HX, HY = 1, 14      # head origin (crawl)
BX, BY = 21, 10     # torso origin
TX, TY = 35, 16     # tail origin
NFX, NHX = 12, 23   # near front / near hind limb sprite x (shoulder dome at +6..12, thigh plate at +7..16)
FTOP, HTOP = 20, 18 # top row of the front / hind limb sprites (12 / 14 rows, feet on row 31)
FDX, FDY = -6, 2    # far limbs: 6 px toward the head, feet 2 px higher (behind the body)
HFDX = 6            # the far hind leg splays back: its shin and foot show under the tail base
ANGRY = ('open_jaws', 'snap', 'curl', 'spin', 'submerge', 'leap')   # the states with the red lens
EYES = []           # eye boxes of the frame being built: (x0, y0, x1, y1, kind)
RED_EYES = (EYE_ANGRY, EYE_FLASH)

def recolor(im):
    out = im.copy(); px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            p = px[x, y]
            if p[3] and NAME[p[:3]] in FAR: px[x, y] = COL[FAR[NAME[p[:3]]]]
    return out

def shadow(f, x0=4, x1=45, a=None, b=None):
    """Contact shadow: a black line on the ground row under the whole animal, 2 px thick under the belly (a..b)."""
    px = f.load()
    for x in range(x0, x1 + 1): px[x, 31] = COL['K']
    if a is not None:
        for x in range(a, b + 1): px[x, 30] = COL['K']

def leg(f, part, x, lift=0, far=False, base=None, top=None, hflip=False, hind=False, hide=5):
    """Stamps a limb. Walk poses are top-anchored (the shoulder/hip never moves, the foot does the lifting inside the
    drawing); short resting poses are bottom-anchored with base. Far limbs: darker, shifted toward the head and up."""
    g = grid(part); tmp = frame()
    if top is None and base is None: top = HTOP if hind else FTOP
    y = top if top is not None else base - len(g)
    if far: x += (HFDX if hind else FDX); y -= FDY
    stamp(tmp, part, x, y - lift, hflip=hflip)
    if far and hind and hide:      # the far thigh is behind the body and the tail base: only the knee, shin and foot show
        tmp.paste((0, 0, 0, 0), (0, 0, FW, y - lift + hide))
    f.alpha_composite(recolor(tmp) if far else tmp)

def tail(f, dx=0, dy=0, wave=(0, 0, 0)):
    g = grid(TAIL)
    for (c0, c1), w in reversed(list(zip(((0, 4), (4, 9), (9, 13)), wave))):
        stamp(f, '\n'.join(r[c0:c1] for r in g), TX + dx + c0, TY + dy + w)

def eye(f, e, x, y):
    """The eye sits on the skull at head (11, 0). The startled eye is one size bigger."""
    if e is None: return
    ex, ey = (x + 10, y - 1) if e is EYE_POP else (x + 11, y)
    g = grid(e); stamp(f, e, ex, ey)
    EYES.append((ex, ey, ex + len(g[0]), ey + len(g), 'red' if e in RED_EYES else 'plain'))

def head(f, dx=0, dy=0, e=EYE_OPEN, ajar=0):
    x, y = HX + dx, HY + dy
    if ajar:
        g = grid(HEAD)
        stamp(f, '\n'.join(g[10:]), x, y + 10 + ajar)
        for j in range(ajar): stamp(f, "KRRRRRRRRRRRKKKK", x, y + 10 + j)
        stamp(f, "KWWKWWKWWKWWKWWK", x, y + 10 + ajar - 1) if ajar > 1 else None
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
        stamp(f, ".KK..\nKWSK.\n.KWSK\n..KK.", BX + dx + 10, BY + dy - 2); stamp(f, "KKKK\nKNNK", BX + dx + 7, BY + dy + 1)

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
    filled flat: red lining, black throat (round 4's grey far teeth are cut: noise at game size). The eye is
    stamped unsheared (it moves with the skull as a whole) so the lens keeps its shape."""
    x0, y0 = HX + dx, HY + dy; pv = x0 + 17
    g = grid(HEAD)
    sk = frame(); stamp(sk, '\n'.join(g[:10]), x0, y0); sk = shear(sk, up, pv)
    jw = frame(); stamp(jw, JAW_O, x0, y0 + 9); jw = shear(jw, -down, pv)
    ps, pj, pf = sk.load(), jw.load(), f.load()
    for x in range(max(0, x0), x0 + 16):
        top = max((y for y in range(FH) if ps[x, y][3]), default=None); bot = min((y for y in range(FH) if pj[x, y][3]), default=None)
        if top is None or bot is None: continue
        n = bot - top - 1
        for i, y in enumerate(range(top + 1, bot)):
            c_ = x - x0; deep = c_ >= 12
            if c_ < 2: continue                                      # the mouth's open front
            c = 'K' if deep else 'R'
            pf[x, y] = COL[c]
    f.alpha_composite(jw); f.alpha_composite(sk)
    eye(f, e, x0, y0 + int(round((x0 + 14 - pv) * up)))

# ---- land poses -------------------------------------------------------------------------------------------------
FSEQ = [F_REACH, F_MID, F_PUSH, F_OFF, F_LIFT, F_AIR]
HSEQ = [H_REACH, H_MID, H_PUSH, H_OFF, H_LIFT, H_AIR]
def wv(k, lag, amp=1.0):
    return int(round(amp * math.sin(2 * math.pi * (k / 6 - lag))))

def crawl(k, e=EYE_OPEN):
    """6-frame reptile walk. Diagonal pair A = near front + far hind (phase k), pair B = far front + near hind (phase
    k + 3): three frames planted (reach, mid, push), three in the air (toe-off with the claws down, swing with the
    elbow/knee high and the claws curled, reach in the air with the claws out).
    A wave runs from the head to the tail tip: head, shoulders, hips, tail base, tail middle, tail tip each a beat later."""
    f = frame(); shadow(f, 3, 45, 20, 34)
    a, b = k % 6, (k + 3) % 6
    leg(f, FSEQ[b], NFX, far=True)
    leg(f, HSEQ[a], NHX, far=True, hind=True)
    tail(f, wave=(wv(k, .5), wv(k, .67, 1.5), wv(k, .83, 2)))
    torso(f, dy=wv(k, .25, 0.7)); head(f, dy=wv(k, 0), e=e)
    leg(f, HSEQ[b], NHX, hind=True)
    leg(f, FSEQ[a], NFX)
    return f

def stand(f, dx=0, dy=0, hdx=0, hdy=0, e=EYE_OPEN, ajar=0, legs=(F_MID, H_MID, F_REACH, H_PUSH), tw=(0, 0, 1), hd=True, ldx=0, sh=True):
    """Planted on all four: near (front, hind), far (front, hind)."""
    if sh: shadow(f, 3, 45, 20, 34)
    leg(f, legs[2], NFX + ldx, far=True); leg(f, legs[3], NHX + ldx, far=True, hind=True)
    tail(f, dx, dy, tw); torso(f, dx, dy)
    if hd: head(f, dx + hdx, dy + hdy, e, ajar)
    leg(f, legs[1], NHX + ldx, hind=True); leg(f, legs[0], NFX + ldx)

def sleep(k):
    """Flat on the belly, limbs splayed flat, lids shut. Frame 2: shells rise 1 px (breath in), the jaw sags open,
    the nostril bubble grows and the stack's rain cap pops a snore puff."""
    f = frame(); shadow(f, 3, 45)
    leg(f, F_FLAT, NFX + 4, far=True, base=FH); leg(f, H_FLAT, NHX + 9, far=True, base=FH)
    tail(f, dy=5, wave=(0, 0, 0)); torso(f, dy=5, breathe=k, cap=k)
    if k: head(f, dy=3, e=EYE_SHUT, ajar=1); fx(f, BUB_L, 0, 15); fx(f, PUFF_S, 30, 9)
    else: head(f, dy=4, e=EYE_SHUT); fx(f, BUB_S, 0, 19)
    leg(f, H_FLAT, NHX + 7, base=FH); leg(f, F_FLAT, NFX + 4, base=FH)
    return f

def startle(k):
    f = frame()
    if k == 0:    # jolt (in the air, no shadow): all four legs straight, eye pops, jaw drops, the stack blows its cap
        leg(f, F_STRAIGHT, NFX + 1, far=True, base=FH); leg(f, H_STRAIGHT, NHX + 1, far=True, base=FH)
        tail(f, dy=-3, wave=(0, -1, -3)); torso(f, dy=-3, cap=1); head(f, dy=-4, e=EYE_POP, ajar=2)
        leg(f, H_STRAIGHT, NHX + 1, base=FH); leg(f, F_STRAIGHT, NFX, base=FH)
        fx(f, PUFF_L, 30, 0)
    elif k == 1:  # head-shake (still in the hop: no shadow)
        stand(f, hdx=-1, hdy=-1, e=EYE_SQUINT, tw=(0, 1, 2), sh=False)
        fx(f, "W\nW", 0, 10); fx(f, "W\n.\nW", 22, 9); fx(f, "W.\n.W", 6, 9)
    else:
        stand(f, e=EYE_OPEN, legs=(F_REACH, H_MID, F_MID, H_REACH), tw=(0, 0, -1))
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
def wheel(f, th0, ax=10.0, ay=10.0, cx=24.0, teeth=2.3, rim=3):
    """Rasterizes the curled gator: 4 armor shells and 4 hooked steel saw teeth around a steel hub with the (red, angry)
    lens, and (3/4 view) the wheel's thickness: the tread and the far face show as a flat dark rim along the top
    right edge. th0 = turn in degrees (counter-clockwise = rolling left). The light stays top-left in every step:
    one pale block on the upper left, one shadow block on the lower right, flat green between."""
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
                elif tooth and r > 6.3: c = 'W' if lit > -0.2 else 'S'
                elif tooth and r > 5.5: c = 'K'
                elif lit > 0.5 and r > 6.6: c = 'L'
                elif lit < -0.55: c = 'D'
                else: c = 'G'
            elif r > 3.7: c = 'K'
            elif r <= 2.4: c = 'R'
            else: c = 'W' if lit > 0.1 else ('S' if lit > -0.8 else 'N')
            body[x, y] = c
    rimp = {}
    for (x, y), c in body.items():       # the thickness: the silhouette pushed 1..rim px up and to the right
        for d in range(1, rim + 1):
            q = (x + d, y - d)
            if q in body or q in rimp or not (0 <= q[0] < FW and 0 <= q[1] < FH): continue
            rimp[q] = 'N' if c in 'WSN' else 'D'
    allp = dict(rimp); allp.update(body)
    for (x, y), c in allp.items(): px[x, y] = COL[c]
    for (x, y) in list(allp):
        for ddx, ddy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + ddx, y + ddy)
            if q not in allp and 0 <= q[0] < FW and 0 <= q[1] < FH: px[q] = COL['K']
    gx, gy = int(cx - 1), int(cy - 1)
    px[gx, gy] = COL['W']; px[gx + 1, gy + 1] = COL['K']; px[gx + 1, gy] = COL['K']     # glint and pupil of the hub lens
    EYES.append((int(cx - 3), int(cy - 3), int(cx + 4), int(cy + 4), 'red'))
    return f

STEP = 22.5
def spin(k):
    f = frame(); shadow(f, 11, 37); wheel(f, 8 + k * STEP)
    fx(f, (DUST_A, DUST_B, DUST_A, DUST_B)[k], 37 + (k % 2) * 2 + (k // 2), 29)
    return f

def curl(k):
    f = frame()
    g = grid(HEAD)
    if k == 0:    # crouch: belly down, the head ducks, the tail swings under, limbs fold flat. The lens turns red.
        shadow(f, 5, 45)
        leg(f, F_FLAT, NFX + 6, far=True, base=FH); leg(f, H_FLAT, NHX + 8, far=True, base=FH)
        tail(f, dx=-2, dy=5, wave=(0, 1, 3)); torso(f, dx=-1, dy=4); head(f, dx=3, dy=4, e=EYE_ANGRY)
        leg(f, H_FLAT, NHX + 6, base=FH); leg(f, F_FLAT, NFX + 6, base=FH)
    elif k == 1:  # squashed ball: shells close over the top, the snout and the tail tip are still out
        t = grid(TAIL); shadow(f, 4, 44)
        stamp(f, '\n'.join(r[:14] for r in g[4:]), 2, 22)
        stamp(f, '\n'.join(r[7:] for r in t[2:8]), 41, 25)
        wheel(f, -36, ax=12.5, ay=8.8, cx=27.5, teeth=1.8)
    elif k == 2:  # almost round: only the snout tip is still out
        shadow(f, 10, 36)
        stamp(f, '\n'.join(r[:10] for r in g[4:]), 8, 22)
        wheel(f, -22, ax=11.0, ay=9.6, cx=25.5, teeth=2.0)
    else:
        shadow(f, 11, 37); wheel(f, 8 - STEP / 2); fx(f, SPARK_S, 36, 26)
    return f

# ---- dizzy ------------------------------------------------------------------------------------------------------
def dz_head(f, k, x0=3):
    """The upside-down head (see parts.py). Skull and jaw are column-sheared around the hinge (head column 17)."""
    pv = x0 + 17
    sk = frame(); stamp(sk, DZ_SKULL, x0, 21); sk = shear(sk, -0.2, pv)          # snout tip 3 px down, on the ground
    jw = frame(); stamp(jw, DZ_JAW, x0, 15); jw = shear(jw, (0.12, 0.2)[k], pv)  # the jaw hangs open (it flaps)
    ps, pj, pf = sk.load(), jw.load(), f.load()
    for x in range(x0 + 1, x0 + 16):
        top = max((y for y in range(FH) if pj[x, y][3]), default=None); bot = min((y for y in range(12, FH) if ps[x, y][3]), default=None)
        if top is None or bot is None: continue
        for y in range(top + 1, bot): pf[x, y] = COL['K' if x - x0 >= 12 else 'R']
    f.alpha_composite(jw); f.alpha_composite(sk)
    e = EYE_DZ_B if k else EYE_DZ_A; stamp(f, e, x0 + 11, 25); EYES.append((x0 + 11, 25, x0 + 17, 32, 'plain'))
    stamp(f, TONGUE_B if k else TONGUE_A, x0 - 3, 22)

def dizzy(k):
    """Belly-up. The far limbs rise from the far edge of the belly (higher, darker, behind), the near limbs from the
    near edge; the brass hatch lies open to the light between them. Lifted feet: the claws curl and show."""
    f = frame(); shadow(f, 1, 46)
    la, lb = (DZ_LEG_A, DZ_LEG_B) if k == 0 else (DZ_LEG_B, DZ_LEG_A)
    for part, x, y in ((lb, 26, 10 + k), (la, 37, 11 - k)):      # far limbs, behind
        tmp = frame(); stamp(tmp, part, x, y); f.alpha_composite(recolor(tmp))
    stamp(f, DZ_TAIL, 39, 26)
    stamp(f, DZ_TORSO, 22, 21)
    dz_head(f, k)
    stamp(f, la, 22, 13 + (1 - k)); stamp(f, lb, 33, 13 + k)     # near limbs
    return f

# ---- mud poses (no contact shadow: the body is in the mud) --------------------------------------------------------
def lurk(k, e=EYE_OPEN, breathe=0):
    f = frame()
    leg(f, F_TUCK, NFX + 8 - k, far=True, base=FH + 1); leg(f, H_TUCK, NHX + 6 + k, far=True, base=FH + 1)
    tail(f, dy=3, wave=((0, 1, 2), (0, -1, -1))[k]); torso(f, dy=3, breathe=breathe); head(f, dy=2, e=e)
    leg(f, H_TUCK, NHX + 7 + k, base=FH); leg(f, F_TUCK, NFX + 7 - k, base=FH)
    return f

def lurk_sleep(k):
    f = lurk(0, EYE_SHUT, breathe=k)
    fx(f, BUB_L if k else BUB_S, 0, 13 if k else 17)
    return f

def shift(im, dx, dy):
    out = frame(); out.paste(im, (dx, dy)); return out

def submerge(k):
    """The lurk pose sinks (the frame bottom = the body bottom, so the sprite is cut at row 31); bubbles rise.
    The lens turns red: this is the telegraph of the leap."""
    n0 = len(EYES); f = shift(lurk(k, EYE_ANGRY), 0, (3, 7)[k])
    EYES[n0:] = [(a, b + (3, 7)[k], c, min(32, d + (3, 7)[k]), t) for a, b, c, d, t in EYES[n0:]]
    if k == 0: fx(f, BUB_S, 6, 9); fx(f, BUB_S, 31, 8)
    else: fx(f, BUB_L, 5, 11); fx(f, BUB_S, 13, 7); fx(f, BUB_L, 30, 8); fx(f, BUB_S, 37, 14)
    return f

def over(f, g):
    f.alpha_composite(g); return f

def leap(k):
    f = frame()
    if k == 0:   # rising: body nose-up, jaws wide open, all four limbs trailing with the claws curled
        far = frame(); leg(far, F_LIFT, NFX + 2, top=12, far=True); leg(far, H_LIFT, NHX + 1, top=19, far=True, hind=True)
        b = frame(); tail(b, dy=-5, wave=(0, 0, 1)); torso(b, dy=-5)
        over(f, far); over(f, shear(b, 0.45, 36))
        open_head(f, dx=0, dy=-12, up=0.3, down=0.25, e=EYE_ANGRY)
        leg(f, H_LIFT, NHX, top=19, hind=True); leg(f, F_LIFT, NFX + 2, top=13)
    else:        # apex / falling: jaws shut, nose dipping, limbs tucked
        n0 = len(EYES)
        far = frame(); leg(far, F_TUCK, 22, base=FH - 4, far=True); leg(far, H_TUCK, 30, base=FH - 7, far=True)
        b = frame(); tail(b, dy=-2, wave=(0, -1, -2)); torso(b, dy=-2)
        over(f, far); over(f, shear(b, -0.2, 22))
        head(f, dy=1, e=EYE_ANGRY)
        leg(f, H_TUCK, 29, base=FH - 8); leg(f, F_TUCK, 19, base=FH - 5)
        bb = f.getbbox(); s = FH - bb[3]; f = shift(f, 0, s)       # bottom-aligned as every frame
        EYES[n0:] = [(a, b_ + s, c, d + s, t) for a, b_, c, d, t in EYES[n0:]]
    return f

def climb_out():
    f = frame()
    far = frame(); leg(far, F_REACH, NFX, top=FTOP - 8, far=True); leg(far, H_STRAIGHT, NHX + 2, base=FH, far=True)
    b = frame(); tail(b, dy=-1, wave=(0, 0, 1)); torso(b, dy=-2)
    over(f, far); over(f, shear(b, 0.34, 40))
    head(f, dy=-10, e=EYE_OPEN)
    leg(f, H_PUSH, NHX - 1, hind=True); leg(f, F_REACH, NFX + 2, top=FTOP - 7)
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


EYE_LOG = {}
def all_frames():
    A = {}
    def add(key, fns):
        A[key] = []; EYE_LOG[key] = []
        for fn in fns:
            del EYES[:]; A[key].append(fn()); EYE_LOG[key].append(list(EYES))
    add('sleep', [lambda: sleep(0), lambda: sleep(1)])
    add('startle', [lambda k=k: startle(k) for k in range(3)])
    add('crawl', [lambda k=k: crawl(k) for k in range(6)])
    add('open_jaws', [lambda k=k: open_jaws(k) for k in range(2)])
    add('snap', [lambda k=k: snap(k) for k in range(2)])
    add('recover', [lambda k=k: recover(k) for k in range(2)])
    add('curl', [lambda k=k: curl(k) for k in range(4)])
    add('spin', [lambda k=k: spin(k) for k in range(4)])
    add('dizzy', [lambda k=k: dizzy(k) for k in range(2)])
    add('lurk', [lambda k=k: lurk(k) for k in range(2)])
    add('lurk_sleep', [lambda k=k: lurk_sleep(k) for k in range(2)])
    add('submerge', [lambda k=k: submerge(k) for k in range(2)])
    add('leap', [lambda k=k: leap(k) for k in range(2)])
    add('climb_out', [climb_out])
    add('frozen', [lambda: ice(crawl(1))])
    add('overhead_zzz', [lambda k=k: zzz(k) for k in range(3)])
    add('overhead_alert', [alert])
    add('overhead_stars', [lambda k=k: stars(k) for k in range(2)])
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
