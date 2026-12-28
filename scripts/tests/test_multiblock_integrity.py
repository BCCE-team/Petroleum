"""Structural protection must be loaded on the server for every supported target."""
import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT, registry, layers, materialize

PACKAGE = "src/main/java/buildcraft/petroleum"
CONFIG = "buildcraftpetroleum.integrity.mixins.json"


class MultiblockIntegrityTest(unittest.TestCase):
    def test_required_guard_in_every_source_layer(self):
        for target, row in registry().items():
            with self.subTest(target=target):
                def effective(relative):
                    for layer in reversed(layers(target, row)):
                        path = layer / relative
                        if path.is_file():
                            return path.read_text(encoding="utf-8")
                    self.fail(f"missing effective source {relative}")
                config = json.loads(effective("src/main/resources/" + CONFIG))
                self.assertTrue(config["required"])
                self.assertEqual(config["mixins"], ["ProtectedMultiblockChunkMixin"])
                self.assertEqual(config["injectors"]["defaultRequire"], 1)
                guard = effective(PACKAGE + "/mixin/ProtectedMultiblockChunkMixin.java")
                self.assertIn('at = @At("HEAD")', guard)
                self.assertIn("cir.setReturnValue(null)", guard)
                self.assertIn('"method_12010", "m_6978_"', guard)
                flag = "boolean" if row["source.family"] == "old" or row["deps.minecraft"] == "1.21.1" else "int"
                self.assertIn(f"{flag} flags", guard)
                base = effective(PACKAGE + "/ProtectedMultiblockBlock.java")
                push = "IMMOVEABLE" if row["deps.minecraft"] in ("26.3", "26.4", "26.4.1") else "BLOCK"
                self.assertIn(f"PushReaction.{push}", base)

    def test_common_guard_in_loader_metadata(self):
        for target in ("1.19.2-forge", "1.20.1-fabric", "1.21.1-neoforge",
                       "1.21.11-fabric", "26.4.1-neoforge"):
            row = registry()[target]
            with self.subTest(target=target), tempfile.TemporaryDirectory() as output:
                root = materialize(target, Path(output) / "effective")
                resources = root / "src/main/resources"
                self.assertTrue((resources / CONFIG).is_file())
                if row["source.platform"] == "fabric":
                    self.assertIn(CONFIG, json.loads((resources / "fabric.mod.json").read_text())["mixins"])
                elif row["source.platform"] == "neoforge":
                    self.assertIn(f'config="{CONFIG}"', (resources / "META-INF/neoforge.mods.toml").read_text())
                else:
                    forge = (ROOT / "build-logic/loaders/forge.gradle").read_text()
                    self.assertIn(f"server {{ args '--nogui', '--mixin.config', '{CONFIG}' }}", forge)
                    self.assertIn("buildcraftpetroleum.distiller.mixins.json," + CONFIG, forge)

    def test_exact_transaction_bypass(self):
        java = ROOT / "source-shared" / PACKAGE
        integrity = (java / "MultiblockIntegrity.java").read_text()
        for exact in ("allowed.level() == level", "allowed.pos().equals(pos)",
                      "allowed.before().equals(before)", "allowed.after().equals(after)"):
            self.assertIn(exact, integrity)
        self.assertIn("finally {", integrity)
        self.assertIn("PERMITTED.remove()", integrity)
        use = (java / "DistillerConstruction.java").read_text()
        self.assertIn("MultiblockIntegrity.replace(level, c.pos(), c.before(), c.after(), QUIET_FLAGS)", use)
        self.assertIn("MultiblockIntegrity.replace(level, c.pos(), c.after(), c.before(), QUIET_FLAGS)", use)
        block = (java / "AtmosphericDistillerBlock.java").read_text()
        self.assertIn("extends ProtectedMultiblockBlock", block)
        self.assertIn("layout.isTerminalPart(before.getValue(PART))", block)


if __name__ == "__main__":
    unittest.main()
