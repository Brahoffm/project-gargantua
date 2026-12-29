// The Drifter Packs: ten backpacks, five of vanilla materials and five of ours. All share one round window into a pocket of space.
// A pack is built round (0,0,0) with its window toward +z; on() hangs it on a back. Uses the kit of goliath.js.
const cloth=(base,trim,pt='plain',o={})=>pm(base,trim,'cloth',pt,{tw:-.1,...o}),met=(base,trim,pt='plain')=>pm(base,trim,'metal',pt,{tw:-.1}),hul=(base,glow,pt='plain')=>pm(base,glow,'hull',pt,{tw:-.1});
const lit=c=>pm(c,c,'metal','plain',{tw:9,te:1});
const PK=[
 {id:'leather',name:'Leather',c:'#d99a5b',glow:'#8f7bff'},{id:'iron',name:'Iron',c:'#dfe3e8',glow:'#8fb4ff'},{id:'gold',name:'Gold',c:'#ffd84a',glow:'#ffc23a'},{id:'diamond',name:'Diamond',c:'#5ff0e0',glow:'#5ff0e0'},{id:'netherite',name:'Netherite',c:'#b89aa0',glow:'#ff7a3a'},
 {id:'night',name:'Nightsteel',c:'#ffa23e',glow:'#ffa23e'},{id:'tide',name:'Tidesteel',c:'#59e8ff',glow:'#4fe0ff'},{id:'belt',name:'Beltium',c:'#c9a4ff',glow:'#ff9a4a'},{id:'fault',name:'Faultsteel',c:'#6effa8',glow:'#6effa8'},{id:'hole',name:'Black Hole',c:'#c9b8ff',glow:RAIN}];
// the window: a dark pane with stars, in a ring; r grows with the tier
function porthole(m,z,r,ring,glow,n=14,y=0){const p=pm('#0a0c22',glow,'glass','plain',{tw:-.1});for(const[a,b]of[[1,.42],[.86,.72],[.6,.92]])m.b([0,y,z],[2*r*a,2*r*b,.5],p);m.b([0,y,z+.12],[r*.42,r*.42,.5],lit(glow),[0,0,45]);m.b([0,y,z+.2],[r*.2,r*.2,.5],lit('#ffffff'),[0,0,45]);
 ringF(m,[0,y,z+.35],r+.25,n,[.95,2*PI*(r+.7)/n+.1,.9],i=>Array.isArray(ring)?ring[i%ring.length]:ring)}
