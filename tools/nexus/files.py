"""The Nexus: words, recipes, block files and small pictures. usage: python tools/nexus/files.py (from the root of the repository)"""
import json,os,math
import numpy as np
from PIL import Image
R='nexus-mod/src/main/resources/'; A=R+'assets/starnexus/'; D=R+'data/starnexus/'
def out(p,o): os.makedirs(os.path.dirname(p),exist_ok=True); open(p,'w',encoding='utf-8',newline='\n').write(json.dumps(o,indent=1,ensure_ascii=False)+'\n')
L={}
def w(p,s):
    for l in s.strip().split('\n'): k,v=l.strip().split(' = ',1); L[p+k]=v.replace('\\n','\n')
w('','''itemGroup.starnexus = The Nexus
block.starnexus.controller = Nexus Controller
block.starnexus.tower = Nexus Tower
block.starnexus.dock = Nexus Dock
item.starnexus.scanner = Nexus Scanner''')
w('starnexus.','''name.0 = Nexus
name.1 = Nexus I
name.2 = Nexus II
name.3 = Nexus III
not_yours = This Nexus belongs to %s.
stands = This Nexus already stands at %s.
packed = %s kinds of things inside. Belongs to %s.
controller.tip = The desk of a Nexus. Place it, then hand in the parts for the tower.
room = %s blocks are in the way, the first is %s at %s. The tower needs up to %s blocks across and %s high, behind the controller.
room.high = There isn't enough height for the tower here.
full = Your Nexus is %s%% full.
no_room = There is no room for that.
pockets = Your inventory is full.
fill.how = Hold a bucket or a tank to take liquids out.
bound = It belongs to this Nexus now.
tool.none = Use it on your Nexus first.
tool.dock = Put a dock on any chest, tank or machine. It finds your Nexus by itself.
tool.scanner = Click two corners of a building, then sneak and click to save the scan.
dock.tip = Put it on any side of a chest, tank or machine. Your Nexus sees at once what it is.
dock.tip2 = Name it on an anvil to choose how it is called in the menu.
dock.none = You have no Nexus yet. Build one first.
dock.twice = %s has a dock already.
dock.made = %s is linked. %s
dock.is = %s: %s. Belongs to the Nexus of %s.
dock.gone = %s: nothing here holds things right now.
scanner.tip = Click two corners, then sneak and click to save the building.
scanner.tip.place = Click where the building should stand. Sneak and click to turn it.
link.gone = %s is no longer linked.
link.nexus = That is a Nexus already.
link.many = All %s links are in use.
link.world = That is in another dimension. Only Nexus III reaches that far.
link.far = Too far away. Nexus I reaches %s blocks.
link.empty = Nothing can be stored in that.
scan.level = Building begins with Nexus II.
scan.first = First corner set. Now click the opposite one.
scan.second = %s by %s by %s blocks. Sneak and click to save it.
scan.how = Click two corners of a building first.
scan.saved = %s saved, %s blocks.
scan.big = Too big. This Nexus scans up to %s blocks each way.
scan.many = There is room for 64 scans. Remove one first.
scan.far = Part of it is not loaded. Go closer.
scan.empty = There is nothing to build in there.
scan.turned = Turned to %s degrees
scan.begun = The builders start on %s.
scan.sites = Eight buildings are in work already.
scan.used = This one is being built right now.
scan.place = Hold the Scanner and click where %s should stand. Sneak and click to turn it.
order.power = The Nexus has no power.
order.off = The carriers are switched off in Master Control.
order.many = Too many orders at once. Wait for one to finish.
order.none = There is no recipe the Nexus can follow for %s.
order.hard = That takes too many steps. Order fewer at once.
order.missing = Not enough: %s %s is missing.
order.changed = Someone took %s just now. Try again.
order.done = %s %s made.
order.begun = %s %s is being made.
scouts.off = The scouts are switched off in Master Control.
scouts.unknown = Nobody knows what that is.
scouts.busy = All scouts are looking for something already.
scouts.found = A scout found: %s at %s, %s
scouts.found.beyond = A scout found: %s at %s, %s in %s
gate.built = The portal is open. Two scouts now map %s.
gate.here = The Nexus stands in that world already.
styled = The tower is being rebuilt. Nothing inside was touched.
grow.full = It can't grow any further at this tier.
grow.none = You carry nothing it grows from.
grow.grown = Room for %s pieces now.
grow.parts = Hand in all the parts first.
grow.broken = Some parts don't exist in this pack.
grow.up = %s is going up.
rules.owner = Only the owner can do that.
rules.offline = %s must be online to be added.''')
w('starnexus.gui.','''title.storage = %s
title.scouts = %s: Scouts
title.builder = %s: Builder
title.control = %s: Master Control
title.look = %s: Look
title.grow = %s: Grow
title.rules = %s: Rules
tab.storage = Storage and orders
tab.scouts = Scouts
tab.builder = Builder
tab.control = Master Control
tab.look = Look
tab.grow = Build and grow
tab.rules = Rules
first = Build the tower first. Hand in its parts on the Grow page.
later = This begins with Nexus II.
no_power = No power
sum = %s links, %s kinds
search = Search...
sort = How it is sorted
sort.0 = Count
sort.1 = Name
sort.2 = Mod
stored = %s stored
make_it = Not in store. Click to order it
take = Take %s
make = Make
order = Order
order.tip = Makes it from what is in the Nexus. Shift: put it in your inventory too.
uses = Uses
lacks = Lacks
norecipe = No recipe for this
bucket = Click it with a bucket
keep = Keep
keep.tip = Always keep: makes more whenever there are fewer than this
limit = At most
limit.tip = No more than: farms and pipes stop bringing it once there are this many
none = -
choose = Click something to see it, take it or order more. Click with an item in hand to store it.
pieces = %s of %s
kinds = %s kinds
power = Power
power.tip = %s of %s FE. It uses %s FE each tick.
space.tip = %s of %s pieces. Gear: %s of %s. Liquids: %s of %s buckets.
jobs = %s in work
last = Last order
done = done
here = Nexus
map.none = Waiting for the first scout
buildings = Places
buildings.tip = Villages, temples and every other building
biomes = Biomes
biomes.tip = Any kind of land, also caves like the Deep Dark
find = Search...
send = Send scout
scout = Scout %s
searching = searching
mapping = mapping
athome = at home
mapped = %s%% mapped
blocks = %s blocks away
nothing = Nothing found
zoom_in = Zoom +
zoom_out = Zoom -
center = Center
mark = Mark on map
mark.tip = Puts the place in your chat. Click it to add it to JourneyMap
map.tip = Drag the map to move it. Scroll to zoom.
world.0 = Here
world.1 = the Nether
world.2 = the End
world.tip = Shows this world. Searches go there too
gate.tip = Needs a small portal on a corner of the Nexus
gate.0 = Nether Portal
gate.1 = End Portal
gate.what = For scouts only. Brings two more.
gate.build = Build it
gate.build.tip = Takes the parts from your pockets and the Nexus
here.nether = Portal
here.end = Dragon
map.tip2 = Things that players built far away are not shown.
dims = %s x %s x %s, %s blocks
of = needs %s, has %s
more = and %s more kinds
percent = %s%% done
taking = Taking it down
blocked = %s in the way
needs = Needs %s
place.how = Press Place, then click where it should stand.
go = Go on
pause = Pause
place = Place
place.tip = Puts this building on your Scanner
finish = Leave it
finish.tip = Stops here. What stands stays.
down = Take down
down.tip = Takes back every block the builders placed. Chests and machines stay.
drop.tip = Remove this scan
scanner = Scanner
scanner.tip = Gives you a Scanner for this Nexus
scan.how = Take a Scanner, click two corners of a building, then sneak and click to save it.
in_work = Being built
crew.0 = Carriers
crew.1 = Scouts
crew.2 = Builders
from2 = From Nexus II on
off = Off
on = On
ready = Ready
count = %s of %s out
home = Home
home.tip = Calls them home. Buildings are paused.
linked = Docks: %s of %s
farm = Farm
store = Storage
farm.tip = Farm: what is in it is brought into the Nexus. Click to change.
store.tip = Storage: things stay there, and the Nexus uses them. Click to change.
gone.tip = There is no storage there any more
far.tip = Not loaded right now
unlink = Let go of it, and get the dock back
supply = Supply
supply.tip = Supply: a machine that carriers keep filled. Click to change.
supply.set = Set up
supply.set.tip = Choose what this machine gets
supply.close = Back
supply.what = Carriers always keep this much in it.
supply.stopped = Waiting: no power, or the carriers are switched off
supply.have = %s in it
supply.out = None left in the Nexus
supply.only = Only this
supply.all = Whole group
supply.all.tip = Whole group: gives it %s, whatever the Nexus has. Click to change.
supply.alone.tip = This belongs to no group
supply.none = It gets nothing yet. Press Add, then click what it should always have. Fuel counts too.
supply.usual = Fill in the usual
supply.usual.tip = What this machine normally needs. You can change it after.
supply.add = Add something
supply.add.tip = Click it in the storage, or in your inventory
supply.pick = Click what this machine should get
supply.back = Results: bring back
supply.leave = Results: leave
supply.back.tip = What the machine has made is brought into the Nexus
supply.leave.tip = What the machine has made stays in it
group.raw_materials = All raw ores
group.ores = All ore blocks
group.ingots = All ingots
group.dusts = All dusts
group.gems = All gems
group.nuggets = All nuggets
group.logs = All logs
group.planks = All planks
group.crops = All crops
group.seeds = All seeds
group.foods = All foods
group.cobblestones = All cobblestone
group.sands = All sand
links.none = Nothing is linked. Take a Nexus Dock and put it on a storage.
care = Server care
server = Server
busy = busy, %s ms
smooth = smooth, %s ms
builders = Builders
waiting = waiting
full_speed = full speed
care.text = If it gets busy, scouts and builders wait. Orders do not.
link = Get docks
link.tip = Gives you Nexus Docks. Put one on any chest, tank or machine
dock.has = %s slots
dock.far = not loaded
dock.lost = nothing there
dock.more = %s to %s, scroll
dock.gets = Gets %s things
all_home = All home
drones = Drones
tower = Tower
hull = Hull: %s
hull.0 = Shuttle
hull.1 = Dart
hull.2 = Saucer
hull.3 = Rotor
body = Body
trim = Trim
lights = Lights
trail = Trail
trail.0 = None
trail.1 = Sparks
trail.2 = Stars
name = Name
noname = No name
paint_all = Paint all like this
paint_all.tip = Gives carriers, scouts and builders the same look
same = Same room inside in every style
style.0 = Original
style.1 = Space Station
style.2 = Airport
style.3 = Monolith
restyle = Change style
restyle.tip = Rebuilds the tower. Nothing inside is touched.
build = Parts for %s
topmost = This is the highest tier.
hand_in = Hand in parts
hand_in.tip = Takes the parts from your inventory and from the Nexus
raise = Raise the tower
room = Room for %s of %s pieces
feed = Feed it
food = %s: room for %s more
feed_all = Feed
feed.tip = Takes everything it grows from out of your inventory
grown = It has grown as far as this tier goes.
grow.text = Shift-click parts to hand them in. The tower stands behind the controller.
old = Your packed Nexus:
bring_back = Bring back %s, %s kinds inside
gear = Worn gear that farms bring
gear.0 = Keep
gear.1 = Turn away
gear.2 = Destroy
gear.tip.0 = Damaged and enchanted gear has room of its own
gear.tip.1 = Farms and pipes can't bring damaged or enchanted gear
gear.tip.2 = Damaged and enchanted gear from farms and pipes is destroyed for good
extra = When there is more than your limit
extra.0 = Farm waits
extra.1 = Destroy extra
extra.tip.0 = It stays in the farm
extra.tip.1 = What farms bring past your limit is destroyed for good
pipes = Pipes at the tower
pipes.0 = Only bring in
pipes.1 = In and out
pipes.tip.0 = Pipes can't take anything out
pipes.tip.1 = Pipes from anyone can take things out
who = %s and these players may open it
nobody = Nobody else
player = Player name
allow = Allow
allow.tip = The player must be online''')
P=['white','orange','yellow','lime','green','cyan','sky blue','blue','purple','magenta','pink','red','brown','black','gray','silver']
for i,n in enumerate(P): L[f'starnexus.gui.paint.{i}']=n.capitalize()
for i,n in enumerate(['Amber','Cyan','Violet','Lime','Red','White','Pink','Gold']): L[f'starnexus.gui.light.{i}']=n
G=[('start','Your Nexus','controller',['starnexus:controller'],[
 'A *Nexus* is one tower that all your storages are linked to. It holds billions of pieces, makes what you order at once, and sends out drones.\n\nPlace the controller. The tower goes up *behind* it, so leave room there.',
 'Hand in the parts on the *Grow* page, then raise the tower. It needs power. Without power everything stays safe and you can still take things by hand, but orders, farms and drones stop.',
 'Feed it to make more room: Nexus I takes *Pressteel Plates* and *Pressure Circuits*, Nexus II *Duskium* and *Star Cores*, Nexus III *singularities*.',
 'If the controller is broken, nothing is lost. It keeps everything, and the tower comes back where you place it. Lost the controller? Place a new one and press *Bring back*.']),
 ('store','Storing and ordering','dock',['starnexus:dock'],[
 'Put a *Nexus Dock* on any side of a chest, a drum, a silo or a machine. It finds your Nexus and sees by itself what it sits on. Take it off to let go. As *Storage* things stay there and the Nexus uses them. As *Farm* they are brought into the Nexus.',
 '*Supply* is for machines, such as a furnace or the Star Orrery. Those are on Supply as soon as they have a dock; for others click the button on the *Master Control* page. Press *Set up* and add what it should always have, and how many.\n\nWith *Whole group* one line gives it every raw ore you own. Fuel and Stardust are added the same way. What it makes is brought back.',
 'Click something to take it or to order more. What is missing is made too, step by step. From *Nexus II* on it also follows machine recipes, if it holds at least one of that machine.',
 '*Keep* makes more whenever there are too few. *At most* stops farms from bringing too much.\n\nShuttle Docks and pipes can end at any part of the tower. So can a Storage Bus from Applied Energistics 2.']),
 ('drones','Scouts and builders','scanner',[],[
 'From *Nexus II* on, scouts draw a map around you. They read the land without loading it. Pick a building or a biome on the list and send one to find the nearest. Under the map you can build two small portals onto the corners of the tower. Only scouts fit through, and they map the *Nether* and the *End* for you.',
 'Take a *Scanner*, click two corners of a building, then sneak and click to save it. Press *Place* and click where it should stand.\n\nThe builders use blocks from the Nexus and order what is missing. They never build over anything.',
 'Hulls, paints, lights, trails and names are on the *Look* page, and four styles for the tower. Looks change nothing else.'])]
