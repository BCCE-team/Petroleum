"""Run the production cooling rule against deterministic climate and weather cases."""
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path


@unittest.skipUnless(shutil.which("javac") and shutil.which("java"), "requires a JDK")
class AsphaltCoolingTest(unittest.TestCase):
    def test_temperature_and_weather(self):
        src = Path(__file__).resolve().parents[2] / "source-shared/src/main/java/buildcraft/petroleum"
        with tempfile.TemporaryDirectory() as work:
            runner = Path(work) / "AsphaltCoolingChecks.java"
            runner.write_text("""package buildcraft.petroleum;
public final class AsphaltCoolingChecks {
    public static void main(String[] args) {
        for (int t = -20; t <= 30; t++) {
            float temp = t / 10F;
            int dry = AsphaltCooling.stepTicks(temp, false);
            int wet = AsphaltCooling.stepTicks(temp, true);
            check(dry == 2 * wet && wet >= 30 && dry <= 240);
            if (t > -20) check(dry >= AsphaltCooling.stepTicks((t - 1) / 10F, false));
        }
        int baseline = AsphaltCooling.stepTicks(0.8F, false);
        check(baseline * AsphaltCooling.STEPS == 90 * 20);
        check(AsphaltCooling.stepTicks(0.8F, true) * AsphaltCooling.STEPS == 45 * 20);
        check(AsphaltCooling.stepTicks(0F, false) < baseline);
        check(AsphaltCooling.stepTicks(2F, false) > baseline);
        check(AsphaltCooling.airTemperature(0.8F, 65, 63) == 0.8F);
        check(AsphaltCooling.stepTicks(AsphaltCooling.airTemperature(0.8F, 220, 63), false) < baseline);
        check(AsphaltCooling.crackChance(false, false) == 0F);
        check(AsphaltCooling.crackChance(false, true) == 0.05F);
        check(AsphaltCooling.crackChance(true, false) == 0.30F);
        check(AsphaltCooling.crackChance(true, true) == 0.30F);
    }
    private static void check(boolean test) {
        if (!test) throw new AssertionError("asphalt cooling");
    }
}
""", encoding="utf-8")
            subprocess.run(["javac", "-d", work, str(src / "AsphaltCooling.java"), str(runner)], check=True)
            subprocess.run(["java", "-cp", work, "buildcraft.petroleum.AsphaltCoolingChecks"], check=True)
