"""Bundle-style scroll direction and fractional wheel regression."""
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from java_selection import find_jdk
from materialize_sources import ROOT


class BagWheelTest(unittest.TestCase):
    def test_vanilla_scroll(self):
        try:
            jdk = find_jdk(17)
        except ValueError as exc:
            self.skipTest(str(exc))
        source = ROOT / "source-shared/src/main/java/buildcraft/petroleum/BagWheel.java"
        test = Path(__file__).with_name("BagWheelTest.java")
        with tempfile.TemporaryDirectory() as output:
            subprocess.run([jdk / "bin/javac", "-d", output, source, test], check=True)
            subprocess.run([jdk / "bin/java", "-cp", output, "buildcraft.petroleum.BagWheelTest"], check=True)
