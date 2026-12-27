// The creatures of the Shattered Belt, drawn the way Minecraft draws its own mobs: a few plain boxes, one colour to a
// pixel, the game's own light. Units are model pixels (16 to a block), feet at y=0, front is +z.
const rnd=(x,y,s)=>{let h=Math.imul(x+71,374761393)^Math.imul(y+53,668265263)^Math.imul(s+17,1274126177);h=Math.imul(h^h>>>13,1274126177);return((h^h>>>16)>>>0)/4294967296};
let SEED=1;
class Mob extends Mesh{
 constructor(){super();this.o=[];this.w=[];this.out=null;this.B=null}
 // a part that moves: turns about p, starts turned by r. For the game each one is written down by itself
 bone(n,{p=[0,0,0],r=[0,0,0]},f){if(!this.out)return this.at({p,r},f);const T=this.T,B=this.B;this.B={n,up:B&&B.n,p,r,q:[]};this.out.push(this.B);this.T=[[1,0,0],[0,1,0],[0,0,1],p.map(v=>-v)];f();this.T=T;this.B=B}
 // a part on one side, s = 1 left or -1 right, drawn as if on the left; "more" adds what hangs on it
 side(s,n,p,r,f,more){this.bone(n+(s>0?'L':'R'),{p:[s*p[0],p[1],p[2]],r:[r[0],s*r[1],s*r[2]]},()=>{s>0?f(s):this.at({s:[-1,1,1]},()=>f(s));more&&more(s)})}
 pair(n,p,r,f,more){for(const s of[1,-1])this.side(s,n,p,typeof r=='function'?r(s):r,f,more)}
 // box: centre, size, painter (face,x,y,w,h,noise) => colour | [colour,{e:shines,a:see-through}] | null for a hole.
 // faces: n front, s back, l and r sides (x=0 at the front), u top and d bottom (y=0 at the back)
 box(c,s,tex,r,p){const seed=SEED++,[W,H,D]=s,f=()=>{const F=(f,w,h,at,n)=>{const O=this.X([0,0,0]),N=this.X(n).map((q,i)=>q-O[i]),l=Math.hypot(...N)||1,m=N.map(q=>q/l),L=(a,b,e)=>Math.max(0,(m[0]*a+m[1]*b+m[2]*e)/Math.hypot(a,b,e)),li=Math.min(1,.42+.6*(L(.35,1,-.7)+L(-.35,1,.7)));
   const cw=Math.max(1,Math.round(w)),ch=Math.max(1,Math.round(h));if(this.out){const px=[];for(let y=0;y<ch;y++)for(let x=0;x<cw;x++)px.push(tex(f,x,y,cw,ch,rnd(x,y,seed*7+f.charCodeAt(0))));if(px.some(q=>q))this.B.q.push({p:[at(0,0),at(1,0),at(1,1),at(0,1)].map(q=>this.X(q)),n:m,w:cw,h:ch,px});return}for(let y=0;y<ch;y++)for(let x=0;x<cw;x++){let t=tex(f,x,y,cw,ch,rnd(x,y,seed*7+f.charCodeAt(0)));if(!t)continue;let e={};if(Array.isArray(t))[t,e]=t;const k=e.e?1:li,q=hex(t).map(v=>v*k),A=e.a??1,P=[[x,y],[x+1,y],[x+1,y+1],[x,y+1]].map(([i,j])=>this.X(at(i/cw,j/ch)));for(const i of[0,1,2,0,2,3])(A<1?this.w:this.o).push(...P[i],...q,A)}};
  const[x,y,z]=c,a=W/2,b=H/2,d=D/2;
  if(W&&H){F('n',W,H,(u,v)=>[x-a+u*W,y+b-v*H,z+d],[0,0,1]);if(D)F('s',W,H,(u,v)=>[x+a-u*W,y+b-v*H,z-d],[0,0,-1])}
  if(D&&H){F('l',D,H,(u,v)=>[x+a,y+b-v*H,z+d-u*D],[1,0,0]);if(W)F('r',D,H,(u,v)=>[x-a,y+b-v*H,z+d-u*D],[-1,0,0])}
  if(W&&D){F('u',W,D,(u,v)=>[x-a+u*W,y+b,z-d+v*D],[0,1,0]);if(H)F('d',W,D,(u,v)=>[x-a+u*W,y-b,z-d+v*D],[0,-1,0])}};r?this.at({p:p||c,r},f):f()}
}
const G=c=>[c,{e:1}],side=f=>f=='l'||f=='r';
// fur, rock, skin: a few shades scattered about
const ton=(...c)=>(f,x,y,w,h,r)=>c[Math.min(c.length-1,Math.floor(r*r*c.length*1.15))];
// a picture made of letters, one to a pixel
const art=(rows,key,flip)=>(f,x,y)=>{const R=rows[y]||'',k=R[flip?R.length-1-x:x];return k&&key[k]||null};
const ROCK=ton('#5d5570','#544c66','#665e7a','#4a435b','#716988');

