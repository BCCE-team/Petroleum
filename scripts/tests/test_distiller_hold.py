"""Server hold semantics and the absence of the old instant right-click assembly path."""
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from java_selection import find_jdk
from materialize_sources import ROOT

SHARED = ROOT / "source-shared/src/main/java/buildcraft/petroleum"


class DistillerHoldTest(unittest.TestCase):
    def test_server_tick_timer(self):
        try:
            jdk = find_jdk(17)
        except ValueError as exc:
            self.skipTest(str(exc))
        with tempfile.TemporaryDirectory() as output:
            subprocess.run([jdk / "bin/javac", "-d", output, SHARED / "DistillerHoldTimer.java",
                            Path(__file__).with_name("DistillerHoldTimerTest.java")], check=True)
            subprocess.run([jdk / "bin/java", "-cp", output, "buildcraft.petroleum.DistillerHoldTimerTest"], check=True)

    def test_vanilla_use_acknowledges_both_patterns_without_world_edits(self):
        source = (SHARED / "DistillerConstruction.java").read_text()
        use = source.split("public static InteractionResult use(", 1)[1].split("static boolean finishHeldDismantle(", 1)[0]
        self.assertRegex(use, r"InteractionResult.SUCCESS\s*:\s*InteractionResult.CONSUME")
        self.assertIn("player.isShiftKeyDown()", use)
        self.assertIn("emptyTanks(server,target)", use)
        self.assertNotIn("apply(", use)
        self.assertNotIn("setBlock(", use)
        self.assertNotIn("finishHeldFormation(", use)
        self.assertNotIn("finishHeldDismantle(", use)

    def test_dismantle_requires_empty_storage_immediately_before_commit(self):
        source = (SHARED / "DistillerConstruction.java").read_text()
        commit = source.split("static boolean finishHeldDismantle(ServerLevel level,Player player,BlockPos clicked,InteractionHand hand,\n            Direction clickedFace,Selection target)", 1)[1].split("static boolean finishHeldFormation(", 1)[0]
        self.assertIn("!player.isShiftKeyDown()", commit)
        self.assertIn("!machinePattern(level,target)||!emptyTanks(level,target)||!volumeUnoccupied(level,target)", commit)
        self.assertIn("return apply(level,changes,target,false,copper)", commit)
        check = source.split("static boolean emptyTanks(", 1)[1].split("private static boolean volumeUnoccupied(", 1)[0]
        self.assertIn("isFluidPort(state,side)", check)
        self.assertIn("!DistillerTankAccess.empty(level,pos,state,port,side)", check)
        self.assertIn("port.isRemoved()", check)
        server = (SHARED / "DistillerHoldServer.java").read_text()
        self.assertIn("DistillerConstruction.finishHeldDismantle", server)
        self.assertIn("DistillerConstruction.emptyTanks(target.level(), target.selection())", server)
        self.assertIn("COMPLETED.put", server)

    def test_client_dismantle_keeps_storage_geometry_visible(self):
        source = (SHARED / "DistillerClientPreview.java").read_text()
        self.assertIn("p == null || p.dismantle() ? null : p.origin()", source)
        self.assertIn("!p.dismantle() && contains(p, pos)", source)
        self.assertIn("suppressBlockOutline(BlockPos pos)", source)
        self.assertIn("waitRelease", source)


if __name__ == "__main__":
    unittest.main()
