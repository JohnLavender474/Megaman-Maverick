"""Mother MockingByte, round 1 concept. Poses on a 104x88 canvas, 8x8 sprite grid aligned at (0,0).
Palettes: P1 = black 7C7C7C BCBCBC (helmet, wings, beak, legs, tail)   'd','l'
          P2 = black FCFCFC F8B800 (eye block x32..47 y24..39, chest cells x32..63 y40..63)  'w','y'"""
import math
from px import Cv, seg_d, capsule
W,H=104,88
EYE={
'open':[
"################",
"################",
"############y###",
"##########yyyy##",
"########yyyyyyy#",
"######yyyyyyyyy#",
"####y###yyyyyyy#",
"##yy#####yyyyyy#",
"##y##ww##yyyyyy#",
"##y##ww##yyyyyy#",
"##yy#####yyyyyy#",
"w##yy###yyyyyy##",
"w##yyyyyyyyyyy#w",
"ww##yyyyyyyyy##w",
"www###yyyyy###ww",
"wwwww#######wwww"],
'wide':[
"################",
"#####yyyyyy#####",
"###yyyyyyyyyy###",
"##yyyyyyyyyyyy##",
"#yyyyyyyyyyyyyy#",
"#yyy###yyyyyyyy#",
"#yy#####yyyyyyy#",
"#yy#ww##yyyyyyy#",
"#yy#####yyyyyyy#",
"#yyy###yyyyyyyy#",
"#yyyyyyyyyyyyyy#",
"w#yyyyyyyyyyyy#w",
"w##yyyyyyyyyy##w",
"ww##yyyyyyyy##ww",
"www###yyyy###www",
"wwwww######wwwww"],
'shut':[
"################",
"################",
"################",
"###yy###########",
"####yyy#########",
"######yyy#######",
"########yyy#####",
"##########yyy###",
"########yyy#####",
"######yyy#######",
"####yyy#########",
"w##yy###########",
"w##############w",
"ww############ww",
"www##########www",
"wwwww######wwwww"],
'smug':[
"################",
"################",
"################",
"################",
"################",
"################",
"################",
"##yyyyyyyyyyyyy#",
"##yy####yyyyyyy#",
"##yy#ww#yyyyyyy#",
"##yy#ww#yyyyyyy#",
"w##y####yyyyyy##",
"w##yyyyyyyyyyy#w",
"ww##yyyyyyyyy##w",
"www###yyyyy###ww",
"wwwww#######wwww"],
}
BEAK={
'closed':(29,[
"              ####  ",
"           ###llll# ",
"        ###llllllll#",
"     ###lllllll#lll#",
"  ###llllllllllllll#",
"##lllllllllddddddll#",
"#lddd###############",
"###dd#ddddddddddddd#",
"  ####ddddddddddddd#",
"      ####ddddddddd#",
"          ##########",
]),
'open':(22,[
"  ###               ",
" #lll###            ",
"#lllllll###         ",
"#lllllllllll###     ",
" ##llllllllllll###  ",
"   ##dlllllllll#ll# ",
"     ##ddllllllllll#",
"       ###ddddlllll#",
"          ###ddddll#",
"             ##dddd#",
"              ######",
"             #######",
"            ####dd##",
"           ####ddd##",
"          ##########",
"         #ddddddddd#",
"       ##dddddddddd#",
"     ##ddddddddddd##",
"    #dddddddddd###  ",
"    #ddddd#####     ",
"     #####          ",
]),
}
LEG=[
"   ####     ",
"   #dd#     ",
"   #dd#     ",
"  ##ll##    ",
"  #llll#    ",
" ##l##l###  ",
"#ll#ll##lll#",
"#d##dd# #dd#",
"## #### ####"]
BOLT=[" ### ","#lll#","#l#d#","#ddd#"," ### "]
def blade(c,bx,by,d,L,w=9,tone=('l','d')):
    """crisp metal feather: base (bx,by), direction d=(dx,dy) from a small set of pixel-perfect slopes."""
    dx,dy=d; m={}; hw=w//2
    ymaj=abs(dy)>=abs(dx)
    for i in range(L):
        e=L-1-i
        t=0 if e>=hw else max(0,hw-1-e) if hw<=2 else (hw-1-e if e<hw-1 else 1 if e<hw+1 else 0)
        t=max(0,min(hw,t))
        if ymaj:
            y=by+i*(1 if dy>0 else -1); off=(i*abs(dx))//abs(dy)*(1 if dx>0 else -1 if dx<0 else 0)
            for k in range(-hw+t,hw-t+1): m[(bx+off+k,y)]=(i,k if dy>0 or dx==0 else k)
        else:
            x=bx+i*(1 if dx>0 else -1); off=(i*abs(dy))//abs(dx)*(1 if dy>0 else -1 if dy<0 else 0)
            for k in range(-hw+t,hw-t+1): m[(x,by+off+k)]=(i,k)
    def fill(x,y):
        i,k=m[(x,y)]
        if i>=L-hw-1: return tone[1]
        if ymaj:
            # shadow on the right side; for feathers leaning left, still right (light from upper-left)
            return tone[1] if k>=hw-2 else tone[0]
        return tone[1] if k>=hw-2 else tone[0]
    c.solid(set(m),fill)
