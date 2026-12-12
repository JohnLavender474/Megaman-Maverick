import math
from PIL import Image, ImageDraw
FR='/home/claude/megaman-maverick/assets/sprites/frames/'
base=Image.open('../renders/room13_crown.png').convert('RGBA')
# paint over the M/G placeholder boxes with the background-free look: redraw nest as scaled MockingByteNest
d=ImageDraw.Draw(base)
bg=Image.open(FR+'Backgrounds3/ForestBKG_v2.png').convert('RGBA'); bg=bg.resize((bg.width*2,bg.height*2),Image.NEAREST)
patch=bg.crop((6*32,4*32,10*32,6*32)); base.paste(patch,(6*32,4*32))
def strip_v(p,i):
    im=Image.open(FR+p).convert('RGBA'); s=im.width; return im.crop((0,i*s,s,i*s+s))
def strip_h(p,i):
    im=Image.open(FR+p).convert('RGBA'); s=im.height; return im.crop((i*s,0,i*s+s,s))
def sc(im,n): return im.resize((n,n),Image.NEAREST)
nest=sc(strip_v('Decorations1/MockingByteNest.png',0),144)
base.alpha_composite(nest,(8*32-72,6*32-144+24))
def recolor(im):
    im=im.copy(); px=im.load()
    for y in range(im.height):
        for x in range(im.width):
            r,g,b,a=px[x,y]
            if a and abs(r-g)<20 and abs(g-b)<20 and 60<r<230: px[x,y]=(0x68,0x44,0xFC,a) if r<150 else (0x98,0x78,0xF8,a)
    return im
mom=[recolor(sc(strip_v('Enemies1/MockingByte/hover.png',i),120)) for i in (0,1)]
momdive=recolor(sc(strip_v('Enemies1/MockingByte/dive1.png',0),120))
run=[sc(strip_h('Megaman/Run.png',i),72) for i in range(4)]
jump=sc(strip_h('Megaman/Jump.png',0),72)
FL=lambda im: im.transpose(Image.FLIP_LEFT_RIGHT)
# Mega Man path (feet x,y in px): run left on floor, then jump onto left perch
path=[]
for i in range(8): path.append((13*32-i*30,352,'run',i))
arc=[(173,300),(150,250),(130,222),(112,224)]
for i,(x,y) in enumerate(arc): path.append((x,y,'jump',i))
frames=[]
N=28
feathers=[]
def feather(dr,x,y,a):
    c=(248,216,248) if a else (248,120,248)
    dr.polygon([(x,y-10),(x+5,y-2),(x+3,y+8),(x-3,y+8),(x-5,y-2)],fill=c,outline=(88,40,120)); dr.line((x,y-8,x,y+12),fill=(88,40,120),width=2)
for f in range(N):
    im=base.copy(); dr=ImageDraw.Draw(im)
    momxy=(8*32,4*32+40); momimg=mom[f%2]; momflip=False
    if f<12:
        x,y,kind,i=path[f]; mm=FL(run[i%4]) if kind=='run' else FL(jump)
        mmxy=(x,y)
        if f>=9:   # TELL: feathers drop along the recorded path
            for k,(px_,py_,_,_) in enumerate(path[:f]):
                if k%2==0: feather(dr,px_,py_-30,f%2)
            dr.text((210,70),"!",fill=(252,252,252))
    else:
        t=f-12
        # Mother traces the recorded path at 1.5x
        idx=min(len(path)-1,int(t*1.5))
        for k,(px_,py_,_,_) in enumerate(path):
            if k%2==0 and k>=idx: feather(dr,px_,py_-30,f%2)
        if idx<len(path)-1 or t<9:
            px_,py_,_,_=path[idx]; momxy=(px_,py_-10); momimg=momdive if t%2 else mom[t%2]; momflip=False
        else:
            momxy=(112-(t-9)*40,200-(t-9)*50)
        # Mega Man: on the perch, then hops off to the right to leave the line
        if t<2: mm=sc(strip_h('Megaman/Stand.png',0),72); mmxy=(112,224)
        elif t<7:
            k=(t-2)/5; mm=jump; mmxy=(112+k*220,224-90*math.sin(k*math.pi)+k*k*128)
        else:
            mm=run[t%4]; mmxy=(332+min(t-7,4)*14,352)
            if t>=11: mm=sc(strip_h('Megaman/Stand.png',0),72)
    m=FL(momimg) if momflip else momimg
    im.alpha_composite(m,(momxy[0]-60,momxy[1]-90))
    im.alpha_composite(mm,(int(mmxy[0])-36,int(mmxy[1])-72+4))
    dr.rectangle((0,0,511,15),fill=(0,0,0))
    cap="MOCK SWEEP: she replays your last 1.5 s of path" if f>=9 else "The Mother watches... (recording your path)"
    dr.text((4,2),cap,fill=(252,252,252))
    dr.rectangle((0,432,511,447),fill=(0,0,0))
    dr.text((4,434),"placeholder: Mother = MockingByte frames x5, recolored; feathers = drawn markers",fill=(188,188,188))
    frames.append(im.convert('RGB'))
_m=Image.new('RGB',(frames[0].width,frames[0].height*len(frames)))
for _i,_f in enumerate(frames): _m.paste(_f,(0,_i*_f.height))
_pal=_m.quantize(colors=255,method=Image.Quantize.MEDIANCUT)
frames=[f.quantize(palette=_pal,dither=Image.Dither.NONE) for f in frames]
frames[0].save('../signature.gif',save_all=True,append_images=frames[1:],duration=130,loop=0)
for i in (5,10,15,19,24): frames[i].convert('RGB').save(f'/tmp/cview/g{i}.png')
