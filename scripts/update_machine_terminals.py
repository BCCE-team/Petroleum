#!/usr/bin/env python3
"""Regenerate the two machine display model variants without changing idle
geometry, collision, original atlas or preview mesh."""
import argparse
import json
import struct
import zlib
from pathlib import Path

ASSETS=Path(__file__).resolve().parents[1]/'source-shared/src/main/resources/assets/buildcraftpetroleum'
LAYOUT={
    'cracking_unit':('Screen',(37,)),
    'polymerization_unit':('Display inset',(18,19)),
    'plastic_press':('Terminal active LCD',(33,34)),
}

def png(path,rows):
    def chunk(name,data):
        return struct.pack('>I',len(data))+name+data+struct.pack('>I',zlib.crc32(name+data)&0xffffffff)
    data=b'\x89PNG\r\n\x1a\n'
    data+=chunk(b'IHDR',struct.pack('>IIBBBBB',16,16,8,6,0,0,0))
    data+=chunk(b'IDAT',zlib.compress(b''.join(b'\x00'+bytes(c for pixel in row for c in pixel) for row in rows),9))
    data+=chunk(b'IEND',b'')
    path.write_bytes(data)

def write_terminal(kind):
    prefix,parts=LAYOUT[kind]
    modeldir=ASSETS/'models/block'/kind
    models={i:json.loads((modeldir/f'part_{i:03}.json').read_text()) for i in parts}
    faces=[e['faces']['north'] for obj in models.values() for e in obj['elements']
           if e.get('name','').startswith(prefix) and 'north' in e['faces']]
    if len(faces)!=len(parts):raise ValueError(f'{kind}: display fragments/terminal part layout changed')
    u=min(f['uv'][0] for f in faces); v=min(f['uv'][1] for f in faces)
    U=max(f['uv'][2] for f in faces); V=max(f['uv'][3] for f in faces)
    # Both original model textures are 1024 x 1024 and Minecraft uses 0..16 UV units.
    atlas=ASSETS/'textures/block'/f'{kind}.png'
    if struct.unpack('>II',atlas.read_bytes()[16:24])!=(1024,1024):raise ValueError('unexpected screen atlas resolution')
    w,h=round((U-u)*64),round((V-v)*64)
    if not (4<=w<=16 and 4<=h<=16):raise ValueError('unexpected screen dimensions')
    covered=set()
    for f in faces:
        a,b,A,B=[round((value-base)*64) for value,base in zip(f['uv'],(u,v,u,v))]
        region={(x,y) for x in range(a,A) for y in range(b,B)}
        if covered & region:raise ValueError('overlapping screen UVs')
        covered|=region
        f['uv']=[a,b,A,B] # 16 x 16 dedicated display sprite, 1 UV unit = one pixel.
        f['texture']='#display_active'
    if covered!={(x,y) for x in range(w) for y in range(h)}:raise ValueError('screen fragments do not cover the display')
    # The active atmospheric distiller's green/amber phosphor palette.
    bezel=(35,60,54,255);rim=(93,125,110,255);dark=(34,48,47,255)
    bright=(135,217,139,255);green=(103,177,114,255);amber=(232,199,97,255)
    pixels=[]
    for y in range(h):
        row=[]
        for x in range(w):
            if y==0: color=rim
            elif y==h-1:color=bezel
            elif x in (0,w-1):color=dark
            elif y==1:color=bright
            else:color=amber if x==w-2 else green
            row.append(color)
        pixels.append(row)
    # Edge padding avoids atlas mip bleeding outside the used rectangle.
    png(ASSETS/'textures/block'/f'{kind}_display_active.png',
        [[pixels[min(y,h-1)][min(x,w-1)] for x in range(16)] for y in range(16)])
    for i,model in models.items():
        model['textures']['display_active']=f'buildcraftpetroleum:block/{kind}_display_active'
        (modeldir/f'part_{i:03}_active.json').write_text(json.dumps(model,separators=(',',':'))+'\n')
    path=ASSETS/'blockstates'/f'{kind}_part.json'
    data=json.loads(path.read_text())
    for i in parts:
        for facing in ('north','east','south','west'):
            active=data['variants'][f'facing={facing},lit=true,part={i}']
            idle=data['variants'][f'facing={facing},lit=false,part={i}']
            active['model']=idle['model']+'_active'
    path.write_text(json.dumps(data,indent=2)+'\n')

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('machine',choices=LAYOUT,nargs='*')
    args=parser.parse_args()
    for kind in args.machine or LAYOUT:write_terminal(kind)
