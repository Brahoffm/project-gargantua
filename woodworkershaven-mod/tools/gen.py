# Writes everything of the mod that is data: the pieces (from pieces.py), the pictures, the recipes, the names. Run: python tools/gen.py
import json, os, math, re, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import pieces as P
from pieces import o, mv, cy, disc, ball, cu, fx, ring
ROOT=os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)),'../src/main/resources')); M='woodworkershaven'
CO=dict(white=(246,243,240),cream=(243,232,208),beige=(216,196,166),brown=(126,88,60),walnut=(96,64,46),black=(48,46,52),pink=(243,184,202),hot=(226,116,156),sage=(162,184,150),lav=(194,176,226),blue=(170,206,234),gray=(156,158,166),gold=(226,182,92),yellow=(246,214,110),red=(190,62,66),terra=(196,116,84),
  silver=(204,210,218),green=(92,150,82),dgreen=(58,108,62),mirror=(214,234,246),screen=(58,72,104),water=(120,190,226),fire=(255,160,60),light=(255,240,200),rope=(206,178,130),stone=(150,148,152),recess=(62,48,46))
NAMES=dict(white='White',cream='Cream',beige='Beige',brown='Brown',walnut='Walnut',black='Black',pink='Pink',hot='Rose',sage='Sage Green',lav='Lavender',blue='Baby Blue',gray='Gray',gold='Gold',yellow='Butter',red='Red',terra='Terracotta')
WOODS={'oak','birch','spruce','dark_oak','cherry','jungle','mangrove'}
# what a piece does: store=rows, seat/bed=height in the drawing, light, sink, works, w=on a wall, c=from the ceiling, surf=height of the top things stand on (it becomes a full block high), size=WxHxD, metal=colour of the fittings, mid=not against the wall, plain=its cloth is no choice
T='''King bed|bed=10.4
Queen bed|bed=10.4
Canopy bed|bed=10.4
Upholstered bed|bed=10.4
Platform bed|bed=8.4
Bunk bed|bed=9.6
Nightstand|store=1 surf=14
Bedside lamp|light mid
Dresser|store=4 surf=20.2
Wardrobe|store=6
Walk-in closet shelves|store=6 plain
Vanity table with mirror|store=2 light surf=15.2
Makeup chair|seat=11.4 mid
Full-length mirror|
Jewelry stand|mid
Jewelry box|store=1 mid
Decorative pillows|mid
Blankets and throws|mid
Bedroom bench|seat=11 mid
Reading chair|seat=11
Sectional sofa|seat=9.2 size=3x1x2
Loveseat|seat=9.2
Curved sofa|seat=8.6 size=3x1x2
Recliner|seat=9.2 metal=black size=1x1x1
Accent chair|seat=9.4
Bean bag|seat=8 mid
Ottoman|seat=9.2 mid
Coffee table|mid size=2x1x2
Side table|mid
TV stand|store=3 works
Bookshelf|store=3
Fireplace|light
Floor lamp|light mid
Wall shelves|store=1 w size=2x2x1
Display cabinet|store=3
Bar cart|store=1 mid
Decorative vases|mid
Kitchen island|store=4 surf=15.3
Bar stool|seat=19.4 mid
Round dining table|surf=14.4 mid
Square dining table|surf=14.6 mid
Rectangular dining table|surf=14.9 mid
Dining chair|seat=10.6 mid
Kitchen cabinets|store=6 surf=15.3
Refrigerator|store=6
Stove|store=1 works
Oven|store=2 works
Microwave|store=1 works mid
Dishwasher|store=2 works surf=15.2
Sink|store=1 sink surf=15.3
Coffee machine|works mid no=wood
Espresso machine|works mid
Toaster|works mid no=wood
Blender|works mid no=cloth
Air fryer|works mid
Kettle|works mid
Coffee bar cabinet|store=3 works surf=15.3
Wine rack|store=1 no=enamel
Pantry shelves|store=4 plain
Bathtub|seat=3 sink
Freestanding tub|seat=3 sink size=2x1x1
Shower|sink size=2x2x2
Glass shower enclosure|sink size=2x2x2
Double sink|store=3 sink surf=15.3
Bathroom vanity|store=2 sink surf=15.3
Toilet|seat=8
Medicine cabinet|store=1 w
Bathroom mirror|w
Towel rack|mid
Laundry hamper|store=2
Shelving unit|store=3
Makeup storage|store=1 no=enamel
Bathroom stool|seat=12 mid
Nail desk|store=1 light surf=13.4
Nail polish rack|w
Nail salon chair|seat=10 sink
Makeup station|store=2 light surf=15.2
Makeup organizer|mid
Skincare fridge|store=2 works
Skincare shelves|w
Hair styling station|store=1 light
Hair tool holder|mid no=enamel
Massage chair|seat=9 works
Pilates reformer|seat=10 mid
Yoga mats|mid
Exercise bench|seat=11 mid metal=white
Dumbbell rack|
Workout storage cabinet|store=4 plain
Computer desk|store=1 works surf=14.4
Gaming desk|works light surf=14.6 metal=black
Office chair|seat=10.8 mid
Gaming chair|seat=10.8 mid metal=white
L-shaped desk|store=1 works light surf=14.4 size=3x2x2
Filing cabinet|store=3
Desk lamp|light mid
Computer monitor|works mid
Keyboard|mid
Bookcase|store=4
Desk organizer|store=1 mid
Printer|works mid
Lounge chair|seat=9
Patio sofa|seat=8.6
Outdoor dining table|surf=14.5 mid
Outdoor chair|seat=8.6
Sun lounger|seat=8 mid
Hammock|seat=7 mid size=1x1x3
Porch swing|seat=8.6 c size=3x2x1
Outdoor fireplace|light no=enamel
Fire pit|light mid no=enamel
Garden bench|seat=8.4 metal=black
Pool lounger|seat=8 mid metal=white
Outdoor umbrella|mid size=1x3x1
Picnic table|seat=9.4 surf=15.6 mid size=3x1x2
Outdoor kitchen counter|store=3 sink surf=15.6
Indoor plant stand|mid
Books and magazines|mid
Wall clock|w
Picture frames|w plain size=1x1x1
Wall art|w plain size=2x1x1
Chandelier|light c size=1x1x1
Pendant light|light c size=1x2x1
Table lamp|light mid
Rug|mid
Curtains|w size=2x2x1
Room divider|mid size=2x2x1
Storage baskets|store=1 mid
Decorative tray|light mid
Candles|light mid
Flower arrangement|mid
Aquarium stand|store=1 works no=cloth
Pet bed|mid
Cat tree|mid
Dog house|mid size=1x1x1
Small dog bed|mid
Luxury pet bed|mid size=1x1x1
Cat tower|mid
Cat scratching post|mid
Pet feeding station|store=1 surf=13.2
Raised food bowls|mid
Pet house|mid size=1x1x1
Pet sofa|
Pet toy basket|store=1 mid'''
OPT={}
for l in T.split('\n'):
    n,q=l.split('|'); OPT[n]={a.split('=')[0]:(a.split('=')[1] if '=' in a else True) for a in q.split()}
