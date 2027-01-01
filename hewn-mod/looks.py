"""Our own building looks for a stone, drawn from nothing but the stone's own colours."""
import numpy as np, colorsys, zlib
from PIL import Image
def lum(a): return a[...,0]*.3+a[...,1]*.59+a[...,2]*.11
class Stone:
    def __init__(s,path,glow,name,brick=False,calm=999):
        a=np.asarray(Image.open(path).convert('RGB').crop((0,0,16,16)),float); s.raw=a; s.name=name; s.glow=np.array(glow,float); s.brick=brick
        p=a.reshape(-1,3); p=p[(lum(p)<calm)]; p=p[np.argsort(lum(p))]; q=[p[int(len(p)*f):int(len(p)*f)+max(2,len(p)//10)].mean(0) for f in (0,.18,.36,.54,.72,.89)]
        m=np.mean(q,0); q=[m+(c-m)*1.0 for c in q]
        # steps even enough that a joint can be told from a face, also in a very dark or very flat stone
        base=lum(m); out=[]
        for i,c in enumerate(q):
            want=base+(i-2.5)*max(7.5,base*.085); l=max(lum(c),1); out.append(np.clip(c*(.35+.65*want/l),0,255))
        s.ramp=np.array([out[0]*.62]+out+[np.clip(out[-1]*1.13+6,0,255)]); s.r=np.random.default_rng(zlib.crc32(name.encode()))
        n=np.minimum(lum(a),calm); n=(n-n.min())/(np.ptp(n)+1e-6); s.grain=n
    def paint(s,v): return s.ramp[np.clip(np.rint(v),0,7).astype(int)]
    def g(s,amp): return (s.grain-.5)*2*amp+s.r.uniform(-.25,.25,(16,16))*amp
    def blocks(s,h,w,shift,grain,bevel,vary):
        v=np.full((16,16),4.)+s.g(grain); joint=np.zeros((16,16),bool)
        for row in range(16//h):
            o=(row*shift)%w; y0=row*h
            for k in range(-1,16//w+1):
                x0=k*w+o; d=s.r.choice([-vary,0,vary]) if vary else 0
                # the piece that runs over the edge must match its other half
                if x0<0: continue
                for y in range(y0,y0+h):
                    for x in range(x0,x0+w):
                        X=x%16; v[y,X]+=d; i,j=y-y0,x-x0
                        if i==h-1 or j==w-1: v[y,X]=1; joint[y,X]=True
                        elif i==0: v[y,X]+=bevel
                        elif j==0: v[y,X]+=bevel*.6
                        elif i==h-2 or j==w-2: v[y,X]-=bevel*.7
        return v,joint
    def bricks(s): v,_=s.blocks(4,8,4,1.1,.5,.8); return s.paint(v)
    def smooth_bricks(s): v,_=s.blocks(8,16,8,.35,1.2,0); return s.paint(v)
    def tiles(s):
        v,_=s.blocks(8,8,0,.4,1.1,0)
        v[:8,:8]-=.9; v[8:,8:]-=.9; v[7]=1; v[15]=1; v[:,7]=1; v[:,15]=1; return s.paint(v)
    def polished(s):
        v=np.full((16,16),4.)+s.g(.55); v[0]=6; v[:,0]=5.6; v[15]=2; v[:,15]=2; v[0,15]=v[15,0]=4; return s.paint(v)
    def pillar(s):
        v=np.full((16,16),4.)+s.g(.3); f=[2,5.6,4.8,4,2.2,5.6,4.8,4,2.2,5.6,4.8,4,2.2,5.6,4.8,4]
        v+=np.array(f)[None,:]-4; return s.paint(v)
    def pillar_top(s):
        v=np.full((16,16),4.)+s.g(.3)
        for i,t in enumerate((2,5.5,4,2.2)): v[i,i:16-i]=v[15-i,i:16-i]=v[i:16-i,i]=v[i:16-i,15-i]=t
        return s.paint(v)
    def star(s):
        y,x=np.mgrid[0:16,0:16]-7.5; ax,ay=abs(x),abs(y); lo,hi=np.minimum(ax,ay),np.maximum(ax,ay); return ((lo<1)&(hi<5))|((lo<2)&(hi<3)), ax, ay
    def chiseled(s):
        v=np.full((16,16),4.)+s.g(.3); v[0]=6; v[:,0]=5.6; v[15]=2; v[:,15]=2; v[2,2:14]=1.4; v[2:14,2]=1.4; v[13,2:14]=5.8; v[2:14,13]=5.8
        v[3:13,3:13]=3+s.g(.25)[3:13,3:13]; m,ax,ay=s.star(); m&=(ax<5)&(ay<5); v[np.roll(m,(1,1),(0,1))&~m]=1.6; v[m]=6; v[m&(ax<1)&(ay<1)]=7; return s.paint(v)
    def lit(s):
        v,j=s.blocks(8,16,8,.35,1.2,0); a=s.paint(v); G=s.glow
        a[j]=G*.62+a[j]*.3; e=np.zeros((16,16),bool)
        for dy,dx in ((0,1),(1,0),(0,-1),(-1,0)): e|=np.roll(j,(dy,dx),(0,1))
        e&=~j; a[e]=a[e]*.86+G*.14; return np.clip(a,0,255)
    ALL=('polished','bricks','smooth_bricks','tiles','pillar','chiseled','lit')
    def all(s):
        d={'raw':s.raw}
        for k in s.ALL: d[k]=getattr(s,k)()
        d['pillar_top']=s.pillar_top(); return d
