"""Opaque-wall face retention is render-only and present in every source profile."""
import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import materialize, registry

PACKAGE = Path("src/main/java/buildcraft/petroleum")
CONFIG = "buildcraftpetroleum.integrity.mixins.json"


class PlasticOpaqueFaces(unittest.TestCase):
    def test_all_effective_profiles(self):
        for target, row in registry().items():
            with self.subTest(target=target), tempfile.TemporaryDirectory() as work:
                source = materialize(target, Path(work) / "effective")
                package = source / PACKAGE
                hook = (package / "mixin/PlasticFaceCullingMixin.java").read_text()
                predicate = (package / "PlasticFaceCulling.java").read_text()
                old = row["source.family"] == "old" or row.get("source.downport") == "1.21.1"
                selectors = '{"shouldRenderFace", "method_9607"' + (', "m_152444_"}' if old else '}')
                self.assertIn("method = " + selectors, hook)
                self.assertIn("@Mixin(Block.class)", hook)
                self.assertIn('at = @At("HEAD")', hook)
                self.assertIn("cancellable = true, remap = false, require = 1", hook)
                self.assertIn("BlockState state, BlockGetter level, BlockPos pos," if old
                              else "BlockState state, BlockState neighbor, Direction direction,", hook)
                if old:
                    self.assertIn("Direction direction, BlockPos neighborPos, CallbackInfoReturnable<Boolean> callback", hook)
                self.assertEqual(hook.count("callback.setReturnValue("), 1)
                self.assertIn("callback.setReturnValue(true);", hook)
                self.assertIn("PlasticFaceCulling.isTransparentPlastic(state)", hook)
                self.assertIn("&& PlasticRenderSettings.doubleSided()", hook)
                self.assertIn(("level.getBlockState(neighborPos)" if old else "neighbor") + ".canOcclude()", hook)
                self.assertIn("if (state.canOcclude()) return false;", predicate)
                self.assertIn("PlasticBlocks.variant(state.getBlock())", predicate)
                self.assertIn("variant.material().transparent", predicate)
                # The hook must not modify block or collision/occlusion geometry.
                for method in ("getShape(", "getOcclusionShape(", "getCollisionShape("):
                    self.assertNotIn(method, hook + predicate)
                plastic = (package / "PlasticBlocks.java").read_text()
                self.assertIn("!adjacent.material().transparent", plastic)
                self.assertIn("BooleanOp.ONLY_FIRST", plastic)
                self.assertIn("hasCoveredFace(state, neighbor, direction)", plastic)
                for name in ("PlasticGlass.java", "PlasticPane.java"):
                    self.assertIn("PlasticBlocks.hasCoveredFace(state, neighbor, direction)", (package / name).read_text())
                resources = source / "src/main/resources"
                config = json.loads((resources / CONFIG).read_text())
                self.assertTrue(config["required"])
                self.assertIn("PlasticFaceCullingMixin", config["client"])
                self.assertIn("PlasticModelResourcesMixin", config["client"])
                self.assertNotIn("PlasticFaceCullingMixin", config["mixins"])
                self.assertEqual(config["injectors"]["defaultRequire"], 1)
                if row["source.platform"] == "fabric":
                    self.assertIn(CONFIG, json.loads((resources / "fabric.mod.json").read_text())["mixins"])
                elif row["source.platform"] == "neoforge":
                    self.assertIn(f'config="{CONFIG}"', (resources / "META-INF/neoforge.mods.toml").read_text())
                else:
                    # Forge registers this existing common config in the jar manifest
                    # and the client launch arguments rather than mods.toml.
                    from materialize_sources import ROOT
                    forge = (ROOT / "build-logic/loaders/forge.gradle").read_text()
                    self.assertIn(CONFIG, forge)
                    self.assertIn("MixinConfigs", forge)


if __name__ == "__main__":
    unittest.main()
