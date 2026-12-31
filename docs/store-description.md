# Neoshot — store description (English)

## Short summary

High-resolution screenshots with your own resolution, format, timing and HUD rules. Forge 1.20.1 and NeoForge 1.21.1, 26.1.2, 26.3 and 26.4/26.4.1.

## Description

Neoshot takes screenshots far larger than your window. Choose an exact size or a 1x–4x multiple of the current window, decide whether the HUD should be visible, pick one of four image formats, and let shaders settle before the frame is read. The finished image lands in `screenshots/` with a clickable file link in chat.

Neoshot is an independent project inspired by Fabrishot and Mineshot. It is not a fork or a port: the code, configuration, screens and translations are its own.

### Features

- Custom width and height, or Window scale mode (1x–4x, recalculated at capture time)
- PNG, JPG (90), TGA and BMP output
- Configurable frame delay for shaders and slow scenes
- Hide HUD for captures, with an option to keep the HUD at normal pixel size on 1.20.1, 1.21.1 and 26.1.2
- File name pattern with `%time%` and `%world%`, safe characters and automatic `_2`, `_3` suffixes
- Rebindable capture key (F9 by default) that also works in menus
- Optional override of the vanilla screenshot key
- Optional Cloth Config settings screen; the mod works fully without it
- 19 languages, including English, Russian, Ukrainian, German, French, Spanish, Japanese, Chinese, Portuguese, Dutch, Swedish, Finnish, Estonian, Turkish, Malay, Vietnamese and Malay (Jawi)
- Small event API for other mods

### Supported versions

| Minecraft | Loader | Jar |
| --- | --- | --- |
| 1.20.1 | Forge 47.x | `neoshot-0.1.0+1.20.1-forge.jar` |
| 1.21.1 | NeoForge 21.1.x | `neoshot-0.1.0+1.21.1-neoforge.jar` |
| 26.1.2 | NeoForge 26.1.2.x | `neoshot-0.1.0+26.1.2-neoforge.jar` |
| 26.3 | NeoForge 26.3.x | `neoshot-0.1.0+26.3-neoforge.jar` |
| 26.4 and 26.4.1 | NeoForge 26.4.x (beta) | `neoshot-0.1.0+26.4-neoforge.jar` |

All builds are client-only. Cloth Config is optional. NeoForge for 26.4 is currently beta, so the 26.4 file is labelled as beta on download pages.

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

### Links and licence

- Source and issue tracker: https://github.com/Delesk1JX/Neoshot
- Licence: MIT
- Inspiration: Fabrishot by Ramid Khan, Mineshot by ata4. No code or assets from those projects are included.
