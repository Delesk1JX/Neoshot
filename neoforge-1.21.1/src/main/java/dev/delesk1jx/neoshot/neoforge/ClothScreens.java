package dev.delesk1jx.neoshot.neoforge;

import dev.delesk1jx.neoshot.FileFormat;
import dev.delesk1jx.neoshot.NeoshotConfig;
import dev.delesk1jx.neoshot.ResolutionMode;
import dev.delesk1jx.neoshot.legacy.ButtonRowEntry;
import dev.delesk1jx.neoshot.legacy.NeoshotLegacy;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.gui.entries.EnumListEntry;
import me.shedaniel.clothconfig2.gui.entries.IntegerListEntry;
import me.shedaniel.clothconfig2.gui.entries.SelectionListEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Isolated so that Cloth Config classes are only loaded when the mod is installed. */
final class ClothScreens {
    private ClothScreens() {
    }

    static Screen create(Screen parent) {
        NeoshotConfig draft = NeoshotLegacy.config();
        boolean[] forceCustom = {false};
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.translatable("neoshot.config.title"))
                .setSavingRunnable(() -> {
                    if (forceCustom[0]) {
                        draft.resolutionMode = ResolutionMode.CUSTOM;
                    }
                    NeoshotLegacy.saveConfig(draft);
                });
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

        category.addEntry(entries.startBooleanToggle(Component.translatable("neoshot.config.copy_to_clipboard"), draft.copyToClipboard)
                .setDefaultValue(true)
                .setTooltip(Component.translatable("neoshot.config.copy_to_clipboard.tooltip"))
                .setSaveConsumer(value -> draft.copyToClipboard = value)
                .build());

        category.addEntry(entries.startBooleanToggle(Component.translatable("neoshot.config.disable_gui_scaling"), draft.disableGuiScaling)
                .setDefaultValue(false)
                .setTooltip(Component.translatable("neoshot.config.disable_gui_scaling.tooltip"))
                .setSaveConsumer(value -> draft.disableGuiScaling = value)
                .build());

        EnumListEntry<ResolutionMode> modeEntry = entries.startEnumSelector(Component.translatable("neoshot.config.resolution_mode"),
                        ResolutionMode.class, draft.resolutionMode)
                .setDefaultValue(ResolutionMode.CUSTOM)
                .setEnumNameProvider(mode -> Component.translatable(resolutionModeKey((ResolutionMode) mode)))
                .setTooltip(Component.translatable("neoshot.config.resolution_mode.tooltip"))
                .setSaveConsumer(value -> draft.resolutionMode = forceCustom[0] ? ResolutionMode.CUSTOM : value)
                .build();
        category.addEntry(modeEntry);

        int maxDimension = NeoshotLegacy.maxDimension();

        IntegerListEntry widthEntry = entries.startIntField(Component.translatable("neoshot.config.width"), draft.width)
                .setDefaultValue(NeoshotConfig.DEFAULT_WIDTH)
                .setMin(1)
                .setMax(maxDimension)
                .setSaveConsumer(value -> draft.width = value)
                .build();
        category.addEntry(widthEntry);

        IntegerListEntry heightEntry = entries.startIntField(Component.translatable("neoshot.config.height"), draft.height)
                .setDefaultValue(NeoshotConfig.DEFAULT_HEIGHT)
                .setMin(1)
                .setMax(maxDimension)
                .setSaveConsumer(value -> draft.height = value)
                .build();
        category.addEntry(heightEntry);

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

        category.addEntry(entries.startIntField(Component.translatable("neoshot.config.countdown"), draft.countdownSeconds)
                .setDefaultValue(NeoshotConfig.DEFAULT_COUNTDOWN_SECONDS)
                .setMin(NeoshotConfig.MIN_COUNTDOWN_SECONDS)
                .setMax(NeoshotConfig.MAX_COUNTDOWN_SECONDS)
                .setTooltip(Component.translatable("neoshot.config.countdown.tooltip"))
                .setSaveConsumer(value -> draft.countdownSeconds = value)
                .build());