const straps=(m,a,b)=>m.sym(()=>{m.b([2.9,-.2,-3.55],[1.5,11,.7],a);m.b([2.9,3,-3.6],[1.9,1,1],b)});
const SHAPE=[
 // a stuffed sack, its flap tied down, a rolled blanket on top
 m=>{const l=cloth('#8a5a33','#5d3a1f'),d=cloth('#64401f','#3f2712'),k=cloth('#b98352','#6b4526'),b=cloth('#7a2f33','#c9a46a'),r=cloth('#d8c08c','#8f7a4c');
  rb(m,[0,-1.4,0],[8.6,8.4,5.4],l,1.4);rb(m,[0,-3.4,.3],[9.2,4.4,6],l,1.3);rb(m,[0,2.2,.2],[8.2,3,5.8],k,.9);m.b([0,.6,3],[7.4,1.4,.5],k);m.b([0,-.4,3.05],[4.8,.9,.4],k);
  rb(m,[0,4.9,-.2],[11.4,2.9,2.9],b,.9);m.sym(()=>{m.b([3.2,4.9,-.2],[.9,3.3,3.3],r);m.b([5.8,4.9,-.2],[.35,1.5,1.5],r)});m.sym(()=>rb(m,[4.9,-3.4,0],[1.8,3.6,3.6],d,.6));m.b([0,-5.8,.1],[7.6,.8,4.8],d);
  porthole(m,3.2,1.5,[r,d],'#8f7bff',10,-2.6);straps(m,d,r)},
 // the same sack in iron bands
 m=>{const l=cloth('#6e4a30','#40291a'),d=cloth('#4b301e','#2a1a10'),i=met('#c9ced6','#8b919c'),j=met('#8e949f','#5f6570');
  rb(m,[0,-1,0],[8.8,9.6,5.6],l,1.1);for(const y of[-4.6,2.6])rb(m,[0,y,0],[9.4,1.5,6.2],i,.4);m.sym(()=>{m.b([3.5,-1,3.05],[1.2,6.4,.6],i);m.b([3.5,1.4,3.45],[.6,.6,.4],j);m.b([3.5,-3.4,3.45],[.6,.6,.4],j);rb(m,[5.1,-2,0],[2,4.6,3.8],d,.5);m.b([5.6,-.6,0],[1.2,.9,4.1],i)});
  rb(m,[0,4.6,-.1],[8.2,2.2,5],l,.8);m.b([0,5.9,-.2],[3.6,.7,1],i);m.sym(()=>m.b([1.7,5.5,-.2],[.6,.9,1],j));porthole(m,3.1,2,[i,i,j],'#8fb4ff',12,-1);straps(m,d,i)},
 // a gilded case with two bottles of light
 m=>{const w=cloth('#4a2a52','#2c1733'),g=met('#f2c33a','#fff0a0'),h=met('#b9841f','#f2c33a'),q=met('#f2c33a','#8a5b12','inlay');
  rb(m,[0,-.8,0],[8.6,10,5.6],w,.8);m.sym(()=>{for(const y of[-5,3.6])rb(m,[3.7,y,2],[2.4,2.4,2.4],g,.5);m.b([4.3,-.7,2.8],[.8,7,.8],h);m.b([4.3,-.7,-2.4],[.8,7,.8],h)});for(const y of[-5.6,4.2]){m.b([0,y,2.8],[6,.8,.8],g)}
  rb(m,[0,5.3,0],[7.6,1.8,5],q,.5);m.b([0,6.6,0],[2.4,1.2,1.2],g);m.b([0,7.4,0],[1.1,1.1,1.1],lit('#ffc23a'),[0,45,0]);
  m.sym(()=>{m.b([5.5,-1.2,0],[1.7,4.6,1.7],lit('#ffd873'));m.b([5.5,1.5,0],[2.3,1,2.3],g);m.b([5.5,2.4,0],[1.1,1,1.1],h);m.b([5.5,-3.8,0],[2.3,1,2.3],g)});porthole(m,3,2.3,[g,h],'#ffc23a',14,-.8);straps(m,w,g)},
 // crystal plates on a dark frame
 m=>{const f=met('#22424e','#5ff0e0'),d=met('#49dfd2','#c9fff8'),e=met('#2aa7a6','#8ff5ea'),g=pm('#ffffff','#ffffff','metal','gem');
  rb(m,[0,-.6,0],[8.8,10.4,5.8],f,.8);m.sym(()=>{m.b([3.4,2.9,3],[2.8,2.8,.9],d,[0,0,45]);m.b([3.4,-4.2,3],[2.8,2.8,.9],e,[0,0,45]);m.b([4.8,-.6,0],[.9,7,4],d);m.b([5.3,-.6,0],[.7,3.2,2.4],e);shard(m,d,[4,4.2,-.4],[0,0,-24],4.6,1.7);shard(m,e,[4.9,-3.6,0],[0,0,-128],2.8,1.5)});
  shard(m,d,[0,4.2,-.4],[0,0,0],4.6,2.2);shard(m,g,[1.7,4.3,.6],[8,0,-12],2.8,1.1);shard(m,g,[-1.7,4.3,.6],[8,0,12],2.8,1.1);rb(m,[0,4.5,0],[8,1.4,5.2],f,.4);porthole(m,3.1,2.6,[d,e,e],'#5ff0e0',14,-.7);straps(m,f,d)},
 // an armoured strongbox with embers under its plates
 m=>{const n=met('#443c42','#6a5a60'),k=met('#2b2529','#50444a'),o=lit('#ff7a3a'),b=met('#6b5d63','#a08c92');
  rb(m,[0,-.6,0],[9,10.8,6],k,.6);m.b([0,-.6,0],[9.3,.6,6.3],o);m.b([0,3.2,0],[9.2,.45,6.2],o);m.b([0,-4.4,0],[9.2,.45,6.2],o);m.sym(()=>{for(const y of[-5,3.9])rb(m,[3.9,y,2.2],[3,3,2.8],n,.5);m.b([4.9,1.3,0],[1.1,2.8,5],n);m.b([4.9,-2.5,0],[1.1,2.8,5],n);m.b([3.9,3.9,3.75],[.9,.9,.4],b);m.b([3.9,-5,3.75],[.9,.9,.4],b);m.chain([3.4,5,-.6],[-16,0,-16],3,[1.7,1.7,1.7],[b,n],{bend:-10,end:.5})});
  rb(m,[0,5.2,0],[7,1.6,5],n,.5);m.b([0,6.2,0],[3.4,.6,1.2],b);porthole(m,3.3,2.7,[n,n,b],'#ff7a3a',14,-.6);straps(m,k,b)},
 // the first sealed one: a white space case
 m=>{const t=TH.goliath;rb(m,[0,-.4,0],[9.4,11.4,5.6],t.h,1.4);rb(m,[0,-.4,1.2],[7.6,9.6,5],t.m,1.2);rb(m,[0,5.6,0],[5.6,1.6,3.8],t.d,.5);m.b([0,6.6,0],[3,.5,1.1],t.b);m.sym(()=>{m.b([4.85,-.4,0],[.4,6.6,1],t.w);rb(m,[5.3,-3.2,0],[1.6,3.4,3.6],t.d,.5);m.b([6.15,-3.2,0],[.3,.6,2.2],t.w);m.b([3.2,3.6,3.75],[1.1,.5,.3],t.w)});
  m.b([0,-4.7,3.8],[4,.5,.3],t.w);m.b([3.4,7.4,-.8],[.4,3.4,.4],t.b);m.b([3.4,9.3,-.8],[.9,.9,.9],t.g);porthole(m,3.75,2.8,[t.b,t.b,t.w],'#ffa23e',12,-.2);straps(m,t.d,t.b)},
 // two tanks of water, and pipes
 m=>{const t=TH.goliath_dive,q=pm('#1d7fa8','#4fe0ff','glass','plain',{tw:-.1});rb(m,[0,-.2,0],[8,11.4,5.4],t.h,1.2);rb(m,[0,-.2,1.2],[6.8,9.4,4.8],t.d,1);
  m.sym(()=>{rb(m,[5.7,-.6,-.2],[3,8.2,3.4],q,.7);m.b([5.7,-2.2,-.2],[2.1,4.4,2.5],lit('#2fb7e0'));for(const y of[-4.9,3.7])rb(m,[5.7,y,-.2],[3.6,1.4,4],t.h,.5);m.b([5.7,-.6,1.6],[.6,7.4,.4],t.b);m.b([5.7,5,-.2],[1,1.6,1],t.b);m.b([4,5.9,-.2],[4.2,.9,.9],t.b);m.b([5.7,-5.9,-.2],[1.4,.8,1.4],t.w)});
  rb(m,[0,5.9,-.1],[4.6,1.8,3.6],t.m,.5);m.b([0,7,-.1],[2,.6,2],t.w);m.b([0,-4.7,3.7],[3.6,.5,.3],t.w);porthole(m,3.65,3,[t.b,t.w,t.b],'#4fe0ff',12,-.1);straps(m,t.d,t.b)},
 // rocket pods, sun panels, and stones that circle it
 m=>{const t=TH.goliath_belt;rb(m,[0,0,0],[8.6,11.2,5.8],t.h,1.3);rb(m,[0,0,1.2],[7,9.2,5.2],t.d,1);rb(m,[0,6,0],[6,1.7,4],t.m,.5);
  m.sym(()=>{rb(m,[5.4,-2.4,-.4],[2.8,5.6,3.4],t.m,.7);m.b([6.85,-2.2,-.4],[.3,3.2,.8],t.w);nozzle(m,t,[5.4,-5,-.4],2.4);m.at({t:[4.4,3.6,-.6],r:[0,18,16]},()=>{m.b([.8,0,0],[1.6,.6,.6],t.j);for(let i=0;i<2;i++){m.b([3+i*2.9,0,0],[2.6,3.8,.35],t.v);m.b([3+i*2.9,2,0],[2.7,.35,.5],t.b);m.b([3+i*2.9,-2,0],[2.7,.35,.5],t.b)}m.b([7.5,0,0],[.4,4.2,.5],t.w)})});
  porthole(m,3.85,3,[t.b,t.b,t.w],'#ff9a4a',12,0);m.at({t:[0,0,3.9],r:[68,0,14]},()=>{for(let i=0;i<22;i++){const a=i*2*PI/22,r=4.7+(i*53%7)*.11;rock(m,i%7==3?t.g:[t.b,t.m,t.j][i%3],[r*C(a),((i*29%7)-3)*.09,r*S(a)],.45+(i*31%5)*.14,i)}});straps(m,t.d,t.b)},
 // cracked open, crystals growing out of the light
 m=>{const t=TH.goliath_fault,g=lit('#6effa8');rb(m,[0,-.2,0],[7.6,10.6,5],t.d,.9);m.b([0,-.2,0],[7.9,10,4.4],g);
  m.sym(s=>{m.at({t:[s>0?.35:.5,s>0?.4:-.3,0],r:[0,0,s>0?-3:-4]},()=>{rb(m,[2.9,2.9,.2],[4.6,4.8,6.4],t.h,.9);rb(m,[3.1,-2.9,.2],[4.8,5.2,6.4],t.m,.9);m.b([5.5,.2,0],[.4,8,1],g)});shard(m,t.g,[2.6,4.6,-.6],[-6,0,-18],5.8,1.7);shard(m,g,[4,3.8,.6],[8,0,-40],3.8,1.2);shard(m,t.g,[5,-3.6,.2],[0,0,-112],3.4,1.4)});
  shard(m,t.g,[0,4.8,-.6],[-4,0,4],7.4,2);shard(m,g,[-1.2,4.8,1],[14,0,14],3.6,1);porthole(m,3.75,3.1,[t.b,t.m,t.b,t.w],'#6effa8',12,-.2);straps(m,t.d,t.b)},
 // a bag cut out of the night: one flat dark shape, its stars and the black hole in its window are drawn in by tools/pack_screen_mock.py
 (m,B=pm('#6c6c72','#6c6c72','hull','plain',{tw:-.1}))=>{const L=pm('#ffffff','#ffffff','metal','plain',{tw:9,te:1});rb(m,[0,-.3,0],[9.6,11.6,5.8],B,1.6);rb(m,[0,-.3,1.4],[8,9.6,5],B,1.3);rb(m,[0,5.7,0],[7.4,2.2,4.8],B,.8);rb(m,[0,-6.4,.2],[8.6,2.2,3.8],B,.9);
  m.sym(()=>{rb(m,[5.5,-2.3,0],[2.8,5.8,4.2],B,.9);m.b([6.95,-2.3,0],[.3,3.4,.5],L);rb(m,[4.9,3.1,-.4],[2.2,3.2,3.6],B,.8);m.b([1.5,7.3,-.2],[.8,1.6,.9],B);m.b([2.6,5.7,2.45],[.45,1.5,.3],L);m.b([3,-6.4,2.15],[.45,1.5,.3],L)});m.b([0,8.1,-.2],[3.8,.8,.9],B);
  for(let i=0;i<14;i++){const a=i*2.4+.4,r=9.4+(i*5%4)*.6;rock(m,i%4?B:L,[r*C(a),r*S(a)*.95,-.6+(i%3)*.8],i%4?.5+(i%3)*.22:.42,i)}straps(m,B,B)}];
const pack=(k,m=new Mesh)=>{SHAPE[k](m);return m};
const on=(k,m,z=-5.6,s=.86,y=17.6)=>m.at({t:[0,y,z],r:[0,180,0],s:[s,s,s]},()=>pack(k,m));
// a plain player in plain clothes
function steve(m){const s=cloth('#b98a6a','#b98a6a'),h=cloth('#3a2617','#3a2617'),a=cloth('#2f8f94','#2f8f94'),p=cloth('#3b3f8f','#3b3f8f'),b=cloth('#55565c','#55565c');m.b([0,28,0],[8,8,8],s);m.b([0,30.4,-.15],[8.5,3.8,8.5],h);m.b([0,28,-3.3],[8.5,5,2],h);m.b([0,18,0],[8,12,4],a);m.sym(()=>{m.at({p:[6,22,0],r:[0,0,5]},()=>{m.b([6,21.4,0],[4,5.2,4],a);m.b([6,15.4,0],[4,6.8,4],s)});m.b([2,7,0],[3.98,10,4],p);m.b([2,1,.1],[4.05,2,4.2],b)});return m}