const MOBS={
 whale:{k:2.5,say:['Drift Whale','friendly','Swims between the slabs. Feed it Star Dust and ride it.','About 13 blocks long'],mid:[0,20,-8],span:128,yaws:[-.95,-2.35],pitch:.2,dist:560,far:[0,24,0,150],draw(m){
  const hide=ton('#5f6690','#585f88','#687099','#50577d'),belly=ton('#d9d3c4','#cfc8b8','#e2dccf'),crust=ton('#3b3a55','#45445f','#33324b');
  // slate back, pale grooved belly, a row of lights down the side
  const skin=(o={})=>(f,x,y,w,h,r)=>{if(f=='d')return x%3==2?'#b5ad9c':belly(f,x,y,w,h,r);const b=Math.round(h*.3);if(f!='u'){if(y>=h-b)return(f=='n'||f=='s'?x:y)%3==2&&f!='l'&&f!='r'?'#b5ad9c':side(f)&&(h-1-y)%2==1?'#c3bcab':belly(f,x,y,w,h,r);if(y==h-b-1)return'#454b6e';if(side(f)&&o.dots&&y==h-b-3&&x%5==2)return G('#8cf3ff')}if(o.crust&&(f=='u'?rnd(x>>2,y>>2,o.crust)>.45:y<2&&rnd(x>>2,1,o.crust)>.5))return crust(f,x,y,w,h,r);return hide(f,x,y,w,h,r)};
  const head=(f,x,y,w,h,r)=>{if(side(f)){if(y>=5&&y<=7&&x>=7&&x<=9)return y==5?'#2c2f4a':x==8&&y==6?G('#8cf3ff'):'#14152a';if(y==9)return x<11?'#2b2d47':skin()(f,x,y,w,h,r)}if(f=='n'&&y==9)return'#2b2d47';return skin()(f,x,y,w,h,r)};
  m.bone('body',{p:[0,8,0]},()=>{
   m.box([0,8,0],[20,14,28],skin({dots:1,crust:5}));m.bone('head',{p:[0,8,13]},()=>m.box([0,7.5,20.5],[18,13,13],head));
   m.bone('tail',{p:[0,9,-14],r:[4,0,0]},()=>{m.box([0,9,-19],[14,10,11],skin({dots:1,crust:8}));m.bone('end',{p:[0,9,-24],r:[5,0,0]},()=>{m.box([0,9.5,-28.5],[8,6,9],skin());
    m.pair('fluke',[0,10,-32],[0,20,6],()=>m.box([6.5,10,-35.5],[13,2,8],(f,x,y,w,h,r)=>f=='u'&&y==0?G('#8cf3ff'):hide(f,x,y,w,h,r)))})});
   m.pair('fin',[10,4,6],[0,18,-16],()=>m.box([17,3.5,6],[15,2,8],(f,x,y,w,h,r)=>f=='d'?belly(f,x,y,w,h,r):f=='u'&&x==w-1?G('#8cf3ff'):hide(f,x,y,w,h,r)));
   // star shards: crossed flat pictures, like the game's amethyst clusters
   const big=['...ww...','..wccw..','..wccd..','.wwccd..','.wccbdw.','.wccbdcw','wwccbdcd','wccbbdcd','wccbbdbd','.ccbbdb.'],key={w:G('#eafdff'),c:G('#93ecfa'),b:G('#5cc4e0'),d:G('#3f97bd')},sm=big.filter((_,i)=>i!=3&&i!=4&&i!=7&&i!=0);
   for(const[x,z,a,q]of[[2,4,big,10],[-6,9,sm,20],[-4,-5,sm,30],[6,-10,sm,5]]){const h=a.length;for(const t of[45,-45])m.box([x,15+h/2-.3,z],[8,h,0],art(a,key),[0,t+q,0])}
  })}},
 breather:{k:2,say:['Breather','friendly','Full of air. Stand under it and your oxygen refills.','About 3 blocks tall'],mid:[0,27,0],span:70,yaws:[-.5,.75],pitch:.16,far:[40,0,0,112],draw(m){
  const leg=ton('#4fb3a6','#48a89c','#5cc2b3','#3f988e');
  m.bone('body',{p:[0,20,0]},()=>{
   // like a slime: a solid middle with a sleepy face, inside a see-through bell
   m.box([0,19.5,0],[10,9,10],(f,x,y,w,h,r)=>{if(f=='n'){if(y==4&&(x==1||x==2||x==7||x==8))return'#1d5a58';if(y==5&&(x==4||x==5))return'#2f7c76';if(y==5&&(x==1||x==8))return'#f4b8b0'}return G(['#c9ffe9','#bdf8df','#d8fff0'][Math.floor(r*3)])});
   const glass=(lo,hi)=>(f,x,y,w,h,r)=>{const ed=x==0||x==w-1||(f=='u'&&(y==0||y==h-1))||(f!='u'&&y==0);if(f=='d')return null;if(hi&&f=='u'&&x>1&&x<w-2&&y>1&&y<h-2)return null;if(lo&&f!='u'&&x>1&&x<4&&y>1&&y<5&&!(x==3&&y>2))return['#ffffff',{a:.8}];return[ed?'#8ff0da':r>.86?'#a9f7e6':'#5fcdbd',{a:ed?.75:.4}]};
   m.box([0,26,0],[12,3,12],glass(0,0));m.box([0,19.5,0],[16,10,16],glass(1,1));
   // a frilled hem, and thin arms that spread a little
   m.sym(s=>m.box([8.2*s*s,13.5,0],[0,4,16],(f,x,y,w,h,r)=>y<2||x%4<2&&y<3||x%4==0?leg(f,x,y,w,h,r):null));for(const z of[8.2,-8.2])m.box([0,13.5,z],[16,4,0],(f,x,y,w,h,r)=>y<2||x%4<2&&y<3||x%4==0?leg(f,x,y,w,h,r):null);
   [[-5,-5,12],[0,-6,9],[5,-5,13],[-6,0,9],[6,0,11],[-5,5,13],[0,6,8],[5,5,11]].forEach(([x,z,h],i)=>m.bone('arm'+i,{p:[x,14.5,z],r:[-z*2.2,0,x*2.2]},()=>m.box([x,14.5-h/2,z],[2,h,2],(f,X,y,w,H,r)=>y>=H-2&&f!='u'?G('#c9ffe9'):y%4==3?'#37877e':leg(f,X,y,w,H,r))));
   for(const x of[-2.5,2.5])m.bone(x<0?'innerR':'innerL',{p:[x,15,0]},()=>m.box([x,11,0],[3,9,3],ton('#8fded0','#80d2c3','#9deadb')));
   for(const[x,y,z,s]of[[4,5,3,2],[-4,2,-2,1],[1,1,5,1],[-3,7,5,2]])m.box([x,y,z],[s,s,s],()=>['#e4fff8',{e:1,a:.8}])})}},
 moth:{say:['Lumen Moth','friendly','Swarms round star shards, so it shows you where to mine.','About 1 and a half blocks wide'],mid:[0,8,0],span:36,yaws:[-.5,2.55],pitch:.5,far:[26,0,0,84],draw(m){
  const fur=ton('#efe2c4','#e6d7b4','#f6ecd4','#dbc99f');
  const ears=()=>m.sym(()=>m.box([2,14,6],[4,5,0],art(['.yy.','.dy.','.d..','d...','d...'],{y:G('#ffd86b'),d:'#5a478f'}),[-15,0,0]));
  m.bone('body',{p:[0,8,0]},()=>{m.box([0,8,0],[5,5,6],fur);m.bone('head',{p:[0,8.5,3]},()=>{m.box([0,8.5,5],[6,6,4],(f,x,y,w,h,r)=>{if(f=='n'&&y>1&&y<5&&(x<2||x>3))return y==2&&(x==0||x==4)?'#ffffff':'#2a2140';if(side(f)&&x==0&&y>1&&y<5)return'#2a2140';return fur(f,x,y,w,h,r)});ears()});
  m.box([0,8.2,3],[7,5,1],ton('#d9b877','#cfab66','#e4c78c'));
  m.box([0,7.5,-6],[4,4,6],(f,x,y,w,h,r)=>{const s=f=='u'||f=='d'?y:side(f)?w-1-x:0;return f=='s'?(x%3&&y%3?G('#fff3c4'):G('#ffd86b')):s%3==0?G('#ffd86b'):fur(f,x,y,w,h,r)});
  const key={p:'#8a74c8',d:'#5a478f',l:'#a894de',y:G('#ffd86b'),w:G('#fff3c4')},A=['....dddddddd','.dddpppppppd','dpplpppyyppd','pppllpywwypd','ppplppywwypd','.pppplpyyppd','..ppppppppd.','...ddpppydy.','.....dydy...'],B=['.dddddd..','dpppppppd','pplpyypdd','ppppyyppd','.ppppppd.','..dpppd..','...dyd...','....y....'];
  m.pair('front',[2,10.2,1],[0,0,22],()=>m.box([8,10.2,1],[12,0,9],art(A.slice().reverse(),key)));m.pair('back',[2,9.6,-4],[0,8,12],()=>m.box([6.5,9.6,-6],[9,0,8],art(B.slice().reverse(),key)));
  m.sym(()=>{for(const z of[-1.5,.5,2.5])m.box([1.5,4.5,z],[1,2,1],()=>'#5a478f')})})}},
 stalker:{say:['Rift Stalker','hostile','Freezes while your headlamp is on it. Never turn your back.','About 3 and a half blocks tall'],mid:[0,27,2],span:66,yaws:[-.55,.7],pitch:.12,far:[34,0,0,118],ground:1,draw(m){
  const sk=ton('#1b1626','#16121f','#221c2f','#120f1a'),P=G('#ff6fe0'),W=G('#ffc4f4'),bone=ton('#d8d2c6','#cbc4b6','#e3ded4');
  // a jagged line down a limb
  const crack=s=>(f,x,y,w,h,r)=>{const c=Math.floor(rnd(y>>1,3,s)*w);return x==c&&rnd(y>>2,5,s+f.charCodeAt(0))>.68?P:sk(f,x,y,w,h,r)};
  const body=(f,x,y,w,h,r)=>{if(f=='n'){if(y>=2&&y<=5&&(x==3||x==4))return y==3||y==4?W:P;if(y==4&&(x==2||x==5))return P;if((y==7||y==9||y==11)&&x!=3&&x!=4)return bone(f,x,y,w,h,r);if((y==8||y==10||y==12)&&(x==3||x==4))return P}if(f=='s'&&(x==3||x==4)&&y%3!=2)return bone(f,x,y,w,h,r);return sk(f,x,y,w,h,r)};
  const face=art(['bbbppbbb','bbbbpbbb','bkkppkkb','bkekpkek'.slice(0,8),'bbkppkbb','bbbpbbbb','bcbppbcb','bkbkpbkb','kbkbkbkb'],{b:'#d8d2c6',c:'#b7af9f',k:'#1b1626',p:P,e:W});
  m.pair('leg',[2.5,25,0],s=>[s>0?-8:6,0,0],s=>m.box([2.5,19,0],[3,13,3],crack(21+s)),s=>m.side(s,'shin',[2.5,13,0],[s>0?4:8,0,0],()=>{m.box([2.5,6.5,0],[3,13,3],crack(11+s));m.box([2.5,.5,1],[3,1,5],sk)}));
  m.bone('torso',{p:[0,25,0],r:[12,0,0]},()=>{m.box([0,32,0],[8,14,4],body);m.box([0,38.5,-2.5],[2,2,2],bone);m.box([0,34.5,-2.5],[2,2,2],bone);
   m.pair('arm',[5.5,38,0],s=>[s>0?-32:-6,0,7],s=>m.box([5.5,32,0],[3,13,3],crack(31+s)),s=>m.side(s,'fore',[5.5,26,0],[-16,0,0],()=>{m.box([5.5,19.5,0],[3,13,3],crack(41+s));for(const x of[4.5,5.5,6.5])m.box([x,x==5.5?10.5:11,x==5.5?1:0],[.8,5,1],(f,X,y,w,h)=>y>=h-2?'#e3ded4':'#2c253b')}));
   m.bone('head',{p:[0,39,1],r:[-6,0,5]},()=>{m.box([0,43.5,2],[8,9,8],(f,x,y,w,h,r)=>f=='n'?face(f,x,y):x<3&&side(f)||f=='u'&&y>h-4?((f=='u'&&(x==3||x==4))?P:bone(f,x,y,w,h,r)):sk(f,x,y,w,h,r));
    m.sym(()=>{m.box([3,49.5,1],[2,4,2],sk);m.box([4,53,1],[2,4,2],(f,x,y,w,h,r)=>y==0||f=='u'?P:sk(f,x,y,w,h,r))})})})}},
 mite:{say:['Leech Mite','hostile','Hunts in packs and drains the power of your suit.','Less than 1 block tall'],mid:[0,6,-2],span:33,yaws:[-.6,2.5],pitch:.32,far:[25,0,0,88],ground:1,draw(m){
  const sh=ton('#6a4f63','#604759','#755970','#54404f'),pl=ton('#443449','#3b2d40','#4e3d54'),O=G('#ffb03a'),Y=G('#ffe08a');
  const seg=(f,x,y,w,h,r)=>{const b=f=='u'?y==0:side(f)?x==w-1:f=='s';if(f=='d')return sh(f,x,y,w,h,r);if(side(f)&&y==h-3&&x>0&&x<w-1)return O;if(f=='u'||y<2)return b||(f=='u'&&(x==0||x==w-1))?'#2f2434':pl(f,x,y,w,h,r);return sh(f,x,y,w,h,r)};
  const mouth=art(['spppppps','pwkwkwkp','swoooows','skoyyoks','swoyyows','skoooks'+'s','swkwkwks'],{s:'#604759',p:'#443449',w:'#efe6d2',k:'#1d1220',o:O,y:Y});
  m.bone('head',{p:[0,5.5,5]},()=>m.box([0,5.5,7],[8,7,4],(f,x,y,w,h,r)=>f=='n'?mouth(f,x,y):f=='u'&&y==2&&(x==1||x==6)?O:side(f)&&y==2&&x==1?O:seg(f,x,y,w,h,r)));
  const spikes=(z,y,n,a)=>m.box([0,y,z],[0,3,n],(f,X,Y)=>a[Y].includes(X)?'#cfc5b0':null);
  m.bone('body',{p:[0,6,2]},()=>{m.box([0,6,2],[10,8,6],seg);spikes(2,11.5,6,[[2],[1,2,5],[0,1,2,4,5]])});m.bone('rear',{p:[0,5.5,-1]},()=>{m.box([0,5.5,-3.5],[8,7,5],seg);spikes(-3.5,10.5,5,[[2],[2,3],[1,2,3]]);
  m.bone('end',{p:[0,5,-6]},()=>{m.box([0,5,-8],[6,5,4],seg);
  // a tail that curls up like a scorpion's, with the stolen power in its tip
  m.bone('tail',{p:[0,6,-10]},()=>{m.box([0,6.5,-11],[4,4,3],seg,[28,0,0]);m.box([0,10,-12.5],[3,5,3],seg);m.box([0,13.7,-11.7],[3,3,3],(f,x,y)=>x==1&&y==1?Y:O)})})});
  [[5,3.5,-14],[4.5,.5,0],[4,-4,14]].forEach(([x,z,a],i)=>m.pair('leg'+i,[x,4,z],[0,a,0],()=>{m.box([x+2,4.5,z],[4,2,2],pl);m.box([x+4,2.5,z],[2,5,2],(f,X,y,w,h,r)=>y==h-1?O:pl(f,X,y,w,h,r))}))}}};
