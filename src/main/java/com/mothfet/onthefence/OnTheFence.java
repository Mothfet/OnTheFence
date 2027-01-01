package com.mothfet.onthefence;

import com.mojang.logging.LogUtils;
import com.mothfet.onthefence.client.HalfFenceModels;
import com.mothfet.onthefence.client.SwingGateClicks;
import com.mothfet.onthefence.client.SwingGateModels;
import com.mothfet.onthefence.registry.OTFBlocks;
import com.mothfet.onthefence.registry.OTFCreativeTab;
import com.mothfet.onthefence.resources.OTFPacks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

@Mod(OnTheFence.MODID)
public class OnTheFence {
    public static final String MODID = "onthefence";

    public static final Logger LOGGER = LogUtils.getLogger();

    public OnTheFence() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        modEventBus.addListener(OTFBlocks::onRegister);
        OTFCreativeTab.TABS.register(modEventBus);
        modEventBus.addListener(OTFPacks::onAddPackFinders);


        if (FMLEnvironment.dist == Dist.CLIENT) {
            modEventBus.addListener(EventPriority.LOWEST, HalfFenceModels::onModifyBakingResult);
            modEventBus.addListener(SwingGateModels::onModifyBakingResult);
            modEventBus.addListener(SwingGateModels::onBlockColors);
            modEventBus.addListener(SwingGateModels::onItemColors);
            MinecraftForge.EVENT_BUS.addListener(SwingGateClicks::onUseKey);
        }
    }
}