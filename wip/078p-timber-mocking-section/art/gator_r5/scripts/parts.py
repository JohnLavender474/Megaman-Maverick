"""ASCII parts of the Gator, round 5 ("Dredge Gator", 3/4 view, four legs). Faces left. Light from the top left.
Flat shading in CanonHopper's manner: each form has ONE pale block on its lit top/left (L), one mid green (G) and one
shadow (D); no banding. K outline and seams | L G D green armor | W S N steel, teeth, claws, eye lens | R angry lens,
mouth | Y brass. '.' keep, '_' erase."""
# ---- head, mouth shut. 22 x 14. The eye (6 x 7) is stamped at (11, 0); the far eye is the dark bump behind it. ----
HEAD = """
......................
..................KK..
.................KDDK.
.KK..............KDDDK
KLLK......KK....KKGGGK
KLLLKKKKKKLLKKKKKGGGGK
KLLLLLLLLLLLLLLGGGGGDK
KGGGGGGGGGGGGGGGGGGGDK
KGGGGGGGGGGGGGGDKSWKDK
KWWKWWKWWKWWKWWKKSNKK.
KKKKKKKKKKKKKKKKKKKK..
KWWWWSSSSSSSSNNNK.....
.KSSSSSSSSNNNNNK......
..KKKKKKKKKKKKK.......
"""
# ---- the eye, after CanonHopper's: a tall oval lens with a black rim, a pale lens, a tall black pupil and a shade
# on the lower right. Red ONLY in the angry states. --------------------------------------------------------------
EYE_OPEN = """
.KKKK.
KWWWLK
KWKKLK
KWKKLK
KWKKLK
KLLLLK
.KKKK.
"""
EYE_ANGRY = """
.KKKK.
KKKKRK
KKKRRK
KWRKRK
KRRKRK
KRRRRK
.KKKK.
"""
EYE_FLASH = """
.KKKK.
KKKRRK
KKRWRK
KRWWRK
KRWWRK
KRRRRK
.KKKK.
"""
EYE_SHUT = """
.KKKK.
KLLLGK
KLGGGK
KGGGGK
KKKKKK
KDDDDK
.KKKK.
"""
EYE_SQUINT = """
.KKKK.
KLLLGK
KKKGGK
KGGKKK
KKKGGK
KGGGDK
.KKKK.
"""
EYE_POP = """
..KKK..
.KWWWK.
KWWWWWK
KWWKWWK
KWWWWWK
KWWWWWK
.KWWWK.
..KKK..
"""
EYE_DZ_A = """
.KKKK.
KWWWWK
KWKKWK
KWKWWK
KWKKKK
KWWWWK
.KKKK.
"""
EYE_DZ_B = """
.KKKK.
KWWWWK
KKKKWK
KWWKWK
KWKKWK
KWWWWK
.KKKK.
"""
# ---- torso. 18 x 17. Two big shells (seam under the stack), a pale top plane, a flat flank, a dark underside. ------
TORSO = """
.......KKKK.......
......KWWSSK......
......KKKKKK......
.......KWSK.......
..K....KWSK...K...
.KWK...KWSK..KWK..
KKWSKKKKWSKKKKWSKK
KLKKLLLLKKLLLLKKLK
KLLLLLLLKLLLLLLLGK
KGGGGGGGKGGGGGGGGK
KGGGGGGGKGGGGGGGGK
KGGGGGGGKGGGGGGGDK
KGGGGGGDKGGGGGGDDK
KDDDDDDDKDDDDDDDDK
KDDDDDDDKDDDDDDDDK
KDDDDDDDDDDDDDDDDK
.KKKKKKKKKKKKKKKK.
"""
# ---- tail. 13 x 11. Three wave segments: columns 0-3, 4-8, 9-12. -------------------------------------------------
TAIL = """
...K.........
..KWK........
KKKWSKK......
LLKKKLLKK....
LLLLKLLLLKK..
GGGGKGGGLLLKK
GGGGKGGGGGSWK
GGGDKGGDDKNNK
DDDDKDDKKKKK.
DDKKKKK......
KKK..........
"""
# ---- FRONT legs (12 rows, top at row 20). The shoulder dome sits on the lower flank (columns 6..12); the elbow points
# BACK (steel bolt, right); a slim green forearm; a short hand with three splayed toes and white claw tips. --------
F_REACH = """
........KKKK....
.......KLLLLK...
......KLLLLLGK..
......KLLLLGGKK.
......KLLLGGKSWK
.....KLLLGGKKSNK
....KLLLGDKK.KK.
...KLLLGDK......
..KKLLGDK.......
.KLLKLLKLGK.....
KWWKWWKWWKK.....
KKKKKKKKKK......
"""
F_MID = """
........KKKK....
.......KLLLLK...
......KLLLLLGK..
......KLLLLGGKK.
.......KLLGGKSWK
........KKGGKSNK
........KLLGDKK.
........KLLGDK..
.......KKLLGDK..
.....KLLKLLKLGK.
....KWWKWWKWWKK.
....KKKKKKKKKK..
"""
F_PUSH = """
........KKKK.....
.......KLLLLK....
......KLLLLLGK...
......KLLLLGGKK..
.......KLLGGKSWK.
........KKGGKSNK.
.........KLLGKK..
.........KLLGDK..
.........KKLGDK..
.......KLLKLLKLGK
......KWWKWWKWWKK
......KKKKKKKKKK.
"""
# lifted: the hand hangs from the wrist and the claws curl and show (W root with the highlight, S tip)
F_OFF = """
........KKKK.....
.......KLLLLK....
......KLLLLLGK...
......KLLLLGGKK..
.......KLLGGKSWK.
........KKGGKSNK.
.........KLLGKK..
..........KLLGDK.
..........KGGGDK.
..........KWKWKWK
..........KSKSKSK
...........K.K.K.
"""
F_LIFT = """
........KKKK.KK.
.......KLLLLKWSK
......KLLLLLGSNK
......KLLLLGGKK.
......KLLLGGDK..
.....KLLLGGDK...
.....KGGGGDK....
.....KWKWKWK....
.....KSKSKSK....
......K.K.K.....
................
................
"""
F_AIR = """
........KKKK....
.......KLLLLK...
......KLLLLLGK..
......KLLLLGGKK.
......KLLLGGKSWK
.....KLLLGGKKSNK
....KLLLGDKK.KK.
...KLLLGDK......
..KGGGGDK.......
.KWKWKWKK.......
KWSKSKSK........
.KK.K.K.........
"""
# ---- HIND legs (14 rows, top at row 18): bigger and thicker than the front. A big thigh armor plate (pale top, brass
# pivot at the hip), the KNEE points FORWARD, a steel piston shin angles BACK to the ankle, and a long foot with two
# long claws lies forward on the ground. Thigh plate: columns 7..16. -----------------------------------------------
H_REACH = """
...........KKKK....
.........KKLLLLK...
.......KKLLLLLLGK..
.....KKLLLLLLLGGK..
...KKLLLLLLLLYYGK..
..KLLLLLLGGGGYYGK..
..KLLLGGGGGGGGGK...
..KGGGKKKKKKKKK....
...KKWWSK..........
....KKSSNK.........
......KSNKK........
.KLLLKLLLGGDK......
KWWSKWWSKGDK.......
KKKKKKKKKKKK.......
"""
H_MID = """
...........KKKK....
.........KKLLLLK...
........KLLLLLLGK..
.......KLLLLLLGGK..
......KLLLLLLYYGK..
.....KLLLLLGGYYGK..
....KLLLGGGGGGGK...
....KGGGKKKKKKK....
.....KKWWSKK.......
.......KKSSNKK.....
.........KKSNK.....
....KLLLKLLLGGDK...
...KWWSKWWSKGDK....
...KKKKKKKKKKKK....
"""
H_PUSH = """
...........KKKK.....
.........KKLLLLK....
........KLLLLLLGK...
........KLLLLLGGK...
........KLLLLLYYGK..
........KLLLLGYYGK..
........KLLGGGGGGK..
........KGGGKKKKK...
.........KKWWSKK....
...........KKSSNKK..
.............KKSNK..
........KLLLKLLLGGDK
.......KWWSKWWSKGDK.
.......KKKKKKKKKKKK.
"""
H_OFF = """
...........KKKK.....
.........KKLLLLK....
........KLLLLLLGK...
........KLLLLLGGK...
........KLLLLLYYGK..
........KLLLLGYYGK..
........KLLGGGGGGK..
........KGGGKKKKK...
.........KKWWSKK....
...........KKSSNK...
............KKLLGDK.
.............KLLGDK.
.............KWKWKWK
.............KSKSKSK
"""
H_LIFT = """
...........KKKK....
.......KKKKLLLLK...
....KKKLLLLLLLLGK..
...KLLLLLLLLLLGGK..
...KLLLLLLGGGYYGK..
...KGGGGGGGGGYYGK..
....KKKKWWSKKKKK...
.......KKSSNK......
........KLLGDK.....
........KWKWKWK....
........KWKWKWK....
.........KSKSKSK...
..........K.K.K....
...................
"""
H_AIR = """
...........KKKK....
.........KKLLLLK...
.......KKLLLLLLGK..
.....KKLLLLLLLGGK..
...KKLLLLLLLLYYGK..
..KLLLLLLGGGGYYGK..
..KLLLGGGGGGGGGK...
..KGGGKKKKKKKKK....
...KKWWSK..........
....KKSSNKK........
..KKKLLLLGDK.......
.KWWKLLKGGDK.......
KWSKWWSKKKK........
.KK.KKK............
"""
# resting / special limb poses (bottom-anchored) -------------------------------------------------------------------
F_FLAT = """
......KKKK....
.....KLLLGKKK.
.KKKKKLGGGKSWK
KWKGGGGGGDKSNK
KWWKGGDDKKKKK.
KKKKKKKK......
"""
H_FLAT = """
....KKKKK.......
..KKLLLLGKKKKKK.
.KLLLGGYYKGGGKWK
.KGGGGDYYKGDKWWK
..KKKKKKKKKKKKK.
"""
F_TUCK = """
..KKKK........
.KLLLGKKKKKK..
KLGGGGGGGDKWWK
KGGGDDDDDKWKK.
.KKKKKKKKKK...
"""
H_TUCK = """
..KKKKK..........
.KLLLLGKKKKKKK...
KLLGGYYKSSKGGKWK.
KGGGDYYKNNKGDKWWK
.KKKKKKKKKKKKKKK.
"""
F_STRAIGHT = """
........KKKK....
.......KLLLGK...
......KLLGGGGK..
......KLGGGGGK..
.......KGGGSWK..
........KGGSNK..
........KLGGDK..
........KLGGDK..
........KLGGDK..
........KGGGDK..
........KGGGDK..
.....KLLKLLKLGK.
....KWWKWWKWWKK.
....KKKKKKKKKK..
"""
H_STRAIGHT = """
...........KKKK....
.........KKLLLLK...
........KLLLLLLGK..
.......KLLLLLLGGK..
.......KLLLLLYYGK..
.......KLLLGGYYGK..
........KGGGGGGK...
.........KKGGKK....
.........KWSNK.....
.........KWSNK.....
.........KWSNK.....
.........KWSNK.....
.........KWSNKK....
....KLLLKLLLGGDK...
...KWWSKWWSKGDK....
...KKKKKKKKKKKK....
"""
# ---- open jaws: the skull and the jaw are hinged apart in build.py (whole-pixel shear), the mouth is filled there
JAW_O = """
KWWKWWKWWKWWKWWKK
KKKKKKKKKKKKKKKKK
KWWWWSSSSSSSSNNNK
.KSSSSSSSSNNNNNK.
..KKKKKKKKKKKKK..
"""
# ---- dizzy: belly-up, drawn for this pose. The head is the open-jaws head turned over: the skull lies on its eye
# turrets with the snout tip tipped down to the ground (its pale top plane is now underneath, in shadow), the upper
# teeth point UP, the steel bucket jaw hangs open above it (its underside is now the lit top), the tongue lolls out.
DZ_SKULL = """
KWWKWWKWWKWWKWWKKSWKK.
KGGGGGGGGGGGGGGDKSNKDK
KGGGGGGGGGGGGGGGGGGGDK
KDDDDDDDDDDDDDDGGGGGDK
KDDDKKKKKKDDKKKKKGGGDK
KDDK......KK....KKDDDK
.KK..............KDDDK
.................KDDK.
..................KK..
"""
DZ_JAW = """
..KKKKKKKKKKKKK..
.KWWWWWWSSSSSSSK.
KWSSSSSSSSSSNNNNK
KKKKKKKKKKKKKKKKK
KWWKWWKWWKWWKWWKK
"""
TONGUE_A = """
..KKK
.KRRR
KRRRK
KRRK.
KRRK.
KRRK.
.KK..
"""
TONGUE_B = """
..KKK
.KRRR
KRRRK
KRRK.
KRRK.
.KRRK
..KK.
"""
DZ_TORSO = """
.KKKKKKKKKKKKKKKK.
KSNKYYYYWWYYKYYYYK
KSNKYWYYYYYYKYYYYK
KSNKYYYYYYYYKYYYNK
KLLLKKKKKKKKKLLLLK
KGGGGGGGGKGGGGGGGK
KGGGGGGGGKGGGGGGDK
KGGGGGGGGKGGGGGDDK
KDDDDDDDDKDDDDDDDK
KDDDDDDDDDDDDDDDDK
.KKKKKKKKKKKKKKKK.
"""
DZ_TAIL = """
KKKKKKKK....
LLLLKLLLKKK.
GGGGKGGGGSWK
GGGDKGGDKNNK
DDDKKKKK.KK.
KKKK........
"""
DZ_LEG_A = """
.K.K.K..
KSKSKSK.
KWKWKWK.
KGGGGDK.
.KLGGDK.
.KLGGDK.
.KSWGDK.
..KLGDK.
..KGGDK.
"""
DZ_LEG_B = """
..K.K.K.
.KSKSKSK
.KWKWKWK
.KGGGGDK
.KLGGDK.
.KLGGDK.
.KSWGDK.
.KLGDK..
.KGGDK..
"""
# Effects
BUB_S = """
.W.
W.W
.W.
"""
BUB_L = """
.WWW.
W.W.W
W...W
W...W
.WWW.
"""
PUFF_S = """
.SW.
SWWS
.SS.
"""
PUFF_L = """
.SWW.
SWWWS
SWWSS
.SS..
"""
SPARK_L = """
...W...
.Y.W.Y.
..YWY..
WWWWWWW
..YWY..
.Y.W.Y.
...W...
"""
SPARK_S = """
..W..
.YWY.
WWWWW
.YWY.
..W..
"""
DUST_A = """
..S...
.SWS.W
SWWWS.
"""
DUST_B = """
....W.
.S....
SWS..S
"""
# ---- overhead 16 x 16 -------------------------------------------------------------------------------------------
Z_S = """
KKKKKK
KWWWWK
KKKWSK
KWSKKK
KWWWWK
KKKKKK
"""
Z_M = """
KKKKKKK
KWWWWWK
KKKKWSK
.KWSKK.
KWSKKKK
KWWWWWK
KKKKKKK
"""
Z_L = """
KKKKKKKKK
KWWWWWWWK
KSSSSWWSK
KKKKWWSKK
..KWWSK..
KKWWSKKKK
KWWSSSSSK
KWWWWWWWK
KKKKKKKKK
"""
ALERT = """
.KKKKK.
KWYYYYK
KWYYYYK
KWYYYYK
.KWYYK.
.KWYYK.
.KWYYK.
..KYK..
..KKK..
.KKKKK.
.KWYYK.
.KYYYK.
.KKKKK.
"""
STAR_L = """
..K..
.KWK.
KWYWK
.KYK.
..K..
"""
STAR_S = """
.K.
KYK
.K.
"""
