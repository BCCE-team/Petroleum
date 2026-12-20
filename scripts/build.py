#!/usr/bin/env python3
"""Cross-platform dispatcher for the three checked-in Gradle wrappers."""
import argparse
import os
import subprocess
import sys
from java_selection import build_environment
from materialize_sources import ROOT, registry


def command_for(family, tasks, gradle_args):
    wrapper = ["cmd", "/c", "gradlew.bat"] if os.name == "nt" else ["./gradlew"]
    return wrapper + [*tasks, *gradle_args], ROOT / "builds" / family


def run_family(family, tasks, gradle_args):
    command, cwd = command_for(family, tasks, gradle_args)
    env = build_environment(family)
    print(f"==> {family}: {' '.join(tasks)} on {env['JAVA_HOME']}", flush=True)
    subprocess.run(command, cwd=cwd, env=env, check=True)


def run_target(target, task, gradle_args):
    family = registry()[target]["build.generation"]
    run_family(family, [f":{target}:{task}"], gradle_args)


def main():
    parser = argparse.ArgumentParser(description=__doc__, allow_abbrev=False)
    parser.add_argument("--target", default="all", choices=("all", *registry()))
    parser.add_argument("--list", action="store_true")
    parser.add_argument("task", nargs="?", default="buildAndCollect")
    args, gradle_args = parser.parse_known_args()
    rows = registry()
    if args.list:
        for name, row in rows.items():
            bcce = f"BCCE {row['bcce.version']}" + (" (local development jar)" if row.get("bcce.local_required") == "true" else "")
            print(f"{name:20} {row['build.generation']:7} Java {row['java.version']:2} {bcce}")
        return 0
    selected = list(rows) if args.target == "all" else [args.target]
    if args.target == "all" and args.task.startswith("run"):
        parser.error("Choose one --target for a client or server run.")
    try:
        for family in dict.fromkeys(rows[target]["build.generation"] for target in selected):
            tasks = [f":{target}:{args.task}" for target in selected if rows[target]["build.generation"] == family]
            run_family(family, tasks, gradle_args)
    except (ValueError, OSError, subprocess.CalledProcessError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return getattr(exc, "returncode", 2)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