def wing(c,ox,oy,spec,mir,bolt=True):
    sx=-1 if mir else 1
    for (bx,by,d,L,w) in spec['f']:
        blade(c,ox+sx*bx,oy+by,(sx*d[0],d[1]),L,w)
    px_,py_=spec.get('pad',(3,0))
    m=c.mask_ell(ox+sx*px_+.5,oy+py_+.5,6.5,5.5)
    cy=oy+py_
    c.solid(m,lambda x,y:'l' if y<cy else ('d' if (x+y)%2 else 'l'))
    if bolt: c.stamp(ox+sx*2-2,oy+py_-2,BOLT)
D=dict
WINGS={
 'down':D(f=[(5,0,(2,1),13,9),(5,3,(1,1),13,11),(4,4,(1,2),17,9),(3,5,(1,3),13,9)]),
 'up':D(f=[(5,0,(2,-1),13,9),(5,-3,(1,-1),13,11),(4,-4,(1,-2),17,9),(3,-5,(1,-3),13,9)]),
 'mid':D(f=[(4,-3,(2,-1),12,9),(5,0,(1,0),13,9),(4,3,(2,1),12,9),(3,5,(1,1),11,11)]),
 'flare':D(f=[(1,-5,(0,-1),17,9),(3,-5,(1,-2),20,9),(5,-4,(1,-1),17,11),(5,-2,(2,-1),20,9),(5,1,(1,0),20,9),(5,3,(2,1),18,9),(4,5,(1,1),13,11)]),
 'fold':D(pad=(3,0),f=[(4,2,(2,1),12,9),(4,4,(1,1),11,11),(3,5,(1,2),13,9),(3,5,(0,1),9,9)]),
 'fold2':D(pad=(3,0),f=[(4,2,(2,1),13,9),(4,4,(1,1),12,11),(3,5,(1,2),14,9),(3,5,(0,1),10,9)]),
}
TAIL={'down':(63,57,[((2,1),16),((1,1),14),((1,2),15)]),'up':(64,60,[((2,1),13),((1,0),17),((2,-1),17)]),'perch':(63,57,[((1,0),19),((2,1),18),((1,1),13)])}
def build(wings='up',lwings=None,beak='closed',eye='open',dy=0,legs=True,tail='down',ruffle=False):
    c=Cv(W,H); by=dy
    RW=(66,46+by); LW=(29,47+by)
    c.clip=lambda x,y: x>=64 or y>=64+by
    tx,ty,fs=TAIL[tail]
    for d,L in fs: blade(c,tx,ty+by,d,L,11 if abs(d[0])==abs(d[1]) else 9)
    c.clip=None
    c.clip=lambda x,y: x>=64
    wing(c,RW[0],RW[1],WINGS[wings],False)
    c.clip=lambda x,y: x<32
    wing(c,LW[0],LW[1],WINGS[lwings or wings],True)
    c.clip=None
    for y in range(H):   # seam where a wing meets the chest cells
        if c.get(64,y) in 'ld': c.put(64,y,'#')
        if c.get(31,y) in 'ld': c.put(31,y,'#')
    if legs:
        for lx in (36,49): c.stamp(lx,63+by,LEG)
    for d,L in (((2,-1),13),((1,-1),13),((1,-2),12)) if not ruffle else (((2,-1),16),((1,-1),16),((1,-2),15)):
        blade(c,47,21+by,d,L,7 if abs(d[0])==abs(d[1]) else 5)
    hc=(40,32+by)
    m=c.mask_ell(hc[0],hc[1],14,14)
    def hfill(x,y):
        dx,dy_=x+.5-hc[0],y+.5-hc[1]; t=(dx+dy_*0.6)
        if t>11: return 'd'
        if t>8.5: return 'd' if (x+y)%2 else 'l'
        return 'l'
    c.solid(m,hfill)
    c.stamp(49,30+by,BOLT)
    c.hrun('d',23+by,33,47)   # shadow lip of the helmet brim over the visor
    bc=(48,52+by)
    m=c.mask_ell(bc[0],bc[1],16,11.5)|{(x,y) for x in range(32,55) for y in range(40+by,47+by)}
    m={p for p in m if 32<=p[0]<=63 and 40+by<=p[1]<=63+by}
    c.solid(m,'w')
    c.hrun('#',39+by,32,54)
    for (x,y) in m:
        if y-by in(40,41) and c.get(x,y)=='w': c.put(x,y,'y')
        if y-by==42 and c.get(x,y)=='w': c.put(x,y,'#')
    for (x,y) in m:   # black dither along the lower right rim: the only shade the white palette has
        ex=(x+.5-bc[0])/16; ey=(y+.5-bc[1])/11.5; rr=ex*ex+ey*ey
        if rr>0.62 and ex+ey>0.55 and c.get(x,y)=='w' and (x+y)%2==0: c.put(x,y,'#')
    for (tx,ty) in((40,48),(47,50),(54,48),(43,55),(51,55)):
        c.pts('#',[(tx,ty+by),(tx+1,ty+1+by),(tx+2,ty+by)])
    c.stamp(32,24+by,EYE[eye])
    # visor: the black eye slot runs on as an angry brow toward the beak and tapers to the ear bolt
    c.stamp(27,24+by,["  ###"," ####","#####","  ###","    #"])
    c.vrun('#',48,26+by,37+by)
    y0,rows=BEAK[beak]; c.stamp(12,y0+by,rows)
    return c
