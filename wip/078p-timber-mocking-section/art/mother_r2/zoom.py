"""Debug view: zoom.py name1,name2 scale out.png  (grid lines every 8 px)"""
import sys
from PIL import Image, ImageDraw
import poses
names=sys.argv[1].split(','); S=int(sys.argv[2]); out=sys.argv[3]; grid=len(sys.argv)>4
F=poses.all_frames(report=True)
fr=[(n,i,f) for n in names for i,f in enumerate(F[n])]
cols=min(len(fr),int(sys.argv[5]) if len(sys.argv)>5 else 4); rows=-(-len(fr)//cols)
im=Image.new('RGBA',(cols*66*S,rows*(66*S+12)),(0,88,88,255)); d=ImageDraw.Draw(im)
for k,(n,i,f) in enumerate(fr):
    x=(k%cols)*66*S; y=(k//cols)*(66*S+12)
    d.rectangle([x,y+12,x+64*S-1,y+12+64*S-1],fill=(0,64,88,255))
    if grid:
        for g in range(0,65,8):
            d.line([x+g*S,y+12,x+g*S,y+12+64*S],fill=(0,100,110,255)); d.line([x,y+12+g*S,x+64*S,y+12+g*S],fill=(0,100,110,255))
    g=f.img().resize((64*S,64*S),Image.NEAREST); im.paste(g,(x,y+12),g); d.text((x+2,y),'%s %d'%(n,i),fill=(255,255,255,255))
im.save(out)
