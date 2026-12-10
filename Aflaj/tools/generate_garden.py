"""Build the desert village's falaj garden structure (Java Edition 1.20.1 NBT)."""
from pathlib import Path
import gzip
import struct

WIDTH, HEIGHT, DEPTH = 9, 7, 8
blocks = {}
palette = []
directions = {"north": (0,-1), "east": (1,0), "south": (0,1), "west": (-1,0)}

def put(x, y, z, name, **properties):
    name = name if ":" in name else "minecraft:" + name
    state = {"Name": name}
    if properties:
        state["Properties"] = properties
    if state not in palette:
        palette.append(state)
    blocks[x,y,z] = {"state": palette.index(state), "pos": [x,y,z]}

for x in range(WIDTH):
    for z in range(DEPTH):
        put(x, 0, z, "sandstone")
        border = x in (0,WIDTH-1) or z in (0,DEPTH-1)
        put(x, 1, z, "cut_sandstone" if border else "smooth_sandstone")
        for y in range(2, HEIGHT):
            put(x, y, z, "air")

# An enclosed source under the fountain, a central header, and two independent runs.
put(4,0,6,"water",level="0")
network = {(4,z) for z in range(5,7)} | {(x,5) for x in range(2,7)}
network |= {(x,z) for x in (2,6) for z in range(1,5)}
for x,z in sorted(network):
    props = {k:str((x+dx,z+dz) in network).lower() for k,(dx,dz) in directions.items()}
    if (x,z)==(4,6):
        put(x,1,z,"aflaj:springhead",active="false",**props)
    elif x in (2,6) and z==4:
        put(x,1,z,"aflaj:sluice_gate",axis="z",open=str(x==2).lower(),powered="false",flow="0",**props)
    else:
        put(x,1,z,"aflaj:channel",flow="0",**props)

for x in (1,3,5,7):
    for z in range(1,4):
        # Use paving where the shared header would keep the soil watered with either gate shut.
        if x in (3,5) and z==3:
            continue
        put(x,1,z,"farmland",moisture="0")
        crop = "wheat" if x<4 else "carrots"
        put(x,2,z,crop,age=str(3+(x+2*z)%5))

# The springhouse has four carved pillars, terracotta bands and a stepped slab roof.
for x in (1,7):
    for z in (5,7):
        put(x,2,z,"chiseled_sandstone")
        put(x,3,z,"cut_sandstone")
        put(x,4,z,"orange_terracotta")
for x in range(1,8):
    for z in range(5,8):
        put(x,5,z,"smooth_sandstone")
        if x in (1,7) and z in (5,7):
            put(x,6,z,"cut_sandstone_slab",type="bottom",waterlogged="false")
for x in range(3,6):
    put(x,5,4,"smooth_sandstone_slab",type="top",waterlogged="false")
put(4,4,6,"lantern",hanging="true",waterlogged="false")
put(1,2,6,"composter",level="2")
put(7,2,6,"decorated_pot",facing="west",cracked="false",waterlogged="false")
for x in (0,8):
    for z in (0,4,7):
        put(x,2,z,"sandstone_wall",east="none",north="none",south="none",west="none",up="true",waterlogged="false")

# Keep the entrance at y=1 so the foundation fits inside the desert street plots.
put(4,1,0,"jigsaw",orientation="north_up")
blocks[4,1,0]["nbt"] = dict(id="minecraft:jigsaw",name="minecraft:building_entrance",
    target="minecraft:building_entrance",pool="minecraft:empty",joint="aligned",final_state="minecraft:smooth_sandstone_slab[type=bottom]")

def kind(value):
    return {int:3,str:8,list:9,dict:10}[type(value)]

def encode(value):
    if isinstance(value,int):
        return struct.pack(">i",value)
    if isinstance(value,str):
        raw=value.encode("utf-8")
        return struct.pack(">H",len(raw))+raw
    if isinstance(value,list):
        return struct.pack(">Bi",kind(value[0]) if value else 0,len(value))+b"".join(map(encode,value))
    return b"".join(bytes([kind(v)])+encode(k)+encode(v) for k,v in value.items())+b"\x00"

structure = dict(DataVersion=3465,size=[WIDTH,HEIGHT,DEPTH],palette=palette,
                 blocks=list(blocks.values()),entities=[])
output = Path(__file__).resolve().parents[1]/"src/main/resources/data/aflaj/structures/village/desert/falaj_garden.nbt"
output.parent.mkdir(parents=True,exist_ok=True)
output.write_bytes(gzip.compress(b"\x0a\x00\x00"+encode(structure),mtime=0))
