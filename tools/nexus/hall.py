"""The Assembly Hall: turns its three sizes and its crew into mesh files, and writes down where everything stands.
usage: python tools/nexus/hall.py        (from the root of the repository, after export.py)"""
import os,sys,struct,math
sys.path.insert(0,os.path.join(os.getcwd(),'tools','nexus'))
import export as E
from export import *
def h(c): return (c>>16&255,c>>8&255,c&255)
FR={1:(0x6E7C88,0xD87E30,0xFFC46C),2:(0x4C5474,0x7C88D8,0xC4D4FF),3:(0x3A3444,0xE0B050,0xDCA4FF)}
def new(n,c,noise=5,em=0,tile=False):
    a=flat(n,h(c),noise,em); E.OURS.add(n)
    if tile: a[0,:,:3]*=.8; a[:,0,:3]*=.8; a[1,1:,:3]*=1.1
    return n
for t,(f,r,l) in FR.items(): new(f'hall_frame_{t}',f); new(f'hall_trim_{t}',r); new(f'hall_light_{t}',l,4,1)
new('hall_floor',0x4A5560,4,0,True); new('hall_wall',0x303A43,4,0,True); new('hall_dark',0x252D35,4); new('hall_steel',0x74828E,6); new('hall_grey',0x98A4AE,6); new('hall_green',0x7CE08A,4,1); new('hall_cyan',0x9CE8F8,4,1); new('hall_warm',0xFFC070,4,1); new('hall_red',0xD84A3A,5); new('hall_crate',0xB07C44,8)
SIZE={1:(9,8),2:(15,10),3:(23,14)}
def pad(m,x,y,z,t):
    fr,tr,li=f'hall_frame_{t}',f'hall_trim_{t}',f'hall_light_{t}'; bx(m,x,y,z,3,.18,3,fr); bx(m,x,y+.18,z,2.8,.07,2.8,'hall_dark')
    for a in(-1,1): bx(m,x,y+.04,z+a*1.5,2.96,.1,.06,li,em=True); bx(m,x+a*1.5,y+.04,z,.06,.1,2.96,li,em=True)
    for a in(-1,1):
        for b in(-1,1): bx(m,x+a*1.36,y+.18,z+b*1.36,.24,.4,.24,'hazard')
def nest(m,x,y,z,t): bx(m,x,y,z,1.25,.12,.95,'hall_dark'); bx(m,x,y+.02,z+.5,1.1,.08,.05,'hall_green',em=True); bx(m,x,y-.3,z-.32,.16,.3,.3,'hall_steel')
def hall(t):
    m=M(); W,D=SIZE[t]; w=W/2; fr,tr,li=f'hall_frame_{t}',f'hall_trim_{t}',f'hall_light_{t}'; mid=-(D-1)/2; back=-(D-1)-.5; PAD=[];NEST=[];BAY=[]
    H={1:5.5,2:6,3:11.5}[t]; fl=[.25] if t<3 else [.25,5.75]
    bx(m,0,0,mid-.05,W,.25,D-.1,'hall_floor'); bx(m,0,0,.45,W,.25,.1,tr); bx(m,0,.25,back+.275,W,H-.29,.55,'hall_wall')
    # pillars along the wall and at the front, and beams from one to the other
    n={1:3,2:4,3:5}[t]; xs=[-w+.3+(W-.6)*i/(n-1) for i in range(n)]
    for x in xs:
        bx(m,x,.25,back+.7,.6,H-.31,.4,fr)
        bx(m,x,H-.4,mid,.4,.37,D-1.3,fr); bx(m,x,H-.46,mid,.12,.06,D-1.4,li,em=True)
    for x in(-w+.3,w-.3):
        bx(m,x,.25,.19,.58,H-.30,.58,fr); bx(m,x,.25,.12,.6,.35,.7,tr)
        # a low wall at the sides
        if not(t==3 and x>0): bx(m,x,.25,mid,.5,.85,D-1.2,fr); bx(m,x+(.02 if x<0 else -.02),1.1,mid,.54,.1,D-1.2,tr)
    bx(m,0,H-.5,.2,W,.5,.6,tr); bx(m,0,H-.5,back+.5,W,.5,.9,tr); bx(m,0,H-.56,.2,W-1.4,.06,.2,li,em=True)
    for a in(-1,1): bx(m,a*(w-.3),H-.45,mid,.5,.43,D-1.2,tr)
    # a strip of roof over the machines
    bx(m,0,H-.15,back+1.7,W-.4,.14,3.1,'hall_dark')
    if t==3:
        # the upper floor is open where the stairs come up, and has a rail
        y=5.; bx(m,-1,y,-6.5+.0,W-2,.75,11,'hall_floor',top='hall_floor'); bx(m,w-1,y,-12,2,.75,2,'hall_floor'); bx(m,-1,y+.75,-1.25,W-2.1,.6,.5,fr); bx(m,-1,y+1.35,-1.25,W-2.1,.1,.56,tr); bx(m,-1,y+.2,-.98,W-2,.3,.06,li,em=True)
        for x in xs[1:-1]: bx(m,x,.25,-1.4,.5,4.75,.5,fr)
        bx(m,w-2.05,y+.75,-6.2,.12,.8,9.4,tr); bx(m,-1,y,-12.5,W-2,.75,1.1,'hall_floor')
        for i in range(10): bx(m,w-1,.25+.5*i,-1-i,2,.5,1,'hall_floor'); bx(m,w-1,.25+.5*i+.4,-1-i+.5,1.9,.06,.05,tr)
        for a in(-.9,.92): 
            for i in range(10): bx(m,w-1+a,.1+.5*i,-1-i,.14,.55,1.02,fr)
    px={1:[0],2:[-5,0,5],3:[-9,-4,1,6]}[t]; pz={1:-3,2:-4,3:-6}[t]
    for f in fl:
        for x in px: pad(m,x,f,pz,t); PAD.append((x,f+.25,pz))
        # machines stand along the wall, the nests of the crew hang above them
        k={1:8,2:16,3:16}[t]; L=W-1.6 if t<3 else W-3.4; o=0 if t<3 else -.9; s=L/k; bx(m,o,f,back+1.35,L+.2,.12,1.1,'hall_dark'); bx(m,o,f+.02,back+1.92,L+.1,.08,.05,li,em=True)
        for i in range(k): BAY.append((o-L/2+s*(i+.5),f+.12,back+1.35,min(.95,s*.96)))
        q={1:4,2:6,3:8}[t]; rows=1 if t==1 else 2
        for r in range(rows):
            for i in range(q): x=o-L/2+L/q*(i+.5); yy=f+2.35+r*1.45; nest(m,x,yy,back+1.1,t); NEST.append((x,yy+.12+.38,back+1.15))
    return m,PAD,NEST,BAY,H
