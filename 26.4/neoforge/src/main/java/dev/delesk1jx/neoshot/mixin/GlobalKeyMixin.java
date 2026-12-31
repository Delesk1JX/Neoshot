package dev.delesk1jx.neoshot.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.delesk1jx.neoshot.NeoshotClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class GlobalKeyMixin {
    @Inject(
            method = "handleGlobalKeyPress",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/Screenshot;grab(Lnet/minecraft/client/Minecraft;Z)V",
                    shift = At.Shift.BEFORE),
            cancellable = true)
    private void neoshot$overrideVanillaScreenshot(InputConstants.Key key, boolean controlDown, CallbackInfoReturnable<Boolean> callback) {
        if (NeoshotClient.overrideScreenshotKey()) {
            NeoshotClient.onVanillaScreenshotKey();
            callback.setReturnValue(true);
        }
    }
}
