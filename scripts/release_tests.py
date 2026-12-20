#!/usr/bin/env python3
"""Offline tests for release planning, safety gates and manifests."""
import io
import json
import re
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import release


class PublicationTests(unittest.TestCase):
    def plan(self, version="1.0.0", *, publish=False, tag=None):
        with patch.object(release, "properties", return_value={"common.mod.version": version}):
            return release.release_plan(tag, publish=publish)

    def test_tag_matches_source_and_snapshot_is_never_public(self):
        plan = self.plan("0.1.0-SNAPSHOT")
        with self.assertRaisesRegex(ValueError, "SNAPSHOT"):
            self.plan("0.1.0-SNAPSHOT", publish=True)
        with self.assertRaisesRegex(ValueError, "release tag"):
            self.plan(tag="v1.0.1")
        self.assertEqual(self.plan(tag="1.0.0", publish=True)["tag"], "1.0.0")
        self.assertFalse(plan["publish"])
        self.assertTrue(self.plan("0.1.0-rc.2", publish=True)["prerelease"])
        self.assertEqual(self.plan("0.1.0-rc.2", publish=True)["version_type"], "beta")

    def test_matrix_has_every_target_once(self):
        plan = self.plan()
        included = [target for row in plan["matrix"]["include"] for target in row["targets"].split(",")]
        self.assertCountEqual(included, release.registry())
        self.assertEqual(len(included), len({entry["jar"] for entry in plan["targets"]}))

    def test_unavailable_bcce_profile_fails_before_upload(self):
        plan = self.plan(publish=True)
        rows = [{
            "version_number": f"{e['bcce_version']}+{e['minecraft']}+{e['loader']}",
            "loaders": [e["loader"]],
            "game_versions": [e["minecraft"]],
            "status": "listed",
        } for e in plan["targets"]]
        with patch.object(release, "urlopen", return_value=io.StringIO(json.dumps(rows))):
            release.check_bcce(plan)
        with patch.object(release, "urlopen", return_value=io.StringIO(json.dumps(rows[:-1]))):
            with self.assertRaisesRegex(ValueError, "not publicly available"):
                release.check_bcce(plan)
        rows[-1]["status"] = "draft"
        with patch.object(release, "urlopen", return_value=io.StringIO(json.dumps(rows))):
            with self.assertRaisesRegex(ValueError, "not publicly available"):
                release.check_bcce(plan)

    def test_dry_runs_do_not_generate_upload_actions_and_channels_are_independent(self):
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "action.yml"
            with self.assertRaisesRegex(ValueError, "dry run"):
                release.storefront_action(self.plan(), out)
            plan = self.plan(publish=True)
            release.storefront_action(plan, out)
            action = json.loads(out.read_text())
            self.assertEqual(len(action["runs"]["steps"]), 2 * len(plan["targets"]))
            for site in ("modrinth", "curseforge"):
                steps = [s for s in action["runs"]["steps"] if f"{site}-id" in s["with"]]
                self.assertEqual(len(steps), len(plan["targets"]))
                for step in steps:
                    self.assertIn(f"inputs.{site}_enabled", step["if"])
                    self.assertNotIn("github-token", step["with"])

    def test_manifest_requires_exact_artifacts_and_records_hashes(self):
        plan = self.plan()
        with tempfile.TemporaryDirectory() as tmp:
            directory = Path(tmp)
            with self.assertRaisesRegex(ValueError, "missing release jars"):
                release.verify_all(plan, directory, "f" * 40, "e" * 40)
            for entry in plan["targets"]:
                (directory / entry["jar"]).write_bytes(b"fixture")
            extra = directory / "other.jar"
            extra.touch()
            with self.assertRaisesRegex(ValueError, "other.jar"):
                release.verify_all(plan, directory, "f" * 40, "e" * 40)
            extra.unlink()
            with patch.object(release, "verify") as verify:
                release.verify_all(plan, directory, "f" * 40, "e" * 40)
                self.assertEqual(verify.call_count, len(plan["targets"]))
            manifest = json.loads((directory / "release-manifest.json").read_text())
            self.assertEqual(len(manifest["artifacts"]), len(plan["targets"]))
            self.assertTrue(all(re.fullmatch("[0-9a-f]{64}", e["sha256"]) for e in manifest["artifacts"]))


if __name__ == "__main__":
    unittest.main()
