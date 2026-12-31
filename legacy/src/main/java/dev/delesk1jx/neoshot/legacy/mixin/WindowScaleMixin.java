package dev.delesk1jx.neoshot.legacy.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.delesk1jx.neoshot.legacy.NeoshotLegacy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Window.class)
public abstract class WindowScaleMixin {
    @Inject(method = "calculateScale", at = @At("RETURN"), cancellable = true)
    private void neoshot$adjustCaptureScale(int maxScale, boolean enforceUnicode, CallbackInfoReturnable<Integer> callback) {
        if (NeoshotLegacy.isCapturing()) {
            int adjusted = NeoshotLegacy.adjustGuiScale((Window) (Object) this, callback.getReturnValue(), maxScale);
            callback.setReturnValue(adjusted);
        }
    }
}
