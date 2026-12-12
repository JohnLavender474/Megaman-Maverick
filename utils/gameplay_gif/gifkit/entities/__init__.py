"""Entity ports, one module per entity. Importing this package registers them (world.register)."""
from . import common, megaman, mocking_bit, mocking_byte, mocking_byte_egg, mocking_byte_nest  # noqa: F401
from . import canon_hopper, feet_rise_sink_block, spring_bouncer, water  # noqa: F401
from .. import spec_entity  # noqa: F401
