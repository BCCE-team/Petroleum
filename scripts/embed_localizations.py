#!/usr/bin/env python3
"""Stage optional Petroleum translations from BCCE-team/Localizations."""

from __future__ import annotations

import argparse
from collections import Counter
import json
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
from uuid import uuid4
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_REMOTE = "https://github.com/BCCE-team/Localizations.git"
SECTION = Path("buildcraftpetroleum/lang")
DESTINATION = Path("assets/buildcraftpetroleum/lang")
ENGLISH = ROOT / "source-shared/src/main/resources" / DESTINATION / "en_us.json"
LOCALE = re.compile(r"[a-z]{2,3}_[a-z]{2,3}")
MARKER = ".petroleum-localizations-stage"
CACHE_MARKER = ".petroleum-localizations-cache.json"


class LocalizationError(ValueError):
    """Invalid translation or unsafe staging path."""


def parse_translations(path: Path) -> dict[str, str]:
    def unique_keys(items: list[tuple[str, object]]) -> dict[str, object]:
        data = {}
        for key, value in items:
            if key in data:
                raise LocalizationError(f"duplicate key {key!r} in {path}")
            data[key] = value
        return data

    try:
        data = json.loads(path.read_text(encoding="utf-8-sig"), object_pairs_hook=unique_keys)
    except (UnicodeError, json.JSONDecodeError) as exc:
        raise LocalizationError(f"invalid JSON in {path}: {exc}") from exc
    if not isinstance(data, dict) or any(not isinstance(value, str) for value in data.values()):
        raise LocalizationError(f"expected a JSON object with string translations: {path}")
    return data


def translations(source: Path | None, english: Path) -> dict[str, Path]:
    parse_translations(english)
    if source is None:
        return {}
    section = source / SECTION
    if any((source / subdir).is_symlink() for subdir in (SECTION.parent, SECTION)):
        raise LocalizationError(f"symlink not allowed for localization section: {section}")
    if not section.exists():
        return {}
    if not section.is_dir():
        raise LocalizationError(f"localization section is not a directory: {section}")

    result = {}
    for file in sorted(section.glob("*.json")):
        if file.name == "en_us.json":
            continue  # The code repository is the sole source of English text.
        if file.is_symlink() or not file.is_file() or not LOCALE.fullmatch(file.stem):
            raise LocalizationError(f"unexpected language resource: {file}")
        parse_translations(file)
        result[(DESTINATION / file.name).as_posix()] = file
    return result


def git(cwd: Path, *args: str) -> str:
    result = subprocess.run(
        ["git", "-c", "core.hooksPath=" + str(cwd / ".git" / "disabled-hooks"), *args],
        cwd=cwd,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        encoding="utf-8",
        errors="replace",
        timeout=120,
        check=False,
    )
    if result.returncode:
        raise LocalizationError(f"git {args[0]} failed: {result.stderr.strip()}")
    return result.stdout.strip()


def resolve_path(root: Path, value: str | Path) -> Path:
    path = Path(value).expanduser()
    return (path if path.is_absolute() else root / path).resolve()


def use_checkout(root: Path, value: str | Path) -> Path:
    path = resolve_path(root, value)
    if not path.is_dir():
        raise LocalizationError(f"localization checkout does not exist: {path}")
    return path


def cache_matches(cache: Path, remote: str, ref: str) -> bool:
    marker = cache / CACHE_MARKER
    if not marker.is_file() or not (cache / ".git").is_dir():
        return False
    entry = json.loads(marker.read_text(encoding="utf-8"))
    return entry == {"remote": remote, "ref": ref, "revision": git(cache, "rev-parse", "HEAD")}


def protect_sources(path: Path, root: Path, english: Path, source: Path | None = None) -> None:
    protected = [root / name for name in (
        "source-shared", "source-families", "source-platforms",
        "source-family-platforms", "source-downports", "version-src",
    )]
    if source is not None:
        protected.append(source)
    if path == root or path in root.parents or any(
        path == folder or path in folder.parents or folder in path.parents for folder in protected
    ) or path == english or path in english.parents:
        raise LocalizationError(f"localization staging must not overwrite sources: {path}")