assert len(OPT)==142 and all(i[2] in OPT for i in P.ITEMS), [i[2] for i in P.ITEMS if i[2] not in OPT]

FIXED=[]    # (texture, rgb, glow)
def fixed(tex,c,glow=0):
    k=(tex,'%02x%02x%02x'%c,glow)
    if k not in FIXED: FIXED.append(k)
    return -1-FIXED.index(k)
def fix(m):
    p,c=m[0],m[1:]
    if m in WOODS: return fixed('plank',{'dark_oak':(74,50,30),'oak':(178,144,88)}.get(m,(150,110,70)))
    if p=='~': return fixed('paint',CO[c])
    if p=='$': return fixed('cloth',CO[c])
    if p=='%': return fixed('marble' if m=='%marble' else 'black_marble',(255,255,255))
    if p=='=': return fixed('glass',CO.get(c,(255,255,255)))
    if p=='!': return fixed({'mirror':'mirror','screen':'screen','fire':'fire','water':'water','light':'glow'}.get(c,'glow'),(255,255,255) if c in('mirror','fire','water') else CO[c],0 if c in('mirror','water') else 1)
    if c in('gold','silver'): return fixed('metal',CO[c])
    if c=='water': return fixed('water',(255,255,255))
    return fixed('plain',CO[c])
def base(m):
    p,c=m[0],m[1:]
    if m in WOODS: return 'minecraft:%s_planks'%m
    if p=='~': return 'paint:'+c
    if p=='$': return 'cloth:'+c
    if p=='%': return 'top:'+c
    if p=='#': return ('metal:' if c in('gold','silver') else 'enamel:')+c
def area(b):
    x,y,z=[b[i+3]-b[i] for i in range(3)]; return 2*(x*y+y*z+x*z)
NOCLOTH={'$rope','$green','$dgreen','$fire','$water','$brown'}
def slots(boxes,op):
    """which materials the builder chooses: at most two woods, two cloths, a metal, two tops and an enamel"""
    A={}
    for b in boxes:
        if len(b)<10 or b[9]!=2: A[b[6]]=A.get(b[6],0)+area(b)
    tot=sum(A.values()); S={}; out=[]
    def take(kind,ms,n,least):
        if op.get('no')==kind: return
        for m in sorted(ms,key=lambda m:-A[m])[:n]:
            if A[m]>=least*tot: S[m]=len(out); out.append([kind,base(m)])
    take('wood',[m for m in A if m in WOODS or m[0]=='~'],2,.05)
    if 'plain' not in op: take('cloth',[m for m in A if m[0]=='$' and m not in NOCLOTH],2,.05)
    mt='#'+op['metal'] if 'metal' in op else '#gold' if '#gold' in A else '#silver'
    if mt in A: S[mt]=len(out); out.append(['metal','metal:'+mt[1:]])
    take('top',[m for m in A if m[0]=='%' or m=='#stone'],2,.03)
    for i in out:
        if i[1]=='enamel:stone': i[1]='top:stone'
    take('enamel',[m for m in A if m[0]=='#' and m not in S and m[1:] in NAMES],1,op.get('least',.16))
    return S,out
