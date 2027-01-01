package com.mothfet.onthefence.resources;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mothfet.onthefence.OnTheFence;
import com.mothfet.onthefence.block.SwingGateLayout;
import com.mothfet.onthefence.registry.OTFBlocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class HalfFenceContent {
    private static Map<ResourceLocation, byte[]> clientFiles;
    private static Map<ResourceLocation, byte[]> serverFiles;

    private HalfFenceContent() {
    }

    public static synchronized Map<ResourceLocation, byte[]> getClientFiles() {
        if (clientFiles == null) clientFiles = buildClientFiles();
        return clientFiles;
    }

    public static synchronized Map<ResourceLocation, byte[]> getServerFiles() {
        if (serverFiles == null) serverFiles = buildServerFiles();
        return serverFiles;
    }

    // assets

    private static Map<ResourceLocation, byte[]> buildClientFiles() {
        Map<ResourceLocation, byte[]> files = new HashMap<>();
        JsonObject postTemplate = readTemplate("template_half_fence_post");
        JsonObject sideTemplate = readTemplate("template_half_fence_side");
        JsonObject inventoryTemplate = readTemplate("template_half_fence_inventory");

        OTFBlocks.getHalfFences().forEach((id, halfFence) -> {
            ResourceLocation fenceId = ForgeRegistries.BLOCKS.getKey(halfFence.getBaseFence());
            String path = id.getPath();
            String fenceModel = fenceId.getNamespace() + ":block/" + fenceId.getPath();
            String ourModel = OnTheFence.MODID + ":block/" + path;

            put(files, "blockstates/" + path + ".json", blockstate(ourModel));
            put(files, "models/block/" + path + "_post.json", childModel(fenceModel + "_post", postTemplate));
            put(files, "models/block/" + path + "_side.json", childModel(fenceModel + "_side", sideTemplate));
            put(files, "models/block/" + path + "_inventory.json", childModel(fenceModel + "_inventory", inventoryTemplate));
            put(files, "models/item/" + path + ".json", "{ \"parent\": \"" + ourModel + "_inventory\" }");
        });
        SwingGateContent.addClientFiles(files);
        return files;
    }

    private static String blockstate(String model) {
        return """
                {
                  "multipart": [
                    { "apply": { "model": "%1$s_post" } },
                    { "when": { "north": "true" }, "apply": { "model": "%1$s_side", "uvlock": true } },
                    { "when": { "east": "true" },  "apply": { "model": "%1$s_side", "y": 90,  "uvlock": true } },
                    { "when": { "south": "true" }, "apply": { "model": "%1$s_side", "y": 180, "uvlock": true } },
                    { "when": { "west": "true" },  "apply": { "model": "%1$s_side", "y": 270, "uvlock": true } }
                  ]
                }
                """.formatted(model);
    }

    private static String childModel(String parent, JsonObject template) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", parent);
        model.add("elements", template.get("elements"));
        if (template.has("display")) {
            model.add("display", template.get("display"));
        }
        return model.toString();
    }

    private static JsonObject readTemplate(String name) {
        Path file = ModList.get().getModFileById(OnTheFence.MODID).getFile()
                .findResource("assets", OnTheFence.MODID, "models", "block", name + ".json");
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (Exception exception) {
            throw new IllegalStateException("Couldn't read half fence template " + name, exception);
        }
    }

    // data

    private static Map<ResourceLocation, byte[]> buildServerFiles() {
        Map<ResourceLocation, byte[]> files = new HashMap<>();
        OTFBlocks.getHalfFences().forEach((id, halfFence) -> {
            String path = id.getPath();

            // drop itself (except if exploded)
            put(files, "loot_tables/blocks/" + path + ".json", """
                    {
                      "type": "minecraft:block",
                      "pools": [ {
                        "rolls": 1,
                        "entries": [ { "type": "minecraft:item", "name": "%s" } ],
                        "conditions": [ { "condition": "minecraft:survives_explosion" } ]
                      } ]
                    }
                    """.formatted(id));

            // 1 fence -> 2 half fences
            if (halfFence.getBaseFence().asItem() != Items.AIR) {
                ResourceLocation fenceItem = ForgeRegistries.ITEMS.getKey(halfFence.getBaseFence().asItem());
                put(files, "recipes/" + path + ".json", """
                        {
                          "type": "minecraft:crafting_shapeless",
                          "category": "building",
                          "group": "onthefence:half_fence",
                          "ingredients": [ { "item": "%s" } ],
                          "result": { "item": "%s", "count": 2 }
                        }
                        """.formatted(fenceItem, id));

                // 2 half fences -> 1 fence (one on top of the other)
                put(files, "recipes/" + path + "_to_fence.json", """
                          {
                          "type": "minecraft:crafting_shaped",
                          "category": "building",
                          "group": "onthefence:fence_from_half",
                          "pattern": [
                            "H",
                            "H"
                          ],
                          "key": { "H": { "item": "%s" } },
                          "result": { "item": "%s", "count": 1 }
                        }
                        """.formatted(id, fenceItem));
            }
        });
        SwingGateContent.addServerFiles(files);
        return files;
    }

    static void put(Map<ResourceLocation, byte[]> files, String path, String content) {
        files.put(new ResourceLocation(OnTheFence.MODID, path), content.getBytes(StandardCharsets.UTF_8));

    }
}