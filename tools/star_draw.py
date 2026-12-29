"""How the stars look: spheres, flames, rings and glow in seven steps of one colour. star_art.py makes the pictures of the mod with it."""
import numpy as np, math
from PIL import Image
B4=np.array([[0,8,2,10],[12,4,14,6],[3,11,1,9],[15,7,13,5]])/16-.47
def hexc(s): return np.array([int(s[i:i+2],16) for i in (1,3,5)],float)/255
R=np.random.RandomState(7); G3=R.rand(24,24,24)
def noise(p,f):
    q=p*f+50; i=np.floor(q).astype(int); t=q-i; t=t*t*(3-2*t); v=0
    for a in (0,1):
        for b in (0,1):
            for c in (0,1): v=v+G3[(i[...,0]+a)%24,(i[...,1]+b)%24,(i[...,2]+c)%24]*np.where(a,t[...,0],1-t[...,0])*np.where(b,t[...,1],1-t[...,1])*np.where(c,t[...,2],1-t[...,2])
    return v
def ramp(c):
    w=np.ones(3); d=np.array([.05,.02,.10]); return [d*.7+c*.12,d*.4+c*.34,c*.66+d*.1,c,c*.6+w*.4,c*.22+w*.78,w]
class Cv:
    def __init__(s,w,h,seed=1):
        s.w,s.h=w,h; s.a=np.zeros((h,w,3)); y=np.linspace(0,1,h)[:,None,None]; s.a[:]=np.array([.035,.028,.062])*(1-y)+np.array([.055,.035,.10])*y
        r=np.random.RandomState(seed)
        for _ in range(w*h//420): s.a[r.randint(h),r.randint(w)]=np.array([.8,.85,1])*r.choice([.25,.4,.6,.95],p=[.45,.3,.17,.08])
        s.Y,s.X=np.mgrid[0:h,0:w].astype(float)
    def glow(s,cx,cy,r,c,k=.6,steps=7):
        d=np.hypot(s.X-cx,s.Y-cy)/r; v=np.clip(1-d,0,1)**2*k; v=np.floor(v*steps+B4[s.Y.astype(int)%4,s.X.astype(int)%4]+.5)/steps; s.a+=np.clip(v,0,1)[...,None]*c
    def px(s,x,y,c,k=1):
        x,y=int(round(x)),int(round(y))
        if 0<=x<s.w and 0<=y<s.h: s.a[y,x]=s.a[y,x]*(1-k)+c*k
    def sphere(s,cx,cy,r,c,t=0,crust=0,hot=0,front=None):
        x=(s.X-cx)/r; y=(s.Y-cy)/r; q=x*x+y*y; m=q<=1; z=np.sqrt(np.clip(1-q,0,1)); a=.35; yy=y*math.cos(a)-z*math.sin(a); zz=y*math.sin(a)+z*math.cos(a)
        xx=x*math.cos(t)+zz*math.sin(t); zz=-x*math.sin(t)+zz*math.cos(t); p=np.stack([xx,yy,zz],-1)
        n=noise(p,2.3)*.55+noise(p,5.1)*.3+noise(p,10.)*.15; cell=noise(p+9,6.5); L=.40*z+.62*n+.18*(-x*.4-y*.6)+hot
        if crust: ck=np.abs(noise(p+3,3.1)-.5); L=np.where(ck<.045+.02*(1-crust),.98,.10+.30*n+.12*z)
        else: L=np.where(cell>.70,L+.22,L); L=np.where(cell<.27,L-.22,L)
        L=np.clip(L,0,.999); P=np.array(ramp(c)); i=np.clip(np.floor(L*7+B4[s.Y.astype(int)%4,s.X.astype(int)%4]*.8),0,6).astype(int); s.a[m]=P[i][m]
    def ring(s,cx,cy,rx,ry,c,half,tilt=0,w=1,dens=1,seed=3):
        r=np.random.RandomState(seed); n=int(rx*7*w)
        for k in range(n):
            a=k/n*2*math.pi
            if (math.sin(a)<0)!=(half=='back'): continue
            if r.rand()>dens: continue
            j=1+r.uniform(-.09,.09)*w; X=math.cos(a)*rx*j; Y=math.sin(a)*ry*j; X,Y=X*math.cos(tilt)-Y*math.sin(tilt),X*math.sin(tilt)+Y*math.cos(tilt); s.px(cx+X,cy+Y,ramp(c)[r.choice([2,3,4,5])]*(1 if half=='front' else .75))
    def loop(s,cx,cy,r,ang,size,c):
        for k in range(40):
            t=k/39*math.pi; u=math.cos(t)*size*.55; v=r*.96+math.sin(t)*size
            X=math.cos(ang)*v-math.sin(ang)*u; Y=math.sin(ang)*v+math.cos(ang)*u; P=ramp(c); s.px(cx+X,cy+Y,P[5]); s.px(cx+X*1.02+.6,cy+Y*1.02,P[3])
    def flames(s,cx,cy,r,c,n,l,seed=0):
        a=np.arctan2(s.Y-cy,s.X-cx); d=np.hypot(s.X-cx,s.Y-cy); p=np.stack([np.cos(a)*2,np.sin(a)*2,d/r*1.2+seed],-1); f=noise(p,n)**1.5*l*r*1.7; m=(d>r-1)&(d<r+f); q=(d-r)/np.maximum(f,.1); P=np.array(ramp(c)); i=np.clip((5-q*4+B4[s.Y.astype(int)%4,s.X.astype(int)%4]),1,5).astype(int); s.a[m]=P[i][m]
    def comet(s,x,y,dx,dy,n,c,arc=0):
        for k in range(n,0,-1):
            q=k/n; X=x+dx*k; Y=y+dy*k+arc*k*k
            for o in range(-int(3*(1-q)+.5),int(3*(1-q)+.5)+1): s.px(X-o*dy/ max(1e-6,math.hypot(dx,dy)),Y+o*dx/max(1e-6,math.hypot(dx,dy)),ramp(c)[5 if q<.15 else 4 if q<.35 else 3 if q<.65 else 2],1-q*.7)
        s.sphere(x,y,3.6,c,hot=.35)
    def out(s,k): return Image.fromarray((np.clip(s.a,0,1)*255).astype('uint8')).resize((s.w*k,s.h*k),0)
# ---- voxels, seen from the corner
def vox(cv,V,ox,oy,h=2):
    def f(c,k): return np.clip(np.array(c)*k,0,1)
    r=np.random.RandomState(5)
    for (x,y,z),c in sorted(V.items(),key=lambda q:(q[0][0]+q[0][2]+q[0][1],q[0][1])):
        lit=len(c)>3 and c[3]; c=np.array(c[:3]); X=ox+(x-z)*2; Y=oy+(x+z)-y*h; j=1+r.uniform(-.07,.07)
        a,b,d=(1.15,1.0,.9) if lit else (1.12*j,.78*j,.55*j)
        if (x,y+1,z) not in V:
            for q in range(-2,2): cv.px(X+q,Y,f(c,a)); cv.px(X+q,Y+1,f(c,a))
            
        if (x,y,z+1) not in V:
            for q in range(2):
                for e in range(h): cv.px(X-2+q,Y+1+q*.5+e+.5,f(c,b))
        if (x+1,y,z) not in V:
            for q in range(2):
                for e in range(h): cv.px(X+q,Y+1+(1-q)*.5+e+.5,f(c,d))
ST=(.30,.27,.40); DK=(.17,.15,.25); GD=(.93,.70,.30); PL=(.44,.40,.56)
def altar(c,rank=1,lit=1):
    V={}; g=tuple(c*.75+.2)+(1,) if lit else (.25,.24,.33)
    def disc(r,y,col,edge=None):
        for x in range(-12,13):
            for z in range(-12,13):
                d=max(abs(x),abs(z),(abs(x)+abs(z))*.72)
                if d<=r: V[x,y,z]=(edge if edge and d>r-1 else col)
    disc(11,0,DK); disc(11,1,ST,PL); disc(8,2,ST,GD); disc(5,3,DK); disc(3.2,4,ST); disc(3.2,5,PL); disc(4.4,6,DK,GD); disc(2.6,7,g)
    for a in range(8):
        x,z=round(math.cos(a*math.pi/4)*9.2),round(math.sin(a*math.pi/4)*9.2); V[x,1,z]=g
    for sx,sz in ((1,1),(1,-1),(-1,1),(-1,-1)):
        for y in range(2,9+rank): 
            k=8 if y<8 else 7+(y-8)*.0; V[int(sx*k),y,int(sz*k)]=PL if y<8+rank else GD
        V[sx*8,9+rank,sz*8]=g
    return V
def piece(cv,x,y,c,kind=0):
    P=ramp(c); S=[["..o..",".ohl.","ohlmo","omlmo",".omo.","..o.."],[".ooo.","ohlmo","olmmo","ommdo",".ooo."],["...oo","..ohm",".ohmo","ohmo.","oo..."]][kind%3]
    for j,l in enumerate(S):
        for i,q in enumerate(l):
            if q!='.': cv.px(x+i-2,y+j-3,{'o':P[0],'d':P[1],'m':P[2],'l':P[4],'h':P[6]}[q])
def star(cv,cx,cy,c,rank,t=.6):
    P=ramp(c)
    if rank==1: cv.glow(cx,cy,27,c,.45); cv.sphere(cx,cy,13,c,t,crust=.6)
    if rank==2: cv.glow(cx,cy,38,c,.6); cv.flames(cx,cy,15,c,2.6,.42); cv.sphere(cx,cy,15,c,t)
    if rank==3:
        cv.glow(cx,cy,42,c,.65); cv.ring(cx,cy,31,8,c,'back',-.25,1.6,.8); cv.flames(cx,cy,17,c,2.8,.34,2); cv.sphere(cx,cy,17,c,t,hot=.10); cv.ring(cx,cy,31,8,c,'front',-.25,1.6,.8)
    if rank==4:
        cv.glow(cx,cy,52,c,.75); cv.ring(cx,cy,39,11,c,'back',.3,.5,.55)
        cv.flames(cx,cy,22,c,2.7,.36,4); cv.sphere(cx,cy,22,c,t,hot=.07)
        for a,l in ((-.7,9),(-2.5,11),(2.2,8),(.55,7)): cv.loop(cx,cy,22,a,l,c)
        cv.ring(cx,cy,39,11,c,'front',.3,.5,.55); cv.sphere(cx-34,cy-4,4.2,c*.5+np.array([.3,.2,.5]),1); cv.sphere(cx+30,cy+15,5.2,c*.6+np.array([.1,.3,.3]),2)
    if rank==5:
        for sg in (-1,1):
            for k in range(8,56):
                w=1+k*.085; X=cx+sg*k*.42; Y=cy-sg*k*.91
                for q in np.arange(-w,w+.5,.5):
                    f=(1-abs(q)/w*.7)*(1-k/60); cv.px(X+q*.91,Y+q*.42,P[6] if f>.62 else P[5] if f>.4 else P[3],min(1,f*1.1))
        cv.glow(cx,cy,48,c,.8)
        for r0 in (16,24,33):
            for sg in (-1,1):
                for k in range(90):
                    a=k/90*2*math.pi; X=sg*(r0*.5+math.cos(a)*r0*.5); Y=math.sin(a)*r0*.42; X,Y=X*.91-Y*.42*-1*0+Y*.0,Y+X*.42; cv.px(cx+X,cy+Y,P[4 if r0<30 else 3],.85 if k%5 else .2)
        cv.sphere(cx,cy,10,c,t,hot=.36)
    if rank==6:
        cv.glow(cx,cy,60,c,.8)
        for sg in (-1,1):
            for k in range(14,58):
                w=1.5+k*.05
                for q in np.arange(-w,w+.5,.5): cv.px(cx+q+sg*k*.12,cy-sg*k,P[6] if abs(q)<w*.35 else P[4],(1-k/60)*(1-abs(q)/w*.5))
        d=np.hypot(cv.X-cx,cv.Y-cy); a=np.arctan2(cv.Y-cy,cv.X-cx); bay=B4[cv.Y.astype(int)%4,cv.X.astype(int)%4]
        for r0,r1,sq,half in ((17,25,1,0),(18,46,.24,1)):
            dd=np.hypot(cv.X-cx,(cv.Y-cy)/sq); sw=noise(np.stack([np.cos(a+dd*.09)*2.2,np.sin(a+dd*.09)*2.2,dd*.07],-1),2.4); v=1-(dd-r0)/(r1-r0); m=(dd>r0-(4 if half else 0))&(dd<r1)&((cv.Y>cy-1.5) if half else True); i=np.clip(v*4.2+sw*3.2+bay-.6,0,6).astype(int); Q=np.array(P)
            if half: m&=~((cv.Y<cy)&(d<16.5)); cv.a[d<16.5]=0
            cv.a[m&(i>0)]=Q[i][m&(i>0)]
        # the part of the disc behind the hole
        dd=np.hypot(cv.X-cx,(cv.Y-cy)/.24); m=(dd>20)&(dd<46)&(cv.Y<=cy-1.5)&(d>25); v=1-(dd-18)/28; i=np.clip(v*5+bay+.6,1,5).astype(int); cv.a[m]=np.array(P)[i][m]
C={k:hexc(v) for k,v in dict(iron='#d8c6b8',gold='#ffc93a',diamond='#4fe3e0',emerald='#2fdc6c',redstone='#ff3a2a',lapis='#3f6cff',copper='#f08a52',amethyst='#b57bff',netherite='#8d7480',coal='#6d7488',quartz='#fff0e6',wood='#c08a4a',grass='#7fd04a',beltium='#a678ff',tide='#35c4ff',night='#7f8cc8',fault='#3cf0a0',void='#d63cff',star='#ffb347',ruby='#ff3f6e',uranium='#a7ff3c').items()}
H=hexc; one=np.ones(3); W0=H0=96; cx=cy=48
def pt(cv,x,y,c,k=1): cv.px(x,y,c,k)
def shell(cv,r0,r1,f):
    d=np.hypot(cv.X-cx,cv.Y-cy); a=np.arctan2(cv.Y-cy,cv.X-cx); f(cv,d,a,(d>=r0)&(d<r1))
def swirl(cv,c,n,r0,r1,tw,k,w=1,sq=1):
    for i in range(n):
        for j in range(int((r1-r0)*4)):
            r=r0+j/4; a=i*2*math.pi/n+tw*(r-r0)/(r1-r0); q=1-(r-r0)/(r1-r0)
            for o in range(w): pt(cv,cx+math.cos(a)*(r+o),cy+math.sin(a)*(r+o)*sq,ramp(c)[4 if q>.6 else 3 if q>.3 else 2],k*(.35+.65*q))
def tide(cv):
    c=H('#2f8dff'); cv.glow(cx,cy,42,c,.55); cv.ring(cx,cy,34,9,H('#9fe8ff'),'back',.12,.7,.75); cv.sphere(cx,cy,20,c,.5,hot=.02)
    m=np.hypot(cv.X-cx,cv.Y-cy)<20; wv=np.abs((cv.Y-cy)-np.round((cv.Y-cy)/8)*8-np.sin((cv.X-cx)*.45+np.round((cv.Y-cy)/8)*1.7)*1.8)<.6; cv.a[m&wv]=H('#d8f7ff')
    cv.ring(cx,cy,34,9,H('#9fe8ff'),'front',.12,.7,.75)
    for x,y in ((36,38),(98,66),(92,34),(42,74)):
        for q,w in ((-2,0),(-1,0),(0,1),(1,1),(2,0)):
            for o in range(-w,w+1): pt(cv,x+o,y+q,H('#9fe8ff'))

def inferno(cv):
    c=H('#ff5a1f'); cv.glow(cx,cy,46,c,.75); cv.flames(cx,cy,18,H('#ff9a2a'),2.2,1.05,3); cv.flames(cx,cy,18,c,3.1,.6,8); cv.sphere(cx,cy,18,c,.3,crust=1)
    r=np.random.RandomState(2)
    for _ in range(26): a=r.rand()*6.28; d=r.uniform(26,42); pt(cv,cx+math.cos(a)*d,cy+math.sin(a)*d-4,ramp(H('#ffb040'))[r.choice([3,4,5])])
def terra(cv):
    c=H('#a9764a'); cv.glow(cx,cy,36,c,.35); cv.sphere(cx,cy,20,c,.5,hot=-.05)
    y=(cv.Y-cy)/20; x=(cv.X-cx)/20; m=x*x+y*y<1; n=noise(np.stack([x*2,y*2,x*0+4],-1),1.6); g=m&(n>.54); P=np.array(ramp(H('#6fae3c'))); i=np.clip((n-.5)*14+B4[cv.Y.astype(int)%4,cv.X.astype(int)%4]+2-x-y,1,5).astype(int); cv.a[g]=P[i][g]
    for a,d,s in ((.3,30,4),(1.4,29,3),(2.6,32,4.5),(3.7,29,2.6),(4.9,30,3.6),(5.6,36,2.4)): cv.sphere(cx+math.cos(a)*d,cy+math.sin(a)*d*.8,s,H('#8d8794'),a,hot=-.05)
def verdant(cv):
    c=H('#58c43a'); cv.glow(cx,cy,42,H('#b6ff6a'),.5)
    for i in range(9):
        a=i/9*6.283+.2; 
        for k in range(13):
            w=math.sin((k+1)/14*math.pi)*4.2
            for o in np.arange(-w,w+.4,.5): X=16+k; pt(cv,cx+math.cos(a)*X-math.sin(a)*o,cy+math.sin(a)*X+math.cos(a)*o,ramp(H('#58c43a') if i%3 else H('#ff8fc4'))[5 if abs(o)<.5 else 3 if o>0 else 2])
    cv.sphere(cx,cy,17,c,.7)
    for a,d in ((.5,9),(1.9,11),(3.3,8),(4.6,11),(5.5,12),(0,0)):
        x,y=int(cx+math.cos(a)*d),int(cy+math.sin(a)*d)
        for u,v in ((1,0),(-1,0),(0,1),(0,-1)): pt(cv,x+u,y+v,H('#ffb3da'))
        pt(cv,x,y,H('#ffe25a'))
def prism(cv):
    import colorsys; hue=lambda a: np.array(colorsys.hsv_to_rgb((a/6.283)%1,.72,1))
    for k in range(24): a=k/24*6.283; cv.glow(cx+math.cos(a)*18,cy+math.sin(a)*18,22,hue(a),.10)
    for k in range(700): a=k/700*6.283; [pt(cv,cx+math.cos(a)*r,cy+math.sin(a)*r*.9,hue(a+ (r-28)*.05),.9 if r<31 else .5) for r in (28,29,30,31,33)]
    x=(cv.X-cx); y=(cv.Y-cy); R=19
    ang=np.arctan2(y,x); sec=np.floor((ang+math.pi)/(math.pi/4)); loc=(ang+math.pi)%(math.pi/4)-math.pi/8; poly=np.hypot(x,y)*np.cos(loc)<R*.95
    for s in range(8):
        for ri,(a0,a1) in enumerate(((0,.5),(.5,1.1))):
            d=np.hypot(x,y)*np.cos(loc)/R; m=poly&(sec==s)&(d>=a0)&(d<a1); cv.a[m]=ramp(hue(s/8*6.283+.3))[5-ri] if (s+ri)%2 else ramp(hue(s/8*6.283+.3))[4-ri]
    m=poly&((np.abs(loc)>math.pi/8-.035)|(np.abs(np.hypot(x,y)*np.cos(loc)/R-.5)<.03)); cv.a[m]=one
# ---- the ones that do something



def wish(cv):
    c=H('#ffe27a'); cv.glow(cx,cy,48,c,.6)
    x=cv.X-cx; y=cv.Y-cy; a=np.arctan2(y,x)+math.pi/2; d=np.hypot(x,y); t=np.abs(((a/(2*math.pi/5))+.5)%1-.5)*2; R=26-t*15; m=d<R; L=np.clip((5.8-d/R*3+ (((a/(2*math.pi/5))%1)>.5)*1.1+B4[cv.Y.astype(int)%4,cv.X.astype(int)%4]*.8),1,6).astype(int); cv.a[m]=np.array(ramp(c))[L][m]
    for X,Y,l in ((30,24,20),(104,30,16),(24,66,14),(98,74,18)):
        for k in range(l): pt(cv,X+k*.8,Y-k*.55,one if k<3 else c,1-k/l)
        for u,v in ((1,0),(-1,0),(0,1),(0,-1)): pt(cv,X+u,Y+v,c)
def eclipse(cv):
    c=H('#c9b8ff'); cv.glow(cx,cy,50,H('#7a4dff'),.6); cv.flames(cx,cy,19,c,2.0,1.0,5); cv.flames(cx,cy,19,H('#ffd9a0'),3.4,.35,9)
    d=np.hypot(cv.X-cx,cv.Y-cy); cv.a[d<19.6]=one; cv.a[np.hypot(cv.X-cx+.8,cv.Y-cy-.8)<18.8]=H('#07050e'); cv.glow(cx+13,cy-13,11,one,1.4)
    for k in range(-9,10): pt(cv,cx+13+k,cy-13,one,1-abs(k)/10); pt(cv,cx+13,cy-13+k,one,1-abs(k)/10)


def nova(cv):
    c=H('#ff7a3a'); d=np.hypot(cv.X-cx,(cv.Y-cy)*1.12); a=np.arctan2(cv.Y-cy,cv.X-cx); n=noise(np.stack([np.cos(a)*2.4,np.sin(a)*2.4,d*.10],-1),2.6); bay=B4[cv.Y.astype(int)%4,cv.X.astype(int)%4]
    cv.glow(cx,cy,60,H('#ffd9a0'),.8)
    for R1,wd,col in ((44,8,'#6a5cff'),(37,8,'#ff4f8a'),(28,9,'#ff9a3a')):
        v=1-np.abs(d-R1-(n-.5)*14)/wd; i=np.clip(v*4+n*2+bay-.4,0,5).astype(int); m=(v>0)&(i>0)&(n>.33); cv.a[m]=np.array(ramp(H(col)))[i][m]
    for k in range(16):
        q=k*math.pi/8+.1; l=(38,20,28,18)[k%4]
        for r in range(4,l): pt(cv,cx+math.cos(q)*r,cy+math.sin(q)*r,one if r<l*.55 else H('#ffe9b0'),1-r/l*.7)
    cv.sphere(cx,cy,8,H('#fff0c8'),hot=.5)

def frost(cv):
    c=H('#a9e4ff'); cv.glow(cx,cy,46,H('#6fb8ff'),.5)
    for i in range(6):
        a=i*math.pi/3+math.pi/6
        for k in range(14,41): 
            for o in (0,.7): pt(cv,cx+math.cos(a)*k-math.sin(a)*o,cy+math.sin(a)*k+math.cos(a)*o,ramp(c)[5 if k<30 else 4],1.1-k/90)
        for b,l in ((25,9),(33,6)):
            for sg in (-1,1):
                for k in range(l): pt(cv,cx+math.cos(a)*b+math.cos(a+sg*1.0)*k,cy+math.sin(a)*b+math.sin(a+sg*1.0)*k,ramp(c)[4])
    cv.sphere(cx,cy,16,c,.4,hot=.03)
def geode(cv):
    c=H('#b57bff'); r=np.random.RandomState(4); cv.glow(cx,cy,44,c,.6); cv.sphere(cx,cy,24,H('#5d586e'),.4,hot=-.12)
    x=cv.X-cx; y=cv.Y-cy; a=np.arctan2(y,x); d=np.hypot(x,y); e=17+noise(np.stack([np.cos(a)*3,np.sin(a)*3,a*0],-1),1.6)*5; cv.a[d<e+1.6]=H('#e9e6f2'); m=d<e; n=np.clip(d/17,0,1); cv.a[m]=(ramp(c)[1]*(n[...,None])+ramp(c)[0]*(1-n[...,None]))[m]
    for i in range(20):
        q=i/20*6.283+r.uniform(-.1,.1); l=r.uniform(7,14); w0=r.uniform(1.5,2.8)
        for k in np.arange(0,l,.5):
            R1=19-k; w=w0*min(1,(l-k)/3.5)
            for o in np.arange(-w,w+.1,.5): pt(cv,cx+math.cos(q)*R1-math.sin(q)*o,cy+math.sin(q)*R1+math.cos(q)*o,ramp(c)[5 if o<-w*.3 else 4 if o<w*.4 else 2])
    for X,Y in ((-6,-9),(9,5),(-10,7)): [pt(cv,cx+X+u,cy+Y+v,one) for u,v in ((0,0),(1,0),(-1,0),(0,1),(0,-1),(2,0),(-2,0),(0,2),(0,-2))]
def harvest(cv):
    c=H('#ff9a2e'); g=H('#f2cf5a'); cv.glow(cx,cy,44,H('#ffd76a'),.6)
    for i in range(12):
        a=i/12*6.283
        for k in range(19,38): pt(cv,cx+math.cos(a)*k,cy+math.sin(a)*k,ramp(g)[3])
        for k in range(27,42,3):
            for sg in (-1,1):
                for o in range(1,4): pt(cv,cx+math.cos(a)*(k+o*.7)-math.sin(a)*sg*o*.8,cy+math.sin(a)*(k+o*.7)+math.cos(a)*sg*o*.8,ramp(g)[5 if o==2 else 4])
    x=(cv.X-cx)/20; y=(cv.Y-cy)/18; m=x*x+y*y<1; u=x/np.sqrt(np.clip(1-y*y,.02,1)); rib=np.cos(np.arcsin(np.clip(u,-1,1))*7); L=np.clip(3.1+rib*1.3-x*.8-y*1.1+B4[cv.Y.astype(int)%4,cv.X.astype(int)%4],1,5).astype(int); cv.a[m]=np.array(ramp(c))[L][m]
    for k in range(8): [pt(cv,cx+k*.4+o,cy-17-k,ramp(H('#5fae3a'))[3 if o else 4]) for o in (0,1,2)]
def spore(cv):
    c=H('#e0433a'); t=H('#2fc7b2'); cv.glow(cx,cy,44,t,.45); cv.sphere(cx,cy,14,H('#7b5a8c'),.4,hot=-.08)
    for i,(a,col,s) in enumerate(((-1.57,c,9),(-.35,t,7),(.75,H('#c98f5a'),6),(1.9,c,6.5),(2.9,t,8),(4.0,H('#c98f5a'),6))):
        ux,uy=math.cos(a),math.sin(a)
        for k in np.arange(12,22,.5):
            for o in np.arange(-1.6,1.7,.5): pt(cv,cx+ux*k-uy*o,cy+uy*k+ux*o,H('#f1e6d2')*(1 if o<.5 else .75))
        for k in np.arange(0,s*.8,.4):
            w=s*math.sqrt(max(0,1-(k/(s*.8))**2))
            for o in np.arange(-w,w+.2,.4): spot=((o-1)**2+(k-2.4)**2<2.2) or ((o+s*.55)**2+(k-1.2)**2<1.2); pt(cv,cx+ux*(21+k)-uy*o,cy+uy*(21+k)+ux*o,one if spot else ramp(col)[4 if o<-w*.2 else 3 if o<w*.5 else 2])
    r=np.random.RandomState(3)
    for _ in range(34): q=r.rand()*6.28; d=r.uniform(24,47); pt(cv,cx+math.cos(q)*d,cy+math.sin(q)*d*.95,ramp(t)[r.choice([3,4,5])])
def deep(cv):
    c=H('#17d6d0'); cv.glow(cx,cy,46,c,.5); cv.sphere(cx,cy,21,H('#0f3a48'),.4,hot=-.12); r=np.random.RandomState(6); d=np.hypot(cv.X-cx,cv.Y-cy)
    n=noise(np.stack([(cv.X-cx)/9,(cv.Y-cy)/9,cv.X*0+2],-1),1.5); m=(d<20.5)&(np.abs(n-.5)<.035); cv.a[m]=ramp(c)[4]
    for _ in range(16): q=r.rand()*6.28; e=r.uniform(0,17); X,Y=cx+math.cos(q)*e,cy+math.sin(q)*e; cv.glow(X,Y,4,c,.7); pt(cv,X,Y,one); pt(cv,X+1,Y,ramp(c)[5])
    for i in range(7):
        a=i/7*6.283+.3
        for k in range(20,38): w=math.sin(k*.5+i)*2.6; [pt(cv,cx+math.cos(a)*k-math.sin(a)*(w+o),cy+math.sin(a)*k+math.cos(a)*(w+o),ramp(c)[4 if k>33 else 2 if o else 3],1) for o in (0,1)]
    for R1 in (30,40):
        for k in range(200): q=k/200*6.283; pt(cv,cx+math.cos(q)*R1,cy+math.sin(q)*R1,ramp(c)[4],.5 if k%8<4 else 0)
def relic(cv):
    c=H('#c9814e'); g=H('#ffc93a'); cv.glow(cx,cy,44,g,.45); cv.sphere(cx,cy,19,c,.4,hot=-.06)
    x=cv.X-cx; y=cv.Y-cy; d=np.hypot(x,y); m=d<19
    for yy in (-9,9): cv.a[m&(np.abs(y-yy)<1)]=ramp(c)[1]
    z=np.abs(((x/6)%1)-.5)*8-2; cv.a[m&(np.abs(y-z)<.8)]=H('#ffe9b0'); cv.a[m&(np.abs(y-z-4)<.7)]=ramp(c)[1]
    for i,(a,R1,s) in enumerate(((.2,32,5),(1.2,33,4),(2.3,32,5.5),(3.5,34,4.2),(4.5,31,4.6),(5.4,35,4))):
        X,Y=cx+math.cos(a)*R1,cy+math.sin(a)*R1*.95; col=c if i%2 else g
        for v in np.arange(-s,s+.4,.5):
            for u in np.arange(-s,s+.4,.5):
                if u*.9+v<s*.9 and v-u*.5>-s*.8 and u>-s*.7: pt(cv,X+u,Y+v,ramp(col)[5 if v<-s*.35 else 2 if abs(u-v)<.8 else 3])
def ender2(cv):
    c=H('#e3e2a0'); v=H('#b04dff'); cv.glow(cx,cy,46,v,.55); swirl(cv,v,4,22,43,2.4,.9,2,.8); cv.sphere(cx,cy,18,c,.5,hot=-.08); r=np.random.RandomState(5)
    for i in range(6):
        a=i/6*6.283+.5; 
        for k in range(17,29): [pt(cv,cx+math.cos(a+ (k-17)*.02*(-1)**i)*k-math.sin(a)*o,cy+math.sin(a+(k-17)*.02*(-1)**i)*k+math.cos(a)*o,ramp(H('#8c5fa0'))[3 if o else 2]) for o in (0,1)]
        X,Y=cx+math.cos(a)*30,cy+math.sin(a)*30
        for u,w in ((0,0),(1,0),(-1,0),(0,1),(0,-1),(1,1),(-1,-1),(1,-1),(-1,1),(2,0),(-2,0),(0,2),(0,-2)): pt(cv,X+u,Y+w,H('#fff0ff') if u==w==0 else ramp(v)[4 if abs(u)+abs(w)>1 else 5])
