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

import java.util.Map;

public final class WideGateContent {

    // templates are drawn facing east (gate running north-south, opening toward +x)
    private static final Map<Direction, Integer> ROTATION = Map.of(
            Direction.EAST, 0, Direction.SOUTH, 90, Direction.WEST, 180, Direction.NORTH, 270);

    private WideGateContent() {
    }

    // assets

    static void addClientFiles(Map<ResourceLocation, byte[]> files) {
        Templates wood = Templates.read("wide_gate");
        Templates metal = Templates.read("metal_gate");
        JsonObject empty = new JsonObject();
        empty.add("elements", new JsonArray());

        OTFBlocks.getWideGates().forEach((id, wideGate) -> {
            String path = id.getPath();
            String ourModel = OnTheFence.MODID + ":block/" + path;
            Block baseGate = wideGate.getBaseGate();

            String parent;
            JsonObject textures = new JsonObject();
            Templates templates;
            if (baseGate == null) {
                // metal gate: stone brick posts, iron frame and rails
                parent = "minecraft:block/block";
                textures.addProperty("texture", "minecraft:block/stone_bricks");
                textures.addProperty("frame", "minecraft:block/iron_block");
                textures.addProperty("rail", "minecraft:block/iron_block");
                textures.addProperty("particle", "minecraft:block/iron_block");
                templates = metal;
            } else {
                // wood gate: posts keep the gate's own texture, frame = log, rails = stripped log
                ResourceLocation gateId = ForgeRegistries.BLOCKS.getKey(baseGate);
                parent = gateId.getNamespace() + ":block/" + gateId.getPath();
                String[] logs = logTextures(gateId);
                textures.addProperty("frame", logs[0]);
                textures.addProperty("rail", logs[1]);
                templates = wood;
            }

            HalfFenceContent.put(files, "blockstates/" + path + ".json", blockstate(ourModel));
            HalfFenceContent.put(files, "models/block/" + path + "_double_closed.json", model(parent, textures, templates.doubleClosed()));
            HalfFenceContent.put(files, "models/block/" + path + "_double_open.json", model(parent, textures, templates.doubleOpen()));
            HalfFenceContent.put(files, "models/block/" + path + "_swing_closed.json", model(parent, textures, templates.swingClosed()));
            // swing open model comes with the swing style (step 3); closed for now
            HalfFenceContent.put(files, "models/block/" + path + "_swing_open.json", model(parent, textures, templates.swingClosed()));
            HalfFenceContent.put(files, "models/block/" + path + "_empty.json", model(parent, textures, empty));
            HalfFenceContent.put(files, "models/item/" + path + ".json", model(parent, textures, templates.item()));
        });
    }

    private record Templates(JsonObject doubleClosed, JsonObject doubleOpen, JsonObject swingClosed, JsonObject item) {
        static Templates read(String name) {
            return new Templates(
                    HalfFenceContent.readTemplate("template_" + name + "_double_closed"),
                    HalfFenceContent.readTemplate("template_" + name + "_double_open"),
                    HalfFenceContent.readTemplate("template_" + name + "_swing_closed"),
                    HalfFenceContent.readTemplate("template_" + name + "_item"));
        }
    }

    // part 0 draws the whole gate, part 1 draws nothing
    private static String blockstate(String model) {
        JsonObject variants = new JsonObject();
        ROTATION.forEach((facing, y) -> {
            for (GateStyle style : GateStyle.values()) {
                for (boolean open : new boolean[]{false, true}) {
                    String key = "facing=" + facing.getSerializedName() + ",open=" + open + ",style=" + style.getSerializedName();

                    JsonObject gate = new JsonObject();
                    gate.addProperty("model", model + "_" + style.getSerializedName() + (open ? "_open" : "_closed"));
                    if (y != 0) gate.addProperty("y", y);
                    variants.add(key + ",part=0", gate);

                    JsonObject nothing = new JsonObject();
                    nothing.addProperty("model", model + "_empty");
                    variants.add(key + ",part=1", nothing);
                }
            }
        });
        JsonObject blockstate = new JsonObject();
        blockstate.add("variants", variants);
        return blockstate.toString();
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

    // frame = log (bark), rails = stripped log; falls back to the gate's planks if no matching log exists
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