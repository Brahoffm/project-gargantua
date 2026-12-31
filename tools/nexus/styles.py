from lib import *
def core(m,t,cy,R,spin=0.,z=0.,x=0.,rings=True):
    c=TI[t]
    if t<3:
        for a,h,d in((1.6,1.6,1.6),(1.2,2,1.2),(2,1.2,1.2),(1.2,1.2,2)): bx(m,x,cy-R*h/2,z,R*a,R*h,R*d,c['core'],rot=RY(spin))
        if rings: ring(m,x,cy,z,R*1.75,.16,c['t'],20,RX(.35)@RY(spin),.3)
        if rings and t==2: ring(m,x,cy,z,R*2.1,.14,c['g'],24,RX(-.5)@RZ(.4),.14,gap=.35)
    else:
        for q in range(1,9):
            for w in(0,.52,1.04): u=q/8*1.5; bx(m,x,cy-R*math.sin(u),z,2*R*math.cos(u),2*R*math.sin(u)+.01,1.8*R*math.cos(u),'black',rot=RY(w))
        for k,(rr,tx) in enumerate(((1.28,'silo_white'),(1.5,'gold'),(1.74,'amber'),(1.98,'violet'))): ring(m,x,cy,z,R*rr,R*.22,tx,36,RX(.42)@RZ(.16)@RY(spin),.1,gap=.0 if k<2 else .25)
def ground(m,t):
    c=TI[t]; r={1:4,2:5,3:6}[t]; oct_(m,0,r+1,.5,c['d'],'silo_concrete'); oct_(m,.5,r,.25,'hazard' if t==1 else c['t'],c['p'])
    for px,pz in((0,1),(1,0)): bx(m,px*(r+.2),.75,pz*(r+.2),1.6,.12,1.6,c['t'],c['deck'],fit=True)
    x,z=-r+.6,r+.3; bx(m,x,.5,z,1,.9,.7,c['h'],c['p']); bx(m,x,1.35,z,1.1,.16,.9,c['t']); bx(m,x,1.62,z-.12,1.0,.8,.12,'silo_screen',rot=RX(-.45),fit=True,em=True); return c,r
def bay(m,c,x,y,z,a,k):
    "a dark opening with a light sill and mostly a drone in it"
    R=RY(a); f=lambda o:(x+math.sin(a)*o,z+math.cos(a)*o); q=f(.03); bx(m,q[0],y,q[1],.86,1.3,.1,'black',rot=R); q=f(.12); bx(m,q[0],y-.08,q[1],.9,.1,.34,c['g'],rot=R,em=True)
    for s in(-1,1): bx(m,q[0]+math.cos(a)*.5*s,y-.05,q[1]-math.sin(a)*.5*s,.14,1.4,.3,c['p'],rot=R)
    q=f(.1); bx(m,q[0],y+1.3,q[1],1.1,.14,.36,c['t'],rot=R)
    if k%4!=1: q=f(.2); drone(m,['carrier','carrier','scout','builder'][k%4],q[0],y+.62,q[1],a,s=1/26)
def octa(m,y,r,h,t,top=None):
    "an eight-sided block, r to the flat side"
    L=2*r*math.tan(math.pi/8)
    for i in range(4): bx(m,0,y+i*.0008,0,L,h,2*r,t,top,rot=RY(i*math.pi/4))
