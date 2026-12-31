<div align="center">

<img src="docs/icon.png" alt="Neoshot" width="180"/>

# Neoshot

<img src="https://img.shields.io/badge/Minecraft-1.20.1%20%7C%201.21.1%20%7C%2026.1.2%20%7C%2026.3%20%7C%2026.4-62B47A?style=for-the-badge" alt="Minecraft 1.20.1, 1.21.1, 26.1.2, 26.3 and 26.4"/> <img src="https://img.shields.io/badge/Loaders-Forge%20%C2%B7%20NeoForge-DF8A3A?style=for-the-badge" alt="Forge and NeoForge"/> <a href="https://github.com/Delesk1JX/Neoshot/releases"><img src="https://img.shields.io/badge/Release-v0.1.0-2F80ED?style=for-the-badge" alt="Release v0.1.0"/></a> <img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="MIT"/>

<a href="README.md"><img src="https://img.shields.io/badge/English-3F3D42?style=for-the-badge" alt="English"/></a> <a href="README.ru.md"><img src="https://img.shields.io/badge/%D0%A0%D1%83%D1%81%D1%81%D0%BA%D0%B8%D0%B9-98938F?style=for-the-badge" alt="Русский"/></a>

<h3>High-resolution Minecraft screenshots, on your terms.</h3>

</div>

Neoshot is an independent high-resolution screenshot mod for Forge 1.20.1 and NeoForge 1.21.1, 26.1.2, 26.3 and 26.4 (including 26.4.1). It takes a picture far larger than your window: pick a custom size or a multiple of the current window, choose the format, wait for shaders to settle, hide the HUD if you want, and get a ready-to-share image in `screenshots/`.

