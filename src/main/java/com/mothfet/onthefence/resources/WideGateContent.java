package com.mothfet.onthefence.resources;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mothfet.onthefence.OnTheFence;
import com.mothfet.onthefence.block.GateStyle;
import com.mothfet.onthefence.registry.OTFBlocks;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public final class WideGateContent {

    // templates are drawn facing east: the gate runs north-south and opens toward +x
    private static final Map<Direction, Integer> ROTATION = Map.of(
            Direction.EAST, 0, Direction.SOUTH, 90, Direction.WEST, 180, Direction.NORTH, 270);

    private WideGateContent() {
    }

    // assets

    static void addClientFiles(Map<ResourceLocation, byte[]> files) {
        Map<String, JsonObject> templates = new HashMap<>();
        OTFBlocks.getWideGates().forEach((id, wideGate) -> {
            String path = id.getPath();
            String ourModel = OnTheFence.MODID + ":block/" + path;
            GateStyle style = wideGate.getStyle();
            Block baseGate = wideGate.getBaseGate();

            String parent;
            String particle;
            JsonObject textures = new JsonObject();
            String kind;
            if (baseGate == null) {
                // metal gate: stone brick posts, iron frame and rails
                kind = "metal_gate";
                parent = "minecraft:block/block";
                textures.addProperty("texture", "minecraft:block/stone_bricks");
                textures.addProperty("frame", "minecraft:block/iron_block");
                textures.addProperty("rail", "minecraft:block/iron_block");
                textures.addProperty("particle", "minecraft:block/iron_block");
                particle = "minecraft:block/iron_block";
            } else {
                // wood gate: posts + rails = the gate's planks, frame = log, braces = stripped log
                kind = "wide_gate";
                ResourceLocation gateId = ForgeRegistries.BLOCKS.getKey(baseGate);
                parent = gateId.getNamespace() + ":block/" + gateId.getPath();
                String planks = planksTexture(gateId);
                if (planks != null) textures.addProperty("texture", planks);
                String[] logs = logTextures(gateId);
                textures.addProperty("frame", logs[0]);
                textures.addProperty("brace", logs[1]);
                particle = planks != null ? planks : logs[0].startsWith("#") ? "minecraft:block/oak_planks" : logs[0];
            }

            String prefix = "template_" + kind + "_" + style.getSerializedName();
            JsonObject closed = templates.computeIfAbsent(prefix + "_closed", HalfFenceContent::readTemplate);
            JsonObject item = templates.computeIfAbsent(prefix + "_item", HalfFenceContent::readTemplate);

            if (style == GateStyle.SWING) {
                JsonObject mirrored = templates.computeIfAbsent(prefix + "_closed_mirrored", HalfFenceContent::readTemplate);
                HalfFenceContent.put(files, "models/block/" + path + "_closed.json", model(parent, textures, closed));
                HalfFenceContent.put(files, "models/block/" + path + "_closed_mirrored.json", model(parent, textures, mirrored));
                // open swing models get built in code later; closed for now
                HalfFenceContent.put(files, "models/block/" + path + "_open.json", model(parent, textures, closed));
                HalfFenceContent.put(files, "models/block/" + path + "_open_mirrored.json", model(parent, textures, mirrored));
            } else {
                JsonObject open = templates.computeIfAbsent(prefix + "_open", HalfFenceContent::readTemplate);
                HalfFenceContent.put(files, "models/block/" + path + "_closed.json", model(parent, textures, closed));
                HalfFenceContent.put(files, "models/block/" + path + "_open.json", model(parent, textures, open));
            }
            HalfFenceContent.put(files, "models/block/" + path + "_empty.json",
                    "{ \"textures\": { \"particle\": \"" + particle + "\" } }");
            HalfFenceContent.put(files, "models/item/" + path + ".json", model(parent, textures, item));
            HalfFenceContent.put(files, "blockstates/" + path + ".json", blockstate(ourModel, style));
        });
    }


    private static String blockstate(String model, GateStyle style) {
        JsonArray parts = new JsonArray();
        parts.add(part(null, model + "_empty", 0));
        ROTATION.forEach((facing, y) -> {
            for (boolean open : new boolean[]{false, true}) {
                String state = open ? "_open" : "_closed";
                JsonObject when = new JsonObject();
                when.addProperty("facing", facing.getSerializedName());
                when.addProperty("open", String.valueOf(open));
                when.addProperty("half", "lower");
                if (style == GateStyle.SWING) {
                    // the mirrored model has its hinge on the right
                    for (String hinge : new String[]{"left", "right"}) {
                        JsonObject hingeWhen = when.deepCopy();
                        hingeWhen.addProperty("part", "0");
                        hingeWhen.addProperty("hinge", hinge);
                        parts.add(part(hingeWhen, model + state + (hinge.equals("right") ? "_mirrored" : ""), y));
                    }
                } else {
                    when.addProperty("part", "1");
                    parts.add(part(when, model + state, y));
                }
            }
        });
        JsonObject blockstate = new JsonObject();
        blockstate.add("multipart", parts);
        return blockstate.toString();
    }

    private static JsonObject part(@Nullable JsonObject when, String model, int y) {
        JsonObject apply = new JsonObject();
        apply.addProperty("model", model);
        if (y != 0) apply.addProperty("y", y);
        JsonObject part = new JsonObject();
        if (when != null) part.add("when", when);
        part.add("apply", apply);
        return part;
    }

    private static String model(String parent, JsonObject textures, JsonObject template) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", parent);
        model.add("textures", textures);
        model.add("elements", template.get("elements"));
        if (template.has("display")) {
            model.add("display", template.get("display"));
        }
        return model.toString();
    }

    @Nullable
    private static String planksTexture(ResourceLocation gateId) {
        String wood = gateId.getPath().replace("_fence_gate", "");
        return blockExists(gateId.getNamespace(), wood + "_planks") ? gateId.getNamespace() + ":block/" + wood + "_planks" : null;
    }

    // {log, stripped log}; falls back to the gate's planks if no matching log exists
    private static String[] logTextures(ResourceLocation gateId) {
        String namespace = gateId.getNamespace();
        String wood = gateId.getPath().replace("_fence_gate", "");
        String[][] candidates = {
                {wood + "_log", "stripped_" + wood + "_log"},       // most woods
                {wood + "_stem", "stripped_" + wood + "_stem"},     // crimson, warped
                {wood + "_block", "stripped_" + wood + "_block"}};  // bamboo
        for (String[] pair : candidates) {
            if (blockExists(namespace, pair[0]) && blockExists(namespace, pair[1])) {
                return new String[]{namespace + ":block/" + pair[0], namespace + ":block/" + pair[1]};
            }
        }
        return new String[]{"#texture", "#texture"};
    }

    private static boolean blockExists(String namespace, String path) {
        return ForgeRegistries.BLOCKS.containsKey(new ResourceLocation(namespace, path));
    }
}