def spire(m,t,spin=0.):
    c,r=ground(m,t); n={1:2,2:3,3:4}[t]; y=.75; octa(m,y,r*.62,.7,c['h'],c['p']); octa(m,y+.7,r*.66,.18,c['t']); y+=.88
    w=r*.4
    for f in range(n):
        octa(m,y,w,2.5,c['h'],c['p'])
        for k,a in enumerate((0,math.pi/4,math.pi/2,-math.pi/4,3*math.pi/4)): bay(m,c,math.sin(a)*w,y+.55,math.cos(a)*w,a,k+f)
        y+=2.5; octa(m,y,w*1.45,.22,c['p'],c['deck'] if 0 else c['p']); octa(m,y+.22,w*1.5,.14,c['t'],c['d']); y+=.36; w*=.86
    # a needle, split round the core
    H={1:2.4,2:3.4,3:4.4}[t]; R={1:.6,2:.85,3:1.15}[t]
    for i in range(4):
        a=math.pi/4+i*math.pi/2
        for j in range(9): u=j/8; o=w*.75+R*1.0*math.sin(u*math.pi); bx(m,math.sin(a)*o,y+u*H-.1,math.cos(a)*o,.42,H/8+.1,.42,c['h'] if j%3 else c['t'],rot=RY(a))
    core(m,t,y+H*.5,R,spin); y+=H
    octa(m,y-.1,w*.8,.3,c['t'],c['p'])
    for j in range({1:4,2:6,3:8}[t]): q=.55*(1-j/9); bx(m,0,y+.2+j*.6,0,q,.62,q,c['h'] if j%2 else c['p'])
    y+=.2+{1:4,2:6,3:8}[t]*.6; bx(m,0,y,0,.36,.5,.36,c['g'],em=True)
def halo(m,t,spin=0.):
    c,r=ground(m,t); B={1:3,2:4,3:5}[t]; y=.75; bx(m,0,y,0,2*B+1,1.9,3.2,c['h'],c['p']); bx(m,0,y+1.9,0,2*B+1.3,.2,3.5,c['t'],c['d']); bx(m,0,y+2.1,0,2*B-1,.5,2.4,c['h'],c['p'])
    for k in range(2*B): bay(m,c,-B+.5+k,y+.35,1.6,0,k)
    for k in range(3): bay(m,c,B+.5,y+.35,-1+k,math.pi/2,k+1)
    Q={1:3.0,2:4.2,3:5.4}[t]; cy=y+2.4+Q; T=RX(math.pi/2)
    ring(m,0,cy,0,Q,1.0,c['h'],28,T,1.5); ring(m,0,cy,0,Q+.56,.16,c['t'],28,T,1.7); ring(m,0,cy,0,Q-.54,.12,c['g'],28,T,.5)
    for i in range(8 if t>1 else 6):
        n=8 if t>1 else 6; a=(i+.5)*math.tau/n; p=(math.sin(a)*Q,math.cos(a)*Q); bx(m,p[0],cy+p[1]-.75,0,1.5,1.5,2.0,c['p'],rot=RZ(-a)); bx(m,p[0],cy+p[1]-.3,1.02,.6,.6,.1,c['g'],rot=RZ(-a),em=True)
    if t>1:
        for s in(-1,1): 
            for j in range(5): bx(m,s*(Q+.9-j*.0+(.35 if j<2 else 0)),y+2.1+j*1.0,0,1.0-.1*j,1.05,2.2-.3*j,c['h'] if j%2 else c['p'])
    if t==3: ring(m,0,cy,0,Q*.72,.18,c['t'],24,T@RX(.35),.4,gap=.3)
    core(m,t,cy,{1:.95,2:1.3,3:1.6}[t],spin)
