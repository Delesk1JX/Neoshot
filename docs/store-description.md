# Neoshot — store description (English)

## Short summary

High-resolution screenshots with your own resolution, format, timing and HUD rules. Forge 1.20.1 and NeoForge 1.21.1, 26.1.2, 26.3 and 26.4/26.4.1.

## Description

Neoshot takes screenshots far larger than your window. Choose an exact size or a 1x–4x multiple of the current window, decide whether the HUD should be visible, pick one of four image formats, and let shaders settle before the frame is read. The finished image lands in `screenshots/` with a clickable file link in chat.

Neoshot is an project inspired by Fabrishot and Mineshot.

### Features

- Custom width and height, or Window scale mode (1x–4x, recalculated at capture time).
- PNG, JPG (90), TGA and BMP output.
- Configurable frame delay for shaders and slow scenes.
- Hide HUD for captures, with an option to keep the HUD at normal pixel size.
- File name pattern with `%time%` and `%world%`, safe characters and automatic `_2`, `_3` suffixes.
- Rebindable capture key (F9 by default) that also works in menus.
- Optional override of the vanilla screenshot key.
- Optional Cloth Config settings screen; the mod works fully without it.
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
  "disableGuiScaling": false,
  "resolutionMode": "CUSTOM",
  "width": 3840,
  "height": 2160,
  "windowScale": 2,
  "delayFrames": 3,
  "format": "PNG"
}
```