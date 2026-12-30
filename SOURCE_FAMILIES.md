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

The fuel purifier forms from a solid 5×3×3 prism of 45 iron blocks using the standard wrench and five-second hold. Its canonical terminals are feed part 5 (west), liquid product part 9 (east), MJ part 12 (south), and LCD part 17. It processes 1000 mB at 800 MJ over 200 ticks into 950 or 980 mB and 1–3 sulfur items according to the recipe. A saturated sulfur slot or incompatible/full output tank pauses the cycle without consuming feed or MJ. The sulfur byproduct is held persistently in the product port and collected from the GUI; it is not exposed as a separate pipe connection. The standard nonempty-machine dismantling guard includes sulfur.

Combustion engine fuel profiles are registered through BCCE's public API (no duplicate engine logic). Per 1000 mB: petroleum gas 5 MJ/t, 40,000 MJ (8,000 ticks); AI-92 4 MJ/t, 80,000 MJ (20,000 ticks); AI-95 5 MJ/t, 75,000 MJ (15,000 ticks); AI-98 8 MJ/t, 64,000 MJ (8,000 ticks); kerosene 6 MJ/t, 48,000 MJ (8,000 ticks); diesel 2 MJ/t, 120,000 MJ (60,000 ticks); mazut 1 MJ/t, 80,000 MJ (80,000 ticks). The corresponding refined grades inherit their base fuel power and energy. No fouling/residue or independent heat adjustment is specified; use the standard residue-free combustion profile and default heat.

Combustion engine contamination is attached to the existing BCCE iron engine via loader-neutral mixins. It accumulates from actually consumed mB (oil +75%, petroleum gas +10%, AI-92/95/98 +20/+8/+2%, kerosene +15/+6/+1.5%, diesel +30/+12/+3%, mazut +50% per bucket). Fixed-point contamination is saved in engine NBT and synchronized by its existing GUI packets; the power ledger reports contamination and efficiency. Linear segments join (0%,100%), (25%,85%), (50%,60%), (80%,20%) and (100%,0%). Only delivered MJ is reduced; nominal fuel duration and heat stay unchanged. A fully clogged engine cannot consume additional fuel until cleaned. Right-clicking with BCCE's scraper resets the contamination and uses one normal durability point if dirty (creative exempt), respecting interaction permissions.

The vacuum distiller uses a protected 6×4×7 iron-block prism (168 iron blocks), the same five-second wrench assembly/disassembly and four rotations. Canonical ports are mazut input part 6 west, output parts 11 and 23 east, and MJ input part 21 south. All four have native sided storage. Each 200-tick, 800 MJ batch converts 1000 mB mazut into 500 mB vacuum gas oil and 500 mB BCCE hot oil residue. Both products are required to fit before any resource is consumed. The VGO enters the cracking unit, and the BCCE hot residue enters the existing BCCE distiller bitumen recipe. The GUI shows three tanks and split-arrow progress; its LCD lights during production. Its approved Blockbench model is split into legal block-local slices; the same exposed geometry supplies collision and the wrench hologram. Existing machines retain their valid indexed states; unused high indices render empty.

### Cracking unit model revision
The 6×4×6 cracker uses the same 144 iron blocks as the former 6×3×8 design.
The part indices use x + 6*z + 24*y: feed 3 (north), primary 11 (east),
MJ 6 (west), secondary 21 (south), terminal 25. Empty all tanks and dismantle
any old 6×3×8 cracking units with the wrench **before** upgrading; old placed
part indices do not describe the new footprint. No processing recipes changed.
The editable Blockbench model is in `scripts/data/cracking_unit.bbmodel`; run
`python scripts/export_cracking_unit.py` to regenerate geometry and the preview.
