"""Check generated plastic blocks, dye palettes and loot across source families."""
import json
import struct
import sys
import tempfile
import unittest
import zlib
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import materialize, registry
from plastic_resources import (DYES, FACE_EDGES, MATERIALS, colored_palette, glass_edge_tiles,
                               glass_surface_atlas, indexed_tile, variants)


class PlasticResourcesTest(unittest.TestCase):
    def test_connected_tiles_preserve_every_unjoined_edge(self):
        textures = Path(__file__).resolve().parents[2] / 'source-shared/src/main/resources/assets/buildcraftpetroleum/textures/block'
        for material in MATERIALS[:2]:
            original = (textures / f"{material}.png").read_bytes()
            chunks = self.png_chunks(original)
            source = indexed_tile(chunks)
            for mask, texture in glass_edge_tiles(original, material == MATERIALS[1]):
                with self.subTest(material=material, mask=mask):
                    modified = self.png_chunks(texture)
                    self.assertEqual(modified[b"tRNS"], chunks[b"tRNS"])
                    self.assertEqual(modified[b"PLTE"], chunks[b"PLTE"])
                    result = indexed_tile(modified)
                    for row in range(16):
                        for col in range(16):
                            edge = (col == 0) | ((col == 15) << 1) | ((row == 0) << 2) | ((row == 15) << 3)
                            corner = 0
                            if material == MATERIALS[0] and row in (1, 14) and col in (1, 14):
                                corner = (1 if col == 1 else 2) | (4 if row == 1 else 8)
                            if corner & mask:
                                self.assertEqual(result[row][col], source[8][8])
                            elif not edge & mask:
                                self.assertEqual(result[row][col], source[row][col])
                            elif material == MATERIALS[0] and not edge & ~mask:
                                self.assertEqual(result[row][col], source[8][8])
                    self.assertNotEqual(result, source)

    def test_painting_strengthens_transparent_fill_without_changing_details(self):
        textures = Path(__file__).resolve().parents[2] / 'source-shared/src/main/resources/assets/buildcraftpetroleum/textures/block'
        for material in MATERIALS[:2]:
            for suffix in ("", "_edge"):
                with self.subTest(material=material, suffix=suffix):
                    texture = (textures / f"{material}{suffix}.png").read_bytes()
                    chunks = self.png_chunks(texture)
                    alpha = chunks[b"tRNS"]
                    self.assertTrue(alpha)
                    self.assertLess(min(alpha), 255)
                    self.assertGreater(max(alpha), 0)
                    for dye in DYES.values():
                        painted = self.png_chunks(colored_palette(texture, dye, True))
                        self.assertNotEqual(chunks[b"PLTE"], painted[b"PLTE"])
                        painted_alpha = painted[b"tRNS"]
                        if suffix:
                            self.assertEqual(painted_alpha, alpha)
                        else:
                            self.assertEqual(len(painted_alpha), len(alpha))
                            self.assertTrue(all(72 <= value < min(alpha[2:]) for value in painted_alpha[:2]))
                            self.assertEqual(painted_alpha[2:], alpha[2:])
                        self.assertEqual(chunks[b"IDAT"], painted[b"IDAT"])

    def test_opaque_paint_keeps_dye_saturation_and_texture_detail(self):
        textures = Path(__file__).resolve().parents[2] / 'source-shared/src/main/resources/assets/buildcraftpetroleum/textures/block'
        for material in MATERIALS[2:]:
            texture = (textures / f"{material}.png").read_bytes()
            original = self.png_chunks(texture)
            for color in ("orange", "lime", "purple", "blue", "red"):
                with self.subTest(material=material, color=color):
                    dye = DYES[color].to_bytes(3, "big")
                    dye_saturation = (max(dye) - min(dye)) / max(dye)
                    painted = self.png_chunks(colored_palette(texture, DYES[color], False))
                    self.assertEqual(painted[b"IDAT"], original[b"IDAT"])
                    palette = painted[b"PLTE"]
                    shades = {palette[offset:offset + 3] for offset in range(0, len(palette), 3)}
                    self.assertEqual(len(shades), len(original[b"PLTE"]) // 3)
                    for shade in shades:
                        saturation = (max(shade) - min(shade)) / max(shade)
                        self.assertGreaterEqual(saturation, 0.75 * dye_saturation)

    def test_surface_atlas_preserves_full_tiles_and_frames_half_height(self):
        textures = Path(__file__).resolve().parents[2] / 'source-shared/src/main/resources/assets/buildcraftpetroleum/textures/block'
        for material in MATERIALS[:2]:
            corrugated = material == MATERIALS[1]
            original = (textures / f"{material}.png").read_bytes()
            original_chunks = self.png_chunks(original)
            atlas = self.png_chunks(glass_surface_atlas(original, corrugated))
            self.assertEqual(atlas[b"PLTE"], original_chunks[b"PLTE"])
            self.assertEqual(atlas[b"tRNS"], original_chunks[b"tRNS"])
            stride = 129
            image = zlib.decompress(atlas[b"IDAT"])

            def patch(quadrant, frame):
                tile = 16 * quadrant + frame
                start = stride * (16 * (tile // 8) + 4) + 16 * (tile % 8) + 5
                return [image[start + row * stride:start + row * stride + 8] for row in range(8)]

            for mask, texture in [(0, original), *glass_edge_tiles(original, corrugated)]:
                source = indexed_tile(self.png_chunks(texture))
                for quadrant in range(4):
                    offset_u, offset_v = 8 * (quadrant & 1), 8 * (quadrant >> 1)
                    exterior = (2 if offset_u else 1) | (8 if offset_v else 4)
                    self.assertEqual(patch(quadrant, exterior & ~mask),
                                     [row[offset_u:offset_u + 8] for row in source[offset_v:offset_v + 8]])

            source = indexed_tile(original_chunks)
            self.assertEqual(patch(2, 1 | 4 | 8)[0], source[0][:8])
            self.assertEqual(patch(0, 1 | 4 | 8)[-1], source[15][:8])
            self.assertEqual(patch(2, 1 | 8)[0], source[8][:8])

    @staticmethod
    def png_chunks(data):
        chunks = {}
        offset = 8
        while offset < len(data):
            length, kind = struct.unpack_from(">I4s", data, offset)
            chunks[kind] = chunks.get(kind, b"") + data[offset + 8:offset + 8 + length]
            offset += length + 12
        return chunks

    def test_complete_dye_sets_and_no_recipes(self):
        samples = ("1.19.2-forge", "1.21.1-fabric", "1.21.11-neoforge", "26.1.2-fabric", "26.4.1-neoforge")
        for target in samples:
            with self.subTest(target=target), tempfile.TemporaryDirectory() as work:
                row = registry()[target]
                resources = materialize(target, Path(work) / "effective") / "src/main/resources"
                assets = resources / "assets/buildcraftpetroleum"
                data = resources / "data/buildcraftpetroleum"
                old = row["source.family"] == "old"
                lang = self.read(assets / "lang/en_us.json")
                self.check_glass_models(assets)
                self.check_pane_models(assets)
                pickaxe = self.read(resources / "data/minecraft/tags" / ("blocks" if old else "block") / "mineable/pickaxe.json")
                block_ids = set()
                for material, shape, color, base, block in variants():
                    block_ids.add(block)
                    self.assertIn(f"block.buildcraftpetroleum.{block}", lang)
                    self.assertTrue((assets / f"models/item/{block}.json").is_file())
                    if not old and row["deps.minecraft"] != "1.21.1":
                        self.assertTrue((assets / f"items/{block}.json").is_file())
                    self.assertFalse((data / ("recipes" if old else "recipe") / f"{block}.json").exists())
                    state = self.read(assets / f"blockstates/{block}.json")
                    if shape == "_stairs":
                        self.assertEqual(len(state["variants"]), 40)
                    if shape == "_pane":
                        self.assertEqual(len(state["multipart"]), 49)
                    if shape == "_slab":
                        self.assertEqual(state["variants"]["type=double"]["model"], f"buildcraftpetroleum:block/{base}" + ("_world" if material in MATERIALS[:2] else ""))
                    if shape == "":
                        texture = (assets / f"textures/block/{base}.png").read_bytes()
                        self.assertEqual(struct.unpack_from(">IIBB", texture, 16)[0:2], (16, 16))
                        if row["source.platform"] == "forge" and material in MATERIALS[:2]:
                            surface = (assets / f"textures/block/{base}_surface.png").read_bytes()
                            self.assertEqual(struct.unpack_from(">II", surface, 16), (128, 128))
                            self.assertEqual(self.png_chunks(surface)[b"PLTE"], self.png_chunks(texture)[b"PLTE"])
                            self.assertEqual(self.png_chunks(surface)[b"tRNS"], self.png_chunks(texture)[b"tRNS"])
                            carrier = self.read(assets / f"models/block/{base}_surface.json")
                            self.assertEqual(carrier["textures"]["particle"], f"buildcraftpetroleum:block/{base}_surface")
                        if color:
                            original = (assets / f"textures/block/{material}.png").read_bytes()
                            self.assertNotEqual(texture, original)
                            if material == "obsidian_plastic":
                                standard = self.png_chunks(colored_palette(original, DYES[color], False))
                                painted = self.png_chunks(texture)
                                self.assertEqual(painted[b"IDAT"], standard[b"IDAT"])
                                self.assertTrue(all(bright >= normal * 1.5 for bright, normal in
                                                    zip(painted[b"PLTE"], standard[b"PLTE"])))
                            if material in MATERIALS[:2]:
                                alpha = self.png_chunks(texture)[b"tRNS"]
                                self.assertGreaterEqual(min(alpha), 72)
                                joined = (assets / f"textures/block/{base}_joined_15.png").read_bytes()
                                self.assertEqual(self.png_chunks(joined)[b"tRNS"], alpha)
                    pool, = self.read(data / ("loot_tables" if old else "loot_table") / f"blocks/{block}.json")["pools"]
                    entry, = pool["entries"]
                    self.assertEqual(entry["name"], f"buildcraftpetroleum:{block}")
                    if "transparent" in material:
                        self.assertIn("silk_touch", json.dumps(pool))
                    if material in ("packed_plastic", "obsidian_plastic"):
                        self.assertIn(f"buildcraftpetroleum:{block}", pickaxe["values"])
                self.assertEqual(len(block_ids), 289)
                expected_packed = {f'{prefix}packed_plastic{shape}'
                                   for prefix in ('', *(f'{color}_' for color in DYES))
                                   for shape in ('', '_slab', '_stairs')}
                self.assertSetEqual({block for block in block_ids if 'packed_plastic' in block}, expected_packed)

    def check_glass_models(self, assets):
        block = MATERIALS[0]
        state = self.read(assets / f"blockstates/{block}.json")
        parts = state["multipart"]
        faces = tuple(FACE_EDGES)
        parsed = [(part["when"], part["apply"]["model"].split("/")[-1]) for part in parts]
        self.assertEqual(len(parsed), 96)
        for connection_mask in range(64):
            neighbor = {face: str(bool(connection_mask & (1 << index))).lower() for index, face in enumerate(faces)}
            selected = [model for when, model in parsed if all(neighbor[key] == value for key, value in when.items())]
            self.assertEqual(len(selected), 6)
            self.assertSetEqual({model.split("_")[-2] for model in selected}, set(faces))
        for face in faces:
            model = self.read(assets / f"models/block/{block}_joined_{face}_0.json")
            self.assertEqual(model["elements"][0]["faces"][face]["cullface"], face)
            sprite = model["textures"]["face"]
            self.assertEqual(sprite["sprite"] if isinstance(sprite, dict) else sprite, f"buildcraftpetroleum:block/{block}")

    def check_pane_models(self, assets):
        block = MATERIALS[0] + "_pane"
        parts = self.read(assets / f"blockstates/{block}.json")["multipart"]
        properties = {name for part in parts for name in part.get("when", {})}

        def selected(*active):
            state = {key: str(key in active).lower() for key in properties}
            models = [part["apply"] for part in parts
                      if all(state[key] == value for key, value in part.get("when", {}).items())]
            self.assertEqual(len(models), 5)
            return models

        east = lambda mask: {"model": f"buildcraftpetroleum:block/{block}_side_{mask}", "y": 90}
        self.assertIn(east(0), selected("east"))
        self.assertIn(east(2), selected("east", "joined_east"))
        self.assertIn(east(14), selected("east", "joined_east", "joined_up", "joined_down"))
        self.assertIn({"model": f"buildcraftpetroleum:block/{block}_noside_4"}, selected("joined_up"))
        for part in ("post", "side", "side_alt"):
            model = self.read(assets / f"models/block/{block}_{part}_0.json")
            faces = model["elements"][0]["faces"]
            self.assertEqual(faces["up"]["cullface"], "up")
            self.assertEqual(faces["down"]["cullface"], "down")

    @staticmethod
    def read(path):
        return json.loads(path.read_text(encoding="utf-8"))
