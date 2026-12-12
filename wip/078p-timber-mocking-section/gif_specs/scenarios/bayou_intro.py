"""bayou_intro: the bayou room (layout2 room14, S2 logs -> S3 lily pads -> S4 hopper lane).

Mega Man hops off the bank into the 2-deep mud (the entry stop, the slow sink, the black silhouette), strokes up
(mud friction 20/12: one stroke lifts about 1 tile) onto the first log, which dips and sinks while he stands; he hops
to the second log, to the bank, onto a lily pad (plain bounce) and on the next pad holds UP (x2, clamp 40) to reach
the secret ledge. A CanonHopper on the mud lane hops and skates. Only the button times are set here.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import specbase  # noqa: E402,F401
import layout_room  # noqa: E402

NAME = 'bayou_intro'
C0 = 14      # slice of room14 starts at column 14: x here = column - 14


def build(s):
    layout_room.load(s, 'room14', C0, 82)
    mm = s.megaman(x=10.0, y=3)
    mm.run_to(14.8, at=0.3)             # onto log A (it bobs)
    mm.jump(at=0.3, at_x=11.3)
    mm.run_to(16.9, at=1.75)            # off its end, into the mud between the logs
    for t in (3.0, 3.3, 3.6, 3.9):
        mm.jump(at=t, hold=0.05)        # strokes (A in mud with the feet off the ground = SWIM)
    mm.run_to(19.3, at=3.5)             # climbs onto log B: it bobs, then sinks while he stands
    mm.run_to(33.3, at=4.9)             # to the bank, then the lily pads
    mm.jump(at=4.9, at_x=20.4)
    mm.jump(at=5.5, at_x=26.7)
    mm.hold('up', at=6.6, until=8.0)    # UP held on the pad: x2 bounce (clamp 40) up to the secret ledge
    mm.run_to(44.0, at=8.9)             # off the ledge, over the last pads, to the S4 bank
    mm.jump(at=10.5, at_x=42.1)         # up the 1-tile step to the hopper lane
    mm.jump(at=11.82, hold=0.16)        # hop over its shot (it flies at the mud surface + 0.75)
    mm.shoot(at=13.35)                  # a CanonHopper is Size.SMALL: a buster shot does 15 of its 30
    mm.shoot(at=13.55)
    s.duration(14.4)
    s.note("Art: Mud, MudSplash, SinkingLog, LilyPad and the CanonHopper mud_stand/skate frames are Fable's finished round-1 bayou art ($T/art/bayou_r1/1x, 2 game px per art px); everything else is the game's atlases.")
    s.note('The cypress trunks (T in layout.txt) are not in this slice; no placeholders are drawn here.')
    s.note("Mega Man's run on ground is about 4.4 tiles/s (friction), in mud about 1.5-1.8 (mud friction 20 + floor 2.5).")
    s.caption('room14 S2: onto a log; it bobs', 0.0, 2.2)
    s.caption('into the mud: slow sink, black silhouette', 2.2, 3.0)
    s.caption('mud strokes (A): about 1 tile each', 3.0, 4.15)
    s.caption('log B bobs, then sinks under him', 4.15, 5.6)
    s.caption('lily pad + UP: bounce to the secret ledge', 5.6, 8.9)
    s.caption('pads again, then the S4 bank', 8.9, 11.0)
    s.caption('CanonHopper on mud: stand, shoot, hop, skate', 11.0)

