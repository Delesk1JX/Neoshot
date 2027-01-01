# Neoshot

Neoshot is a client-side mod that takes high-resolution screenshots in Minecraft with your own resolution, format, timing and HUD rules.

## What does this mod do?

Neoshot captures a frame much larger than your window: choose an exact size, a fixed 4K (3840×2160), 8K (7680×4320) or Ultrawide (3440×1440) preset, or a 1x–4x scale of the current window. Pick PNG, JPG (quality 1–100), TGA or BMP, hide the HUD or keep it at normal pixel size, wait for shaders with a configurable frame delay, and optionally add a 0–30 second countdown before the capture.

The finished screenshot is saved to `screenshots/` and copied to the system clipboard as a PNG image by default. Copying can be disabled in the config (`copyToClipboard`). File names can use `%time%`, `%world%`, `%width%`, `%height%` and `%format%`.

## How to use it?

Press F9 (rebindable) or run `/neoshot capture`. Use `/neoshot capture 3` for a one-off 3-second countdown or `/neoshot capture 0` to skip a configured countdown. With a countdown enabled, press the key or run the command again to cancel it. `/neoshot folder` or the Open folder button in the settings opens the screenshots folder.

Change settings in `config/neoshot.json`. Cloth Config is optional.

Neoshot is a project inspired by Fabrishot and Mineshot.
