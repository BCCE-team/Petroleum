"""Generate plastic models, loot and dyed palettes from the shared block textures."""
import json
from itertools import product
import struct
import zlib
from pathlib import Path

NAMESPACE = "buildcraftpetroleum"
MATERIALS = ("transparent_plastic", "corrugated_transparent_plastic", "lightweight_plastic",
             "packed_plastic", "obsidian_plastic")
DYES = dict(zip(
    ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray",
     "cyan", "purple", "blue", "brown", "green", "red", "black"),
    (0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
     0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21),
))
SHAPES = ("", "_slab", "_stairs", "_pane")
FACE_EDGES = {
    "down": ("west", "east", "south", "north"),
    "up": ("west", "east", "north", "south"),
    "north": ("east", "west", "up", "down"),
    "south": ("west", "east", "up", "down"),
    "west": ("north", "south", "up", "down"),
    "east": ("south", "north", "up", "down"),
}


def variants():
    for material in MATERIALS:
        for shape in SHAPES if material in MATERIALS[:2] else SHAPES[:3]:
            for color in (None, *DYES):
                base = f"{color}_{material}" if color else material
                yield material, shape, color, base, base + shape


def colored_palette(png, rgb, translucent, *, brightness=1.0):
    colors = ((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255)
    if not translucent and max(colors) - min(colors) >= 16:
        shade_weight, dye_shade_scale, dye_offset = 0.08, 320, 0.22
    else:
        shade_weight, dye_shade_scale = 0.42, 440
        dye_offset = 0.39 if translucent else 0.18
    chunks = [png[:8]]
    palette_found = False
    for kind, content in png_chunks(png):
        if kind == b"PLTE":
            content = bytes(
                min(255, round(brightness * (shade * (shade_weight + component / dye_shade_scale)
                                             + component * dye_offset)))
                for shade, component in zip(content, colors * (len(content) // 3))
            )
            palette_found = True
        elif translucent and kind == b"tRNS":
            fill_min, fill_cutoff = 72, 96
            content = bytes(
                fill_min + alpha * (fill_cutoff - fill_min) // fill_cutoff if 0 < alpha < fill_cutoff else alpha
                for alpha in content
            )
        chunks.append(png_chunk(kind, content))
    if not palette_found:
        raise ValueError("plastic base textures must be indexed PNGs")
    return b"".join(chunks)


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, separators=(",", ":")) + "\n", encoding="utf-8")


def ref(block):
    return f"{NAMESPACE}:block/{block}"


def png_chunks(png):
    offset = 8
    while offset + 12 <= len(png):
        size, kind = struct.unpack_from(">I4s", png, offset)
        yield kind, png[offset + 8:offset + 8 + size]
        offset += size + 12


def png_chunk(kind, content):
    return struct.pack(">I4s", len(content), kind) + content + struct.pack(">I", zlib.crc32(kind + content))


def indexed_tile(chunks):
    width, height, depth, color, compression, filtering, interlace = struct.unpack(">IIBBBBB", chunks[b"IHDR"])
    if (width, height, color, compression, filtering, interlace) != (16, 16, 3, 0, 0, 0) or depth not in (1, 2, 4, 8):
        raise ValueError("glass connection textures require a non-interlaced indexed 16x16 PNG")
    stride = width * depth // 8
    raw = zlib.decompress(chunks[b"IDAT"])
    if len(raw) != height * (stride + 1):
        raise ValueError("invalid glass texture scanline data")
    previous = bytes(stride)
    pixels = []
    for offset in range(0, len(raw), stride + 1):
        method = raw[offset]
        if method > 4:
            raise ValueError("unknown PNG scanline filter")
        row = bytearray(raw[offset + 1:offset + 1 + stride])
        for index, value in enumerate(row):
            left = row[index - 1] if index else 0
            above = previous[index]
            diagonal = previous[index - 1] if index else 0
            if method == 4:
                prediction = left + above - diagonal
                addend = min((left, above, diagonal), key=lambda sample: abs(prediction - sample))
            else:
                addend = (0, left, above, (left + above) // 2)[method]
            row[index] = (value + addend) & 255
        previous = row
        pixels.append(bytes((value >> shift) & ((1 << depth) - 1) for value in row
                            for shift in range(8 - depth, -1, -depth)))
    return pixels


def pane_item_texture(original):
    """Expand the indexed block palette losslessly to an independent RGBA item sprite.

    On separate-atlas versions this guarantees the generated pane uses the item
    atlas rather than the block-model render layer. Do not edit the world sprite.
    """
    chunks = {}
    for kind, content in png_chunks(original):
        chunks[kind] = chunks.get(kind, b"") + content
    palette = chunks[b"PLTE"]
    alpha = chunks.get(b"tRNS", b"")
    rgba = [palette[i:i + 3] + bytes([alpha[i // 3] if i // 3 < len(alpha) else 255])
            for i in range(0, len(palette), 3)]
    rows = indexed_tile(chunks)
    scanlines = b"".join(b"\0" + b"".join(rgba[index] for index in row) for row in rows)
    header = struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0)
    return (original[:8] + png_chunk(b"IHDR", header)
            + png_chunk(b"IDAT", zlib.compress(scanlines)) + png_chunk(b"IEND", b""))


def glass_edge_tiles(original, corrugated):
    chunks = {}
    for kind, content in png_chunks(original):
        chunks[kind] = chunks.get(kind, b"") + content
    pixels = indexed_tile(chunks)
    header = struct.pack(">IIBBBBB", 16, 16, 8, 3, 0, 0, 0)
    prefix = original[:8] + png_chunk(b"IHDR", header) + png_chunk(b"PLTE", chunks[b"PLTE"])
    if b"tRNS" in chunks:
        prefix += png_chunk(b"tRNS", chunks[b"tRNS"])
    for mask in range(1, 16):
        tile = joined_tile(pixels, mask, corrugated)
        scanlines = b"".join(b"\0" + row for row in tile)
        yield mask, prefix + png_chunk(b"IDAT", zlib.compress(scanlines)) + png_chunk(b"IEND", b"")


def joined_tile(pixels, mask, corrugated):
    left, right = (4, 11) if corrugated else (2, 13)
    top, bottom = (1, 14) if corrugated else (2, 13)
    columns = [left if mask & 1 else 0, *range(1, 15), right if mask & 2 else 15]
    rows = [top if mask & 4 else 0, *range(1, 15), bottom if mask & 8 else 15]
    result = [bytearray(pixels[row][col] for col in columns) for row in rows]
    if not corrugated:
        background = pixels[8][8]
        for row, vertical in ((1, 4), (14, 8)):
            for col, horizontal in ((1, 1), (14, 2)):
                if mask & (vertical | horizontal):
                    result[row][col] = background
        for row, strip in enumerate(result):
            for col in range(16):
                border = (col == 0) | ((col == 15) << 1) | ((row == 0) << 2) | ((row == 15) << 3)
                if border and not border & ~mask:
                    strip[col] = background
    return [bytes(row) for row in result]


def glass_surface_atlas(original, corrugated):
    chunks = {}
    for kind, content in png_chunks(original):
        chunks[kind] = chunks.get(kind, b"") + content
    pixels = indexed_tile(chunks)
    joined = [joined_tile(pixels, mask, corrugated) for mask in range(16)]
    atlas = [bytearray(128) for _ in range(128)]
    for quadrant in range(4):
        high_u, high_v = quadrant & 1, quadrant >> 1
        exterior = (2 if high_u else 1) | (8 if high_v else 4)
        for frame in range(16):
            source = joined[exterior & ~frame]
            columns = list(range(8 * high_u, 8 * high_u + 8))
            rows = list(range(8 * high_v, 8 * high_v + 8))
            if high_u and frame & 1:
                columns[:2] = [0, 1]
            if not high_u and frame & 2:
                columns[-2:] = [14, 15]
            depth = 1 if corrugated else 2
            if high_v and frame & 4:
                rows[:depth] = range(depth)
            if not high_v and frame & 8:
                rows[-depth:] = range(16 - depth, 16)
            tile = 16 * quadrant + frame
            origin_u, origin_v = 16 * (tile % 8), 16 * (tile // 8)
            for row in range(16):
                source_row = source[rows[min(7, max(0, row - 4))]]
                atlas[origin_v + row][origin_u:origin_u + 16] = bytes(
                    source_row[columns[min(7, max(0, col - 4))]] for col in range(16))
    header = struct.pack(">IIBBBBB", 128, 128, 8, 3, 0, 0, 0)
    scanlines = b"".join(b"\0" + row for row in atlas)
    return (original[:8] + png_chunk(b"IHDR", header) + png_chunk(b"PLTE", chunks[b"PLTE"])
            + png_chunk(b"tRNS", chunks[b"tRNS"]) + png_chunk(b"IDAT", zlib.compress(scanlines))
            + png_chunk(b"IEND", b""))


# Treat the inward-facing side as a thin shell: a small inset keeps the two
# translucent windings out of the same depth plane, and both remain in the
# outward culling group. Neither face introduces a second coplanar surface
# at joints. Use consistent flat lighting on both sides.
GLASS_INSET = 1 / 64  # model units (1/1024 block).
OPPOSITE = {"down": "up", "up": "down", "north": "south", "south": "north", "west": "east", "east": "west"}
AXIS = {"down": 1, "up": 1, "north": 2, "south": 2, "west": 0, "east": 0}
POSITIVE = {"up", "south", "east"}


def face_uv(lo, hi, face):
    x, y, z = lo
    X, Y, Z = hi
    return {"down": [x, 16-Z, X, 16-z], "up": [x, z, X, Z],
            "north": [16-X, 16-Y, 16-x, 16-y], "south": [x, 16-Y, X, 16-y],
            "west": [z, 16-Y, Z, 16-y], "east": [16-Z, 16-Y, 16-z, 16-y]}[face]


def double_sided(elements):
    result = [{**element, "shade": False} for element in elements]
    for element in elements:
        for face, original in element["faces"].items():
            lo, hi = element["from"][:], element["to"][:]
            a = AXIS[face]
            lo[a] = hi[a] = hi[a] if face in POSITIVE else lo[a]
            uv = original.get("uv", face_uv(lo, hi, face))[:]
            # Opposite face mirrors U on a vertical plane, V on a horizontal plane.
            if a == 1:
                uv[1], uv[3] = uv[3], uv[1]
            else:
                uv[0], uv[2] = uv[2], uv[0]
            reverse = {**original, "uv": uv}
            # Displace only the inward face. The visible exterior geometry,
            # texture coordinates and original cullface remain unchanged.
            lo[a] = hi[a] = lo[a] + (-GLASS_INSET if face in POSITIVE else GLASS_INSET)
            result.append({"from": lo, "to": hi, "shade": False, "faces": {OPPOSITE[face]: reverse}})
    return result


def plastic_shell(form):
    # Match Minecraft's unrotated slabs and stair shapes; draw only the surface
    # of the union. An upper stair must not show the buried half of the tread.
    cells = {c for c in product(range(2), repeat=3) if
             (form == "cube" or
              form == "slab" and c[1] == 0 or
              form == "slab_top" and c[1] == 1 or
              form in ("stairs", "inner_stairs", "outer_stairs") and
              (c[1] == 0 or (c[0] == 1 and (form != "outer_stairs" or c[2] == 1))
               or (form == "inner_stairs" and c[2] == 1)))}
    elements = []
    for cell in sorted(cells):
        lo = [8*v for v in cell]
        hi = [v+8 for v in lo]
        faces = {}
        for face, a in AXIS.items():
            neighbor = list(cell)
            neighbor[a] += 1 if face in POSITIVE else -1
            if tuple(neighbor) in cells:
                continue
            at_boundary = neighbor[a] not in (0, 1)
            tex = "#bottom" if face == "down" else "#top" if face == "up" else "#side"
            faces[face] = {"texture": tex, "uv": face_uv(lo, hi, face),
                           **({"cullface": face} if at_boundary else {})}
        if faces:
            elements.append({"from": lo, "to": hi, "faces": faces})
    return double_sided(elements)


def connected_glass_states(base, corrugated, textures, sprite, block_model):
    for mask, texture in glass_edge_tiles((textures / f"{base}.png").read_bytes(), corrugated):
        (textures / f"{base}_joined_{mask}.png").write_bytes(texture)

    parts = []
    for face, edges in FACE_EDGES.items():
        for mask in range(16):
            model = f"{base}_joined_{face}_{mask}"
            conditions = {edge: str(bool(mask & (1 << index))).lower() for index, edge in enumerate(edges)}
            parts.append({"when": conditions, "apply": {"model": ref(model)}})
            texture_name = f"{base}_joined_{mask}" if mask else base
            box = {"from": [0, 0, 0], "to": [16, 16, 16],
                   "faces": {face: {"texture": "#face", "cullface": face}}}
            block_model(model, "block", elements=double_sided([box]), ambientocclusion=False, optional_shell=True, face=sprite(texture_name), particle=sprite(base))
    return {"multipart": parts}


def stairs_states(block):
    states = {}
    for facing, base_angle in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                form = "" if shape == "straight" else "_" + shape.split("_")[0]
                angle = (base_angle - 90 * shape.endswith("left") + 90 * (half == "top" and form != "")) % 360
                variant = {"model": ref(block + form)}
                if half == "top":
                    variant["x"] = 180
                if angle:
                    variant["y"] = angle
                if angle or half == "top":
                    variant["uvlock"] = True
                states[f"facing={facing},half={half},shape={shape}"] = variant
    return {"variants": states}


def pane_box(part):
    post = [[7, 0, 7], [9, 16, 9]]

    def face(uv, texture, cull=None):
        return {"uv": uv, "texture": "#" + texture, **({"cullface": cull} if cull else {})}

    if part in ("noside", "noside_alt"):
        side, uv = ("north", [9, 0, 7, 16]) if part == "noside" else ("east", [7, 0, 9, 16])
        return {"from": post[0], "to": post[1], "faces": {side: face(uv, "pane")}}

    cap_uv = [7, 7, 9, 9] if part == "post" else [7, 0, 9, 7]
    faces = {direction: face(cap_uv, "edge", direction) for direction in ("up", "down")}
    if part == "post":
        bounds = post
    else:
        north = part == "side"
        bounds = [[7, 0, 0], [9, 16, 7]] if north else [[7, 0, 9], [9, 16, 16]]
        end = "north" if north else "south"
        faces[end] = face([7, 0, 9, 16], "edge", end)
        faces["west"] = face([16, 0, 9, 16] if north else [7, 0, 0, 16], "pane")
        faces["east"] = face([9, 0, 16, 16] if north else [0, 0, 7, 16], "pane")
    return {"from": bounds[0], "to": bounds[1], "faces": faces}


def pane_states(base, block, sprite, block_model):
    def add_model(part, mask):
        name = f"{block}_{part}_{mask}"
        if name not in generated:
            pane = base if not mask else f"{base}_joined_{mask}"
            block_model(name, "block", elements=double_sided([pane_box(part)]), ambientocclusion=False, optional_shell=True,
                        pane=sprite(pane), edge=sprite(base + "_edge"), particle=sprite(base))
            generated.add(name)
        return name

    generated = set()
    parts = [{"apply": {"model": ref(add_model("post", 0))}}]
    directions = ("north", "east", "south", "west")
    connects = (("side", 0), ("side", 90), ("side_alt", 0), ("side_alt", 90))
    ends = (("noside", 0), ("noside_alt", 0), ("noside_alt", 90), ("noside", 270))
    for connected, sides in (("true", connects), ("false", ends)):
        for direction, (part, angle) in zip(directions, sides):
            for up in (False, True):
                for down in (False, True):
                    for joined in ((False, True) if connected == "true" else (False,)):
                        mask = (2 if part == "side" else 1) * joined + 4 * up + 8 * down
                        when = {direction: connected, "joined_up": str(up).lower(), "joined_down": str(down).lower()}
                        if connected == "true":
                            when["joined_" + direction] = str(joined).lower()
                        model = ref(add_model(part, mask))
                        parts.append({"when": when, "apply": {"model": model, **({"y": angle} if angle else {})}})
    return {"multipart": parts}


def loot(block, shape, translucent, silk, new_schema):
    name = f"{NAMESPACE}:{block}"
    entry = {"type": "minecraft:item", "name": name}
    conditions = {}
    if translucent:
        key = "condition" if new_schema else "conditions"
        conditions[key] = silk[key]
    if shape == "_slab":
        if new_schema:
            entry["modifier"] = [
                {"type": "minecraft:set_count", "count": 2,
                 "condition": {"type": "minecraft:match_block", "blocks": name, "state": {"type": "double"}}},
                {"type": "minecraft:explosion_decay"},
            ]
        else:
            entry["functions"] = [
                {"function": "minecraft:set_count", "count": 2,
                 "conditions": [{"condition": "minecraft:block_state_property", "block": name,
                                 "properties": {"type": "double"}}]},
                {"function": "minecraft:explosion_decay"},
            ]
    elif not translucent:
        conditions = ({"condition": {"type": "minecraft:survives_explosion"}} if new_schema else
                      {"conditions": [{"condition": "minecraft:survives_explosion"}]})
    return {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entry], **conditions}]}


def generate(resources: Path, row):
    family = row["source.family"]
    old = family == "old"
    new_schema = family == "26.X" and int(row["deps.minecraft"].split(".")[1]) >= 3
    assets = resources / "assets" / NAMESPACE
    textures = assets / "textures/block"
    data = resources / "data" / NAMESPACE / ("loot_tables" if old else "loot_table") / "blocks"
    asphalt = json.loads((data / "asphalt.json").read_text(encoding="utf-8"))
    silk = asphalt["pools"][0]["entries"][0]["children"][0]
    tags = {"mineable/axe": [], "mineable/pickaxe": [], "needs_diamond_tool": []}

    for material, shape, color, base, block in variants():
        transparent = material in MATERIALS[:2]
        if color and shape in ("", "_pane"):
            suffix = "_edge" if shape == "_pane" else ""
            (textures / (base + suffix + ".png")).write_bytes(colored_palette(
                (textures / (material + suffix + ".png")).read_bytes(), DYES[color], transparent,
                brightness=1.8 if material == "obsidian_plastic" else 1.0))

        def sprite(name):
            return {"force_translucent": True, "sprite": ref(name)} if transparent and family == "26.X" else ref(name)

        def block_model(name, parent, *, elements=None, ambientocclusion=None, optional_shell=False, single_parent=None, **mapping):
            model = {"parent": f"minecraft:block/{parent}", "textures": mapping}
            if elements is not None:
                model["elements"] = elements
            if ambientocclusion is not None:
                model["ambientocclusion"] = ambientocclusion
            if transparent and family != "26.X" and row["source.platform"] != "fabric":
                model["render_type"] = "minecraft:translucent"
            if optional_shell:
                # Keep the normal world model cheap and the enhanced shell in
                # a separate resource directory, not in the vanilla bake list.
                write(assets / "petroleum_double_sided/models/block" / f"{name}.json", model)
                model["elements"] = [
                    {k: v for k, v in e.items() if k != "shade"}
                    for e in elements if all(lo != hi for lo, hi in zip(e["from"], e["to"]))
                ]
                # Panes had flat ambient lighting before the two-sided feature.
                if shape != "_pane":
                    model.pop("ambientocclusion", None)
                if single_parent:
                    model["parent"] = f"minecraft:block/{single_parent}"
                    model.pop("elements")
                    if single_parent == "cube_all":
                        model["textures"] = {"all": mapping["side"]}
            write(assets / "models/block" / f"{name}.json", model)

        texture = sprite(base)
        if shape == "":
            if transparent and row["source.platform"] == "forge":
                (textures / f"{base}_surface.png").write_bytes(glass_surface_atlas(
                    (textures / f"{base}.png").read_bytes(), material == MATERIALS[1]))
                block_model(f"{base}_surface", "block", particle=sprite(f"{base}_surface"))
            state = (connected_glass_states(base, material == MATERIALS[1], textures, sprite, block_model)
                     if transparent else {"variants": {"": {"model": ref(block)}}})
            block_model(block, "cube_all", all=texture)
            if transparent:
                block_model(base + "_world", "block", elements=plastic_shell("cube"), ambientocclusion=False, optional_shell=True, single_parent="cube_all",
                            bottom=texture, top=texture, side=texture, particle=texture)
        elif shape == "_slab":
            state = {"variants": {f"type={kind}": {"model": ref(name + ("_world" if transparent else ""))} for kind, name in
                                  (("bottom", block), ("top", block + "_top"), ("double", base))}}
            for suffix, model in (("", "slab"), ("_top", "slab_top")):
                block_model(block + suffix, model, bottom=texture, top=texture, side=texture)
                if transparent:
                    block_model(block + suffix + "_world", "block", elements=plastic_shell(model), ambientocclusion=False, optional_shell=True, single_parent=model,
                                bottom=texture, top=texture, side=texture, particle=texture)
        elif shape == "_stairs":
            state = stairs_states(block)
            if transparent:
                for item in state["variants"].values():
                    item["model"] += "_world"
            for suffix, model in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
                block_model(block + suffix, model, bottom=texture, top=texture, side=texture)
                if transparent:
                    block_model(block + suffix + "_world", "block", elements=plastic_shell(model), ambientocclusion=False, optional_shell=True, single_parent=model,
                                bottom=texture, top=texture, side=texture, particle=texture)
        else:
            state = pane_states(base, block, sprite, block_model)
        write(assets / "blockstates" / f"{block}.json", state)
        if shape == "_pane":
            # The inventory/hand icon is a separate item model, so it must also
            # declare the translucent render group and must not sample the block atlas
            # on versions where the item and block atlases are separate.
            item_textures = assets / "textures/item"
            item_textures.mkdir(parents=True, exist_ok=True)
            (item_textures / f"{block}.png").write_bytes(pane_item_texture((textures / f"{base}.png").read_bytes()))
            item_sprite = f"{NAMESPACE}:item/{block}"
            if family == "26.X":
                item_sprite = {"force_translucent": True, "sprite": item_sprite}
            item = {"parent": "minecraft:item/generated", "textures": {"layer0": item_sprite}}
            if family != "26.X" and row["source.platform"] != "fabric":
                item["render_type"] = "minecraft:translucent"
        else:
            item = {"parent": ref(block)}
        write(assets / "models/item" / f"{block}.json", item)
        if not old and row["deps.minecraft"] != "1.21.1":
            item_model = f"{NAMESPACE}:item/{block}" if shape == "_pane" else ref(block)
            write(assets / "items" / f"{block}.json", {"model": {"type": "minecraft:model", "model": item_model}})
        write(data / f"{block}.json", loot(block, shape, transparent, silk, new_schema))
        tag = "mineable/axe" if material == "lightweight_plastic" else "mineable/pickaxe"
        if not transparent:
            tags[tag].append(f"{NAMESPACE}:{block}")
        if material == "obsidian_plastic":
            tags["needs_diamond_tool"].append(f"{NAMESPACE}:{block}")

    if row["source.platform"] == "fabric" and (old or row["deps.minecraft"] == "1.21.1"):
        config_name = "buildcraftpetroleum.pane_item.mixins.json"
        write(resources / config_name, {
            "required": True, "minVersion": "0.8", "package": "buildcraft.petroleum.mixin",
            "compatibilityLevel": f"JAVA_{row['java.version']}",
            "client": ["PaneItemRenderTypeMixin"], "injectors": {"defaultRequire": 1},
        })
        descriptor = resources / "fabric.mod.json"
        metadata = json.loads(descriptor.read_text(encoding="utf-8"))
        metadata.setdefault("mixins", []).append(config_name)
        write(descriptor, metadata)

    for tag, values in tags.items():
        tag_path = resources / "data/minecraft/tags" / ("blocks" if old else "block") / f"{tag}.json"
        payload = json.loads(tag_path.read_text(encoding="utf-8")) if tag_path.exists() else {"replace": False, "values": []}
        payload["values"].extend(values)
        write(tag_path, payload)
