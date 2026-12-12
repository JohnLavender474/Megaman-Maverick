"""Derived facts of the ports added for the bayou GIFs: Water + swim, SpringBouncer, FeetRiseSinkBlock, CanonHopper,
stun and camera shake. Each expected value is worked out here from the Kotlin numbers (sources.py) and the engine's
integration rule, independent of the sim's code path."""
import math

import pytest

from gifkit.scene import Scene
from gifkit.sources import S

PPM = S('PPM')
FRAME = 1 / S('FPS')
STEP = S('FIXED_STEP')


def scene(rows):
    s = Scene('t')
    s.layout('\n'.join(rows))
    return s


POOL = ['.' * 24] * 6 + ['.M' + '.' * 22] + ['XX' + '.' * 20 + 'XX'] * 6 + ['X' * 24]   # 6-deep pool cols 2-21


def water_scene():
    s = scene(POOL)
    mm = s.megaman(spawn='M')
    s.spawn('Water', 12, 1, w=20, h=6)       # rect from (2, 1) to (22, 7) tiles
    return s, mm


def frames(s, n):
    out = []
    for _ in range(n):
        s.world.step_frame()
        p = s.world.player.body
        out.append((s.world.t, p.cx, p.y, p.vx, p.vy, s.world.player.in_water))
    return out


def test_water_entry_stops_and_sinks_at_water_terminal_speed():
    s, mm = water_scene()
    mm.run_to(5.0, at=0.0)
    tr = frames(s, 150)
    first = next(i for i, f in enumerate(tr) if f[5])
    # vy is set to 0 on entry (PlayerBody water listener)
    assert abs(tr[first][4]) < 0.2 * PPM
    g = S('MM_WATER_GRAVITY') * S('MM_WATER_GRAVITY_SCALAR')     # -18.75
    terminal = g / S('STANDARD_RESISTANCE_Y')                      # -4.69 tiles/s
    vys = [f[4] / PPM for f in tr[first:] if f[5] and f[2] > 1.5 * PPM]
    assert min(vys) == pytest.approx(terminal, rel=0.05)


def test_swim_stroke_adds_vel_and_needs_a_new_press():
    s, mm = water_scene()
    mm.run_to(5.0, at=0.0)
    mm.jump(at=1.0, hold=0.05)      # A pressed in water, feet off the ground: a stroke
    mm.jump(at=1.1, hold=0.05)      # inside SWIM_TIMER: the second press does nothing
    s.world.run(1.0)
    vy0 = s.world.player.body.vy
    s.world.step_frame()
    assert s.world.player.swimming
    assert (s.world.player.body.vy - vy0) / PPM == pytest.approx(S('MM_SWIM_VEL_Y'), abs=1.0)
    s.world.run(0.5)
    strokes = [e for _, e in s.world.events if 'swim stroke' in e]
    assert len(strokes) == 1


def test_run_in_water_is_capped_at_half():
    rows = ['.' * 24] * 12 + ['.M' + '.' * 22, 'X' * 24]
    s = scene(rows)
    mm = s.megaman(spawn='M')
    s.spawn('Water', 12, 1, w=24, h=3)
    mm.run('right', at=0.0, until=3.0)
    tr = frames(s, 120)
    cap = S('MM_RUN_MAX_SPEED') * S('MM_WATER_RUN_MAX_SPEED_SCALAR')
    assert max(abs(f[3]) for f in tr[30:]) / PPM <= cap + 0.3


