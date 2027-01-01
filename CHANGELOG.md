# Changelog

All notable changes to Neoshot are documented in this file.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and releases use [Semantic Versioning](https://semver.org/).
A Russian translation is available in [CHANGELOG.ru.md](CHANGELOG.ru.md).

## [1.0.2] - 2027-01-01

### Fixed

- The filename-pattern tooltip is now built from the raw translation string with `Component.literal(...)` instead of `Component.translatable(...)`, so literal placeholders bypass Minecraft's translation format parser entirely.
- Restored the `%date%`, `%dimension%` and `%format%` placeholders after Forge/NeoForge's language loader rewrites unsupported `%d`/`%f` specifiers to `%s` (`%sate%`, `%simension%`, `%sormat%`), so the tooltip shows the correct placeholder names on every loader version.

## [1.0.1] - 2027-01-01

### Fixed

- Literal percent signs in the filename-pattern tooltip are now escaped (`%%`) in all 19 languages, so placeholder names render reliably as `%time%`, `%dimension%` and so on instead of being treated as format specifiers.
- The settings-screen capture preview now wraps long lines inside its row and uses a taller row; validation errors show the concrete message in red without the redundant "Capture size is unavailable" prefix.
- Tooltips on custom settings rows (resolution source, aspect ratio) now wrap to the screen width instead of being clipped at the right edge.

### Changed

- Added a localization regression test for the escaped percent placeholders; 48 common tests pass.

## [1.0.0] - 2027-01-01

### Added

- **Live capture preview** in the Cloth Config settings screen: resolved capture width and height with megapixels, estimated RGBA buffer size in MiB and the resulting file name. The preview updates as width, height, format, filename pattern or aspect ratio change and shows a red validation error when a side exceeds the GPU texture limit or the total size exceeds 64 megapixels.
- **Aspect-ratio lock** setting `aspectRatio` (default `OFF`) with values `OFF`, `WINDOW`, `RATIO_16_9`, `RATIO_16_10`, `RATIO_4_3`, `RATIO_21_9`, `RATIO_32_9`, `RATIO_1_1` and `RATIO_9_16`. While editing custom size in the settings screen, the other field follows live; 4:3 gives 3840×2880 from a width of 3840 and 2160×2880 from a height of 2160. Captures use the saved `width` and `height`, and presets keep their exact dimensions and reset the lock to `OFF`.
- **More filename placeholders**: `%date%` (`yyyy-MM-dd`), `%dimension%`, `%biome%`, `%player%` and `%counter%` (five-digit per-session capture number: `00001`, `00002`, …). Outside a world the world, dimension and biome placeholders use `no_world` and the player placeholder uses `no_player`.
- **Save indicator** setting `showSaveIndicator` (default `true`): shows "Saving screenshot…" or "Copying screenshot…" on the action bar while a capture is being saved or copied, with a toggle in the Cloth Config screen and `neoshot.json`.

### Changed

- All new labels, tooltips, preview lines and action-bar messages are translated into all 19 supported languages.
- 26.x shared sources were consolidated into `26-shared/` (platform, image writer, events, mixin, Cloth screen and helpers) and `26.3-4-shared/` (26.3/26.4 client code) to remove duplicated copies.
- Audited and narrowed `catch (Throwable)` blocks across the capture and UI code to `RuntimeException` or `Exception`, so fatal `Error`s are no longer swallowed; capture setup and frame-grab cleanup still restores the window and resources before rethrowing an `Error`.
- Existing configs receive defaults `showSaveIndicator = true` and `aspectRatio = OFF` on load; presets in the settings screen store exact dimensions and set `aspectRatio = OFF`.
- Added the CurseForge badge and links to the English and Russian READMEs, updated the store descriptions and verification notes, and recorded the user's manual confirmation that the mod works on other versions and that clipboard copying works normally.

## [0.3.0] - 2027-01-01

### Added

- Optional per-request countdown argument for `/neoshot capture`: `/neoshot capture <0-30>` overrides `countdownSeconds` for that one capture without changing `neoshot.json`. For example, `/neoshot capture 3` starts a 3-second countdown even when the configured value is `0`, and `/neoshot capture 0` skips a configured countdown. Without an argument the command still uses the config value. Values outside 0–30 are rejected by the command.
- Updated `/neoshot` help text in all 19 languages, README, store descriptions and verification checklist for the new argument.

## [0.2.4] - 2027-01-01

### Changed

- AWT is now enabled by a `MainMixin` injected at the head of `net.minecraft.client.main.Main.main` on every target (Forge 1.20.1, NeoForge 1.21.1, 26.1.2, 26.3 and 26.4). It clears `java.awt.headless` on non-macOS before any mod or AWT class can initialize it, matching the approach used by established screenshot-clipboard mods.
- Removed `NeoshotClipboard.prepare()` and the runtime property reset; the mixin is now the single place responsible for enabling AWT on Windows/Linux.
- Removed the Windows PowerShell fallback and `WindowsClipboard`, so Neoshot no longer launches any external process or PowerShell window. macOS continues to use `osascript`.

## [0.2.3] - 2027-01-01

### Fixed

- Clipboard copy now works in a real Minecraft client. The game's main class sets `java.awt.headless=true` at startup, which made the AWT clipboard reject every capture with `The AWT clipboard is not available in a headless environment`. Neoshot now clears the headless flag early on Windows/Linux before AWT is initialized.
- On Windows, if AWT is still unavailable or headless was already cached by another mod, clipboard copying falls back to a hidden PowerShell/.NET `System.Windows.Forms.Clipboard` call using the same PNG image. macOS keeps using `osascript`.

## [0.2.2] - 2027-01-01

### Fixed

- Restored the hover tooltip for the resolution source row in Cloth Config (`neoshot.config.resolution_mode.tooltip`). `ButtonRowEntry` now supports Cloth Config's public tooltip API and shows the explanation when the row is hovered, without reflection or reverting to the enum selector.

## [0.2.1] - 2027-01-01

### Fixed

- Screenshot names are now reserved atomically before a capture starts, encoded into a temporary file and moved into place only after encoding succeeds. Cancelled or failed captures remove their placeholder instead of overwriting an earlier screenshot.
- Screenshot saving and clipboard copying now use a bounded queue: at most two in-flight images and 64 megapixels in total. A capture requested while the queue is full is refused with a chat message instead of letting queued images exhaust memory.
- The macOS `osascript` clipboard copy now enforces its 15-second timeout even if the process writes output or hangs.
- Pending screenshot writes are flushed for up to 10 seconds on JVM shutdown; queued tasks that cannot finish are cancelled and their images and reserved files are cleaned up.
- `ConfigStore` now separates read, parse and write errors. A valid config is no longer moved to `.broken` when a rewrite fails, and older broken backups are kept as `.broken.2`, `.broken.3` and so on.
- `/neoshot capture` now reports failure when the capture cannot be prepared instead of always returning success.
- Filename sanitization works on Unicode code points and limits the prefix to 180 UTF-8 bytes, re-checks for empty names after truncation and avoids Windows reserved names (`CON`, `NUL`, `COM1` and others).
- The capture countdown now uses real elapsed time (capped at one second per frame) and pauses while the window is minimized, so it no longer slows down at low FPS.
- The Cloth Config resolution mode now uses a custom cycling button instead of reflecting into Cloth Config internals, removing the broken `forceCustom` fallback.
- `gradlew` scripts are executable in Git again.

### Changed

- `v0.2.0` is marked as a prerelease and superseded by `v0.2.1`.
- Added automated tests for queue limits and shutdown, atomic file writing, concurrent name reservation, config write failures and migration, Unicode filenames, and locale key/placeholder consistency.

## [0.2.0] - 2027-01-01

### Added

- **Clipboard copy.** Each finished capture is copied to the system clipboard as a PNG image, including when `saveFile` is off. Controlled by `copyToClipboard` (on by default) in `config/neoshot.json` and in the Cloth Config screen. A clipboard error is reported in chat and the log without cancelling the file save.
- **Capture feedback.** Chat now reports both saving and copying (`Screenshot saved as … · Copied to clipboard`) and shows separate messages for clipboard-only captures and clipboard or folder errors.
- **JPEG quality setting.** `jpegQuality` from 1 to 100 (default 90) applies to JPG captures and is editable in Cloth Config.
- **Countdown before capture.** `countdownSeconds` from 0 to 30 (default 0, disabled). The remaining seconds appear on the action bar in a world and in chat outside a world. Pressing the capture key or running `/neoshot capture` again cancels the countdown. The resolution is checked before the countdown starts and again when it ends, so window or fullscreen changes during the countdown are respected.
- **Resolution presets.** Cloth Config has `4K` (3840×2160), `8K` (7680×4320) and `Ultrawide` (3440×1440) buttons that switch to custom size and fill the width and height fields. The same presets are available as `UHD_4K`, `UHD_8K` and `ULTRAWIDE` values of `resolutionMode`.
- **More filename placeholders.** `%width%` and `%height%` add the capture size and `%format%` adds the lowercase file format (`png`, `jpg`, `tga`, `bmp`) alongside `%time%` and `%world%`.
- **Open screenshots folder.** A button in the Cloth Config screen and on the fallback screen without Cloth Config opens the `screenshots/` folder. A new client command `/neoshot folder` does the same.
- **Client commands.** `/neoshot` shows help, `/neoshot capture` starts or cancels a capture, and `/neoshot folder` opens the screenshots folder. They are client-side, need no operator permissions and work in singleplayer and on servers.
- **New mod icon** and this changelog.

### Changed

- All new labels, tooltips and messages are translated into all 19 supported languages.
- Existing `neoshot.json` files receive defaults for the new fields on load.

## [0.1.1] - 2026-12-31

### Fixed

- Narrowed loader metadata ranges: Forge 1.20.1 accepts Minecraft `[1.20.1,1.20.2)` and Forge `[47,48)`; NeoForge 1.21.1 accepts Minecraft `[1.21.1,1.21.2)` and NeoForge `[21.1,21.2)`. `loaderVersion` stays `[4,)` because it refers to FML, not NeoForge.
- Captures larger than 64 megapixels (8192×8192; for example 8192×8193) are rejected with a chat message instead of reaching the renderer. All 19 translations include the new message.
- Toggling fullscreen or changing the window size while a capture is waiting now cancels the capture and restores the window, GUI and HUD using the actual new framebuffer size. This covers 1.20.1/1.21.1, 26.1.2, and 26.3/26.4.
- `disableGuiScaling` now also honours the setting when the GUI scale is set to Auto on 1.20.1/1.21.1, and its documentation no longer restricts it to some versions.

### Removed

- Unused `neoshot.message.busy` translation key.
- Stale "26.1.2" comments in the 26.3/26.4 sources, the obsolete "Full notes are generated below." sentence from the release workflow, and the `an project` typo in the English store description.

### Changed

- `v0.1.0` was marked as a superseded prerelease pointing to `v0.1.1`.

## [0.1.0] - 2026-12-31

### Added

- Initial release for Forge 1.20.1 and NeoForge 1.21.1, 26.1.2, 26.3 and 26.4/26.4.1.
- Custom capture size, window-scale multiplier, PNG/JPG/TGA/BMP output, frame delay, HUD hiding, GUI scaling control, filename patterns, rebindable capture key, vanilla screenshot key override, optional Cloth Config screen, event API and 19 languages.

[1.0.2]: https://github.com/Delesk1JX/Neoshot/releases/tag/v1.0.2
[1.0.1]: https://github.com/Delesk1JX/Neoshot/releases/tag/v1.0.1
[1.0.0]: https://github.com/Delesk1JX/Neoshot/releases/tag/v1.0.0
[0.3.0]: https://github.com/Delesk1JX/Neoshot/releases/tag/v0.3.0
[0.2.4]: https://github.com/Delesk1JX/Neoshot/releases/tag/v0.2.4
[0.2.3]: https://github.com/Delesk1JX/Neoshot/releases/tag/v0.2.3
[0.2.2]: https://github.com/Delesk1JX/Neoshot/releases/tag/v0.2.2
[0.2.1]: https://github.com/Delesk1JX/Neoshot/releases/tag/v0.2.1
[0.2.0]: https://github.com/Delesk1JX/Neoshot/releases/tag/v0.2.0
[0.1.1]: https://github.com/Delesk1JX/Neoshot/releases/tag/v0.1.1
[0.1.0]: https://github.com/Delesk1JX/Neoshot/releases/tag/v0.1.0
