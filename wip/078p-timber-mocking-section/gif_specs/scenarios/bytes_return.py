"""bytes_return: S6 of the bayou room (layout2 room14, columns 80-117): the MockingBytes come back among sinking
logs, a lily pad and a vine. From the cliff top Mega Man wakes the byte in the cypress nest (radius 8) and keeps
moving across the 2-deep mud (log: bob, sink -> lily pad -> log -> bank -> log -> bank): each hover and the dive
glide to where he was when it aimed, so they land behind him. The vine is drawn but not climbed (not ported).
MockingByte, egg, bit: real code; mud, logs, pad: spec; only Mega Man's button times are set here.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import specbase  # noqa: E402,F401
import layout_room  # noqa: E402

NAME = 'bytes_return'
C0 = 80


def build(s):
    layout_room.load(s, 'room14', C0, 118, gators=False)
    mm = s.megaman(x=6.0, y=9)
    mm.run_to(14.3, at=0.6)        # off the cliff top onto the first log (the byte in the cypress is awake)
    mm.run_to(19.3, at=2.0)        # log -> lily pad (bounce) -> second log
    mm.jump(at=2.0, at_x=15.6)
    mm.run_to(26.6, at=3.3)        # -> the bank past the vine
    mm.jump(at=3.3, at_x=23.6)
    mm.run_to(31.5, at=4.4)        # -> the third log
    mm.jump(at=4.4, at_x=28.3)
    mm.run_to(36.0, at=5.6)        # -> the far bank
    mm.jump(at=5.6, at_x=32.4)
    s.duration(8.2)
    s.note('The cypress trunk under the nest (T in layout.txt) has no art yet: a flat bark-colored placeholder column.')
    s.note("The vine (GrowingVine) is the game's own vine frame drawn still; climbing is not ported, so Mega Man stays off it.")
    s.note('Standing still near the nest, Mega Man is hit by its hover glides in every choreography the sim tried; moving on keeps every glide behind him.')
    s.caption('S6: the byte in the cypress nest wakes (radius 8)', 0.0, 1.1)
    s.caption('rise, egg; he drops onto a log (it bobs)', 1.1, 2.7)
    s.caption('log -> lily pad -> log; hovers lag behind him', 2.7, 4.6)
    s.caption('bank (vine: drawn, not climbed) -> log', 4.6, 5.82)
    s.caption('the dive aims at where he was; he is gone', 5.82)
