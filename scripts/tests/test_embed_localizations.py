import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest
from zipfile import ZipFile

SCRIPT = Path(__file__).resolve().parents[1] / "embed_localizations.py"
SECTION = Path("buildcraftpetroleum/lang")
DESTINATION = Path("assets/buildcraftpetroleum/lang")
ENGLISH = b'{"petroleum.sample":"Petroleum"}\n'


class LocalizationsTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        base = Path(temporary.name)
        self.root = base / "Petroleum"
        self.root.mkdir()
        self.english = self.root / "source-shared/en_us.json"
        self.english.parent.mkdir()
        self.english.write_bytes(ENGLISH)
        self.output = self.root / "build/stage"
        self.source = base / "External"
        self.source.mkdir()
        self.cache = self.root / "build/checkout"
        self.jar = base / "output.jar"

    def run_script(self, action, *options, succeeds=True):
        result = subprocess.run(
            [sys.executable, str(SCRIPT), action, "--root", str(self.root),
             "--english", str(self.english), *map(str, options)],
            text=True, capture_output=True, check=False,
        )
        self.assertEqual(result.returncode == 0, succeeds, result.stdout + result.stderr)
        return result

    def stage(self, *options, succeeds=True):
        return self.run_script("stage", "--output", self.output, "--cache", self.cache,
                               *options, succeeds=succeeds)

    def lang(self, name, data=b'{"petroleum.sample":"Translation"}\n'):
        file = self.source / SECTION / name
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_bytes(data)
        return file

    def test_absent_section_and_explicit_empty_checkout_are_noop(self):
        for options in ((), ("--source", self.source), ("--fetch", "--offline")):
            with self.subTest(options=options):
                self.assertIn("staged 0", self.stage(*options).stdout)
                self.assertEqual(list(self.output.rglob("*.json")), [])
        self.assertFalse(self.cache.exists())

    def test_stage_only_project_languages_and_clean_stale(self):
        fr = self.lang("fr_fr.json", '{"petroleum.sample":"Pétrole"}\n'.encode())
        self.lang("en_us.json", b"do not even parse external en_us")
        (self.source / "buildcraft/lang").mkdir(parents=True)
        (self.source / "buildcraft/lang/ru_ru.json").write_text('{"other.mod":"other"}')
        self.assertIn("staged 1", self.stage("--source", self.source).stdout)
        imported = self.output / DESTINATION / fr.name
        self.assertEqual(imported.read_bytes(), fr.read_bytes())
        self.assertEqual(self.english.read_bytes(), ENGLISH)
        shutil.rmtree(self.source / SECTION)
        self.assertIn("staged 0", self.stage("--source", self.source).stdout)
        self.assertFalse(imported.exists())

    def test_sibling_discovery_and_explicit_override(self):
        self.source.rename(self.source.parent / "Localizations")
        self.source = self.source.parent / "Localizations"
        self.lang("de_de.json")
        self.assertIn("staged 1", self.stage("--offline").stdout)
        explicit = self.root.parent / "Empty"
        explicit.mkdir()
        self.assertIn("staged 0", self.stage("--source", explicit, "--offline").stdout)

    def test_bad_input_not_allowed_and_previous_output_preserved(self):
        good = self.lang("de_de.json")
        self.stage("--source", self.source)
        staged = self.output / DESTINATION / good.name
        for name, value in (("bad-naming.json", b"{}"), ("ru_ru.json", b'{"k":1}'),
                            ("ru_ru.json", b'{"k":"one","k":"two"}'), ("ru_ru.json", b"}")):
            with self.subTest(name=name, value=value):
                invalid = self.lang(name, value)
                self.stage("--source", self.source, succeeds=False)
                self.assertEqual(staged.read_bytes(), good.read_bytes())
                invalid.unlink()

    def test_cannot_overwrite_canonical_or_unrelated_paths(self):
        self.lang("de_de.json")
        self.output = self.english.parent / "unsafe"
        self.stage("--source", self.source, succeeds=False)
        self.assertFalse(self.output.exists())
        self.output = self.root / "unrelated"
        self.output.mkdir()
        important = self.output / "keep.txt"
        important.write_text("keep me")
        self.stage(succeeds=False)
        self.assertEqual(important.read_text(), "keep me")

    def test_jar_verification_rejects_stale_translations(self):
        translation = self.lang("de_de.json")
        with ZipFile(self.jar, "w") as archive:
            archive.writestr((DESTINATION / "en_us.json").as_posix(), ENGLISH)
            archive.writestr((DESTINATION / translation.name).as_posix(), translation.read_bytes())
        self.run_script("verify-jar", "--source", self.source, "--jar", self.jar)
        self.run_script("verify-jar", "--jar", self.jar, succeeds=False)

    def test_validate_sources_rejects_any_noncanonical_locale(self):
        english = self.root / "source-shared/src/main/resources" / DESTINATION / "en_us.json"
        english.parent.mkdir(parents=True)
        english.write_bytes(ENGLISH)
        args = [sys.executable, str(SCRIPT), "validate-sources", "--root", str(self.root)]
        subprocess.run(args, capture_output=True, check=True)
        version_locale = self.root / "version-src/26.4-fabric/src/main/resources" / DESTINATION / "ru_ru.json"
        version_locale.parent.mkdir(parents=True)
        version_locale.write_bytes(b"{}")
        self.assertIn(b"only shared en_us.json belongs", subprocess.run(args, capture_output=True, check=False).stderr)

    @unittest.skipUnless(shutil.which("git"), "git is needed for an opt-in fetch")
    def test_opt_in_pinned_fetch_and_correct_offline_cache(self):
        self.lang("de_de.json")

        def git(*args):
            env = dict(os.environ, GIT_AUTHOR_NAME="Fixture", GIT_AUTHOR_EMAIL="fixture@example.invalid",
                       GIT_COMMITTER_NAME="Fixture", GIT_COMMITTER_EMAIL="fixture@example.invalid")
            return subprocess.check_output(["git", "-C", str(self.source), *args], env=env, text=True).strip()

        git("init", "--quiet")
        git("add", ".")
        git("commit", "--quiet", "-m", "Fixture")
        revision = git("rev-parse", "HEAD")
        knobs = ("--fetch", "--remote", self.source, "--ref", revision)
        self.assertIn("staged 1", self.stage(*knobs).stdout)
        self.assertIn("staged 1", self.stage(*knobs, "--offline").stdout)
        self.assertIn("staged 0", self.stage("--fetch", "--remote", self.source, "--ref",
                                             "a-new-ref", "--offline").stdout)


if __name__ == "__main__":
    unittest.main()
