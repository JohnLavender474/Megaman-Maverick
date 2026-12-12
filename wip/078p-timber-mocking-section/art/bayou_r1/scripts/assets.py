"""Draws every bayou terrain asset at 1x art scale (1 art px = 1 NES px; the game draws all of them at 2x)."""
from PIL import Image
from px import *

# ---------------------------------------------------------------- MUD
UNDER = [
    "MMMMMMMMMMMMMMMM",
    "MMMMMMMMMMMMMMMM",
    "MMMMMMMMMDDDDDMM",
    "MMMMMMMDDDDDDDDD",
    "MMMMMMMMMMMMMMMM",
    "MMMMMMMMMMMMDDMM",
    "MMMMMMMMMMMMMMMM",
    "MDDDDMMMMMMMMMMM",
    "DDDDDDDMMMMMMMMM",
    "MMMMMMMMMMMMMMMM",
    "MMMMMMMMMMMMMMMM",
    "MMMMMMMMMMDDDMMM",
    "MMMMMMMMDDDDDDDM",
    "MMMMMMMMMMMMMMMM",
    "MMDDDMMMMMMMMMMM",
    "MMMMMMMMMMMMMMMM"]
BODY = UNDER[5:]  # rows 5..15 of a surface tile = rows 5..15 of `under`
TOPS = [  # rest level = row 1; a lazy standing wave: swell (row 0) on one side, dip (row 2) on the other
    [".MMHHMM.........",
     "MMMMMMMMMM....MM",
     "MMMMMMMMMMDDDDMM",
     "MMMMMMMMMMMMMMMM",
     "MMMMMMMMMMMMMMMM"],
    ["..........HH....",
     "MMHHHMMMMDMMDMMM",
     "MMMMMMMMMMDDMMMM",
     "MMMMMMMMMMMMMMMM",
     "MMMMMMMMMMMMMMMM"],
    [".........MMHHMM.",
     "MM....MMMMMMMMMM",
     "MMDDDDMMMMMMMMMM",
     "MMMMMMMMMMMMMMMM",
     "MMMMMMMMMMMMMMMM"],
    ["................",
     "MMMMMHHHMMMMMMMM",
     "MMMMMMMMMMHHMMMM",
     "MMMMMMMMMMMMMMMM",
     "MMMMMMMMMMMMMMMM"]]
DEEP = [  # optional bottom row of a deep pool: the same folds, thicker and closer (settled sediment)
    "MMMMMMMMMMMMMMMM",
    "MMMMMMMMMDDDDDMM",
    "DMMMMMMDDDDDDDDD",
    "MMDMDMMMMDMDMDMM",
    "MDDDDDMMMMMMMMMM",
    "DDDDDDDDMMMMMMDD",
    "DMDMDMMMMMMDMDMD",
    "MMMMMMMDDDDDDMMM",
    "MMMMMDDDDDDDDDDM",
    "DMDMMMMMDMDMDMDM",
    "DDDDDDMMMMMMDDDD",
    "DDDDDDDDDMMDDDDD",
    "MDMDMDMDMDMDMDMD",
    "DDDDDDDDDDDDDDDD",
    "DMDDDMDDDMDDDMDD",
    "DDDDDDDDDDDDDDDD"]
def mud():
    surf = [grid(t + BODY, 16, 16) for t in TOPS]
    save(strip(surf), 'Environs1/Mud/surface')
    save(grid(UNDER, 16, 16), 'Environs1/Mud/under')
    save(grid(DEEP, 16, 16), 'Environs1/Mud/under_deep')
    # bank edges: a dark contact line runs down the bank, and the surface creeps 1 px up it
    def edge(im, surface):
        im = im.copy()
        for y in range(2 if surface else 0, 16):
            im.putpixel((0, y), LEG['D'])
            if y % 4 in (1, 2): im.putpixel((1, y), LEG['D'])
        if surface:
            for xy in ((0, 0), (1, 0), (0, 1), (1, 1)): im.putpixel(xy, LEG['M'])
        return im
    sl = [edge(f, True) for f in surf]
    save(strip(sl), 'Environs1/Mud/surface_left'); save(strip([flip(f) for f in sl]), 'Environs1/Mud/surface_right')
    for n, rows in (('under', UNDER), ('under_deep', DEEP)):
        ul = edge(grid(rows, 16, 16), False)
        save(ul, 'Environs1/Mud/%s_left' % n); save(flip(ul), 'Environs1/Mud/%s_right' % n)

