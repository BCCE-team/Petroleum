#!/usr/bin/env python3
"""Check the exact distribution artifact without launching Minecraft."""
import argparse
import struct
import tempfile
from pathlib import Path
from zipfile import ZipFile
from materialize_sources import ROOT, artifact_version, registry
from validate_targets import require, verify_metadata


def verify(target, jar):
    row = registry()[target]
    with ZipFile(jar) as z, tempfile.TemporaryDirectory() as tmp:
        require(z.testzip() is None, target, "damaged jar")
        names = set(z.namelist())
        prefix = "buildcraft/petroleum/"
        main = prefix + "Petroleum.class"
        loader = prefix + {
            "forge": "PetroleumForge.class",
            "neoforge": "PetroleumNeoForge.class",
            "fabric": "PetroleumFabric.class",
        }[row["source.platform"]]
        require(main in names and loader in names, target, "loader bootstrap missing")
        require(not {prefix + n for n in ("PetroleumForge.class", "PetroleumNeoForge.class", "PetroleumFabric.class")} & (names - {loader}),
                target, "foreign loader bootstrap in jar")
        require(not any(n.endswith(".jar") or n.startswith("buildcraft/") and n.endswith(".class") and not n.startswith(prefix) for n in names),
                target, "external mod or dependency bundled")
        for clazz in (main, loader):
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