L['starnexus.guide.book']='The Nexus'; L['starnexus.guide.tab.0']='The Nexus'; ch=[]
for k,n,ic,bl,pg in G:
    L['starnexus.guide.'+k]=n; q=[]
    for i,t in enumerate(pg): L[f'starnexus.guide.{k}.{i+1}']=t; q.append({'text':f'starnexus.guide.{k}.{i+1}'})
    ch.append({'id':'starnexus:'+k,'name':'starnexus.guide.'+k,'tab':0,'icon':'starnexus:'+ic,'blocks':bl,'pages':q,'make':['starnexus:'+ic]})
out(A+'guide.json',{'name':'starnexus.guide.book','icon':'starnexus:controller','tabs':[{'name':'starnexus.guide.tab.0','icon':'starnexus:controller'}],'chapters':ch}); out(A+'lang/en_us.json',L)
# ---- blocks
S='starhold:block/'
def cube(a,b,t,top=None,**k): return dict({'from':a,'to':b,'faces':{f:{'texture':('#'+(top or t)) if f in('up','down') else '#'+t} for f in('north','south','east','west','up','down')}},**k)
scr=cube([2,16,7.5],[14,26,8.5],'dark'); scr['rotation']={'origin':[8,16,8],'axis':'x','angle':22.5}; scr['faces']['north']={'texture':'#screen','uv':[0,0,16,16]}
out(A+'models/block/controller.json',{'parent':'block/block','render_type':'cutout','textures':{'particle':S+'rigsteel_drum_side','side':S+'rigsteel_drum_side','plate':S+'silo_rigd','trim':S+'silo_rig','top':S+'silo_orange','light':'starnexus:block/amber','dark':S+'line_rod','screen':S+'silo_screen'},'elements':[cube([1,0,1],[15,2,15],'plate'),cube([2,2,2],[14,13,14],'side','plate'),cube([1.5,2,1.5],[3,13,3],'trim'),cube([13,2,1.5],[14.5,13,3],'trim'),cube([4.5,5,1.8],[11.5,6,2.2],'light',shade=False),cube([4.5,8,1.8],[11.5,9,2.2],'light',shade=False),cube([0,13,0],[16,16,16],'top'),scr],
 'display':{'gui':{'rotation':[30,225,0],'translation':[0,-2,0],'scale':[.52,.52,.52]},'ground':{'translation':[0,3,0],'scale':[.25,.25,.25]},'fixed':{'scale':[.5,.5,.5]},'thirdperson_righthand':{'rotation':[75,45,0],'translation':[0,2.5,0],'scale':[.375,.375,.375]},'firstperson_righthand':{'rotation':[0,45,0],'scale':[.4,.4,.4]}}})
