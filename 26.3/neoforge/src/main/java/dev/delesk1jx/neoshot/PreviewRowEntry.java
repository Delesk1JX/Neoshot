package dev.delesk1jx.neoshot;

import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Read-only Cloth Config row that displays live capture estimates. */
public final class PreviewRowEntry extends AbstractConfigListEntry<Void> {
    private static final int ROW_HEIGHT = 60;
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
        List<Component> preview = lines.get();
        int lineY = y + 17;
        for (int i = 0; i < preview.size() && i < 4; i++) {
            Component line = preview.get(i);
            graphics.text(minecraft.font, line, x + 6, lineY, colorOf(line, getPreferredTextColor()));
            lineY += 11;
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