PARTS=['board','leg','front','cloth','fitting','top','enamel','glass','works','bulb','trim']
def build(name,boxes,op,no=0,room=''):
    vis=[b for b in boxes if len(b)<10 or b[9]!=2]
    lo=[min(b[i] for b in vis) for i in range(3)]; hi=[max(b[i+3] for b in vis) for i in range(3)]; d=[hi[i]-lo[i] for i in range(3)]
    if 'size' in op: N=[int(v) for v in op['size'].split('x')]
    else: N=[max(1,int(d[0]/16+.5)),1 if d[1]<=24.5 else max(2,int((d[1]+4)/16)),max(1,int(d[2]/16+.5))]
    if name=='prop': N=[1,1,1]
    # each side is stretched or pressed a little so that a row of pieces closes up without gaps
    sc=[1,1,1]
    if name!='prop':
        for i in(0,2):
            r=N[i]*16/d[i]; lim=(.78,1.36) if d[i]>18 or i==2 else (.88,1.13 if 'mid' not in op else 1)
            if i==2 and N[i]==1 and d[i]<=16 : lim=(.99,1)
            if lim[0]<=r<=lim[1]: sc[i]=r
        if name in('Dog house','Pet house'): sc=[16/d[0]*1.12]*3
    q=[]; surf=float(op.get('surf',0)); f1=16/surf if surf else 1; top=hi[1]; f2=1
    if surf and top>surf+3: f2=max(.7,min(1.05,(N[1]*16-16)/(top-surf))) if N[1]>1 else 1
    elif not surf and name!='prop' and N[1]>1 and top>N[1]*16: f1=max(.82,N[1]*16/top)
    ym=lambda y:(y*f1 if y<=surf+.01 else 16+(y-surf)*f2) if surf else y*f1
    H=N[1]*16; dy=0
    if 'w' in op and name!='prop': dy=H/2-(ym(lo[1])+ym(hi[1]))/2
    if 'c' in op: dy=H-ym(hi[1])
    if lo[1]<0 and not dy: dy=-ym(lo[1])
    wd=[d[i]*sc[i] for i in range(3)]; ox=(N[0]*16-wd[0])/2; oz=0 if 'mid' not in op else (N[2]*16-wd[2])/2
    if name=='prop': ox,oz=lo[0],lo[2]
    tx=lambda x:(x-lo[0])*sc[0]+ox; tz=lambda z:(z-lo[2])*sc[2]+oz; ty=lambda y:ym(y)+dy
    S,sl=slots(boxes,op); cloth=next((i for i,v in enumerate(sl) if v[0]=='cloth'),-1); comps=[]; need=[]
    def comp(slot,part,b):
        k=(slot,part)
        if k not in comps: comps.append(k); need.append([])
        need[comps.index(k)].append(b); return comps.index(k)
    fixarea=sum(area(b) for b in vis if b[6][0]=='@' or b[6] not in S); out=[]
    for b in boxes:
        m=b[6]; at=m[0]=='@'; m=m.lstrip('@'); st,eg,tag=(tuple(b[7:])+(0,1,0)[len(b)-7:])[:3]
        w,h,l=[b[i+3]-b[i] for i in range(3)]
        if not at and m in S:
            sn=S[m]; k=sl[sn][0]
            if k=='wood': pt='front' if tag else 'leg' if h>3.4*max(w,l) and max(w,l)<=3.2 else 'board'
            else: pt=dict(cloth='cloth',metal='fitting',top='top',enamel='enamel')[k]
            c=comp(sn,pt,b if tag!=2 else None); mt=sn
        else:
            sheer=m=='=pink' and cloth>=0; mt=100+cloth if sheer else fix(m)
            c=comp(-1,'glass',b) if m[0]=='=' and not sheer or m=='!mirror' else comp(-1,'bulb',b) if m=='!light' else comp(-1,'works',b) if 'works' in op and m[0]=='!' else -2 if m[0]=='!' else -3
            if sheer: c=comp(cloth,'cloth',b)
        if name!='prop' and m=='!light' or m=='!fire': tag=3 if m=='!fire' else 0
        gr=int(np.argmax([w,h,l])); out.append([tx(b[0]),ty(b[1]),tz(b[2]),tx(b[3]),ty(b[4]),tz(b[5]),mt,c,gr,eg,tag,m])
    if 'works' in op and not any(c[1]=='works' for c in comps): comps.append((-1,'works')); need.append([])
    if 'light' in op and not any(c[1]=='bulb' for c in comps) and not any(b[11]=='!fire' for b in out): comps.append((-1,'bulb')); need.append([])
    if not comps or any(b[7]==-3 for b in out) and fixarea>.12*sum(area(b) for b in vis): comps.append((-1,'trim')); need.append([]); 
    tr=next((i for i,c in enumerate(comps) if c[1]=='trim'),-1); wk=next((i for i,c in enumerate(comps) if c[1]=='works'),-1)
    for b in out:
        if b[7]==-3: b[7]=tr
        elif b[7]==-2: b[7]=wk if wk>=0 and b[11]!='!fire' else -1
    cs=[]
    for (s,p),bs in zip(comps,need):
        bs=[b for b in bs if b]; a=sum(area(b) for b in bs); n=len(bs)
        c=dict(board=lambda:max(1,min(16,round(a/190))),leg=lambda:max(1,min(8,n)),front=lambda:max(1,min(6,round(sum(1 for b in bs if area(b)>30)/(2 if 'd' in op else 1.6)))),cloth=lambda:max(1,min(8,round(a/420))),fitting=lambda:max(1,min(4,round(n/5))),top=lambda:max(1,min(6,round(a/480))),enamel=lambda:max(1,min(6,round(a/420))),glass=lambda:max(1,min(4,round(a/700))),works=lambda:1,bulb=lambda:max(1,min(3,round(n/6))),trim=lambda:1)[p]()
        cs.append([s,PARTS.index(p),int(c)])
    # cut along the block borders, give every bit to its block, drop the faces nobody can see
    bits=[]
    for b in out:
        cuts=[]
        for i in range(3):
            v=[b[i]]+[k*16 for k in range(-2,N[i]+3) if b[i]+.02<k*16<b[i+3]-.02]+[b[i+3]]; cuts.append(list(zip(v,v[1:])))
        for x in cuts[0]:
            for y in cuts[1]:
                for z in cuts[2]:
                    if min(x[1]-x[0],y[1]-y[0],z[1]-z[0])<.012: continue
                    bits.append([x[0],y[0],z[0],x[1],y[1],z[1]]+b[6:11]+[b[11],[b[i] for i in range(6)]])
    B=np.array([b[:6] for b in bits]); solid=np.array([b[11][0]!='=' for b in bits]); tg=np.array([b[10] for b in bits]); CP=np.array([b[7] for b in bits]); cells=[[] for _ in range(N[0]*N[1]*N[2])]; quads=0
    for n,b in enumerate(bits):
        mask=0; own=b[12]
        for i in range(3):
            j,k=[v for v in range(3) if v!=i]
            for side in(0,1):
                p=b[i+3*side]+(.03 if side else -.03); vis_=False
                near=solid&((tg==0)|(tg==b[10]))&(B[:,i]<p)&(B[:,i+3]>p)&(B[:,j]<b[j+3])&(B[:,j+3]>b[j])&(B[:,k]<b[k+3])&(B[:,k+3]>b[k]); near[n]=False
                Q=B[near]
                if b[11][0]=='=':
                    s=~solid&(B[:,i]<p)&(B[:,i+3]>p)&(B[:,j]<=b[j]+.02)&(B[:,j+3]>=b[j+3]-.02)&(B[:,k]<=b[k]+.02)&(B[:,k+3]>=b[k+3]-.02); s[n]=False
                    if s.any(): continue
                if len(Q):
                    ds=[(u,v) for u in(.02,.2,.4,.6,.8,.98) for v in(.02,.2,.4,.6,.8,.98)]
                    for u,v in ds:
                        a,c=b[j]+(b[j+3]-b[j])*u,b[k]+(b[k+3]-b[k])*v
                        if not ((Q[:,j]<a)&(Q[:,j+3]>a)&(Q[:,k]<c)&(Q[:,k+3]>c)).any(): vis_=True; break
                else: vis_=True
                if vis_: mask|=1<<(i*2+side); quads+=1
        if not mask: continue
        # which of the four edges of each side are real edges of the box, not cuts
        real=0
        for i in range(6): real|=(1<<i) if abs(b[i]-own[i])<.01 else 0
        c=[max(0,min(N[i]-1,int(math.floor((b[i]+b[i+3])/32)))) for i in range(3)]; i=c[0]+c[2]*N[0]+c[1]*N[0]*N[2]
        cells[i].append([round((b[a]-c[a%3]*16)*100) for a in range(6)]+[b[6],b[7],b[8],int(b[9]>=.45),b[10],mask,real])
    shapes=[]
    for i in range(len(cells)):
        c=(i%N[0],i//(N[0]*N[2]),i//N[0]%N[2]); shapes.append(shape([b for b in cells[i] if b[10] in(0,1)],c,N))
    seats=op.get('seat') or op.get('bed'); sy=round(ty(float(seats))*100) if seats else -1
    bk=dict(id=re.sub('[^a-z0-9]+','_',name.lower()).strip('_'),name=name,no=no,room=room,size=N,mount='wall' if 'w' in op else 'ceiling' if 'c' in op else 'floor',seat=sy if 'seat' in op else -1,bed=sy if 'bed' in op else -1,rows=int(op.get('store',0)),light='light' in op,sink='sink' in op,doors=any(b[10]==2 for b in out),slots=sl,parts=cs,cells=cells,shapes=shapes)
    return bk,quads
def shape(bs,c,N):
    """what one bumps into: the boxes on a grid of 2 pixels, joined into as few boxes as possible"""
    if not bs: return []
    lo=[min(b[i] for b in bs)/100 for i in range(3)]; hi=[max(b[i+3] for b in bs)/100 for i in range(3)]
    hi[0]=min(hi[0],16);hi[2]=min(hi[2],16);lo[0]=max(0,lo[0]);lo[2]=max(0,lo[2]);lo[1]=max(0,lo[1]);hi[1]=min(hi[1],24 if c[1]==N[1]-1 else 16)
    if hi[0]-lo[0]<.3 or hi[1]-lo[1]<.3 or hi[2]-lo[2]<.3: lo=[min(lo[i],15.5) for i in range(3)]; hi=[max(hi[i],lo[i]+.5) for i in range(3)]
    bound=[round(v*100) for v in lo+hi]
    if hi[1]-lo[1]<4 or hi[0]-lo[0]<4 or hi[2]-lo[2]<4: return [bound]
    G=np.zeros((8,12,8),bool)
    for b in bs:
        r=[]
        for i in range(3): a,z=b[i]/200,b[i+3]/200; r.append((max(0,int(round(a))),max(int(round(z)),int(math.floor(a))+1)))
        G[r[0][0]:r[0][1],r[1][0]:r[1][1],r[2][0]:r[2][1]]=True
    if c[1]<N[1]-1: G[:,8:]=False
    out=[]
    while G.any():
        x,y,z=[int(v) for v in np.argwhere(G)[0]]; a=x+1
        while a<8 and G[a,y,z]: a+=1
        e=z+1
        while e<8 and G[x:a,y,e].all(): e+=1
        h=y+1
        while h<12 and G[x:a,h,z:e].all(): h+=1
        G[x:a,y:h,z:e]=False; out.append([x*200,y*200,z*200,a*200,h*200,e*200])
    if len(out)>28: return [bound]
    return out
pcs=[]; tot=[]
for no,room,name,bx in P.ITEMS: b,q=build(name,bx,OPT[name],no,room); pcs.append(b); tot.append((q,name))
assert len({p['id'] for p in pcs})==142

# ---------- tools and parts, drawn the same way
gear=lambda x,y,m: disc(x,y,3,7,8.6,m)+sum([o(x+3.4*math.cos(k*math.pi/3)-.7,y+3.4*math.sin(k*math.pi/3)-.7,7,x+3.4*math.cos(k*math.pi/3)+.7,y+3.4*math.sin(k*math.pi/3)+.7,8.6,m,0,0) for k in range(6)],[])+disc(x,y,1,8.6,9,'@#black')
saw=sum([o(1+k*.35,3.2+k*.9,7.7,11.2,4.1+k*.9,8.3,'@#silver',0,0) for k in range(5)],[])+sum([o(1.2+k*1.2,2.5,7.75,1.9+k*1.2,3.2,8.25,'@#silver',0,0) for k in range(8)],[])+o(10.6,2.6,7,12.4,9,9,'@dark_oak')+o(12.4,7.4,7,15.2,9,9,'@dark_oak')+o(12.4,2.6,7,15.2,4,9,'@dark_oak')+o(14,4,7,15.6,7.4,9,'@dark_oak')
PROPS=dict(
 plank=o(0,6.6,5.4,16,8.4,10.2,'oak'), board=o(1.5,6.9,2.6,14.5,8.1,13.4,'oak'),
 leg=o(6.4,0,6.4,9.6,3,9.6,'oak')+cy(8,8,1,3,4,'oak')+cy(8,8,1.7,4,6,'oak')+cy(8,8,1.2,6,11,'oak')+cy(8,8,1.8,11,12.4,'oak')+o(6.2,12.4,6.2,9.8,16,9.8,'oak'),
 front=o(1.5,1.5,7,14.5,14.5,8.4,'oak')+o(3.6,3.6,8.4,12.4,12.4,9,'oak')+o(1.5,1.5,8.4,3,14.5,8.9,'oak')+o(13,1.5,8.4,14.5,14.5,8.9,'oak'),
 cloth=disc(7,8.6,4.6,1.5,14.5,'$pink')+o(7,4,1.5,15.5,4.8,14.5,'$pink'), paint=cy(8,8,4.8,2,10.5,'@#silver')+cy(8,8,5,4,8.4,'#pink')+ring(8,8,5.1,4.2,10.5,11.4,'@#silver')+cy(8,8,4.2,10.5,10.9,'#pink')+o(3,5,12.4,13,9,12.9,'#pink')+o(12,10.6,7.4,13.6,15,8.6,'@dark_oak')+o(12,9.6,7.2,13.6,10.8,8.8,'#pink'),
 fitting=o(2,9,7,3.4,13,8,'#gold')+o(12.6,9,7,14,13,8,'#gold')+o(2,10.4,8,14,11.8,9.6,'#gold')+disc(5,4.6,2.4,7,8,'#gold')+disc(5,4.6,1.5,8,9.6,'#gold')+disc(11,4.6,2.4,7,8,'#gold')+disc(11,4.6,1.5,8,9.6,'#gold'),
 top=o(.6,6.4,.6,15.4,9,15.4,'%marble'), enamel=o(1.4,7,1.4,14.6,7.8,14.6,'#pink')+o(2.4,7.8,2.4,13.6,8.1,13.6,'#pink'),
 works=o(1.6,2,5.4,14.4,14,7,'@#silver')+gear(6,9.6,'@#gold')+gear(10.6,6,'@#terra')+o(3,3,7,6,5,8,'@#red'), bulb=ball(8,10,8,4,'@!light',7)+cy(8,8,2,4.4,6.4,'@#silver')+cy(8,8,1.4,2.8,4.4,'@#gray'),
 trim=o(2,1,3,14,8,13,'@$cream')+o(7,1,2.8,9,8.2,13.2,'@$hot')+o(2,8,3,14,8.3,13,'@$cream')+P.flow(8,8.3,8),
 hand_saw=saw, hand_plane=o(1.6,4,6,14.4,7.2,10,'@oak')+o(7,5.4,6.6,8.2,11.4,9.4,'@#silver')+o(10.6,7.2,7,12.4,10.6,9,'@dark_oak')+o(9.8,9.6,7,12.4,11.2,9,'@dark_oak')+ball(4,8.6,8,1.5,'@dark_oak',4),
 chisel=mv(o(7,1,7.6,9,8,8.4,'@#silver')+o(7.4,8,7.4,8.6,9,8.6,'@#gold')+o(6.8,9,6.8,9.2,15.4,9.2,'@dark_oak')), mallet=o(3,9.4,5.4,13,15,10.6,'@oak')+o(7.2,0,7.2,8.8,9.4,8.8,'@dark_oak'),
 pattern_book=o(3,1,6.6,13,15,7.2,'@$hot')+o(3.4,1.4,7.2,12.8,14.6,8.8,'@$white')+o(3,1,8.8,13,15,9.4,'@$hot')+o(2.6,1,6.6,3.4,15,9.4,'@#gold')+o(6,5,9.4,10,6,9.6,'@#gold')+o(6,6,9.4,7,9,9.6,'@#gold')+o(9,6,9.4,10,8,9.6,'@#gold')+o(6,7.4,9.4,10,8.2,9.6,'@#gold'))
def horse():
    r=o(0,11,6.6,16,13,9.4,'spruce')
    for x in(1.4,12.6):
        for s in(0,1):
            for k in range(6): z=3+k*.65 if s==0 else 11-k*.65; r+=o(x,k*1.9,z,x+2,k*1.9+1.9,z+2,'oak',k%4,0)
        r+=o(x+.4,3.4,4.6,x+1.6,4.6,11.4,'oak')
    return r
def bench(): return P.lg('oak',12,0,32,0,16,3)+o(2,3,2,30,4.4,14,'oak')+P.top('spruce',12.4,0,32,0,16,3.6,4)+o(3,8.4,13,29,12.4,14.4,'oak')+o(32,8,4,33.4,14,12,'spruce')+o(33.4,10,7.4,35,11,8.6,'@#silver')+o(24,4.4,5,28,7.4,11,'@$rope')
props=[]
for k,bx in PROPS.items():
    b,q=build('prop',bx,dict(least=.01) if k=='paint' else {}); b=dict(id=k,slots=b['slots'],cells=b['cells']); props.append(b)
wk=[]
for k,n,bx in(('sawhorse','Sawhorse',horse()),('carpenters_bench',"Carpenter's Bench",bench())):
    b,q=build(n,bx,dict(size='2x1x1') if 'bench' in k else dict(size='1x1x1')); b.update(id=k,parts=[],doors=False,room='Workshop'); wk.append(b)
def write(p,d):
    p=os.path.join(ROOT,p); os.makedirs(os.path.dirname(p),exist_ok=True)
    open(p,'w',encoding='utf-8',newline='\n').write(d if isinstance(d,str) else json.dumps(d,indent=1,ensure_ascii=False)+'\n')
for d in('assets','data'):
    import shutil; shutil.rmtree(os.path.join(ROOT,d),ignore_errors=True)
write(M+'/pieces.json',json.dumps(dict(fixed=[list(f) for f in FIXED],parts=PARTS,colors={k:'%02x%02x%02x'%CO[k] for k in NAMES},pieces=pcs,work=wk,props=props),separators=(',',':')))

# ---------- pictures
rng=np.random.default_rng(11); TX='assets/%s/textures/block/'%M
def img(n,a,mc=None):
    p=os.path.join(ROOT,TX+n+'.png'); os.makedirs(os.path.dirname(p),exist_ok=True); a=np.clip(a,0,255).astype('uint8'); Image.fromarray(a).save(p)
    if mc: write(TX+n+'.png.mcmeta',{'animation':mc})
def gray(g): g=np.asarray(g,float); return np.stack([g,g,g,np.full(g.shape,255.)],2)
g=np.full((16,16),246.)
for y in range(16):
    for k in range(5): a=rng.integers(0,16); n=rng.integers(3,9); g[y,[(a+i)%16 for i in range(n)]]-=rng.integers(4,13)
    if y%8==7: g[y]-=16
img('paint',gray(g)); g2=g.copy(); g2[3::4]-=22; img('plank',gray(g2))
c=np.full((16,16),240.)+rng.uniform(-7,7,(16,16)); c[::2,::2]+=6; c[1::2,1::2]+=6; c[::2,1::2]-=5; img('cloth',gray(c)); img('plain',gray(np.full((16,16),250.)+rng.uniform(-3,3,(16,16))))
m=np.array([[226+22*math.sin((x+y)*math.pi/8) for x in range(16)] for y in range(16)])+rng.uniform(-4,4,(16,16)); img('metal',gray(m))
VE=[(0,3),(1,4),(2,4),(3,5),(4,6),(5,6),(6,7),(7,9),(8,10),(9,10),(10,11),(11,13),(12,14),(9,2),(10,1),(11,2),(12,3),(13,3),(14,4),(3,12),(4,13),(5,15),(14,9),(15,10)]
for n,b,v in(('marble',(242,240,241),(204,198,206)),('black_marble',(52,50,56),(116,110,122)),('pink_marble',(246,212,222),(222,164,184)),('stone',(150,148,152),(136,134,138))):
    a=np.ones((16,16,4))*np.array(b+(255,)); a[...,:3]+=rng.uniform(-2.5,2.5,(16,16,1))*(3 if n=='stone' else 1)
    for x,y in VE: a[y,x,:3]=v; a[(y+1)%16,x,:3]=(a[(y+1)%16,x,:3]+np.array(v))/2
    img(n,a)
a=np.ones((16,16,4))*np.array((212,232,240,70)); 
for x,y in((2,5),(3,4),(4,3),(5,2),(3,6),(4,5),(5,4),(6,3),(10,12),(11,11),(12,10)): a[y,x]=(255,255,255,130)
img('glass',a)
a=np.zeros((16,16,4)); a[...,3]=255
for y in range(16):
    for x in range(16): t=(x+y)/30; a[y,x,:3]=np.array((190,216,232))*(1-t)+np.array((232,244,250))*t
    for q,s in((5,26),(6,18),(12,14)):
        for x in range(16):
            if (x+y)%16==q: a[y,x,:3]+=s
img('mirror',a); a=gray(np.full((16,16),255.)); img('glow',a)
a=gray(np.full((16,16),226.)); a[2:14:3,2:12,:3]=255; a[5,2:7,:3]=255; img('screen',a)
W=[];F=[]
for t in range(8):
    a=np.ones((16,16,4))*np.array((110,186,226,255)); 
    for y in range(16):
        for x in range(16): a[y,x,:3]+=14*math.sin((x+t*2)*math.pi/8+math.sin(y*math.pi/8)*2)+8*math.sin((y*2-t*2)*math.pi/8)
    W.append(a); f=np.zeros((16,16,4)); f[...,3]=255
    for y in range(16):
        for x in range(16): h=(15-y)/15+.18*math.sin((x*2+t*2+y)*math.pi/8); f[y,x,:3]=(255,235,150) if h<.3 else (255,196,80) if h<.6 else (255,140,46) if h<.9 else (232,92,34)
    F.append(f)
img('water',np.concatenate(W),{'frametime':5,'interpolate':True}); img('fire',np.concatenate(F),{'frametime':3})
a=np.zeros((16,16,4)); a[...]=(150,205,255,58); a[::8]=(225,242,255,120); a[:,::8]=(225,242,255,120); img('ghost',a)

# ---------- blocks, items, names
A='assets/%s/'%M; L={'itemGroup.'+M:"Woodworker's Haven",'itemGroup.'+M+'.parts':"Woodworker's Workshop"}
write(A+'models/block/piece.json',{'textures':{'particle':M+':block/paint',**{t:M+':block/'+t for t in('paint','plank','cloth','plain','metal','marble','black_marble','pink_marble','stone','glass','mirror','glow','screen','water','fire','ghost')}}})
ids=[p['id'] for p in pcs]+[w['id'] for w in wk]; names={p['id']:p['name'] for p in pcs+wk}
for i in ids: write(A+'blockstates/%s.json'%i,{'variants':{'':{'model':M+':block/piece'}}}); L['block.%s.%s'%(M,i)]=' '.join(w if w in('and','with','in') else w[0].upper()+w[1:] for w in names[i].split(' '))
for i in ids+list(PROPS): write(A+'models/item/%s.json'%i,{'parent':M+':block/piece'})
IT=dict(plank='Plank',board='Board',leg='Turned Leg',front='Joined Front',cloth='Fabric',paint='Paint',fitting='Fittings',top='Top',enamel='Enamel Sheet',works='Clockworks',bulb='Bulb',trim='Trimmings',hand_saw='Hand Saw',hand_plane='Hand Plane',chisel='Chisel',mallet='Joiner\'s Mallet',pattern_book='Pattern Book')
for k,v in IT.items(): L['item.%s.%s'%(M,k)]=v
for k,v in NAMES.items(): L['finish.woodworkershaven.'+k]=v
L.update({'finish.woodworkershaven.silver':'Silver','finish.woodworkershaven.rose':'Rose Gold','finish.woodworkershaven.marble':'White Marble','finish.woodworkershaven.blackmarble':'Black Marble','finish.woodworkershaven.pinkmarble':'Pink Marble','finish.woodworkershaven.stone':'Stone','part.woodworkershaven.glass':'Glass Pane','entity.woodworkershaven.seat':'Seat'})
SAY=json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'words.json'),encoding='utf-8')); L.update(SAY)
write(A+'lang/en_us.json',L)
R='data/%s/recipe/'%M; I=lambda s: {'tag':s[1:]} if s[0]=='#' else {'item':s if ':' in s else 'minecraft:'+s}
def res(i,n=1,f=None): r={'id':M+':'+i,'count':n}; f and r.update(components={M+':finish':[f]}); return r
def shaped(name,rows,key,out): write(R+name+'.json',{'type':'minecraft:crafting_shaped','category':'misc','pattern':rows,'key':{k:I(v) for k,v in key.items()},'result':out})
def shapeless(name,ing,out): write(R+name+'.json',{'type':'minecraft:crafting_shapeless','category':'misc','ingredients':[I(i) for i in ing],'result':out})
shaped('hand_saw',['IIT','  T'],dict(I='iron_ingot',T='stick'),res('hand_saw')); shaped('hand_plane',[' T ','PIP'],dict(I='iron_ingot',T='stick',P='#minecraft:planks'),res('hand_plane')); shaped('chisel',['N','I','T'],dict(N='iron_nugget',I='iron_ingot',T='stick'),res('chisel')); shaped('mallet',['LLL',' T ',' T '],dict(L='#minecraft:logs',T='stick'),res('mallet'))
shapeless('pattern_book',['book','#minecraft:planks','iron_nugget'],res('pattern_book')); shaped('sawhorse',['TLT','T T'],dict(T='stick',L='#minecraft:logs'),res('sawhorse')); shaped('carpenters_bench',['LLL','PCP','P P'],dict(L='#minecraft:logs',P='#minecraft:planks',C='crafting_table'),res('carpenters_bench'))
DY=dict(white=['white'],cream=['white','yellow'],beige=['white','brown'],brown=['brown'],walnut=['brown','black'],black=['black'],pink=['pink'],hot=['magenta'],sage=['lime','gray'],lav=['purple','white'],blue=['light_blue'],gray=['gray'],gold=['yellow','orange'],yellow=['yellow'],red=['red'],terra=['orange'])
shaped('cloth',['SWS'],dict(S='string',W='#minecraft:wool'),res('cloth',4,'cloth:white')); shapeless('enamel',['iron_ingot','clay_ball','clay_ball'],res('enamel',4,'enamel:white'))
for c,d in DY.items():
    dy=['#c:dyes/'+x for x in d]
    shapeless('paint_'+c,['glass_bottle','clay_ball']+dy,res('paint',4,'paint:'+c))
    shapeless('cloth_'+c,[M+':cloth']*4+dy,res('cloth',4,'cloth:'+c)); shapeless('enamel_'+c,[M+':enamel']*4+dy,res('enamel',4,'enamel:'+c))
