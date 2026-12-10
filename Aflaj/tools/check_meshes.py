"""Check rendered blockstate combinations and item models for coplanar overlap and atlas bleed."""
import argparse
from collections import defaultdict
from functools import lru_cache
from itertools import product
import json
from pathlib import Path

SIDES = ('west','east','down','up','north','south')
DIRS = ('north','east','south','west')
parser = argparse.ArgumentParser()
parser.add_argument('assets',nargs='?',type=Path,default=Path(__file__).resolve().parents[1]/'src/main/resources/assets/aflaj')
assets = parser.parse_args().assets
errors = set()

@lru_cache(maxsize=None)
def faces(model,turn):
    definition=json.loads((assets/'models'/(model+'.json')).read_text())
    result=[]
    for el in definition['elements']:
        a,b=el['from'],el['to']
        x,y,z=a
        X,Y,Z=b
        # Defaults used by Minecraft when the resource omits a UV rectangle.
        default={'up':[x,z,X,Z],'down':[x,16-Z,X,16-z],'west':[z,16-Y,Z,16-y],
                 'east':[16-Z,16-Y,16-z,16-y],'north':[16-X,16-Y,16-x,16-y],'south':[x,16-Y,X,16-y]}
        for side,face in el['faces'].items():
            uv=face.get('uv',default[side])
            if min(uv)<0 or max(uv)>16:
                errors.add(('UV outside tile',model))
            lo,hi=list(a),list(b)
            for _ in range(turn//90):
                lo,hi=[16-hi[2],lo[1],lo[0]],[16-lo[2],hi[1],hi[0]]
                if side in DIRS: side=DIRS[(DIRS.index(side)+1)%4]
            index=SIDES.index(side)
            axis=index//2
            u,v=[i for i in range(3) if i!=axis]
            result.append(((side,(hi if index%2 else lo)[axis]),(lo[u],lo[v],hi[u],hi[v]),model))
    return result

checked=set()
def check(parts):
    key=tuple(parts)
    if key in checked:return
    checked.add(key)
    planes=defaultdict(list)
    for mdl,turn in key:
        for plane,rect,owner in faces(mdl,turn):
            for old,prev in planes[plane]:
                if (min(old[2],rect[2])>max(old[0],rect[0])+1e-6 and
                    min(old[3],rect[3])>max(old[1],rect[1])+1e-6):
                    errors.add(('Overlapping '+plane[0]+' faces',prev,owner))
            planes[plane].append((rect,owner))

count=0
for path in sorted((assets/'blockstates').glob('*.json')):
    variants={k:['true','false'] for k in DIRS}
    if path.stem=='springhead':variants['active']=['true','false']
    else:variants['flow']=['0','1','2']
    if path.stem=='sluice_gate':
        variants.update(axis=['x','z'],open=['true','false'],powered=['true','false'])
    rules=json.loads(path.read_text())['multipart']
    for values in product(*variants.values()):
        state=dict(zip(variants,values))
        parts=[rule['apply'] for rule in rules if all(state[k] in v.split('|') for k,v in rule.get('when',{}).items())]
        check([(part['model'].split(':')[-1],part.get('y',0)) for part in parts])
        count+=1
    check([('item/'+path.stem,0)])
print(f'{count} block states and 3 inventory models, {len(errors)} distinct mesh errors')
for error in sorted(errors):print(' | '.join(error))
raise SystemExit(int(bool(errors)))
