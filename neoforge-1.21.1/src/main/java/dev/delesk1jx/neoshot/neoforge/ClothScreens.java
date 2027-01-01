package dev.delesk1jx.neoshot.neoforge;

import dev.delesk1jx.neoshot.AspectRatioMode;
import dev.delesk1jx.neoshot.AspectRatios;
import dev.delesk1jx.neoshot.CapturePreview;
import dev.delesk1jx.neoshot.CaptureResolution;
import dev.delesk1jx.neoshot.FileFormat;
import dev.delesk1jx.neoshot.FilenameTooltip;
import dev.delesk1jx.neoshot.NeoshotConfig;
import dev.delesk1jx.neoshot.ResolutionMode;
import dev.delesk1jx.neoshot.legacy.ButtonRowEntry;
import dev.delesk1jx.neoshot.legacy.LinkedIntegerEntry;
import dev.delesk1jx.neoshot.legacy.NeoshotLegacy;
import dev.delesk1jx.neoshot.legacy.PreviewRowEntry;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.gui.entries.EnumListEntry;
import me.shedaniel.clothconfig2.gui.entries.IntegerListEntry;
import me.shedaniel.clothconfig2.gui.entries.StringListEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.locale.Language;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Isolated so that Cloth Config classes are only loaded when the mod is installed. */
final class ClothScreens {
    private ClothScreens() {
    }

    static Screen create(Screen parent) {
        NeoshotConfig draft = NeoshotLegacy.config();
        if (draft.aspectRatio == null) {
            draft.aspectRatio = AspectRatioMode.OFF;
        }
        boolean[] modeEdited = {false};
        boolean[] aspectEdited = {false};

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.translatable("neoshot.config.title"))
                .setSavingRunnable(() -> NeoshotLegacy.saveConfig(draft));
        ConfigEntryBuilder entries = builder.entryBuilder();
        ConfigCategory category = builder.getOrCreateCategory(Component.translatable("neoshot.config.category"));

        StringListEntry filenameEntry = entries.startStrField(Component.translatable("neoshot.config.filename"), draft.filenamePattern)
                .setDefaultValue(NeoshotConfig.DEFAULT_FILENAME_PATTERN)
                .setTooltip(filenameTooltip())
                .setSaveConsumer(value -> draft.filenamePattern = value)
                .build();

        EnumListEntry<FileFormat> formatEntry = entries.startEnumSelector(Component.translatable("neoshot.config.format"),
                        FileFormat.class, draft.format)
                .setDefaultValue(FileFormat.PNG)
                .setSaveConsumer(value -> draft.format = value)
                .build();

        int maxDimension = NeoshotLegacy.maxDimension();
        int originalMaxDimension = maxDimension;

        Button[] modeButton = new Button[1];
        modeButton[0] = ButtonRowEntry.button(modeLabel(draft.resolutionMode), 170, () -> {
            draft.resolutionMode = nextMode(draft.resolutionMode);
            modeEdited[0] = true;
            modeButton[0].setMessage(modeLabel(draft.resolutionMode));
        });

        LinkedIntegerEntry[] widthEntryRef = new LinkedIntegerEntry[1];
        LinkedIntegerEntry[] heightEntryRef = new LinkedIntegerEntry[1];

        AspectRatioMode[] aspectState = {draft.aspectRatio};
        Button[] aspectButton = new Button[1];
        aspectButton[0] = ButtonRowEntry.button(aspectLabel(aspectState[0]), 140, () -> {
            AspectRatioMode next = nextAspect(aspectState[0]);
            aspectState[0] = next;
            draft.aspectRatio = next;
            aspectEdited[0] = true;
            aspectButton[0].setMessage(aspectLabel(next));
            if (next != AspectRatioMode.OFF) {
                int width = safeInt(widthEntryRef[0], draft.width);
                int[] windowSize = windowSize();
                int height = AspectRatios.heightFor(next, width, windowSize[0], windowSize[1], originalMaxDimension);
                heightEntryRef[0].setValue(Integer.toString(height));
            }
        });

        IntConsumer widthChanged = value -> {
            AspectRatioMode aspect = draft.aspectRatio;
            if (aspect == null || aspect == AspectRatioMode.OFF || heightEntryRef[0] == null) {
                return;
            }
            int[] windowSize = windowSize();
            int height = AspectRatios.heightFor(aspect, value, windowSize[0], windowSize[1], originalMaxDimension);
            heightEntryRef[0].setValue(Integer.toString(height));
        };
        IntConsumer heightChanged = value -> {
            AspectRatioMode aspect = draft.aspectRatio;
            if (aspect == null || aspect == AspectRatioMode.OFF || widthEntryRef[0] == null) {
                return;
            }
            int[] windowSize = windowSize();
            int width = AspectRatios.widthFor(aspect, value, windowSize[0], windowSize[1], originalMaxDimension);
            widthEntryRef[0].setValue(Integer.toString(width));
        };

