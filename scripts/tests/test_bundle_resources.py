"""Check the capacity table and both item-model layouts for Petroleum bags."""
import json
import re
import struct
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from bundle_resources import BUNDLES, BUNDLE_TAG, NAMESPACE, TOOLTIP_MIXINS, generate
from materialize_sources import ROOT, registry


class BundleResourcesTest(unittest.TestCase):
    def test_tiers_match_the_item_assets(self):
        shared = ROOT / "source-shared/src/main"
        java = (shared / "java/buildcraft/petroleum/PetroleumBundle.java").read_text(encoding="utf-8")
        tiers = re.findall(r'\("([a-z_]+)", (\d+), (true|false)\)', java)
        self.assertEqual(tiers, list(zip(BUNDLES, ("96", "128", "150", "200", "256"), ("false",) * 4 + ("true",))))
        assets = shared / "resources/assets" / NAMESPACE
        lang = self.read(assets / "lang/en_us.json")
        for name in BUNDLES:
            self.assertIn(f"item.{NAMESPACE}.{name}", lang)
            textures = assets / "textures/item"
            self.assertFalse((textures / f"{name}_filled.png").exists())
            for suffix in ("", "_open_back", "_open_front"):
                texture = (textures / f"{name}{suffix}.png").read_bytes()
                self.assertEqual(struct.unpack_from(">IIBB", texture, 16), (16, 16, 8, 6))

    def test_bundle_rendering_across_families(self):
        for target, row in registry().items():
            with self.subTest(target=target), tempfile.TemporaryDirectory() as work:
                resources = Path(work)
                generate(resources, row)
                assets = resources / "assets" / NAMESPACE
                modern = row["source.family"] != "old" and row["deps.minecraft"] != "1.21.1"
                bundle_tag = resources / BUNDLE_TAG
                if modern:
                    tag = self.read(bundle_tag)
                    self.assertEqual(tag["values"], [f"{NAMESPACE}:{name}" for name in BUNDLES])
                    self.assertFalse(tag.get("replace", False))
                else:
                    self.assertFalse(bundle_tag.exists())
                tooltip_config = resources / TOOLTIP_MIXINS
                if row["source.family"] == "old":
                    self.assertFalse(tooltip_config.exists())
                else:
                    self.assertEqual(self.read(tooltip_config)["client"], ["BagTooltipWeightMixin"])
                for name in BUNDLES:
                    model_root = assets / "models/item"
                    closed = self.read(model_root / f"{name}.json")
                    self.assertEqual(closed, {"parent": "minecraft:item/generated",
                                              "textures": {"layer0": f"{NAMESPACE}:item/{name}"}})
                    self.assertFalse((model_root / f"{name}_filled.json").exists())
                    definition = assets / f"items/{name}.json"
                    if modern:
                        display = self.read(definition)["model"]
                        self.assertEqual(display["property"], "minecraft:display_context")
                        self.assertEqual(display["cases"][0]["when"], "gui")
                        gui = display["cases"][0]["model"]
                        self.assertEqual(gui["property"], "minecraft:bundle/has_selected_item")
                        closed_model = {"type": "minecraft:model", "model": f"{NAMESPACE}:item/{name}"}
                        self.assertEqual(gui["on_false"], closed_model)
                        self.assertEqual(display["fallback"], closed_model)
                        layers = gui["on_true"]["models"]
                        self.assertEqual(layers[1]["type"], "minecraft:bundle/selected_item")
                        for index, position in ((0, "back"), (2, "front")):
                            layer = f"{name}_open_{position}"
                            self.assertEqual(layers[index]["model"], f"{NAMESPACE}:item/{layer}")
                            self.assertEqual(self.read(model_root / f"{layer}.json")["parent"],
                                             f"minecraft:item/template_bundle_open_{position}")
                    else:
                        self.assertFalse(definition.exists())

    @staticmethod
    def read(path):
        return json.loads(path.read_text(encoding="utf-8"))