out(A+'blockstates/controller.json',{'variants':{f'facing={f}':dict({'model':'starnexus:block/controller'},**({'y':y} if y else {})) for f,y in(('north',0),('east',90),('south',180),('west',270))}})
out(A+'models/block/tower.json',{'parent':'block/block','textures':{'particle':S+'nightsteel_drum_side'},'elements':[]}); out(A+'blockstates/tower.json',{'variants':{'':{'model':'starnexus:block/tower'}}}); out(A+'models/item/controller.json',{'parent':'starnexus:block/controller'})
for i in('scanner',): out(A+f'models/item/{i}.json',{'parent':'item/handheld' if i=='scanner' else 'item/generated','textures':{'layer0':'starnexus:item/'+i}})
out(R+'data/minecraft/tags/block/mineable/pickaxe.json',{'values':['starnexus:controller','starnexus:dock']}); out(R+'data/c/tags/block/relocation_not_supported.json',{'values':['starnexus:controller','starnexus:tower','starnexus:dock']})
for t in('wither_immune','dragon_immune'): out(R+f'data/minecraft/tags/block/{t}.json',{'values':['starnexus:controller','starnexus:tower']})
def shaped(n,pat,key,r,c=1): out(D+f'recipe/{n}.json',{'type':'minecraft:crafting_shaped','category':'misc','pattern':pat,'key':{k:{'item':v} for k,v in key.items()},'result':{'id':r,'count':c}})
shaped('controller',['GEG','CSC','PMP'],{'G':'ironstar:pressure_gauge','E':'minecraft:ender_eye','C':'ironstar:pressure_circuit','S':'starhold:silo_controller','P':'ironstar:pressteel_plate','M':'ironstar:machine_casing'},'starnexus:controller')
shaped('dock',['C','E','P'],{'C':'ironstar:pressure_circuit','P':'ironstar:pressteel_plate','E':'minecraft:ender_pearl'},'starnexus:dock',4); shaped('scanner',['GC','PP'],{'G':'minecraft:spyglass','C':'ironstar:pressure_circuit','P':'ironstar:pressteel_plate'},'starnexus:scanner')
# the dock, lying on the block below it
for m,lamp in enumerate(['black','amber','cyan','violet']):
    ring=[cube([5,2,5],[11,3,6],'trim'),cube([5,2,10],[11,3,11],'trim'),cube([5,2,6],[6,3,10],'trim'),cube([10,2,6],[11,3,10],'trim')]
    out(A+f'models/block/dock_{m}.json',{'parent':'block/block','textures':{'particle':S+'silo_rig','plate':S+'silo_rigd','side':S+'silo_rig','trim':S+'silo_orange','lamp':'starnexus:block/'+lamp},'elements':[cube([3,0,3],[13,1.2,13],'side','plate'),cube([4,1.2,4],[12,2,12],'plate'),*ring,cube([6,2,6],[10,2.6,10],'lamp',shade=False),cube([3,1.2,3],[4.5,3.2,4.5],'side'),cube([11.5,1.2,3],[13,3.2,4.5],'side'),cube([3,1.2,11.5],[4.5,3.2,13],'side'),cube([11.5,1.2,11.5],[13,3.2,13],'side')],'display':{'gui':{'rotation':[42,225,0],'translation':[0,4,0],'scale':[.95,.95,.95]},'ground':{'translation':[0,3,0],'scale':[.5,.5,.5]},'fixed':{'rotation':[-90,0,0],'translation':[0,0,-6],'scale':[1,1,1]},'thirdperson_righthand':{'rotation':[75,45,0],'translation':[0,3.5,2],'scale':[.45,.45,.45]},'firstperson_righthand':{'rotation':[0,45,0],'translation':[0,4,0],'scale':[.5,.5,.5]}}})
