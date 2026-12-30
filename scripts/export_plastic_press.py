#!/usr/bin/env python3
"""Convert the press's Blockbench model into cell models and moving meshes.

Unlike the quarter/eighth-pixel snapping of naive integer voxelization, the
coordinate-compressed grid preserves the thin LCD, LEDs and label geometry
at their original fractional dimensions. Three independent moving groups
are omitted from installed block models; the complete idle union remains
the wrench hologram and conservative stationary collision shape.
"""
import argparse
import base64
import json
from pathlib import Path
import struct
from bisect import bisect_left

from export_polymerization_unit import FACES, source_uv, quad_points, rects, boxes, pixels

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
SHAPES=ROOT/'source-shared/src/main/java/buildcraft/petroleum/PlasticPressShapes.java'
SIZE=(80,48,64)
PARTS=60
MODEL_TEXTURE='buildcraftpetroleum:block/plastic_press'
MOVING_GROUPS={'06 Moving press head':'head', '07 Mold shuttle':'shuttle', '10 Telescopic ram':'ram'}
TERMINALS=(33,34)

def offset_for(i):
    return (i%5*16,i//20*16,i//5%4*16)

def validate(model):
    assert len(model['textures'])==1
    assert model['resolution']=={'width':1024,'height':1024}
    for e in model['elements']:
        if not e.get('export',True):continue
        assert e['type']=='cube' and not any(e.get('rotation',(0,0,0))), e['name']
        assert all(0<=a<b<=c for a,b,c in zip(e['from'],e['to'],SIZE)),e['name']
        for face, properties in e['faces'].items():
            assert face in FACES and properties['texture']==0 and not properties.get('rotation',0)
            assert properties['uv'][0]<properties['uv'][2] and properties['uv'][1]<properties['uv'][3]

def split(model):
    """Split by outliner group UUID; moving mesh coordinates stay absolute."""
    validate(model)
    groups={g['uuid']:MOVING_GROUPS[g['name']] for g in model['groups'] if g['name'] in MOVING_GROUPS}
    assert len(groups)==len(MOVING_GROUPS)
    by_uuid={c:groups[g['uuid']] for g in model['outliner'] if g['uuid'] in groups for c in g['children']}
    full=[e for e in model['elements'] if e.get('export',True)]
    static=[e for e in full if e['uuid'] not in by_uuid]
    moving={name:[e for e in full if by_uuid.get(e['uuid'])==name] for name in MOVING_GROUPS.values()}
    assert len(full)==len(static)+sum(map(len,moving.values())) and all(moving.values())
    return full,static,moving

def export(elems,res=(1024,1024)):
    # Exact coordinate grid, containing every source cuboid and cell boundary.
    coords=[sorted(set(range(0,SIZE[a]+1,16)) | {e[k][a] for e in elems for k in ('from','to')}) for a in range(3)]
    def idx(p):return tuple(bisect_left(coords[a],p[a]) for a in range(3))
    def point(p):return tuple(coords[a][p[a]] for a in range(3))
    spans=[(e,idx(e['from']),idx(e['to'])) for e in elems]
    occupied=set().union(*(pixels(lo,hi) for e,lo,hi in spans))
    parts=[[] for _ in range(PARTS)]
    collision=[[] for _ in range(PARTS)]
    seen_faces=set()
    seen_solids=set()
    for i in range(PARTS):
        off=offset_for(i)
        origin=idx(off);end=idx([v+16 for v in off])
        for e,low,high in spans:
            lo=tuple(max(a,b) for a,b in zip(low,origin));hi=tuple(min(a,b) for a,b in zip(high,end))
            if any(a>=b for a,b in zip(lo,hi)):continue
            solid=pixels(lo,hi)-seen_solids
            seen_solids.update(solid)
            for box in boxes(solid):
                bounds=point(box[:3])+point(box[3:])
                collision[i].append(tuple(v-off[j%3] for j,v in enumerate(bounds)))
            for face,(axis,sign,*_) in FACES.items():
                if face not in e['faces']:continue
                plane=(hi if sign>0 else lo)[axis]
                if plane!=(high if sign>0 else low)[axis]:continue
                a,b=[j for j in range(3) if j!=axis]
                mask=set()
                for u in range(lo[a],hi[a]):
                    for v in range(lo[b],hi[b]):
                        neighbor=[0]*3
                        neighbor[axis]=plane if sign>0 else plane-1
                        neighbor[a],neighbor[b]=u,v
                        key=(face,plane,u,v)
                        if tuple(neighbor) not in occupied and key not in seen_faces:
                            mask.add((u,v));seen_faces.add(key)
                for u,v,U,V in rects(mask):
                    l,h=list(lo),list(hi)
                    l[a],l[b],h[a],h[b]=u,v,U,V
                    l,h=point(l),point(h)
                    parts[i].append({'name':e['name'],'from':[v-o for v,o in zip(l,off)],
                                     'to':[v-o for v,o in zip(h,off)],
                                     'faces':{face:{'texture':'#all','uv':source_uv(e,face,l,h,res)}}})
    # Independently derive exposed cell faces and check that omission at a
    # cell boundary is impossible (neither duplicate faces nor holes).
    exposed=set()
    for p in occupied:
        for face,(axis,sign,*_) in FACES.items():
            n=list(p);n[axis]+=sign
            if tuple(n) not in occupied:
                a,b=[j for j in range(3) if j!=axis]
                exposed.add((face,p[axis]+(sign>0),p[a],p[b]))
    assert seen_faces==exposed and seen_solids==occupied
    mesh=bytearray()
    for i, elements in enumerate(parts):
        off=offset_for(i)
        for e in elements:
            for face,props in e['faces'].items():
                lo=[x+y for x,y in zip(e['from'],off)];hi=[x+y for x,y in zip(e['to'],off)]
                u,v,U,V=props['uv']
                for pos, tex in zip(quad_points(lo,hi,face),[(u,V),(U,V),(U,v),(u,v)]):
                    mesh.extend(struct.pack('>5f',*(x/16 for x in pos),*(x/16 for x in tex)))
    # Exact occupancy volume in original model pixel units.
    volume=sum((coords[0][x+1]-coords[0][x])*(coords[1][y+1]-coords[1][y])*(coords[2][z+1]-coords[2][z])
               for x,y,z in occupied)
    box_volume=sum((x2-x1)*(y2-y1)*(z2-z1) for part in collision for x1,y1,z1,x2,y2,z2 in part)
    assert abs(volume-box_volume)<1e-6
    return parts,collision,mesh,volume,len(exposed)

def write(model):
    full,static,moving=split(model)
    parts,_,_,_,_=export(static)
    _,collision,mesh,vol,visible=export(full)
    modeldir=ASSETS/'models/block/plastic_press';modeldir.mkdir(parents=True,exist_ok=True)
    for i,elements in enumerate(parts):
        data={'textures':{'all':MODEL_TEXTURE,'particle':MODEL_TEXTURE},'elements':elements}
        (modeldir/f'part_{i:03}.json').write_text(json.dumps(data,separators=(',',':'))+'\n')
    (modeldir/'empty.json').write_text(json.dumps({'textures':{'particle':MODEL_TEXTURE},'elements':[]})+'\n')
    # PART property spans the maximum supported multiblock (currently 144).
    states={}
    for i in range(168):
        for turn,face in enumerate(('north','east','south','west')):
            for lit in ('false','true'):
                item={'model':MODEL_TEXTURE+'/'+(f'part_{i:03}' if i<PARTS else 'empty')}
                if turn:item['y']=turn*90
                states[f'facing={face},lit={lit},part={i}']=item
    (ASSETS/'blockstates/plastic_press_part.json').write_text(json.dumps({'variants':states},indent=2)+'\n')
    (ASSETS/'preview/plastic_press.mesh').write_bytes(mesh)
    for name,elements in moving.items():
        _,_,moving_mesh,_,_=export(elements)
        (ASSETS/f'preview/plastic_press_{name}.mesh').write_bytes(moving_mesh)
        print(f'{name}: {len(moving_mesh)//80} moving quads')
    atlas=base64.b64decode(model['textures'][0]['source'].split(',',1)[1],validate=True)
    (ASSETS/'textures/block/plastic_press.png').write_bytes(atlas)
    src=SHAPES.read_text()
    head,rest=src.split('    private static final double[][] BOXES = {\n',1)
    _,tail=rest.split('    };\n',1)
    rows=[]
    for i,part in enumerate(collision):
        values=', '.join(str(v) for box in part for v in box)
        rows.append(f'        {{ {values} }}, // {i}\n')
    SHAPES.write_text(head+'    private static final double[][] BOXES = {\n'+''.join(rows)+'    };\n'+tail)
    print(f'{vol} occupied cubic pixels; {visible} exposed compressed cells; {len(mesh)//80} full hologram quads, {sum(map(len,parts))} static quads, {sum(map(len,collision))} collision boxes')
    from update_machine_terminals import write_terminal
    write_terminal('plastic_press')

if __name__=='__main__':
    args=argparse.ArgumentParser(description=__doc__)
    args.add_argument('model',type=Path,nargs='?',default=ROOT/'scripts/data/plastic_press.bbmodel')
    write(json.loads(args.parse_args().model.read_text()))
