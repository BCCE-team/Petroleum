"""Keep the six tank positions, GUI asset and loader adapters in sync."""
import re
import struct
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT, registry, layers

PACKAGE = "src/main/java/buildcraft/petroleum/"


class DistillerGuiTest(unittest.TestCase):
    def test_tank_order_and_gui_geometry(self):
        shared = ROOT / "source-shared" / PACKAGE
        storage = (shared / "DistillerStorage.java").read_text()
        menu = (shared / "DistillerMenu.java").read_text()
        parts = [int(x) for x in re.search(r"TANK_PARTS = \{([^}]+)\}", storage)[1].split(",")]
        self.assertEqual(parts, [8, 107, 88, 75, 56, 43])
        self.assertEqual(len(set(parts)), 6)
        self.assertEqual([x // 16 for x in parts[1:]], [6, 5, 4, 3, 2])
        self.assertIn("X={80,8,44,80,116,152}", menu)
        self.assertIn("Y={15,80,80,80,80,80}", menu)
        self.assertIn("TANK_WIDTH=16,TANK_HEIGHT=38", menu)
        self.assertIn("124+r*18", menu)
        self.assertIn("182,true", menu)
        texture = ROOT / "source-shared/src/main/resources/assets/buildcraftpetroleum/textures/gui/atmospheric_distiller.png"
        data = texture.read_bytes()
        self.assertEqual(data[:8], b"\x89PNG\r\n\x1a\n")
        self.assertEqual(struct.unpack(">II", data[16:24]), (256, 256))

    def test_effective_adapters_present(self):
        for target, row in registry().items():
            with self.subTest(target=target):
                def effective(name):
                    for layer in reversed(layers(target, row)):
                        path = layer / (PACKAGE + name + ".java")
                        if path.is_file():
                            return path.read_text(encoding="utf-8")
                    self.fail(f"missing {name}")
                for name in ("DistillerMenu", "DistillerMenuPlatform", "DistillerScreen",
                             "DistillerMenuOpening", "DistillerStoragePersistence",
                             "DistillerNativeTank", "DistillerRegistry"):
                    self.assertTrue(effective(name))
                screen = effective("DistillerScreen")
                self.assertIn("atmospheric_distiller.png", screen)
                self.assertIn("tankHover", screen)
                # The 17x39 scale includes the right/bottom pixels and must render after fill.
                overlay = "leftPos+DistillerMenu.X[i],topPos+DistillerMenu.Y[i],239,0,17,39"
                self.assertEqual(screen.count(overlay), 1)
                self.assertRegex(screen, r"for\(int i=0;i<6;i\+\+\)\{[^\n]*" + re.escape(overlay))
                self.assertLess(screen.index("if(amount<=0)continue;"), screen.index(overlay))
                self.assertLess(screen.index(overlay), screen.index("menu.progress()*25/1000"))
                self.assertIn("handleInventoryButtonClick", screen)
                native = effective("DistillerNativeTank")
                self.assertIn("port.canExtractExternally()", native)
                self.assertIn("return !input() || MachineLayout.of(getBlockState())!=MachineLayout.DISTILLER", effective("DistillerStorage"))
                self.assertIn("port.insert(", native)
                self.assertIn("port.extract(", native)
                self.assertIn("TankAmount", effective("DistillerStoragePersistence"))
                loader = row["source.platform"]
                port_type = {"forge": "Forge", "fabric": "Fabric", "neoforge": "Neo"}[loader]
                self.assertIn("DistillerNativeTank", effective(port_type + "DistillerPorts"))
                self.assertIn("DistillerMenu", effective(port_type + "Distiller"))


if __name__ == "__main__":
    unittest.main()
