"""MockingBit: core/.../entities/enemies/MockingBit.kt.

Spawns centered on its position, flies in a straight line at the target player's center at spawn time with SPEED
(8 tiles/s), facing the sign of its x velocity. ABSTRACT body (0.25 tile): it passes through blocks. Culled after
DEFAULT_CULL_TIME out of the camera.
"""
import math

from .. import physics
from ..assets import Animation, frames
from ..sources import S
from ..world import DrawItem, PLAYGROUND, register
from .common import Enemy


@register('MockingBit')
class MockingBit(Enemy):
    SOURCES = ['BIT_SPEED', 'BIT_BODY', 'BIT_SPRITE', 'BIT_ANIM_SPIN']

    def on_spawn(self):
        ppm = self.ppm
        b = physics.Body(physics.ABSTRACT, 0, 0, S('BIT_BODY') * ppm, S('BIT_BODY') * ppm)
        b.set_center(self.props['x'], self.props['y'])
        b.apply_fric_x = b.apply_fric_y = False
        p = self.world.player.body
        dx, dy = p.cx - b.cx, p.cy - b.cy
        n = math.hypot(dx, dy) or 1.0
        b.vx, b.vy = dx / n * S('BIT_SPEED') * ppm, dy / n * S('BIT_SPEED') * ppm
        self.facing = -1 if b.vx <= 0 else 1
        self.body = b
        self.anim = Animation(frames('Enemies1', 'MockingBit/spin', 2, 1), S('BIT_ANIM_SPIN'))
        self.log(f'hatches, flies at ({p.cx / ppm:.2f}, {p.cy / ppm:.2f})')

    def update(self, dt):
        self.update_damage(dt)

    def draw(self, dt):
        self.anim.update(dt)
        if self.damage_blink:
            return []
        size = S('BIT_SPRITE') * self.ppm
        return [DrawItem(self.anim.current(), (size, size), self.body.cx, self.body.cy, 'center',
                         flip_x=self.facing > 0, priority=(PLAYGROUND, 0))]
