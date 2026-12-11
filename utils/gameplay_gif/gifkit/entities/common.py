"""Shared enemy health, the buster shot and the death puff.

Kotlin sources:
- core/.../entities/contracts/AbstractEnemy.kt, AbstractHealthEntity.kt (30 hp, 0.1 s damage time with blink,
  disintegrate on death, cull out of camera after DEFAULT_CULL_TIME);
- damage/StandardDamageNegotiator.kt (a Bullet does 5 to a Size.MEDIUM enemy);
- entities/projectiles/Bullet.kt (body 0.5 x 0.35, clamp 10 tiles/s, sprite 2 tiles, region Bullet/default);
- entities/explosions/Disintegration.kt (0.275 s, 1x3 frames of 0.005 s, 1 tile).
"""
from .. import physics
from ..assets import Animation, frames, region
from ..sources import S
from ..world import DrawItem, Entity, PLAYGROUND, Timer, register


class Enemy(Entity):
    """AbstractEnemy: health, damage blink, death puff."""
    is_enemy = True
    is_damager = True
    culls_out_of_camera = True
    BASE_SOURCES = ['MAX_HEALTH', 'ENEMY_DMG_DURATION', 'ENEMY_CULL_TIME', 'DISINTEGRATION_DUR',
                    'DISINTEGRATION_ANIM', 'DISINTEGRATION_SIZE', 'BULLET_DMG_MEDIUM']
    BASE_APPROX = ['DAMAGE_SIMPLE', 'ENEMY_NO_FREEZE', 'NO_ITEM_DROPS']

    def __init__(self, world, props=None):
        super().__init__(world, props)
        self.hp = S('MAX_HEALTH')
        self.dmg_timer = Timer(S('ENEMY_DMG_DURATION')).set_to_end()
        world.touch(self.BASE_SOURCES, self.BASE_APPROX)

    def can_be_damaged(self):
        return self.dmg_timer.finished()

    def take_damage(self, amount, by=None):
        if not self.can_be_damaged():
            return False
        self.hp -= amount
        self.dmg_timer.reset()
        if self.hp <= 0:
            self.log('destroyed')
            self.world.spawn('Disintegration', {'x': self.body.cx, 'y': self.body.cy})
            self.destroy()
        return True

    def update_damage(self, dt):
        self.dmg_timer.update(dt)

    @property
    def damage_blink(self):
        # AbstractHealthEntity blinks the sprite during the damage time
        return not self.dmg_timer.finished() and int(self.dmg_timer.time / 0.05) % 2 == 0


@register('Bullet')
class Bullet(Entity):
    """Bullet.kt (uncharged buster shot)."""
    SOURCES = ['MM_BULLET_VEL', 'BULLET_CLAMP', 'BULLET_BODY', 'BULLET_SPRITE']
    APPROX = ['BUSTER_UNCHARGED']
    culls_out_of_camera = True
    CULL_TIME = 0.0

    def on_spawn(self):
        ppm = self.ppm
        b = physics.Body(physics.ABSTRACT, 0, 0, S('BULLET_BODY') * ppm, 0.35 * ppm)
        b.set_center(self.props['x'], self.props['y'])
        b.apply_fric_x = b.apply_fric_y = False
        b.clamp_x = b.clamp_y = S('BULLET_CLAMP') * ppm
        self.facing = self.props['facing']
        b.vx = S('MM_BULLET_VEL') * ppm * self.facing
        self.body = b

    def after_step(self, dt):
        for e in self.world.entities:
            if e.is_enemy and not e.dead and e.body is not None and e.body.overlaps(self.body):
                if e.take_damage(S('BULLET_DMG_MEDIUM'), self):
                    e.log(f'hit by buster, hp={e.hp}')
                self.destroy()
                return
        for blk in self.world.blocks:
            if not blk.one_way and blk.body.overlaps(self.body):
                self.destroy()
                return

    def draw(self, dt):
        size = S('BULLET_SPRITE') * self.ppm
        return [DrawItem(region('Projectiles1', 'Bullet/default'), (size, size), self.body.cx, self.body.cy,
                         'center', flip_x=self.facing < 0, priority=(PLAYGROUND, 10))]


@register('Disintegration')
class Disintegration(Entity):
    """Disintegration.kt: the death puff of an enemy."""
    SOURCES = ['DISINTEGRATION_DUR', 'DISINTEGRATION_ANIM', 'DISINTEGRATION_SIZE']

    def on_spawn(self):
        self.timer = Timer(S('DISINTEGRATION_DUR'))
        self.anim = Animation(frames('Explosions1', 'Disintegration', 1, 3), S('DISINTEGRATION_ANIM'), True)

    def update(self, dt):
        self.timer.update(dt)
        if self.timer.finished():
            self.destroy()

    def draw(self, dt):
        self.anim.update(dt)
        size = S('DISINTEGRATION_SIZE') * self.ppm
        return [DrawItem(self.anim.current(), (size, size), self.props['x'], self.props['y'], 'center',
                         priority=(PLAYGROUND, 10))]


@register('StaticSprite')
class StaticSprite(Entity):
    """An entity of the map with no port: one still frame (SPRITE_FIRST_FRAME_STATIC).

    props: atlas, region, size (tiles), x, y (anchor in game px), anchor, rows, cols."""
    APPROX = ['SPRITE_FIRST_FRAME_STATIC']

    def draw(self, dt):
        p = self.props
        img = frames(p['atlas'], p['region'], p.get('rows', 1), p.get('cols', 1))[0]
        sw, sh = p['size'] if isinstance(p['size'], tuple) else (p['size'], p['size'])
        return [DrawItem(img, (sw * self.ppm, sh * self.ppm), p['x'], p['y'], p.get('anchor', 'bottom_center'),
                         flip_x=p.get('flip', False), priority=(PLAYGROUND, 2))]
