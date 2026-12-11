"""MockingByte: core/.../entities/enemies/MockingByte.kt, ported state for state.

SLEEP -> AWAKEN (a player body overlaps the AWAKEN_RADIUS circle) -> LEAVE_NEST -> RISE (to nest.rise above, eased
1..8 tiles/s, or RISE_DUR) -> HOVER x3 (HOVER_DELAY still, the egg at 0.1 s of the 1st delay + DROP_EGG_COOLDOWN, then
an eased 4..12 tiles/s glide to where the player center was) -> DIVE (DIVE_DELAY aim, then 12 tiles/s straight at the
player center) -> after DIVE_OUT_OF_BOUNDS_DUR off camera: the free nest nearest the player -> RETURN_TO_NEST (from that
nest's return position nearest the player, eased glide to the nest point) -> FALL_ASLEEP -> SLEEP.

Spawn props: `rect` (Tiled rectangle in room px, y up), `nest` (the nest id). Not culled out of camera.
"""
import math

from .. import physics
from ..assets import Animation, Animator, frames
from ..sources import S
from ..world import DrawItem, PLAYGROUND, Timer, facing_toward, register
from .common import Enemy

ATLAS = 'Enemies1'
NEST_STATES = ('SLEEP', 'AWAKEN', 'ENTER_NEST', 'LEAVE_NEST', 'FALL_ASLEEP')


