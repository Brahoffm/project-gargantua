from styles import *
def paint(n,c,em=0): 
    a=tex('p_'+n,c,noise=5); a[8,:,:3]*=.93; a[...,4]=em
DY=dict(white=(226,230,236),orange=(240,122,34),yellow=(248,192,44),lime=(118,196,40),green=(66,120,48),cyan=(28,150,160),sky=(74,176,226),blue=(54,72,176),purple=(130,52,184),magenta=(196,72,186),pink=(238,146,176),red=(178,42,38),brown=(116,72,42),black=(34,34,42),gray=(74,80,88),silver=(152,156,160))
for k,v in DY.items(): paint(k,v)
for k,v in dict(amber=(255,176,60),cyan=(110,230,255),violet=(190,120,255),lime=(150,255,110),red=(255,90,80),white=(245,250,255),pink=(255,140,210),gold=(255,220,110)).items(): paint('l'+k,v,1)
def dr(m,hull,job,x,y,z,a=0.,s=1/16,col=('white','orange','cyan'),load_=None,bank=0.):
    R=RY(a)@RZ(bank); A,B,L=['p_'+col[0],'p_'+col[1],'p_l'+col[2]]
    def q(dx,dy,dz,w,h,d,t,r2=None,em=False,fit=False):
        p=R@np.array([dx,dy,dz]); bx(m,x+p[0]*s,y+(p[1]-h/2)*s,z+p[2]*s,w*s,h*s,d*s,t,rot=R if r2 is None else R@r2,em=em,fit=fit)
    def rg(dx,dy,dz,r,w,t,n,tl=None,h=None): p=R@np.array([dx,dy,dz]); ring(m,x+p[0]*s,y+p[1]*s,z+p[2]*s,r*s,w*s,t,n,R if tl is None else R@tl,(h or w)*s)
    top=2; front=8; low=-2
    if hull=='Shuttle':
        q(0,0,0,8,4,12,A); q(0,2.5,2.5,5,2,5,'ship_glass'); q(0,-.5,7,5,2.4,3,B); q(0,2.6,-3.5,4,1.4,5,'line_steel')
        for i in(-1,1): q(i*7,0,-1,6,1,7,B); q(i*10,0,-1,1,3,8,A); q(i*5.2,-.5,-6.5,2.6,2.6,3,'line_rod'); q(i*5.2,-.5,-8.2,1.8,1.8,.8,L,em=True)
        top=3.4; back=-3.5
    if hull=='Dart':
        for j,(w,h,d,zz) in enumerate(((7,3.4,5,-5),(6,3.2,5,-.5),(4.4,2.6,5,4),(2.6,1.8,4,8),(1.2,1,3,11))): q(0,0,zz,w,h,d,A if j%2==0 else B)
        q(0,2,1.5,2.8,1.6,5,'ship_glass')
        for i in(-1,1):
            for j in range(5): q(i*(4+j*1.9),-.4,-2.4-j*1.3,2,.8,7-j*1.1,A if j==4 else B)
            q(i*2.6,2.8,-6.4,.8,4,3.4,B,r2=RZ(-i*.35)); q(i*1.8,0,-8,2.2,2.2,1.4,'line_rod'); q(i*1.8,0,-8.9,1.5,1.5,.6,L,em=True)
        top=2.2; back=-3.4
    if hull=='Saucer':
        def disc(dy,r,h,t,em=False):
            Lg=2*r*math.tan(math.pi/8)
            for i in range(4): q(0,dy+i*.004,0,Lg,h,2*r,t,r2=RY(i*math.pi/4),em=em)
        disc(-1.6,5,1.4,'line_rod'); disc(-.2,9.5,1.4,A); disc(.9,8,1,B); disc(1.9,5.4,1.2,A); disc(3.1,3.4,1.8,'ship_glass')
        for i in range(8): a_=(i+.5)*math.pi/4; q(math.sin(a_)*9.6,-.2,math.cos(a_)*9.6,1.3,.9,1.3,L,em=True)
        disc(-2.6,2.6,.6,L,True); top=4; back=0; low=-2.6
    if hull=='Rotor':
        q(0,0,0,7,4.4,9,A); q(0,0,0,7.4,1.2,9.4,B); q(0,.6,4.8,4.6,2,.8,'ship_glass'); q(0,2.6,-.5,4.6,.9,6,B)
        for i in(-1,1):
            for k in(-1,1): q(i*5.6,.6,k*5,6.4,1,1.4,'line_steel',r2=RY(-i*k*.7)); q(i*8,1,k*7.4,1.6,2.6,1.6,'line_rod'); rg(i*8,2.4,k*7.4,4.2,.7,A,12,h=1.2); q(i*8,2.5,k*7.4,7,.25,1,'line_light',r2=RY(.5*i+k)); q(i*8,-.6,k*7.4,1,.6,1,L,em=True)
            q(i*3.4,-3.6,0,.8,.8,9,'line_rod'); 
        top=3; back=0
    if job=='carrier' and load_:
        for i in(-1,1): q(i*3.4,low-1.2,0,.8,2.4,.8,'line_rod')
        q(0,low-5,0,7,7,7,load_,fit=True)
    if job=='scout':
        q(0,top+1,back,1.2,2.4,1.2,'line_light'); rg(0,top+4,back,4,1.1,'ship_hull',12,RX(.5)); q(0,top+3.4,back,5.6,.5,5.6,'ship_glass',r2=RX(.5)); q(0,top+5.6,back+1,1,1,1,L,em=True); q(0,low-.8,3,2.6,1.6,2.6,'line_rod'); q(0,low-1.8,3,1.7,.6,1.7,L,em=True)
    if job=='builder':
        q(0,top+.6,back,1.4,1.6,1.4,'silo_beacon',em=True)
        for i in(-1,1): q(i*5.8,low-.6,2.5,2,2,7,'line_steel'); q(i*5.8,low-.6,7.4,2.8,2.8,2.8,'silo_yellow'); q(i*4.9,low-.6,11,1.4,3.6,5,'line_steel')
        if load_: q(0,low-.8,12.4,7.6,7.6,7.6,load_,fit=True)
HU=['Shuttle','Dart','Saucer','Rotor']; JO=['carrier','scout','builder']
CO=[[('white','orange','cyan'),('black','red','red'),('purple','silver','lime'),('yellow','gray','amber')],[('blue','white','cyan'),('gray','sky','cyan'),('silver','cyan','white'),('green','lime','lime')],[('yellow','black','amber'),('red','white','gold'),('black','purple','violet'),('pink','white','pink')]]
