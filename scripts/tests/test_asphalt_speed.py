"""Check the real AsphaltSurface block property against vanilla's ground-motion recurrence."""
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import materialize, registry


class AsphaltSurfaceRegistrationTest(unittest.TestCase):
    def test_all_loaders_register_the_same_native_surface(self):
        loaders = {"fabric": "FabricAsphalt", "forge": "ForgeAsphalt", "neoforge": "NeoAsphalt"}
        surface_path = "src/main/java/buildcraft/petroleum/AsphaltSurface.java"
        canonical = Path(__file__).resolve().parents[2] / "source-shared" / surface_path
        for target, row in registry().items():
            with tempfile.TemporaryDirectory() as work, self.subTest(target=target):
                effective = materialize(target, Path(work) / "effective")
                surface = effective / surface_path
                self.assertEqual(surface.read_bytes(), canonical.read_bytes())
                registration = surface.with_name(loaders[row["source.platform"]] + ".java").read_text(encoding="utf-8")
                self.assertIn("new AsphaltSurface(", registration)
                self.assertFalse(any(effective.rglob("petroleum.asphalt.mixins.json")))
                self.assertFalse(any(effective.rglob("AsphaltWalkingMixin.java")))
                # A custom liquid must select its own neutral speed instead of
                # vanilla falling back to the road below. Don't tag it as water.
                helper = surface.with_name("LiquidSurfaceSpeed.java").read_text()
                self.assertIn("Math.nextDown(1.0F)", helper)
                platform = row["source.platform"]
                fluid_block = {"fabric": "FabricFractionPlatform", "neoforge": "NeoFractionBlock",
                               "forge": "ForgeFractionBlock"}[platform]
                bitumen_block = {"fabric": "FabricBitumenPlatform", "neoforge": "NeoBitumenBlock",
                                 "forge": "ForgeBitumenBlock"}[platform]
                fraction = surface.with_name(fluid_block + ".java").read_text()
                self.assertIn("LiquidSurfaceSpeed.NEUTRAL", fraction)
                self.assertIn("fraction.isGas()", fraction)
                self.assertIn("LiquidSurfaceSpeed.NEUTRAL",
                              surface.with_name(bitumen_block + ".java").read_text())


@unittest.skipUnless(shutil.which("javac") and shutil.which("java"), "requires a JDK")
class AsphaltSurfaceSpeedTest(unittest.TestCase):
    def test_sustained_walk_and_sprint_are_sixty_percent_faster(self):
        src = Path(__file__).resolve().parents[2] / "source-shared/src/main/java/buildcraft/petroleum"
        with tempfile.TemporaryDirectory() as work:
            folder = Path(work)
            block = folder / "Block.java"
            block.write_text("""package net.minecraft.world.level.block;
public class Block {
    public static final class Properties {
        private float speedFactor = 1.0F;
        public Properties speedFactor(float value) { speedFactor = value; return this; }
    }
    private final Properties properties;
    public Block(Properties properties) { this.properties = properties; }
    public float getSpeedFactor() { return properties.speedFactor; }
}
""", encoding="utf-8")
            probe = folder / "SurfaceSpeedChecks.java"
            probe.write_text("""package buildcraft.petroleum;
import net.minecraft.world.level.block.Block;
public final class SurfaceSpeedChecks {
    public static void main(String[] args) {
        float stone = new Block(new Block.Properties()).getSpeedFactor();
        float smooth = new AsphaltSurface(new Block.Properties()).getSpeedFactor();
        if (stone != 1.0F || !(smooth > 1.0F && smooth < 1.60F))
            throw new AssertionError(stone + " / " + smooth);
        for (double input : new double[]{0.098D, 0.1274D}) {
            double ratio = distance(input, smooth) / distance(input, stone);
            if (Math.abs(ratio - 1.60D) > 0.00001D)
                throw new AssertionError(ratio);
        }
    }

    private static double distance(double input, float blockFactor) {
        double carried = 0.0D;
        double distance = 0.0D;
        for (int tick = 0; tick < 100; tick++) {
            double moved = carried + input;
            carried = moved * blockFactor * 0.6F * 0.91F;
            if (tick >= 40) distance += moved;
        }
        return distance;
    }
}
""", encoding="utf-8")
            subprocess.run(["javac", "--release", "17", "-d", work, str(block),
                            str(src / "AsphaltSurface.java"), str(probe)], check=True)
            subprocess.run(["java", "-cp", work, "buildcraft.petroleum.SurfaceSpeedChecks"], check=True)
