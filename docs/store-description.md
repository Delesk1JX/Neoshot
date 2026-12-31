# Neoshot — store description (English)

## Short summary

High-resolution screenshots with your own resolution, format, timing, countdown and clipboard copy. Forge 1.20.1 and NeoForge 1.21.1, 26.1.2, 26.3 and 26.4/26.4.1.

## Description

Neoshot takes screenshots far larger than your window. Choose an exact size, a 4K/8K/Ultrawide preset or a 1x–4x multiple of the current window, decide whether the HUD should be visible, pick one of four image formats, set an optional countdown, and let shaders settle before the frame is read. The finished image lands in `screenshots/` with a clickable file link in chat and is copied to the clipboard as a PNG image by default.

Neoshot is a project inspired by Fabrishot and Mineshot.

### Features

- Custom width and height, fixed 4K/8K/Ultrawide presets, or Window scale mode (1x–4x, recalculated at capture time).
- PNG, JPG (quality 1–100, default 90), TGA and BMP output.
- Copy each capture to the system clipboard as a PNG image, even when saving to disk is off; the option can be turned off.
- Countdown before capture (0–30 seconds) with action-bar progress and cancellation by pressing the capture key again.
- Configurable frame delay for shaders and slow scenes.
- Hide HUD for captures, with an option to keep the HUD at normal pixel size.
- File name pattern with `%time%`, `%world%`, `%width%`, `%height%` and `%format%`, safe characters and automatic `_2`, `_3` suffixes.
- Rebindable capture key (F9 by default) that also works in menus, and optional override of the vanilla screenshot key.
- Client commands `/neoshot capture` and `/neoshot folder`, plus an Open folder button in the settings and fallback screens.
- Optional Cloth Config settings screen with resolution-preset buttons; the mod works fully without it.
- 19 languages.
- Small event API for other mods.

### Configuration

The file `config/neoshot.json` is created on first launch. With Cloth Config installed, open **Mods → Neoshot → Configure**.

```json
{
  "filenamePattern": "neoshot_%time%",
  "overrideScreenshotKey": false,
  "hideHud": false,
  "saveFile": true,
  "copyToClipboard": true,
  "disableGuiScaling": false,
  "resolutionMode": "CUSTOM",
  "width": 3840,
  "height": 2160,
  "windowScale": 2,
  "delayFrames": 3,
  "countdownSeconds": 0,
  "jpegQuality": 90,
  "format": "PNG"
}
```