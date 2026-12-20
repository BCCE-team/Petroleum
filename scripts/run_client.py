"""Launcher used by all checked-in IntelliJ client profiles."""
import argparse
import subprocess
import sys
from build import run_target
from materialize_sources import registry


def select_target(minecraft, loader):
    rows = registry()
    if minecraft in rows and loader == "auto":
        return minecraft
    if loader == "auto":
        for candidate in ("neoforge", "forge", "fabric"):
            if f"{minecraft}-{candidate}" in rows:
                return f"{minecraft}-{candidate}"
    elif f"{minecraft}-{loader}" in rows:
        return f"{minecraft}-{loader}"
    raise ValueError(f"Unknown Minecraft/loader selection: {minecraft} / {loader}")


def main():
    parser = argparse.ArgumentParser(description=__doc__, allow_abbrev=False)
    parser.add_argument("version", help="Minecraft version or loader-qualified target")
    parser.add_argument("--loader", "-Loader", choices=("auto", "forge", "neoforge", "fabric"), default="auto")
    parser.add_argument("--print-target", action="store_true", help="Validate the launch selection without starting Gradle")
    args, gradle_args = parser.parse_known_args()
    try:
        target = select_target(args.version, args.loader)
        if args.print_target:
            print(target)
        else:
            run_target(target, "runClient", gradle_args)
        return 0
    except (ValueError, OSError, subprocess.CalledProcessError) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return getattr(exc, "returncode", 2)


if __name__ == "__main__":
    raise SystemExit(main())