        widthEntryRef[0] = new LinkedIntegerEntry(Component.translatable("neoshot.config.width"), draft.width,
                Component.translatable("text.cloth-config.reset_value"), () -> NeoshotConfig.DEFAULT_WIDTH,
                value -> draft.width = value, widthChanged);
        widthEntryRef[0].setMinimum(1).setMaximum(maxDimension);

        heightEntryRef[0] = new LinkedIntegerEntry(Component.translatable("neoshot.config.height"), draft.height,
                Component.translatable("text.cloth-config.reset_value"), () -> NeoshotConfig.DEFAULT_HEIGHT,
                value -> draft.height = value, heightChanged);
        heightEntryRef[0].setMinimum(1).setMaximum(maxDimension);

        IntegerListEntry windowScaleEntry = entries.startIntField(Component.translatable("neoshot.config.window_scale"), draft.windowScale)
                .setDefaultValue(NeoshotConfig.DEFAULT_WINDOW_SCALE)
                .setMin(NeoshotConfig.MIN_WINDOW_SCALE)
                .setMax(NeoshotConfig.MAX_WINDOW_SCALE)
                .setTooltip(Component.translatable("neoshot.config.window_scale.tooltip"))
                .setSaveConsumer(value -> draft.windowScale = value)
                .build();

        Supplier<List<Component>> previewLines = () -> buildPreview(draft, filenameEntry, formatEntry,
                widthEntryRef[0], heightEntryRef[0], windowScaleEntry, originalMaxDimension);

        category.addEntry(filenameEntry);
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

        category.addEntry(new ButtonRowEntry(Component.translatable("neoshot.config.resolution_mode"), modeButton[0])
                .setEditedSupplier(() -> modeEdited[0])
                .setTooltip(Component.translatable("neoshot.config.resolution_mode.tooltip")));
        category.addEntry(new ButtonRowEntry(Component.translatable("neoshot.config.aspect_ratio"), aspectButton[0])
                .setEditedSupplier(() -> aspectEdited[0])
                .setTooltip(Component.translatable("neoshot.config.aspect_ratio.tooltip")));
        category.addEntry(widthEntryRef[0]);
        category.addEntry(heightEntryRef[0]);
        category.addEntry(new PreviewRowEntry(Component.translatable("neoshot.config.preview"), previewLines));

        category.addEntry(windowScaleEntry);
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
        category.addEntry(formatEntry);
        category.addEntry(entries.startIntField(Component.translatable("neoshot.config.jpeg_quality"), draft.jpegQuality)
                .setDefaultValue(NeoshotConfig.DEFAULT_JPEG_QUALITY)
                .setMin(NeoshotConfig.MIN_JPEG_QUALITY)
                .setMax(NeoshotConfig.MAX_JPEG_QUALITY)
                .setTooltip(Component.translatable("neoshot.config.jpeg_quality.tooltip"))
                .setSaveConsumer(value -> draft.jpegQuality = value)
                .build());
        category.addEntry(entries.startBooleanToggle(Component.translatable("neoshot.config.show_save_indicator"), draft.showSaveIndicator)
                .setDefaultValue(true)
                .setTooltip(Component.translatable("neoshot.config.show_save_indicator.tooltip"))
                .setSaveConsumer(value -> draft.showSaveIndicator = value)
                .build());

        category.addEntry(new ButtonRowEntry(Component.translatable("neoshot.config.presets"),
                ButtonRowEntry.button(Component.translatable("neoshot.config.preset.4k"), 58,
                        () -> applyPreset(ResolutionMode.UHD_4K, draft, widthEntryRef[0], heightEntryRef[0],
                                modeButton[0], modeEdited, aspectButton[0], aspectState, aspectEdited)),
                ButtonRowEntry.button(Component.translatable("neoshot.config.preset.8k"), 58,
                        () -> applyPreset(ResolutionMode.UHD_8K, draft, widthEntryRef[0], heightEntryRef[0],
                                modeButton[0], modeEdited, aspectButton[0], aspectState, aspectEdited)),
                ButtonRowEntry.button(Component.translatable("neoshot.config.preset.ultrawide"), 92,
                        () -> applyPreset(ResolutionMode.ULTRAWIDE, draft, widthEntryRef[0], heightEntryRef[0],
                                modeButton[0], modeEdited, aspectButton[0], aspectState, aspectEdited))));
        category.addEntry(new ButtonRowEntry(Component.translatable("neoshot.config.folder"),
                ButtonRowEntry.button(Component.translatable("neoshot.config.open_folder"), 120,
                        NeoshotLegacy::openScreenshotsFolder)));

