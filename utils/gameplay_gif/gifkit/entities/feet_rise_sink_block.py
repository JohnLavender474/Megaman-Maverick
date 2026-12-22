"""FeetRiseSinkBlock: core/.../entities/blocks/FeetRiseSinkBlock.kt (a Block, STATIC body that moves).

Tiled props: `rect`, `max` (tiles above the spawn top, default 0), `min` (tiles below the spawn bottom, default 0),
`fall` (tiles/s, default 0), `rise` (tiles/s, default 0). Each world step (preProcess MOVE): feet that no longer
overlap it leave the feet set; with feet on it vy = -fall until minY, else vy = rise while the top is under maxY;
then the body is clamped to [minY, maxY]. Players weigh it down (FeetBlockRule calls hitByFeet), and their feet are
carried by its position delta unless they are in water (Mega Man's port does that).

Plugins (a sinking log) override `should_move_down()`, `should_move_up()`, `move_vy()`, `listens_to(entity)` and
`draw`.
"""
from .. import physics
from ..sources import S
from ..world import Entity, register


@register('FeetRiseSinkBlock')
class FeetRiseSinkBlock(Entity):
    SOURCES = ['FRS_MOVE', 'FRS_LISTEN', 'BLOCK_SELF_FRICTION', 'FEET_STICK', 'BLOCK_FRICTION_X']
    APPROX = ['MOVING_BLOCK']

    def on_spawn(self):
        ppm = self.ppm
        x, y, w, h = self.props['rect']
        self.body = self.world.add_block(x, y, w, h, name=self.NAME)
        self.block = self.world.blocks[-1]
        self.block.owner = self
        self.max_y = self.body.max_y + abs(float(self.props.get('max', 0))) * ppm
        self.min_y = self.body.y - abs(float(self.props.get('min', 0))) * ppm
        self.falling_speed = -abs(float(self.props.get('fall', 0)))
        self.rising_speed = abs(float(self.props.get('rise', 0)))
        self.feet = set()
        self._prev = (self.body.x, self.body.y)

    def moves(self):
        return True   # a STATIC body still runs Body.process (velocity, friction 1)

    def listens_to(self, entity):
        """shouldListenToFeet: players (and PushableBlock, not ported)."""
        return entity is self.world.player

    def hit_by_feet(self, state, entity):
        if state in ('BEGIN', 'CONTINUE'):
            if self.listens_to(entity):
                self.feet.add(entity)
        else:
            self.feet.discard(entity)

    def should_move_down(self):
        return bool(self.feet)

    def should_move_up(self):
        return not self.feet and self.body.max_y < self.max_y

    def move_vy(self):
        ppm = self.ppm
        if self.should_move_down():
            return self.falling_speed * ppm if self.body.y > self.min_y else 0.0
        if self.should_move_up():
            return self.rising_speed * ppm
        return 0.0

    def pre_step(self, dt):
        b = self.body
        for e in list(self.feet):
            fw = S('PB_FEET_SIZE') * self.ppm
            feet = physics.Rect(e.body.cx - fw / 2, e.body.y - 0.125 * self.ppm, fw, 0.25 * self.ppm)
            if not feet.overlaps(b):
                self.feet.discard(e)
        b.vy = self.move_vy()
        if b.max_y > self.max_y:
            b.y = self.max_y - b.h
        elif b.y < self.min_y:
            b.y = self.min_y
        self._prev = (b.x, b.y)

    def step_delta(self):
        """Body.getPositionDelta for FeetBlockRule: the move of this world step (read after all bodies moved)."""
        return self.body.x - self._prev[0], self.body.y - self._prev[1]
