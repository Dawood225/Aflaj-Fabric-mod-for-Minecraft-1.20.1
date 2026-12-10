"""Generate the mod's multipart channels, hand-painted tiles and Survival data."""
from pathlib import Path
import json, random, math
from PIL import Image, ImageDraw
root = Path(__file__).resolve().parents[1]/'src/main/resources'
assets = root/'assets/aflaj'
data = root/'data/aflaj'

def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n')

def texture(name, palette, courses=False):
    rng=random.Random(name)
    im=Image.new('RGB',(16,16),palette[0]); d=ImageDraw.Draw(im)
    for _ in range(50):
        x,y=rng.randrange(16),rng.randrange(16)
        d.line((x,y,min(15,x+rng.choice([0,1,2])),y),fill=rng.choice(palette[:3]))
    if courses:
        for y in (0,8):
            d.line((0,y,15,y),fill=palette[3]);d.line((0,y+1,15,y+1),fill=palette[1])
            x=5 if y==0 else 12
            d.line((x,y,x,y+7),fill=palette[3])
    im.save(tex/(name+'.png'))

tex=assets/'textures/block';tex.mkdir(parents=True,exist_ok=True)
texture('limestone',['#ccaf81','#e3c89b','#c1a478','#a38961'],True)
texture('coping',['#e0cba1','#f1ddba','#cfb58a','#a58b62'])
texture('silt',['#907654','#a48b64','#816a4d','#65583e'])
texture('copper',['#568b80','#82ad97','#49786f','#39594f'])
texture('brass',['#c59050','#e8bd73','#bb8248','#865e36'])
texture('timber',['#825b3b','#a17650','#765237','#60412e'],True)
water=Image.new('RGB',(16,128))
for t in range(8):
    tile=Image.new('RGB',(16,16))
    for y in range(16):
        for x in range(16):
            phase=math.sin(2*math.pi*(x/16+y/8+t/8)+0.9*math.sin(y*math.pi/4))
            tile.putpixel((x,y),(88,178,168) if phase>.92 else (62,158,153) if phase>.55 else (47,145,146) if phase>-.8 else (42,136,140))
    water.paste(tile,(0,t*16))
water.save(tex/'water.png');write(tex/'water.png.mcmeta',{'animation':{'frametime':5,'interpolate':True}})

def box(a,b,side,top=None):
    x,y,z = a
    X,Y,Z = b
    # Tall posts use their own space in the texture atlas even above y=16.
    v = max(0,16-Y)
    faces = {}
    for face,uv in {
        'up':[x,z,X,Z], 'down':[x,16-Z,X,16-z],
        'north':[16-X,v,16-x,v+Y-y], 'south':[x,v,X,v+Y-y],
        'east':[16-Z,v,16-z,v+Y-y], 'west':[z,v,Z,v+Y-y],
    }.items():
        faces[face] = {'texture':'#'+(top if face=='up' and top else side),'uv':uv}
    for face,edge in [('north',z==0),('south',Z==16),('west',x==0),('east',X==16),('down',y==0)]:
        if edge and (face == 'down' or Y <= 16):
            faces[face]['cullface'] = face
    return {'from':a,'to':b,'faces':faces}

def water_tile(x,z,X,Z):
    # All pieces use the same world-aligned UVs, including corners and T junctions.
    return {'from':[x,11,z],'to':[X,11,Z],
            'faces':{'up':{'texture':'#water','uv':[x,z,X,Z]}}}

def model(name,parts,folder='block'):
    materials=sorted({face['texture'][1:] for cube in parts for face in cube['faces'].values()})
    write(assets/'models'/folder/(name+'.json'),{'parent':'minecraft:block/block','textures':{'particle':'aflaj:block/limestone',**{m:'aflaj:block/'+m for m in materials}},'elements':parts})

base=[box([0,0,0],[16,9,16],'limestone','silt')]
for x in (0,14):
    for z in (0,14):
        base.append(box([x,9,z],[x+2,16,z+2],'limestone','coping'))
rim=[box([2,9,0],[14,15,2],'limestone'),box([2,15,0],[14,16,2],'coping')]
surface=[water_tile(2,2,14,14)]
water_edges = {
    'north':water_tile(2,0,14,2), 'east':water_tile(14,2,16,14),
    'south':water_tile(2,14,14,16), 'west':water_tile(0,2,2,14),
}
# Leave a real opening around the plinth instead of drawing water through the stone.
spring_pool = [water_tile(2,2,14,4),water_tile(2,12,14,14),
               water_tile(2,4,4,12),water_tile(12,4,14,12)]
spring=[box([4,9,4],[12,11.5,12],'coping'),box([5,11.5,5],[11,18,11],'limestone'),
        box([4,18,4],[12,19,12],'copper'),box([4,19,4],[12,21,12],'coping'),
        box([6,13,3.5],[10,16,5],'copper'),box([6.5,13.2,3.3],[9.5,15.4,3.5],'silt')]
