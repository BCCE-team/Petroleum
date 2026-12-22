"""Verify the frozen BCCE development profiles without resolving published mods."""
import sys
import unittest
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

import run_client
from materialize_sources import ROOT, properties, registry


class DevelopmentRuntime(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.pins = properties("bcce-runtime.properties")

    def get(self, target, key):
        return [coordinate.lstrip("!") for coordinate in
                self.pins.get(f"target.{target}.{key}", "").split(";") if coordinate]

    def test_all_targets_have_pinned_default_viewer_and_jade(self):
        targets = registry()
        known_entries = {
            "viewer.jei", "viewer.rei", "viewer.emi", "jade", "classic_pipes", "pneumaticcraft",
            "pneumaticcraft_patchouli", "forestry", "create", "create.libraries", "projecte",
            "projecte.libraries", "ic2",
        }
        self.assertEqual(set(targets), {key.removeprefix("target.").removesuffix(".viewer.jei")
                                        for key in self.pins if key.endswith(".viewer.jei")})
        for target in targets:
            with self.subTest(target=target):
                self.assertRegex(self.get(target, "viewer.jei")[0], r":(?:jei(?:-[^:]*)?|u6dRKJwZ):")
                self.assertEqual(len(self.get(target, "jade")), 1)
        for key, entries in self.pins.items():
            entry = next((key.removeprefix(f"target.{target}.") for target in targets
                          if key.startswith(f"target.{target}.")), None)
            self.assertIn(entry, known_entries)
            values = [value.lstrip("!") for value in entries.split(";")]
            self.assertEqual(len(set(values)), len(values), key)
            for coordinate in values:
                group, artifact, version, *_ = coordinate.split(":")
                self.assertTrue(group and artifact and version and not version.endswith("+"), key)

    def test_viewer_replacements_and_known_unavailable_combinations(self):
        for target in registry():
            with self.subTest(target=target):
                unsupported = target.startswith(("26.4-", "26.4.1-"))
                self.assertEqual(bool(self.get(target, "viewer.rei")), not unsupported)
                self.assertEqual(bool(self.get(target, "viewer.emi")), not (unsupported or target == "1.21.11-neoforge"))
                if not unsupported:
                    expected = 4 if target.endswith("-fabric") else 3
                    self.assertEqual(len(self.get(target, "viewer.rei")), expected)
        for target in ("26.4-fabric", "26.4-neoforge", "26.4.1-fabric", "26.4.1-neoforge"):
            self.assertIn("mezzconfig", self.get(target, "viewer.jei")[1])

    def test_optional_modules_and_their_helpers_follow_loader(self):
        create_targets = {target for target in registry() if self.get(target, "create")}
        self.assertEqual(create_targets, {"1.19.2-forge", "1.20.1-forge", "1.21.1-neoforge"})
        self.assertEqual(len(self.get("1.20.1-forge", "create")), 4)
        self.assertEqual(len(self.get("1.20.1-forge", "create.libraries")), 1)
        self.assertEqual(len(self.get("1.21.1-fabric", "projecte")), 3)
        self.assertEqual(len(self.get("1.21.1-fabric", "projecte.libraries")), 3)
        self.assertEqual(len(self.get("1.19.2-forge", "pneumaticcraft_patchouli")), 1)
        self.assertEqual(set(self.get("1.19.2-forge", "pneumaticcraft_patchouli")) &
                         set(self.get("1.19.2-forge", "forestry")), set(self.get("1.19.2-forge", "pneumaticcraft_patchouli")))

    def test_ide_launch_entry_point_forwards_runtime_flags(self):
        flags = ["-Precipe_viewer_mod=rei", "-PbcceProjecteDev=false", "-PpetroleumDevMods=false"]
        with patch.object(run_client, "run_target") as launch,              patch.object(sys, "argv", ["run_client.py", "1.21.1", "--loader", "fabric", *flags]):
            self.assertEqual(run_client.main(), 0)
        launch.assert_called_once_with("1.21.1-fabric", "runClient", flags)

    def test_only_dev_dependency_configurations_are_used(self):
        common = (ROOT / "build-logic/common-target.gradle").read_text()
        self.assertIn("apply from: new File(repo, 'build-logic/bcce-runtime.gradle')", common)
        runtime = (ROOT / "build-logic/bcce-runtime.gradle").read_text()
        for config in ("'localRuntime'", "'modRuntimeOnly'", "'runtimeOnly'"):
            self.assertIn(config, runtime)
        for packaging in ("jarJar", "include(", "compileOnly", "implementation"):
            self.assertNotIn(packaging, runtime)

    def test_forge_dev_runs_remap_third_party_srg_refmaps(self):
        source = (ROOT / "build-logic/loaders/forge.gradle").read_text()
        runs = source.split("runs {", 1)[1].split("client {}", 1)[0]
        self.assertIn("configureEach {", runs)
        self.assertIn("property 'mixin.env.remapRefMap', 'true'", runs)
        self.assertIn("property 'mixin.env.refMapRemappingFile', devRefmapMappings.absolutePath", runs)
        self.assertIn("layout.buildDirectory.file('createSrgToMcp/output.srg')", source)
