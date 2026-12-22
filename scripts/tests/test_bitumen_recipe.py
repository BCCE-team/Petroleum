"""The production Distiller recipe must be visible to every loader generation."""
import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from materialize_sources import materialize, registry


class BitumenRecipeTest(unittest.TestCase):
    def test_hot_residue_distills_into_bitumen_only_on_every_target(self):
        with tempfile.TemporaryDirectory() as temporary:
            for target, row in registry().items():
                with self.subTest(target=target):
                    staged = materialize(target, Path(temporary) / target)
                    data = staged / "src/main/resources/data/buildcraftpetroleum"
                    legacy = row["source.family"] == "old"
                    correct = "recipes" if legacy else "recipe"
                    wrong = "recipe" if legacy else "recipes"
                    relative = "distiller/bitumen.json"
                    self.assertFalse((data / wrong / relative).exists())
                    recipe = json.loads((data / correct / relative).read_text(encoding="utf-8"))
                    self.assertEqual(recipe["type"], "buildcraftfactory:distillation")
                    self.assertEqual(recipe["input"], {
                        "fluid": "buildcraftenergy:oil_residue_heat_1",
                        "amount_mb": 1000,
                    })
                    self.assertEqual(recipe["outputs"], {
                        "liquid": {"fluid": "buildcraftpetroleum:bitumen", "amount_mb": 750},
                    })
                    self.assertEqual(recipe["energy"], {"mj": 1200})
