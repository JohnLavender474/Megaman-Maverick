"""Checks the 1x sprites: NES palette, <=3 colours per 8x8 NES-px cell, <=2 sprite palettes per entity."""
import glob,os,itertools,sys
from PIL import Image
D=os.path.join(os.path.dirname(os.path.abspath(__file__)),'1x')
NES=set("""000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878
0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058
0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888
3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8
A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split())
ENT={'mother':'mother_*.png','feather':'feather_*.png','screech_wave':'screech_wave_*.png','poop':'poop_*.png','nest':'nest_big.png'}
def cells(im,ox=0,oy=0):
    out={}
    for y in range(im.height):
        for x in range(im.width):
            p=im.getpixel((x,y))
            if p[3]==0: continue
            assert p[3]==255,'semi-transparent pixel'
            out.setdefault(((x+ox)//8,(y+oy)//8),set()).add('%02X%02X%02X'%p[:3])
    return out
bad=0
for ent,pat in ENT.items():
    files=sorted(glob.glob(os.path.join(D,pat))); allsets=[]; cols=set()
    for f in files:
        im=Image.open(f).convert('RGBA'); cs=cells(im)
        for k,v in cs.items():
            cols|=v
            if len(v)>3: bad+=1; print('FAIL cell >3 colours',os.path.basename(f),'cell',k,sorted(v))
            allsets.append(frozenset(v))
    off=cols-NES
    if off: bad+=1; print('FAIL non-NES colours',ent,sorted(off))
    uniq=set(allsets); cl=sorted(cols); found=None
    pals=[frozenset(c) for n in (1,2,3) for c in itertools.combinations(cl,n)]
    for a in pals:
        if all(u<=a for u in uniq): found=(a,); break
    if not found:
        for a,b in itertools.combinations(pals,2):
            if all(u<=a or u<=b for u in uniq): found=(a,b); break
    if found: print('OK  %-13s %2d files, colours %s, palettes: %s'%(ent,len(files),' '.join(cl),' | '.join(' '.join(sorted(p)) for p in found)))
    else: bad+=1; print('FAIL',ent,'needs more than 2 palettes; cell sets:',[sorted(u) for u in uniq])
print('violations:',bad); sys.exit(1 if bad else 0)
