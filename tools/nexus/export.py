"""The Nexus: turns the drawn towers and drones into the mesh files and textures of nexus-mod.
usage: python tools/nexus/export.py        (from the root of the repository)"""
import os,sys,struct,math
ROOT=os.getcwd(); os.chdir(os.path.dirname(os.path.abspath(__file__))); sys.path.insert(0,'.'); open('src.txt','w').write(ROOT.replace('\\','/'))
import lib
SPOTS=[]; CORE=[]; real_drone=lib.drone
# ---- drones and cores are drawn by the game itself, so the towers only say where they are
def spot(m,kind,x,y,z,a=0.,s=1/16,load_=None,bank=0.,t=1): SPOTS.append((['carrier','scout','builder'].index(kind),x,y,z,a,s))
lib.drone=spot
s=open('lib.py',encoding='utf-8').read(); a=s.index("    cy=y+H*.68; R={1:.8"); b=s.index("    for px,pz in pads:"); c_=s.index("    # the master controller, in front"); d=s.index("    return cy\n",c_)
body=s[s.index("def nexus("):a]+"    cy=y+H*.68; R={1:.8,2:1.15,3:1.5}[t]; CORE.append((0,cy,0,R))\n    if t==3:\n        for k in range(8): a=k*math.tau/8; bx(m,math.sin(a)*4.6,cy-1.2+.5*math.sin(k*2.),math.cos(a)*4.6,.7,.7,.7,c['h'],rot=RY(a)@RX(.3)); bx(m,math.sin(a)*4.6,cy-.9+.5*math.sin(k*2.),math.cos(a)*4.6,.8,.1,.8,c['g'],rot=RY(a)@RX(.3))\n"+s[b:c_]
exec(body,{**vars(lib),'drone':spot,'CORE':CORE},(ns:={})); lib.nexus=ns['nexus']
import styles
st=open('styles.py',encoding='utf-8').read()
st=st.replace("    x,z=-r+.6,r+.3; bx(m,x,.5,z,1,.9,.7,c['h'],c['p']); bx(m,x,1.35,z,1.1,.16,.9,c['t']); bx(m,x,1.62,z-.12,1.0,.8,.12,'silo_screen',rot=RX(-.45),fit=True,em=True); return c,r","    return c,r")
st=st.replace("def core(m,t,cy,R,spin=0.,z=0.,x=0.,rings=True):","def core(m,t,cy,R,spin=0.,z=0.,x=0.,rings=True):\n    CORE.append((x,cy,z,R)); return\ndef core_old(m,t,cy,R,spin=0.,z=0.,x=0.,rings=True):")
# the panels keep to the plot
st=st.replace("bx(m,s*(Q+1.3),cy-.15,0,1.6,.3,.3,'line_steel'); panel(m,s*(Q+2.6),cy-h/2,0,1.7,h,c)","bx(m,s*(r+.1),cy-.15,0,1.,.3,.3,'line_steel'); panel(m,s*(r+.72),cy-h/2,0,1.45,h,c)")
G={**{k:v for k,v in vars(lib).items() if not k.startswith('__')},'CORE':CORE}; exec(compile(st.replace('from lib import *',''),'styles','exec'),G); G['drone']=spot; ST=G['ST']
from lib import *
OUT=ROOT+'/nexus-mod/src/main/resources/assets/starnexus/'
OURS={'amber','gold','cyan','violet','black','hazard'}
TOWER=[True]
def texname(t):
    if TOWER[0] and t in('amber','cyan','gold'): return '#2'          # the lights take the colour the owner picked
    if t.startswith('p_l'): return '#2'
    if t in('p_white','p_orange'): return '#0' if t=='p_white' else '#1'
    return 'starnexus:block/'+t if t in OURS else 'starhold:block/'+t
F=[((0,1,0),lambda w,h,d:((0,h,0),(w,0,0),(0,0,d))),((0,-1,0),lambda w,h,d:((0,0,d),(w,0,0),(0,0,-d))),((0,0,1),lambda w,h,d:((0,h,d),(w,0,0),(0,-h,0))),((0,0,-1),lambda w,h,d:((w,h,0),(-w,0,0),(0,-h,0))),((1,0,0),lambda w,h,d:((w,h,d),(0,0,-d),(0,-h,0))),((-1,0,0),lambda w,h,d:((0,h,0),(0,0,d),(0,-h,0)))]
def cuts(a,b,off):
    "where a line from a to b crosses the edges of blocks"
    lo,hi=min(a,b),max(a,b); q=[k+off for k in range(math.floor(lo-off),math.ceil(hi-off)+1) if lo+1e-5<k+off<hi-1e-5]; q=[lo]+q+[hi]; return q if a<b else q[::-1]
