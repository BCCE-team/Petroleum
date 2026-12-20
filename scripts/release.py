#!/usr/bin/env python3
"""Build a release plan and audit artifacts without performing uploads."""
import argparse
import hashlib
import json
import re
from collections import defaultdict
from pathlib import Path
from urllib.request import Request, urlopen

from materialize_sources import artifact_version, properties, registry
from validate_targets import validate
from verify_jar import verify


VERSION = re.compile(r"(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]*)(?:-(SNAPSHOT|alpha\.[0-9]+|beta\.[0-9]+|rc\.[0-9]+))?\Z")
SHA = re.compile(r"[0-9a-f]{40}\Z")
MC_PUBLISH = "Kira-NT/mc-publish@c23376546a97f5ba7984e94445da359459b14419"  # v3.3


def release_plan(tag=None, *, publish=False):
    rows = registry()
    version = properties("common.properties")["common.mod.version"]
    tag = tag or f"v{version}"
    match = VERSION.fullmatch(version)
    if not match or tag not in (version, f"v{version}"):
        raise ValueError(f"release tag must match the configured version ({version}); optionally prefix it with v")
    qualifier = match.group(1)
    if qualifier == "SNAPSHOT" and publish:
        raise ValueError("SNAPSHOT versions are for dry runs only; set an explicit release version")
    grouped = defaultdict(list)
    entries = []
    for target, row in rows.items():
        artifact = artifact_version(target, row)
        entry = {
            "target": target,
            "generation": row["build.generation"],
            "minecraft": row["deps.minecraft"],
            "loader": row["source.platform"],
            "bcce_project": row["bcce.project"],
            "bcce_version": row["bcce.version"],
            "bcce_local_only": row.get("bcce.local_required") == "true",
            "version": artifact,
            "jar": f"BuildCraft-Petroleum-{artifact}.jar",
        }
        grouped[entry["generation"]].append(target)
        entries.append(entry)

    return {
        "tag": tag, "version": version, "publish": publish,
        "prerelease": bool(qualifier),
        "version_type": "release" if not qualifier else ("beta" if qualifier.startswith(("beta.", "rc.")) else "alpha"),
        "targets": entries,
        "matrix": {"include": [{"generation": generation, "java": "17" if generation == "old" else "25",
                                "targets": ",".join(targets)}
                               for generation, targets in grouped.items()]},
    }


def read_plan(file):
    plan = json.loads(file.read_text(encoding="utf-8"))
    if plan != release_plan(plan["tag"], publish=plan["publish"]):
        raise ValueError("the saved plan does not match the canonical version/target registry")
    return plan


def check_bcce(plan):
    """Refuse to advertise targets whose required BCCE version isn't publicly available."""
    by_project = defaultdict(list)
    for entry in plan["targets"]:
        by_project[entry["bcce_project"]].append(entry)
    missing = []
    for project, entries in by_project.items():
        if not re.fullmatch(r"[a-zA-Z0-9]+", project):
            raise ValueError(f"invalid BCCE project ID: {project}")
        req = Request(f"https://api.modrinth.com/v2/project/{project}/version",
                      headers={"User-Agent": "BuildCraft-Petroleum/release-preflight"})
        with urlopen(req, timeout=30) as response:
            versions = {row["version_number"]: row for row in json.load(response)}
        for entry in entries:
            version = f"{entry['bcce_version']}+{entry['minecraft']}+{entry['loader']}"
            record = versions.get(version)
            if (not record or entry["loader"] not in record["loaders"] or
                    entry["minecraft"] not in record["game_versions"] or
                    record.get("status", "listed") != "listed"):
                missing.append(f"{entry['target']} ({version})")
    if missing:
        raise ValueError("publication blocked; these exact BCCE builds are not publicly available: " + ", ".join(missing))


def verify_all(plan, directory, source_sha, localizations_sha):
    expected = {entry["jar"] for entry in plan["targets"]}
    found = {file.name for file in directory.glob("*.jar")}
    if expected != found:
        raise ValueError(f"missing release jars: {sorted(expected - found)}; unexpected release jars: {sorted(found - expected)}")
    if not SHA.fullmatch(source_sha) or not SHA.fullmatch(localizations_sha):
        raise ValueError("source and localizations revisions must be full commit SHAs")
    checksums = []
    entries = []
    for entry in plan["targets"]:
        jar = directory / entry["jar"]
        verify(entry["target"], jar)
        with jar.open("rb") as stream:
            checksum = hashlib.file_digest(stream, "sha256").hexdigest()
        checksums.append(f"{checksum}  {jar.name}")
        entries.append({**entry, "sha256": checksum, "bytes": jar.stat().st_size})
    (directory / "SHA256SUMS.txt").write_text("\n".join(checksums) + "\n", encoding="utf-8")
    (directory / "release-manifest.json").write_text(json.dumps({
        "tag": plan["tag"], "source_sha": source_sha, "localizations_sha": localizations_sha, "artifacts": entries,
    }, indent=2) + "\n", encoding="utf-8")


