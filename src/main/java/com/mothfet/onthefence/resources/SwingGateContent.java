package com.mothfet.onthefence.resources;

import com.mothfet.onthefence.registry.OTFBlocks;
import net.minecraft.resources.ResourceLocation;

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
}