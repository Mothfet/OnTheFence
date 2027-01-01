package com.mothfet.onthefence.resources;

import com.mothfet.onthefence.registry.OTFBlocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;

public final class SwingGateContent {
    private SwingGateContent() {
    }

    static void addClientFiles(Map<ResourceLocation, byte[]> files) {
        OTFBlocks.getSwingGates().forEach((id, gate) -> {
            String path = id.getPath();
            HalfFenceContent.put(files, "blockstates/" + path + ".json",
                    "{ \"variants\": { \"\": { \"model\": \"onthefence:block/swing_gate\" } } }");
            HalfFenceContent.put(files, "models/item/" + path + ".json",
                    "{ \"parent\": \"onthefence:block/swing_gate\" }");
        });
    }


    static void addServerFiles(Map<ResourceLocation, byte[]> files) {
        OTFBlocks.getSwingGates().forEach((id, gate) -> {
            String path = id.getPath();

            HalfFenceContent.put(files, "loot_tables/blocks/" + path + ".json", """
                    {
                      "type": "minecraft:block",
                      "pools": [ {
                        "rolls": 1,
                        "entries": [ { "type": "minecraft:item", "name": "%s" } ],
                        "conditions": [
                          { "condition": "minecraft:survives_explosion" },
                          { "condition": "minecraft:block_state_property", "block": "%s",
                            "properties": { "part": "0", "half": "lower" } }
                        ]
                      } ]
                    }
                    """.formatted(id, id));

            if ("iron".equals(gate.getMetalName())) {
                put(files, path, metalRecipe(id, "minecraft:stone_bricks", "minecraft:iron_ingot"));
            } else if ("gold".equals(gate.getMetalName())) {
                put(files, path, metalRecipe(id, "minecraft:polished_blackstone_bricks", "minecraft:gold_ingot"));
            } else if (gate.getBaseGate() != null && gate.getBaseGate().asItem() != Items.AIR) {
                // 2 of the same gate side by side
                ResourceLocation gateItem = ForgeRegistries.ITEMS.getKey(gate.getBaseGate().asItem());
                put(files, path, """
                        {
                          "type": "minecraft:crafting_shaped",
                          "category": "redstone",
                          "group": "onthefence:swing_gate",
                          "pattern": [ "GG" ],
                          "key": { "G": { "item": "%s" } },
                          "result": { "item": "%s", "count": 1 }
                        }
                        """.formatted(gateItem, id));
            }
        });
    }

    private static void put(Map<ResourceLocation, byte[]> files, String path, String recipe) {
        HalfFenceContent.put(files, "recipes/" + path + ".json", recipe);
    }

    // posts down both sides, bars in the middle
    private static String metalRecipe(ResourceLocation id, String post, String bar) {
        return """
                {
                  "type": "minecraft:crafting_shaped",
                  "category": "redstone",
                  "group": "onthefence:swing_gate",
                  "pattern": [ "PBP", "PBP" ],
                  "key": { "P": { "item": "%s" }, "B": { "item": "%s" } },
                  "result": { "item": "%s", "count": 1 }
                }
                """.formatted(post, bar, id);
    }
}