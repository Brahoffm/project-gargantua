// The creatures of the Deep Fault. Same rules as belt_mobs.js, which has to be loaded first.
const EY=G('#ff8a3c'),EH=G('#ffd9a0'),FL=G('#68ec96'),FH=G('#d8ffe2'),STONE=ton('#3b474b','#333e42','#465357','#2b3539','#505e62');
Object.assign(MOBS,{
 delver:{say:['Delver','hostile','Digs toward noise. The louder your drill, the more of them come.','About 2 blocks tall'],mid:[0,14,3],span:68,yaws:[-.6,.75],pitch:.16,far:[30,0,0,90],ground:1,draw(m){
  const sk=ton('#a9a596','#9c9889','#b5b1a2','#8f8b7d'),dk=ton('#4a4540','#423d39','#544e48'),cl=ton('#d9cfae','#c9be9b','#e6ddc0');
  const back=(f,x,y,w,h,r)=>f=='u'||f=='s'?((f=='s'?y:x)%3==0&&Math.abs(x-(w-1)/2)<3?'#6b665b':dk(f,x,y,w,h,r)):f=='n'&&y>h-4&&x%2?'#807b6d':sk(f,x,y,w,h,r);
  const face=art(['dddddddddd','dssssssssd','deessssees','dehssssehs','ssssssssss','skkkkkkkks','swkwkwkwks','kkkkkkkkkk'],{d:'#4a4540',s:'#a9a596',e:EY,h:EH,k:'#1c1614',w:'#e6ddc0'});
  m.bone('body',{p:[0,9,-2]},()=>{m.at({p:[0,14,0],r:[34,0,0]},()=>{m.box([0,18,0],[12,13,8],back);for(const y of[14,18,22])m.box([0,y,-5],[2,2,2],cl)});m.box([0,9.5,-2],[9,4,7],sk);
   m.bone('head',{p:[0,22,6]},()=>{m.box([0,23,10.5],[10,8,8],(f,x,y,w,h,r)=>f=='n'?face(f,x,y):f=='u'?dk(f,x,y,w,h,r):side(f)&&y>4&&x<4?(y==6?'#e6ddc0':'#1c1614'):sk(f,x,y,w,h,r));
    m.bone('jaw',{p:[0,20,7]},()=>m.at({p:[0,20,8],r:[14,0,0]},()=>m.box([0,17.6,10.5],[9,2,8],(f,x,y,w,h,r)=>f=='u'&&(y==h-1&&x%2==0)?cl(f,x,y,w,h,r):dk(f,x,y,w,h,r))))});
   m.pair('arm',[8,24,5],[0,0,0],()=>m.at({p:[8,24,5],r:[-26,0,8]},()=>m.box([8.5,18,5],[4,13,4],sk)),s=>m.side(s,'fore',[9,13,10],[0,0,0],()=>m.at({p:[9,13,10],r:[-8,0,2]},()=>{m.box([9.6,9,10.5],[6,9,6],(f,x,y,w,h,r)=>y<3?dk(f,x,y,w,h,r):sk(f,x,y,w,h,r));
    for(const x of[7.6,9.8,12])m.box([x,2.6,12.5],[1.6,6,3],(f,X,y,w,h,r)=>y>h-3?'#f3ecd4':cl(f,X,y,w,h,r))})))});
  m.pair('leg',[3,9,-2],[0,0,0],()=>{m.at({p:[3,9,-2],r:[-22,0,0]},()=>m.box([3.4,6.4,-2],[4,6,4],sk));m.box([3.4,2,-.5],[4,4,4],sk);m.box([3.4,.7,1.6],[5,1.4,7],dk)})}},
 dripfang:{say:['Dripfang','hostile','Looks like dripstone until you walk under it. Point your lamp up.','About 2 and a half blocks long'],mid:[0,26,0],span:62,yaws:[-.55,.6],pitch:-.22,far:[30,0,0,80],draw(m){
  const st=(f,x,y,w,h,r)=>y%5==4&&f!='u'&&f!='d'?'#5d574d':ton('#8a8273','#7d7567','#968e7e','#6f685b')(f,x,y,w,h,r),fl=ton('#7a2f35','#8c3a3f','#66262c');
  m.bone('body',{p:[0,49,0]},()=>{m.box([0,46,0],[14,6,14],st);m.box([0,39,0],[12,8,12],st);for(const[x,z,h]of[[-8,3,9],[7,-6,12],[5,7.6,6],[-6,-7.5,7]])m.box([x,49-h/2,z],[3,h,3],st);
   m.bone('head',{p:[0,35,0]},()=>{m.box([0,31.5,0],[10,7,10],(f,x,y,w,h,r)=>f!='u'&&f!='d'&&(y==4)&&(x==1||x==2||x==7||x==8)?(x==2||x==7?EH:EY):f!='u'&&f!='d'&&y==3&&x!=0&&x!=9&&x!=4&&x!=5?'#2b1d18':st(f,x,y,w,h,r));
    m.box([0,25,0],[5,7,5],(f,x,y)=>y>4?G('#ff5a3c'):fl(f,x,y,5,7,rnd(x,y,3)));
    // four stone petals over a red throat
    [0,90,180,270].forEach((a,i)=>m.bone('ring'+i,{p:[0,28,0],r:[0,a,0]},()=>m.bone('petal'+i,{p:[0,28,4.5],r:[-30,0,0]},()=>{m.box([0,22,4.5],[8,12,2],(f,x,y,w,h,r)=>{const e=y>7?y-7:0;if(f=='n'||f=='s'){if(x<e||x>=w-e)return null;return f=='s'?fl(f,x,y,w,h,r):st(f,x,y,w,h,r)}return y>7?null:st(f,x,y,w,h,r)});
     for(const x of[-2.5,0,2.5])for(const y of[24,20.5])if(!(y<21&&x))m.box([x,y,3],[1,1.2,2],()=>'#efe6d2')})))})})}},
 brute:{say:['Rubble Brute','hostile','Rock armour turns your hits. Get behind it: its core is on its back.','About 3 and a half blocks tall'],mid:[0,24,0],span:100,yaws:[-.55,2.45],pitch:.14,far:[42,0,0,120],ground:1,draw(m){
  const cr=s=>(f,x,y,w,h,r)=>{const c=Math.floor((.5+.42*Math.sin(y*.7+s+f.charCodeAt(0)))*(w-1));if(x==c&&y>1&&y<h-1&&rnd(x>>1,y>>2,s)>.35)return FL;if(x==0||y==0)return'#5b6a6e';if(x==w-1||y==h-1)return'#242d30';return STONE(f,x,y,w,h,r)};
  const moss=(q)=>(f,x,y,w,h,r)=>f=='u'&&rnd(x>>1,y>>1,9)>.35||f!='u'&&f!='d'&&y<1+rnd(x>>1,2,8)*3?ton('#30705a','#286050','#3c8268')(f,x,y,w,h,r):q(f,x,y,w,h,r);
  m.bone('body',{p:[0,20,0]},()=>{m.at({p:[0,30,0],r:[10,0,0]},()=>{m.box([0,36,0],[26,16,15],moss(cr(1)));m.box([0,24.5,-.5],[16,9,11],cr(4));
    m.box([0,36,-9],[10,10,4],(f,x,y,w,h,r)=>f=='s'?(x>1&&x<8&&y>1&&y<8?(x>3&&x<6&&y>3&&y<6?FH:FL):'#242d30'):STONE(f,x,y,w,h,r))});
   m.bone('head',{p:[0,39,6]},()=>m.box([0,39,10.5],[9,8,8],(f,x,y,w,h,r)=>f=='n'?(y==3&&(x==1||x==2||x==6||x==7)?(x==2||x==6?EH:EY):y==2&&x!=4?'#1a2123':y>5&&x>0&&x<8?(x%2?'#1a2123':'#8d9a9c'):STONE(f,x,y,w,h,r)):STONE(f,x,y,w,h,r)));
   m.pair('arm',[17,41,0],[0,0,0],()=>{m.box([17,41,0],[11,12,13],moss(cr(7)));m.at({p:[18,36,0],r:[-14,0,5]},()=>m.box([18.5,29,0],[8,14,8],STONE))},s=>m.side(s,'fore',[18.5,25,2],[0,0,0],()=>m.at({p:[18,36,0],r:[-14,0,5]},()=>{m.box([18.5,15,0],[13,15,13],cr(11));for(const x of[14.5,18.5,22.5])m.box([x,8,4],[3,3,5],STONE)})))});
  m.pair('leg',[6.5,20,0],[0,0,0],()=>{m.box([6.5,14.5,0],[9,11,9],STONE);m.box([6.5,5,.5],[11,10,12],cr(15))})}},
 maw:{k:3,say:['The Undermaw','hostile','What the fracking woke. It lives in the light at the bottom.','About 12 blocks out of the lake'],mid:[0,88,10],span:262,yaws:[-.6,.55],pitch:.06,far:[70,0,0,230],draw(m){
  const pl=ton('#2f3a3e','#283235','#384549','#212a2d'),un=ton('#7e8f86','#728379','#8b9c93');
  const seg=n=>(f,x,y,w,h,r)=>{if(f=='n'&&x>2&&x<w-3)return y%3==2?'#55645c':un(f,x,y,w,h,r);if(y==h-1)return'#161c1e';if(y==0&&f!='u')return'#51626a';if(side(f)&&y==4&&x>2&&x<w-2)return x%3==0?FH:FL;if(f=='s'&&y>1&&y<h-1&&Math.abs(x-(w-1)/2)<1.6)return n%2?FL:pl(f,x,y,w,h,r);return pl(f,x,y,w,h,r)};
  const S=[[18,0],[18,-4],[17,-7],[17,-5],[16,2],[16,14],[15,28]];
  const go=(i,y,z)=>{if(i==S.length)return top(y+1,z+4);const[w,a]=S[i],t=a*Math.PI/180;m.bone('seg'+i,{p:[0,y-4,z]},()=>{m.box([0,y,z],[w,8,w-2],seg(i),[a,0,0]);m.sym(()=>{m.box([w/2+2.5,y+1,z],[6,2,3],(f,x)=>x>3?'#cfc5a6':'#3b474b',[a,0,-28])});m.box([0,y+1,z-w/2-.5],[2,5,4],(f,X,Y)=>Y<2?'#cfc5a6':'#51626a',[a-14,0,0]);go(i+1,y+7.3*Math.cos(t),z+7.3*Math.sin(t)+(i>3?1:0))})};
  // the head looks forward: rings of teeth round a throat full of light
  const top=(Y,Z)=>m.bone('head',{p:[0,Y,Z],r:[26,0,0]},()=>{const box=(c,...o)=>m.box([c[0],c[1]+Y,c[2]+Z],...o);
   box([0,0,-3],[18,17,10],(f,x,y,w,h,r)=>f=='n'?'#1a0f10':(side(f)&&(x==3||x==4)&&(y==4||y==5)||f=='u'&&y==7&&(x==3||x==14))?EY:f!='s'&&(x==0||y==0)?'#51626a':pl(f,x,y,w,h,r));
   box([0,0,2.2],[14,14,.6],(f,x,y,w,h)=>{const d=Math.max(Math.abs(x-6.5),Math.abs(y-6.5));return f!='n'?'#5a2428':d>6?'#7a2f35':d>5?((x+y)%2?'#efe6d2':'#5a2428'):d>4?'#8c3a3f':d>3?((x+y)%2?'#efe6d2':'#5a2428'):d>2?'#3c8a58':d>1?FL:FH});
   m.sym(()=>{for(const q of[-4,1])box([9.1,3,q-4],[.5,2,3],()=>EY)});
   [45,135,225,315].forEach((a,i)=>m.bone('ring'+i,{p:[0,Y,Z],r:[0,0,a]},()=>m.bone('jaw'+i,{p:[0,Y+11,Z+1],r:[24,0,0]},()=>{box([0,12,6],[7,3,12],(f,x,y,w,h,r)=>f=='d'?(y%3==1&&(x==1||x==5)?'#efe6d2':'#7a2f35'):side(f)&&y==1&&x>1&&x<10?FL:pl(f,x,y,w,h,r));m.at({p:[0,Y+12,Z+12],r:[38,0,0]},()=>box([0,12,15],[4,2.4,7],(f,x,y,w,h,r)=>f=='n'||(f=='u'||f=='d')&&y>4?'#f3ecd4':ton('#cfc5a6','#bfb594')(f,x,y,w,h,r)))})))});
  go(0,2,-4)}}});