turn={'down':{},'up':{'x':180},'south':{'x':90},'north':{'x':90,'y':180},'east':{'x':90,'y':270},'west':{'x':90,'y':90}}
out(A+'blockstates/dock.json',{'variants':{f'facing={f},mode={m}':dict({'model':f'starnexus:block/dock_{m}'},**t) for f,t in turn.items() for m in range(4)}}); out(A+'models/item/dock.json',{'parent':'starnexus:block/dock_1'})
out(D+'loot_table/blocks/dock.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'starnexus:dock'}]}]})
# ---- pictures
def pic(p,rows,pal):
    a=np.zeros((16,16,4),'u1')
    for y,r in enumerate(rows):
        for x,c in enumerate(r):
            if c!='.': a[y,x]=(*pal[c],255)
    os.makedirs(os.path.dirname(p),exist_ok=True); Image.fromarray(a).save(p)
pal={'k':(24,28,34),'d':(52,62,72),'s':(98,114,127),'l':(150,166,178),'o':(226,122,34),'O':(255,176,72),'c':(60,170,220),'C':(150,232,255),'w':(240,250,255),'g':(124,224,138)}
pic(A+'textures/item/scanner.png',['................','.kkkkkkkkkkk....','.kooooooooook...','.kokkkkkkkkok...','.kokcCcccCkokk..','.kokccgccckoOk..','.kokcgggcckoOk..','.kokccgcCckokk..','.kokkkkkkkkok...','.kolsllslldok...','.kkkkssskkkk....','.....kssk.......','.....kldk.......','.....kldk.......','.....kldk.......','......kk........'],pal)
y,x=np.mgrid[0:64,0:64]; r=np.hypot(x-31.5,y-31.5)/31.5; v=np.clip(1-r,0,1)**2.2
def fx(n,v): v=(np.clip(v,0,1)*255).astype('u1'); os.makedirs(A+'textures/fx',exist_ok=True); Image.fromarray(np.dstack([v,v,v,np.full_like(v,255)])).save(A+f'textures/fx/{n}.png')
fx('glow',v); dx,dy=abs(x-31.5)/31.5,abs(y-31.5)/31.5; fx('star',np.clip(.06/(dx+.02)*(1-dy)**3*(1-dx)**6+.06/(dy+.02)*(1-dx)**3*(1-dy)**6,0,1.2)+v*.25)
print(len(L),'words')
