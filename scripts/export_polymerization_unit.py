#!/usr/bin/env python3
"""Export a pixel-grid Blockbench polymerizer into native Minecraft part models.

The fixed 5x3x4 part-index / port layout is shared with MachineLayout.
Only the outer surface of the union is rendered; adjacent and overlapping
cuboids do not produce hidden duplicate faces or visible Z-fighting. The same
geometry is used for collision and the construction hologram.
"""
import argparse
import base64
from collections import defaultdict
import json
from pathlib import Path
import struct

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'source-shared/src/main/resources/assets/buildcraftpetroleum'
SHAPES = ROOT / 'source-shared/src/main/java/buildcraft/petroleum/PolymerizationUnitShapes.java'
SIZE = (80, 64, 48)
MODEL_TEXTURE = 'buildcraftpetroleum:block/polymerization_unit'
# normal axis, outward sign, horizontal UV axis/sign, vertical UV axis/sign
FACES = {
    'north': (2, -1, 0, -1, 1, -1),
    'south': (2,  1, 0,  1, 1, -1),
    'west':  (0, -1, 2,  1, 1, -1),
    'east':  (0,  1, 2, -1, 1, -1),
    'up':    (1,  1, 0,  1, 2,  1),
    'down':  (1, -1, 0,  1, 2, -1),
}


