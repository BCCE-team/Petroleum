#!/usr/bin/env python3
"""Check all layer/materialization/loader descriptors and emit the CI matrix."""
import argparse
import json
import tempfile
import tomllib
from pathlib import Path
from materialize_sources import ROOT, artifact_version, materialize, properties, registry

def require(test, name, message):
    if not test:
        raise ValueError(f"{name}: {message}")


def validate():
    rows = registry()
    generations = properties("generations.properties")["generations"].split(",")
    for generation in generations:
        root = ROOT / "builds" / generation
        require((root / "gradle/wrapper/gradle-wrapper.jar").is_file(), generation, "wrapper missing")
        selector = dict(line.split("=", 1) for line in (root / "targets.properties").read_text().splitlines() if "=" in line and not line.startswith("#"))
        require(selector["generation"] == generation and rows[selector["vcsTarget"]]["build.generation"] == generation,
                generation, "invalid active target")
    require("source.family" in next(iter(rows.values())), "registry", "source family missing")
    with tempfile.TemporaryDirectory() as tmp:
        for name, row in rows.items():
            loader = row["source.platform"]
            require(row["build.generation"] in generations, name, "unknown generation")
            require(name == row["deps.minecraft"] + "-" + loader, name, "target mismatches Minecraft/loader")
            require((ROOT / "builds" / row["build.generation"] / f"build.{loader}.gradle").is_file(), name, "no loader shim")
            expected_downport = {"1.21.1": "1.21.1", "26.4": "26.4", "26.4.1": "26.4"}.get(row["deps.minecraft"])
            require(row.get("source.downport") == expected_downport, name, "incorrect downport")
            effective = materialize(name, Path(tmp) / name)
            src = effective / "src/main"
            res = src / "resources"
            require((src / "java/buildcraft/petroleum/Petroleum.java").is_file(), name, "common bootstrap missing")
            platforms = {p.stem for p in (src / "java/buildcraft/petroleum").glob("Petroleum*.java")
                         if p.stem.startswith(("PetroleumForge", "PetroleumFabric", "PetroleumNeoForge"))}
            expected = {
                "fabric": {"PetroleumFabric", "PetroleumFabricClient"},
                "forge": {"PetroleumForge"},
                "neoforge": {"PetroleumNeoForge"},
            }[loader]
            require(platforms == expected, name, "wrong loader source isolation")
            verify_metadata(name, row, res)
    return rows


def verify_metadata(name, row, resources):
    loader = row["source.platform"]
    paths = {"fabric": "fabric.mod.json", "forge": "META-INF/mods.toml", "neoforge": "META-INF/neoforge.mods.toml"}
    require([method for method, path in paths.items() if (resources / path).is_file()] == [loader], name, "one loader descriptor required")
    text = (resources / paths[loader]).read_text()
    require("${" not in text, name, "unexpanded placeholder")
    if loader == "fabric":
        meta = json.loads(text)
        require("buildcraft.petroleum.PetroleumFabric" in meta["entrypoints"]["main"], name, "Fabric entry point missing")
        require("buildcraft.petroleum.PetroleumFabricClient" in meta["entrypoints"].get("client", ()),
                name, "Fabric fluid renderer entry point missing")
        require("petroleum.asphalt.mixins.json" not in meta.get("mixins", ()), name, "obsolete asphalt mixin in Fabric descriptor")
        require(meta["id"] == row["mod.id"] and meta["version"] == artifact_version(name, row), name, "wrong identity")
        require(meta["depends"]["buildcraftlib"] == ">=" + row["bcce.version"], name, "BCCE dependency not mandatory")
        require(meta["depends"]["minecraft"] == "=" + row["deps.minecraft"], name, "wrong Minecraft version")
    else:
        meta = tomllib.loads(text)
        require(meta["mods"][0]["modId"] == row["mod.id"] and meta["mods"][0]["version"] == artifact_version(name, row), name, "wrong identity")
        require(not any(mixin.get("config") == "petroleum.asphalt.mixins.json" for mixin in meta.get("mixins", ())),
                name, "obsolete asphalt mixin in loader descriptor")
        deps = {d["modId"]: d for d in meta["dependencies"][row["mod.id"]]}
        require(deps["buildcraftlib"]["versionRange"] == "[" + row["bcce.version"] + ",)", name, "wrong BCCE range")
        d = deps["buildcraftlib"]
        require(d.get("mandatory") is True or d.get("type") == "required", name, "BCCE dependency not mandatory")
        require(deps["minecraft"]["versionRange"] == row["minecraft.version_range"], name, "wrong Minecraft range")
    pack = json.loads((resources / "pack.mcmeta").read_text())
    require(pack["pack"]["pack_format"] == json.loads(row["pack.resource_format"]), name, "wrong resource format")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--ci-matrix", action="store_true")
    args = parser.parse_args()
    rows = validate()
    if args.ci_matrix:
        print(json.dumps({"include": [{"target": t, "generation": r["build.generation"], "java": "17" if r["build.generation"] == "old" else "25"}
                                     for t, r in rows.items()]}, separators=(",", ":")))
    else:
        print(f"Validated {len(rows)} loader/target descriptors and their source layers.")
