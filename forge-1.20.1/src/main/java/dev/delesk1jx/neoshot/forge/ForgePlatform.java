package dev.delesk1jx.neoshot.forge;

import com.mojang.blaze3d.platform.NativeImage;
import dev.delesk1jx.neoshot.NeoshotConfig;
import dev.delesk1jx.neoshot.api.ScreenshotCapturedEvent;
import dev.delesk1jx.neoshot.api.ScreenshotSavedEvent;
import dev.delesk1jx.neoshot.legacy.Platform;
import net.minecraftforge.common.MinecraftForge;

import java.nio.file.Path;

final class ForgePlatform implements Platform {
    @Override
    public void onImageCaptured(NativeImage image, Path target, NeoshotConfig config) {
        MinecraftForge.EVENT_BUS.post(new ScreenshotCapturedEvent(image, target, config));
    }

    @Override
    public void onFileSaved(Path file) {
        MinecraftForge.EVENT_BUS.post(new ScreenshotSavedEvent(file));
    }
}
