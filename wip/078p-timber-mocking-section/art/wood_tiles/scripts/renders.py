"""Before / after sheets of every room that places a Tileset1 tile (game scale; before on top, after below).
Usage: python3 renders.py   (after the room renders in ../before and ../after; see rebuild.sh)"""
import os
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.abspath(os.path.join(HERE, '..'))
ORDER = ['room13', 'boss_room', 'room14', 'room6', 'annex_room5_6', 'room5', 'room4', 'room3', 'room2', 'room1', 'room7', 'room8',
         'room9', 'room10', 'room11', 'room12']
os.makedirs(os.path.join(OUT, 'renders'), exist_ok=True)


def pair(a, b, name):
    o = Image.new('RGB', (a.width, a.height * 2 + 8), (60, 0, 60)); o.paste(a, (0, 0)); o.paste(b, (0, a.height + 8))
    o.save(os.path.join(OUT, 'renders', name)); print(name, o.size)


L = lambda d, r: Image.open(os.path.join(OUT, d, r + '.png')).convert('RGB')
fort = (1920, 0, 2432, 448)            # the fort at the end of room13 (tiles 60 to 75)
pair(L('before', 'room13').crop(fort), L('after', 'room13').crop(fort), '00_room13_fort_before_after.png')
for i, r in enumerate(ORDER):
    pair(L('before', r), L('after', r), '%02d_%s_before_after.png' % (i + 1, r))
