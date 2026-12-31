package dev.delesk1jx.neoshot.legacy.mixin;

import dev.delesk1jx.neoshot.legacy.NeoshotLegacy;
import net.minecraft.client.KeyboardHandler;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardMixin {
    @Inject(
            method = "keyPress",
            at = @At(value = "FIELD",
                    target = "Lnet/minecraft/client/Options;keyScreenshot:Lnet/minecraft/client/KeyMapping;",
                    opcode = org.objectweb.asm.Opcodes.GETFIELD))
    private void neoshot$captureKey(long window, int key, int scanCode, int action, int modifiers, CallbackInfo callback) {
        if (action == GLFW.GLFW_PRESS) {
            NeoshotLegacy.onCaptureKey(key, scanCode);
        }
    }

    @Inject(
            method = "keyPress",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/Screenshot;grab(Ljava/io/File;Lcom/mojang/blaze3d/pipeline/RenderTarget;Ljava/util/function/Consumer;)V",
                    shift = At.Shift.BEFORE),
            cancellable = true)
    private void neoshot$overrideVanillaScreenshot(long window, int key, int scanCode, int action, int modifiers, CallbackInfo callback) {
        if (NeoshotLegacy.overrideScreenshotKey()) {
            NeoshotLegacy.onVanillaScreenshotKey();
            callback.cancel();
        }
    }
}
