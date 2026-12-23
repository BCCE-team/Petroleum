"""Check the capacity table and both item-model layouts for Petroleum bags."""
import json
import re
import struct
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from bundle_resources import BUNDLES, NAMESPACE, SCREEN_MIXINS, generate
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
                self.assertFalse((resources / "data/minecraft/tags/item/bundles.json").exists())
                screen_config = resources / SCREEN_MIXINS
                expected_mixins = (["BagScreenAccessor"] if row["source.platform"] == "fabric" else []) + (["BagSelectedModelMixin"] if modern else [])
                if expected_mixins:
                    self.assertEqual(self.read(screen_config)["client"], expected_mixins)
                else:
                    self.assertFalse(screen_config.exists())
                for name in BUNDLES:
                    model_root = assets / "models/item"
                    closed = self.read(model_root / f"{name}.json")
                    expected_closed = {"parent": "minecraft:item/generated",
                                       "textures": {"layer0": f"{NAMESPACE}:item/{name}"}}
                    if not modern:
                        expected_closed["overrides"] = [{"predicate": {f"{NAMESPACE}:bag_open": 1.0},
                                                          "model": f"{NAMESPACE}:item/{name}_open_back"}]
                    self.assertEqual(closed, expected_closed)
                    for side in ("back", "front"):
                        opened = self.read(model_root / f"{name}_open_{side}.json")
                        self.assertEqual(opened["textures"]["layer0"], f"{NAMESPACE}:item/{name}_open_{side}")
                    definition = assets / f"items/{name}.json"
                    if modern:
                        model = self.read(definition)["model"]
                        self.assertEqual(model["property"], "minecraft:display_context")
                        self.assertEqual(model["fallback"]["model"], f"{NAMESPACE}:item/{name}")
                        gui = model["cases"][0]
                        self.assertEqual(gui["when"], "gui")
                        self.assertEqual(gui["model"]["property"], "minecraft:bundle/has_selected_item")
                        self.assertEqual(gui["model"]["on_true"]["models"], [
                            {"type": "minecraft:model", "model": f"{NAMESPACE}:item/{name}_open_back"},
                            {"type": "minecraft:bundle/selected_item"},
                            {"type": "minecraft:model", "model": f"{NAMESPACE}:item/{name}_open_front"}])
                    else:
                        self.assertFalse(definition.exists())

    def test_tooltip_backport_textures(self):
        path = ROOT / "source-shared/src/main/resources/assets" / NAMESPACE / "textures/gui/bag"
        for name, dimensions in {
            "slot_background": (24, 24), "slot_highlight_back": (24, 24), "slot_highlight_front": (24, 24),
            "bundle_progressbar_border": (96, 13),
            "bundle_progressbar_fill": (94, 13), "bundle_progressbar_full": (94, 13)
        }.items():
            self.assertEqual(struct.unpack_from(">IIBB", (path / f"{name}.png").read_bytes(), 16),
                             (*dimensions, 8, 6))

    @staticmethod
    def read(path):
        return json.loads(path.read_text(encoding="utf-8"))
