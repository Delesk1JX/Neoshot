package dev.delesk1jx.neoshot.neoforge;

import dev.delesk1jx.neoshot.legacy.NeoshotLegacy;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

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
                        button -> NeoshotLegacy.openScreenshotsFolder())
                .bounds(this.width / 2 - 155, buttonY, 150, 20)
                .build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_OK, button -> this.minecraft.setScreen(parent))
                .bounds(this.width / 2 + 5, buttonY, 150, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int y = Math.max(30, this.height / 3 - 20);
        graphics.drawCenteredString(this.font, this.title, centerX, y, 0xFFFFFF);
        y += 24;

        List<FormattedCharSequence> lines = this.font.split(Component.translatable("neoshot.config.cloth_missing"), Math.min(360, this.width - 40));
        for (FormattedCharSequence line : lines) {
            graphics.drawCenteredString(this.font, line, centerX, y, 0xD0D0D0);
            y += 12;
        }

        y += 12;
        graphics.drawCenteredString(this.font, Component.translatable("neoshot.config.cloth_path"), centerX, y, 0xD0D0D0);
        y += 16;
        for (FormattedCharSequence line : this.font.split(Component.literal(NeoshotLegacy.configPath().toAbsolutePath().toString()), Math.min(420, this.width - 40))) {
            graphics.drawCenteredString(this.font, line, centerX, y, 0x9AD0FF);
            y += 12;
        }
    }
}
