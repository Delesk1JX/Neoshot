# Neoshot

Neoshot is a client-side mod that takes high-resolution screenshots in Minecraft with your own resolution, format, timing and HUD rules.

## What does this mod do?

Neoshot captures a frame much larger than your window: choose an exact size, a fixed 4K (3840×2160), 8K (7680×4320) or Ultrawide (3440×1440) preset, or a 1x-4x scale of the current window. The settings screen shows a live preview with the resolved dimensions and megapixels, RGBA memory use and the resulting file name, and can lock width and height to an aspect ratio such as 4:3 (for example 3840×2880 and 2160×2880), 16:9, 16:10, 21:9, 1:1 or 9:16. Pick PNG, JPG (quality 1-100), TGA or BMP, hide the HUD or keep it at normal pixel size, wait for shaders with a configurable frame delay, and optionally add a 0-30 second countdown before the capture.

The finished screenshot is saved to `screenshots/` and copied to the system clipboard as a PNG image by default. Copying can be disabled in the config (`copyToClipboard`). File names can use `%time%`, `%date%`, `%world%`, `%dimension%`, `%biome%`, `%player%`, `%counter%`, `%width%`, `%height%` and `%format%`. A short action-bar indicator can be shown while saving or copying (`showSaveIndicator`).

## How to use it?

Press F9 (rebindable) or run `/neoshot capture`. Use `/neoshot capture 3` for a one-off 3-second countdown or `/neoshot capture 0` to skip a configured countdown. With a countdown enabled, press the key or run the command again to cancel it. `/neoshot folder` or the Open folder button in the settings opens the screenshots folder.

Change settings in `config/neoshot.json`, or through the optional Cloth Config screen, including the live preview, aspect-ratio lock and save-indicator toggle.

Neoshot is a project inspired by Fabrishot and Mineshot.