        category.addEntry(entries.startEnumSelector(Component.translatable("neoshot.config.format"),
                        FileFormat.class, draft.format)
                .setDefaultValue(FileFormat.PNG)
                .setSaveConsumer(value -> draft.format = value)
                .build());

        category.addEntry(entries.startIntField(Component.translatable("neoshot.config.jpeg_quality"), draft.jpegQuality)
                .setDefaultValue(NeoshotConfig.DEFAULT_JPEG_QUALITY)
                .setMin(NeoshotConfig.MIN_JPEG_QUALITY)
                .setMax(NeoshotConfig.MAX_JPEG_QUALITY)
                .setTooltip(Component.translatable("neoshot.config.jpeg_quality.tooltip"))
                .setSaveConsumer(value -> draft.jpegQuality = value)
                .build());

        category.addEntry(new ButtonRowEntry(Component.translatable("neoshot.config.presets"),
                ButtonRowEntry.button(Component.translatable("neoshot.config.preset.4k"), 58,
                        () -> applyPreset(ResolutionMode.UHD_4K, draft, widthEntry, heightEntry, modeEntry, forceCustom)),
                ButtonRowEntry.button(Component.translatable("neoshot.config.preset.8k"), 58,
                        () -> applyPreset(ResolutionMode.UHD_8K, draft, widthEntry, heightEntry, modeEntry, forceCustom)),
                ButtonRowEntry.button(Component.translatable("neoshot.config.preset.ultrawide"), 92,
                        () -> applyPreset(ResolutionMode.ULTRAWIDE, draft, widthEntry, heightEntry, modeEntry, forceCustom))));

        category.addEntry(new ButtonRowEntry(Component.translatable("neoshot.config.folder"),
                ButtonRowEntry.button(Component.translatable("neoshot.config.open_folder"), 120,
                        NeoshotLegacy::openScreenshotsFolder)));

        return builder.build();
    }

    private static String resolutionModeKey(ResolutionMode mode) {
        return switch (mode) {
            case CUSTOM -> "neoshot.config.resolution_mode.custom";
            case WINDOW_SCALE -> "neoshot.config.resolution_mode.window_scale";
            case UHD_4K -> "neoshot.config.resolution_mode.uhd_4k";
            case UHD_8K -> "neoshot.config.resolution_mode.uhd_8k";
            case ULTRAWIDE -> "neoshot.config.resolution_mode.ultrawide";
        };
    }

    private static void applyPreset(ResolutionMode preset, NeoshotConfig draft,
                                    IntegerListEntry widthEntry, IntegerListEntry heightEntry,
                                    EnumListEntry<ResolutionMode> modeEntry, boolean[] forceCustom) {
        draft.resolutionMode = ResolutionMode.CUSTOM;
        draft.width = preset.presetWidth();
        draft.height = preset.presetHeight();
        widthEntry.setValue(Integer.toString(preset.presetWidth()));
        heightEntry.setValue(Integer.toString(preset.presetHeight()));
        if (!selectEnumValue(modeEntry, ResolutionMode.CUSTOM)) {
            forceCustom[0] = true;
        }
    }

    /** Updates Cloth Config's enum selector without rewriting its UI; field names are stable in Cloth Config. */
    private static boolean selectEnumValue(EnumListEntry<?> entry, Enum<?> value) {
        try {
            Field valuesField = SelectionListEntry.class.getDeclaredField("values");
            valuesField.setAccessible(true);
            List<?> values = (List<?>) valuesField.get(entry);
            int index = values.indexOf(value);
            if (index < 0) {
                return false;
            }
            Field indexField = SelectionListEntry.class.getDeclaredField("index");
            indexField.setAccessible(true);
            ((AtomicInteger) indexField.get(entry)).set(index);
            return true;
        } catch (Throwable ignored) {
            // If Cloth Config internals change, width and height still apply and saving forces Custom size.
            return false;
        }
    }
}
