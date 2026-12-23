"""Asset and loader wiring invariants for the client-only distiller preview."""
import math
import struct
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "source-shared/src/main/resources"

class DistillerPreviewAssets(unittest.TestCase):
    def test_preview_mesh(self):
        data = (RES / "assets/buildcraftpetroleum/preview/atmospheric_distiller.mesh").read_bytes()
        self.assertEqual(len(data), 1846 * 80)
        for quad in struct.iter_unpack(">20f", data):
            vertices = [quad[i:i+5] for i in range(0,20,5)]
            for x,y,z,u,v in vertices:
                self.assertTrue(all(map(math.isfinite,(x,y,z,u,v))))
                self.assertTrue(0 <= x <= 4 and 0 <= y <= 8 and 0 <= z <= 4)
                self.assertTrue(0 <= u <= 1 and 0 <= v <= 1)
            a,b,c = (p[:3] for p in vertices[:3])
            ab = [b[i]-a[i] for i in range(3)]
            ac = [c[i]-a[i] for i in range(3)]
            cross = [ab[(i+1)%3]*ac[(i+2)%3]-ab[(i+2)%3]*ac[(i+1)%3] for i in range(3)]
            self.assertGreater(sum(x*x for x in cross), 0)

if __name__ == "__main__":
    unittest.main()
