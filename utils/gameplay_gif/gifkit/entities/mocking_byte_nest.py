"""MockingByteNest: core/.../entities/decorations/MockingByteNest.kt.

Spawn props (Tiled): the object rectangle (`rect` = x, y, w, h in room game px, y up), `rise` (tiles, default
DEFAULT_RISE_AMOUNT), `return_positions` (list of (x, y) centers in room game px, from `return_position_N` refs).
`position` is the bottom center of the rectangle. The sprite (1.5 tiles) is hidden while its byte sits in it.
"""
from ..assets import region
from ..sources import S
from ..world import DrawItem, Entity, PLAYGROUND, register


@register('MockingByteNest')
class MockingByteNest(Entity):
    SOURCES = ['NEST_DEFAULT_RISE', 'NEST_SPRITE']

    def on_spawn(self):
        x, y, w, h = self.props['rect']
        self.position = (x + w / 2, y)
        self.rise = float(self.props.get('rise', S('NEST_DEFAULT_RISE')))
        self.return_positions = list(self.props.get('return_positions', []))
        if not self.return_positions:
            raise ValueError('MockingByteNest must always have at least one return position for the MockingByte')
        self.owner = None
        self.hidden = False
        self.id = self.props.get('id')

    def draw(self, dt):
        if self.hidden:
            return []
        size = S('NEST_SPRITE') * self.ppm
        return [DrawItem(region('Decorations1', 'MockingByteNest'), (size, size), self.position[0], self.position[1],
                         'bottom_center', priority=(PLAYGROUND, 1))]
