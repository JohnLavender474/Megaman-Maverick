"""glass_door: Mega Man runs past a black-tinted glass door and window; his grey reflection is clipped to the glass.

Motion comes from the ported physics (run, jump, buster shot); only the button times are set here. The facade is a
stand-in (GLASS_FACADE_STAND_IN); the reflection follows specs/glass_reflections.md.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import glass  # noqa: E402,F401

NAME = 'glass_door'

LAYOUT = """
......................
......................
......................
......................
......................
......................
......................
......................
......................
......................
......................
......................
.M....................
XXXXXXXXXXXXXXXXXXXXXX
"""


def build(s):
    s.layout(LAYOUT)
    s.world.spawn('ReflectiveGlassFacade', {'x': 5 * 32, 'y': 32})
    mm = s.megaman(spawn='M')
    mm.run_to(6.3, at=0.4)          # stops in front of the door
    mm.shoot(at=1.9)                # the shot's reflection crosses the door glass
    mm.face('left', at=2.5)         # turning: the reflection turns with the sprite
    mm.face('right', at=3.0)
    mm.run_to(9.2, at=3.4)
    mm.jump(at=3.4, at_x=8.6)       # full jump: the head passes the window glass
    mm.run_to(14.0, at=5.2)         # off the facade: the reflection is cut at the glass edge
    s.duration(6.8)
    s.camera(x=8, y=7)
    s.caption('grey reflection, cut at the glass edge', 0.0, 1.9)
    s.caption('shots reflect too', 1.9, 2.5)
    s.caption('it follows every frame and flip', 2.5, 4.0)
    s.caption('window: each glass rect clips', 4.0, 5.0)
    s.caption('off the glass: no reflection', 5.0)