# ---------------------------------------------------------------- MUD SPLASH
def F32(rows):  # bottom-aligned 32x32 frame from rows that may be shorter than 32 (padded on the right)
    rows = [r.ljust(32, '.') for r in rows]
    return grid(["." * 32] * (32 - len(rows)) + rows, 32, 32)
SPLASH = [[
    "......MM................MM",
    ".....MHMM..MMMMMMMM..MMHMD",
    "......MMMMMMHHMMMMMMMMMMMD",
    ".......MMMMMMMMMMMMMMMMDD",
    "......MMMMMMMMMMMMMMMMMMDD",
    ".....MMMMMMMMMMMMMMMMMMMMDD"], [
    "..............MMMM",
    ".............MHHMMD",
    ".............MHMMMD",
    "..MMM.........MMMMD.......MMM",
    ".MHMMM........MMMMD......MHMMD",
    ".MMMMMM.......MMMD.......MMMMD",
    "..DMMMMM......MMMD......MMMMDD",
    "...DMMMMM.....MMMD.....MMMMDD",
    "....DMMMMM...MMMMMD...MMMMDD",
    ".....DMMMMM..MMMMMD..MMMMDD",
    "......DMMMMMMMMMMMMMMMMMDD",
    ".......MMMMMMMMMMMMMMMMDD",
    "........MMMMMMMMMMMMMMDD",
    "........MMMMMMMMMMMMMMMD",
    ".......MMMMMMMMMMMMMMMMDD",
    "......MMMMMMMMMMMMMMMMMMDD"], [
    "..............MMMM",
    ".............MHHMMD",
    ".............MHMMMD",
    ".MM...........MMDD...........MM",
    "MHMM...........MM...........MHMD",
    "MMMMD..........MMD..........MMMD",
    ".MMDD....MM....MMD....MM.....DD",
    "..DD....MHMM...MMD...MHMD",
    "........MMMD...MMD...MMMD",
    ".........DD...MMMD....DD",
    "..............MMMD",
    "..............MMMMD",
    ".............MMMMMD",
    ".............MMMMMD",
    "............MMMMMMMD",
    "...........MMMMMMMMDD",
    ".........MMMMMMMMMMMMDD",
    ".......MMMHMMMMMMMMMMMMDD",
    ".....MMMMMMMMMMMMMMMMMMMMDD"], [
    ".............MMM",
    "............MHMMD",
    "............MMMMD",
    ".MM..........MDD.............MM",
    "MHMD.........................MHM",
    "MMMD....MM............MM.....MMD",
    ".DD....MHMD..........MHMD.....D",
    ".......MMMD..........MMMD",
    "........DD............DD",
    "",
    ".......MMMM..........MMMM",
    ".....MMHMMMMM......MMMHMMMMD",
    "....MMMMMMMMMMMMMMMMMMMMMMMDD",
    "...MMMMMMMMMMMMMMMMMMMMMMMMMDD"], [
    "...............MM",
    "...............MD",
    "....M......................M",
    "....D....M...........M.....D",
    ".........D...........D",
    "............MMMMMMMM",
    "..HH......MMHMMMMMMMMD.....HH",
    "HH..HHH.MMMMMMMMMMMMMMDD.HHH..HH"]]
def splash():
    save(strip([F32(r) for r in SPLASH]), 'Environs1/MudSplash')

# ---------------------------------------------------------------- SINKING LOG
LEG['F'] = rgb('FCA044')
LOG = [
    "..KKKKKK" + "K" * 32 + "KKKKKK..",
    ".KCCCCKO" + "F" * 32 + "FFFFFOK.",
    "KCCOOCCK" + "FFFFOFFFFFFFFFOOFFFFFFFFFFOFFFFF" + "FFOFFFOK",
    "KCOCCOCK" + "FOOFFFFKKFOOFFFFFFOKKFFFFOOFFFOF" + "FFFFOFOK",
    "KCOCCOCK" + "OOOOFOOOOOOOOOFOOOOOOOOOFOOOOOOO" + "OOFOOOOK",
    "KCCOOCCK" + "OOKKOOOOOOOKOOOOOOKKOOOOOOOOKOOO" + "OOOOOKOK",
    ".KCCCCKK" + "OKOOOKOO" * 4 + "OKOOOOK.",
    "..KKKKKK" + "K" * 32 + "KKKKKK.."]
LOG_WET = [
    LOG[0], LOG[1],
    "KCCOOCCK" + "FOFOFFOFFOFFOOFOFOOFFOFOFFOFFOOF" + "FOOFOFOK",
    "KCOCCOCK" + "OOFOOOFKKOOFOOOOOOOKKFOOOOFOOOOO" + "OFOOOOOK",
    "KCOCCOCK" + "OOOOOOOOOOOOOOKOOOOOOOOOOOOKOOOO" + "OOOOOOOK",
    LOG[5], LOG[6], LOG[7]]
