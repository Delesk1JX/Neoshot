package dev.delesk1jx.neoshot.neoforge;

import dev.delesk1jx.neoshot.legacy.NeoshotLegacy;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(NeoshotLegacy.MOD_ID)
public final class NeoshotNeoForge {
    public NeoshotNeoForge(IEventBus modBus, ModContainer container) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            NeoshotNeoForgeClient.init(modBus, container);
        }
    }
}
