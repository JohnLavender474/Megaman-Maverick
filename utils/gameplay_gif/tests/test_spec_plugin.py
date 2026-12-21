"""The plugin hook for spec entities: a tiny example entity whose constants are Spec records."""
from gifkit import physics
from gifkit.assets import region
from gifkit.scene import Scene, simulate_and_write
from gifkit.sources import S, SOURCES, spec
from gifkit.spec_entity import SpecEntity
from gifkit.world import DrawItem, PLAYGROUND, register

SPEC_FILE = 'temp/example/bobber-spec.md'
if 'TEST_BOBBER_SPEED' not in SOURCES:
    spec('TEST_BOBBER_SPEED', 2, SPEC_FILE, 'tiles/s', 'example: half of MockingByte.MIN_RISE_SPEED * 4')


@register('ExampleBobber')
class ExampleBobber(SpecEntity):
    """A test spec entity: moves up at a Spec speed (spec: temp/example/bobber-spec.md)."""
    SPEC_FILE = SPEC_FILE
    SOURCES = ['TEST_BOBBER_SPEED', 'PPM']

    def on_spawn(self):
        x, y, w, h = self.props['rect']
        self.body = physics.Body(physics.ABSTRACT, x, y, self.ppm, self.ppm)
        self.body.apply_fric_x = self.body.apply_fric_y = False
        self.body.vy = S('TEST_BOBBER_SPEED') * self.ppm

    def draw(self, dt):
        return [DrawItem(region('Decorations1', 'MockingByteNest'), (48, 48), self.body.cx, self.body.y,
                         priority=(PLAYGROUND, 1))]


def test_spec_entity_runs_and_is_marked_in_the_sidecar(tmp_path):
    s = Scene('bobber')
    s.layout('\n'.join(['........'] * 13 + ['XXXXXXXX']))
    s.spawn('ExampleBobber', 4, 2)
    s.duration(0.5)
    gif, md = simulate_and_write(s, str(tmp_path))
    bob = s.world.of_type('ExampleBobber')[0]
    assert bob.body.y / 32 > 2 + 0.9   # 2 tiles/s for 0.5 s
    text = open(md).read()
    assert 'TEST_BOBBER_SPEED' in text
    assert 'SPEC, not in code yet: `temp/example/bobber-spec.md`' in text
    assert 'SPEC_ENTITY' in text
    assert ExampleBobber.spec_ids() == ['TEST_BOBBER_SPEED']