RIPPLE = [
    ["................................................",
     ".MM....................M....................MM..",
     "MMMMHHMMMMMMMMHHHMMMMMMMMMHHMMMMMMMMMMHHHMMMMMMM",
     "DDMMMMMMMDDDMMMMMMMMMDDDDMMMMMMMMMDDDMMMMMMMMDDD"],
    ["................................................",
     "..MM..........M......................M.......MM.",
     "MMMMMMHHMMMMMMMMMMHHHMMMMMMMMMHHMMMMMMMMMMHHMMMM",
     "MMMDDDMMMMMMMMMMDDDDMMMMMMMMMDDDMMMMMMMMMMDDDMMM"]]
def log():
    save(grid(LOG, 48, 8), 'Specials1/SinkingLog/log')
    save(grid(LOG_WET, 48, 8), 'Specials1/SinkingLog/log_wet')
    save(strip([grid(r, 48, 4) for r in RIPPLE]), 'Specials1/SinkingLog/ripple')

# ---------------------------------------------------------------- LILY PAD
def P16(rows, top):  # 32x16 frame: `top` empty rows, then the rows
    rows = ["." * 32] * top + rows
    return grid(rows, 32, 16)
PAD = [
    "...........KKKKKKKKKK...........",
    ".......KKKKGGGGGGGGGGKKKK.......",
    "....KKKGGHHHHHHHGGGGGGGGGKKK....",
    "..KKGGHHHGGGGGGGHGGGGGGGGGGGKK..",
    "..KGGGGGGGGGHHHHGHHHHGGGGGGGGK..",
    "..KGGGGGGGGGGGGHGHGGGGGGGGGGGK..",
    "..KKGGGGGGGGGGHGKGHGGGGGGGGGKK..",
    "....KKKGGGGGGHGK.KGHGGGGGKKK...."]
PAD_A = P16(PAD + [".HH....KKKKKKKKK.KKKKKKKK....HH.",
                   "H..HHH.......HH..HH.......HHH..H"], 6)
PAD_B = P16(PAD + ["HH.....KKKKKKKKK.KKKKKKKK.....HH"], 7)
B0 = P16([
    "..KK........................KK..",
    ".KGGKK....................KKGGK.",
    ".KHGGGKK................KKGGGGK.",
    ".KHGGGGGKKK..........KKKGGGGGGK.",
    "..KHGGGGGGGKKKKKKKKKKGGGGGGGGK..",
    "..KGGGGGGGGGGGGGHGGGGGGGGGGGGK..",
    "...KGGGGGGGGHHHHGHHHHGGGGGGGK...",
    "...KKGGGGGGGGGGHGHGGGGGGGGGKK...",
    ".....KKGGGGGGGHGKGHGGGGGGKK.....",
    ".......KKGGGGHGK.KGHGGGKK.......",
    ".H.......KKKKKKK.KKKKKK.......H.",
    "H.HH........................HH.H",
    ".HH.HHH..................HHH.HH."], 3)
B1 = P16([
    "..KK........................KK..",
    ".KGGKKK....KKKKKKKKKK....KKKGGK.",
    ".KHGGGGKKKKGGGGGGGGGGKKKKGGGGGK.",
    "..KHHGGGGGGGGGGGHGGGGGGGGGGGGK..",
    "..KGGGGGGGGGHHHHGHHHHGGGGGGGGK..",
    "...KGGGGGGGGGGGHGHGGGGGGGGGGK...",
    "...KKGGGGGGGGGHGKGHGGGGGGGGKK...",
    ".....KKKGGGGGHGK.KGHGGGGKKK.....",
    "........KKKKKKKK.KKKKKKK........",
    ".HH..........................HH.",
    "H..HHH....................HHH..H"], 5)
B3 = P16([
    "..........KKKKKKKKKKKK..........",
    "......KKKKGGGGGGGGGGGGKKKK......",
    "....KKGGHHHHHHHGGGGGGGGGGGKK....",
    "...KGGHHGGGGGGGGHGGGGGGGGGGGK...",
    "..KGGGGGGGGGHHHHGHHHHGGGGGGGGK..",
    ".KGGGGGGGGGGGGGHGHGGGGGGGGGGGGK.",
    ".KGGGGKKGGGGGGHGKGHGGGGGKKGGGGK.",
    ".KGGKK..KKKGGHGK.KGHGKKK..KKGGK.",
    "..KK.......KKKKK.KKKK.......KK..",
    "................................",
    "......H..................H......",
    "...H.....H............H.....H...",
    ".HH..HHH................HHH..HH.",
    "H..HH...HHHHH......HHHHH...HH..H"], 2)