def offset_for(i, size=SIZE):
    width, depth = size[0] // 16, size[2] // 16
    return (i % width * 16, i // (width * depth) * 16, i // width % depth * 16)


def pixels(lo, hi):
    return {(x, y, z) for x in range(lo[0], hi[0])
            for y in range(lo[1], hi[1]) for z in range(lo[2], hi[2])}


def rects(mask):
    """Cover a planar integer grid by nonoverlapping maximal rectangles."""
    mask = set(mask)
    while mask:
        a, b = min(mask)
        A = a+1
        while (A, b) in mask:
            A += 1
        B = b+1
        while all((u, B) in mask for u in range(a, A)):
            B += 1
        mask.difference_update((u, v) for u in range(a, A) for v in range(b, B))
        yield a, b, A, B


def boxes(mask):
    """Disjoint maximal boxes within a single cell, from its solid pixels."""
    mask = set(mask)
    while mask:
        x, y, z = min(mask)
        X = x+1
        while (X, y, z) in mask:
            X += 1
        Z = z+1
        while all((a, y, Z) in mask for a in range(x, X)):
            Z += 1
        Y = y+1
        while all((a, Y, b) in mask for a in range(x, X) for b in range(z, Z)):
            Y += 1
        mask.difference_update((a, b, c) for a in range(x, X) for b in range(y, Y) for c in range(z, Z))
        yield (x, y, z, X, Y, Z)


def source_uv(element, face, lo, hi, resolution):
    """Crop the original UV rectangle using the native face orientation."""
    _, _, uaxis, usign, vaxis, vsign = FACES[face]
    uv = element['faces'][face]['uv']
    result = []
    for axis, sign, r0, r1, tex_size in (
        (uaxis, usign, uv[0], uv[2], resolution[0]),
        (vaxis, vsign, uv[1], uv[3], resolution[1]),
    ):
        a, b = element['from'][axis], element['to'][axis]
        start, end = (lo[axis]-a, hi[axis]-a) if sign > 0 else (b-hi[axis], b-lo[axis])
        result.append(((r0 + (r1-r0)*start/(b-a))*16/tex_size,
                       (r0 + (r1-r0)*end/(b-a))*16/tex_size))
    return [result[0][0], result[1][0], result[0][1], result[1][1]]


def quad_points(lo, hi, face):
    x, y, z = lo
    X, Y, Z = hi
    return {
        'north': [(X,y,z),(x,y,z),(x,Y,z),(X,Y,z)],
        'south': [(x,y,Z),(X,y,Z),(X,Y,Z),(x,Y,Z)],
        'west': [(x,y,z),(x,y,Z),(x,Y,Z),(x,Y,z)],
        'east': [(X,y,Z),(X,y,z),(X,Y,z),(X,Y,Z)],
        'up': [(x,Y,Z),(X,Y,Z),(X,Y,z),(x,Y,z)],
        'down': [(x,y,z),(X,y,z),(X,y,Z),(x,y,Z)],
    }[face]


def validate(model, size=SIZE):
    assert len(model['textures']) == 1, 'Expected one embedded atlas'
    for e in model['elements']:
        if not e.get('export', True):
            continue
        assert e['type'] == 'cube' and not any(e.get('rotation', (0,0,0))), e['name']
        assert all(int(x) == x for x in e['from'] + e['to']), e['name']
        assert all(0 <= a < b <= c for a,b,c in zip(e['from'],e['to'],size)), e['name']
        for face, properties in e['faces'].items():
            assert face in FACES and properties.get('texture') in (0, None) and not properties.get('rotation',0), e['name']
            if properties.get('texture') is not None:
                assert properties['uv'][0] < properties['uv'][2] and properties['uv'][1] < properties['uv'][3], e['name']


def export(model, size=SIZE):
    validate(model, size)
    assert all(v > 0 and v % 16 == 0 for v in size)
    count = (size[0]//16) * (size[1]//16) * (size[2]//16)
    elems = [e for e in model['elements'] if e.get('export',True)]
    occupied = set().union(*(pixels(e['from'],e['to']) for e in elems))
    resolution = model['resolution']['width'], model['resolution']['height']
    parts = [[] for _ in range(count)]
    collision = [[] for _ in range(count)]
    seen_faces = set()
    seen_solids = set()
    for e in elems:
        for i in range(count):
            off = offset_for(i, size)
            lo = [max(a,b) for a,b in zip(e['from'],off)]
            hi = [min(a,b+16) for a,b in zip(e['to'],off)]
            if any(a>=b for a,b in zip(lo,hi)):
                continue
            solid = pixels(lo,hi) - seen_solids
            seen_solids.update(solid)
            for box in boxes(solid):
                collision[i].append(tuple(v-off[j%3] for j,v in enumerate(box)))
            for face,(axis,sign,*_) in FACES.items():
                if face not in e['faces'] or e['faces'][face].get('texture') is None:
                    continue
                plane = (hi if sign > 0 else lo)[axis]
                if plane != (e['to'] if sign > 0 else e['from'])[axis]:
                    continue
                a,b = [j for j in range(3) if j != axis]
                mask = set()
                for u in range(lo[a],hi[a]):
                    for v in range(lo[b],hi[b]):
                        neighbor = [0]*3
                        neighbor[axis] = plane if sign>0 else plane-1
                        neighbor[a],neighbor[b] = u,v
                        key = (face,plane,u,v)
                        if tuple(neighbor) not in occupied and key not in seen_faces:
                            mask.add((u,v))
                            seen_faces.add(key)
                for u,v,U,V in rects(mask):
                    low, high = list(lo), list(hi)
                    low[a],low[b],high[a],high[b] = u,v,U,V
                    uv = source_uv(e,face,low,high,resolution)
                    parts[i].append({'name': e['name'],
                                     'from': [v-o for v,o in zip(low,off)],
                                     'to': [v-o for v,o in zip(high,off)],
                                     'faces': {face:{'texture':'#all','uv':uv}}})
    # Verify the union surface is complete: no undocumented backfaces or missing face.
    exposed = set()
    for p in occupied:
        for face,(axis,sign,*_) in FACES.items():
            n=list(p);n[axis]+=sign
            if tuple(n) not in occupied:
                a,b=[j for j in range(3) if j!=axis]
                exposed.add((face,p[axis]+(sign>0),p[a],p[b]))
    assert seen_faces == exposed
    mesh=bytearray()
    for i, elements in enumerate(parts):
        off=offset_for(i, size)
        for e in elements:
            for face, props in e['faces'].items():
                lo=[x+y for x,y in zip(e['from'],off)]
                hi=[x+y for x,y in zip(e['to'],off)]
                u,v,U,V = props['uv']
                # Bottom-left, bottom-right, top-right, top-left in atlas space.
                uvs=[(u,V),(U,V),(U,v),(u,v)]
                for pos, tex in zip(quad_points(lo,hi,face),uvs):
                    mesh.extend(struct.pack('>5f',*(x/16 for x in pos),*(x/16 for x in tex)))
    return parts, collision, mesh, occupied, exposed


def write(model):
    parts, collision, mesh, occupied, exposed = export(model)
    modeldir=ASSETS/'models/block/polymerization_unit'
    for i, elements in enumerate(parts):
        data={'textures':{'all':MODEL_TEXTURE,'particle':MODEL_TEXTURE},'elements':elements}
        (modeldir/f'part_{i:03}.json').write_text(json.dumps(data,separators=(',',':'))+'\n')
    (ASSETS/'preview/polymerization_unit.mesh').write_bytes(mesh)
    atlas=base64.b64decode(model['textures'][0]['source'].split(',',1)[1],validate=True)
    (ASSETS/'textures/block/polymerization_unit.png').write_bytes(atlas)
    from recolor_machine_ports import recolor_machine
    recolor_machine('polymerization_unit', ASSETS)
    src=SHAPES.read_text()
    head, rest=src.split('    private static final double[][] BOXES = {\n',1)
    _, tail=rest.split('    };\n',1)
    rows=[]
    for i, part in enumerate(collision):
        values=', '.join(str(v) for box in part for v in box)
        rows.append(f'        {{ {values} }}, // {i}\n')
    SHAPES.write_text(head+'    private static final double[][] BOXES = {\n'+''.join(rows)+'    };\n'+tail)
    print(f'{len(occupied)} solid pixels, {len(exposed)} visible pixels, {sum(map(len,parts))} quads, {sum(map(len,collision))} collision boxes')


if __name__ == '__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('model',type=Path)
    args=parser.parse_args()
    write(json.loads(args.model.read_text()))
    from update_machine_terminals import write_terminal
    write_terminal("polymerization_unit")
