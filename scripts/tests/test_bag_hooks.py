"""Regression coverage for bag client registrations in the effective source layers."""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import registry, layers


def read_effective(target, row, name):
    relative = Path("src/main/java/buildcraft/petroleum") / name
    for layer in reversed(layers(target, row)):
        path = layer / relative
        if path.is_file():
            return path.read_text(encoding="utf-8")
    raise AssertionError(f"{target}: missing {name}")


class BagClientHooksTest(unittest.TestCase):
    def test_every_target_registers_bag_selection_and_tooltip(self):
        for target, row in registry().items():
            with self.subTest(target=target):
                platform = row["source.platform"]
                if platform == "fabric":
                    bootstrap = read_effective(target, row, "PetroleumFabricClient.java")
                    self.assertIn("FabricBagClient.register()", bootstrap)
                    handler = read_effective(target, row, "FabricBagClient.java")
                    self.assertIn("FabricBagTooltipRegistration.register()", handler)
                    self.assertIn("BagScroll.scroll(", handler)
                    self.assertIn("BagScroll.", handler)
                    server = read_effective(target, row, "PetroleumFabric.java")
                    self.assertIn("FabricBagNetwork.register()", server)
                    if row["source.family"] == "old" or row["deps.minecraft"] == "1.21.1":
                        visuals = read_effective(target, row, "FabricBagVisuals.java")
                        self.assertIn("LegacyBagOverlay.ensureProperty(", visuals)
                        self.assertIn("access.petroleum$slotAt(mouseX, mouseY)", visuals)
                elif platform == "forge":
                    handler = read_effective(target, row, "ForgeBagClient.java")
                    self.assertIn("ScreenEvent.MouseScrolled.Pre", handler)
                    self.assertIn("BagScroll.scroll(", handler)
                    self.assertIn("RegisterClientTooltipComponentFactoriesEvent", handler)
                    self.assertIn("event.register(BagTooltip.class", handler)
                    self.assertIn("ensureProperty(slot)", handler)
                    self.assertIn("ForgeBagVisuals.render(event)", handler)
                    overlay = read_effective(target, row, "LegacyBagOverlay.java")
                    self.assertIn("slot.getItem().getItem()", overlay)
                    self.assertIn("ItemProperties.getProperty(item, id) == null", overlay)
                    self.assertIn("ForgeBagNetwork.register()", read_effective(target, row, "PetroleumForge.java"))
                else:
                    handler = read_effective(target, row, "NeoBagClient.java")
                    self.assertIn("ScreenEvent.MouseScrolled.Pre", handler)
                    self.assertIn("BagScroll.scroll(", handler)
                    registration = read_effective(target, row, "NeoBagTooltipRegistration.java")
                    self.assertIn("BagTooltip.class", registration)
                    self.assertIn("NeoBagNetwork", read_effective(target, row, "PetroleumNeoForge.java"))
                    if row["deps.minecraft"] == "1.21.1":
                        visuals = read_effective(target, row, "NeoBagVisuals.java")
                        self.assertIn("LegacyBagOverlay.ensureProperty(", visuals)
                        self.assertIn("NeoBagSlot.hovered(screen, event.getMouseX(), event.getMouseY())", visuals)
