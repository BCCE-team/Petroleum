#!/usr/bin/env python3
"""Build a 5x3x3 refinery from the approved pixel-grid Blockbench source.
The same non-overlapping exterior surface drives part models and hologram.
"""
import base64
import json
from pathlib import Path
from recolor_machine_ports import decode_png, encode_png
from export_polymerization_unit import export
from update_machine_terminals import write_terminal

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
SHAPES=ROOT/'source-shared/src/main/java/buildcraft/petroleum/FuelPurifierShapes.java'
SIZE=(80,48,48)
ID='fuel_purifier'
TEXTURE='buildcraftpetroleum:block/'+ID

def write(model):
    parts,collision,mesh,occupied,exposed=export(model,SIZE)
    modeldir=ASSETS/'models/block'/ID
    modeldir.mkdir(parents=True,exist_ok=True)
    for i,elements in enumerate(parts):
        data={'textures':{'all':TEXTURE,'particle':TEXTURE},'elements':elements}
        (modeldir/f'part_{i:03}.json').write_text(json.dumps(data,separators=(',',':'))+'\n')
    (modeldir/'empty.json').write_text(json.dumps({'textures':{'particle':TEXTURE},'elements':[]},separators=(',',':'))+'\n')
    (ASSETS/'preview'/f'{ID}.mesh').write_bytes(mesh)
    raw=base64.b64decode(model['textures'][0]['source'].split(',',1)[1],validate=True)
    size,rows,chunks=decode_png(raw,allow_rgb=True)
    assert size==(512,512)
    channels=len(rows[0])//size[0]
    # Only the screen is dimmed while idle, like the existing refinery units.
    lcd=next(e for e in model['elements'] if e['name'].startswith('LCD display'))
    x,y,X,Y=lcd['faces']['north']['uv']
    for row in rows[y:Y]:
        for col in range(x,X):
            for k in range(3):row[col*channels+k]//=4
    (ASSETS/'textures/block'/f'{ID}.png').write_bytes(encode_png(rows,chunks))
    states={}
    for i in range(168):
        for turn,face in enumerate(('north','east','south','west')):
            for lit in ('false','true'):
                target=f'part_{i:03}' if i<len(parts) else 'empty'
                state={'model':f'buildcraftpetroleum:block/{ID}/{target}'}
                if turn:state['y']=turn*90
                states[f'facing={face},lit={lit},part={i}']=state
    (ASSETS/'blockstates'/f'{ID}_part.json').write_text(json.dumps({'variants':states},indent=2)+'\n')
    src=SHAPES.read_text();head,rest=src.split('    private static final double[][] BOXES = {\n',1)
    _,tail=rest.split('    };\n',1)
    rows=['        { '+', '.join(str(v) for b in boxes for v in b)+' }, // '+str(i)+'\n' for i,boxes in enumerate(collision)]
    SHAPES.write_text(head+'    private static final double[][] BOXES = {\n'+''.join(rows)+'    };\n'+tail)
    write_terminal(ID)
    print(f'{len(occupied)} solid pixels, {len(exposed)} visible pixels, {sum(map(len,parts))} quads, {sum(map(len,collision))} collision boxes')

if __name__=='__main__':
    write(json.loads((ROOT/'scripts/data/fuel_purifier.bbmodel').read_text()))
