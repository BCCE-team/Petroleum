#!/usr/bin/env python3
"""Export the approved 6×4×6 cracker, with block-local exterior models,
collision and an exactly aligned construction mesh."""
import base64,json
from pathlib import Path
from export_polymerization_unit import export, offset_for
from update_machine_terminals import write_terminal
from recolor_machine_ports import recolor_machine

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
SHAPES=ROOT/'source-shared/src/main/java/buildcraft/petroleum/CrackingUnitShapes.java'
SIZE=(96,96,64)
ID='cracking_unit'
TEXTURE='buildcraftpetroleum:block/'+ID
PORTS=(('fluid_input','north',(56,8,0),(3,0,0)),
       ('fluid_output','east',(96,8,24),(5,0,1)),
       ('mj_input','west',(0,8,24),(0,0,1)),
       ('secondary_fluid_output','south',(56,8,64),(3,0,3)))
TERMINAL=25

def write(model):
    parts,collision,mesh,occupied,exposed=export(model,SIZE)
    directory=ASSETS/'models/block'/ID
    for i,elements in enumerate(parts):
        (directory/f'part_{i:03}.json').write_text(json.dumps({'textures':{'all':TEXTURE,'particle':TEXTURE},'elements':elements},separators=(',',':'))+'\n')
    (directory/'empty.json').write_text(json.dumps({'textures':{'particle':TEXTURE},'elements':[]},separators=(',',':'))+'\n')
    for p in directory.glob('part_*_active.json'):
        if p.name!=f'part_{TERMINAL:03}_active.json':p.unlink()
    (ASSETS/'preview'/f'{ID}.mesh').write_bytes(mesh)
    (ASSETS/'textures/block'/f'{ID}.png').write_bytes(base64.b64decode(model['textures'][0]['source'].split(',',1)[1],validate=True))
    states={}
    for i in range(168):
        for turn,face in enumerate(('north','east','south','west')):
            for lit in ('false','true'):
                target=f'part_{i:03}' if i<len(parts) else 'empty'
                state={'model':f'buildcraftpetroleum:block/{ID}/'+target}
                if turn:state['y']=turn*90
                states[f'facing={face},lit={lit},part={i}']=state
    (ASSETS/'blockstates'/f'{ID}_part.json').write_text(json.dumps({'variants':states},indent=2)+'\n')
    src=SHAPES.read_text();head,rest=src.split('    private static final double[][] BOXES = {\n',1)
    _,tail=rest.split('    };\n',1)
    rows=['        { '+', '.join(str(v) for b in boxes for v in b)+' }, // '+str(i)+'\n' for i,boxes in enumerate(collision)]
    SHAPES.write_text(head+'    private static final double[][] BOXES = {\n'+''.join(rows)+'    };\n'+tail)
    layout={'size_xyz':[6,6,4],'size_xzy':[6,4,6],'part_index':'x + 6*z + 24*y','front':'north','ports':[], 'parts':{}}
    for kind,side,center,pos in PORTS:
        layout['ports'].append({'kind':kind,'side':side,'center_xyz_model_pixels':center,'part_xyz':pos,
                                'local_center_xyz':[c-p*16 for c,p in zip(center,pos)]})
    for i,boxes in enumerate(collision):
        off=offset_for(i,SIZE)
        name=f'part_{i:03}'
        layout['parts'][name]={'position_xyz':[v//16 for v in off],'model':f'buildcraftpetroleum:block/{ID}/'+name,
                              'collision':[{'from':box[:3],'to':box[3:]} for box in boxes]}
    (ROOT/'scripts/data/cracking_unit_layout.json').write_text(json.dumps(layout,indent=2)+'\n')
    recolor_machine(ID)
    write_terminal(ID)
    print(f'{len(occupied)} solid pixels, {len(exposed)} visible pixels, {sum(map(len,parts))} quads, {sum(map(len,collision))} collision boxes')

if __name__=='__main__':
    write(json.loads((ROOT/'scripts/data/cracking_unit.bbmodel').read_text()))