def mono(m,t,spin=0.):
    c,r=ground(m,t); H={1:6.5,2:10,3:13.5}[t]; W={1:2,2:3,3:3.4}[t]; D={1:3,2:3.6,3:4.4}[t]; g={1:1.0,2:1.3,3:1.6}[t]; y=.75; cy=y+H*.68; R={1:1.0,2:1.4,3:1.8}[t]
    bx(m,0,y,0,2*W+g+1.4,.5,D+1.2,c['p']); bx(m,0,y+.5,0,2*W+g+1.1,.14,D+.9,c['t'],c['d']); y+=.64
    for s in(-1,1):
        x=s*(g/2+W/2); n=int(H); 
        for j in range(n):
            yy=y+j; near=abs(yy+.5-cy)<R*1.7; cut=(R*1.75-g/2)*math.sqrt(max(0,1-((yy+.5-cy)/(R*1.75))**2)) if near else 0; top=(j/n)**3*.35*W; w=W-max(0,cut)-top
            bx(m,s*(g/2+max(0,cut)+w/2),yy,0,w,1,D-(j/n)**2*.8,c['h'] if j%4 else c['p'],c['p'])
            if near: bx(m,s*(g/2+max(0,cut)+.04),yy,(D-(j/n)**2*.8)/2+.02,.14,1,.08,c['g'],em=True)
        bx(m,s*(g/2+W*.32),y+n-.02,0,W*.62,.18,D*.75,c['t'])
        for f in range({1:1,2:2,3:2}[t]):
            for k in range(int(W)): bay(m,c,s*(g/2+W/2)+(k-(int(W)-1)/2)*1.0,y+.5+f*1.9,D/2+.0,0,k+f+(s>0)*2)
        for f in range({1:1,2:2,3:3}[t]):
            if s>0:
                for k in range(int(D)-1): bay(m,c,g/2+W,y+.5+f*1.9,(k-(int(D)-2)/2)*1.1,math.pi/2,k+f)
    bx(m,0,y,0,.34,H*.4,D*.55,c['g'],em=True)
    core(m,t,cy,R*.9,spin,z=.5)
    r_=np.random.RandomState(4)
    for k in range({1:0,2:4,3:8}[t]): a=k*2.4; bx(m,math.sin(a)*(1.2+W*.6),y+H+.9+.45*(k%3),math.cos(a)*1.4,.7,.7,.7,c['h'],rot=RY(a)@RX(a)); bx(m,math.sin(a)*(1.2+W*.6),y+H+1.0+.45*(k%3)+.2,math.cos(a)*1.4,.2,.8,.2,c['g'],rot=RY(a)@RX(a),em=True)
ST=[('Bastion',lambda m,t,s=0.:nexus(m,t,s)),('Spire',spire),('Halo',halo),('Monolith',mono)]
def dish(m,x,y,z,s,a,c):
    R=RY(a)@RX(-.7); bx(m,x,y-.9*s,z,.25*s,1.0*s,.25*s,'line_rod'); bx(m,x,y,z,1.5*s,.12,1.5*s,'line_light',rot=R); ring(m,x,y+.08*s,z,.95*s,.3*s,'ship_hull',12,R,.16); p=R@np.array([0,.6*s,0]); bx(m,x+p[0],y+p[1],z+p[2],.16*s,.16*s,.16*s,c['g'],em=True)
def panel(m,x,y,z,w,h,c):
    "a solar panel that stands up, with its mast"
    bx(m,x,y,z,w,h,.14,'line_light'); n=max(1,round(h/1.1)); 
    for i in range(2):
        for j in range(n): bx(m,x-w/4+i*w/2,y+.08+j*(h-.08)/n,z+.07,w/2-.14,(h-.08)/n-.1,.08,'silo_dusk' if c is TI[2] else 'ship_glass' if c is TI[1] else 'violet')
def station(m,t,spin=0.):
    halo(m,t,spin); c=TI[t]; r={1:4,2:5,3:6}[t]; B={1:3,2:4,3:5}[t]; h={1:2.6,2:3.8,3:5}[t]
    dish(m,-B+.3,4.6 if t<3 else 5.2,1.0,{1:.8,2:1.,3:1.2}[t],-.4,c)
    Q={1:3.0,2:4.2,3:5.4}[t]; cy=.75+2.4+Q
    for s in(-1,1): bx(m,s*(Q+1.3),cy-.15,0,1.6,.3,.3,'line_steel'); panel(m,s*(Q+2.6),cy-h/2,0,1.7,h,c)
