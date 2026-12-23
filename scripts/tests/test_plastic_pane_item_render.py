"""Regression: all transparent pane item models use the translucent path, not their world model."""
import json
import struct
import sys
import tempfile
import unittest
import zlib
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import materialize, registry, layers
from plastic_resources import MATERIALS, variants, png_chunks, indexed_tile, pane_item_texture

def png_sections(data):
    chunks = {}
    for kind, body in png_chunks(data):
        chunks[kind] = chunks.get(kind, b"") + body
    return chunks

class PaneItemRenderTest(unittest.TestCase):
    def test_lossless_rgba_item_sprite(self):
        path = Path(__file__).resolve().parents[2] / "source-shared/src/main/resources/assets/buildcraftpetroleum/textures/block"
        for material in MATERIALS[:2]:
            source = (path / f"{material}.png").read_bytes()
            original = png_sections(source)
            palette = original[b"PLTE"]
            alpha = original[b"tRNS"]
            expected = bytes(c for row in indexed_tile(original) for index in row
                             for c in (*palette[index * 3:index * 3 + 3],
                                       alpha[index] if index < len(alpha) else 255))
            converted = png_sections(pane_item_texture(source))
            self.assertEqual(struct.unpack(">IIBBBBB", converted[b"IHDR"]), (16,16,8,6,0,0,0))
            scanlines = zlib.decompress(converted[b"IDAT"])
            self.assertEqual(b"".join(scanlines[i+1:i+65] for i in range(0,len(scanlines),65)), expected)
            self.assertTrue(all(0 < a < 255 for a in expected[3::4]))

    def test_all_target_pane_item_models(self):
        for target, row in registry().items():
            with self.subTest(target=target), tempfile.TemporaryDirectory() as work:
                resources = materialize(target, Path(work) / "effective") / "src/main/resources"
                assets = resources / "assets/buildcraftpetroleum"
                old = row["source.family"] == "old"
                force = row["source.family"] == "26.X"
                bridge = row["source.platform"] == "fabric" and (old or row["deps.minecraft"] == "1.21.1")
                for material, shape, color, base, block in variants():
                    if shape != "_pane": continue
                    model = json.loads((assets / f"models/item/{block}.json").read_text())
                    sprite = f"buildcraftpetroleum:item/{block}"
                    self.assertEqual(model["parent"], "minecraft:item/generated")
                    self.assertEqual(model["textures"]["layer0"],
                        {"force_translucent": True, "sprite": sprite} if force else sprite)
                    if row["source.platform"] != "fabric" and not force:
                        self.assertEqual(model["render_type"], "minecraft:translucent")
                    else:
                        self.assertNotIn("render_type", model)
                    # Compare target/color-specific item file against lossless expansion of
                    # the original generated world PNG; do not modify that world PNG.
                    block_png = (assets / f"textures/block/{base}.png").read_bytes()
                    item_png = (assets / f"textures/item/{block}.png").read_bytes()
                    self.assertEqual(item_png, pane_item_texture(block_png))
                    self.assertTrue(any(0 < a < 255 for a in png_sections(block_png)[b"tRNS"]))
                    if not old and row["deps.minecraft"] != "1.21.1":
                        definition = json.loads((assets / f"items/{block}.json").read_text())
                        self.assertEqual(definition["model"]["model"], sprite)
                cfg = resources / "buildcraftpetroleum.pane_item.mixins.json"
                self.assertEqual(cfg.exists(), bridge)
                if bridge:
                    metadata = json.loads((resources / "fabric.mod.json").read_text())
                    self.assertIn(cfg.name, metadata["mixins"])
                    self.assertEqual(json.loads(cfg.read_text())["client"], ["PaneItemRenderTypeMixin"])
                    self.assertTrue((resources.parent / "java/buildcraft/petroleum/mixin/PaneItemRenderTypeMixin.java").exists())

if __name__ == "__main__":
    unittest.main()
