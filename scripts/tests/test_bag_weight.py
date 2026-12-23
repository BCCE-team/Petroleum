"""Run the game-independent capacity regression against the shared Java implementation."""
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from java_selection import find_jdk
from materialize_sources import ROOT


class BagWeightTest(unittest.TestCase):
    def test_weight_and_capacity(self):
        try:
            jdk = find_jdk(17)
        except ValueError as exc:
            self.skipTest(str(exc))
        source = ROOT / "source-shared/src/main/java/buildcraft/petroleum/BagWeight.java"
        test = Path(__file__).with_name("BagWeightTest.java")
        with tempfile.TemporaryDirectory() as output:
            subprocess.run([jdk / "bin/javac", "-d", output, source, test], check=True)
            subprocess.run([jdk / "bin/java", "-cp", output, "buildcraft.petroleum.BagWeightTest"], check=True)
