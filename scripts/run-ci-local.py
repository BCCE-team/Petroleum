#!/usr/bin/env python3
"""Run the same scaffold gates locally as in CI, with logs and a dry-run plan."""
import argparse
import datetime as dt
import json
import re
import shlex
import shutil
import subprocess
import sys
from pathlib import Path

from materialize_sources import ROOT, artifact_version, registry

PYTHON = sys.executable
LOG_ROOT = ROOT / "logs/ci-local"


def plan(targets, validate_only, gradle_args):
    steps = [
        ("validate-targets", [PYTHON, "scripts/validate_targets.py"]),
        ("validate-idea", [PYTHON, "scripts/idea_client_configs.py", "--check"]),
        ("validate-localizations", [PYTHON, "scripts/embed_localizations.py", "validate-sources"]),
        ("test-tooling", [PYTHON, "-m", "unittest", "discover", "-s", "scripts/tests", "-v"]),
        ("test-release-plan", [PYTHON, "scripts/release_tests.py"]),
    ]
    if not validate_only:
        for target in targets:
            steps += [
                (f"build-{target}", [PYTHON, "scripts/build.py", "--target", target, "buildAndCollect", *gradle_args]),
                (f"verify-{target}", [PYTHON, "scripts/verify_jar.py", target]),
            ]
    return steps


def run_step(command, logfile):
    with logfile.open("w", encoding="utf-8") as log:
        log.write("$ " + shlex.join(command) + "\n")
        with subprocess.Popen(command, cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                              text=True, encoding="utf-8", errors="replace") as job:
            for line in job.stdout:
                print(line, end="")
                log.write(line)
            return job.wait()


def main():
    parser = argparse.ArgumentParser(description=__doc__, allow_abbrev=False)
    parser.add_argument("--target", action="append", choices=registry(), help="Repeat to limit the build matrix.")
    parser.add_argument("--validate-only", action="store_true", help="No Gradle, game or network access.")
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--list-steps", action="store_true")
    parser.add_argument("--from", dest="from_step", help="Start at the named step in --list-steps.")
    parser.add_argument("--run-id", default=dt.datetime.now(dt.timezone.utc).strftime("%Y%m%dT%H%M%SZ"))
    parser.add_argument("--offline", action="store_true", help="Pass --offline to Gradle.")
    parser.add_argument("--gradle-arg", action="append", default=[], help="Extra wrapper argument, e.g. --gradle-arg=-PbcceJar=...")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-zA-Z0-9][a-zA-Z0-9_.-]{0,80}", args.run_id) or args.run_id.endswith("."):
        parser.error("run-id must be a portable single directory name")
    targets = list(dict.fromkeys(args.target or registry()))
    steps = plan(targets, args.validate_only, ["--no-daemon", *(["--offline"] if args.offline else []), *args.gradle_arg])
    if args.from_step:
        names = [name for name, _ in steps]
        if args.from_step not in names:
            parser.error(f"unknown starting step: {args.from_step}")
        steps = steps[names.index(args.from_step):]
    if args.list_steps or args.dry_run:
        for name, command in steps:
            print(f"{name}: {shlex.join(command)}" if args.dry_run else name)
        return 0
    output = LOG_ROOT / args.run_id
    try:
        output.mkdir(parents=True, exist_ok=False)
    except FileExistsError:
        parser.error(f"run-id already exists: {args.run_id}")
    report = {"run_id": args.run_id, "targets": targets, "validate_only": args.validate_only, "steps": []}
    for name, command in steps:
        print(f"==> {name}", flush=True)
        try:
            code = run_step(command, output / f"{name}.log")
        except OSError as exc:
            code = 2
            (output / f"{name}.log").write_text(str(exc) + "\n", encoding="utf-8")
        report["steps"].append({"name": name, "command": command, "exit_code": code})
        if code == 0 and name.startswith("verify-"):
            target = name.removeprefix("verify-")
            jar = ROOT / "artifacts" / f"BuildCraft-Petroleum-{artifact_version(target, registry()[target])}.jar"
            (output / "artifacts").mkdir(exist_ok=True)
            shutil.copyfile(jar, output / "artifacts" / jar.name)
        (output / "summary.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
        if code:
            print(f"FAILED: {name}. Logs: {output}", file=sys.stderr)
            return code
    print(f"PASS: {len(steps)} steps. Logs: {output}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
