import os
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from idea_client_configs import validate_client_configs, write_client_configs
from java_selection import build_environment, find_jdk
from materialize_sources import registry
from run_client import select_target


class Launchers(unittest.TestCase):
    def test_explicit_and_default_launch_selection(self):
        for target, row in registry().items():
            self.assertEqual(select_target(row["deps.minecraft"], row["source.platform"]), target)
        self.assertEqual(select_target("1.20.1", "auto"), "1.20.1-forge")
        self.assertEqual(select_target("1.21.1", "auto"), "1.21.1-neoforge")
        with self.assertRaises(ValueError):
            select_target("1.19.2", "fabric")

    def test_generated_idea_xml_and_safe_refresh(self):
        with tempfile.TemporaryDirectory() as tmp:
            directory = Path(tmp)
            configs = write_client_configs(directory)
            self.assertEqual(len(configs), len(registry()))
            self.assertEqual(validate_client_configs(directory), configs)
            obsolete = directory / "Run Client old.run.xml"
            obsolete.write_text('<component><configuration type="ShConfigurationType"><option value="unrelated.ps1"/></configuration></component>')
            with self.assertRaisesRegex(ValueError, "unrelated"):
                write_client_configs(directory)
            self.assertTrue(obsolete.exists())

    def test_modern_jvm_keeps_separate_compiler_even_if_java_home_was_21(self):
        with tempfile.TemporaryDirectory() as tmp:
            paths = {}
            suffix = ".exe" if os.name == "nt" else ""
            for version in (21, 25):
                home = Path(tmp) / str(version)
                (home / "bin").mkdir(parents=True)
                (home / "release").write_text(f'JAVA_VERSION="{version}.0.1"\n')
                for binary in ("java", "javac"):
                    (home / "bin" / (binary + suffix)).touch()
                paths[version] = str(home.resolve())
            env = {"JAVA_HOME": paths[21], "JAVA_HOME_25_X64": paths[25]}
            updated = build_environment("1.21.X", env)
            self.assertEqual(updated["JAVA_HOME"], paths[25])
            self.assertEqual(updated["PETROLEUM_MINECRAFT_21_JAVA_HOME"], paths[21])
            self.assertEqual(env["JAVA_HOME"], paths[21])
            with self.assertRaisesRegex(ValueError, "not a JDK 17"):
                find_jdk(17, {"PETROLEUM_LEGACY_JAVA_HOME": paths[21]})
