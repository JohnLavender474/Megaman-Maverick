"""CanonHopper: core/.../entities/enemies/CanonHopper.kt (AbstractEnemy, Size.SMALL).

Loop STAND -> HOP -> STAND. STAND: faces the player each frame (by body x), a STAND_DUR timer with a shot at
SHOOT_TIME (an enemy Bullet at center + (0.75 x facing, 0.25), trajectory BULLET_SPEED x facing); at the end
vx, vy = JUMP_X x facing, JUMP_Y and HOP. HOP ends when the feet are on the ground and vy <= 0. Body 1.5 x 1, DYNAMIC,
no friction; gravity GROUND_GRAVITY with the feet on the ground, else GRAVITY; the preProcess zeroes vx when vy <= 0
on the ground. Sprite 2 tiles: STAND bottom center, HOP center. Not frozen here (ENEMY_NO_FREEZE).

Plugin hooks: `on_ground_land()`, `state_after_hop()`, `region(key)`, `feet_accepts(block)`, `pre_step` extras.
"""
from .. import physics
from ..assets import frames
from ..sources import S
from ..world import DrawItem, PLAYGROUND, Timer, register
from .common import Enemy, block_contacts


@register('CanonHopper')
class CanonHopper(Enemy):
    SOURCES = ['CH_STAND_DUR', 'CH_SHOOT_TIME', 'CH_GRAVITY', 'CH_GROUND_GRAVITY', 'CH_BULLET_SPEED', 'CH_JUMP_X',
               'CH_JUMP_Y', 'CH_BODY_W', 'CH_FEET_W', 'CH_SPRITE', 'CH_SHOT_OFFSET', 'CH_LAND_STOPS_X',
               'BULLET_DMG_SMALL', 'BULLET_CLAMP', 'BULLET_SPRITE']
    APPROX = ['ENEMY_SPAWN_CAMERA', 'ENEMY_BODY_BLOCKS']
    BULLET_DAMAGE = None

    def on_spawn(self):
        ppm = self.ppm
        self.BULLET_DAMAGE = S('BULLET_DMG_SMALL')
        b = physics.Body(physics.DYNAMIC, 0, 0, S('CH_BODY_W') * ppm, 1.0 * ppm)
        b.apply_fric_x = b.apply_fric_y = False
        x, y, w, h = self.props['rect']
        b.set_bottom_center(x + w / 2, y)
        self.body = b
        self.state = 'STAND'
        self.stand_timer = Timer(S('CH_STAND_DUR'), marks=[(S('CH_SHOOT_TIME'), self.shoot)])
        self.feet_blocks = []
        self.on_ground = False
        self.head_touching = False
        mm = self.world.player
        self.facing = -1 if mm is not None and mm.body.x < b.x else 1

    def shoot(self):
        ppm, b = self.ppm, self.body
        x, y = b.cx + S('CH_SHOT_OFFSET') * ppm * self.facing, b.cy + 0.25 * ppm
        self.world.spawn('Bullet', {'x': x, 'y': y, 'facing': self.facing, 'owner': self,
                                    'trajectory': (S('CH_BULLET_SPEED') * ppm * self.facing, 0.0)})
        self.log(f'shoots at ({x / ppm:.2f}, {y / ppm:.2f})')

    def jump(self):
        ppm = self.ppm
        self.body.vx, self.body.vy = S('CH_JUMP_X') * ppm * self.facing, S('CH_JUMP_Y') * ppm

    def feet_accepts(self, blk):
        return True

    def pre_step(self, dt):
        b, ppm = self.body, self.ppm
        b.gy = -(S('CH_GROUND_GRAVITY') if self.on_ground else S('CH_GRAVITY')) * ppm
        if self.head_touching and b.vy > 0:
            b.vy = 0.0
        if b.vy <= 0 and self.on_ground:
            b.vx = 0.0

    def after_step(self, dt):
        ppm = self.ppm
        feet, head, _, _ = block_contacts(self, S('CH_FEET_W') * ppm, 0.1 * ppm, S('CH_FEET_W') * ppm, 0.1 * ppm,
                                          accepts=self.feet_accepts)
        self.feet_blocks = feet
        self.on_ground = bool(feet)
        self.head_touching = head

    def state_after_hop(self):
        return 'STAND'

    def update(self, dt):
        self.update_damage(dt)
        mm = self.world.player
        if self.state == 'STAND':
            self.facing = -1 if mm.body.x < self.body.x else 1
            self.stand_timer.update(dt)
            if self.stand_timer.finished():
                self.jump()
                self.set_state('HOP')
                self.stand_timer.reset()
        elif self.state == 'HOP':
            if self.on_ground and self.body.vy <= 0:
                self.set_state(self.state_after_hop())

    def set_state(self, s):
        self.log(f'{self.state} -> {s} at ({self.body.cx / self.ppm:.2f}, {self.body.y / self.ppm:.2f})')
        self.state = s

    def region(self, key):
        return frames('Enemies1', 'CanonHopper/' + key)[0]

    def draw(self, dt):
        if self.damage_blink:
            return []
        size = S('CH_SPRITE') * self.ppm
        b = self.body
        if self.state == 'HOP':
            return [DrawItem(self.region('hop'), (size, size), b.cx, b.cy, 'center', flip_x=self.facing < 0,
                             priority=(PLAYGROUND, 0))]
        return [DrawItem(self.region('stand'), (size, size), b.cx, b.y, 'bottom_center', flip_x=self.facing < 0,
                         priority=(PLAYGROUND, 0))]
