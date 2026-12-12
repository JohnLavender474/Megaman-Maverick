"""Exports every sprite at 1x and 2x and builds the labelled 4x contact sheet."""
import os,sys
from PIL import Image, ImageDraw
from mother import build, POSES, W, H
import effects as fx
OUT=os.path.dirname(os.path.abspath(__file__))
R='/home/claude/megaman-maverick/assets/sprites/frames/'
def save(im,name):
    for sc in (1,2):
        d=os.path.join(OUT,'%dx'%sc); os.makedirs(d,exist_ok=True)
        (im if sc==1 else im.resize((im.width*2,im.height*2),Image.NEAREST)).save(os.path.join(d,name+'.png'))
frames={n:build(**p) for n,p in POSES.items()}
# common crop, snapped to the 8x8 grid, so every pose keeps one registration
bb=[f.bbox() for f in frames.values()]
X0=min(b[0] for b in bb)//8*8; Y0=min(b[1] for b in bb)//8*8
X1=-(-max(b[2] for b in bb)//8)*8; Y1=-(-max(b[3] for b in bb)//8)*8
CW,CH=X1-X0,Y1-Y0
pose={n:f.img((X0,Y0,X1,Y1)) for n,f in frames.items()}
for n,im in pose.items(): save(im,'mother_'+n)
feat={k:fx.feather(k).img() for k in fx.FEATHER_DIRS}
for k,im in feat.items(): save(im,'feather_'+k)
waves=[fx.wave(r).img() for r in (9,15,21)]
for i,im in enumerate(waves): save(im,'screech_wave_%d'%(i+1))
poop={'poop_1_blob':fx.stamp_img(fx.BLOB).img(),'poop_2_puddle':fx.puddle().img(),'poop_3_splatter':fx.splatter().img()}
for k,im in poop.items(): save(im,k)
nest=fx.nest(); save(nest,'nest_big')
if __name__=='__main__':
    S=4; BG=(0,64,88,255); PANEL=(0,88,88,255)
    cw,ch=CW+8,CH+18
    SW,SH=cw*4+8,ch*3+62
    sh=Image.new('RGBA',(SW,SH),BG)
    labels=[]
    def put(im,x,y):
        sh.paste(im,(x,y),im)
    def cell(i,j): return 4+i*cw, 4+j*ch
    def panel(i,j,title,span=1):
        x,y=cell(i,j)
        ImageDraw.Draw(sh).rectangle([x,y,x+cw*span-5,y+ch-5],fill=PANEL)
        labels.append((x+2,y+1,title)); return x+2,y+12
    # row 1: perch + fly
    for i,n in enumerate(['perch_1','perch_2']):
        x,y=panel(i,0,'1 perch %d (on nest)'%(i+1)); put(pose[n],x,y)
        put(nest,x+(16+48)-32-X0+0,y+(58-Y0)+(1 if i else 0)*0)
    for i,n in enumerate(['fly_1','fly_2']):
        x,y=panel(2+i,0,'2 fly %d'%(i+1)); put(pose[n],x,y)
    # row 2: screech + throw
    x,y=panel(0,1,'3 screech 1'); put(pose['screech_1'],x,y)
    x,y=panel(1,1,'3 screech 2'); put(pose['screech_2'],x,y)
    x,y=panel(2,1,'4 feather throw'); put(pose['throw'],x,y)
    x,y=panel(3,1,'6 hurt'); put(pose['hurt'],x,y)
    # row 3: poop, scale
    x,y=panel(0,2,'5 poop drop'); put(pose['poop'],x,y); put(poop['poop_1_blob'],x+66-X0-8,y+62-Y0)
    x,y=panel(1,2,'scale: Mega Man, MockingByte, 1 tile',span=3)
    put(pose['fly_1'],x,y)
    mm=Image.open(R+'Megaman_v3/stand.png').convert('RGBA').crop((0,0,48,48))
    mb=Image.open(R+'Enemies1/MockingByte/hover.png').convert('RGBA').crop((0,0,24,24))
    ms=Image.open(R+'Enemies1/MockingByte/sleep.png').convert('RGBA').crop((0,0,24,24))
    gy=y+CH-4
    put(mm,x+CW,gy-48); put(mb,x+CW+48,y+8); put(ms,x+CW+48,gy-24)
    d=ImageDraw.Draw(sh)
    for k in range(5): d.rectangle([x+CW+80+k*16,gy-16,x+CW+80+k*16+15,gy-1],outline=(0,0,0,255),fill=(0,104,0,255) if k%2 else (0,120,0,255))
    put(nest,x+CW+84,gy-32); put(pose['perch_1'].crop((0,0,CW,58-Y0+8)),x+CW+84+32-(48-X0)-16,gy-32-(58-Y0))
    # row 4: effects
    y0=4+3*ch
    d.rectangle([4,y0,SW-5,SH-5],fill=PANEL)
    labels.append((6,y0+1,'feather projectile: e ne n nw w sw s se (16x16 each)'))
    xx=8
    for k in fx.FEATHER_DIRS: put(feat[k],xx,y0+12); xx+=18
    labels.append((xx+8,y0+1,'screech wave 1-3'))
    xx+=10
    for im in waves: put(im,xx,y0+12+(40-im.height)//2); xx+=im.width+4
    labels.append((xx+4,y0+1,'poop: blob, puddle, splatter'))
    xx+=6
    put(poop['poop_1_blob'],xx,y0+14); xx+=20
    put(poop['poop_2_puddle'],xx,y0+22); put(poop['poop_3_splatter'],xx,y0+34); xx+=52
    big=sh.resize((SW*S,SH*S),Image.NEAREST)
    d=ImageDraw.Draw(big)
    try:
        from PIL import ImageFont; font=ImageFont.load_default(size=22)
    except Exception: font=None
    for (x,y,t) in labels: d.text((x*S+2,y*S+2),t,fill=(252,252,252,255),font=font)
    big.save(os.path.join(OUT,'mother_concept_sheet.png'))
    sh.save(os.path.join(OUT,'mother_concept_sheet_1x.png'))
    print('pose frame',CW,CH,'crop',X0,Y0,'sheet',big.size)
    for n,f in frames.items(): b=f.bbox(); print(n,b[2]-b[0],'x',b[3]-b[1])
