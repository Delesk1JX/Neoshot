package dev.delesk1jx.neoshot.neoforge;

import dev.delesk1jx.neoshot.NeoshotConfig;
import dev.delesk1jx.neoshot.ResolutionMode;
import dev.delesk1jx.neoshot.legacy.NeoshotLegacy;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.gui.entries.IntegerListEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Isolated so that Cloth Config classes are only loaded when the mod is installed. */
final class ClothScreens {
    private ClothScreens() {
    }

    static Screen create(Screen parent) {
        NeoshotConfig draft = NeoshotLegacy.config();
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.translatable("neoshot.config.title"))
                .setSavingRunnable(() -> NeoshotLegacy.saveConfig(draft));
        ConfigEntryBuilder entries = builder.entryBuilder();
        ConfigCategory category = builder.getOrCreateCategory(Component.translatable("neoshot.config.category"));

        category.addEntry(entries.startStrField(Component.translatable("neoshot.config.filename"), draft.filenamePattern)
                .setDefaultValue(NeoshotConfig.DEFAULT_FILENAME_PATTERN)
                .setTooltip(Component.translatable("neoshot.config.filename.tooltip"))
                .setSaveConsumer(value -> draft.filenamePattern = value)
                .build());

        category.addEntry(entries.startBooleanToggle(Component.translatable("neoshot.config.override"), draft.overrideScreenshotKey)
                .setDefaultValue(false)
                .setSaveConsumer(value -> draft.overrideScreenshotKey = value)
                .build());

        category.addEntry(entries.startBooleanToggle(Component.translatable("neoshot.config.hide_hud"), draft.hideHud)
                .setDefaultValue(false)
                .setTooltip(Component.translatable("neoshot.config.hide_hud.tooltip"))
                .setSaveConsumer(value -> draft.hideHud = value)
                .build());

        category.addEntry(entries.startBooleanToggle(Component.translatable("neoshot.config.save_file"), draft.saveFile)
                .setDefaultValue(true)
                .setTooltip(Component.translatable("neoshot.config.save_file.tooltip"))
                .setSaveConsumer(value -> draft.saveFile = value)
                .build());

        category.addEntry(entries.startBooleanToggle(Component.translatable("neoshot.config.disable_gui_scaling"), draft.disableGuiScaling)
                .setDefaultValue(false)
                .setTooltip(Component.translatable("neoshot.config.disable_gui_scaling.tooltip"))
                .setSaveConsumer(value -> draft.disableGuiScaling = value)
                .build());

        category.addEntry(entries.startEnumSelector(Component.translatable("neoshot.config.resolution_mode"),
                        ResolutionMode.class, draft.resolutionMode)
                .setDefaultValue(ResolutionMode.CUSTOM)
                .setEnumNameProvider(mode -> Component.translatable(mode == ResolutionMode.CUSTOM
                        ? "neoshot.config.resolution_mode.custom" : "neoshot.config.resolution_mode.window_scale"))
                .setTooltip(Component.translatable("neoshot.config.resolution_mode.tooltip"))
                .setSaveConsumer(value -> draft.resolutionMode = value)
                .build());

        int maxDimension = NeoshotLegacy.maxDimension();

        IntegerListEntry width = entries.startIntField(Component.translatable("neoshot.config.width"), draft.width)
                .setDefaultValue(NeoshotConfig.DEFAULT_WIDTH)
                .setMin(1)
                .setMax(maxDimension)
                .setSaveConsumer(value -> draft.width = value)
                .build();
        category.addEntry(width);

        IntegerListEntry height = entries.startIntField(Component.translatable("neoshot.config.height"), draft.height)
                .setDefaultValue(NeoshotConfig.DEFAULT_HEIGHT)
                .setMin(1)
                .setMax(maxDimension)
                .setSaveConsumer(value -> draft.height = value)
                .build();
        category.addEntry(height);

        category.addEntry(entries.startIntField(Component.translatable("neoshot.config.window_scale"), draft.windowScale)
                .setDefaultValue(NeoshotConfig.DEFAULT_WINDOW_SCALE)
                .setMin(NeoshotConfig.MIN_WINDOW_SCALE)
                .setMax(NeoshotConfig.MAX_WINDOW_SCALE)
                .setTooltip(Component.translatable("neoshot.config.window_scale.tooltip"))
                .setSaveConsumer(value -> draft.windowScale = value)
                .build());

        category.addEntry(entries.startIntField(Component.translatable("neoshot.config.delay"), draft.delayFrames)
                .setDefaultValue(NeoshotConfig.DEFAULT_DELAY_FRAMES)
                .setMin(NeoshotConfig.MIN_DELAY_FRAMES)
                .setMax(NeoshotConfig.MAX_DELAY_FRAMES)
                .setTooltip(Component.translatable("neoshot.config.delay.tooltip"))
                .setSaveConsumer(value -> draft.delayFrames = value)
                .build());

        category.addEntry(entries.startEnumSelector(Component.translatable("neoshot.config.format"),
                        dev.delesk1jx.neoshot.FileFormat.class, draft.format)
                .setDefaultValue(dev.delesk1jx.neoshot.FileFormat.PNG)
                .setSaveConsumer(value -> draft.format = value)
                .build());

        return builder.build();
    }
}
