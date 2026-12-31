package dev.delesk1jx.neoshot.api;

import net.minecraftforge.eventbus.api.Event;

import java.nio.file.Path;

/** Fired on the client thread after a Neoshot screenshot has been written to disk. */
public class ScreenshotSavedEvent extends Event {
    private final Path file;

    public ScreenshotSavedEvent(Path file) {
        this.file = file;
    }

    public Path file() {
        return file;
    }
}
