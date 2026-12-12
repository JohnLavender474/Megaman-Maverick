"""Text dump of a frame (critique aid). usage: dump.py piece [state frame] ..."""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
import vine as V
INV = {v: k for k, v in V.COL.items() if v}
INV[V.COL['H']] = 'H'
def dump(n, s='idle', f=0):
    im = V.frames(n, s)[f]
    return [''.join(INV.get(im.getpixel((x, y)), '.') if im.getpixel((x, y))[3] else '.' for x in range(16)) for y in range(16)]
if __name__ == '__main__':
    cols = [dump(a) for a in sys.argv[1:]]
    print('    ' + '   '.join('%-16s' % a for a in sys.argv[1:]))
    for y in range(16): print('%2d  ' % y + '   '.join(c[y] for c in cols))
