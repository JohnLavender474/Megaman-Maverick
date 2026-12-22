"""The shipped scenarios run, write a GIF with one palette and a complete sidecar, and keep their key events."""
import os

import pytest
from PIL import Image

from gifkit.scene import run_scenario

HERE = os.path.dirname(os.path.abspath(__file__))
SCEN = os.path.join(HERE, '..', 'scenarios')


def gif_tables(path):
    """(frames, has a global color table, frames with a local color table), read from the GIF blocks."""
    data = open(path, 'rb').read()
    assert data[:6] in (b'GIF87a', b'GIF89a')
    packed = data[10]
    has_global = bool(packed & 0x80)
    i = 13 + (3 * (2 << (packed & 7)) if has_global else 0)
    frames = local = 0

    def skip_sub_blocks(j):
        while data[j]:
            j += data[j] + 1
        return j + 1

    while i < len(data):
        b = data[i]
        if b == 0x3B:
            break
        if b == 0x21:
            i = skip_sub_blocks(i + 2)
        elif b == 0x2C:
            frames += 1
            p = data[i + 9]
            i += 10
            if p & 0x80:
                local += 1
                i += 3 * (2 << (p & 7))
            i = skip_sub_blocks(i + 1)
        else:
            raise AssertionError(f'bad GIF block 0x{b:02x} at {i}')
    return frames, has_global, local


@pytest.mark.parametrize('name', ['jump_step', 'mocking_byte_room13'])
def test_scenario_renders(name, tmp_path):
    gif, md = run_scenario(os.path.join(SCEN, name + '.py'), str(tmp_path))
    n, has_global, local = gif_tables(gif)
    assert n > 50
    assert has_global and local == 0, 'all frames must share the one global palette'
    text = open(md).read()
    for section in ('## Sources touched', '## Approximations', '## Input timeline', '## Event log'):
        assert section in text
    assert 'CHOREO_INPUT' in text


def test_room13_cycle_events(tmp_path):
    _, md = run_scenario(os.path.join(SCEN, 'mocking_byte_room13.py'), str(tmp_path))
    text = open(md).read()
    for ev in ('SLEEP -> AWAKEN', 'LEAVE_NEST -> RISE', '(hover 1)', 'drops an egg', 'MockingBit: hatches',
               '(hover 3)', 'HOVER -> DIVE', 'DIVE -> RETURN_TO_NEST', 'FALL_ASLEEP -> SLEEP'):
        assert ev in text, ev
    # the choreography dodges the byte family (the room's CanonHopper is ported now and may shoot at the end)
    assert 'Megaman: hurt by Mocking' not in text
