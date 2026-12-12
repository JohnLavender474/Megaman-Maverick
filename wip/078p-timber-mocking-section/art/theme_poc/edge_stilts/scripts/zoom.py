"""Critique zooms: python3 zoom.py <screen> x0 y0 x1 y1 [scale] [out]"""
import sys, os
from PIL import Image
from kit import OUT
n, x0, y0, x1, y1 = sys.argv[1], *map(int, sys.argv[2:6])
sc = int(sys.argv[6]) if len(sys.argv) > 6 else 8
out = sys.argv[7] if len(sys.argv) > 7 else 'zoom'
im = Image.open(os.path.join(OUT, n + '.png'))
im = im.resize((im.width // 2, im.height // 2), Image.NEAREST).crop((x0, y0, x1, y1))
im.resize((im.width * sc, im.height * sc), Image.NEAREST).save(os.path.join(OUT, 'passes', out + '.png'))