Fabrishot and Mineshot are the inspiration for this project. Neoshot is not a fork or a port of either: its code, configuration, screens, messages and translations are its own. See [Credits and licence](#credits-and-licence).

## Features

- **Any size.** Set an explicit width and height, or choose **Window scale** and let Neoshot multiply the current framebuffer by 1x–4x at capture time. The 1x–4x preset follows your window and fullscreen changes automatically.
- **Four formats.** PNG, JPG (quality 90), TGA and BMP, encoded off the render thread with `stb_image_write`.
- **Frame delay.** Number of frames to render at the new resolution before grabbing the image. Raise it for shaders or slow scene loading.
- **HUD control.** Hide the HUD for captures and restore it afterwards. On 1.20.1, 1.21.1 and 26.1.2 you can also keep the HUD at normal pixel size instead of scaling it with the capture resolution.
- **Predictable file names.** `neoshot_%time%` by default. `%time%` becomes the local date and time, `%world%` becomes the world or server name (`no_world` outside a world). Reserved characters are replaced, and colliding names get `_2`, `_3`, and so on.
- **Keybind and override.** A dedicated, rebindable key (F9 by default) works in-game and in menus. An option lets the vanilla screenshot key run Neoshot instead and cancels the vanilla screenshot.
- **Optional Cloth Config screen.** If Cloth Config is installed, the Configure button in the mod list opens a full settings screen. Without it, Neoshot works normally and shows a short screen with the path to `config/neoshot.json`.
- **Small public API.** Other mods can listen to capture and save events on their loader's event bus. See [For mod authors](#for-mod-authors).
- **19 languages**, including English, Russian, Ukrainian, Belarusian, German, French, Spanish (Mexico), Japanese, Chinese (Simplified and Traditional), Dutch, Portuguese (Brazil), Swedish, Finnish, Estonian, Turkish, Malay, Vietnamese and Malay (Jawi).

## Supported versions

| Minecraft | Loader | Build against | Java | Jar |
| --- | --- | --- | --- | --- |
| 1.20.1 | Forge 47.x | Forge 47.4.10 | 17 | `neoshot-0.1.0+1.20.1-forge.jar` |
| 1.21.1 | NeoForge 21.1.x | NeoForge 21.1.269 | 21 | `neoshot-0.1.0+1.21.1-neoforge.jar` |
| 26.1.2 | NeoForge 26.1.2.x | NeoForge 26.1.2.130 | 25 | `neoshot-0.1.0+26.1.2-neoforge.jar` |
| 26.3 | NeoForge 26.3.x | NeoForge 26.3.0.119 | 25 | `neoshot-0.1.0+26.3-neoforge.jar` |
| 26.4 and 26.4.1 | NeoForge 26.4.x | NeoForge 26.4.0.34-beta | 25 | `neoshot-0.1.0+26.4-neoforge.jar` |

The 26.4 jar is compiled against the 26.4 line and declares `[26.4, 26.5)`, so one file serves both 26.4 and 26.4.1. NeoForge builds for 26.4 are still beta; the jar is marked accordingly on download pages. Every build is client-only and does not need to be installed on a server.

Cloth Config is optional on all versions. Tested versions: Cloth Config 11.1.136 (Forge 1.20.1), 15.0.140 (NeoForge 1.21.1), 26.1.170, 26.3.172 and 26.4.162.

## Installation

1. Install the loader for your Minecraft version: Forge 47.x for 1.20.1, NeoForge 21.1.x for 1.21.1, or NeoForge 26.x for the 26.x builds.
2. Put the matching `neoshot-...+<mc>-<loader>.jar` into your `mods/` folder.
3. Optionally install [Cloth Config](https://modrinth.com/mod/cloth-config) for the in-game settings screen.

## Usage

- Press **F9** (or your bound key under **Options → Controls → Misc**) to take a large screenshot.
- Change the key, the resolution, the format and the HUD options in `config/neoshot.json`, or through **Mods → Neoshot → Configure** when Cloth Config is installed.
- Screenshots are written to `.minecraft/screenshots/` (or the instance's game directory). The chat shows a clickable file name when the image is saved.

### Configuration

`config/neoshot.json` is created on first start:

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

| Key | Default | Meaning |
| --- | --- | --- |
| `filenamePattern` | `neoshot_%time%` | File name before the extension. `%time%` inserts `yyyy-MM-dd_HH.mm.ss`, `%world%` the world or server name. |
| `overrideScreenshotKey` | `false` | When true, the vanilla screenshot key takes a Neoshot capture and does not create a vanilla screenshot. |
| `hideHud` | `false` | Hide the HUD while the capture is taken. |
| `saveFile` | `true` | Write the captured image to disk. Turn off only when another mod consumes the capture event. |
| `disableGuiScaling` | `false` | Keep the HUD at its normal pixel size instead of scaling it with the capture resolution (1.20.1, 1.21.1 and 26.1.2). |
| `resolutionMode` | `CUSTOM` | `CUSTOM` uses `width` and `height`; `WINDOW_SCALE` multiplies the current framebuffer size by `windowScale`. |
| `width` | `3840` | Capture width in pixels for `CUSTOM`. Must fit the GPU texture limit. |
| `height` | `2160` | Capture height in pixels for `CUSTOM`. Must fit the GPU texture limit. |
| `windowScale` | `2` | Multiplier for `WINDOW_SCALE`, from 1 to 4. |
| `delayFrames` | `3` | Frames rendered after the resolution switch before reading the image, from 3 to 200. |
| `format` | `PNG` | One of `PNG`, `JPG`, `TGA`, `BMP`. |

Values outside the safe ranges are clamped on load. A file that cannot be parsed is moved to `neoshot.json.broken` and replaced with defaults. Captures whose size exceeds `min(65535, GPU max texture size)` are refused with a chat message instead of failing inside the renderer.

### How captures work on each version line

- **1.20.1 / 1.21.1:** the main render target is temporarily resized to the capture size, the GUI scale is adjusted, the scene renders there for the configured number of frames, then the image is read and the target is restored.
- **26.1.2:** the window reports the capture dimensions to the game while the main target is enlarged through the renderer's own resize path.
- **26.3 / 26.4:** captures use the newer render-state pipeline: the window framebuffer size is switched for the capture, the renderer extracts the frame at that size, and the original size is restored before the image is encoded.

In every case only one capture runs at a time, encoding happens on a separate daemon thread, and the window/HUD state is restored even if grabbing the image throws.

## For mod authors

Each jar exposes two events on the loader's game bus:

- `dev.delesk1jx.neoshot.api.ScreenshotCapturedEvent` — fired on the client thread after the image has been grabbed and before it is encoded. Carries the `NativeImage`, the planned file (`null` when `saveFile` is off) and a copy of the configuration. Do not close the image.
- `dev.delesk1jx.neoshot.api.ScreenshotSavedEvent` — fired on the client thread after the file has been written. Carries the file path.

```java
// NeoForge
NeoForge.EVENT_BUS.addListener((ScreenshotCapturedEvent event) -> {
    // event.image(), event.plannedFile(), event.config()
});

// Forge 1.20.1
MinecraftForge.EVENT_BUS.addListener((ScreenshotCapturedEvent event) -> {
    // ...
});
```

Listeners must not close the `NativeImage`; Neoshot closes it after the optional save. With `"saveFile": false` the capture event is the only consumer of the image.

## Building

Requirements: JDK 21 to run the root Gradle wrapper, JDK 25 for the 26.x builds (Gradle can provision the rest through toolchains). The 1.20.1 module uses Java 17, the 1.21.1 module Java 21, and all 26.x modules Java 25.

```bash
# Forge 1.20.1 and NeoForge 1.21.1 (from the repository root)
./gradlew build
./gradlew dist

# 26.1.2, 26.3 and 26.4, each in its own directory with JDK 25
cd 26.1.2 && ./gradlew build dist
cd ../26.3 && ./gradlew build dist
cd ../26.4 && ./gradlew build dist
```

On Windows use `gradlew.bat`. `dist` copies one file per target into `dist/` using the release names from the table above. `./gradlew :common:test` runs the configuration, naming and resolution tests.

The repository layout mirrors the other ports by the same author:

```text
Neoshot/
├── common/            configuration model, JSON store, file naming, resolution math, tests, translations, icon
├── legacy/            shared client capture code for 1.20.1 Forge and 1.21.1 NeoForge
├── forge-1.20.1/      Forge entry point, key mapping, Cloth screen, fallback screen, events, mixins
├── neoforge-1.21.1/   NeoForge entry point for 1.21.1
├── 26.1.2/neoforge/   NeoForge 26.1.2 port
├── 26.3/neoforge/     NeoForge 26.3 port
├── 26.4/neoforge/     NeoForge 26.4 port (one jar for 26.4 and 26.4.1)
├── docs/              icon, store descriptions, verification notes
└── .github/workflows/ CI and release workflows
```

The root build runs ForgeGradle and ModDevGradle side by side for the two legacy targets; every 26.x target is a separate Gradle build so its plugin, Java and renderer requirements stay isolated. Shared metadata lives in the root `gradle.properties` and is read by the 26.x builds as well.

## Verification

The `0.1.0` builds were checked in a development client on every target: 3840×2160 captures from the main menu with the expected dimensions and colours, all four output formats, window-scale and custom sizes, screenshot-key override, HUD hiding (checked with the F3 debug overlay), invalid-size rejection, and the same 26.4 jar on both 26.4 and 26.4.1. The Cloth Config screen was clicked through on 1.20.1 and 1.21.1; on 26.x Cloth Config loaded alongside the mod. Details and the list of things not covered are in [docs/verification.md](docs/verification.md). CI builds and unit-tests all five jars; GPU rendering checks are run locally because GitHub runners have no Minecraft-capable GPU.

## Credits and licence

Neoshot is an independent implementation. It contains no code, assets or translations copied from Fabrishot or Mineshot; those projects are credited as the inspiration and as behavioural references:

- [Fabrishot](https://github.com/ramidzkh/fabrishot) by Ramid Khan (MIT) — a minimal Fabric take on Mineshot.
- [Mineshot](https://github.com/ata4/mineshot) by ata4 — the original high-resolution screenshot mod.

Neoshot is distributed under the **MIT License**. See [LICENSE](LICENSE).

Store descriptions for Modrinth and CurseForge are kept in [docs/store-description.md](docs/store-description.md) (English) and [docs/store-description.ru.md](docs/store-description.ru.md) (Russian).
