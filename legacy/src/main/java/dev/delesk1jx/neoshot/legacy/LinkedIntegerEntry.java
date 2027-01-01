package dev.delesk1jx.neoshot.legacy;

import me.shedaniel.clothconfig2.gui.entries.IntegerListEntry;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Integer field that reports live text changes, used to keep width and height in sync. */
public final class LinkedIntegerEntry extends IntegerListEntry {
    private boolean updating;
    private final IntConsumer changeListener;

    public LinkedIntegerEntry(Component name, int value, Component resetKey, Supplier<Integer> defaultValue,
                              Consumer<Integer> saveConsumer, IntConsumer changeListener) {
        super(name, value, resetKey, defaultValue, saveConsumer);
        this.changeListener = changeListener;
        this.textFieldWidget.setResponder(this::onTextChanged);
    }

    @Override
    public void setValue(String value) {
        boolean previous = updating;
        updating = true;
        try {
            super.setValue(value);
        } finally {
            updating = previous;
        }
    }

    private void onTextChanged(String text) {
        if (updating || text == null) {
            return;
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return;
        }
        int value;
        try {
            value = Integer.parseInt(trimmed);
        } catch (NumberFormatException exception) {
            return;
        }
        if (changeListener != null) {
            changeListener.accept(value);
        }
    }
}
