import sys
from PIL import Image
from mother import *
names=sys.argv[2:]
sh=Image.new('RGBA',(W*len(names),H),(88,104,120,255))
for i,n in enumerate(names):
    c=build(**POSES[n]); f=c.img(); sh.paste(f,(i*W,0),f); print(n,c.bbox())
sh=sh.resize((sh.width*7,sh.height*7),Image.NEAREST)
# 8x8 grid ticks
from PIL import ImageDraw
d=ImageDraw.Draw(sh)
for x in range(0,sh.width,56): d.line([(x,0),(x,6)],fill=(255,0,0,255))
for y in range(0,sh.height,56): d.line([(0,y),(6,y)],fill=(255,0,0,255))
sh.save('passes/%s.png'%sys.argv[1])