def storefront_action(plan, output):
    if not plan["publish"]:
        raise ValueError("a dry run cannot generate a storefront upload action")
    descriptions = {
        "modrinth_enabled": "Opt in to Modrinth", "modrinth_id": "Petroleum Modrinth project ID",
        "modrinth_token": "Modrinth token",
        "curseforge_enabled": "Opt in to CurseForge", "curseforge_id": "Petroleum CurseForge project ID",
        "curseforge_token": "CurseForge token",
    }
    inputs = {key: {"description": value, "required": False, "default": "false" if key.endswith("_enabled") else ""}
              for key, value in descriptions.items()}
    steps = []
    for entry in plan["targets"]:
        for site in ("modrinth", "curseforge"):
            deps = [f"{entry['bcce_project']}(required)" if site == "modrinth" else "1592400(required)"]
            if entry["loader"] == "fabric":
                deps.append("P7dR8mSH(required)" if site == "modrinth" else "306612(required)")
            steps.append({
                "name": f"Publish {entry['target']} on {site}",
                "if": "${{ inputs." + site + "_enabled == 'true' }}",
                "uses": MC_PUBLISH,
                "with": {
                    f"{site}-id": "${{ inputs." + site + "_id }}",
                    f"{site}-token": "${{ inputs." + site + "_token }}",
                    f"{site}-dependencies": "\n".join(deps),
                    "files": f"release/{entry['jar']}", "name": f"BuildCraft Petroleum {entry['version']}",
                    "version": entry["version"], "version-type": plan["version_type"],
                    "loaders": entry["loader"], "game-versions": entry["minecraft"],
                    "game-version-filter": "none", "environment": "client | server",
                    "changelog": "See the matching GitHub Release for changes and verification details.",
                },
            })
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps({
        "name": "Publish Petroleum storefronts",
        "description": "Publish verified versions sequentially, only to enabled storefronts",
        "inputs": inputs, "runs": {"using": "composite", "steps": steps},
    }, indent=2) + "\n", encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    plan_parser = sub.add_parser("plan")
    plan_parser.add_argument("--tag")
    plan_parser.add_argument("--publish", action="store_true")
    plan_parser.add_argument("--output", type=Path)
    plan_parser.add_argument("--github-output", type=Path)
    for command in ("check-bcce", "verify-all", "storefront-action"):
        sub.add_parser(command).add_argument("--plan", type=Path, required=True)
    verify_parser = sub.choices["verify-all"]
    verify_parser.add_argument("--directory", type=Path, required=True)
    verify_parser.add_argument("--source-sha", required=True)
    verify_parser.add_argument("--localizations-sha", required=True)
    sub.choices["storefront-action"].add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    try:
        if args.command == "plan":
            validate()
            plan = release_plan(args.tag, publish=args.publish)
            body = json.dumps(plan, indent=2) + "\n"
            if args.output:
                args.output.parent.mkdir(parents=True, exist_ok=True)
                args.output.write_text(body, encoding="utf-8")
            else:
                print(body, end="")
            if args.github_output:
                with args.github_output.open("a", encoding="utf-8") as file:
                    print(f"matrix={json.dumps(plan['matrix'], separators=(',', ':'))}", file=file)
                    for key in ("tag", "prerelease", "publish"):
                        value = plan[key]
                        print(f"{key}={str(value).lower() if isinstance(value, bool) else value}", file=file)
        else:
            plan = read_plan(args.plan)
            if args.command == "check-bcce":
                check_bcce(plan)
            elif args.command == "verify-all":
                verify_all(plan, args.directory, args.source_sha, args.localizations_sha)
            else:
                storefront_action(plan, args.output)
    except (ValueError, KeyError, OSError) as exc:
        parser.exit(1, f"Release validation failed: {exc}\n")


if __name__ == "__main__":
    main()
