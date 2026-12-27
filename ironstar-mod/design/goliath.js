// The Goliath Suit: a spacecraft to wear. Smooth hull with rounded edges, a glass faceplate with stars in it, light strips and rocket nozzles; its mesh kit, pixels and exporter are borrowed from ../../armory-mod/design (served as /lib/).
// Units: Minecraft pixels, feet y=0, front +z. The wearer's right is -x.
// Six looks, one for each tier: white like a space suit first, and darker with every tier until it is a piece of the night itself.
const suit=(glow,hull,mid,dark,glass='#0a1226')=>{const o=glow==RAIN,f=o?'glass':'hull',W=[o?'#ffffff':glow,o?'#ffffff':glow,'metal','plain',{tw:9,te:1}];return{o,glow:o?'#c9b8ff':glow,gc:o?RAIN:hex(glow),rim:[.5,.5,.8],
 h:pm(hull,glow,f,'plain',{tw:-.1}),hs:pm(hull,glow,f,'strip',{tw:-.1}),hl:pm(hull,glow,f,'line',{tw:-.1}),m:pm(mid,glow,'hull','plain',{tw:-.1}),ms:pm(mid,glow,'hull','strip',{tw:-.1}),ml:pm(mid,glow,'hull','line',{tw:-.1}),d:pm(dark,glow,'hull','plain',{tw:-.1}),dl:pm(dark,glow,'hull','line',{tw:-.1}),dv:pm(dark,glow,'hull','vent',{tw:-.1}),
 v:pm(glass,glow,'glass','plain',{tw:-.1}),g:pm('#ffffff','#ffffff','metal','gem'),w:pm(...W),z:pm('#fff6d8','#fff6d8','metal','plain',{tw:9,te:1}),u:pm('#0b0d16','#000000','cloth','plain',{tw:-.1}),j:pm('#5b6072',glow,'hull','plain',{tw:-.1}),b:pm('#a4a9ba',glow,'hull','plain',{tw:-.1})}};
TH.goliath=suit('#ffa23e','#e3e6ee','#a9aebd','#30364a');
TH.goliath_ember=suit('#ffc63a','#c4624a','#7c3330','#2c1519','#2a0a08');
TH.goliath_dive=suit('#4fe0ff','#b9d6e6','#5d8fae','#143048');
TH.goliath_belt=suit('#ff9a4a','#9d8fc4','#5a4a86','#241a42');
TH.goliath_fault=suit('#6effa8','#4f7f78','#28524e','#0e2428');
TH.goliath_omni=suit(RAIN,'#0d0c1c','#1b1932','#0a0914','#05040c');
const TIER=n=>({goliath:0,goliath_ember:1,goliath_dive:2,goliath_belt:3,goliath_fault:4,goliath_omni:5})[n];
// a box with its edges taken off: three boxes through each other
const rb=(m,c,s,mt,q=.7,r,p)=>{const f=()=>{const[w,h,d]=s,k=2*q;m.b(c,[w,h-k,d-k],mt);m.b(c,[w-k,h,d-k],mt);m.b(c,[w-k,h-k,d],mt)};r?m.at({p:p||c,r},f):f()};
// a ring standing up, facing front; and one lying down
const ringF=(m,c,r,n,s,f)=>{for(let i=0;i<n;i++){const a=(i+.5)*2*PI/n;m.b([c[0]+r*C(a),c[1]+r*S(a),c[2]],s,f(i),[0,0,(i+.5)*360/n])}};
const ringY=(m,c,r,n,s,f)=>{for(let i=0;i<n;i++)m.at({t:c,r:[0,(i+.5)*360/n,0]},()=>m.b([0,0,r],s,f(i)))};
// a rocket nozzle hanging down from c
const nozzle=(m,t,c,w)=>{m.b([c[0],c[1]-.5,c[2]],[w*.7,1,w*.7],t.j);rb(m,[c[0],c[1]-1.6,c[2]],[w,1.5,w],t.d,.35);rb(m,[c[0],c[1]-2.6,c[2]],[w*1.2,.9,w*1.2],t.b,.3);m.b([c[0],c[1]-3,c[2]],[w*.8,.3,w*.8],t.w)};
function gTorso(m,t){m.b([0,18,0],[8,12,4],t.u);
 rb(m,[0,20.6,.2],[11.2,7.6,8.4],t.h,1.1);m.b([0,24.2,.2],[7.6,.9,6.6],t.d);
 // the star it runs on
 rb(m,[0,20.4,4.1],[6.6,6.6,1.5],t.d,1);ringF(m,[0,20.4,5],2.75,12,[.7,1.5,.7],i=>i%3?t.b:t.w);if(t.o)hole(m,[0,20.4,5.35],1,{pet:1,px:48,core:0});else{m.b([0,20.4,4.95],[2.9,2.9,.5],t.g,[0,0,45]);m.b([0,20.4,5.15],[1.7,1.7,.6],t.z)}
 m.sym(()=>{m.b([4.35,22.7,4.45],[1.9,.6,.5],t.w,[0,0,-14]);m.b([4.5,18.2,4.3],[1.5,1.6,.5],t.dv);m.b([5.7,20.4,.4],[.5,4.6,4],t.ms);
  // air hoses from the pack to the chest
  m.chain([3.9,24.4,-3.4],[58,0,0],7,[1.25,1.5,1.25],[t.j,t.b],{bx:14,end:0})});
 rb(m,[0,15.4,.1],[8.7,2.6,6],t.d,.5);rb(m,[0,13.6,.1],[9,1.4,6.2],t.j,.4);m.b([0,15.4,3.2],[4.4,.5,.4],t.w);
 rb(m,[0,11.9,.1],[10,2.4,7],t.h,.6);m.b([0,11.9,3.75],[2.6,1.5,.5],t.d);m.b([0,11.9,4.05],[1.5,.6,.3],t.w);m.sym(()=>{rb(m,[4.1,11.8,3.3],[1.9,1.9,1.2],t.m,.3);rb(m,[5.6,10.6,0],[1.2,3.4,4],t.m,.4)});
 // the pack: air, power and two rockets
 rb(m,[0,20.4,-6],[10.4,9.2,4.6],t.h,1);rb(m,[0,21.6,-8.4],[5.6,5,1],t.d,.4);m.b([0,21.6,-9],[3.6,.7,.4],t.w);m.b([0,20.2,-9],[3.6,.7,.4],t.w);m.b([0,22.9,-9],[1.2,.6,.4],t.w);m.b([0,17.4,-8.2],[7,.8,.6],t.ml);
 m.sym(()=>{m.b([5.25,20.4,-6],[.5,5.4,2.4],t.ms);nozzle(m,t,[2.9,16,-6.2],3.1)});m.b([3.2,26.6,-6.6],[.4,3.6,.4],t.b);m.b([3.2,28.6,-6.6],[.8,.8,.8],t.g);
 // the seal the helmet turns in
 ringY(m,[0,24.8,0],4.9,12,[2.7,1,1],i=>i%3==1?t.w:t.b)}