def airport(m,t,spin=0.):
    c,r=ground(m,t); y=.75; H={1:4,2:8,3:12}[t]
    # the runway along the front, with its lights
    z=r-1.05; bx(m,.6,y,z,2*r-1.6,.1,1.9,'silo_dark')
    for k in range(int(r)): bx(m,-r+2.2+k*1.9,y+.1,z,.95,.03,.2,'silo_white')
    for k in range(2*r-1):
        for s in(-1,1): bx(m,-r+1.7+k,y,z+s*1.05,.16,.26,.16,c['g'],em=True)
    for i in(-.6,-.2,.2,.6): bx(m,r-1.0,y+.1,z+i,.8,.03,.2,'silo_white')
    drone(m,'carrier',-.2,y+.55,z,math.pi/2,s=1/12); 
    # the hangars: round roofs, bays in front
    def hangar(x,z,w,d,h,a):
        n=int(w); bx(m,x,y,z,w,h,d,c['h'],c['p'])
        for i in range(7): u=(i+.5)/7*math.pi/2; hh=math.sin(u)*w*.3; bx(m,x,y+h+(i)*w*.043,z,w*math.cos(i/7*math.pi/2),w*.043+.02,d+.1,c['p'] if i%2 else c['h'])
        bx(m,x,y+h-.05,z,w+.25,.2,d+.25,c['t'])
        for k in range(n): bay(m,c,x-(n-1)/2+k,y+.3,z+d/2,0,k+a)
        for k in range(int(d)-1): bay(m,c,x+w/2,y+.3,z-(int(d)-2)/2+k,math.pi/2,k+a+1)
        bx(m,x,y+h+.35,z+d/2+.07,1.0,.45,.1,c['g'],em=True)
    w={1:4,2:5,3:6}[t]; d={1:3.4,2:4,3:5}[t]; hangar(r-w/2-.35,-.55 if t<3 else -.6,w,d,2.1 if t<3 else 2.4,0)
    # the control tower
    tx,tz=-r+{1:2.1,2:2.5,3:3.0}[t],{1:-.9,2:-1,3:-1}[t]; q={1:1.7,2:2.1,3:2.6}[t]
    bx(m,tx,y,tz,q+1,.9,q+1,c['h'],c['p']); bx(m,tx,y+.9,tz,q+1.2,.16,q+1.2,c['t'])
    for j in range(int(H)): bx(m,tx,y+1+j,tz,q-.02*(j%2),1.01,q-.02*(j%2),c['h'] if j%3 else c['p']); bx(m,tx+q*.18,y+1.2+j,tz+q/2,.3,.6,.06,c['g'],em=True); bx(m,tx+q/2,y+1.2+j,tz,.06,.6,.3,c['g'],em=True)
    yy=y+1+int(H); s=q*1.75
    for j in range(3): bx(m,tx,yy+j*.18,tz,q+(s-q)*(j+1)/3,.19,q+(s-q)*(j+1)/3,c['p'])
    yy+=.54; bx(m,tx,yy,tz,s+.3,.2,s+.3,c['t'])
    for j in range(5): e=s*(.86+.05*j); bx(m,tx,yy+.2+j*.26,tz,e,.27,e,'ship_glass'); [bx(m,tx+a*e/2,yy+.2+j*.26,tz+b*e/2,.2,.27,.2,c['p']) for a in(-1,0,1) for b in(-1,0,1) if (a or b) and not(a and b and 0)]
    yy+=1.5; bx(m,tx,yy,tz,s*1.22,.28,s*1.22,c['h'],c['p']); bx(m,tx,yy+.28,tz,s*1.05,.12,s*1.05,c['t'],c['d']); R={1:.8,2:1.1,3:1.4}[t]
    for a in(-1,1):
        for b in(-1,1): bx(m,tx+a*s*.42,yy+.4,tz+b*s*.42,.22,R*1.2,.22,c['p']); bx(m,tx+a*s*.42,yy+.4+R*1.2,tz+b*s*.42,.32,.3,.32,c['g'],em=True)
    core(m,t,yy+.6+R*(1.15 if t<3 else 1.4),R,spin,x=tx,z=tz)
    dish(m,r-w/2-.35,y+{1:4.6,2:5.0,3:5.9}[t],-.6,{1:.7,2:.9,3:1.1}[t],.5,c)
    x=r-.6; bx(m,x,y,z-1.6,.12,2.6,.12,'line_light')                         # the windsock
    for k in range(4): bx(m,x-.25-.38*k,y+2.2-.05*k,z-1.6,.4,.42-.07*k,.42-.07*k,'silo_orange' if k%2==0 else 'silo_white',rot=RZ(.15))
ST=[('Original',lambda m,t,s=0.:nexus(m,t,s)),('Space Station',station),('Airport',airport),('Monolith',mono)]
