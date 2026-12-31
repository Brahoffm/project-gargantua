"""The two small portals of the scouts, on the corners of the Nexus: their meshes and moving pictures.
usage: python tools/nexus/gates.py        (from the root of the repository)"""
import os,sys
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import export as E
from export import *
MC={'obsidian','crying_obsidian','nether_bricks','end_stone_bricks','purpur_block'}
for n in MC: load(mc('block/'+n),n)
flat('gate_nether',(90,40,110),4,1); flat('gate_end',(16,40,46),4,1)
old=E.texname; E.TOWER[0]=True
E.texname=lambda t:'minecraft:block/'+t if t in MC else 'starnexus:block/'+t if t.startswith('gate_') else old(t)
def gate(m,frame,brick,nether):
    "about two blocks wide and high; one scout fits through"
    bx(m,0,0,0,1.3,.14,.8,'nightsteel_drum_band'); bx(m,0,.14,0,1.0,.1,.56,'silo_nightd'); n=12; R=.74; cy=1.1
    for i in(-1,1): bx(m,i*.5,.14,.33,.12,.07,.12,'amber')
    for i in range(n):
        a=i*math.tau/n; q=RZ(-a); bx(m,math.sin(a)*R,cy+math.cos(a)*R-.12,0,.42,.24,.42 if i%3 else .5,brick if i%3==0 else frame,rot=q)
        if i%3==0 and i!=6: bx(m,math.sin(a)*(R+.02),cy+math.cos(a)*(R+.02)-.055,.25,.11,.11,.08,'amber',rot=q); bx(m,math.sin(a)*(R+.02),cy+math.cos(a)*(R+.02)-.055,-.25,.11,.11,.08,'amber',rot=q)
    for i in(-1,1):
        if nether: bx(m,i*.5,cy+.72,0,.15,.38,.15,brick,rot=RZ(-i*.45)); bx(m,i*.62,cy+1.02,0,.09,.18,.09,'amber',rot=RZ(-i*.2))
        else: bx(m,i*.42,cy+.76,0,.18,.18,.18,brick,rot=RY(.78)); bx(m,i*.42,cy+.94,0,.1,.2,.1,'amber')
    if not nether: bx(m,0,cy+.86,0,.22,.2,.22,brick,rot=RY(.78)); bx(m,0,cy+1.06,0,.12,.26,.12,'amber')
def film(m,t):
    for k in range(9): h=(k-4)*.146; w=2*math.sqrt(max(0,.67**2-h*h)); bx(m,0,1.1+h-.073,0,w,.146,.07,t,em=True)
for n,a in(('gate_nether',('obsidian','nether_bricks',True)),('gate_end',('end_stone_bricks','purpur_block',False))):
    m=M(); gate(m,*a); Q=E.mesh(m,False)[0]; z=E.write(n,Q); m=M(); film(m,n); F_=E.mesh(m,False)[0]; E.write(n+'_film',F_); print(n,len(Q),'faces',z//1024,'KB, film',len(F_))
# ---- the moving pictures: 16 steps that end where they began
def strip(k,c1,c2,stars):
    N=16; a=np.zeros((16*N,16,4),'u1'); a[...,3]=255; rr=np.random.RandomState(5); st=[(rr.randint(16),rr.randint(16),rr.randint(N)) for _ in range(18)]
    for f in range(N):
        t=f/N*math.tau
        for y in range(16):
            for x in range(16):
                u,v=x/16*math.tau,y/16*math.tau; w=.5+.5*math.sin(2*u+1.3*math.sin(v+t)+t)*math.cos(v-t+.8*math.sin(u)); w=round(w*5)/5; a[f*16+y,x,:3]=[p*(1-w)+q*w for p,q in zip(c1,c2)]
        if stars:
            for x,y,p in st:
                b=max(0,math.cos((f-p)/N*math.tau)); a[f*16+y,x,:3]=np.maximum(a[f*16+y,x,:3],[int(150*b),int(215*b),int(190*b)])
    Image.fromarray(a).save(OUT+f'textures/block/{k}.png'); open(OUT+f'textures/block/{k}.png.mcmeta','w',newline='\n').write('{"animation":{"frametime":3,"interpolate":true}}\n')
strip('gate_nether',(44,14,62),(116,54,142),False); strip('gate_end',(8,16,26),(26,62,66),True)
if os.path.exists('src.txt'): os.remove('src.txt')