flat('p_white',(226,230,236),5)
# ---- the crew, 1/16 of a block at a time, the middle of the underside at 0. The body takes its colour in the game
def crew(kind):
    m=M()
    def b(x0,y0,z0,x1,y1,z1,t,em=False,rot=None): bx(m,(x0+x1)/32,y0/16,(z0+z1)/32,(x1-x0)/16,(y1-y0)/16,(z1-z0)/16,t,rot=rot,em=em)
    lamp='hall_warm' if kind=='torch' else 'hall_cyan'
    b(-6,0,-5,6,5,5,'p_white'); b(-4,5,-3,4,7,3,'hall_steel'); b(-4,1.5,5,4,3.5,5.6,lamp,True); b(-5,-1,-4,5,0,4,'hall_dark')
    for sx in(-1,1):
        for sz in(-1,1): X,Z=sx*10,sz*6; b(X-3.5,3,Z-3.5,X+3.5,5,Z+3.5,'hall_dark'); b(X-2,2,Z-2,X+2,3,Z+2,lamp,True)
        b(min(sx*6,sx*9.5),2.8,-1,max(sx*6,sx*9.5),4.4,1,'hall_grey'); b(sx*9-.8,3,-2.6,sx*9+.8,4.2,2.6,'hall_grey')
    if kind=='carrier': b(-5.6,-2,-3,-5,1,3,'hall_steel'); b(5,-2,-3,5.6,1,3,'hall_steel')
    if kind=='placer':
        for s in(-1,1): b(s*5-1,-8,-1.5,s*5+1,-1,1.5,'hall_grey'); b(s*4.2-1,-9,-1.5,s*4.2+1,-7.6,1.5,'hall_steel')
    if kind=='welder':
        b(-1.5,-5,-1.5,1.5,-1,1.5,'hall_dark'); R=RX(-.6); bx(m,0,-.56-.25,.17,.12,.5,.12,'hall_grey',rot=R); bx(m,0,-.86,.32,.17,.17,.17,'hall_cyan',em=True,rot=R)
    if kind=='torch': b(-5,-5,-2,-2,-1,3,'hall_red'); b(-1.5,-7,-1.5,1.5,-1,1.5,'hall_dark'); b(-1,-7.6,-1,1,-7,1,'hall_grey')
    return m
