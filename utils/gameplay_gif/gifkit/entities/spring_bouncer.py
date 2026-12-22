"""SpringBouncer: core/.../entities/special/SpringBouncer.kt + world/contacts/rules/BouncerRule.kt.

A STATIC body over its Tiled rectangle (`rect`), direction UP only here. It is not a block: the BOUNCER fixture
alters the velocity of a body that starts to touch it (BEGIN): vy SET to BOUNCE_IMPULSE (x2 while UP is held, then
Mega Man's CLAMP_Y cuts it), vx ADD 0; then the feet RUNNABLE ends the swim and sets A to air dash. Each 1-tile cell
plays `bounce` (1x5 x 0.05 s, looping) while a BOUNCE_DUR timer of a bounce over it runs, else `still`.

Plugins override `should_bounce(player)` (a filter), `bounce_vy(player)` and the art (`frames_still`,
`frames_bounce`, `sprite_size`, `draw`).
"""
from .. import physics
from ..assets import Animation, frames
from ..sources import S
from ..world import DrawItem, Entity, PLAYGROUND, Timer, register


@register('SpringBouncer')
class SpringBouncer(Entity):
    SOURCES = ['SPRING_BOUNCE_DUR', 'SPRING_BOUNCE_IMPULSE', 'SPRING_UP_X2', 'SPRING_ANIM', 'BOUNCER_RULE_BEGIN',
               'BOUNCE_ENDS_SWIM', 'MM_CLAMP_Y']
    APPROX = ['BOUNCER_SIMPLE']

    def on_spawn(self):
        x, y, w, h = self.props['rect']
        self.body = physics.Body(physics.STATIC, x, y, w, h)
        self.touching = False
        self.bounces = []        # Timer per bounce
        self.anims = None

    def moves(self):
        return False

    def contact_rect(self, mm):
        """BODY, FEET, HEAD, SIDE of the player: the body plus the feet fixture below it."""
        b = mm.body
        return physics.Rect(b.x, b.y - 0.125 * self.ppm, b.w, b.h + 0.25 * self.ppm)

    def should_bounce(self, mm):
        return True

    def bounce_vy(self, mm):
        vy = S('SPRING_BOUNCE_IMPULSE') * self.ppm
        if mm.pressed('up'):
            vy *= S('SPRING_UP_X2')
        return vy

    def after_step(self, dt):
        mm = self.world.player
        if mm is None:
            return
        now = self.contact_rect(mm).overlaps(self.body)
        if now and not self.touching and self.should_bounce(mm):
            mm.bounce(self.bounce_vy(mm), self)
            self.bounces.append(Timer(S('SPRING_BOUNCE_DUR')))
            self.on_bounce(mm)
        self.touching = now

    def on_bounce(self, mm):
        pass

    def update(self, dt):
        for t in self.bounces:
            t.update(dt)
        self.bounces = [t for t in self.bounces if not t.finished()]

    def draw(self, dt):
        if self.anims is None:
            self.anims = {'still': Animation(frames('Specials1', 'SpringBouncer/still'), 1.0),
                          'bounce': Animation(frames('Specials1', 'SpringBouncer/bounce', 1, 5), S('SPRING_ANIM'))}
        key = 'bounce' if self.bounces else 'still'
        a = self.anims[key]
        a.update(dt)
        ppm, b = self.ppm, self.body
        out = []
        for i in range(max(1, int(round(b.w / ppm)))):
            # sprite 1 x 2 tiles, position = the cell's bottom left (setPosition)
            out.append(DrawItem(a.current(), (ppm, 2 * ppm), b.x + i * ppm + ppm / 2, b.y, priority=(PLAYGROUND, 0)))
        return out
