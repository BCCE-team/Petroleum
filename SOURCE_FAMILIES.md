# BuildCraft Petroleum source families

The project follows BCCE's layered repository shape without copying its game content. All 17 loader-qualified profiles are declared once in `build-config/targets.properties`.

| Layer (low to high priority) | Purpose |
| --- | --- |
| `source-shared` | Loader-neutral code and source resources. |
| `source-families/<family>` | API differences between `old`, `1.21.X`, `26.X`. |
| `source-platforms/<loader>` | Forge, Fabric, NeoForge entry points and metadata. |
| `source-family-platforms/<family>/<loader>` | Combined family/loader exceptions. |
| `source-downports/<family>/<version>` | Reusable explicit version backports, currently 26.4. |
| `version-src/<target>` | Last-resort exact target override. |

Only the layers of the requested target are materialized. `builds/<family>/versions/<target>/build/effective-source/<target>/` is generated; don't edit it. Layer precedence is last source wins at the same relative file path. Files are staged with portable paths and the resulting JAR contains exactly one loader descriptor and entry point.

Cracked asphalt variants share the `cracked_asphalt` resource templates. After applying the layers, the materializer expands the numbered variants using the target's loot format. The individual PNG textures live in `source-shared`.

The three wrapper JVMs remain independent. Forge and remapped Fabric profiles can use their loader's normal remapping pipeline, while 26.X Fabric uses the native non-remapped build. BCCE is an external dependency, not embedded. When adding an API call for the first time, verify the minimum BCCE version against every target or raise the pin for affected profiles. Keep Minecraft/loader compatibility in narrow layers rather than branching shared game logic.

To add a target, update the registry, create its version directory and regenerate IDEA run profiles. A fresh target is included automatically in the validation/CI matrix. To drop 26.4, remove its two target entries and overlay directories, then regenerate the IDEA configs; this does not remove 26.4.1.
