"""Assemble les calques comme le fait l'application, pour juger les poses."""
import sys
from PIL import Image
d=sys.argv[1]; out=sys.argv[2]; side=int(sys.argv[3])
L=lambda n: Image.open(f'{d}/{n}.png').convert('RGBA')
from PIL import ImageDraw, ImageChops
def pose(body='corps',boots=False,eyes='yeux',opened=1.0,mouth=0.0):
    n=L('queue').width; im=Image.new('RGBA',(n,n),(196,228,240,255)); u=n/240
    def put(name,sy=1.0,py=0):
        a=L(name)
        if sy!=1.0:
            h=round(n*sy); b=Image.new('RGBA',(n,n),(0,0,0,0)); b.paste(a.resize((n,h),Image.LANCZOS),(0,round(py*u*(1-sy)))); a=b
        im.alpha_composite(a)
    put('queue'); put(body)
    if boots: put('bottes')
    if eyes=='yeux' and opened==1: put('tete'); put('yeux')
    elif eyes=='yeux':
        # À demi fermés, comme `drowsyFace` dans LeoDrawing.kt : les yeux s'aplatissent, une paupière bombée couvre le reste.
        put('tete_paupieres'); bottom=115.5; flat=.33+.67*opened; y=bottom-37*opened; away=1-2*(bottom-y)/(37*flat); half=15.6*max(1-away*away,.3)**.5+1; U=u*4
        lay=Image.new('RGBA',(n,n)); lay.paste(L('yeux').resize((n,round(n*flat)),Image.LANCZOS),(0,round(bottom*u*(1-flat))))
        m=Image.new('L',(n*4,n*4)); ink=Image.new('RGBA',(n*4,n*4))
        for x,t in ((87,-1),(153,1)):
            a,b,c=(x-t*half,y+.8),(x,y-8),(x+t*half,y+4.8)
            lash=[tuple(((1-k)**2*a[i]+2*k*(1-k)*b[i]+k*k*c[i])*U for i in (0,1)) for k in (v/24 for v in range(25))]
            ImageDraw.Draw(m).polygon(lash+[(px*U,py*U) for px,py in ((x+t*19,y+4.8),(x+t*19,124),(x-t*19,124),(x-t*19,y+.8))],fill=255)
            ImageDraw.Draw(ink).line(lash,fill=(53,35,46,255),width=round(3.2*U),joint='curve')
        lay.putalpha(ImageChops.multiply(lay.getchannel('A'),m.resize((n,n),Image.LANCZOS))); im.alpha_composite(lay); im.alpha_composite(ink.resize((n,n),Image.LANCZOS))
    else: put('tete_paupieres'); put(eyes)
    if mouth>0.15: put('bouche',mouth,132)
    else: put('sourire')
    return im.convert('RGB').resize((side,side),Image.LANCZOS)
P=[pose(),pose('corps_fete',eyes='yeux_rient',mouth=1),pose('corps_pyjama',opened=.4,mouth=.7),pose('corps_pyjama',eyes='yeux_dorment'),pose('corps_fete',True,'yeux_rient',mouth=1),pose(boots=True)]
w=Image.new('RGB',(side*3+16,side*2+8),'white')
for i,p in enumerate(P): w.paste(p,((side+8)*(i%3),(side+8)*(i//3)))
w.save(out)
