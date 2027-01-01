package dev.delesk1jx.neoshot;

import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.Tooltip;
import me.shedaniel.math.Point;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/** A Cloth Config row with a label on the left and one or more buttons aligned to the right. */
public final class ButtonRowEntry extends AbstractConfigListEntry<Void> {
    private static final int GAP = 4;
    private static final int BUTTON_HEIGHT = 18;

    private final List<Button> buttons;
    private BooleanSupplier editedSupplier = () -> false;
    private Component[] tooltip = new Component[0];

    public ButtonRowEntry(Component fieldName, Button... buttons) {
        super(fieldName, false);
        this.buttons = Arrays.asList(buttons);
    }

    public static Button button(Component label, int width, Runnable action) {
        return Button.builder(label, button -> action.run())
                .bounds(0, 0, width, BUTTON_HEIGHT)
                .build();
    }

    public ButtonRowEntry setEditedSupplier(BooleanSupplier editedSupplier) {
        this.editedSupplier = editedSupplier;
        return this;
    }

    public ButtonRowEntry setTooltip(Component... tooltip) {
        this.tooltip = tooltip == null ? new Component[0] : tooltip;
        return this;
    }

    @Override
    public boolean isEdited() {
        return editedSupplier.getAsBoolean();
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
    public void extractRenderState(GuiGraphicsExtractor graphics, int index, int y, int x, int entryWidth,
                                   int entryHeight, int mouseX, int mouseY, boolean isHovered, float delta) {
        super.extractRenderState(graphics, index, y, x, entryWidth, entryHeight, mouseX, mouseY, isHovered, delta);
        graphics.text(Minecraft.getInstance().font, getFieldName(), x + 6, y + 6, getPreferredTextColor());

        int totalWidth = 0;
        for (Button button : buttons) {
            totalWidth += button.getWidth();
        }
        totalWidth += GAP * Math.max(0, buttons.size() - 1);
        int buttonX = x + entryWidth - totalWidth - 2;
        int buttonY = y + Math.max(2, (entryHeight - BUTTON_HEIGHT) / 2);
        for (Button button : buttons) {
            button.setX(buttonX);
            button.setY(buttonY);
            button.extractRenderState(graphics, mouseX, mouseY, delta);
            buttonX += button.getWidth() + GAP;
        }
        if (tooltip.length > 0 && isMouseInside(mouseX, mouseY, x, y, entryWidth, entryHeight)) {
            int wrapWidth = getConfigScreen() == null ? 320 : Math.max(80, getConfigScreen().width - 16);
            addTooltip(Tooltip.of(new Point(mouseX, mouseY), wrapLines(tooltip, wrapWidth)));
        }
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return buttons;
    }

    @Override
    public List<? extends NarratableEntry> narratables() {
        return buttons;
    }
}
