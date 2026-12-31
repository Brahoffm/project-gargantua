import sys,os,math,io,zipfile,glob
import numpy as np
from PIL import Image,ImageDraw,ImageFilter
SRC=open('src.txt').read().strip(); sys.argv=['x','out']
s=open(SRC+'/tools/machines_mock.py',encoding='utf-8').read().split('# ---- single blocks')[0]
s=s.replace("def render(m, W, H, pad=26):","def render(m, W, H, pad=26, view=None, start=None):")
s=s.replace("    col = np.zeros((H, W, 3)); al","    if view: cx, cy, S = view\n    col = np.zeros((H, W, 3)); al",1)
s=s.replace("late = []\n","late = []\n    if start: col, al, emi, zb = [q.copy() for q in start]\n",1)
s=s.replace("    return col, al, emi\n","    render.view=(cx,cy,S); return col, al, emi, zb\n")
exec(s)
def load(p,k,em=0,alpha=None):
    a=Image.open(p).convert('RGBA'); a=a.crop((0,0,a.width,a.width)); q=np.zeros((a.height,a.width,5)); q[...,:4]=np.array(a); q[...,4]=em
    if alpha: q[...,3]=alpha
    TEX[k]=q
for p in glob.glob(SRC+'/starhold-mod/src/main/resources/assets/starhold/textures/block/*.png'):
    k=os.path.basename(p)[:-4]; load(p,k,1 if k in('silo_melt','silo_dusk','silo_frost','silo_beacon','silo_green','hole','pulse','line_thread','belt_top') else 0)
J=zipfile.ZipFile(os.path.expanduser('~/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar'))
def mc(n): return io.BytesIO(J.read('assets/minecraft/textures/'+n+'.png'))
for n in ['oak_planks','oak_log','stone_bricks','cobblestone','glass','barrel_side','barrel_top','dirt','stone','bricks','spruce_planks','dark_oak_planks','smooth_stone','polished_andesite']: load(mc('block/'+n),n)
g=TEX['stone'].copy(); 
r=np.random.RandomState(2)
def flat(k,c,n=4,em=0,al=255): a=tex(k,c,noise=n); a[...,4]=em; a[...,3]=al; return a
flat('lawn',(104,150,72),10); flat('amber',(255,176,60),14,1); flat('gold',(255,214,120),12,1); flat('cyan',(120,210,255),12,1); flat('black',(4,2,8),1); flat('violet',(180,110,255),14,1)
flat('skin',(198,146,112),4); flat('shirt',(40,160,170),5); flat('pants',(62,62,150),5); flat('hair',(64,42,26),4); flat('holo',(90,200,255),10,1,56); flat('trail1',(255,190,90),0,1,120); flat('trail2',(150,190,255),0,1,120)
a=flat('holoe',(110,205,250),0,.35,10); a[0,:,3]=a[15,:,3]=a[:,0,3]=a[:,15,3]=105
a=tex('hazard',(240,184,40),noise=5)
for y in range(16):
    for x in range(16):
        if (x+y)//4%2: a[y,x,:3]=(34,32,36)
TI={1:dict(h='rigsteel_drum_side',p='silo_rig',d='silo_rigd',t='line_trim',g='amber',deck='dock_deck',wall='rigsteel_drum_band',core='silo_melt'),
    2:dict(h='nightsteel_drum_side',p='silo_night',d='silo_nightd',t='silo_white',g='cyan',deck='nightsteel_dock_deck',wall='nightsteel_drum_band',core='silo_dusk'),
    3:dict(h='singularity_drum_side',p='singularity_belt_rail',d='singularity_drum_band',t='singularity_drum_latch',g='gold',deck='singularity_dock_deck',wall='singularity_drum_band',core='black')}
RY=lambda a:rotm('y',a); RX=lambda a:rotm('x',a); RZ=lambda a:rotm('z',a)
def bx(m,x,y,z,w,h,d,t,top=None,front=None,rot=None,fit=False,em=False): "blocks, x and z are the middle"; return m.box((x-w/2)*16,y*16,(z-d/2)*16,w*16,h*16,d*16,t,top,front,fit,rot,em)
def ring(m,x,y,z,r,w,t,n=24,tilt=None,h=None,a0=0,part=1.,gap=.0):
    T0=np.eye(3) if tilt is None else tilt; h=h or w; L=2*r*math.tan(math.pi/n)*(1-gap)+.02
    for i in range(int(n*part)):
        a=a0+i*math.tau/n; p=T0@np.array([math.sin(a)*r,0,math.cos(a)*r]); R=T0@RY(a); bx(m,x+p[0],y+p[1]-h/2,z+p[2],L,h,w,t,rot=R)
