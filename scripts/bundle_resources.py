"""Generate Petroleum bag item models and the Fabric screen bridge config."""
import json

NAMESPACE = "buildcraftpetroleum"
BUNDLES = ("bag", "packed_bag", "small_sack", "large_sack", "obsidian_sack")
SCREEN_MIXINS = "buildcraftpetroleum.bags.mixins.json"


def generate(resources, row):
    assets = resources / "assets" / NAMESPACE
    modern = row["source.family"] != "old" and row["deps.minecraft"] != "1.21.1"
    if row["source.platform"] == "fabric" or modern:
        config = {"required": True, "minVersion": "0.8", "package": "buildcraft.petroleum.mixin",
                  "compatibilityLevel": f"JAVA_{row['java.version']}", "client": (["BagScreenAccessor"] if row["source.platform"] == "fabric" else [])
                            + (["BagSelectedModelMixin"] if modern else []),
                  "injectors": {"defaultRequire": 1}}
        (resources / SCREEN_MIXINS).write_text(json.dumps(config) + "\n", encoding="utf-8")

    def write(path, data):
        destination = assets / path
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_text(json.dumps(data, separators=(",", ":")) + "\n", encoding="utf-8")

    for name in BUNDLES:
        closed = {"parent": "minecraft:item/generated",
                  "textures": {"layer0": f"{NAMESPACE}:item/{name}"}}
        if not modern:
            closed["overrides"] = [{"predicate": {f"{NAMESPACE}:bag_open": 1.0},
                                    "model": f"{NAMESPACE}:item/{name}_open_back"}]
        write(f"models/item/{name}.json", closed)
        for side in ("back", "front"):
            parent = f"minecraft:item/template_bundle_open_{side}" if modern else "minecraft:item/generated"
            write(f"models/item/{name}_open_{side}.json", {
                "parent": parent,
                "textures": {"layer0": f"{NAMESPACE}:item/{name}_open_{side}"}})
        if modern:
            model = {"type": "minecraft:model", "model": f"{NAMESPACE}:item/{name}"}
            opened = {"type": "minecraft:composite", "models": [
                {"type": "minecraft:model", "model": f"{NAMESPACE}:item/{name}_open_back"},
                {"type": "minecraft:bundle/selected_item"},
                {"type": "minecraft:model", "model": f"{NAMESPACE}:item/{name}_open_front"}]}
            write(f"items/{name}.json", {"model": {
                "type": "minecraft:select", "property": "minecraft:display_context",
                "cases": [{"when": "gui", "model": {"type": "minecraft:condition",
                    "property": "minecraft:bundle/has_selected_item", "on_false": model, "on_true": opened}}],
                "fallback": model}})
    if modern and row["source.platform"] == "neoforge":
        descriptor = resources / "META-INF/neoforge.mods.toml"
        if descriptor.exists():
            with descriptor.open("a", encoding="utf-8") as file:
                file.write(f'\n[[mixins]]\nconfig="{SCREEN_MIXINS}"\n')
