"""Fails when a constant that the sim cites changed or vanished in the Kotlin code (so CI catches drift)."""
import os
import re
import sys

import pytest

from gifkit.approximations import APPROXIMATIONS
from gifkit.assets import REPO
from gifkit.sources import SOURCES, Spec, Src
from gifkit.world import ENTITY_TYPES, WORLD_APPROX, WORLD_SOURCES
import gifkit.entities  # noqa: F401

SRC = [r for r in SOURCES.values() if isinstance(r, Src)]


def _norm(text):
    return re.sub(r'\s+', ' ', text).strip()


def _eval_kotlin_number(expr):
    expr = expr.split('//')[0].strip()
    expr = re.sub(r'(\d+(?:\.\d+)?)[fF]\b', r'\1', expr)
    if not re.fullmatch(r'[\d.\s+\-*/()]+', expr):
        raise ValueError(f'not a plain number expression: {expr!r}')
    return eval(expr)  # noqa: S307 - digits and operators only (checked above)


@pytest.mark.parametrize('rec', SRC, ids=[r.id for r in SRC])
def test_cited_constant_is_unchanged(rec):
    path = os.path.join(REPO, rec.file)
    assert os.path.exists(path), f'{rec.id}: cited file is gone: {rec.file}'
    text = open(path).read()
    if rec.pattern is not None:
        assert _norm(rec.pattern) in _norm(text), (
            f'{rec.id}: the cited code `{rec.pattern}` is no longer in {rec.file}; '
            'update gifkit/sources.py and the port that uses it')
        return
    name = rec.name.split('.')[-1]
    m = re.search(rf'\bval\s+{re.escape(name)}\s*(?::\s*[\w.<>]+)?\s*=\s*([^\n]+)', text)
    assert m, f'{rec.id}: no `val {name} =` in {rec.file}'
    actual = _eval_kotlin_number(m.group(1))
    assert actual == pytest.approx(rec.value, rel=1e-6, abs=1e-9), (
        f'{rec.id}: {rec.name} is {actual} in {rec.file}, the sim uses {rec.value}; '
        'update gifkit/sources.py and check the derived-fact tests')


def test_entities_cite_known_sources_and_approximations():
    for name, cls in ENTITY_TYPES.items():
        for sid in cls.SOURCES:
            assert sid in SOURCES, f'{name} cites unknown source {sid}'
        for aid in cls.APPROX:
            assert aid in APPROXIMATIONS, f'{name} cites unknown approximation {aid}'
        doc = (cls.__doc__ or '') + (sys.modules[cls.__module__].__doc__ or '')
        assert '.kt' in doc or 'spec' in doc.lower(), (
            f'{name}: the docstring of the class or its module must name its Kotlin source (or its spec)')
    for sid in WORLD_SOURCES:
        assert sid in SOURCES
    for aid in WORLD_APPROX:
        assert aid in APPROXIMATIONS


def test_spec_records_name_a_spec_file():
    for r in SOURCES.values():
        if isinstance(r, Spec):
            assert r.spec_file, f'{r.id}: a Spec record must name its spec file'


def test_approximations_are_complete():
    for a in APPROXIMATIONS.values():
        assert a.kind in ('simplified', 'choreographed', 'not ported'), a.id
        assert a.real and a.sim and a.effect, a.id
