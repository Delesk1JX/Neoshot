package dev.delesk1jx.neoshot.forge;

import com.mojang.blaze3d.platform.InputConstants;
import dev.delesk1jx.neoshot.legacy.NeoshotCommands;
import dev.delesk1jx.neoshot.legacy.NeoshotLegacy;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;

public final class NeoshotForgeClient {
    private static final String CLOTH_MOD_ID = "cloth_config";
    private static KeyMapping captureKey;

    private NeoshotForgeClient() {
    }

    static void init() {
        NeoshotLegacy.configure(FMLPaths.CONFIGDIR.get(), new ForgePlatform());

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(NeoshotForgeClient::registerKeys);
        MinecraftForge.EVENT_BUS.addListener(NeoshotForgeClient::registerCommands);

        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> openConfigScreen(parent)));
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        captureKey = new KeyMapping("key.neoshot.capture", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F9, "key.categories.misc");
        event.register(captureKey);
        NeoshotLegacy.setCaptureKey(captureKey);
    }

    private static void registerCommands(RegisterClientCommandsEvent event) {
        NeoshotCommands.register(event.getDispatcher());
    }

    public static Screen openConfigScreen(Screen parent) {
        if (ModList.get().isLoaded(CLOTH_MOD_ID)) {
            return ClothScreens.create(parent);
        }
        return new MissingClothScreen(parent);
    }
}
