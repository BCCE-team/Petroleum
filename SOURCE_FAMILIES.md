# BuildCraft Petroleum source families

The project follows BCCE's layered repository shape without copying its game content. All 17 loader-qualified profiles are declared once in `build-config/targets.properties`.

| Layer (low to high priority) | Purpose |
| --- | --- |
| `source-shared` | Loader-neutral code and source resources. |
| `source-families/<family>` | API differences between `old`, `1.21.X`, `26.X`. |
| `source-platforms/<loader>` | Forge, Fabric, NeoForge entry points and metadata. |
| `source-family-platforms/<family>/<loader>` | Combined family/loader exceptions. |
| `source-downports/<family>/<version>` | Reusable version overlays, currently 1.21.1 and 26.4+. |
| `version-src/<target>` | Last-resort exact target override. |

Only the layers of the requested target are materialized. `builds/<family>/versions/<target>/build/effective-source/<target>/` is generated; don't edit it. Layer precedence is last source wins at the same relative file path. Files are staged with portable paths and the resulting JAR contains exactly one loader descriptor and entry point.

Cracked asphalt variants share the `cracked_asphalt` resource templates. After applying the layers, the materializer expands the numbered variants using the target's loot format. The individual PNG textures live in `source-shared`.

Plastic block shapes, loot and dyed textures are generated in `scripts/plastic_resources.py`. The uncolored indexed PNGs live in `source-shared`; block IDs and shape ordering match `PlasticBlocks` in the shared Java code. Full transparent plastic blocks and panes have resource models with neighbor properties to select frame masks. Panes track these joins separately from vanilla arm connections to solid walls. On Forge, the world model for transparent blocks, slabs and stairs samples the actual half-block volumes to choose which surface patches and frame edges to render. The generated `_surface` sprites reuse the original indexed palettes and alpha, and the item models are unchanged.

Petroleum bags implement modern bundle controls on every target: left click to insert, right click to extract, scroll over the bag to choose a stack, and hold use to spill stacks. All five tiers share their capacity calculation, visible grid and fullness indicators; the capacities are 96, 128, 150, 200, and 256 units. Only the obsidian sack is fire-resistant. Vanilla bundles are unchanged and cannot be nested in Petroleum bags. Older items retain their NBT contents; on component-based targets the storage adapter reads the old bundle component until the next write. Loader bridges register the tooltip and synchronize transient scroll selection; the vanilla bundle tooltip and item tag are not used.

The plastic press is a 5×4×3 (width/depth/height) protected 60-copper-block multiblock, formed and dismantled with the same wrench as the distiller. Previously assembled iron presses return their original iron blocks on dismantling. Its bottom-layer canonical parts are dye input 1 (north), additive input 3 (north), liquid plastic 5 (west), item output 9 (east), and MJ input 17 (south). Rotations share `MachineLayout`. The user-provided 256×256 GUI uses recipe selection and scroll controls, two item inputs, a 16-bucket tank and an output-only slot. Each recipe produces one item for 1000 mB liquid plastic and 800 MJ over a five-second cycle; colored plastic variants also consume one dye, obsidian variants consume one obsidian, and existing uncolored bags do not consume dye. Output capacity is preflighted before any material or energy debit. The press stores selected recipe and inventory, and its moving meshes are rendered separately from the fixed block model. A server-synchronized actual recipe output is rendered with the mold; the construction hologram contains the full idle geometry.

Machine connectors use a shared visual convention: copper for fluids, gold for MJ energy, and neutral steel gray for items. The port positions and sided capability rules remain the native machine layout.

The three wrapper JVMs remain independent. Forge and remapped Fabric profiles can use their loader's normal remapping pipeline, while 26.X Fabric uses the native non-remapped build. BCCE is an external dependency, not embedded. When adding an API call for the first time, verify the minimum BCCE version against every target or raise the pin for affected profiles. Keep Minecraft/loader compatibility in narrow layers rather than branching shared game logic.

To add a target, update the registry, create its version directory and regenerate IDEA run profiles. A fresh target is included automatically in the validation/CI matrix. To drop 26.4, remove its two target entries and version-specific directories, then regenerate the IDEA configs. Keep the shared `source-downports/26.X/26.4` layer while 26.4.1 still uses it.
