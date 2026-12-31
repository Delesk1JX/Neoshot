package dev.delesk1jx.neoshot.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.delesk1jx.neoshot.NeoshotClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Window.class)
public abstract class WindowMixin {
    @Inject(method = "calculateScale", at = @At("RETURN"), cancellable = true)
    private void neoshot$captureScale(int maxScale, boolean enforceUnicode, CallbackInfoReturnable<Integer> callback) {
        if (NeoshotClient.isCapturing()) {
            callback.setReturnValue(NeoshotClient.captureGuiScale());
        }
    }
}