function gHead(m,t){m.b([0,28,0],[8,8,8],HEADK);
 rb(m,[0,29,-.3],[10.6,8.8,10.6],t.h,1.5);rb(m,[0,33.6,-.7],[7.4,.9,7.4],t.m,.4);
 // the glass, in three panes, and its lit rim
 rb(m,[0,29.2,4.7],[8.8,5.8,1.7],t.v,.6);m.sym(()=>{m.b([4.95,29.2,3],[1,4.6,3.3],t.v,[0,-14,0]);m.b([2.2,29.4,5.6],[2.3,.55,.25],t.w,[0,0,7])});
 m.b([0,25.8,5.1],[7.4,.55,1.2],t.w);m.b([0,32.6,4.5],[7.2,.7,1.4],t.m);m.b([0,25,4.6],[4.6,1,1.7],t.d);m.sym(()=>m.b([1.5,24.9,5.5],[1,.5,.3],t.w));
 m.sym(()=>{rb(m,[5.6,28.6,-1.8],[1.4,4.4,4.4],t.m,.7);m.b([6.35,28.6,-1.8],[.4,2.2,2.2],t.g,[45,0,0])});
 m.b([0,34.3,-.7],[1.1,.8,6],t.hs);m.b([5.9,32.3,-3],[.4,4,.4],t.b,[-12,0,0]);m.b([5.9,34.6,-3.5],[.9,.9,.9],t.g)}