        return builder.build();
    }

    private static Component filenameTooltip() {
        String localized = Language.getInstance().getOrDefault("neoshot.config.filename.tooltip");
        return Component.literal(FilenameTooltip.restorePlaceholders(localized));
    }

    private static List<Component> buildPreview(NeoshotConfig draft, StringListEntry filenameEntry,
                                                EnumListEntry<FileFormat> formatEntry, LinkedIntegerEntry widthEntry,
                                                LinkedIntegerEntry heightEntry, IntegerListEntry windowScaleEntry,
                                                int maxDimension) {
        NeoshotConfig preview = draft.copy();
        String pattern = filenameEntry.getValue();
        if (pattern != null) {
            preview.filenamePattern = pattern;
        }
        FileFormat format = formatEntry.getValue();
        if (format != null) {
            preview.format = format;
        }
        preview.width = safeInt(widthEntry, draft.width);
        preview.height = safeInt(heightEntry, draft.height);
        preview.windowScale = safeInt(windowScaleEntry, draft.windowScale);
        var window = Minecraft.getInstance().getWindow();
        CapturePreview.Result result = CapturePreview.resolve(preview, window.getWidth(), window.getHeight(), maxDimension);
        List<Component> lines = new ArrayList<>();
        if (!result.valid) {
            MutableComponent reason = result.reason == CaptureResolution.Reason.TOO_MANY_PIXELS
                    ? Component.translatable("neoshot.message.too_many_pixels",
                    result.requestedWidth, result.requestedHeight, CaptureResolution.MAX_MEGAPIXELS)
                    : Component.translatable("neoshot.message.bad_resolution",
                    result.requestedWidth, result.requestedHeight, result.limit);
            lines.add(reason.withStyle(ChatFormatting.RED));
            return lines;
        }
        lines.add(Component.translatable("neoshot.config.preview.resolution",
                result.width, result.height, CapturePreview.megapixels(result.width, result.height)));
        lines.add(Component.translatable("neoshot.config.preview.memory",
                CapturePreview.mebibytes(result.width, result.height)));
        String filename = NeoshotLegacy.previewFileName(preview, result.width, result.height);
        if (filename.codePointCount(0, filename.length()) > 48) {
            filename = filename.substring(0, filename.offsetByCodePoints(0, 48)) + "...";
        }
        lines.add(Component.translatable("neoshot.config.preview.filename", filename));
        return lines;
    }

    private static int safeInt(IntegerListEntry entry, int fallback) {
        if (entry == null) {
            return fallback;
        }
        try {
            Integer value = entry.getValue();
            return value == null || value <= 0 ? fallback : value;
        } catch (RuntimeException exception) {
            return fallback;
        }
    }

    private static int[] windowSize() {
        var window = Minecraft.getInstance().getWindow();
        return new int[]{window.getWidth(), window.getHeight()};
    }

    private static Component modeLabel(ResolutionMode mode) {
        return Component.translatable(resolutionModeKey(mode));
    }

    private static ResolutionMode nextMode(ResolutionMode mode) {
        ResolutionMode[] values = ResolutionMode.values();
        return values[(mode.ordinal() + 1) % values.length];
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

    private static Component aspectLabel(AspectRatioMode mode) {
        if (mode == null) {
            mode = AspectRatioMode.OFF;
        }
        return switch (mode) {
            case OFF -> Component.translatable("neoshot.config.aspect_ratio.off");
            case WINDOW -> Component.translatable("neoshot.config.aspect_ratio.window");
            case RATIO_16_9 -> Component.literal("16:9");
            case RATIO_16_10 -> Component.literal("16:10");
            case RATIO_4_3 -> Component.literal("4:3");
            case RATIO_21_9 -> Component.literal("21:9");
            case RATIO_32_9 -> Component.literal("32:9");
            case RATIO_1_1 -> Component.literal("1:1");
            case RATIO_9_16 -> Component.literal("9:16");
        };
    }

    private static AspectRatioMode nextAspect(AspectRatioMode mode) {
        AspectRatioMode[] values = AspectRatioMode.values();
        return values[(mode.ordinal() + 1) % values.length];
    }

    private static void applyPreset(ResolutionMode preset, NeoshotConfig draft,
                                    LinkedIntegerEntry widthEntry, LinkedIntegerEntry heightEntry,
                                    Button modeButton, boolean[] modeEdited,
                                    Button aspectButton, AspectRatioMode[] aspectState, boolean[] aspectEdited) {
        draft.resolutionMode = ResolutionMode.CUSTOM;
        draft.width = preset.presetWidth();
        draft.height = preset.presetHeight();
        widthEntry.setValue(Integer.toString(preset.presetWidth()));
        heightEntry.setValue(Integer.toString(preset.presetHeight()));
        modeEdited[0] = true;
        modeButton.setMessage(modeLabel(ResolutionMode.CUSTOM));
        aspectState[0] = AspectRatioMode.OFF;
        draft.aspectRatio = AspectRatioMode.OFF;
        aspectEdited[0] = true;
        aspectButton.setMessage(aspectLabel(AspectRatioMode.OFF));
    }
}