POSES={
 'perch_1':dict(wings='fold',beak='closed',legs=False,tail='perch'),
 'perch_2':dict(wings='fold2',beak='closed',legs=False,tail='perch'),
 'fly_1':dict(wings='up',lwings='mid'),
 'fly_2':dict(wings='down'),
 'screech_1':dict(wings='up',lwings='down',beak='open',eye='open'),
 'screech_2':dict(wings='up',lwings='down',beak='open',eye='wide',ruffle=True),
 'throw':dict(wings='flare'),
 'poop':dict(wings='up',lwings='mid',eye='smug',tail='up'),
 'hurt':dict(wings='down',beak='open',eye='shut',ruffle=True),
}
for k,v in list(EYE.items()): assert all(len(r)==16 for r in v) and len(v)==16,k
for k,(y,v) in BEAK.items(): assert all(len(r)==20 for r in v),(k,[len(r) for r in v])
if __name__=='__main__':
    from PIL import Image
    import sys
    names=list(POSES)
    sh=Image.new('RGBA',(W*5,H*2),(88,104,120,255))
    for i,n in enumerate(names):
        f=build(**POSES[n]).img(); sh.paste(f,((i%5)*W,(i//5)*H),f)
    sh.resize((sh.width*3,sh.height*3),Image.NEAREST).save('passes/%s.png'%sys.argv[1])
