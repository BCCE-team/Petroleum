"""The gas bucket and machine tank rendering follow BCCE for every target."""
import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import registry, layers

PACKAGE = "src/main/java/buildcraft/petroleum"
ASSETS = "src/main/resources/assets/buildcraftpetroleum"


class GasGuiTest(unittest.TestCase):
    def test_all_targets(self):
        rotations = {
            "gui": [0, 0, 180], "ground": [0, 0, 180],
            "fixed": [0, 180, 180], "head": [0, 180, 180],
            "thirdperson_righthand": [0, -90, -125],
            "thirdperson_lefthand": [0, 90, 125],
            "firstperson_righthand": [0, -90, -155],
            "firstperson_lefthand": [0, 90, 155],
        }
        for target, row in registry().items():
            with self.subTest(target=target):
                def effective(path):
                    return next((p / path for p in reversed(layers(target, row))
                                 if (p / path).is_file())).read_text()
                bucket = json.loads(effective(f"{ASSETS}/models/item/petroleum_gas_bucket.json"))
                self.assertEqual({k: v["rotation"] for k, v in bucket["display"].items()}, rotations)
                self.assertEqual(bucket["textures"], {
                    "layer0": "minecraft:item/bucket",
                    "layer1": "buildcraftpetroleum:item/petroleum_gas_bucket_contents",
                })
                self.assertEqual(bucket["parent"], "minecraft:item/generated")
                for fluid in ("naphtha", "ai_92", "ai_95", "ai_98", "mazut", "gas_oil", "bitumen"):
                    normal = json.loads(effective(f"{ASSETS}/models/item/{fluid}_bucket.json"))
                    self.assertNotIn("display", normal)
                for name, bounds in (("DistillerScreen", "x,bottom-38+h,x+16,bottom-38"),
                                     ("CrackingUnitScreen", "x,y+h,x+width,y")):
                    s = effective(f"{PACKAGE}/{name}.java")
                    self.assertIn("PetroleumFraction.byFluidId(id)", s)
                    self.assertIn("fraction!=null&&fraction.isGas()", s)
                    self.assertIn("if(amount<=0)continue;", s)
                    gas = s.split("if(gas){", 1)[1].split("}else if", 1)[0]
                    if target == "1.19.2-forge":
                        graphics = "g.last()"
                    elif target.startswith(("1.20.1-", "1.21.1-")):
                        graphics = "g.pose().last()"
                    else:
                        graphics = "g"
                    self.assertIn(f"FluidRenderer.drawFluidForGui(fluid,{bounds},{graphics});", gas)
                    # Raw, bottom-anchored texture tiling remains the liquid-only path.
                    self.assertNotIn("g.blit(", gas)
                    self.assertNotIn("gas?", s)
                    self.assertIn("offset-rows,0,16-rows", s)


if __name__ == "__main__":
    unittest.main()
