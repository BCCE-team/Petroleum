"""Regression for the actual offsets used by all five pre-composite client targets."""
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from java_selection import find_jdk
from materialize_sources import ROOT, registry
from test_bag_hooks import read_effective


class BagIconLayerTest(unittest.TestCase):
    def test_depths_and_client_render_bridge(self):
        for target, row in registry().items():
            if row["source.family"] != "old" and row["deps.minecraft"] != "1.21.1":
                continue
            with self.subTest(target=target):
                overlay = read_effective(target, row, "LegacyBagOverlay.java")
                self.assertIn("BagIconLayers.FRONT_Z", overlay)
                self.assertLess(overlay.index("renderFakeItem(" if row["deps.minecraft"] != "1.19.2"
                                             else "renderAndDecorateFakeItem("),
                                overlay.index("_open_front.png"))
                self.assertIn("RenderSystem.enableDepthTest()", overlay)
                self.assertIn("RenderSystem.defaultBlendFunc()", overlay)
                self.assertIn("BagIconLayers.LEGACY_ITEM_BLIT_OFFSET" if row["deps.minecraft"] == "1.19.2"
                              else "BagIconLayers.GRAPHICS_ITEM_POSE_OFFSET", overlay)
        try:
            jdk = find_jdk(17)
        except ValueError as exc:
            self.skipTest(str(exc))
        source = ROOT / "source-shared/src/main/java/buildcraft/petroleum/BagIconLayers.java"
        test = Path(__file__).with_name("BagIconLayersTest.java")
        with tempfile.TemporaryDirectory() as output:
            subprocess.run([jdk / "bin/javac", "-d", output, source, test], check=True)
            subprocess.run([jdk / "bin/java", "-cp", output, "buildcraft.petroleum.BagIconLayersTest"], check=True)
