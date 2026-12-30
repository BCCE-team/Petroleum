#!/usr/bin/env python3
"""Export the approved 6×4×7 vacuum distiller's block-local exterior model."""
import base64
import json
from pathlib import Path
from export_polymerization_unit import export
from update_machine_terminals import write_terminal

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
SHAPES=ROOT/'source-shared/src/main/java/buildcraft/petroleum/VacuumDistillerShapes.java'
SIZE=(96,112,64)
ID='vacuum_distiller'
TEXTURE='buildcraftpetroleum:block/'+ID

def write(model):
    parts,collision,mesh,occupied,exposed=export(model,SIZE)
    directory=ASSETS/'models/block'/ID
    directory.mkdir(parents=True,exist_ok=True)
    for i,elements in enumerate(parts):
        (directory/f'part_{i:03}.json').write_text(json.dumps({'textures':{'all':TEXTURE,'particle':TEXTURE},'elements':elements},separators=(',',':'))+'\n')
    (directory/'empty.json').write_text(json.dumps({'textures':{'particle':TEXTURE},'elements':[]},separators=(',',':'))+'\n')
    (ASSETS/'preview'/f'{ID}.mesh').write_bytes(mesh)
    (ASSETS/'textures/block'/f'{ID}.png').write_bytes(base64.b64decode(model['textures'][0]['source'].split(',',1)[1],validate=True))
    states={}
    for i in range(len(parts)):
        for turn,face in enumerate(('north','east','south','west')):
            for lit in ('false','true'):
                state={'model':f'buildcraftpetroleum:block/{ID}/part_{i:03}'}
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
    write(json.loads((ROOT/'scripts/data/vacuum_distiller.bbmodel').read_text()))
