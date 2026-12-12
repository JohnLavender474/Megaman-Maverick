"""Critique sheets for a pass. Usage: python3 passes.py <tag>   (after build.py and the room renders in ../after)
  <tag>_cmp_bridge.png : the bridge screens 4_mill and 3_village (theme_bridge, game scale) next to the swapped
                         boss room, room14 and the room13 fort at the same scale
  <tag>_cmp_live.png   : live rooms (Ansimuz's background, Anokolisa tiles) with the old and the new wood, 2x
  <tag>_close_4x.png   : the room13 fort and a room6 wall at 4x game px, old over new
  <tag>_sheet.png      : the before / after sheet
"""
import os, sys, shutil
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.abspath(os.path.join(HERE, '..'))
BR = os.path.join(OUT, '..', 'theme_bridge')
P = (60, 0, 60)


def row(ims, gap=8):
    h = max(i.height for i in ims); o = Image.new('RGB', (sum(i.width for i in ims) + gap * (len(ims) - 1), h), P); x = 0
    for i in ims: o.paste(i, (x, 0)); x += i.width + gap
    return o


def col(ims, gap=8):
    w = max(i.width for i in ims); o = Image.new('RGB', (w, sum(i.height for i in ims) + gap * (len(ims) - 1)), P); y = 0
    for i in ims: o.paste(i, (0, y)); y += i.height + gap
    return o


def L(d, n, box=None):
    im = Image.open(os.path.join(OUT, d, n + '.png')).convert('RGB')
    return im.crop(box) if box else im


def main():
    tag = sys.argv[1]; pd = os.path.join(OUT, 'passes')
    mill = Image.open(os.path.join(BR, '4_mill.png')).convert('RGB'); vil = Image.open(os.path.join(BR, '3_village.png')).convert('RGB')
    fort = (1920, 0, 2432, 448)
    row([mill, vil, L('after', 'room13', fort), L('after', 'room14'), L('after', 'boss_room')]).save(os.path.join(pd, tag + '_cmp_bridge.png'))
    col([row([L('before', 'room13', fort), L('before', 'room4'), L('before', 'room3'), L('before', 'room12')]),
         row([L('after', 'room13', fort), L('after', 'room4'), L('after', 'room3'), L('after', 'room12')])]).save(os.path.join(pd, tag + '_cmp_live.png'))
    f2 = (2016, 0, 2432, 320); w6 = (0, 0, 416, 320)
    z = lambda im: im.resize((im.width * 2, im.height * 2), Image.NEAREST)
    col([row([z(L('before', 'room13', f2)), z(L('before', 'room6', w6))]),
         row([z(L('after', 'room13', f2)), z(L('after', 'room6', w6))])]).save(os.path.join(pd, tag + '_close_4x.png'))
    shutil.copy(os.path.join(OUT, 'before_after_4x.png'), os.path.join(pd, tag + '_sheet.png'))


if __name__ == '__main__':
    main()