def mesh(m,cells=True):
    B=[]                                                                    # in blocks
    for x,y,z,w,h,d,tx,fit,rot,em in m.b: B.append((np.array([x,y,z])/16,np.array([w,h,d])/16,tx,fit,rot,em))
    AA=[(o,o+s,i) for i,(o,s,tx,f,r,em) in enumerate(B) if r is None and TEX[tx['side']][...,3].min()>250]; LO=np.array([a[0] for a in AA]).reshape(-1,3); HI=np.array([a[1] for a in AA]).reshape(-1,3); ID=np.array([a[2] for a in AA])
    Q=[]
    for i,(o,s,tx,fit,rot,em) in enumerate(B):
        c0=o+s/2
        for fi,(n,f) in enumerate(F):
            t=tx['top' if n[1] else 'front' if n[2] else 'side']; O,U,V=[np.array(q,float) for q in f(*s)]; n=np.array(n,float); e=1 if em or TEX[t][...,4].min()>.3 else 0; lu,lv=np.linalg.norm(U),np.linalg.norm(V)
            if min(lu,lv)<1e-4: continue
            if rot is None:
                O=O+o; ax,ay=int(np.argmax(abs(U))),int(np.argmax(abs(V))); offs=(.5,0.,.5); cu,cv=cuts(O[ax],O[ax]+U[ax],offs[ax]),cuts(O[ay],O[ay]+V[ay],offs[ay])
                for a,b in zip(cu,cu[1:]):
                    for c,d in zip(cv,cv[1:]):
                        P=[]; 
                        for uu,vv in((a,c),(a,d),(b,d),(b,c)): p=O.copy(); p[ax]=uu; p[ay]=vv; P.append(p)
                        mid=sum(P)/4
                        if n[1]<0 and mid[1]<.02 and cells: continue
                        out=np.array([mid+(p-mid)*.96+n*.004 for p in P]); hid=((out[:,None]>LO-1e-6)&(out[:,None]<HI+1e-6)).all(-1).all(0)
                        if (hid&(ID!=i)).any(): continue
                        inn=np.array([mid+(p-mid)*.96-n*.0002 for p in P]); k=int(np.argmax(abs(n))); pl=np.where(n[k]>0,HI[:,k],LO[:,k]); same=((inn[:,None]>LO-1e-6)&(inn[:,None]<HI+1e-6)).all(-1).all(0)&(abs(pl-mid[k])<.0004)&(ID>i)
                        if same.any(): continue
                        def uv(p):
                            if fit: return (p-O)@U/lu**2,(p-O)@V/lv**2
                            su=(p[ax]-min(a,b)+ (min(a,b)-offs[ax])%1); sv=(p[ay]-min(c,d)+(min(c,d)-offs[ay])%1); return (su if U[ax]>0 else 1-su),(sv if V[ay]>0 else 1-sv)
                        Q.append((texname(t),e,P,[uv(p) for p in P],mid-n*.02))
            else:
                nu,nv=max(1,math.ceil(lu-1e-3)) if not fit else 1,max(1,math.ceil(lv-1e-3)) if not fit else 1
                for a in range(nu):
                    for c in range(nv):
                        u0,u1,v0,v1=a/nu,(a+1)/nu,c/nv,(c+1)/nv; P=[rot@(O+U*u+V*v-s/2)+c0 for u,v in((u0,v0),(u0,v1),(u1,v1),(u1,v0))]; nn=rot@n
                        if cells: 
                            out=np.array([p+nn*.004 for p in P])*1.; mid=sum(P)/4; out=mid+(np.array(P)-mid)*.96+nn*.004
                            if ((out[:,None]>LO)&(out[:,None]<HI)).all(-1).all(0).any(): continue
                        su,sv=(1,1) if fit else (lu/nu,lv/nv); g=(.5-su/2) if not fit else 0; h_=(.5-sv/2) if not fit else 0
                        Q.append((texname(t),e,P,[(g,h_),(g,h_+sv),(g+su,h_+sv),(g+su,h_)],sum(P)/4-nn*.02))
    return Q,B
def write(name,Q):
    T=sorted({q[0] for q in Q}); b=bytearray(struct.pack('>H',len(T)))
    for t in T: e=t.encode(); b+=struct.pack('>H',len(e))+e
    b+=struct.pack('>I',len(Q))
    for t,e,P,uv,c in Q:
        cx,cy,cz=math.floor(c[0]+.5),max(0,math.floor(c[1])),math.floor(c[2]+.5); b+=struct.pack('>BBbbb',T.index(t),e,cx,cy,cz)
        for p,w in zip(P,uv): b+=struct.pack('>hhhhh',*[round(float(v)*1000) for v in p],*[round(min(1,max(0,float(v)))*16384) for v in w])
    os.makedirs(OUT+'mesh',exist_ok=True); open(OUT+'mesh/'+name+'.bin','wb').write(b); return len(b)
