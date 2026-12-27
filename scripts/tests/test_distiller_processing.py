"""Regression coverage for the shared atmospheric recipe, tick owner and all GUI variants."""
import re
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT, registry, layers

PACKAGE = "src/main/java/buildcraft/petroleum/"


class DistillerProcessingTest(unittest.TestCase):
    def test_exact_conserved_recipe(self):
        processing = (ROOT / "source-shared" / PACKAGE / "DistillerProcessing.java").read_text()
        ids = re.findall(r'"([^"]+)"', re.search(r"PRODUCTS = \{([^}]+)\}", processing)[1])
        amounts = [int(x) for x in re.search(r"OUTPUT_MB = \{([^}]+)\}", processing)[1].split(",")]
        self.assertEqual(list(zip(ids, amounts)), [
            ("petroleum_gas", 100), ("naphtha", 250),
            ("kerosene_fraction", 150), ("gas_oil", 250), ("mazut", 250)
        ])
        self.assertEqual(sum(amounts), 1000)
        self.assertIn("TICKS = 200", processing)
        self.assertIn("COST = 800_000_000L", processing)
        self.assertIn("TANK_PARTS[i + 1]", processing)
        # Preflight rejects incompatible or full outlets before any mutation.
        preflight = processing.index("produce(products[i], quantity, false)")
        mutation = processing.index("input.replaceContents")
        self.assertLess(preflight, mutation)
        self.assertLess(processing.index("machinePattern"), mutation)
        self.assertLess(mutation, processing.index("controller.finishBatch()"))
        self.assertLess(processing.index("controller.finishBatch()"), processing.index("input.setChanged()"))

    def test_effective_processing_and_gui(self):
        for target, row in registry().items():
            with self.subTest(target=target):
                def effective(name):
                    for layer in reversed(layers(target, row)):
                        path = layer / PACKAGE / (name + ".java")
                        if path.is_file():
                            return path.read_text()
                    self.fail(f"missing {name}")
                block = effective("AtmosphericDistillerBlock")
                self.assertIn("state.getValue(PART) != layout.energyPart", block)
                self.assertIn("CrackingUnitProcessing.tick", block)
                self.assertIn("DistillerProcessing.tick", block)
                self.assertNotIn("DistillerProcessing.tick", effective("AtmosphericDistillerPortEntity"))
                persistence = effective("DistillerStoragePersistence")
                self.assertEqual(persistence.count('"BatchProgress"'), 2)
                self.assertIn("restoreProgress", persistence)
                self.assertIn("progress()*1000/DistillerProcessing.TICKS", effective("DistillerMenu"))
                screen = effective("DistillerScreen")
                self.assertIn('textures/blocks/fluids/"+product+"/still.png', screen)
                self.assertIn('fluid_type.buildcraftpetroleum."+product', screen)
                self.assertIn("title,(imageWidth-font.width(title))/2,5", screen)
                self.assertNotIn("menu.energy()", screen)


if __name__ == "__main__":
    unittest.main()
