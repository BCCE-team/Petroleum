#!/usr/bin/env python3
"""Materialize BCCE-style ordered layers; no Gradle or network needed."""
import argparse
import json
import re
import shutil
from pathlib import Path

from bundle_resources import generate as generate_bundle_resources
from plastic_resources import generate as generate_plastic_resources

ROOT = Path(__file__).resolve().parents[1]
TOKEN = re.compile(r"\$\{([a-z_]+)\}")
METADATA = {"fabric.mod.json", "META-INF/mods.toml", "META-INF/neoforge.mods.toml"}
CRACKED_ASPHALT = "cracked_asphalt"
CRACKED_ASPHALT_VARIANTS = (CRACKED_ASPHALT, *(f"{CRACKED_ASPHALT}_{number}" for number in range(2, 10)))


def properties(name):
    result = {}
    for line in (ROOT / "build-config" / name).read_text(encoding="utf-8").splitlines():
        if line.strip() and not line.lstrip().startswith("#"):
            key, value = line.split("=", 1)
            if key.strip() in result:
                raise ValueError(f"duplicate property: {key}")
            result[key.strip()] = value.strip()
    return result


def registry():
    shared = properties("common.properties")
    config = properties("targets.properties")
    rows = config.pop("targets").split(",")
    if len(set(rows)) != len(rows):
        raise ValueError("duplicate target")
    return {name: {
        **{k.removeprefix("common."): v for k, v in shared.items() if k.startswith("common.")},
        **{k.removeprefix(f"target.{name}."): v for k, v in config.items() if k.startswith(f"target.{name}.")},
    } for name in rows}


def layers(name, row):
    family, loader = row["source.family"], row["source.platform"]
    paths = ["source-shared", f"source-families/{family}", f"source-platforms/{loader}",
             f"source-family-platforms/{family}/{loader}"]
    if downport := row.get("source.downport"):
        paths += [f"source-downports/{family}/{downport}"]
    return [ROOT / p for p in paths + [f"version-src/{name}"]]


def artifact_version(name, row):
    return f"{row['mod.version']}+{name.replace('-', '+')}"


def variables(name, row):
    return {
        "mod_id": row["mod.id"], "mod_name": row["mod.name"], "mod_version": artifact_version(name, row),
        "mod_license": row["mod.license"], "mod_description": row["mod.description"],
        "minecraft_range": row["minecraft.version_range"], "minecraft": row["deps.minecraft"],
        "loader_range": row["loader.version_range"], "forge_range": row.get("forge.version_range", ""),
        "neoforge_range": row.get("neoforge.version_range", ""), "fabric_loader": row.get("deps.fabric_loader", ""),
        "bcce_version": row["bcce.version"], "java_version": row["java.version"],
    }


def add_cracked_asphalt_variants(resources, old):
    namespace = "buildcraftpetroleum"
    assets = resources / "assets" / namespace
    data = resources / "data" / namespace / ("loot_tables" if old else "loot_table") / "blocks"
    tag_dir = "blocks" if old else "block"
    pickaxe_path = resources / f"data/minecraft/tags/{tag_dir}/mineable/pickaxe.json"

    def read(path):
        return json.loads(path.read_text(encoding="utf-8"))

    def write(path, payload):
        path.write_text(json.dumps(payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    templates = (assets / "blockstates", assets / "models/block", assets / "models/item", assets / "items", data)
    pickaxe = read(pickaxe_path)
    for variant in CRACKED_ASPHALT_VARIANTS[1:]:
        for directory in templates:
            template = directory / f"{CRACKED_ASPHALT}.json"
            if directory == assets / "items" and not template.is_file():
                continue
            text = template.read_text(encoding="utf-8")
            (directory / f"{variant}.json").write_text(text.replace(CRACKED_ASPHALT, variant), encoding="utf-8")
        pickaxe["values"].append(f"{namespace}:{variant}")
    write(pickaxe_path, pickaxe)

    smooth_path = data / "asphalt.json"
    smooth = read(smooth_path)
    ordinary = smooth["pools"][0]["entries"][0]["children"][1]
    ordinary.pop("name")
    ordinary["type"] = "minecraft:group"
    ordinary["children"] = [{"type": "minecraft:item", "name": f"{namespace}:{variant}"}
                            for variant in CRACKED_ASPHALT_VARIANTS]
    write(smooth_path, smooth)


def materialize(name, output):
    targets = registry()
    row = targets[name]
    sources = layers(name, row)
    variables_ = variables(name, row)
    output = output.resolve()
    # Restrict deletion to outputs this script owns, and never write inside source layers.
    marker = output / ".petroleum-effective-source"
    if output.exists():
        if marker.is_file() and marker.read_text(encoding="utf-8").strip() == name:
            shutil.rmtree(output)
        elif any(output.iterdir()):
            raise ValueError(f"refusing to overwrite an unrelated directory: {output}")
    output.mkdir(parents=True, exist_ok=True)
    marker.write_text(name + "\n", encoding="utf-8")
    for layer in sources:
        if not layer.is_dir():
            raise ValueError(f"missing source layer: {layer.relative_to(ROOT)}")
        for source in sorted((layer / "src").rglob("*")):
            if source.is_file() and source.name != ".gitkeep":
                dest = output / source.relative_to(layer)
                dest.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(source, dest)
    resources = output / "src/main/resources"
    add_cracked_asphalt_variants(resources, row["source.family"] == "old")
    generate_plastic_resources(resources, row)
    generate_bundle_resources(resources, row)
    for path in METADATA:
        file = resources / path
        if file.is_file():
            file.write_text(TOKEN.sub(lambda match: variables_[match[1]], file.read_text(encoding="utf-8")), encoding="utf-8")
    # Register the distiller preview and common multiblock guard independently of bundle configuration.
    distiller_mixin = "buildcraftpetroleum.distiller.mixins.json"
    integrity_mixin = "buildcraftpetroleum.integrity.mixins.json"
    loader = row["source.platform"]
    common_mixins = [distiller_mixin, integrity_mixin, "buildcraftpetroleum.engine.mixins.json"]
    if loader == "fabric":
        file = resources / "fabric.mod.json"
        meta = json.loads(file.read_text(encoding="utf-8"))
        meta["entrypoints"]["client"].append("buildcraft.petroleum.DistillerPreviewEntrypoint")
        meta.setdefault("mixins", []).extend(common_mixins)
        file.write_text(json.dumps(meta, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    elif loader == "neoforge":
        file = resources / "META-INF/neoforge.mods.toml"
        with file.open("a", encoding="utf-8") as stream:
            for config in common_mixins:
                stream.write('\n[[mixins]]\nconfig="' + config + '"\n')
    # Keep one resource descriptor even on modern targets with fractional formats.
    fmt = json.loads(row["pack.resource_format"])
    pack = {"description": row["mod.name"] + " resources", "pack_format": fmt}
    if row["deps.minecraft"] == "1.21.11":
        # The 75 resource format still requires the legacy supported_formats field.
        # Match BCCE's dual resource/data pack descriptor on this target.
        pack.update(supported_formats=[fmt, 81],
                    **{"forge:resource_pack_format": fmt,
                       "forge:data_pack_format": json.loads(row["pack.data_format"])})
    elif row["build.generation"] == "26.X":
        pack.update(min_format=fmt, max_format=fmt)
    (resources / "pack.mcmeta").write_text(json.dumps({"pack": pack}, indent=2) + "\n", encoding="utf-8")
    return output


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("target", choices=registry())
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    materialize(args.target, args.output)
