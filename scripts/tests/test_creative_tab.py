"""Check the creative-tab registration and icon resources in every assembled profile."""
import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import materialize, registry


class CreativeTabTest(unittest.TestCase):
    def test_loader_registration_and_item_resources(self):
        for target, row in registry().items():
            with tempfile.TemporaryDirectory() as work, self.subTest(target=target):
                effective = materialize(target, Path(work) / "effective") / "src/main"
                sources = effective / "java/buildcraft/petroleum"
                assets = effective / "resources/assets/buildcraftpetroleum"

                def source(name):
                    return (sources / (name + ".java")).read_text(encoding="utf-8")

                lang = json.loads((assets / "lang/en_us.json").read_text(encoding="utf-8"))
                self.assertEqual(lang["itemGroup.buildcraftpetroleum.main"], "BuildCraft Petroleum")
                for bucket in ("bitumen_bucket", "bitumen_heat_1_bucket", "bitumen_heat_2_bucket"):
                    self.assertIn(f"item.buildcraftpetroleum.{bucket}", lang)
                    self.assertTrue((assets / f"models/item/{bucket}.json").is_file())
                variants = ("cracked_asphalt", *(f"cracked_asphalt_{number}" for number in range(2, 10)))
                for block in ("asphalt", *variants, "hot_asphalt"):
                    self.assertIn(f"block.buildcraftpetroleum.{block}", lang)
                    self.assertTrue((assets / f"models/item/{block}.json").is_file())

                loader = row["source.platform"]
                registrar = {"fabric": "FabricAsphalt", "neoforge": "NeoAsphalt", "forge": "ForgeAsphalt"}[loader]
                self.assertIn("AsphaltBlocks.CRACKED_VARIANTS", source(registrar))
                if loader == "fabric":
                    self.assertIn("FabricPetroleumTab.register(", source("PetroleumFabric"))
                    self.assertIn("FabricAsphalt.register()", source("PetroleumFabric"))
                    self.assertIn("FabricBundles.register()", source("PetroleumFabric"))
                    tab = source("FabricPetroleumTab")
                    builder = "FabricCreativeModeTab" if row["source.family"] == "26.X" else "FabricItemGroup"
                    self.assertIn(f"{builder}.builder()", tab)
                    self.assertIn("BuiltInRegistries.CREATIVE_MODE_TAB", tab)
                elif loader == "neoforge":
                    self.assertIn("NeoPetroleumTab.register(modBus,", source("PetroleumNeoForge"))
                    self.assertIn("NeoAsphalt.register(modBus)", source("PetroleumNeoForge"))
                    self.assertIn("NeoBundles.register(modBus)", source("PetroleumNeoForge"))
                    self.assertIn("Registries.CREATIVE_MODE_TAB", source("NeoPetroleumTab"))
                else:
                    self.assertIn("ForgePetroleumTab.register(bus)", source("PetroleumForge"))
                    self.assertIn("ForgeBundles.register(bus)", source("PetroleumForge"))
                    tab = source("ForgePetroleumTab")
                    if target == "1.19.2-forge":
                        self.assertIn("properties.tab(TAB)", tab)
                        for registrar in ("ForgeAsphalt", "ForgeBitumen", "ForgeBundles"):
                            self.assertIn("ForgePetroleumTab.itemProperties", source(registrar))
                    else:
                        self.assertIn("Registries.CREATIVE_MODE_TAB", tab)
                        self.assertIn("AsphaltBlocks.CRACKED_VARIANTS.forEach", tab)
