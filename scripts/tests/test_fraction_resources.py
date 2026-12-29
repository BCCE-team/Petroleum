"""Verify the fraction assets and translations selected by every supported target."""
import json
import struct
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT, registry, layers
from recolor_machine_ports import decode_png


FRACTIONS = ("petroleum_gas", "naphtha", "kerosene_fraction", "gas_oil", "mazut", "polymer_feedstock", "ai_92", "ai_95", "ai_98", "vacuum_gas_oil", "liquid_plastic") + ('ai_92_euro_3', 'ai_92_euro_5', 'ai_95_euro_3', 'ai_95_euro_5', 'ai_98_euro_3', 'ai_98_euro_5', 'diesel', 'diesel_euro_3', 'diesel_euro_5', 'kerosene', 'cleaned_kerosene', 'deep_cleaned_kerosene')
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
                self.assertEqual(lang["item.buildcraftpetroleum.sulfur"], "Sulfur")
                self.assertEqual(read(f"{ns}/models/item/sulfur.json")["textures"]["layer0"], f"{ns}:item/sulfur")
                png(f"{ns}/textures/item/sulfur.png", 16, 16)
                version = tuple(map(int, target.split("-")[0].split(".")))
                if version >= (1, 21, 4):
                    self.assertEqual(read(f"{ns}/items/sulfur.json")["model"]["model"], f"{ns}:item/sulfur")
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


    def test_refined_fuel_pixel_patterns(self):
        # The artwork retains every pixel of alpha, every still and flow animation frame,
        # and the original bucket overlay footprint; refined grades only shift RGB.
        assets = ROOT / "source-shared/src/main/resources/assets/buildcraftpetroleum/textures"
        variants = {
            'ai_92_euro_3': ('ai_92', 0xD9B655, 0xE0C880),
            'ai_92_euro_5': ('ai_92', 0xD9B655, 0xEDE0B5),
            'ai_95_euro_3': ('ai_95', 0xB8C78D, 0xCBD3A1),
            'ai_95_euro_5': ('ai_95', 0xB8C78D, 0xE0E7C3),
            'ai_98_euro_3': ('ai_98', 0xD5A39A, 0xDFB9AD),
            'ai_98_euro_5': ('ai_98', 0xD5A39A, 0xEED3CB),
            'diesel': ('gas_oil', 0x8B572F, 0xB08141),
            'diesel_euro_3': ('gas_oil', 0x8B572F, 0xCAA45F),
            'diesel_euro_5': ('gas_oil', 0x8B572F, 0xE2C688),
            'kerosene': ('kerosene_fraction', 0xBFAB5E, 0xD6BF73),
            'cleaned_kerosene': ('kerosene_fraction', 0xBFAB5E, 0xE6D79A),
            'deep_cleaned_kerosene': ('kerosene_fraction', 0xBFAB5E, 0xF5E9BF),
        }
        def channels(n):
            return ((n >> 16) & 255, (n >> 8) & 255, n & 255)
        for id, (original, old_color, new_color) in variants.items():
            delta = [new - old for new, old in zip(channels(new_color), channels(old_color))]
            for kind in ("still", "flow", "bucket"):
                with self.subTest(id=id, kind=kind):
                    path = (lambda name: assets / f"item/{name}_bucket_contents.png") if kind == "bucket" else (
                        lambda name: assets / f"blocks/fluids/{name}/{kind}.png")
                    old_size, old_rows, _ = decode_png(path(original).read_bytes())
                    new_size, new_rows, _ = decode_png(path(id).read_bytes())
                    self.assertEqual(old_size, new_size)
                    old, new = b"".join(old_rows), b"".join(new_rows)
                    self.assertEqual(old[3::4], new[3::4])
                    for p in range(0, len(old), 4):
                        expected = old[p:p+4] if old[p+3] == 0 else bytes(
                            [max(0, min(255, old[p+i] + delta[i])) for i in range(3)] + [old[p+3]])
                        self.assertEqual(new[p:p+4], expected)
                    self.assertNotEqual(old, new)
                    if kind != "bucket":
                        self.assertEqual(Path(str(path(original))+".mcmeta").read_bytes(),
                                         Path(str(path(id))+".mcmeta").read_bytes())
        size, rows, _ = decode_png((assets / "item/sulfur.png").read_bytes())
        self.assertEqual(size, (16, 16))
        alphas = b"".join(rows)[3::4]
        self.assertIn(0, alphas)
        self.assertIn(255, alphas)
        self.assertTrue(30 < alphas.count(255) < 225)


if __name__ == "__main__":
    unittest.main()