@register('MockingByte')
class MockingByte(Enemy):
    SOURCES = ['MBY_MAX_SPAWNED', 'MBY_AWAKEN_DUR', 'MBY_AWAKEN_RADIUS', 'MBY_FALL_ASLEEP_DUR', 'MBY_LEAVE_NEST_DUR',
               'MBY_ENTER_NEST_DUR', 'MBY_RISE_DUR', 'MBY_MIN_RISE_SPEED', 'MBY_MAX_RISE_SPEED', 'MBY_HOVER_DELAY',
               'MBY_HOVER_MIN_SPEED', 'MBY_HOVER_MAX_SPEED', 'MBY_HOVER_DROP_EGG_INDEX', 'MBY_HOVER_DROP_EGG_TIME',
               'MBY_HOVER_TIMES_BEFORE_DIVE', 'MBY_DROP_EGG_COOLDOWN', 'MBY_DIVE_DELAY', 'MBY_DIVE_SPEED',
               'MBY_DIVE_OUT_OF_BOUNDS_DUR', 'MBY_BODY', 'MBY_SPRITE', 'MBY_SPRITE_FLY_OFFSET', 'MBY_RISE_START_SHIFT',
               'MBY_REACH_EPSILON', 'MBY_EGG_SPAWN_OFFSET', 'MBY_ANIM_AWAKEN', 'MBY_ANIM_FALL_ASLEEP',
               'MBY_ANIM_LEAVE_NEST', 'MBY_ANIM_RETURN', 'MBY_ANIM_RISE', 'MBY_ANIM_HOVER']
    APPROX = ['ENEMY_SPAWN_CAMERA', 'BYTE_SORT_INT']
    culls_out_of_camera = False   # onSpawn puts CULL_OUT_OF_BOUNDS = false

    def can_spawn(self):
        return len(self.world.of_type('MockingByte')) < S('MBY_MAX_SPAWNED')

    def on_spawn(self):
        ppm = self.ppm
        self.body = physics.Body(physics.ABSTRACT, 0, 0, S('MBY_BODY') * ppm, S('MBY_BODY') * ppm)
        self.body.apply_fric_x = self.body.apply_fric_y = False
        x, y, w, h = self.props['rect']
        self.body.set_bottom_center(x + w / 2, y)
        self.state = 'SLEEP'
        self.state_timers = {'RISE': Timer(S('MBY_RISE_DUR')), 'AWAKEN': Timer(S('MBY_AWAKEN_DUR')),
                             'FALL_ASLEEP': Timer(S('MBY_FALL_ASLEEP_DUR')),
                             'LEAVE_NEST': Timer(S('MBY_LEAVE_NEST_DUR')),
                             'ENTER_NEST': Timer(S('MBY_ENTER_NEST_DUR'))}
        self.hover_delay = Timer(S('MBY_HOVER_DELAY'), marks=[(S('MBY_HOVER_DROP_EGG_TIME'), self._egg_mark)])
        self.drop_egg_cooldown = Timer(S('MBY_DROP_EGG_COOLDOWN')).set_to_end()
        self.dive_delay = Timer(S('MBY_DIVE_DELAY'))
        self.dive_oob = Timer(S('MBY_DIVE_OUT_OF_BOUNDS_DUR'))
        self.start = (0.0, 0.0)
        self.target = (0.0, 0.0)
        self.nest_id = self.props['nest']
        nest = self.get_nest()
        if nest is not None:
            nest.owner = self
        self.facing = -1
        self.hover_times = 0
        self.animator = None
        self.log('spawned')

    # ---- helpers ----
    def player(self):
        return self.world.player

    def get_nest(self):
        for n in self.world.of_type('MockingByteNest'):
            if n.id == self.nest_id:
                return n
        return None

    def center(self):
        return self.body.cx, self.body.cy

    def _smooth_speed(self, lo, hi):
        """getSmoothSpeedByMidpointDist."""
        mx, my = (self.start[0] + self.target[0]) / 2, (self.start[1] + self.target[1]) / 2
        max_d = math.dist(self.target, (mx, my))
        if max_d == 0:
            scalar = 0.5
        else:
            scalar = (max_d - math.dist(self.center(), (mx, my))) / max_d
            if scalar < 0:
                scalar = 0.5
        return lo + (hi - lo) * scalar

    def _set_velocity_to_target(self, speed):
        dx, dy = self.target[0] - self.start[0], self.target[1] - self.start[1]
        n = math.hypot(dx, dy)
        if n == 0:
            self.body.vx = self.body.vy = 0.0
        else:
            self.body.vx, self.body.vy = dx / n * speed * self.ppm, dy / n * speed * self.ppm

    def _egg_mark(self):
        if self.hover_times == S('MBY_HOVER_DROP_EGG_INDEX'):
            self._drop_egg()

    def _drop_egg(self):
        self.drop_egg_cooldown.reset()
        x, y = self.body.cx, self.body.cy + S('MBY_EGG_SPAWN_OFFSET') * self.ppm
        self.world.spawn('MockingByteEgg', {'x': x, 'y': y, 'owner': self})
        self.log('drops an egg')

    # ---- state machine ----
    def next(self):
        s, prev = self.state, self.state
        if s == 'SLEEP':
            s = 'AWAKEN'
        elif s == 'AWAKEN':
            s = 'LEAVE_NEST'
        elif s == 'LEAVE_NEST':
            s = 'RISE'
        elif s == 'RISE':
            s = 'HOVER'
        elif s == 'HOVER':
            s = 'DIVE' if self.hover_times >= S('MBY_HOVER_TIMES_BEFORE_DIVE') else 'HOVER'
        elif s == 'DIVE':
            s = 'RETURN_TO_NEST' if self.get_nest() is not None else 'HOVER'
        elif s == 'RETURN_TO_NEST':
            s = 'FALL_ASLEEP'
        elif s == 'FALL_ASLEEP':
            s = 'SLEEP'
        self.state = s
        self._on_change(s, prev)

    def _on_change(self, cur, prev):
        ppm = self.ppm
        if cur in self.state_timers:
            self.state_timers[cur].reset()
        if cur == 'RISE':
            self.body.y += S('MBY_RISE_START_SHIFT') * ppm
            self.start = self.center()
            nest = self.get_nest()
            rise = nest.rise if nest is not None else 4.0
            self.target = (self.start[0], self.start[1] + rise * ppm)
        elif cur == 'HOVER':
            self.hover_times += 1
            self.hover_delay.reset()
        elif cur == 'DIVE':
            self.hover_times = 0
            self.dive_delay.reset()
            self.dive_oob.reset()
            self.body.vx = self.body.vy = 0.0
        elif cur == 'RETURN_TO_NEST':
            nest = self.get_nest()
            nest.owner = self
            pc = (self.player().body.cx, self.player().body.cy)
            ret = sorted(nest.return_positions, key=lambda p: (p[0] - pc[0]) ** 2 + (p[1] - pc[1]) ** 2)
            self.start = ret[0]
            self.body.set_center(*self.start)
            self.target = nest.position
            self.body.vx = self.body.vy = 0.0
        if prev == 'LEAVE_NEST':
            nest = self.get_nest()
            if nest is not None and nest.owner is self:
                nest.owner = None
        extra = f' (hover {self.hover_times})' if cur == 'HOVER' else ''
        self.log(f'{prev} -> {cur}{extra} at ({self.body.cx / ppm:.2f}, {self.body.cy / ppm:.2f})')

    def _find_new_nest(self):
        pc = (self.player().body.cx, self.player().body.cy)
        nests = [n for n in self.world.of_type('MockingByteNest') if n.owner is None or n.owner is self]
        if not nests:
            return False
        nests.sort(key=lambda n: (n.position[0] - pc[0]) ** 2 + (n.position[1] - pc[1]) ** 2)
        self.nest_id = nests[0].id
        return True

    def update(self, dt):
        self.update_damage(dt)
        ppm = self.ppm
        timer = self.state_timers.get(self.state)
        if timer is not None:
            timer.update(dt)
            if timer.finished():
                self.next()
        nest = self.get_nest()
        if nest is not None:
            if self.state in NEST_STATES:
                nest.owner = self
                nest.hidden = True
            else:
                nest.hidden = False
        s = self.state
        if s in NEST_STATES:
            self.facing = -1
            self.body.vx = self.body.vy = 0.0
            if nest is None:
                self.next()
                return
            self.body.set_bottom_center(*nest.position)
            if s == 'SLEEP':
                r = S('MBY_AWAKEN_RADIUS') * ppm
                if self.player().body.overlaps_circle(self.body.cx, self.body.cy, r):
                    self.next()
        elif s in ('RISE', 'HOVER', 'RETURN_TO_NEST'):
            self.facing = facing_toward(self.body, self.player().body)
            if s == 'HOVER':
                self.drop_egg_cooldown.update(dt)
                if not self.drop_egg_cooldown.finished():
                    self.body.vx = self.body.vy = 0.0
                    return
                self.hover_delay.update(dt)
                if not self.hover_delay.finished():
                    self.body.vx = self.body.vy = 0.0
                    return
                if self.hover_delay.just:
                    self.start = self.center()
                    self.target = (self.player().body.cx, self.player().body.cy)
            if s == 'RISE':
                lo, hi = S('MBY_MIN_RISE_SPEED'), S('MBY_MAX_RISE_SPEED')
            else:
                lo, hi = S('MBY_HOVER_MIN_SPEED'), S('MBY_HOVER_MAX_SPEED')
            self._set_velocity_to_target(self._smooth_speed(lo, hi))
            eps = S('MBY_REACH_EPSILON') * ppm
            if abs(self.body.cx - self.target[0]) <= eps and abs(self.body.cy - self.target[1]) <= eps:
                self.next()
        elif s == 'DIVE':
            self.dive_delay.update(dt)
            if not self.dive_delay.finished():
                self.body.vx = self.body.vy = 0.0
                self.facing = facing_toward(self.body, self.player().body)
                return
            if self.dive_delay.just:
                self.start = self.center()
                self.target = (self.player().body.cx, self.player().body.cy)
            self._set_velocity_to_target(S('MBY_DIVE_SPEED'))
            self.facing = 1 if self.body.vx > 0 else -1
            if not self.world.camera.overlaps(self.body):
                self.dive_oob.update(dt)
                if self.dive_oob.finished():
                    old = self.get_nest()
                    if self._find_new_nest():
                        if old is not None and old.owner is self:
                            old.owner = None
                        self.get_nest().owner = self
                    self.next()

    def on_destroy(self):
        nest = self.get_nest()
        if nest is not None and nest.owner is self:
            nest.owner = None
            nest.hidden = False

    # ---- sprite ----
    def _animations(self):
        def a(key, rows=1, cols=1, dur=1.0, loop=True):
            return Animation(frames(ATLAS, 'MockingByte/' + key, rows, cols), dur, loop)
        return Animator({
            'sleep': a('sleep'), 'awaken': a('awaken', 2, 2, 0.1, False),
            'fall_asleep': a('fall_asleep', 3, 1, 0.1, False), 'leave_nest': a('leave_nest', 2, 1, 0.1, False),
            'enter_nest': a('enter_nest', 2, 1, 0.1, False), 'return_to_nest': a('return_to_nest', 2, 1, 0.1),
            'rise': a('rise', 2, 1, 0.1), 'hover': a('hover', 2, 1, 0.1), 'dive1': a('dive1'), 'dive2': a('dive2')})

    def draw(self, dt):
        if self.animator is None:
            self.animator = self._animations()
        if self.state == 'DIVE':
            key = 'dive1' if not self.dive_delay.finished() else 'dive2'
        else:
            key = self.state.lower()
        img = self.animator.animate(key, dt)
        if self.damage_blink:
            return []
        ppm = self.ppm
        y = self.body.y
        if self.state not in NEST_STATES:
            y += S('MBY_SPRITE_FLY_OFFSET') * ppm
        rot = 0.0
        if self.state == 'DIVE' and self.dive_delay.finished():
            rot = math.degrees(math.atan2(self.body.vy, self.body.vx)) - 90.0
        size = S('MBY_SPRITE') * ppm
        return [DrawItem(img, (size, size), self.body.cx, y, 'bottom_center', flip_x=self.facing > 0,
                         rotation=rot, priority=(PLAYGROUND, 4))]