const mob=n=>{SEED=1;const m=new Mob();const K=MOBS[n].k||1;m.at({s:[K,K,K]},()=>MOBS[n].draw(m));return m};
// a player and a floating piece of the Belt to stand on
const person=(m,x,y=0,z=0)=>{const c=ton('#c99a78','#c08f6d','#d1a482'),b=ton('#3f8f9c','#38848f','#479aa8'),l=ton('#414a86','#3a4278','#495293'),h=ton('#4b3322','#422c1d','#543a28');m.at({t:[x,y,z]},()=>{
 m.box([0,28,0],[8,8,8],(f,X,Y,w,H,r)=>f=='u'||(f=='n'?Y<2||Y==2&&(X==0||X==7):f=='s'?Y<6:side(f)&&(Y<2||Y<5&&X>3))?h(f,X,Y,w,H,r):f=='n'&&Y==4&&(X==1||X==6)?'#ffffff':f=='n'&&Y==4&&(X==2||X==5)?'#3f4a9c':f=='n'&&Y==6&&X>2&&X<5?'#8f5a48':c(f,X,Y,w,H,r));
 m.box([0,18,0],[8,12,4],b);m.sym(()=>{m.box([6,18,0],[4,12,4],(f,X,Y,w,H,r)=>f=='u'||f!='d'&&Y<4?b(f,X,Y,w,H,r):c(f,X,Y,w,H,r));m.box([2,6,0],[4,12,4],(f,X,Y,w,H,r)=>Y>9&&f!='u'?'#5a5a60':l(f,X,Y,w,H,r))})})};
