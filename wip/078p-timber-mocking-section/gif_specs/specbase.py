"""Shared setup for the spec plugins: the util on sys.path, the art folders, frame loaders.

The plugins extend the committed util (utils/gameplay_gif in the 078p worktree) through its spec-entity hook
(`gifkit.spec_entity.SpecEntity`, `gifkit.sources.spec`). Every number of an entity that is not in Kotlin yet is a
`Spec` record that names its spec file and section.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
T = os.path.dirname(HERE)
UTIL = '/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section/utils/gameplay_gif'
if UTIL not in sys.path:
    sys.path.insert(0, UTIL)
if HERE not in sys.path:
    sys.path.insert(0, HERE)

from PIL import Image  # noqa: E402

from gifkit.approximations import APPROXIMATIONS, Approx  # noqa: E402
from gifkit.sources import SOURCES, spec  # noqa: E402

ART = os.path.join(T, 'art')
SPEC_BAYOU = 'temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md'
SPEC_GATOR = 'temp/mega-refactor-078p-timber-mocking-section/specs/gator.md'
SPEC_MOTHER = 'temp/mega-refactor-078p-timber-mocking-section/specs/mother.md'
LAYOUT = os.path.join(T, 'layout2', 'layout.txt')

_cache = {}


def png(rel):
    """An art PNG under $T/art (RGBA)."""
    if rel not in _cache:
        _cache[rel] = Image.open(os.path.join(ART, rel)).convert('RGBA')
    return _cache[rel]


def strip(rel, fw, fh=None):
    """Frames of a horizontal strip."""
    im = png(rel)
    fh = fh or im.height
    return [im.crop((i * fw, 0, i * fw + fw, fh)) for i in range(im.width // fw)]


def sp(id, value, spec_file, section, units, note=''):
    """A Spec record that names its spec file and section (idempotent: plugins may be imported twice)."""
    if id not in SOURCES:
        spec(id, value, f'{spec_file} ({section})', units, note)
    return id


def approx(id, kind, real, sim, effect):
    if id not in APPROXIMATIONS:
        APPROXIMATIONS[id] = Approx(id, kind, real, sim, effect)
    return id
