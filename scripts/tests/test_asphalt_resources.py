"""Verify the assembled asphalt resources for every supported loader and game version."""
import json
import struct
import sys
import tempfile
import unittest
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from materialize_sources import materialize, registry

NAMESPACE = "buildcraftpetroleum"
CRACKED_VARIANTS = ("cracked_asphalt", *(f"cracked_asphalt_{number}" for number in range(2, 10)))
ASPHALT_BLOCKS = ("hot_asphalt", "asphalt", *CRACKED_VARIANTS)
BOILING_BITUMEN = f"{NAMESPACE}:bitumen_heat_2_bucket"


class AsphaltResourcesTest(unittest.TestCase):
    def test_recipe_models_and_loot_on_all_targets(self):
        for target, row in registry().items():
            with tempfile.TemporaryDirectory() as work, self.subTest(target=target):
                resources = materialize(target, Path(work) / "effective") / "src/main/resources"
                assets = resources / "assets" / NAMESPACE
                data = resources / "data" / NAMESPACE
                old = row["source.family"] == "old"
                modern_ingredient = not old and row["deps.minecraft"] != "1.21.1"
                new_conditions = int(row["deps.minecraft"].split(".")[0]) == 26 and int(row["deps.minecraft"].split(".")[1]) >= 3
                recipes = "recipes" if old else "recipe"
                loot = "loot_tables" if old else "loot_table"
                advancement = "advancements" if old else "advancement"
                block_tags = "blocks" if old else "block"

                def read(path):
                    return json.loads(path.read_text(encoding="utf-8"))

                recipe = read(data / recipes / "hot_asphalt.json")
                self.assertEqual(recipe["type"], "minecraft:crafting_shaped")
                self.assertEqual(len(recipe["pattern"]), 3)
                for line in recipe["pattern"]:
                    self.assertEqual(len(line), 3)
                self.assertIn(recipe["pattern"][1][1], recipe["key"])
                self.assertTrue(all(isinstance(value, str if modern_ingredient else dict)
                                    for value in recipe["key"].values()))
                ingredients = {key: value if modern_ingredient else value["item"]
                               for key, value in recipe["key"].items()}
                self.assertEqual(ingredients[recipe["pattern"][1][1]], BOILING_BITUMEN)
                self.assertEqual(Counter(ingredients[cell] for line in recipe["pattern"] for cell in line),
                                 {"minecraft:sand": 4, "minecraft:gravel": 4, BOILING_BITUMEN: 1})
                self.assertEqual(recipe["result"], {
                    "item" if old else "id": f"{NAMESPACE}:hot_asphalt", "count": 8})
                unlock = read(data / advancement / "recipes" / "building_blocks/hot_asphalt.json")
                self.assertEqual(unlock["rewards"]["recipes"], [f"{NAMESPACE}:hot_asphalt"])
                self.assertEqual(unlock["criteria"]["has_the_recipe"]["conditions"], {
                    "recipes" if new_conditions else "recipe": f"{NAMESPACE}:hot_asphalt"})

                pickaxe = read(resources / f"data/minecraft/tags/{block_tags}/mineable/pickaxe.json")
                self.assertFalse(pickaxe["replace"])
                lang = read(assets / "lang/en_us.json")
                cracked_textures = set()

                for block in ASPHALT_BLOCKS:
                    block_id = f"{NAMESPACE}:{block}"
                    model = f"{NAMESPACE}:block/{block}"
                    self.assertIn(block_id, pickaxe["values"])
                    self.assertTrue(lang[f"block.{NAMESPACE}.{block}"])
                    self.assertEqual(read(assets / f"blockstates/{block}.json")["variants"][""]["model"], model)
                    self.assertEqual(read(assets / f"models/block/{block}.json"), {
                        "parent": "minecraft:block/cube_all", "textures": {"all": model}})
                    png = (assets / f"textures/block/{block}.png").read_bytes()
                    self.assertEqual(png[:16], b"\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR")
                    self.assertEqual(struct.unpack_from(">II", png, 16), (16, 16))
                    if block in CRACKED_VARIANTS:
                        cracked_textures.add(png)
                    self.assertEqual(read(assets / f"models/item/{block}.json")["parent"], model)
                    if modern_ingredient:
                        self.assertEqual(read(assets / f"items/{block}.json")["model"]["model"], model)

                    pool, = read(data / loot / f"blocks/{block}.json")["pools"]
                    entry, = pool["entries"]
                    if block == "asphalt":
                        self.assertEqual(entry["type"], "minecraft:alternatives")
                        silk, ordinary = entry["children"]
                        if new_conditions:
                            self.assertEqual(silk["condition"], "minecraft:tool/can_silk_touch")
                            self.assertEqual(ordinary["condition"], {"type": "minecraft:survives_explosion"})
                        else:
                            condition, = silk["conditions"]
                            self.assertEqual(condition["condition"], "minecraft:match_tool")
                            predicate = condition["predicate"]
                            enchantment, = (predicate["enchantments"] if old
                                            else predicate["predicates"]["minecraft:enchantments"])
                            self.assertEqual(enchantment, {
                                "enchantment" if old else "enchantments": "minecraft:silk_touch",
                                "levels": {"min": 1},
                            })
                            self.assertEqual(ordinary["conditions"], [{"condition": "minecraft:survives_explosion"}])
                        self.assertEqual(silk["name"], block_id)
                        self.assertEqual(ordinary["type"], "minecraft:group")
                        self.assertEqual(ordinary["children"], [
                            {"type": "minecraft:item", "name": f"{NAMESPACE}:{variant}"}
                            for variant in CRACKED_VARIANTS])
                    else:
                        self.assertEqual(entry["type"], "minecraft:item")
                        self.assertEqual(entry["name"], block_id)
                self.assertEqual(len(cracked_textures), len(CRACKED_VARIANTS))