def resolve_source(args: argparse.Namespace) -> Path | None:
    if args.source:
        return use_checkout(args.root, args.source)
    # A release can provide a pinned checkout, while a development checkout can
    # use the existing BCCE sibling convention without making a network request.
    for candidate in (
        args.root / "build" / "external" / "localizations",
        args.root.parent / "Localizations",
        args.root.parent / "Localizations-main",
    ):
        if (candidate / SECTION).is_dir():
            return candidate.resolve()
    if not args.fetch:
        return None

    cache = resolve_path(args.root, args.cache)
    protect_sources(cache, args.root, resolve_path(args.root, args.english))
    if args.offline:
        return cache if cache_matches(cache, args.remote, args.ref) else None
    if cache.exists() and not (cache / CACHE_MARKER).is_file():
        raise LocalizationError(f"refusing to overwrite an unrelated localization checkout: {cache}")
    cache.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="petroleum-localizations-fetch-", dir=cache.parent) as tmp:
        checkout = Path(tmp) / "checkout"
        checkout.mkdir()
        git(checkout, "init", "--quiet")
        git(checkout, "fetch", "--quiet", "--no-tags", "--depth=1", "--", args.remote, args.ref)
        git(checkout, "checkout", "--quiet", "--detach", "FETCH_HEAD")
        (checkout / CACHE_MARKER).write_text(
            json.dumps({"remote": args.remote, "ref": args.ref, "revision": git(checkout, "rev-parse", "HEAD")}) + "\n",
            encoding="utf-8",
        )
        if cache.exists():
            shutil.rmtree(cache)
        shutil.move(checkout, cache)
    return cache


def stage(args: argparse.Namespace) -> None:
    source = resolve_source(args)
    english = resolve_path(args.root, args.english)
    resources = translations(source, english)
    output = resolve_path(args.root, args.output)
    protect_sources(output, args.root, english, source)
    if output.exists() and (
        not output.is_dir() or (any(output.iterdir()) and not (output / MARKER).is_file())
    ):
        raise LocalizationError(f"refusing to overwrite an unrelated output directory: {output}")

    output.parent.mkdir(parents=True, exist_ok=True)
    temporary = output.parent / f"petroleum-localizations-stage-{uuid4().hex}"
    temporary.mkdir()
    try:
        (temporary / MARKER).touch()
        for resource, original in resources.items():
            dest = temporary / resource
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(original, dest)
        if output.exists():
            shutil.rmtree(output)
        temporary.rename(output)
    finally:
        if temporary.exists():
            shutil.rmtree(temporary)
    print(f"Petroleum localizations: staged {len(resources)} external language file(s)")


def verify_jar(args: argparse.Namespace) -> None:
    source = use_checkout(args.root, args.source) if args.source else None
    english = resolve_path(args.root, args.english)
    resources = translations(source, english)
    prefix = DESTINATION.as_posix() + "/"
    english_name = prefix + "en_us.json"
    with ZipFile(args.jar) as jar:
        counts = Counter(name for name in jar.namelist() if name.startswith(prefix) and name.endswith(".json"))
        expected = {*resources, english_name}
        if counts.keys() != expected or any(n != 1 for n in counts.values()):
            raise LocalizationError(f"unexpected, missing or duplicated language entries in {args.jar}: {dict(counts)}")
        for name, original in {**resources, english_name: english}.items():
            if jar.read(name) != original.read_bytes():
                raise LocalizationError(f"unexpected translation bytes in {args.jar}: {name}")
    print(f"Petroleum localizations: verified en_us and {len(resources)} imported language file(s) in {args.jar}")


def validate_sources(root: Path) -> None:
    """Keep English in the shared layer and every imported locale out of Git."""
    roots = ("source-shared", "source-families", "source-platforms",
             "source-family-platforms", "source-downports", "version-src")
    english = root / "source-shared/src/main/resources" / DESTINATION / "en_us.json"
    parse_translations(english)
    for layer in roots:
        for path in (root / layer).glob(f"**/src/main/resources/{DESTINATION.as_posix()}/*.json"):
            if path != english:
                raise LocalizationError(f"only shared en_us.json belongs in Petroleum sources: {path}")
    print("Petroleum localizations: source tree contains only canonical en_us")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    staging = commands.add_parser("stage")
    staging.add_argument("--output", type=Path, required=True)
    staging.add_argument("--cache", type=Path, default=Path("build/external/localizations-cache"))
    staging.add_argument("--remote", default=DEFAULT_REMOTE)
    staging.add_argument("--ref", default="main")
    staging.add_argument("--fetch", action="store_true", help="allow fetching the external localization repository")
    staging.add_argument("--offline", action="store_true", help="use explicit, discovered or cached sources without fetching")
    verification = commands.add_parser("verify-jar")
    verification.add_argument("--jar", type=Path, required=True)
    source_check = commands.add_parser("validate-sources")
    source_check.add_argument("--root", type=Path, default=ROOT)
    for command in (staging, verification):
        command.add_argument("--root", type=Path, default=ROOT)
        command.add_argument("--english", type=Path, default=ENGLISH)
        command.add_argument("--source", type=Path, help="external checkout (overrides discovery and fetching)")
    args = parser.parse_args(argv)
    args.root = args.root.resolve()
    try:
        if args.command == "validate-sources":
            validate_sources(args.root)
        else:
            (stage if args.command == "stage" else verify_jar)(args)
    except (OSError, ValueError, subprocess.TimeoutExpired) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
