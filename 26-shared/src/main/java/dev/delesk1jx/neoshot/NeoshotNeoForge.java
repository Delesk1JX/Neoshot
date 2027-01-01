package dev.delesk1jx.neoshot;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(NeoshotClient.MOD_ID)
public final class NeoshotNeoForge {
    public NeoshotNeoForge(IEventBus modBus, ModContainer container) {
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            NeoshotNeoForgeClient.init(modBus, container);
        }
    }
}
