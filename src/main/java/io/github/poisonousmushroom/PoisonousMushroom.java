package io.github.poisonousmushroom;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(PoisonousMushroom.ID)
public final class PoisonousMushroom {
    public static final String ID = "poisonousmushroom";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PoisonousMushroom(IEventBus modBus) {
        ModContent.register(modBus);
        NeoForge.EVENT_BUS.addListener(ModContent::registerBrewing);
        NeoForge.EVENT_BUS.register(SurvivalEvents.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