stream=[box([7,11,2.9],[9,15,3.3],'water')]
# Posts rise from the coping. No timber is embedded in the channel walls.
frame=[box([0,16,6],[2,20,10],'timber'),box([14,16,6],[16,20,10],'timber'),
       box([0,20,6],[16,21.5,10],'coping'),box([7,21.5,7.5],[9,22,8.5],'brass'),
       box([5,22,7],[11,23,9],'copper')]
def gate_panel(y):
    pieces = [box([2,y+1,7],[14,y+5.5,9],'timber'),box([2,y,6.8],[14,y+1,9.2],'copper')]
    for x in (3,12):
        pieces += [box([x,y+1,6.8],[x+1,y+5,7],'brass'),box([x,y+1,9],[x+1,y+5,9.2],'brass')]
    if y+5.5 < 20:
        pieces.append(box([7,y+5.5,7.5],[9,20,8.5],'brass'))
    return pieces

for key,parts in [('floor',base),('wall',rim),('water',surface),('spring_pool',spring_pool),
                  ('spring',spring),('spout',stream),('frame',frame),('closed',gate_panel(9)),('open',gate_panel(14.5))]:
    model(key,parts)
for direction,tile in water_edges.items():
    model('water_'+direction,[tile])

def part(name,condition=None,turn=0):
    rule={'apply':{'model':'aflaj:block/'+name}}
    if turn:rule['apply']['y']=turn
    if condition:rule['when']=condition
    return rule
en={};ar={}
for key,title,name in [('springhead','Falaj Springhead','أمّ الفلج'),('channel','Falaj Channel','ساقية الفلج'),('sluice_gate','Sluice Gate','بوابة الفلج')]:
    rules=[part('floor')]+[part('wall',{d:'false'},r) for d,r in [('north',0),('east',90),('south',180),('west',270)]]
    wet={'active':'true'} if key=='springhead' else {'flow':'1|2'}
    rules.append(part('spring_pool' if key=='springhead' else 'water',wet))
    for d,r in [('north',0),('east',90),('south',180),('west',270)]:
        rules.append(part('water_'+d,{**wet,d:'true'}))
    if key=='springhead':rules += [part('spring'),part('spout',{'active':'true'})]
    if key=='sluice_gate':
        for ax,r in [('z',0),('x',90)]:
            rules.extend([part('frame',{'axis':ax},r),part('open',{'axis':ax,'open':'true'},r),part('closed',{'axis':ax,'open':'false'},r)])
    write(assets/'blockstates'/(key+'.json'),{'multipart':rules})
    item=base+[box([0,9,2],[2,16,14],'limestone','coping'),box([14,9,2],[16,16,14],'limestone','coping')]
    if key=='springhead':item=item+spring+spring_pool+stream
    if key=='sluice_gate':item=item+frame+gate_panel(9)
    model(key,item,'item')
    en['block.aflaj.'+key]=title;ar['block.aflaj.'+key]=name
    write(data/'loot_tables/blocks'/(key+'.json'),{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'aflaj:'+key}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
en.update({'tip.aflaj.springhead':'Place above still water • Supplies 24 connected sections','tip.aflaj.channel':'Lay level with farmland • Irrigation reaches 2 blocks','tip.aflaj.sluice_gate':'Face along the flow to place • Right-click or power to open'})
ar.update({'tip.aflaj.springhead':'ضعها فوق ماء ساكن لتغذية ٢٤ قطعة متصلة','tip.aflaj.channel':'ضعها بمستوى الأرض المحروثة • مدى الري خطوتان','tip.aflaj.sluice_gate':'انظر باتجاه المجرى عند وضعها • افتحها بالنقر أو الريدستون'})
for lang,strings in [('en_us',en),('ar_sa',ar)]:write(assets/'lang'/(lang+'.json'),strings)
recipes=[('channel',['S S',' S '],{'S':'minecraft:sandstone'},8,'minecraft:sandstone'),('springhead',[' C ','SWS','SSS'],{'C':'minecraft:copper_ingot','W':'minecraft:water_bucket','S':'minecraft:sandstone'},1,'minecraft:water_bucket'),('sluice_gate',[' C ','TPT',' A '],{'C':'minecraft:copper_ingot','T':'minecraft:stick','P':'#minecraft:planks','A':'aflaj:channel'},1,'aflaj:channel')]
for key,pattern,ingredients,count,unlock in recipes:
    ident='aflaj:'+key
    write(data/'recipes'/(key+'.json'),{'type':'minecraft:crafting_shaped','category':'misc','pattern':pattern,'key':{k:({'tag':v[1:]} if v.startswith('#') else {'item':v}) for k,v in ingredients.items()},'result':{'item':ident,'count':count}})
    write(data/'advancements/recipes'/(key+'.json'),{'parent':'minecraft:recipes/root','criteria':{'ingredient':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':[unlock]}]}},'unlocked':{'trigger':'minecraft:recipe_unlocked','conditions':{'recipe':ident}}},'requirements':[['ingredient','unlocked']],'rewards':{'recipes':[ident]}})
write(root/'data/minecraft/tags/blocks/mineable/pickaxe.json',{'replace':False,'values':['aflaj:'+k for k,*_ in recipes]})