function gArm(m,t){m.b([6,18,0],[4,12,4],t.u);
 rb(m,[8.9,24.1,0],[8,7.4,9.2],t.h,1.7);rb(m,[9.2,27.9,0],[4.6,.8,5.6],t.m,.3);m.b([12.95,24.3,0],[.4,1,5.4],t.w);m.b([12.95,22.6,0],[.4,.5,3.4],t.w);rb(m,[9,24.1,4.6],[4.4,3.2,.7],t.d,.3);m.b([9,24.1,5],[3,.7,.25],t.w);rb(m,[9,24.1,-4.6],[4.4,3.2,.7],t.d,.3);m.b([9,24.1,-5],[3,.7,.25],t.w);
 rb(m,[6.5,19.2,0],[4.9,2.4,5],t.j,.5);rb(m,[6.6,17.7,0],[5.4,1.6,5.6],t.d,.5);
 rb(m,[7.2,14.6,0],[6.8,5.4,7.4],t.h,1.1);m.b([10.7,14.6,0],[.4,3.8,1.1],t.w);m.b([7.2,15.1,3.8],[3.6,2.4,.4],t.v);m.b([7.2,13.2,3.85],[2.8,.45,.3],t.w);rb(m,[6.8,11.8,0],[5.4,.9,5.8],t.w,.3);
 rb(m,[6.4,10.9,0],[4.7,2,5],t.d,.5);m.b([8.5,10.8,.2],[.7,1.3,3],t.m)}
function gLeg(m,t){m.b([2,6,0],[4,12,4],t.u);
 rb(m,[2.7,9.3,0],[5,4.2,5.6],t.h,.8);m.b([5.25,9.4,0],[.35,2.4,.9],t.w);
 rb(m,[2.7,6.7,.2],[5.2,2.2,5.6],t.d,.6);rb(m,[2.7,6.8,3],[3.4,2.4,1.5],t.m,.5);m.b([2.7,6.8,3.85],[1.8,.5,.3],t.w);
 rb(m,[2.8,4,-.1],[5.5,3.6,6.2],t.h,.8);m.b([2.8,4.1,3.05],[.8,2.4,.4],t.w);m.b([5.6,4.1,-.1],[.35,2,2.6],t.dv);rb(m,[2.8,4.1,-3.2],[3,2.6,1.2],t.m,.4);
 rb(m,[2.8,1.6,.6],[6,2.6,8.8],t.m,.7);rb(m,[2.8,1.9,4],[4.6,1.8,2.4],t.h,.5);m.b([2.8,.55,.6],[5.9,.45,8.9],t.w);m.b([2.8,.2,.6],[5.4,.4,8.4],t.d)}
