package dev.delesk1jx.neoshot;

import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Read-only Cloth Config row that displays live capture estimates. */
public final class PreviewRowEntry extends AbstractConfigListEntry<Void> {
    private static final int ROW_HEIGHT = 72;
    private static final int MAX_LINES = 5;
    private final Supplier<List<Component>> lines;

    public PreviewRowEntry(Component fieldName, Supplier<List<Component>> lines) {
        super(fieldName, false);
        this.lines = lines;
    }

    @Override
    public Void getValue() {
        return null;
    }

    @Override
    public Optional<Void> getDefaultValue() {
        return Optional.empty();
    }

    @Override
    public int getItemHeight() {
        return ROW_HEIGHT;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int index, int y, int x, int entryWidth,
                                   int entryHeight, int mouseX, int mouseY, boolean isHovered, float delta) {
        super.extractRenderState(graphics, index, y, x, entryWidth, entryHeight, mouseX, mouseY, isHovered, delta);
        Minecraft minecraft = Minecraft.getInstance();
        graphics.text(minecraft.font, getFieldName(), x + 6, y + 4, getPreferredTextColor());
        int wrapWidth = Math.max(40, entryWidth - 12);
        int lineY = y + 17;
        int drawn = 0;
        outer:
        for (Component line : lines.get()) {
            int color = colorOf(line, getPreferredTextColor());
            for (FormattedCharSequence part : minecraft.font.split(line, wrapWidth)) {
                if (drawn >= MAX_LINES) {
                    break outer;
                }
                graphics.text(minecraft.font, part, x + 6, lineY, color);
                lineY += 11;
                drawn++;
            }
        }
    }

    private static int colorOf(Component component, int fallback) {
        TextColor color = component.getStyle().getColor();
        return color == null ? fallback : color.getValue() | 0xFF000000;
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return Collections.emptyList();
    }

    @Override
    public List<? extends NarratableEntry> narratables() {
        return Collections.emptyList();
    }
}