shaped('fitting_gold',['N N',' N '],dict(N='gold_nugget'),res('fitting',2,'metal:gold')); shaped('fitting_silver',['N N',' N '],dict(N='iron_nugget'),res('fitting',2,'metal:silver')); shaped('fitting_rose',['N N',' C '],dict(N='gold_nugget',C='copper_ingot'),res('fitting',4,'metal:rose')); shaped('fitting_black',['N N',' C '],dict(N='iron_nugget',C='#minecraft:coals'),res('fitting',2,'metal:black')); shaped('fitting_white',['N N',' C '],dict(N='iron_nugget',C='#c:dyes/white'),res('fitting',2,'metal:white'))
shaped('top_marble',['CQC'],dict(C='calcite',Q='quartz'),res('top',4,'top:marble')); shaped('top_blackmarble',['CQC'],dict(C='polished_blackstone',Q='quartz'),res('top',4,'top:blackmarble')); shaped('top_pinkmarble',['CDC','DQD','CDC'],dict(C='calcite',Q='quartz',D='#c:dyes/pink'),res('top',8,'top:pinkmarble')); shaped('top_stone',['CCC'],dict(C='polished_andesite'),res('top',4,'top:stone'))
shaped('works',['NCN','CRC','NCN'],dict(N='iron_nugget',C='copper_ingot',R='redstone'),res('works',2)); shaped('bulb',['GGG','GDG',' N '],dict(G='glass_pane',D='glowstone_dust',N='iron_nugget'),res('bulb',4)); shapeless('trim',['paper','string','#minecraft:small_flowers'],res('trim',4))
write('data/minecraft/tags/block/mineable/axe.json',{'values':[M+':'+i for i in ids]})
print(len(pcs),'pieces, faces',sum(t[0] for t in tot),'most',sorted(tot)[-6:]); print(os.path.getsize(os.path.join(ROOT,M+'/pieces.json'))//1024,'KB')
if '-v' in sys.argv:
    for p in pcs: print(p['no'],p['id'],p['size'],p['mount'],'seat',p['seat'],'bed',p['bed'],[s[1] for s in p['slots']],' '.join('%s%s x%d'%(PARTS[c[1]],'' if c[0]<0 else c[0],c[2]) for c in p['parts']),'shape',max(len(s) for s in p['shapes']))
os.makedirs(os.path.join(ROOT,'data/woodworkershaven/structure'),exist_ok=True); import shutil; shutil.copy(os.path.join(os.path.dirname(os.path.abspath(__file__)),'arena.nbt'),os.path.join(ROOT,'data/woodworkershaven/structure/arena.nbt'))
