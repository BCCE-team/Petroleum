"""Keep 1.21.11 resource packs readable by the native metadata codec."""
import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import materialize


class PackMetadataTest(unittest.TestCase):
    def test_1_21_11_legacy_supported_formats(self):
        for target in ("1.21.11-fabric", "1.21.11-neoforge"):
            with self.subTest(target=target), tempfile.TemporaryDirectory() as work:
                effective = materialize(target, Path(work) / "effective")
                pack = json.loads((effective / "src/main/resources/pack.mcmeta").read_text())["pack"]
                self.assertEqual(pack["pack_format"], 75)
                self.assertEqual(pack["supported_formats"], [75, 81])
                self.assertEqual(pack["forge:data_pack_format"], 94.1)
