"""MockingByte cycle in the live room13 of Timber Woman's stage.

Mega Man walks right under the first nest: the byte wakes, leaves the nest, rises by the nest's `rise`, hovers three
times (the egg on the first), hatches a MockingBit on the ground, dives at Mega Man, flies off camera and comes back
through the return position nearest him into the free nest nearest him, and falls asleep. Everything the enemies do
is computed by the ported state machines from where Mega Man is; only Mega Man's actions are timed here.
"""
NAME = 'mocking_byte_room13'


def build(s):
    s.tmx_room('assets/tiled_maps/tmx/TimberWoman_16x14_v4.tmx', 'room13')
    mm = s.megaman(spawn='5')
    mm.run_to(23.5, at=0.3)
    mm.jump(at_x=8.4)            # over the WoodCrate at x 10..12
    mm.jump(at_x=17.4)           # over the WoodCrate at x 19..21 (the byte wakes: he is in its radius)
    mm.jump(at=5.68)             # over the MockingBit that hatches from the egg
    mm.run_to(21.7, at=6.2)      # out from under the first hover glide, back to the crate
    mm.face('right', at=7.05)
    mm.shoot(at=7.1)             # two buster hits while the byte waits (30 hp, 5 per shot: it blinks)
    mm.shoot(at=7.3)
    mm.jump(at=7.42)             # up onto the crate as the 2nd glide comes in
    mm.run_to(20.2, at=7.42)
    mm.run_to(17.0, at=8.02)     # off the crate, away from the 3rd glide
    mm.jump(at=9.18)             # the dive locks on where he stands at 9.15 s; jump right after
    mm.run_to(28.0, at=9.95)
    mm.jump(at=9.95, at_x=18.0)  # back over the crate
    mm.jump(at=9.95, at_x=25.4)  # up the 2-tile step, out of the awaken radius of the nest the byte picks
    s.duration(13.6)
    s.caption('Mega Man walks under a nest: the MockingByte wakes', 0.0, 3.75)
    s.caption('rise, hover 1: egg; it hatches a MockingBit', 3.75, 6.1)
    s.caption('hovers 2 and 3 glide to where Mega Man was', 6.1, 8.62)
    s.caption('dive at Mega Man, then 1 s off camera', 8.62, 11.1)
    s.caption('back into the free nest nearest Mega Man; asleep', 11.1)
