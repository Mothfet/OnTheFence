package com.mothfet.onthefence.resources;

import com.mothfet.onthefence.OnTheFence;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;

public class OTFPacks {
    public static void onAddPackFinders(AddPackFindersEvent event) {
        PackType type = event.getPackType();
        String id = OnTheFence.MODID + "_generated_" + (type == PackType.CLIENT_RESOURCES ? "assets" : "data");

        event.addRepositorySource(consumer -> {
            Pack pack = Pack.readMetaAndCreate(id, Component.literal("On The Fence: generated"), true,
                    packId -> new GeneratedPack(packId, type), type, Pack.Position.BOTTOM, PackSource.BUILT_IN);
            if (pack != null) {
                consumer.accept(pack);
            }
        });
    }
}