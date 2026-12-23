"""Generate closed and selected-item models for Petroleum bundles."""
import json

NAMESPACE = "buildcraftpetroleum"
BUNDLES = ("bag", "packed_bag", "small_sack", "large_sack", "obsidian_sack")
TOOLTIP_MIXINS = "buildcraftpetroleum.bags.mixins.json"
BUNDLE_TAG = "data/minecraft/tags/item/bundles.json"


def generate(resources, row):
    assets = resources / "assets" / NAMESPACE
    modern = row["source.family"] != "old" and row["deps.minecraft"] != "1.21.1"
    if modern:
        tag = resources / BUNDLE_TAG
        tag.parent.mkdir(parents=True, exist_ok=True)
        tag.write_text(json.dumps({"values": [f"{NAMESPACE}:{name}" for name in BUNDLES]}) + "\n", encoding="utf-8")
    if row["source.family"] != "old":
        config = {"required": True, "minVersion": "0.8", "package": "buildcraft.petroleum.mixin",
                  "compatibilityLevel": f"JAVA_{row['java.version']}", "client": ["BagTooltipWeightMixin"],
                  "injectors": {"defaultRequire": 1}}
        (resources / TOOLTIP_MIXINS).write_text(json.dumps(config) + "\n", encoding="utf-8")

    def write(path, data):
        destination = assets / path
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_text(json.dumps(data, separators=(",", ":")) + "\n", encoding="utf-8")

    def layer(name, parent="generated"):
        return {"parent": f"minecraft:item/{parent}", "textures": {"layer0": f"{NAMESPACE}:item/{name}"}}

    def model(name):
        return {"type": "minecraft:model", "model": f"{NAMESPACE}:item/{name}"}

    for name in BUNDLES:
        write(f"models/item/{name}.json", layer(name))
        if modern:
            for position in ("back", "front"):
                layer_name = f"{name}_open_{position}"
                write(f"models/item/{layer_name}.json", layer(layer_name, f"template_bundle_open_{position}"))
            opened = {
                "type": "minecraft:composite",
                "models": [model(f"{name}_open_back"), {"type": "minecraft:bundle/selected_item"},
                           model(f"{name}_open_front")],
            }
            gui = {"type": "minecraft:condition", "property": "minecraft:bundle/has_selected_item",
                   "on_true": opened, "on_false": model(name)}
            write(f"items/{name}.json", {"model": {"type": "minecraft:select", "property": "minecraft:display_context",
                                                  "cases": [{"when": "gui", "model": gui}], "fallback": model(name)}})