const slab=(m,x0,x1,z0,z1)=>{for(let x=x0;x<x1;x++)for(let z=z0;z<z1;z++)m.box([x*16+8,-8,z*16+8],[16,16,16],(f,X,Y,w,h,r)=>rnd(X>>1,Y>>1,x*5+z)>.93?'#8f86a8':X==0||Y==0?'#4a435b':ROCK(f,X,Y,w,h,r))};
class Pix{
 constructor(cv){const g=this.g=cv.getContext('webgl2',{antialias:true,preserveDrawingBuffer:true,alpha:true,premultipliedAlpha:false});this.cv=cv;const p=this.p=g.createProgram();for(const[t,s]of[[g.VERTEX_SHADER,`#version 300 es
layout(location=0)in vec3 p;layout(location=1)in vec4 c;uniform mat4 M;out vec4 k;void main(){k=c;gl_Position=M*vec4(p,1);}`],[g.FRAGMENT_SHADER,`#version 300 es
precision highp float;in vec4 k;out vec4 C;void main(){C=k;}`]]){const h=g.createShader(t);g.shaderSource(h,s);g.compileShader(h);g.attachShader(p,h)}g.linkProgram(p);this.b=g.createBuffer()}
 draw(m,w,h,{yaw,pitch,mid,span,dist=170}){const g=this.g;this.cv.width=w;this.cv.height=h;const cy=Math.cos(yaw),sy=Math.sin(yaw),cp=Math.cos(pitch),sp=Math.sin(pitch),R=[cy,sy*sp,-sy*cp,0,cp,sp,sy,-cy*sp,cy*cp],s=2/span,M=new Float32Array(16);
  for(let c=0;c<3;c++){M[c*4]=R[c*3]*s*h/w;M[c*4+1]=R[c*3+1]*s;M[c*4+2]=-R[c*3+2]/400;M[c*4+3]=-R[c*3+2]/dist}M[15]=1;for(let k=0;k<4;k++)M[12+k]=-(M[k]*mid[0]+M[4+k]*mid[1]+M[8+k]*mid[2])+(k==3?1:0);
  g.viewport(0,0,w,h);g.clearColor(0,0,0,0);g.clear(g.COLOR_BUFFER_BIT|g.DEPTH_BUFFER_BIT);g.enable(g.DEPTH_TEST);g.useProgram(this.p);g.uniformMatrix4fv(g.getUniformLocation(this.p,'M'),false,M);g.bindBuffer(g.ARRAY_BUFFER,this.b);
  for(const[a,t]of[[m.o,0],[m.w,1]]){if(!a.length)continue;g.bufferData(g.ARRAY_BUFFER,new Float32Array(a),g.STATIC_DRAW);g.enableVertexAttribArray(0);g.enableVertexAttribArray(1);g.vertexAttribPointer(0,3,g.FLOAT,false,28,0);g.vertexAttribPointer(1,4,g.FLOAT,false,28,12);if(t){g.enable(g.BLEND);g.blendFuncSeparate(g.SRC_ALPHA,g.ONE_MINUS_SRC_ALPHA,g.ONE,g.ONE_MINUS_SRC_ALPHA);g.depthMask(false)}g.drawArrays(g.TRIANGLES,0,a.length/7);g.depthMask(true);g.disable(g.BLEND)}}
}
// for the game: every part with its faces, and one picture that holds them all; a second picture with only what shines
async function save(n){SEED=1;const m=new Mob();m.out=[];MOBS[n].draw(m);const all=m.out.flatMap(b=>b.q).sort((a,b)=>b.h-a.h||b.w-a.w);let W=64,H;const lay=()=>{let x=0,y=0,row=0;for(const q of all){if(x+q.w>W){x=0;y+=row;row=0}q.x=x;q.y=y;x+=q.w;row=Math.max(row,q.h)}return y+row};while((H=lay())>W)W*=2;let P=16;while(P<H)P*=2;H=P;
 const pic=g=>{const c=document.createElement('canvas');c.width=W;c.height=H;const d=c.getContext('2d'),I=d.createImageData(W,H);for(const q of all)q.px.forEach((t,i)=>{if(!t)return;const[k,e]=Array.isArray(t)?t:[t,{}];if(g&&(!e.e||(e.a??1)<1))return;I.data.set([...hex(k).map(v=>Math.round(v*255)),g?255:Math.round((e.a??1)*255)],((q.y+(i/q.w|0))*W+q.x+i%q.w)*4)});d.putImageData(I,0,0);return new Promise(r=>c.toBlob(r,'image/png'))};
 const R=v=>Math.round(v*1000)/1000,is=(q,f)=>q.px.some(t=>Array.isArray(t)&&f(t[1])),J={w:W,h:H,scale:MOBS[n].k||1,bones:m.out.map(b=>({n:b.n,up:b.up,p:b.p,r:b.r,q:b.q.map(q=>[...q.p.flat().map(R),...q.n.map(R),q.x,q.y,q.x+q.w,q.y+q.h,(is(q,e=>e.a<1)?2:is(q,e=>e.e)?1:0)+(q.px.every(t=>Array.isArray(t)&&t[1].e)?4:0)])}))};
 for(const[f,b]of[[`mob_${n}.json`,JSON.stringify(J)],[`mob_${n}.png`,await pic(0)],[`mob_${n}_glow.png`,await pic(1)]]){const r=await fetch('/gear/'+f,{method:'POST',body:b});if(!r.ok)throw Error(f)}return`${n}: ${m.out.length} parts, ${all.length} faces, ${W}x${H}`}