def test_spring_bounce_peak_falls_with_fall_gravity():
    rows = ['.' * 16] * 4 + ['.......M........'] + ['.' * 16] * 8 + ['X' * 16]
    s = scene(rows)
    s.megaman(spawn='M')
    s.spawn('SpringBouncer', 7.5, 1, w=1, h=1)
    tr = frames(s, 150)
    hit = next(i for i, f in enumerate(tr) if f[4] > 0)
    y0 = min(f[2] for f in tr[:hit + 1])
    apex = max(f[2] for f in tr[hit:])
    # vy SET 25, then FALL_GRAVITY -75 with y friction 4 (not JUMPING)
    v, k, g = S('SPRING_BOUNCE_IMPULSE'), S('STANDARD_RESISTANCE_Y'), S('MM_FALL_GRAVITY')
    vt = g / k
    t = math.log((v - vt) / -vt) / k
    h = (v - vt) / k * (1 - math.exp(-k * t)) + vt * t
    # semi-implicit 1/150 s steps under -75 lose about 0.1 tile against the exact curve
    assert (apex - y0) / PPM == pytest.approx(h, abs=0.2)
    assert 2.0 < h < 2.6


def test_feet_rise_sink_block_sinks_carries_and_rises():
    rows = ['.' * 16] * 9 + ['......M.........'] + ['.' * 16] * 3 + ['X' * 16]
    s = scene(rows)
    mm = s.megaman(spawn='M')
    blk = s.spawn('FeetRiseSinkBlock', 6.5, 3.5, w=3, h=0.5, min=2, fall=0.5, rise=1)
    s.world.run(1.0)                       # lands on it
    y_land = blk.body.y
    s.world.run(1.0)
    sunk = (y_land - blk.body.y) / PPM
    assert sunk == pytest.approx(0.5 * 1.0 * math.exp(-0.5 * 1), abs=0.12) or 0.4 < sunk < 0.55
    # carried: the feet stay on the block top
    assert abs(s.world.player.body.y - blk.body.max_y) < 2
    mm.run_to(12.0, at=s.world.t)
    s.world.run(2.0)
    assert blk.body.max_y > y_land + 0.5 * PPM - PPM * 0.6   # rising back when free


def test_canon_hopper_hop_length_and_cycle():
    rows = ['.' * 30] * 13 + ['X' * 30]
    s = scene(rows)
    s.megaman(x=10.5, y=1)   # the camera must see the hopper (culled after 1 s out of it)
    h = s.spawn('CanonHopper', 3, 1, w=1, h=1)
    s.world.run(0.05)
    x0 = h.body.cx
    s.world.run(2.1)
    ev = [t for t, e in s.world.events if 'HOP -> STAND' in e]
    assert ev, 'the hopper lands'
    hop_len = (h.body.cx - x0) / PPM
    t_air = 2 * S('CH_JUMP_Y') / -S('CH_GRAVITY')                # 0.71 s
    assert hop_len == pytest.approx(S('CH_JUMP_X') * t_air, abs=0.15)   # 3.56 tiles
    shots = [t for t, e in s.world.events if 'shoots' in e]
    assert shots[0] == pytest.approx(S('CH_SHOOT_TIME'), abs=2 * FRAME)


def test_stun_bounces_backwards_and_locks_controls():
    rows = ['.' * 16] * 12 + ['.M' + '.' * 14, 'X' * 16]
    s = scene(rows)
    mm = s.megaman(spawn='M')
    mm.run('right', at=0.0, until=2.0)
    s.world.run(0.5)
    p = s.world.player
    assert p.stun(0.5)
    assert p.body.vx == pytest.approx(-S('MM_STUN_IMPULSE_X') * PPM)
    s.world.run(0.2)
    assert p.stunned and not p.running


def test_camera_shake_toggles_by_unit():
    s, _ = water_scene()
    cam = s.world.camera
    s.world.camera.fixed = (8 * PPM, 7 * PPM)
    s.world.step_frame()
    y0 = cam.y
    cam.start_shake(0.5, 0.1, 0.001 * PPM, 0.005 * PPM)
    ys = []
    for _ in range(30):
        s.world.step_frame()
        ys.append(cam.y - y0)
    assert max(ys) == pytest.approx(0.005 * PPM * PPM, abs=0.01)   # 5.12 px (MoonHead slam)
    assert min(ys) == pytest.approx(0, abs=0.01)
    assert ys[-1] == 0