# ---- the Rune Pod: one pad on a small floor at the side of the hall, with a spire that hovers over it
RUNE=[0xB884FF,0xE0524E,0x8CD4FF,0x86DC7C,0xD8A6E8,0xF2C45A]
new('hall_pod_floor',0x3A3650,4,0,True); new('hall_pod_stone',0x37324C,5); new('hall_pod_slate',0x524A74,6); new('hall_pod_gold',0xD8A848,8); new('hall_pod_violet',0x7450BE,6); new('hall_pod_glow',0xDCCBFF,4,1)
for i,c in enumerate(RUNE): new(f'hall_pod_rune_{i}',c,4,1)
def pod():
    m=M(); bx(m,0,0,0,5,.25,5,'hall_pod_floor')
    bx(m,2.43,.0,0,.13,.31,4.98,'hall_pod_gold'); bx(m,0,0,2.43,4.98,.31,.13,'hall_pod_gold'); bx(m,0,0,-2.43,4.98,.31,.13,'hall_pod_gold')
    bx(m,0,.25,0,2.96,.2,2.96,'hall_pod_stone'); bx(m,0,.45,0,2.6,.05,2.6,'hall_pod_slate')
    for i in range(12): a=i*math.tau/12; bx(m,round(math.cos(a)*1.02*16)/16,.5,round(math.sin(a)*1.02*16)/16,.2,.02,.13,'hall_pod_glow',em=True)
    for i,(a,b) in enumerate(((-1,-1),(1,-1),(1,1),(-1,1))): bx(m,a*1.3,.25,b*1.3,.3,.46,.3,'hall_pod_gold'); bx(m,a*1.3,.78,b*1.3,.17,.17,.17,f'hall_pod_rune_{(0,1,2,3)[i]}',em=True)
    return m
def spire():
    m=M(); b=lambda y,w,h,t,em=False: bx(m,0,y,0,w,h,w,t,em=em)
    for y,w,h,t in((.0,.7,.14,'hall_pod_stone'),(.14,1.12,.16,'hall_pod_stone'),(.3,1.3,.2,'hall_pod_slate')): bx(m,0,y,0,w,h,w*.72,t); bx(m,0,y+.001,0,w*.72,h-.002,w,t)
    b(.5,1.0,1.1,'hall_pod_slate'); b(1.5,1.24,.2,'hall_pod_gold'); b(1.7,.78,.92,'hall_pod_slate'); b(2.54,1.0,.2,'hall_pod_gold'); b(2.74,.54,.6,'hall_pod_violet'); b(3.3,.66,.1,'hall_pod_gold')
    for i,(x,z) in enumerate(((0,1),(1,0),(0,-1),(-1,0))):
        for y,r,h,w,c in((.72,.505,.5,.3,i),(1.9,.395,.36,.24,(i+3)%6)): bx(m,x*r,y,z*r,w if z else .03,h,w if x else .03,f'hall_pod_rune_{c}',em=True)
    return m
# hats for the drones of the Rune Pod: they sit on the deck, 7/16 up. Two wizards and a witch
for n,c in(('blue',0x3A4AA8),('red',0x8E3048),('black',0x2C2636)): new('hall_pod_hat_'+n,c,6)
new('hall_pod_star',0xFFE08A,4,1); new('hall_pod_green',0x74B84E,6)
def hat(kind):
    m=M(); c='hall_pod_hat_'+kind; witch=kind=='black'
    def b(x,y,z,w,h,d,t,em=False,rot=None): bx(m,x/16,(7+y)/16,z/16,w/16,h/16,d/16,t,em=em,rot=rot)
    B=13 if witch else 10; b(0,0,0,B,.9,B-3.4,c); b(0,.01,0,B-3.4,.88,B,c)                      # a round brim
    b(0,.9,0,7,1.4,7,'hall_pod_green' if witch else 'hall_pod_gold'); L=((6.2,2.3,0,0),(4.8,2.6,.3,-.1),(3.4,2.6,.8,-.3),(2.1,2.6,1.7,-.5),(1.1,2,3.1,-.7)) if witch else ((6,2.6,0,0),(4.7,2.8,0,-.2),(3.4,2.8,0,-.5),(2.2,2.6,.1,-.9),(1.2,2.2,.2,-1.3)); y=2.3
    for w,h_,x,z in L: b(x,y,z,w,h_,w,c); y+=h_-.15
    if witch: b(0,.75,3.7,2.4,1.8,.5,'hall_pod_gold'); b(0,1.15,3.9,1.2,1,.5,'hall_pod_green')      # its buckle
    else:
        for x,yy,z,s in((-1.4,3.2,3.05,1.1),(1.3,5.2,2.2,.9),(-.6,7.6,1.25,.8),(3.05,3.8,.6,1),(-3.05,3.5,-.8,1),(2.4,6,-.9,.8),(0,3.6,-3.05,1.1)): b(x,yy,z,s if abs(z)>1.2 else .3,s,.3 if abs(z)>1.2 else s,'hall_pod_star',True)
        b(.2,y,-1.3,1.7,1.7,1.7,'hall_pod_star',True)
    return m
