package dev.delesk1jx.neoshot;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class MissingClothScreen extends Screen {
    private final Screen parent;

    public MissingClothScreen(Screen parent) {
        super(Component.translatable("neoshot.config.cloth_title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int buttonY = this.height - 52;
        addRenderableWidget(Button.builder(Component.translatable("neoshot.config.open_folder"),
                        button -> NeoshotClient.openScreenshotsFolder())
                .bounds(this.width / 2 - 155, buttonY, 150, 20)
                .build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_OK, button -> this.minecraft.gui.setScreen(parent))
                .bounds(this.width / 2 + 5, buttonY, 150, 20)
                .build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int y = Math.max(30, this.height / 3 - 20);
        graphics.centeredText(this.font, this.getTitle(), centerX, y, 0xFFFFFFFF);
        y += 24;

        for (FormattedCharSequence line : this.font.split(Component.translatable("neoshot.config.cloth_missing"), Math.min(360, this.width - 40))) {
            graphics.centeredText(this.font, line, centerX, y, 0xFFD0D0D0);
            y += 12;
        }

        y += 12;
        graphics.centeredText(this.font, Component.translatable("neoshot.config.cloth_path"), centerX, y, 0xFFD0D0D0);
        y += 16;
        for (FormattedCharSequence line : this.font.split(Component.literal(NeoshotClient.configPath().toAbsolutePath().toString()), Math.min(420, this.width - 40))) {
            graphics.centeredText(this.font, line, centerX, y, 0xFF9AD0FF);
            y += 12;
        }
    }
}
