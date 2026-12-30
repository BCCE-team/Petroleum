#!/usr/bin/env python3
"""Check the exact distribution artifact without launching Minecraft."""
import argparse
import json
import struct
import tempfile
from pathlib import Path
from zipfile import ZipFile
from materialize_sources import CRACKED_ASPHALT_VARIANTS, ROOT, artifact_version, registry
from validate_targets import require, verify_metadata


def verify(target, jar):
    row = registry()[target]
    with ZipFile(jar) as z, tempfile.TemporaryDirectory() as tmp:
        require(z.testzip() is None, target, "damaged jar")
        names = set(z.namelist())
        prefix = "buildcraft/petroleum/"
        main = prefix + "Petroleum.class"
        loader_classes = {
            "forge": {"PetroleumForge.class"},
            "neoforge": {"PetroleumNeoForge.class"},
            "fabric": {"PetroleumFabric.class", "PetroleumFabricClient.class"},
        }
        expected_loaders = {prefix + item for item in loader_classes[row["source.platform"]]}
        known_loaders = {prefix + item for group in loader_classes.values() for item in group}
        require({main, prefix + "Bitumen.class"} <= names, target, "Petroleum or bitumen code missing")
        require(names & known_loaders == expected_loaders, target, "missing or foreign loader bootstrap in jar")
        loader_tab = {"forge": "ForgePetroleumTab", "neoforge": "NeoPetroleumTab", "fabric": "FabricPetroleumTab"}
        require({prefix + "CreativeTabInfo.class", prefix + loader_tab[row["source.platform"]] + ".class"} <= names,
                target, "Petroleum creative tab code missing")
        english_locale = "assets/buildcraftpetroleum/lang/en_us.json"
        require(english_locale in names and bool(json.loads(z.read(english_locale)).get("itemGroup.buildcraftpetroleum.main")),
                target, "Petroleum creative tab title missing")
        recipe_dir = "recipes" if row["source.family"] == "old" else "recipe"
        expected_assets = {
            f"data/buildcraftpetroleum/{recipe_dir}/distiller/bitumen.json",
            "assets/buildcraftpetroleum/textures/blocks/fluids/bitumen/still.png",
            "assets/buildcraftpetroleum/textures/blocks/fluids/bitumen/flow.png",
            "assets/buildcraftpetroleum/textures/item/bitumen_bucket_contents.png",
        }
        require(expected_assets <= names, target, "bitumen recipe or textures missing")
        loot_dir = "loot_tables" if row["source.family"] == "old" else "loot_table"
        asphalt_blocks = ("hot_asphalt", "asphalt", *CRACKED_ASPHALT_VARIANTS)
        heat_dir = f"data/buildcraftpetroleum/{recipe_dir}/heat_exchanger"
        heat_files = {
            f"{heat_dir}/heating/bitumen_to_bitumen_heat_1.json",
            f"{heat_dir}/heating/bitumen_heat_1_to_bitumen_heat_2.json",
            f"{heat_dir}/cooling/bitumen_heat_2_to_bitumen_heat_1.json",
            f"{heat_dir}/cooling/bitumen_heat_1_to_bitumen.json",
            "assets/buildcraftpetroleum/blockstates/bitumen_heat_1.json",
            "assets/buildcraftpetroleum/models/item/bitumen_heat_1_bucket.json",
        }
        require(heat_files <= names, target, "bitumen temperature tiers, recipes or bucket missing")
        require(not names & {f"{heat_dir}/heating/bitumen_to_bitumen_heat_2.json",
                             f"{heat_dir}/cooling/bitumen_heat_2_to_bitumen.json"},
                target, "obsolete direct bitumen conversion packaged")
        asphalt_files = {
            prefix + "HotAsphaltBlock.class",
            prefix + "AsphaltSurface.class",
            f"data/buildcraftpetroleum/{recipe_dir}/hot_asphalt.json",
            *(f"data/buildcraftpetroleum/{loot_dir}/blocks/{block}.json" for block in asphalt_blocks),
            *(f"assets/buildcraftpetroleum/blockstates/{block}.json" for block in asphalt_blocks),
            *(f"assets/buildcraftpetroleum/textures/block/{block}.png" for block in asphalt_blocks),
        }
        require(asphalt_files <= names, target, "asphalt recipe, drops, or blocks missing")
        obsolete_asphalt_files = {prefix + "AsphaltGround.class", prefix + "mixin/AsphaltWalkingMixin.class",
                                  "petroleum.asphalt.mixins.json", "petroleum.asphalt.refmap.json"}
        require(not names & obsolete_asphalt_files, target, "obsolete asphalt mixin packaged")
        manifest = z.read("META-INF/MANIFEST.MF").decode("utf-8")
        require("petroleum.asphalt.mixins.json" not in manifest, target, "obsolete asphalt mixin in manifest")
        require(prefix + "BitumenFog.class" in names, target, "bitumen fog palette missing")
        if row["source.platform"] == "fabric":
            mixin = "buildcraftpetroleum.fog.mixins.json"
            require({mixin, prefix + "mixin/BitumenFogMixin.class",
                     prefix + "FabricBitumenFog.class"} <= names, target, "bitumen fog mixin missing")
            require(mixin in json.loads(z.read("fabric.mod.json")).get("mixins", []),
                    target, "bitumen fog mixin not registered")
            if row["source.family"] != "26.X":
                require("Fabric-Loom-Mixin-Remap-Type: static" in manifest,
                        target, "bitumen fog mixin was not statically remapped")
        else:
            extension = {"forge": "ForgeBitumenClient", "neoforge": "NeoBitumenClient"}[row["source.platform"]]
            require(prefix + extension + ".class" in names, target, "bitumen fog extension missing")
        cracker_assets = {
            prefix + "MachineLayout.class", prefix + "CrackingUnitShapes.class",
            prefix + "PolymerizationUnitShapes.class", prefix + "PolymerizerOutput.class",
            prefix + "PolymerizationUnitMenu.class", prefix + "PolymerizationUnitScreen.class",
            prefix + "PolymerizationProcessing.class",
            "assets/buildcraftpetroleum/textures/block/cracking_unit_display_active.png",
            "assets/buildcraftpetroleum/textures/block/polymerization_unit_display_active.png",
            "assets/buildcraftpetroleum/models/block/cracking_unit/part_025_active.json",
            "assets/buildcraftpetroleum/models/block/polymerization_unit/part_018_active.json",
            "assets/buildcraftpetroleum/models/block/polymerization_unit/part_019_active.json",
            "assets/buildcraftpetroleum/blockstates/liquid_plastic.json",
            "assets/buildcraftpetroleum/models/block/liquid_plastic.json",
            "assets/buildcraftpetroleum/models/item/liquid_plastic_bucket.json",
            "assets/buildcraftpetroleum/textures/item/liquid_plastic_bucket_contents.png",
            *(f"assets/buildcraftpetroleum/textures/blocks/fluids/liquid_plastic/{kind}.png{suffix}"
              for kind in ("still", "flow") for suffix in ("", ".mcmeta")),
            "assets/buildcraftpetroleum/textures/gui/polymerization.png",
            prefix + "CrackingUnitMenu.class", prefix + "CrackingUnitScreen.class", prefix + "CrackingUnitProcessing.class",
            "assets/buildcraftpetroleum/textures/gui/cracking.png",
            "assets/buildcraftpetroleum/blockstates/polymerization_unit_part.json",
            "assets/buildcraftpetroleum/textures/block/polymerization_unit.png",
            "assets/buildcraftpetroleum/preview/polymerization_unit.mesh",
            "assets/buildcraftpetroleum/models/block/polymerization_unit/empty.json",
            *(f"assets/buildcraftpetroleum/models/block/polymerization_unit/part_{part:03d}.json" for part in range(60)),
            "assets/buildcraftpetroleum/blockstates/cracking_unit_part.json",
            "assets/buildcraftpetroleum/textures/block/cracking_unit.png",
            "assets/buildcraftpetroleum/preview/cracking_unit.mesh",
            "assets/buildcraftpetroleum/models/block/cracking_unit/empty.json",
            *(f"assets/buildcraftpetroleum/models/block/cracking_unit/part_{part:03d}.json" for part in range(144)),
        }
        require(cracker_assets <= names, target, "industrial machine code, model parts or preview missing")
        press_assets = {
            *(prefix + name + ".class" for name in (
                "PlasticPressShapes", "PlasticPressMenu", "PlasticPressScreen", "PlasticPressProcessing",
                "PlasticPressRecipes", "PlasticPressAnimation", "PlasticPressRenderer", "PlasticPressRenderFrame",
                "PlasticPressGuiLayout", "PlasticPressSync")),
            "assets/buildcraftpetroleum/textures/gui/plastic_press.png",
            "assets/buildcraftpetroleum/textures/block/plastic_press.png",
            "assets/buildcraftpetroleum/textures/block/plastic_press_display_active.png",
            "assets/buildcraftpetroleum/blockstates/plastic_press_part.json",
            "assets/buildcraftpetroleum/models/block/plastic_press/empty.json",
            *(f"assets/buildcraftpetroleum/models/block/plastic_press/part_{part:03d}.json" for part in range(60)),
            *(f"assets/buildcraftpetroleum/models/block/plastic_press/part_{part:03d}_active.json" for part in (33, 34)),
            *(f"assets/buildcraftpetroleum/preview/plastic_press{suffix}.mesh" for suffix in ("", "_head", "_ram", "_shuttle")),
        }
        registration = {"fabric": "Fabric", "forge": "Forge", "neoforge": "Neo"}[row["source.platform"]]
        press_assets.add(prefix + registration + "PlasticPressRendererRegistration.class")
        require(press_assets <= names, target, "plastic press GUI, code, moving meshes or machine model missing")
        purifier_assets = {
            *(prefix + name + ".class" for name in ("FuelPurifierShapes", "FuelPurifierMenu", "FuelPurifierScreen", "FuelPurifierProcessing", "FuelPurifierContent", "PetroleumFuelProfiles", "EngineContamination", "EngineFuelLookup", "ContaminatedEngine", "EngineScraper")),
            "assets/buildcraftpetroleum/textures/gui/fuel_purifier.png",
            "assets/buildcraftpetroleum/textures/block/fuel_purifier.png",
            "assets/buildcraftpetroleum/textures/block/fuel_purifier_display_active.png",
            "assets/buildcraftpetroleum/blockstates/fuel_purifier_part.json",
            "assets/buildcraftpetroleum/models/block/fuel_purifier/empty.json",
            "assets/buildcraftpetroleum/models/block/fuel_purifier/part_017_active.json",
            "assets/buildcraftpetroleum/preview/fuel_purifier.mesh",
            "assets/buildcraftpetroleum/models/item/sulfur.json",
            "assets/buildcraftpetroleum/textures/item/sulfur.png",
            *(f"assets/buildcraftpetroleum/models/block/fuel_purifier/part_{part:03d}.json" for part in range(45)),
        }
        require(purifier_assets <= names, target, "fuel purifier resources, menu, processing or sulfur missing")
        vacuum_assets = {
            prefix + "VacuumDistillerShapes.class",
            "assets/buildcraftpetroleum/textures/block/vacuum_distiller.png",
            "assets/buildcraftpetroleum/textures/block/vacuum_distiller_display_active.png",
            "assets/buildcraftpetroleum/models/block/vacuum_distiller/part_027_active.json",
            "assets/buildcraftpetroleum/models/block/vacuum_distiller/part_028_active.json",
            "assets/buildcraftpetroleum/blockstates/vacuum_distiller_part.json",
            "assets/buildcraftpetroleum/preview/vacuum_distiller.mesh",
            "assets/buildcraftpetroleum/models/block/vacuum_distiller/empty.json",
            *(f"assets/buildcraftpetroleum/models/block/vacuum_distiller/part_{part:03d}.json" for part in range(168)),
        }
        require(vacuum_assets <= names, target, "vacuum distiller models, collision or preview missing")
        require({prefix + "VacuumDistillerMenu.class", prefix + "VacuumDistillerProcessing.class", prefix + "VacuumDistillerScreen.class", "assets/buildcraftpetroleum/textures/gui/vacuum_distiller.png"} <= names, target, "vacuum distiller processing or GUI missing")
        contamination_config = "buildcraftpetroleum.engine.mixins.json"
        contamination_classes = {prefix + "mixin/" + name + ".class" for name in (
            "EngineContaminationMixin", "EngineContaminationPersistenceMixin", "EngineContaminationLedgerMixin")}
        require({contamination_config, *contamination_classes} <= names, target, "missing engine contamination mixin")
        if row["source.platform"] == "fabric":
            require(contamination_config in json.loads(z.read("fabric.mod.json")).get("mixins", []), target, "unregistered engine mixin")
        elif row["source.platform"] == "forge":
            require(contamination_config in manifest, target, "unregistered engine mixin")
        else:
            require(contamination_config in z.read("META-INF/neoforge.mods.toml").decode(), target, "unregistered engine mixin")
        require(not any(n.endswith(".jar") or n.startswith("buildcraft/") and n.endswith(".class") and not n.startswith(prefix) for n in names),
                target, "external mod or dependency bundled")
        for clazz in {main, prefix + "Bitumen.class"} | expected_loaders:
            _, _, version = struct.unpack(">IHH", z.read(clazz)[:8])
            require(version == int(row["java.version"]) + 44, target, "incorrect JVM class-file version")
        res = Path(tmp)
        for file in ("fabric.mod.json", "META-INF/mods.toml", "META-INF/neoforge.mods.toml", "pack.mcmeta"):
            if file in names:
                dest = res / file
                dest.parent.mkdir(parents=True, exist_ok=True)
                dest.write_bytes(z.read(file))
        verify_metadata(target, row, res)
    print(f"Verified {target}: {jar.name}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("target", choices=registry())
    parser.add_argument("--jar", type=Path)
    args = parser.parse_args()
    version = artifact_version(args.target, registry()[args.target])
    verify(args.target, args.jar or ROOT / "artifacts" / f"BuildCraft-Petroleum-{version}.jar")