PAD4 = None
def lily():
    b4 = P16(PAD + [".......KKKKKKKKK.KKKKKKKK.......",
                    ".HHH........................HHH.", "H...HHHH....HHH..HHH....HHHH...H"], 5)
    save(strip([PAD_A, PAD_B]), 'Specials1/LilyPad/still')
    save(strip([B0, B1, PAD_A, B3, b4]), 'Specials1/LilyPad/bounce')

# ---------------------------------------------------------------- CANON HOPPER
UPPER = [  # rows 10..22 of the existing `stand` frame (head, cannon, belly), unchanged
    ".....KKK.....KKKKKK.............",
    "....KKswK..KKgKKrwwKK...........",
    "....KsKKwKKggggKKKKKKK..........",
    "....KsKsKKKgggKlllllllK.........",
    ".....KsKlllKgKlKKKKKlKK.........",
    "......KlggllKlKKKwwwKwwK........",
    "......KlKKllKlKKwwKKwKwK........",
    ".....KglKKllKKlKwwKKKKKKKKKKK...",
    ".....KglKKllKgKlKKlKwKwwwKwwwK..",
    "......KlgKllKggKllKsKsswKwsKKwK.",
    "......KgllgKKKggKKKsKsswKwsKKwK.",
    ".....KwKggKyKyKggggKsKsswKwwwK..",
    "...KKwwwKKKYyKyKggggKKKKKKKKK..."]
PELVIS = ["..KssKwKWKsKKKKKKKKK............",
          "..KrsKKWWKssKK.................."]
E = "." * 32
def shift(rows, dx): return [(("." * dx + r)[:32] if dx >= 0 else (r[-dx:] + "." * -dx)) for r in rows]
def hopper():
    up2, pel = shift(UPPER, 2), shift(PELVIS, 2)
    legs = ["...KKKglKKKKKKglKK..............",
            "..KgggglKK..KKgggglK............",
            ".KggggKK......KggggKK...........",
            "KKggKKKKK.....KKKggKKKK.........",
            "KswwwwwwK......KswwwwwwwK.......",
            "KKKKKKKKK......KKKKKKKKKK......."]
    f0 = [E] * 11 + up2 + pel + legs
    legs1 = [legs[0], legs[1], legs[3], legs[4],
             "KKKKKKKKK......KKKKKKKKKK......."]
    f1 = [E] * 12 + up2 + pel + legs1
    save(strip([grid(f0, 32, 32), grid(f1, 32, 32)]), 'Enemies1/CanonHopper/mud_stand')
    sk = ["..KKKgggKKKKKKKgggKK............",
          "KKKgggKK......KKKgggKKKK........",
          "KswwwwwK.......KswwwwwwwK.......",
          "KKKKKKKK.......KKKKKKKKKK......."]
    s0 = [E] * 14 + up2 + pel[:1] + sk
    sk1 = ["...KKgggKKKKKKgggKK.............",
           "..KKgggKK....KKKgggKKK..........",
           "..KswwwwwK....KswwwwwwwK........",
           "..KKKKKKKK....KKKKKKKKKK........"]
    s1 = [E] * 14 + up2 + pel[:1] + sk1
    save(strip([grid(s0, 32, 32), grid(s1, 32, 32)]), 'Enemies1/CanonHopper/skate')
    wake = [["............MH..",
             ".....MH....MMMH.",
             "MHHMMMMMHMMMMMMM",
             "MMMMDDMMMMMDDDMM"],
            ["..........MH....",
             "...MH....MMMH...",
             "HHMMMMHMMMMMMMMM",
             "MMDDMMMMMDDDMMMM"]]
    save(strip([grid(w, 16, 4) for w in wake]), 'Enemies1/CanonHopper/skate_wake')
    # dimples under the feet of mud_stand: a separate effect sprite (top = mud top), so the hopper keeps its palettes
    rings = [["DDDDDDDDD......DDDDDDDDDD.......",
              "MMMMMMMMMHH..HHMMMMMMMMMMHH....."],
             ["DDDDDDDDD......DDDDDDDDDD.......",
              "HMMMMMMMMMHHHHMMMMMMMMMMMMHH...."]]
    save(strip([grid(w, 32, 2) for w in rings]), 'Enemies1/CanonHopper/mud_stand_rings')

if __name__ == '__main__':
    mud(); splash(); log(); lily(); hopper()
    print('assets written')
