package dev.delesk1jx.neoshot.legacy;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** Client-side commands registered through the loader's client command event. */
public final class NeoshotCommands {
    private NeoshotCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("neoshot")
                .executes(context -> {
                    context.getSource().sendSuccess(() -> Component.translatable("neoshot.command.help"), false);
                    return 1;
                })
                .then(Commands.literal("capture")
                        .executes(context -> NeoshotLegacy.requestCapture(true) ? 1 : 0)
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 30))
                                .executes(context -> NeoshotLegacy.requestCapture(true,
                                        IntegerArgumentType.getInteger(context, "seconds")) ? 1 : 0)))
                .then(Commands.literal("folder").executes(context -> {
                    if (NeoshotLegacy.openScreenshotsFolder()) {
                        context.getSource().sendSuccess(() -> Component.translatable("neoshot.command.folder_opened"), false);
                        return 1;
                    }
                    return 0;
                })));
    }
}
