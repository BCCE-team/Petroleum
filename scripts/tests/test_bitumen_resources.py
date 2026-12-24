"""Check the bitumen rendering resources after each target's source layers merge."""
import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import materialize, registry


class BitumenResourcesTest(unittest.TestCase):
    def test_world_and_bucket_resources_on_all_targets(self):
        for target in registry():
            with self.subTest(target=target), tempfile.TemporaryDirectory() as work:
                assets = materialize(target, Path(work) / "effective") / "src/main/resources/assets"
                petroleum = assets / "buildcraftpetroleum"

                def read(path):
                    return json.loads(path.read_text(encoding="utf-8"))

                if target.endswith("-fabric"):
                    client = read(assets.parent / "fabric.mod.json")["entrypoints"]["client"]
                    self.assertIn("buildcraft.petroleum.PetroleumFabricClient", client)
                    self.assertIn("buildcraft.petroleum.DistillerPreviewEntrypoint", client)
                    self.assertEqual(len(client), len(set(client)))
                    client_source = assets.parent.parent / "java" / ("buildcraft.petroleum.PetroleumFabricClient".replace(".", "/") + ".java")
                    self.assertTrue(client_source.is_file())
                    self.assertIn("Bitumen.STILL_SPRITE", client_source.read_text(encoding="utf-8"))

                fluids = ("blocks/fluids/bitumen/still", "blocks/fluids/bitumen/flow")
                sources = read(assets / "minecraft/atlases/blocks.json")["sources"]
                for sprite in fluids:
                    texture = petroleum / "textures" / f"{sprite}.png"
                    self.assertTrue(texture.read_bytes().startswith(b"\x89PNG\r\n\x1a\n"))
                    self.assertIn("animation", read(texture.with_suffix(".png.mcmeta")))
                    self.assertIn({"type": "minecraft:single", "resource": f"buildcraftpetroleum:{sprite}"}, sources)

                blockstate = read(petroleum / "blockstates/bitumen.json")
                self.assertEqual(blockstate["variants"][""]["model"], "buildcraftpetroleum:block/bitumen")
                block = read(petroleum / "models/block/bitumen.json")
                self.assertEqual(block["textures"]["particle"], f"buildcraftpetroleum:{fluids[0]}")

                model_path = "buildcraftpetroleum:item/bitumen_bucket"
                bucket = read(petroleum / "models/item/bitumen_bucket.json")
                overlay = bucket["textures"]["layer1"].removeprefix("buildcraftpetroleum:")
                self.assertTrue((petroleum / "textures" / f"{overlay}.png").read_bytes().startswith(b"\x89PNG"))
                version = tuple(int(part) for part in target.split("-")[0].split("."))
                if version >= (1, 21, 4):
                    self.assertEqual(read(petroleum / "items/bitumen_bucket.json")["model"]["model"], model_path)
                self.assertIn("Cool", read(petroleum / "lang/en_us.json")["item.buildcraftpetroleum.bitumen_bucket"])
