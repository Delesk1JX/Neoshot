package dev.delesk1jx.neoshot.mixin;

import dev.delesk1jx.neoshot.NeoshotClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class RenderHookMixin {
    @Inject(
            method = "renderFrame",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V",
                    shift = At.Shift.AFTER))
    private void neoshot$afterRender(boolean advanceGameTime, CallbackInfo callback) {
        NeoshotClient.afterRender();
    }
}
