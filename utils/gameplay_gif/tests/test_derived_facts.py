"""Facts derived from the real constants and update rules, checked against the sim.

Each expected value is worked out here from the Kotlin numbers (sources.py) and the engine's integration rule
(Body.process: v *= e^(-friction*dt), v += g*dt, clamp, x += v*dt, at fixed steps of 1/150 s), independent of the
sim's code path. If a test fails after a constant changed, the drift test names the constant.
"""
import math

import pytest

from gifkit.scene import Scene
from gifkit.sources import S

PPM = S('PPM')
FRAME = 1 / S('FPS')

FLAT = '\n'.join(['.' * 24] * 12 + ['.M' + '.' * 22, 'X' * 24])


def flat_scene():
    s = Scene('t')
    s.layout(FLAT)
    mm = s.megaman(spawn='M')
    return s, mm


def run_track(s, seconds):
    w, e = s.world, s.world.player
    out = []
    for _ in range(int(round(seconds / FRAME))):
        w.step_frame()
        out.append((w.t, e.body.x, e.body.y, e.body.vx, e.body.vy))
    return out


def jump_apex_tiles(v0, g, k, t_end=None):
    """Height of dv/dt = g - k v from v0, at the apex (or at t_end if it comes first). Tiles, s."""
    vt = g / k
    t_apex = math.log((v0 - vt) / -vt) / k
    t = t_apex if t_end is None else min(t_end, t_apex)
    return (v0 - vt) / k * (1 - math.exp(-k * t)) + vt * t, t_apex


def fall_time_tiles(h, g, k):
    vt = g / k
    lo, hi = 0.0, 5.0
    for _ in range(80):
        mid = (lo + hi) / 2
        fallen = -(vt * mid - vt / k * (1 - math.exp(-k * mid)))
        lo, hi = (mid, hi) if fallen < h else (lo, mid)
    return lo


def test_full_jump_apex_and_air_time():
    s, mm = flat_scene()
    mm.jump(at=0.2)
    track = run_track(s, 2.0)
    ground = track[0][2]
    apex = max(y for _, _, y, _, _ in track)
    k = S('STANDARD_RESISTANCE_Y')
    h, t_up = jump_apex_tiles(S('MM_JUMP_VEL'), S('MM_JUMP_GRAVITY'), k)
    assert (apex - ground) / PPM == pytest.approx(h, abs=0.08)   # about 3.5 tiles
    assert 3.3 < h < 3.7
    t_down = fall_time_tiles(h, S('MM_FALL_GRAVITY'), k)
    airborne = [t for t, _, y, _, _ in track if y > ground + 0.5]
    assert airborne[-1] - airborne[0] == pytest.approx(t_up + t_down, abs=3 * FRAME)


def test_released_jump_stops_rising_at_release():
    s, mm = flat_scene()
    mm.jump(at=0.2, hold=0.1)
    track = run_track(s, 1.5)
    ground = track[0][2]
    apex = max(y for _, _, y, _, _ in track)
    k = S('STANDARD_RESISTANCE_Y')
    h_release, _ = jump_apex_tiles(S('MM_JUMP_VEL'), S('MM_JUMP_GRAVITY'), k, t_end=0.1)
    # the jump end sets vy = 0 (endKeepsFall = false), so the hop peaks at the release height (within a frame)
    assert (apex - ground) / PPM == pytest.approx(h_release, abs=0.45)
    full, _ = jump_apex_tiles(S('MM_JUMP_VEL'), S('MM_JUMP_GRAVITY'), k)
    assert (apex - ground) / PPM < full - 1.0


def test_ground_run_speed_is_the_friction_equilibrium():
    """Each frame the run adds RUN_IMPULSE * frameDelta once (ControllerSystem), then 2 or 3 world steps each
    multiply vx by e^(-(STANDARD_RESISTANCE_X + Block.STANDARD_FRICTION_X) * step). The 2-frame cycle has a fixed
    point below RUN_MAX_SPEED: Mega Man runs at about 4.4 tiles/s on ground, not 6."""
    s, mm = flat_scene()
    mm.run('right', at=0.0, until=3.0)
    track = run_track(s, 2.5)
    impulse = S('MM_RUN_IMPULSE') * FRAME * PPM
    f = S('STANDARD_RESISTANCE_X') + S('BLOCK_FRICTION_X')
    step = S('FIXED_STEP')
    d2, d3 = math.exp(-f * 2 * step), math.exp(-f * 3 * step)
    after2 = impulse * d2 * (1 + d3) / (1 - d2 * d3)
    after3 = impulse * d3 * (1 + d2) / (1 - d2 * d3)
    for _, _, _, vx, _ in track[-6:]:
        assert min(abs(vx - after2), abs(vx - after3)) < 0.005 * vx
    mean = (after2 + after3) / 2
    assert after2 < S('MM_RUN_MAX_SPEED') * PPM and after3 < S('MM_RUN_MAX_SPEED') * PPM
    assert 4.2 < mean / PPM < 4.6