def rings(r,k):
    m=M(); n=24
    for i in range(n):
        a=i*math.tau/n; g=i%4==0; bx(m,math.sin(a)*r,-.09 if g else -.06,math.cos(a)*r,.2 if g else r*.26,.18 if g else .12,.2 if g else .1,f'hall_pod_rune_{(i//4+k)%6}' if g else 'hall_pod_gold',rot=RY(a),em=g)
    return m
if __name__=='__main__':
    E.TOWER[0]=False; out=bytearray(); tot=0
    for t in(1,2,3):
        m,P,N,B_,H=hall(t); W,D=SIZE[t]; Q,B=mesh(m); full=cells(Q,B,14); C={k:v for k,v in full.items() if abs(k[0])<=W//2 and -D<k[2]<=0}; bad=[k for k in full if k not in C]; tot+=write(f'hall_{t}',Q); hi=max(k[1] for k in C)+1
        assert not bad,(t,bad[:8])
        # nobody flies through a wall: the air over a pad is free
        for x,y,z in P:
            for yy in range(1,4): assert all(C.get((x+a,int(y)+yy,z+b),[0])[0]==0 for a in(-1,0,1) for b in(-1,0,1)),(t,x,yy)
        out+=struct.pack('>HBBB',len(C),hi,W,D)
        for (x,y,z),(q,g) in sorted(C.items(),key=lambda k:(k[0][1],k[0][2],k[0][0])): out+=struct.pack('>bbbb',x,y,z,q|g<<3)
        for l in(P,N): 
            out+=struct.pack('>B',len(l))
            for q in l: out+=struct.pack('>3f',*q)
        out+=struct.pack('>B',len(B_))
        for q in B_: out+=struct.pack('>4f',*q)
        print('hall',t,'quads',len(Q),'blocks',len(C),'solid',sum(1 for c in C.values() if c[0]),'high',hi,'pads',len(P),'nests',len(N),'machines',len(B_))
        if t==3: print([C.get((10,(1+i*2)//4,-1-i)) for i in range(10)])
    open(ROOT+'/nexus-mod/src/main/resources/data/starnexus/halls.bin','wb').write(out)
    for k in('carrier','placer','welder','torch'): Q,_=mesh(crew(k),False); tot+=write('crew_'+k,Q)
    m=M(); bx(m,0,0,0,.42,.02,.07,'hall_grey'); bx(m,0,0,0,.07,.021,.42,'hall_grey'); tot+=write('crew_blade',mesh(m,False)[0])
    m=M(); bx(m,0,-.5,0,.62,.62,.62,'hall_crate'); bx(m,0,-.3,0,.66,.15,.66,'hall_dark'); tot+=write('crew_crate',mesh(m,False)[0])
    Q,B=mesh(pod()); bad=[k for k in cells(Q,B,4) if not(abs(k[0])<=2 and abs(k[2])<=2 and k[1]==0)]; assert not bad,bad; tot+=write('pod',Q); tot+=write('pod_spire',mesh(spire(),False)[0])
    for k,r in enumerate((1.12,.95,.78)): tot+=write(f'pod_ring_{k}',mesh(rings(r,k),False)[0])
    for k in('blue','red','black'): tot+=write('hat_'+k,mesh(hat(k),False)[0])
    m=M(); bx(m,0,-.2,0,.4,.4,.4,'hall_pod_glow',em=True); tot+=write('pod_star',mesh(m,False)[0])
    print(tot//1024,'KB')
    for k in E.OURS:
        if k.startswith('hall_'): Image.fromarray(np.clip(TEX[k][...,:4],0,255).astype('u1'),'RGBA').save(OUT+'textures/block/'+k+'.png')
    if os.environ.get('LOOK'):                                                  # a look at them, for ourselves
        for t in(1,2,3): o=render(hall(t)[0],1500,1000); finish(o,sky(1500,1000)).save(os.environ['LOOK']+f'/hall_{t}.png')
        m=M(); [m.b.extend([(x+i*32,y,z,*r) for x,y,z,*r in crew(k).b]) for i,k in enumerate(('carrier','placer','welder','torch'))]; o=render(m,1500,500); finish(o,sky(1500,500)).save(os.environ['LOOK']+'/crew.png')
    os.remove('src.txt')
