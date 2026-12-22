"""Validate all three temperature tiers and both reversible heat-exchanger steps."""
import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from materialize_sources import materialize, registry


class BitumenHeatingTest(unittest.TestCase):
    def test_temperature_tiers_and_reversible_heat_exchange(self):
        def read(path):
            return json.loads(path.read_text(encoding="utf-8"))

        def fluid(path):
            return {"fluid": f"buildcraftpetroleum:{path}", "amount_mb": 10}

        with tempfile.TemporaryDirectory() as work:
            for target, row in registry().items():
                with self.subTest(target=target):
                    resources = materialize(target, Path(work) / target) / "src/main/resources"
                    data = resources / "data/buildcraftpetroleum"
                    folder = "recipes" if row["source.family"] == "old" else "recipe"
                    heat = data / folder / "heat_exchanger"

                    for mode, source, result, heat_from, heat_to in (
                        ("heating", "bitumen", "bitumen_heat_1", 0, 1),
                        ("heating", "bitumen_heat_1", "bitumen_heat_2", 1, 2),
                        ("cooling", "bitumen_heat_2", "bitumen_heat_1", 2, 1),
                        ("cooling", "bitumen_heat_1", "bitumen", 1, 0),
                    ):
                        recipe = read(heat / mode / f"{source}_to_{result}.json")
                        self.assertEqual(recipe, {
                            "type": "buildcraftfactory:heat_exchange",
                            "mode": mode,
                            "input": fluid(source),
                            "output": fluid(result),
                            "heat_from": heat_from,
                            "heat_to": heat_to,
                        })
                    self.assertFalse((heat / "heating/bitumen_to_bitumen_heat_2.json").exists())
                    self.assertFalse((heat / "cooling/bitumen_heat_2_to_bitumen.json").exists())

                    assets = resources / "assets/buildcraftpetroleum"
                    version = tuple(int(part) for part in target.split("-")[0].split("."))
                    lang = read(assets / "lang/en_us.json")
                    for phase, label in (("bitumen_heat_1", "Hot"), ("bitumen_heat_2", "Searing")):
                        self.assertEqual(
                            read(assets / f"blockstates/{phase}.json")["variants"][""]["model"],
                            f"buildcraftpetroleum:block/{phase}",
                        )
                        self.assertEqual(
                            read(assets / f"models/block/{phase}.json")["textures"]["particle"],
                            "buildcraftpetroleum:blocks/fluids/bitumen/still",
                        )
                        self.assertEqual(
                            read(assets / f"models/item/{phase}_bucket.json")["textures"]["layer1"],
                            "buildcraftpetroleum:item/bitumen_bucket_contents",
                        )
                        self.assertIn(label, lang[f"item.buildcraftpetroleum.{phase}_bucket"])
                        self.assertIn(label, lang[f"fluid_type.buildcraftpetroleum.{phase}"])
                        if version >= (1, 21, 4):
                            self.assertEqual(
                                read(assets / f"items/{phase}_bucket.json")["model"]["model"],
                                f"buildcraftpetroleum:item/{phase}_bucket",
                            )
