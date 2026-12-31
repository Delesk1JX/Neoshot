package dev.delesk1jx.neoshot.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Window.class)
public interface WindowPaddingAccessor {
    @Invoker("framebufferWidthPadding")
    int neoshot$framebufferWidthPadding();
}