def oct_(m,y,r,h,t,top=None,front=None,cut=1):
    "a square with cut corners, r blocks to each side"
    n=2*r+1; bx(m,0,y,0,n,h,n-2*cut,t,top,front); bx(m,0,y+.001,0,n-2*cut,h-.002,n,t,top,front)
def steve(m,x,y,z,a=0.):
    R=RY(a)
    def q(dx,dy,dz,w,h,d,t):
        p=R@np.array([dx,0,dz]); bx(m,x+p[0]/16,y+dy/16,z+p[2]/16,w/16,h/16,d/16,t,rot=R)
    q(-2,0,0,3.9,12,4,'pants'); q(2,0,0,3.9,12,4,'pants'); q(0,12,0,8,12,4,'shirt'); q(-6,12,0,3.9,12,4,'skin'); q(6,12,0,3.9,12,4,'skin'); q(0,24,0,8,8,8,'skin'); q(0,29,-.3,8.4,3.4,8.4,'hair')
def drone(m,kind,x,y,z,a=0.,s=1/16,load_=None,bank=0.,t=1):
    R=RY(a)@RZ(bank)
    def q(dx,dy,dz,w,h,d,tx,top=None,front=None,r2=None,em=False,fit=False):
        p=R@np.array([dx,dy,dz]); bx(m,x+p[0]*s,y+(p[1]-h/2)*s,z+p[2]*s,w*s,h*s,d*s,tx,top,front,rot=R if r2 is None else R@r2,em=em,fit=fit)
    if kind=='carrier':
        q(0,0,0,8,4,12,'ship_hull'); q(0,2.5,2.5,5,2,5,'ship_glass'); q(0,-.5,7,5,2.4,3,'line_trim'); q(0,2.6,-3.5,4,1.4,5,'line_steel')
        for i in(-1,1): q(i*7,0,-1,6,1,7,'line_trim'); q(i*10,0,-1,1,3,8,'ship_hull'); q(i*5.2,-.5,-6.5,2.6,2.6,3,'line_rod'); q(i*5.2,-.5,-8.2,1.8,1.8,.8,'cyan'); q(i*3.4,-3,0,.8,3,.8,'line_rod')
        if load_: q(0,-7,0,7,7,7,load_,fit=True)
    if kind=='scout':
        q(0,0,0,6,3.4,13,'silo_night'); q(0,0,8,4,2.4,4,'ship_hull'); q(0,0,10.4,2.2,1.4,1,'cyan'); q(0,2.6,-1,1.4,3,1.4,'line_light')
        ring(m,x+(R@np.array([0,6,-1]))[0]*s,y+(R@np.array([0,6,-1]))[1]*s,z+(R@np.array([0,6,-1]))[2]*s,5*s,1.4*s,'line_light',12,R@RX(.5)); q(0,4.6,-1,7,.6,7,'ship_glass',r2=RX(.5))
        for i in(-1,1): q(i*8,0,-3,11,.8,4,'silo_night',r2=RY(i*.35)); q(i*13,.6,-5,1,3,4,'silo_white'); q(i*13,.6,-7.4,1,1,1,'cyan')
        q(0,-2.6,3,3,2,3,'line_rod'); q(0,-3.8,3,2,.8,2,'violet'); q(0,0,-7.2,3,2,1.6,'cyan')
    if kind=='builder':
        q(0,0,0,11,7,10,'silo_yellow'); q(0,0,0,11.4,1.8,10.4,'hazard'); q(0,4,-1,8,1.4,7,'line_steel'); q(0,1.4,5.2,7,2.4,1,'ship_glass'); q(0,5.6,-1,1.4,2,1.4,'silo_beacon')
        for i in(-1,1):
            q(i*7,1.5,-2,4,4,4,'line_rod'); q(i*7,-1,-2,2.6,1.2,2.6,'amber'); q(i*6.4,-3,4,2,2,7,'line_steel'); q(i*6.4,-3,9,2.8,2.8,2.8,'line_trim'); q(i*5.2,-3,12.5,1.4,4,5,'line_steel')
        if load_: q(0,-3,13,8,8,8,load_,fit=True)
