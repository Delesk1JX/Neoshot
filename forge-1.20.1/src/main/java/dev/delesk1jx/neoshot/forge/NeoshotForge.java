package dev.delesk1jx.neoshot.forge;

import dev.delesk1jx.neoshot.legacy.NeoshotLegacy;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(NeoshotLegacy.MOD_ID)
public final class NeoshotForge {
    public NeoshotForge() {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            NeoshotForgeClient.init();
        }
    }
}
