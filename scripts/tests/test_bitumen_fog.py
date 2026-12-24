"""Check that each packaged target loads the fog hook for its renderer generation."""
import json
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import materialize, registry


class BitumenFogTest(unittest.TestCase):
    def test_client_hooks_for_every_target(self):
        with tempfile.TemporaryDirectory() as tmp:
            for target, row in registry().items():
                with self.subTest(target=target):
                    src = materialize(target, Path(tmp) / target) / "src/main"
                    java = src / "java/buildcraft/petroleum"
                    resources = src / "resources"
                    palette = (java / "BitumenFog.java").read_text()
                    self.assertIn("END = 3.0F", palette)
                    self.assertIn("return 0x2A2A2A", palette)
                    self.assertIn("return 0x3A3A3A", palette)
                    self.assertIn("return 0x4A4A4A", palette)
                    if row["source.platform"] == "fabric":
                        self.assert_fabric_hooks(java, resources, row)
                    elif row["source.platform"] == "forge":
                        self.assert_forge_hooks(java, target)
                    else:
                        self.assert_neo_hooks(java, row)

    def assert_fabric_hooks(self, java, resources, row):
        metadata = json.loads((resources / "fabric.mod.json").read_text())
        config = json.loads((resources / metadata["mixins"][0]).read_text())
        self.assertEqual(config["compatibilityLevel"], "JAVA_" + row["java.version"])
        self.assertEqual(config["client"], ["BitumenFogMixin"])
        self.assertNotIn("mixins", config)  # No client classes loaded on dedicated servers.
        mixin = (java / "mixin/BitumenFogMixin.java").read_text()
        probe = (java / "FabricBitumenFog.java").read_text()
        for phase in ("NORMAL", "HOT", "BOILING"):
            self.assertIn(f"isPhase(fluid, FabricBitumen.{phase})", probe)
        self.assertIn("fluid == phase.source || fluid == phase.flowing", probe)
        self.assertIn("eye.y() < pos.getY() + state.getHeight(level, pos)", probe)
        self.assertIn("FabricBitumenFog.colorAt", mixin)
        if row["source.family"] == "26.X":
            self.assertIn("petroleum$fogEarly26", mixin)
            self.assertIn("petroleum$fog26_4", mixin)
            self.assertIn("boolean bossFog", mixin)
            self.assertIn("result.getReturnValue()", mixin)
        elif row["deps.minecraft"] == "1.21.11":
            self.assertIn('method = "setupFog"', mixin)
            self.assertIn("updateBuffer", mixin)
        else:
            self.assertIn('method = "setupColor"', mixin)
            self.assertIn("RenderSystem.setShaderFogEnd(FabricBitumenFog.distanceAt(level, camera.getPosition()))", mixin)
            self.assertIn("return fraction == null ? BitumenFog.END : fraction.fogEnd", probe)

    def assert_forge_hooks(self, java, target):
        registration = (java / "ForgeBitumen.java").read_text()
        extension = (java / "ForgeBitumenClient.java").read_text()
        self.assertIn("ForgeBitumenClient.extensions(temperature)", registration)
        self.assertIn("modifyFogColor(", extension)
        self.assertIn("modifyFogRender(", extension)
        self.assertIn("RenderSystem.setShaderFogEnd(BitumenFog.END)", extension)
        self.assertIn("com.mojang.math.Vector3f" if target.startswith("1.19.") else "org.joml.Vector3f", extension)

    def assert_neo_hooks(self, java, row):
        extension = (java / "NeoBitumenClient.java").read_text()
        for phase in ("NORMAL", "HOT", "BOILING"):
            self.assertIn(f"register(event, NeoBitumen.{phase},", extension)
        self.assertIn("modifyFogColor(", extension)
        self.assertIn("modifyFogRender(", extension)
        if row["deps.minecraft"] == "1.21.1":
            self.assertIn("Vector3f modifyFogColor", extension)
            self.assertIn("RenderSystem.setShaderFogEnd(BitumenFog.END)", extension)
        else:
            self.assertIn("fogData.environmentalEnd = BitumenFog.END", extension)
            self.assertIn("Vector4f modifyFogColor" if row["deps.minecraft"] == "1.21.11"
                          else "void modifyFogColor", extension)
        registration = "registerFluid(" if row["deps.minecraft"].startswith("26.4") else "registerFluidType("
        self.assertIn(f"event.{registration}", extension)