def cells(Q,B,r):
    "which blocks the tower stands in: how high each is to stand on (0 to 4 quarters), and whether it gives light"
    C={}
    for t,e,P,uv,c in Q: k=(math.floor(c[0]+.5),max(0,math.floor(c[1])),math.floor(c[2]+.5)); C.setdefault(k,[0,0]); C[k][1]|=e
    g=(np.arange(4)+.5)/4; top=max(k[1] for k in C); pts=np.array([(x,y,z) for y in g for x in g for z in g])
    lo=np.array([o for o,s,*_ in B]); sz=np.array([s for o,s,*_ in B]); mid=lo+sz/2; R=[b[4] for b in B]
    for x in range(-r-2,r+3):
        for z in range(-r-2,r+3):
            for y in range(top+1):
                p=pts+np.array([x-.5,y,z-.5]); near=[i for i in range(len(B)) if (abs(mid[i]-np.array([x,y+.5,z]))<(sz[i]/2+.5 if R[i] is None else np.linalg.norm(sz[i])/2+.5)).all()]
                if not near: continue
                f=np.zeros(64,bool)
                for i in near: q=p-mid[i]; q=q if R[i] is None else q@R[i]; f|=(abs(q)<=sz[i]/2).all(1)
                lay=f.reshape(4,16).mean(1); h=0
                for j in range(4):
                    if lay[j]>.45: h=j+1
                if h and lay[:h].mean()<.4: h=0
                if h or (x,y,z) in C: C.setdefault((x,y,z),[0,0])[0]=h
    return C
if __name__=='__main__':
    tw=bytearray(); tot=0
    for t in(1,2,3):
        for i,(n,fn) in enumerate(ST):
            SPOTS.clear(); CORE.clear(); m=M(); fn(m,t,0.) ; r={1:4,2:5,3:6}[t]; Q,B=mesh(m); C=cells(Q,B,r); far=max(max(abs(k[0]),abs(k[2])) for k in C); hi=max(k[1] for k in C); size=write(f'tower_{t}_{i}',Q); tot+=size
            assert hi+1<=10*t,(n,t,'too high',hi+1)      # agreed: at most 10 blocks high for each tier
            assert far<=r+1,(n,t,far,[k for k in C if max(abs(k[0]),abs(k[2]))>r+1][:9]); assert len(CORE)==1
            tw+=struct.pack('>HBB',len(C),hi+1,len(SPOTS)); tw+=struct.pack('>4f',*CORE[0])
            for (x,y,z),(h,g) in sorted(C.items(),key=lambda k:(k[0][1],k[0])): tw+=struct.pack('>bbbb',x,y,z,h|g<<3)
            for q in SPOTS: tw+=struct.pack('>B5f',*q)
            print(n,t,'quads',len(Q),'blocks',len(C),'solid',sum(1 for c in C.values() if c[0]),'high',hi+1,'drones',len(SPOTS),size//1024,'KB')
    open(ROOT+'/nexus-mod/src/main/resources/data/starnexus/towers.bin','wb').write(tw)
    TOWER[0]=False; I=np.eye(3)
    for t in(1,2,3):
        m=M()
        if t<3:
            for a,h,d in((1.6,1.6,1.6),(1.2,2,1.2),(2,1.2,1.2),(1.2,1.2,2)): bx(m,0,-h/2,0,a,h,d,TI[t]['core'],em=True)
        else:
            for q in range(1,9):
                for w in(0,.52,1.04): u=q/8*1.5; bx(m,0,-math.sin(u),0,2*math.cos(u),2*math.sin(u)+.01,1.8*math.cos(u),'black',rot=RY(w))
        write(f'core_{t}_ball',mesh(m,False)[0]); m=M()
        if t<3: ring(m,0,0,0,1.75,.16,TI[t]['t'],20,I,.3)
        else:
            for k,(rr,tx) in enumerate(((1.28,'silo_white'),(1.5,'gold'),(1.74,'amber'),(1.98,'violet'))): ring(m,0,0,0,rr,.22,tx,36,I,.1,gap=.0 if k<2 else .25)
        Q=mesh(m,False)[0]; write(f'core_{t}_ring',[(a,1 if t==3 else b,*c) for a,b,*c in Q])
        if t==2: m=M(); ring(m,0,0,0,2.1,.14,'black',24,I,.14,gap=.35); write('core_2_ring2',[('#2',1,*c) for a,b,*c in mesh(m,False)[0]])
    lib.drone=real_drone; import drones
    for h in drones.HU:
        for j in drones.JO: m=M(); drones.dr(m,h,j,0,0,0,0,1/16,('white','orange','cyan')); Q,_=mesh(m,False); tot+=write(f'drone_{h.lower()}_{j}',Q); print(h,j,len(Q),end='; ')
    print('\nall',tot//1024,'KB')
    for k in OURS: Image.fromarray(np.clip(TEX[k][...,:4],0,255).astype('u1'),'RGBA').save(OUT+'textures/block/'+k+'.png')
    a=TEX['p_white'][...,:3]; a=np.clip(a/a.max()*255,0,255); Image.fromarray(a.astype('u1')).save(OUT+'textures/block/paint.png')
    os.remove('src.txt')
