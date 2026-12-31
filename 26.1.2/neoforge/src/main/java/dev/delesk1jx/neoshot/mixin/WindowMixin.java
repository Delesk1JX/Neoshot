package dev.delesk1jx.neoshot.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.delesk1jx.neoshot.NeoshotClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Window.class)
public abstract class WindowMixin {
    @Inject(method = {"getWidth", "getScreenWidth"}, at = @At("HEAD"), cancellable = true)
    private void neoshot$captureWidth(CallbackInfoReturnable<Integer> callback) {
        if (NeoshotClient.isCapturing()) {
            callback.setReturnValue(NeoshotClient.captureWidth());
        }
    }

    @Inject(method = {"getHeight", "getScreenHeight"}, at = @At("HEAD"), cancellable = true)
    private void neoshot$captureHeight(CallbackInfoReturnable<Integer> callback) {
        if (NeoshotClient.isCapturing()) {
            callback.setReturnValue(NeoshotClient.captureHeight());
        }
    }

    @Inject(method = "getGuiScaledWidth", at = @At("HEAD"), cancellable = true)
    private void neoshot$captureGuiWidth(CallbackInfoReturnable<Integer> callback) {
        if (NeoshotClient.isCapturing()) {
            callback.setReturnValue(NeoshotClient.captureGuiWidth());
        }
    }

    @Inject(method = "getGuiScaledHeight", at = @At("HEAD"), cancellable = true)
    private void neoshot$captureGuiHeight(CallbackInfoReturnable<Integer> callback) {
        if (NeoshotClient.isCapturing()) {
            callback.setReturnValue(NeoshotClient.captureGuiHeight());
        }
    }

    @Inject(method = "getGuiScale", at = @At("HEAD"), cancellable = true)
    private void neoshot$captureGuiScale(CallbackInfoReturnable<Integer> callback) {
        if (NeoshotClient.isCapturing()) {
            callback.setReturnValue(NeoshotClient.captureGuiScale());
        }
    }
}
