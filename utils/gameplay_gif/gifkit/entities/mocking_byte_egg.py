"""MockingByteEgg and MockingByteEggShatter: core/.../entities/projectiles/MockingByteEgg.kt.

The egg (0.5 tile ABSTRACT body, gravity -22.5 tiles/s^2, no friction, no clamp) falls from where the byte drops it.
When its body overlaps a block that is not one-way (hitBlock; CollideDownOnlyBlock has NO_PROJECTILE_COLLISION), or
when it hurts a player (onDamageInflictedTo), it explodes: a MockingBit at the egg's bottom center and 5 shatter
pieces at its center with the IMPULSES of MockingByteEggShatter and the same gravity.
"""
from .. import physics
from ..assets import region
from ..sources import S
from ..world import DrawItem, Entity, PLAYGROUND, register

IMPULSES = [(-2.0, 0.5), (-1.0, 1.0), (0.0, 2.0), (1.0, 1.0), (2.0, 0.5)]


@register('MockingByteEgg')
class MockingByteEgg(Entity):
    SOURCES = ['EGG_GRAVITY', 'EGG_BODY', 'EGG_SPRITE', 'EGG_PIECES', 'EGG_PIECE_IMPULSES', 'EGG_PIECE_GRAVITY',
               'EGG_ONE_WAY_PASS']
    is_damager = True
    culls_out_of_camera = True

    def on_spawn(self):
        ppm = self.ppm
        b = physics.Body(physics.ABSTRACT, 0, 0, S('EGG_BODY') * ppm, S('EGG_BODY') * ppm)
        b.set_center(self.props['x'], self.props['y'])
        b.gy = S('EGG_GRAVITY') * ppm
        b.apply_fric_x = b.apply_fric_y = False
        self.body = b

    def after_step(self, dt):
        for blk in self.world.blocks:
            if not blk.one_way and blk.body.overlaps(self.body):
                self.log(f'hits a block at ({self.body.cx / self.ppm:.2f}, {self.body.y / self.ppm:.2f})')
                self.explode()
                return

    def on_damage_inflicted(self, player):
        self.explode()

    def explode(self):
        if self.dead:
            return
        b = self.body
        self.world.spawn('MockingBit', {'x': b.cx, 'y': b.y})
        for i in range(1, int(S('EGG_PIECES')) + 1):
            self.world.spawn('MockingByteEggShatter', {'x': b.cx, 'y': b.cy, 'index': i})
        self.destroy()

    def draw(self, dt):
        size = S('EGG_SPRITE') * self.ppm
        return [DrawItem(region('Projectiles1', 'MockingByteEgg/whole'), (size, size), self.body.cx, self.body.cy,
                         'center', priority=(PLAYGROUND, 5))]


@register('MockingByteEggShatter')
class MockingByteEggShatter(Entity):
    SOURCES = ['EGG_PIECE_IMPULSES', 'EGG_PIECE_GRAVITY']
    culls_out_of_camera = True
    CULL_TIME = 0.0

    def on_spawn(self):
        ppm = self.ppm
        b = physics.Body(physics.ABSTRACT, 0, 0, 0.25 * ppm, 0.25 * ppm)
        b.set_center(self.props['x'], self.props['y'])
        b.apply_fric_x = b.apply_fric_y = False
        b.gy = S('EGG_PIECE_GRAVITY') * ppm
        ix, iy = IMPULSES[self.props['index'] - 1]
        b.vx, b.vy = ix * ppm, iy * ppm
        self.body = b

    def draw(self, dt):
        size = S('EGG_SPRITE') * self.ppm
        img = region('Projectiles1', f'MockingByteEgg/pieces/{self.props["index"]}')
        return [DrawItem(img, (size, size), self.body.cx, self.body.cy, 'center', priority=(PLAYGROUND, 10))]