// ---- parts of their own, which the game shows and moves by itself
const rock=(m,mt,c,s,k)=>m.b(c,[s,s*(.65+.12*(k%4)),s*(.8+.1*(k%3))],mt,[k*47,k*71,k*29]);
const MOD={
 // what circles round each tier, lying flat round (0, 0): embers with their sparks, moons, an asteroid belt with a planet's ring in it, crystals, the disk of the black hole
 ring(m,t,k){if(k==1)for(let i=0;i<8;i++){m.at({r:[0,i*45,0]},()=>{const s=i%2?1.1:1.9;rock(m,t.d,[0,0,13.4],s,i);m.b([0,.1,13.5],[s*.75,s*.5,s*.95],t.w,[i*31,i*53,0]);m.b([0,.1,13.4],[s*.4,s*1.1,s*.4],t.z,[0,45,i*17]);for(let j=1;j<5;j++)m.at({r:[0,-j*6.5,0]},()=>m.b([0,.12*S(i+j*2),13.4],[1.1-.2*j,.5-.08*j,.5-.08*j],j<3?t.w:t.g))})}
  if(k==2)for(let i=0;i<7;i++){const a=i*2*PI/7,s=i%3?1.1:2;m.at({t:[13.4*C(a),.5*S(i*2.1),13.4*S(a)]},()=>{rb(m,[0,0,0],[s,s,s],i%3?t.g:t.h,s*.2);if(i%3==0)m.at({r:[18,0,14]},()=>ringY(m,[0,0,0],1.9,8,[1.5,.2,.4],()=>t.w))})}
  if(k==3){for(let i=0;i<46;i++){const a=i*2*PI/46+(i*37%10)*.012,r=12.6+(i*53%17)*.17;rock(m,i%9==4?t.g:[t.b,t.m,t.j][i%3],[r*C(a),((i*29%11)-5)*.12,r*S(a)],.55+(i*31%7)*.16,i)}ringY(m,[0,0,0],14.6,30,[2.6,.12,.5],i=>i%5?t.m:t.w)}
  if(k==4)for(let i=0;i<9;i++){const a=i*2*PI/9;m.at({t:[13.4*C(a),.7*S(i*1.7),13.4*S(a)],r:[i%2?12:-14,i*40,i%3*9]},()=>{const L=i%2?2.4:3.6,w=i%2?.8:1.15;m.b([0,0,0],[w,L,w],t.g,[0,45,0]);m.b([0,0,0],[w*.55,L*1.5,w*.55],t.w,[0,45,0])})}
  if(k==5){for(const[r,n,w,h]of[[12.2,28,2.8,.16],[13.3,30,2.9,.12],[14.6,32,3,.16],[16,34,3.05,.1]])ringY(m,[0,0,0],r,n,[w,h,r<14?.8:.5],i=>(i*7+Math.round(r))%5?t.w:t.v);for(let i=0;i<14;i++){const a=i*2.4;rock(m,t.w,[(11.4+i%5)*C(a),.5*S(i),(11.4+i%5)*S(a)],.45,i)}}},
 // rockets on booms, with solar panels
 jets(m,t){ph('torso',()=>m.sym(()=>{m.b([6.8,23,-6.8],[4.4,1.2,1.4],t.j);rb(m,[9.6,21.4,-7.4],[3.9,8.6,4.4],t.h,1);rb(m,[9.6,26.2,-7.4],[2.6,1.6,3],t.m,.6);m.b([9.6,27.2,-7.4],[1,.8,1],t.g);m.b([11.65,21.6,-7.4],[.35,5,.9],t.w);m.b([9.6,21.6,-9.7],[.9,5,.35],t.w);nozzle(m,t,[9.6,17.4,-7.4],3.3);
   m.at({t:[11.5,23.6,-8],r:[0,24,14]},()=>{m.b([1,0,0],[2,.6,.6],t.j);for(let i=0;i<3;i++){m.b([3.6+i*3.1,0,0],[2.8,4.2,.35],t.v);m.b([3.6+i*3.1,2.2,0],[2.9,.35,.5],t.b);m.b([3.6+i*3.1,-2.2,0],[2.9,.35,.5],t.b)}m.b([11.7,0,0],[.4,4.6,.5],t.w)})}))},
 flame(m,t){ph('torso',()=>m.sym(()=>{for(const[x,y,z,w]of[[9.6,14.2,-7.4,2.4],[2.9,12.8,-6.2,2.2]]){m.b([x,y-.8,z],[w,1.8,w],t.z);m.b([x,y-2.4,z],[w*.74,2.2,w*.74],t.w);m.b([x,y-4.2,z],[w*.45,2.4,w*.45],t.g);m.b([x,y-5.8,z],[w*.22,1.8,w*.22],t.w)}}))},
 drill(m,t){ph('arm',()=>{const x=-6.6;rb(m,[x,11.6,0],[6.6,2.8,7],t.h,.8);rb(m,[x,10,0],[5.2,.8,5.6],t.w,.3)})},
 bit(m,t){ph('arm',()=>{const x=-6.6;for(let i=0;i<8;i++){const w=4.6-i*.52;m.b([x,9-i*1.25,0],[w,1.35,w],i%2?t.b:t.j,[0,i*21,0]);if(i<7)m.b([x,9-i*1.25,0],[w+.9,.4,.8],t.w,[0,i*21+20,0])}m.b([x,-1.2,0],[.7,1.8,.7],t.g,[0,45,0])})},
 lamp(m,t){ph('head',()=>m.sym(()=>{rb(m,[5.9,31.9,1.4],[1.7,2,3.2],t.d,.4);m.b([5.9,31.9,3.1],[1.3,1.5,.4],t.z)}))}};
function goliath(n){const m=new Mesh,t=TH[n];ph('torso',()=>gTorso(m,t));m.sym(()=>{m.at({p:[2,12,0],r:REST?[0,0,0]:[0,0,3]},()=>ph('leg',()=>gLeg(m,t)));m.at({p:[6,22,0],r:REST?[0,0,0]:[-6,0,9]},()=>ph('arm',()=>gArm(m,t)))});ph('head',()=>gHead(m,t));if(t.o)ph('halo',()=>hole(m,[0,29,-12.5],7,{pet:1,px:72,core:0}));return m}
const mod=(k,n,m=new Mesh)=>{MOD[k](m,TH[n],TIER(n));return m};
// how the ring hangs round the suit; SuitArt does the same
const worn=(k,n,m)=>k=='ring'?m.at({t:[0,19,-1],r:[14,0,-12]},()=>mod(k,n,m)):mod(k,n,m);
meshes=n=>{const M={};REST=1;M.armor=collect(n,()=>goliath(n));for(const k in MOD)M[k]=collect(n,()=>mod(k,n));REST=0;M.robe=[];return M};
const save=async()=>{const o=[];for(const n of['goliath','goliath_ember','goliath_dive','goliath_belt','goliath_fault','goliath_omni'])o.push(await exportSet(n));return o};
