#!/usr/bin/env python3
"""Recolor only legacy machine connector atlas pixels, leaving models/UVs unchanged.

The port identities are the native MachineLayout endpoints, not pipe-shaped
decoration. Pixel masks are obtained from the exported model UVs so the world
model, inventory model and preview mesh all use the same material.
"""
import argparse
import json
import math
from pathlib import Path
from statistics import median
import struct
import zlib

from plastic_resources import png_chunks, png_chunk

ASSETS = Path(__file__).resolve().parents[1] / 'source-shared/src/main/resources/assets/buildcraftpetroleum'
PALETTES = {'copper': (153, 101, 70), 'gold': (181, 147, 63)}
MACHINES = ('atmospheric_distiller', 'cracking_unit', 'polymerization_unit')
# The distiller exporter predates named fragments; port collar+shaft indices
# are tied to the checked-in geometry and the native port coordinates.
DISTILLER_PORTS = {
    1: ('gold', (3, 4)), 8: ('copper', (4, 5)), 43: ('copper', (4, 5)),
    56: ('copper', (5, 6)), 75: ('copper', (4, 5)), 88: ('copper', (4, 5)),
    107: ('copper', (4, 5)),
}
DARK_THRESHOLD = 48


def role(machine, part, index, element):
    name = element.get('name', '')
    if machine == 'atmospheric_distiller':
        kind, indices = DISTILLER_PORTS.get(part, ('other', ()))
        return kind if index in indices else 'other'
    if machine == 'cracking_unit':
        # Color the actual four flange/collar assemblies, not the nearby piping
        # and not the dark recessed openings. Match the 6×4×6 canonical ports.
        prefix={3:'Feed / ',11:'Primary output / ',21:'Secondary output / ',6:'MJ input / '}.get(part)
        if prefix and name.startswith((prefix+'flange',prefix+'socket collar')):
            return 'gold' if part==6 else 'copper'
    if machine == 'polymerization_unit':
        if part == 5 and name.startswith(('Feed flange rim', 'Feed coupling')):
            return 'copper'
        if part == 9 and name.startswith(('Product flange rim', 'Output coupling')):
            return 'copper'  # The east endpoint carries molten plastic.
        if part == 12 and name.startswith(('MJ brass rim', 'Power inlet body')):
            return 'gold'
    return 'other'


def atlas_path(machine, assets=ASSETS):
    suffix = '_atlas' if machine == 'atmospheric_distiller' else ''
    return assets / 'textures/block' / f'{machine}{suffix}.png'


def get_masks(machine, size, assets=ASSETS):
    masks = {r: set() for r in (*PALETTES, 'other')}
    for path in (assets / 'models/block' / machine).glob('part_???.json'):
        part = int(path.stem.split('_')[1])
        for i, element in enumerate(json.loads(path.read_text())['elements']):
            kind = role(machine, part, i, element)
            for face in element['faces'].values():
                x, y, X, Y = (v * n / 16 for v, n in zip(face['uv'], size * 2))
                masks[kind].update(
                    (a, b)
                    for a in range(math.floor(min(x, X) + 1e-5), math.ceil(max(x, X) - 1e-5))
                    for b in range(math.floor(min(y, Y) + 1e-5), math.ceil(max(y, Y) - 1e-5))
                )
    if masks['copper'] & masks['gold']:
        raise ValueError(f'{machine}: conflicting copper/gold port UVs')
    # A few hidden ends of the old distiller shafts sample shared steel UVs.
    # Retain those pixels rather than recolor unrelated structure. All exterior
    # flanges and the four visible longitudinal faces remain material-specific.
    return {r: masks[r] - masks['other'] for r in PALETTES}, masks['other']


def decode_png(data, allow_rgb=False):
    chunks = list(png_chunks(data))
    width, height, depth, color, compression, filtering, interlace = struct.unpack('>IIBBBBB', chunks[0][1])
    if (depth, compression, filtering, interlace) != (8, 0, 0, 0) or color not in ((2, 6) if allow_rgb else (6,)):
        raise ValueError('expected non-interlaced RGB(A)8 atlas')
    channels = 3 if color == 2 else 4
    raw = zlib.decompress(b''.join(content for kind, content in chunks if kind == b'IDAT'))
    stride = width * channels
    if len(raw) != height * (stride + 1):
        raise ValueError('invalid atlas scanline data')
    rows = []
    previous = bytes(stride)
    for offset in range(0, len(raw), stride + 1):
        method = raw[offset]
        row = bytearray(raw[offset + 1:offset + 1 + stride])
        if method not in range(5):
            raise ValueError('unknown PNG scanline filter')
        if method:
            for index, value in enumerate(row):
                left = row[index - channels] if index >= channels else 0
                above = previous[index]
                diagonal = previous[index - channels] if index >= channels else 0
                if method == 4:
                    p = left + above - diagonal
                    addend = min((left, above, diagonal), key=lambda v: abs(p - v))
                else:
                    addend = (0, left, above, (left + above) // 2)[method]
                row[index] = (value + addend) & 255
        rows.append(row)
        previous = row
    return (width, height), rows, chunks


def encode_png(rows, chunks):
    raw = zlib.compress(b''.join(b'\0' + row for row in rows), 9)
    result = [b'\x89PNG\r\n\x1a\n']
    replaced = False
    for kind, content in chunks:
        if kind == b'IDAT':
            if replaced:
                continue
            content = raw
            replaced = True
        result.append(png_chunk(kind, content))
    return b''.join(result)


def pixel(rows, point):
    x, y = point
    return tuple(rows[y][x*4:x*4+4])


def brightness(p):
    return sum(p[:3]) / 3


def colored(p, palette):
    # The chosen palette plus a common brightness offset preserves scuffs,
    # bolts and the metal's face-direction shading at pixel resolution.
    return max(p[i]-palette[i] for i in range(3)) - min(p[i]-palette[i] for i in range(3)) <= 1


def recolor(rows, mask, palette):
    material = [point for point in mask if (p := pixel(rows, point))[3] and brightness(p) >= DARK_THRESHOLD]
    if not material:
        raise ValueError('port mask contains no visible metal')
    if all(colored(pixel(rows, p), palette) for p in material):
        return 0
    anchor = median(brightness(pixel(rows, p)) for p in material)
    count = 0
    for x, y in material:
        original = pixel(rows, (x, y))
        # Avoid clipping that would flatten the darkest/highest highlights.
        shade = max(-min(palette), min(255-max(palette), round(brightness(original)-anchor)))
        rgb = tuple(c + shade for c in palette)
        if rgb != original[:3]:
            rows[y][x*4:x*4+3] = bytes(rgb)
            count += 1
    return count


def recolor_machine(machine, assets=ASSETS):
    path = atlas_path(machine, assets)
    size, rows, chunks = decode_png(path.read_bytes())
    masks, _ = get_masks(machine, size, assets)
    changed = {r: recolor(rows, masks[r], palette) for r, palette in PALETTES.items()}
    if any(changed.values()):
        path.write_bytes(encode_png(rows, chunks))
    return changed


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('machine', nargs='*', choices=MACHINES)
    args = parser.parse_args()
    for machine in args.machine or MACHINES:
        print(machine, recolor_machine(machine))