def nexus(m,t,spin=0.,bays=True):
    c=TI[t]; r={1:4,2:5,3:6}[t]; fl={1:2,2:3,3:4}[t]
    oct_(m,0,r+1,.5,c['d'],'silo_concrete'); oct_(m,.5,r,.25,'hazard' if t==1 else c['t'],c['p'])
    # pads for the shuttles at the four sides
    pads=[(0,1),(1,0)] if t==1 else [(0,1),(1,0),(0,-1),(-1,0)]
    y=.75; W_={1:[2.5,1.5],2:[3.5,2.5,2.5],3:[4.5,3.5,2.5,2.5]}[t]; y0=y
    for f in range(fl):
        b=W_[f]; B=int(b*2)
        bx(m,0,y,0,B,.6,B,c['h']); bx(m,0,y+.6,0,B-.4,1.5,B-.4,'black' if bays else c['wall']); bx(m,0,y+2.1,0,B+.3,.3,B+.3,c['t']); bx(m,0,y+2.4,0,B-.3,.12,B-.3,c['p'])
        n=B
        for k in range(1,n):
            q=-b+k
            for px,pz in((q,b-.1),(b-.1,q)): bx(m,px,y+.6,pz,.22,1.5,.22,c['p'])
        for px,pz in((b-.3,b-.3),(-b+.3,b-.3),(b-.3,-b+.3)): bx(m,px,y,pz,.9,2.1,.9,c['h']); bx(m,px+(.42 if px>0 else 0),y+.3,pz+(.42 if pz>0 else 0),.18,1.7,.18,c['g'],em=True)
        for k in range(1,n-1):
            q=-b+.5+k
            for fx,fz,a in((q,b-.32,0),(b-.32,q,math.pi/2)):
                bx(m,fx,y+.6,fz,.8 if a==0 else .5,.08,.5 if a==0 else .8,c['g'],em=True)
                if (k*5+f*3+(a>0))%4!=1: drone(m,['carrier','builder','scout','carrier'][(k+f*2+(a>0))%4],fx,y+1.3,fz,a,s=1/24)
        y+=2.4
    if t>1:                                                               # fins that lean against the tower
        for sx,sz in((1,1),(-1,1),(1,-1),(-1,-1)):
            for i in range(6): u=i/5; o=W_[0]+.9-(W_[0]+.9-W_[-1]-.3)*u; bx(m,sx*o,y0+u*(y-y0-1.4),sz*o,1.0,1.75,1.0,c['h'] if i%2==0 else c['p']); bx(m,sx*o,y0+u*(y-y0-1.4)+1.7,sz*o,1.1,.12,1.1,c['t'])
    b=W_[-1]; B=int(b*2); bx(m,0,y,0,B+.6,.4,B+.6,c['p'],c['h']); bx(m,0,y+.4,0,B-.6,.35,B-.6,c['t'],c['d']); bx(m,0,y+.75,0,1.4,.3,1.4,c['g'],em=True); y+=.75
    # four horns that hold the core
    H={1:2.4,2:3.6,3:4.6}[t]; e=b-.2
    for sx in(-1,1):
        for sz in(-1,1):
            for i in range(12):
                u=i/11; o=e+.75*math.sin(u*math.pi*.9)*(1 if t<3 else 1.7)-(.35*u); bx(m,sx*o,y-.35+u*H,sz*o,.8-.45*u,H/11+.12,.8-.45*u,c['h'] if i%4 else c['t'])
            o=e+.75*math.sin(.9*math.pi)*(1 if t<3 else 1.7)-.35; bx(m,sx*o,y-.3+H*1.09,sz*o,.42,.42,.42,c['g'],em=True)
    cy=y+H*.68; R={1:.8,2:1.15,3:1.5}[t]
    if t<3:
        bx(m,0,cy-R*.8,0,R*1.6,R*1.6,R*1.6,c['core'],rot=RY(spin)); bx(m,0,cy-R,0,R*1.2,R*2,R*1.2,c['core'],rot=RY(spin)); bx(m,0,cy-R*.6,0,R*2,R*1.2,R*1.2,c['core'],rot=RY(spin)); bx(m,0,cy-R*.6,0,R*1.2,R*1.2,R*2,c['core'],rot=RY(spin))
        ring(m,0,cy,0,R*1.75,.16,c['t'],20,RX(.35)@RY(spin),.3); 
        if t==2: ring(m,0,cy,0,R*2.1,.14,c['g'],24,RX(-.5)@RZ(.4)@RY(-spin),.14,gap=.35)
    else:
        [bx(m,0,cy-R*math.sin(q/8*1.5),0,2*R*math.cos(q/8*1.5),2*R*math.sin(q/8*1.5)+.01,2*R*math.cos(q/8*1.5)*.9,'black',rot=RY(w)) for q in range(1,9) for w in(0,.52,1.04)]
        T=RX(.42)@RZ(.16)
        for k,(rr,tx) in enumerate(((1.28,'silo_white'),(1.5,'gold'),(1.74,'amber'),(1.98,'violet'))): 
            ring(m,0,cy,0,R*rr,R*.22,tx,36,T@RY(spin*(1.6-k*.25)),.1,gap=.0 if k<2 else .25)
        for k in range(8): a=k*math.tau/8+spin*.4; bx(m,math.sin(a)*4.6,cy-1.2+.5*math.sin(k*2.),math.cos(a)*4.6,.7,.7,.7,c['h'],rot=RY(a)@RX(.3)); bx(m,math.sin(a)*4.6,cy-.9+.5*math.sin(k*2.),math.cos(a)*4.6,.8,.1,.8,c['g'],rot=RY(a)@RX(.3))
    for px,pz in pads:                                                    # landing decks
        q=r+.2; bx(m,px*q,.75,pz*q,1.6,.12,1.6,c['t'],c['deck'],fit=True)
    # the master controller, in front
    x,z=-r+.6,r+.3; bx(m,x,.5,z,1,.9,.7,c['h'],c['p']); bx(m,x,1.35,z,1.1,.16,.9,c['t']); bx(m,x,1.62,z-.12,1.0,.8,.12,'silo_screen',rot=RX(-.45),fit=True,em=True)
    return cy