def test_release_stops_at_once():
    s, mm = flat_scene()
    mm.run('right', at=0.0, until=1.0)
    track = run_track(s, 1.2)
    after = [vx for t, _, _, vx, _ in track if t > 1.0 + FRAME]
    assert all(v == 0 for v in after)


def test_egg_fall_time_over_ten_tiles():
    s, _ = flat_scene()
    w = s.world
    h_tiles = 10.0
    w.spawn('MockingByteEgg', {'x': 12 * PPM, 'y': PPM + h_tiles * PPM + 0.25 * PPM})
    t0 = w.t
    for _ in range(200):
        w.step_frame()
        if any(ev[1].startswith('MockingByteEgg: hits a block') for ev in w.events):
            break
    t_hit = [t for t, ev in w.events if ev.startswith('MockingByteEgg: hits a block')][0]
    expected = math.sqrt(2 * h_tiles / -S('EGG_GRAVITY'))   # no friction, no clamp: about 0.94 s
    assert t_hit - t0 == pytest.approx(expected, abs=2 * FRAME)
    w.step_frame()
    assert len(w.of_type('MockingBit')) == 1                 # the egg hatches a MockingBit
    assert len(w.of_type('MockingByteEggShatter')) == S('EGG_PIECES')


def byte_scene():
    s = Scene('t')
    s.layout(FLAT)
    mm = s.megaman(spawn='M')
    s.spawn('MockingByteNest', 4.0, 8.0, rise=3, id='n1', return_positions=[(4 * PPM, 15 * PPM)])
    s.spawn('MockingByte', 4.0, 8.0, nest='n1')
    return s, mm


def state_times(w):
    out = {}
    for t, ev in w.events:
        if ev.startswith('MockingByte: ') and '->' in ev:
            key = ev.split(': ', 1)[1].split(' at ')[0]
            out.setdefault(key, t)
    return out


def test_mocking_byte_state_durations():
    s, _ = byte_scene()
    s.world.run(6.0)
    st = state_times(s.world)
    awaken = st['SLEEP -> AWAKEN']
    assert st['AWAKEN -> LEAVE_NEST'] - awaken == pytest.approx(S('MBY_AWAKEN_DUR'), abs=1.5 * FRAME)
    assert st['LEAVE_NEST -> RISE'] - st['AWAKEN -> LEAVE_NEST'] == pytest.approx(S('MBY_LEAVE_NEST_DUR'),
                                                                                  abs=1.5 * FRAME)
    rise = st['RISE -> HOVER (hover 1)'] - st['LEAVE_NEST -> RISE']
    assert rise <= S('MBY_RISE_DUR') + FRAME
    egg = [t for t, ev in s.world.events if ev == 'MockingByte: drops an egg'][0]
    hover1 = st['RISE -> HOVER (hover 1)']
    assert egg - hover1 == pytest.approx(S('MBY_HOVER_DROP_EGG_TIME'), abs=1.5 * FRAME)
    # the first glide starts after HOVER_DELAY plus the DROP_EGG_COOLDOWN that pauses it: 1.0 s still
    hover2 = st['HOVER -> HOVER (hover 2)']
    assert hover2 - hover1 > S('MBY_HOVER_DELAY') + S('MBY_DROP_EGG_COOLDOWN')


def test_mocking_byte_rise_height_is_nest_rise():
    s, _ = byte_scene()
    s.world.run(6.0)
    ev = [e for _, e in s.world.events if 'RISE -> HOVER (hover 1)' in e][0]
    y = float(ev.split('(')[2].split(',')[1].rstrip(')'))
    start = 8.0 + S('MBY_BODY') / 2 + S('MBY_RISE_START_SHIFT')
    assert y == pytest.approx(start + 3, abs=S('MBY_REACH_EPSILON') + 0.01)


def test_mocking_bit_speed():
    s, _ = flat_scene()
    w = s.world
    w.spawn('MockingBit', {'x': 20 * PPM, 'y': 1.75 * PPM})
    w.step_frame()
    bit = w.of_type('MockingBit')[0]
    x0 = bit.body.cx
    for _ in range(30):
        w.step_frame()
    assert abs(bit.body.cx - x0) / PPM == pytest.approx(S('BIT_SPEED') * 30 * FRAME, rel=0.03)


def test_bullet_moves_at_the_clamp_not_the_trajectory():
    s, mm = flat_scene()
    mm.shoot(at=0.1)
    w = s.world
    for _ in range(12):
        w.step_frame()
    b = w.of_type('Bullet')[0]
    x0 = b.body.cx
    for _ in range(12):
        w.step_frame()
    speed = (b.body.cx - x0) / (12 * FRAME) / PPM
    assert speed == pytest.approx(S('BULLET_CLAMP'), rel=0.02)
    assert S('MM_BULLET_VEL') > S('BULLET_CLAMP')


def test_world_steps_per_frame_alternate_2_and_3():
    from gifkit.physics import StepClock
    c = StepClock(S('FIXED_STEP'), FRAME)
    steps = [c.steps() for _ in range(60)]
    assert sum(steps) == 150
    assert set(steps) == {2, 3}
