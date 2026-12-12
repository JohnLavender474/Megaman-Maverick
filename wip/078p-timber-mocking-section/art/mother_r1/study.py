from PIL import Image
import glob,os,sys
R='/home/claude/megaman-maverick/assets/sprites/frames/'
O='/home/claude/megaman-maverick/temp/mega-refactor-078p-timber-mocking-section/art/mother_r1/study/'
def strip_h(path,fh=None):
    im=Image.open(path).convert('RGBA'); w,h=im.size
    fh=fh or w
    n=max(1,h//fh)
    out=Image.new('RGBA',(n*(w+1),h//n),(60,60,90,255))
    for i in range(n): 
        f=im.crop((0,i*fh,w,(i+1)*fh)); out.paste(f,(i*(w+1),0),f)
    return out
def sheet(paths,name,scale=6,fh=None,perrow=1):
    ims=[strip_h(p,fh) for p in paths]
    W=max(i.width for i in ims); H=sum(i.height+2 for i in ims)
    s=Image.new('RGBA',(W,H),(60,60,90,255)); y=0
    for p,i in zip(paths,ims):
        s.paste(i,(0,y)); print(name,os.path.basename(p),Image.open(p).size,'y',y); y+=i.height+2
    s=s.resize((s.width*scale,s.height*scale),Image.NEAREST); s.save(O+name+'.png'); print(s.size)
mb=sorted(glob.glob(R+'Enemies1/MockingByte/*.png'))
sheet(mb[:6],'mb1',6); sheet(mb[6:],'mb2',6)
for p in glob.glob(R+'Enemies1/MockingBit/*.png')+[R+'Enemies1/BabyMockingByte.png',R+'Decorations1/MockingByteNest.png']+glob.glob(R+'Enemies1/*Egg*'):
    print(p,Image.open(p).size)
