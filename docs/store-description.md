# Neoshot

Neoshot takes high-resolution screenshots in Minecraft with your own resolution, format, timing and HUD rules — and copies the finished image to the clipboard. For Forge 1.20.1 and NeoForge 1.21.1, 26.1.2, 26.3 and 26.4/26.4.1.

## What does this mod do?

Neoshot captures a frame much larger than your window: choose an exact size, a fixed 4K (3840×2160), 8K (7680×4320) or Ultrawide (3440×1440) preset, or a 1x–4x scale of the current window. Pick PNG, JPG (quality 1–100), TGA or BMP, hide the HUD or keep it at normal pixel size, wait for shaders with a configurable frame delay, and optionally add a 0–30 second countdown before the capture.

The finished screenshot is saved to `screenshots/` and copied to the system clipboard as a PNG image by default, even when saving to disk is turned off. Copying can be disabled in the config (`copyToClipboard`). File names can use `%time%`, `%world%`, `%width%`, `%height%` and `%format%`.

Neoshot is client-side: it does not need to be installed on a server.

## How to use it?

Press F9 (rebindable under Options → Controls → Misc) or run `/neoshot capture`. With a countdown enabled, press the key or run the command again to cancel it. `/neoshot folder` or the Open folder button in the settings opens the screenshots folder.

Change settings in `config/neoshot.json`, or install Cloth Config to use **Mods → Neoshot → Configure**. Cloth Config is optional, and the mod works fully without it. The settings screen includes resolution-preset buttons and a resolution-source button with a hover tooltip.

JPG quality, HUD rules, filename pattern, clipboard copying, countdown, capture key and other options are documented in the README.

## Examples and help

- [README: features, configuration and commands](https://github.com/Delesk1JX/Neoshot/blob/main/README.md)
- [For mod authors: events API](https://github.com/Delesk1JX/Neoshot/blob/main/README.md#for-mod-authors)
- [Changelog](https://github.com/Delesk1JX/Neoshot/blob/main/CHANGELOG.md)
- [Russian description](https://github.com/Delesk1JX/Neoshot/blob/main/README.ru.md)

Neoshot is a project inspired by Fabrishot and Mineshot.
