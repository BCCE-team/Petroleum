"""Verify the fraction assets and translations selected by every supported target."""
import json
import struct
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import registry, layers


FRACTIONS = ("petroleum_gas", "naphtha", "kerosene_fraction", "gas_oil", "mazut", "polymer_feedstock", "ai_92", "ai_95", "ai_98", "vacuum_gas_oil", "liquid_plastic")
NAMESPACE = "buildcraftpetroleum"


def unique_object(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f"duplicate JSON key: {key}")
        result[key] = value
    return result


class FractionResourcesTest(unittest.TestCase):
    def test_assets_and_names_in_every_target(self):
        for target, row in registry().items():
            with self.subTest(target=target):
                roots = layers(target, row)

                def asset(path):
                    for layer in reversed(roots):
                        file = layer / "src/main/resources/assets" / path
                        if file.is_file():
                            return file
                    self.fail(f"missing {path}")

                def read(path):
                    return json.loads(asset(path).read_text(encoding="utf-8"), object_pairs_hook=unique_object)

                def png(path, width, height):
                    data = asset(path).read_bytes()
                    self.assertEqual(data[:8], b"\x89PNG\r\n\x1a\n")
                    self.assertEqual(struct.unpack(">II", data[16:24]), (width, height))
                    self.assertEqual(data[25], 6)  # RGBA, including transparent lighter fractions.

                ns = NAMESPACE
                lang = read(f"{ns}/lang/en_us.json")
                atlas = read("minecraft/atlases/blocks.json")["sources"]
                for fraction in FRACTIONS:
                    with self.subTest(fraction=fraction):
                        for texture, width in (("still", 16), ("flow", 32)):
                            sprite = f"blocks/fluids/{fraction}/{texture}"
                            path = f"{ns}/textures/{sprite}.png"
                            png(path, width, width * 32)
                            animation = read(path + ".mcmeta")["animation"]
                            self.assertGreater(animation["frametime"], 0)
                            if texture == "still":
                                # BCCE oil's unmodified 32-frame animation timing.
                                self.assertEqual(animation, {"frametime": 3, "interpolate": True})
                            self.assertIn({"type": "minecraft:single", "resource": f"{ns}:{sprite}"}, atlas)
                        model = read(f"{ns}/models/item/{fraction}_bucket.json")
                        overlay = model["textures"]["layer1"].removeprefix(ns + ":")
                        png(f"{ns}/textures/{overlay}.png", 16, 16)
                        self.assertEqual(read(f"{ns}/blockstates/{fraction}.json")["variants"][""]["model"],
                                         f"{ns}:block/{fraction}")
                        self.assertEqual(read(f"{ns}/models/block/{fraction}.json")["textures"]["particle"],
                                         f"{ns}:blocks/fluids/{fraction}/still")
                        version = tuple(map(int, target.split("-")[0].split(".")))
                        if version >= (1, 21, 4):
                            self.assertEqual(read(f"{ns}/items/{fraction}_bucket.json")["model"]["model"],
                                             f"{ns}:item/{fraction}_bucket")
                        for prefix, suffix in (("block", ""), ("fluid", ""), ("fluid_type", ""),
                                               ("fluid", "_flow"), ("item", "_bucket")):
                            key = (f"fluid.{ns}.flowing_{fraction}" if suffix == "_flow"
                                   else f"{prefix}.{ns}.{fraction}{suffix}")
                            self.assertTrue(lang.get(key, "").strip(), key)


if __name__ == "__main__":
    unittest.main()
