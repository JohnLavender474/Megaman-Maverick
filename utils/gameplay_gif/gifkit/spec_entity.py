"""The plugin hook for entities that exist only as a spec (no Kotlin yet), e.g. a gator, a mother mini boss, mud,
a sinking log, a lily pad.

How to add one (see README.md, "Spec entities"):

    # gifkit/entities/gator.py  (or any module the scenario imports)
    from gifkit.sources import spec, S
    from gifkit.spec_entity import SpecEntity, strip_frames
    from gifkit.world import register

    SPEC = 'temp/<task>/designs/gator.md'
    spec('GATOR_SPIN_SPEED', 10, SPEC, 'tiles/s', 'as fast as ... (MockingByte.DIVE_SPEED = 12)')

    @register('Gator')
    class Gator(SpecEntity):
        SPEC_FILE = SPEC
        SOURCES = ['GATOR_SPIN_SPEED', 'PPM']
        def update(self, dt): ...
        def draw(self, dt): ...

Every Spec record a run touches is marked "SPEC, not in code yet" in the sidecar, and the approximation SPEC_ENTITY
is listed. Use real `Src` constants for the parts that copy an existing behavior (a spring bounce, water gravity).
When the entity lands in Kotlin, port it as a normal entity and turn its Spec records into Src records.
"""
from PIL import Image

from .sources import SOURCES, Spec
from .world import Entity


class SpecEntity(Entity):
    SPEC_FILE = ''
    APPROX = ['SPEC_ENTITY']

    def __init_subclass__(cls, **kw):
        super().__init_subclass__(**kw)
        if 'SPEC_ENTITY' not in cls.APPROX:
            cls.APPROX = list(cls.APPROX) + ['SPEC_ENTITY']

    @classmethod
    def spec_ids(cls):
        return [s for s in cls.SOURCES if isinstance(SOURCES.get(s), Spec)]


def strip_frames(png_path, frame_w, frame_h=None, vertical=False):
    """Frames of a draft strip PNG (art not in an atlas yet)."""
    im = Image.open(png_path).convert('RGBA')
    frame_h = frame_h or frame_w
    if vertical:
        return [im.crop((0, i * frame_h, frame_w, i * frame_h + frame_h)) for i in range(im.height // frame_h)]
    return [im.crop((i * frame_w, 0, i * frame_w + frame_w, frame_h)) for i in range(im.width // frame_w)]
