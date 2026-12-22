"""Water and Splash: core/.../entities/special/Water.kt (IWater), world/contacts/rules/WaterRule.kt,
entities/decorations/Splash.kt.

Water is an ABSTRACT body over its Tiled rectangle (props `rect`; `surface` default true). It draws one 1-tile cell
per tile: the top row gets `surface_background` (PLAYGROUND -10), `surface_foreground` (FOREGROUND 10, alpha 0.2) and
`surface_waves_outline` (FOREGROUND 20); the other rows `under` (FOREGROUND 10, alpha 0.2). Mega Man's swim rules are
in megaman.py (he reads every entity with `is_water`).

IWater hooks a plugin may override: `apply_friction(body)` (none for Water), `splash_type()`, `water_rect()`.
`SPLASH_TYPES` maps a type to (atlas or a frame list, region, alpha, priority, size in tiles); a plugin can add one.
"""
import math

from .. import physics
from ..assets import Animation, frames
from ..sources import S
from ..world import DrawItem, Entity, PLAYGROUND, Timer, register

FOREGROUND = 2

# SplashType: (atlas, region, defaultAlpha, (section, priority), defaultSize tiles)
SPLASH_TYPES = {
    'BLUE': ('Environs1', 'Water/Splash_v2', 0.5, (PLAYGROUND, -1), 2.0),
    'WHITE': ('Environs1', 'Water/WhiteSplash', 0.5, (PLAYGROUND, -1), 2.0),
    'TOXIC': ('Environs1', 'Water/ToxicSplash', 0.5, (PLAYGROUND, -1), 2.0),
    'SAND': ('Environs1', 'SandSplash', 1.0, (PLAYGROUND, 10), 2.0),
}


def splash_on_surface(world, splasher, water, type_='BLUE'):
    """Splash.splashOnWaterSurface: one splash per tile of the splasher width, bottom center on the water top."""
    ppm = world.ppm
    n = int(math.ceil(splasher.w / ppm - 1e-9))
    for i in range(n):
        world.spawn('Splash', {'x': splasher.x + ppm / 2 + i * ppm, 'y': water.max_y, 'type': type_})


@register('Splash')
class Splash(Entity):
    """Splash.kt: 1x5 frames of 0.075 s once, destroyed after CULL_TIME."""
    SOURCES = ['SPLASH_CULL_TIME', 'SPLASH_ANIM', 'SPLASH_SIZE', 'SPLASH_PER_TILE']
    APPROX = ['SPLASH_DECOR']

    def on_spawn(self):
        atlas, reg, self.alpha, self.priority, self.size = SPLASH_TYPES[self.props.get('type', 'BLUE')]
        imgs = frames(atlas, reg, 1, 5) if isinstance(atlas, str) else list(atlas)
        self.anim = Animation(imgs, S('SPLASH_ANIM'), False)
        self.timer = Timer(S('SPLASH_CULL_TIME'))

    def update(self, dt):
        self.timer.update(dt)
        if self.timer.finished():
            self.destroy()

    def draw(self, dt):
        self.anim.update(dt)
        size = self.size * self.ppm
        return [DrawItem(self.anim.current(), (size, size), self.props['x'], self.props['y'], 'bottom_center',
                         priority=self.priority, alpha=self.alpha)]


@register('Water')
class Water(Entity):
    """Water.kt."""
    SOURCES = ['WATER_ANIM', 'WATER_UNDER_ALPHA']
    APPROX = ['WATER_SIMPLE', 'SWIM_STROKE']
    is_water = True
    SPLASH = 'BLUE'

    def on_spawn(self):
        x, y, w, h = self.props['rect']
        self.body = physics.Body(physics.ABSTRACT, x, y, w, h)
        self.surface = str(self.props.get('surface', 'true')).lower() != 'false'
        self.anims = None
        from .megaman import Megaman
        self.world.touch(Megaman.WATER_SOURCES)

    def moves(self):
        return False

    # IWater
    def water_rect(self):
        return self.body

    def apply_friction(self, body):
        """IWater friction hook (bayou_terrain.md asks for it; the shipped Water applies none)."""

    def splash_type(self):
        return self.SPLASH

    def splash(self, splasher):
        splash_on_surface(self.world, splasher, self.body, self.splash_type())

    def draw(self, dt):
        if self.anims is None:
            self.anims = {k: Animation(frames('Specials1', 'Water_v2/' + k, 2, 2), S('WATER_ANIM'))
                          for k in ('surface_background', 'surface_foreground', 'surface_waves_outline')}
            self.under = frames('Specials1', 'Water_v2/under')[0]
        for a in self.anims.values():
            a.update(dt)
        ppm, b = self.ppm, self.body
        cols, rows = int(round(b.w / ppm)), int(round(b.h / ppm))
        out = []
        for cx in range(cols):
            for cy in range(rows):
                x, y = b.x + cx * ppm + ppm / 2, b.y + cy * ppm
                if self.surface and cy == rows - 1:
                    out.append(DrawItem(self.anims['surface_background'].current(), (ppm, ppm), x, y,
                                        priority=(PLAYGROUND, -10)))
                    out.append(DrawItem(self.anims['surface_foreground'].current(), (ppm, ppm), x, y,
                                        priority=(FOREGROUND, 10), alpha=S('WATER_UNDER_ALPHA')))
                    out.append(DrawItem(self.anims['surface_waves_outline'].current(), (ppm, ppm), x, y,
                                        priority=(FOREGROUND, 20)))
                else:
                    out.append(DrawItem(self.under, (ppm, ppm), x, y, priority=(FOREGROUND, 10),
                                        alpha=S('WATER_UNDER_ALPHA')))
        return out
