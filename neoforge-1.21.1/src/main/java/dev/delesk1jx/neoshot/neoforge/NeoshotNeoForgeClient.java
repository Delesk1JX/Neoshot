package dev.delesk1jx.neoshot.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import dev.delesk1jx.neoshot.legacy.NeoshotCommands;
import dev.delesk1jx.neoshot.legacy.NeoshotLegacy;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

public final class NeoshotNeoForgeClient {
    private static final String CLOTH_MOD_ID = "cloth_config";
    private static KeyMapping captureKey;

    private NeoshotNeoForgeClient() {
    }

    static void init(IEventBus modBus, ModContainer container) {
        NeoshotLegacy.configure(FMLPaths.CONFIGDIR.get(), new NeoForgePlatform());

        modBus.addListener(NeoshotNeoForgeClient::registerKeys);
        NeoForge.EVENT_BUS.addListener(NeoshotNeoForgeClient::registerCommands);
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (modContainer, parent) -> openConfigScreen(parent));
    }

    private static void registerCommands(RegisterClientCommandsEvent event) {
        NeoshotCommands.register(event.getDispatcher());
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        captureKey = new KeyMapping("key.neoshot.capture", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F9, "key.categories.misc");
        event.register(captureKey);
        NeoshotLegacy.setCaptureKey(captureKey);
    }

    public static Screen openConfigScreen(Screen parent) {
        if (ModList.get().isLoaded(CLOTH_MOD_ID)) {
            return ClothScreens.create(parent);
        }
        return new MissingClothScreen(parent);
    }
}