FA=Image.open(mc('font/ascii')).convert('RGBA')
def cw(c):
    if c==' ': return 4
    i=ord(c); b=FA.crop((i%16*8,i//16*8,i%16*8+8,i//16*8+8)).getchannel('A').getbbox(); return (b[2] if b else 3)+1
def tw(t): return sum(cw(c) for c in t)
def text(im,x,y,t,c=(237,231,216),z=1,mid=False,sh=False):
    w=tw(t); a=Image.new('RGBA',(w+2,9),(0,0,0,0)); q=0
    for ch in t:
        i=ord(ch); g=FA.crop((i%16*8,i//16*8,i%16*8+8,i//16*8+8)); a.paste(Image.new('RGBA',(8,8),(*c,255)),(q,0),g.getchannel('A')); q+=cw(ch)
    a=a.resize((a.width*z,a.height*z),0); x=x-w*z//2 if mid else x
    if sh: b=Image.new('RGBA',a.size,(0,0,0,255)); b.putalpha(a.getchannel('A')); im.paste(b,(x+z,y+z),b)
    im.paste(a,(x,y),a)
def finish(o,back,blur=9,k=.75):
    col,al,emi=o[:3]; a=al[...,None]; im=np.array(back.convert('RGB'),float)*(1-a)+col
    e=Image.fromarray(np.clip(emi,0,255).astype('u1')); gl=np.array(e.filter(ImageFilter.GaussianBlur(blur)),float)+np.array(e.filter(ImageFilter.GaussianBlur(blur*2.6)),float)
    return Image.fromarray(np.clip(im+gl*k*.5,0,255).astype('u1'))
def sky(W,H,a=(20,26,44),b=(52,64,92)): return Image.fromarray(np.repeat(np.linspace(a,b,H)[:,None],W,1).astype('u1'))
