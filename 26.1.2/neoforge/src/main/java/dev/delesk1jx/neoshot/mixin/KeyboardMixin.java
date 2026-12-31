package dev.delesk1jx.neoshot.mixin;

import dev.delesk1jx.neoshot.NeoshotClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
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
    private void neoshot$captureKey(long handle, int action, KeyEvent event, CallbackInfo callback) {
        if (action == GLFW.GLFW_PRESS) {
            NeoshotClient.onKeyEvent(event);
        }
    }

    @Inject(
            method = "keyPress",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/Screenshot;grab(Ljava/io/File;Lcom/mojang/blaze3d/pipeline/RenderTarget;Ljava/util/function/Consumer;)V",
                    shift = At.Shift.BEFORE),
            cancellable = true)
    private void neoshot$overrideVanillaScreenshot(long handle, int action, KeyEvent event, CallbackInfo callback) {
        if (NeoshotClient.overrideScreenshotKey()) {
            NeoshotClient.onVanillaScreenshotKey();
            callback.cancel();
        }
    }
}
