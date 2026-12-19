"""gator: the S5 pit of the bayou room (layout2 room14, columns 66-91): a sleeping gator snores (Z), Mega Man walks
in and wakes it (4-tile circle), it startles (hop, "!"), crawls (2.5), and when he is 3+ tiles away at the end of its
1.5 s crawl it curls (0.5 s telegraph) and spins at 8 tiles/s (Mega Man's real ground run is about 4.4: he jumps it),
bounces off the step face, hits the cliff with no bounce left and lies dizzy (belly up, 1 s): buster shots do 10
there (spec), 3 shots pop it. Gator: spec numbers; Mega Man: real code; only his button times are set here.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import specbase  # noqa: E402,F401
import layout_room  # noqa: E402
import gator  # noqa: E402,F401

NAME = 'gator'
C0 = 66


def build(s):
    placed = layout_room.load(s, 'room14', C0, 92, hoppers=False)
    gx, gy = placed['gators'][0]
    s.world.spawn('Gator', {'x': gx * 32, 'y': gy * 32, 'facing': 'left'})
    s.camera(x=12.5, y=7)
    mm = s.megaman(x=4.0, y=6)
    mm.run_to(7.85, at=1.6)       # walks to the step edge: the gator is 7.5 tiles away, outside its wake circle
    mm.shoot(at=2.6)               # a shot toward it within 8 tiles wakes it (noise); the shot lands first
    mm.run_to(9.0, at=4.76)        # it curls (0.5 s telegraph): he drops into the pit by the step face ...
    mm.jump(at=5.29)               # ... and jumps as the wheel rolls in; it passes under, bounces off the step
                                   # face and passes under him again
    mm.run_to(13.6, at=6.1)
    for t in (6.85, 7.05, 7.25):
        mm.shoot(at=t)             # dizzy: the belly takes 10 per buster shot (spec)
    s.duration(8.4)
    s.note("Art: Fable's round-1 gator poses ($T/art/gator_r1/poses/1x): sleep, startled, walk, jaws_open, spin, Z. Curl = spin frame 1, dizzy = the walk pose flipped belly-up, the '!' and the stars are simple placeholders (GATOR_ART_GAPS).")
    s.note("The gator's spin (8 tiles/s, spec) is almost twice Mega Man's real ground run (about 4.4 tiles/s, friction-limited), not 8 vs 6 as gator.md assumes: outrunning the wheel is even less possible.")
    s.note('Waking: the 4-tile circle needs Mega Man in the pit, where its 1.5 s crawl always ends inside the snap box; here a shot toward it (noise, within 8 tiles) wakes it from the step, so the crawl ends with him 3+ tiles away and it curls.')
    s.caption('S5: a gator sleeps and snores (Z)', 0.0, 2.6)
    s.caption('a shot toward it (within 8 tiles) wakes it', 2.6, 3.25)
    s.caption('it crawls (2.5); he stays on the step', 3.25, 4.75)
    s.caption('curl: 0.5 s telegraph, then spin at 8 tiles/s', 4.75, 5.45)
    s.caption('he jumps; the wheel bounces off the step face', 5.45, 6.7)
    s.caption('no bounce left: dizzy (belly 10 per shot)', 6.7)
