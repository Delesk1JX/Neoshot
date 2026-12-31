package dev.delesk1jx.neoshot.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.delesk1jx.neoshot.NeoshotClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardMixin {
    @Inject(
            method = "keyPress",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;handleGlobalKeyPress(Lcom/mojang/blaze3d/platform/InputConstants$Key;Z)Z",
                    shift = At.Shift.BEFORE))
    private void neoshot$captureKey(long handle, int action, KeyEvent event, CallbackInfo callback) {
        if (action == 1) {
            NeoshotClient.onKeyEvent(event);
        }
    }
}
