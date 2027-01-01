# Verification

This file records automated checks and manual checks made on real launchers.

## Automated checks (1.0.2)

| Check | Result |
| --- | --- |
| `:common:test` — 48 tests: config round-trip, clamping, migration of old configs (including `aspectRatio` and `showSaveIndicator`), write-failure handling and unique broken backups; filename placeholders including `%date%`, `%dimension%`, `%biome%`, `%player%` and `%counter%`, Unicode/UTF-8 limits and Windows reserved names; concurrent atomic name reservation; countdown stepping at low FPS and capped gaps; capture queue limits, cleanup and shutdown; atomic image file writing and temp cleanup; legacy ABGR to ARGB conversion and image wrapping; resolution presets, per-side GPU limit and 64-megapixel total limit; aspect-ratio linking (including 4:3 at 3840×2880 and 2160×2880, window ratio and clamping); capture preview estimates and invalid-size reasons; locale key and placeholder consistency plus literal percent placeholders in the filename tooltip and restoration of loader-rewritten placeholders (`%sate%` → `%date%`, `%simension%` → `%dimension%`, `%sormat%` → `%format%`) across all 19 files | PASS |
| `forge-1.20.1:build` + `distJar` | PASS |
| `neoforge-1.21.1:build` + `distJar` | PASS |
| `26.1.2:neoforge:build` + `distJar` | PASS |
| `26.3:neoforge:build` + `distJar` | PASS |
| `26.4:neoforge:build` + `distJar` | PASS |
| Jar contents: mod version `1.0.2`, loader metadata and version ranges, mixin configs including `MainMixin`, Forge refmap, icon, 19 valid language files with 68 keys, new aspect-ratio/preview/helper classes, clipboard/queue/storage classes, licence; no Cloth Config classes bundled | PASS |
| Local `dist/` contents after build: five `neoshot-1.0.2+...` jars only | PASS |

Version ranges inside the built jars:

| Jar | Minecraft | Loader dependency |
| --- | --- | --- |
| `+1.20.1-forge` | `[1.20.1,1.20.2)` | Forge `[47,48)` |
| `+1.21.1-neoforge` | `[1.21.1,1.21.2)` | NeoForge `[21.1,21.2)` |
| `+26.1.2-neoforge` | `[26.1.2,26.2)` | NeoForge `[26.1.2,26.2)` |
| `+26.3-neoforge` | `[26.3,26.4)` | NeoForge `[26.3,26.4)` |
| `+26.4-neoforge` | `[26.4,26.5)` | NeoForge `[26.4,26.5)` |

NeoForge builds keep `loaderVersion = "[4,)"`, which is the FML loader version, not the NeoForge version. The NeoForge version range is in the `neoforge` dependency entry.

## Production verification

### Confirmed manual checks

- Recorded 2027-01-01: the user manually confirmed that the mod works on other Minecraft versions and that clipboard copying works normally in a real client.

### Remaining checks for 1.0.2

The `1.0.2` jars have passed unit tests, compilation and jar metadata checks. The checklist below has not been repeated on every target for `1.0.2`; complete it on the release jars (`dist/` or GitHub Release `v1.0.2`) before publishing 1.0.2 on CurseForge and record results here. Earlier development-client runs from the `0.1.0` cycle are historical and do not replace production checks, especially for Forge 1.20.1 (SRG names, reobfuscation and mixin refmap) and for 26.3/26.4 (Vulkan backend).

### Manual checklist per target

Targets: Forge 1.20.1, NeoForge 1.21.1, NeoForge 26.1.2, NeoForge 26.3, NeoForge 26.4 and NeoForge 26.4.1 (using the `+26.4-neoforge` jar).

Use the jars from `dist/` or the GitHub Release `v1.0.2`, not the Gradle `runClient` dev launch, except where a check explicitly needs a test harness.

1. **Launch and load.** Put the jar in a real instance's `mods/` folder (no dev classpath), start the client, confirm the mod is listed as version `1.0.2` with the icon, and check `logs/latest.log` for mixin, refmap, missing-dependency and loader errors.
   - Forge 1.20.1 is the priority: confirm there are no `Mixin` / refmap failures in the production SRG environment.
2. **Basic capture and clipboard.** Press F9, wait for the chat message, open the file in `screenshots/`, confirm 3840×2160, correct orientation and colours, and no black frame. Paste the clipboard into Discord, Telegram and an image editor; it must paste as an image (PNG copy), not as a file path.
   - Test on each OS available: Windows and Linux use the AWT system clipboard, macOS uses `osascript` because of `-XstartOnFirstThread`.
   - The chat message must say both that the file was saved and that it was copied.
3. **Clipboard edge cases.** With `saveFile=false` and `copyToClipboard=true`, confirm no file is written, the clipboard still receives the image and chat reports the copy. With `copyToClipboard=false`, confirm the clipboard is not changed. If copying fails, check that the saved file remains and the chat/log show the clipboard error.
4. **Countdown.** Set `countdownSeconds` to `3` and press F9 in a world: the action bar must show 3, 2, 1 in real time, then the capture runs. Press F9 again during the countdown: it must cancel with a chat message and clear the action bar. Run `/neoshot capture` during a countdown: it must cancel too. Set `countdownSeconds` to `0`: no countdown.
   - Start a countdown with an invalid size (for example `8192×8193`): the error must appear immediately and no countdown may start.
   - Open the pause menu during the countdown: the countdown continues and captures the menu at zero. Minimize the window during the countdown: the countdown must pause and continue after restoring. With very low FPS (about 2 FPS), the countdown should still take about three real seconds.
   - Toggle F11 during the countdown: the capture at zero must use the new window size.
5. **In-world HUD.** In a world, capture with `hideHud=true`: the HUD must be absent on the image and visible again in game after the capture. Repeat with `hideHud=false`.
6. **Screenshot-key override.** Enable `overrideScreenshotKey`: F2 must create one Neoshot file and no vanilla `yyyy-MM-dd_HH.mm.ss.png`. Check this on NeoForge 1.21.1 and 26.x as well as Forge.
7. **Rapid captures and queue limits.** Press F9 several times quickly with a large capture size (or with `delayFrames` low): each accepted capture must produce its own file, never overwrite an earlier one, and no empty placeholder files may remain. When the queue is full (two captures in flight or 64 megapixels reserved), the next request must show the “previous screenshot is still being saved” message instead of starting another capture. While a capture is actively rendering, `/neoshot capture` must report that a capture is already being taken.
8. **Formats and JPEG quality.** Check JPG, TGA and BMP in addition to PNG. Capture JPG with `jpegQuality` 20 and 95: file sizes must differ noticeably. PNG output must not change with `jpegQuality`.
9. **Filename placeholders and limits.** Set a pattern such as `%width%x%height%_%format%_%world%_%time%`: all placeholders must be replaced, reserved characters sanitised and collisions suffixed `_2`, `_3`. Confirm `%format%` is lowercase (`png`, `jpg`, `tga`, `bmp`). Use a long pattern with emoji or Chinese characters: no crash, no split surrogate, file name fits the filesystem. Use `CON` or `NUL` as the pattern: the file must not be a reserved Windows device name.
10. **Resolution mode and presets.** In Cloth Config click `4K`, `8K` and `Ultrawide`: width and height fields must fill with 3840×2160, 7680×4320 and 3440×1440, the resolution source button must switch to **Custom size**, and saving must write `resolutionMode: "CUSTOM"` with those dimensions. Then click the resolution source button itself to cycle through all five modes and save; each mode must persist. Check direct config values `UHD_4K`, `UHD_8K`, `ULTRAWIDE`: captures must use the fixed sizes regardless of width/height fields. Repeat on each Cloth Config generation: Forge 1.20.1, NeoForge 1.21.1, 26.1.2, 26.3 and 26.4.
11. **Open screenshots folder.** Check the **Open folder** button in the Cloth Config screen, the fallback screen without Cloth Config, and the `/neoshot folder` command on Windows (and Linux/macOS if available). If the `screenshots/` folder is absent, it must be created and opened.
12. **Client commands.** In chat and in multiplayer, check `/neoshot` help, Tab completion for `capture` and `folder`, `/neoshot capture` starting a capture, and `/neoshot capture` canceling a countdown. With `countdownSeconds=0` in the config, `/neoshot capture 3` must show a 3-second countdown without changing `neoshot.json`; with `countdownSeconds=10`, `/neoshot capture 0` must capture immediately. `/neoshot capture 31` and `/neoshot capture -1` must be rejected as invalid arguments. Commands must work without operator permissions and must not send anything to the server. When capture preparation fails (for example the screenshot folder cannot be created), `/neoshot capture` must fail rather than report success.
13. **Cloth, fallback and config migration.** With Cloth Config installed open **Mods → Neoshot → Configure**, change the new settings and save. Take a `0.1.1` or `0.3.0` `neoshot.json` without the new fields: `1.0.2` must keep old values and use defaults `copyToClipboard=true`, `countdownSeconds=0`, `jpegQuality=90`, `showSaveIndicator=true`, `aspectRatio="OFF"`. Remove Cloth Config, restart, open the same button and confirm the fallback screen shows the path to `config/neoshot.json` and the Open folder button.
14. **Unwritable configuration.** Make `config/neoshot.json` read-only (or otherwise prevent writing): starting the game must keep the original file, load its values, and log a warning instead of renaming it to `.broken`.
15. **Shutdown during saving.** Take a large capture (8K or larger) and immediately close Minecraft: allow up to 10 seconds; the file should be complete, not truncated. If a queued capture cannot be saved, it must be removed rather than left as an empty file.
16. **`disableGuiScaling`.** With a fixed GUI scale (for example 2), compare captures with the option off and on on Forge 1.20.1 and on NeoForge 26.3/26.4: off should let the HUD grow with capture resolution, on should keep it at normal pixel size. Also check GUI Scale = Auto on 1.20.1/1.21.1 with the option on.
17. **Fullscreen during delay.** Set `delayFrames` to 120, press F9, then press F11 a few frames later. The capture must be cancelled without a leftover file, the window and GUI must end up correct for the new fullscreen state, and a normal capture afterwards must work.
18. **Limits.** Set `width = 8192`, `height = 8193`: the capture must be refused with the megapixel message and no crash. Also try a side above the GPU limit (for example 20000) and check the existing per-side message.
19. **`saveFile=false` and events.** With a small test listener mod (not shipped), confirm that `ScreenshotCapturedEvent` fires with a valid image and `ScreenshotSavedEvent` does not, and that no file is written. With `saveFile=true` both events fire. Confirm that with `saveFile=false` Neoshot still closes the image after the event and clipboard copy.
20. **Server compatibility.** NeoForge builds do not use `displayTest` (NeoForge 1.21.1 and 26.x have no such metadata key; Neoshot registers no network channels, so it should not be required on a server). Confirm: start a dedicated server, join it with Neoshot installed on the client, and join a server without Neoshot. Forge 1.20.1 already declares `displayTest = "IGNORE_ALL_VERSION"`; check that a client with Neoshot can join a server without it.
21. **Vulkan.** On a machine with a Vulkan 1.2-capable GPU, run NeoForge 26.3, 26.4 and 26.4.1 without forcing OpenGL (the dev laptop only has OpenGL fallback). Repeat basic capture, clipboard, countdown and in-world HUD checks. Until this is done, treat the Vulkan path of the 26.3/26.4 builds as unverified.
22. **Live preview.** Open the settings screen on every Cloth Config generation. Confirm the preview shows the resolved capture size and megapixels, RGBA buffer size in MiB and the resulting file name (default 3840×2160: `8.3` MP and `31.6` MiB). Change width, height, filename pattern, format, window scale and presets, and confirm all three preview lines update. Enter a size over 64 megapixels (for example `8192×8193`) and one over the GPU per-side limit: the preview must show the matching red error and no normal preview lines. Long error and file-name lines must wrap inside the preview row without crossing its right border or overlapping neighbouring rows.
23. **Aspect-ratio lock.** Cycle the aspect-ratio row through all nine values (`Free`, `Match window`, `16:9`, `16:10`, `4:3`, `21:9`, `32:9`, `1:1`, `9:16`). With `4:3`, set width `3840` and confirm height becomes `2880`; set height `2160` and confirm width becomes `2880`; confirm the preview also updates. Switch to other ratios and confirm both directions recalculate and clamp to the GPU limit. Save and reopen: `aspectRatio`, `width` and `height` must persist in `neoshot.json`. Capture in `4:3` and confirm the file has the saved dimensions (for example 3840×2880). Click `4K`, `8K` and `Ultrawide` while a ratio is active: the preset dimensions must stay exact and `aspectRatio` must reset to `OFF`. With `OFF`, confirm width and height can be edited independently.
24. **New filename placeholders.** Use a pattern such as `%date%_%dimension%_%biome%_%player%_%counter%_%width%x%height%`. In a world, confirm `%date%` is `yyyy-MM-dd`, `%dimension%` and `%biome%` are registry paths (for example `overworld`, `the_nether`, `the_end` and biome paths such as `plains`), `%player%` is the player name, and `%counter%` starts at `00001` and increments once per capture in the session (`00002`, …), including captures where `saveFile=false`. Outside a world confirm `no_world` for world/dimension/biome and `no_player` for player. Confirm the settings preview shows the next counter and filename changes live, and that invalid characters in world/biome/player names are sanitized. Hover the filename-pattern field: the tooltip must show the placeholders with single percent signs, including `%date%`, `%dimension%` and `%format%` (not `%sate%`/`%simension%`/`%sormat%` or other replacements).
25. **Save indicator.** With `showSaveIndicator=true`, capture with `saveFile=true`: the action bar must show “Saving screenshot…” while the image is saved and clear when the chat result appears. With `saveFile=false` and `copyToClipboard=true`, it must show “Copying screenshot…” while the PNG is copied. Set `showSaveIndicator=false` in `neoshot.json` and in the Cloth screen: no saving/copying action-bar message must appear, while the file and clipboard result still work.
26. **Tooltip wrapping.** In Russian and other long locales, hover the resolution-source row and the aspect-ratio row: their tooltips must wrap to the screen width and stay fully visible inside the window instead of being clipped at the right edge. Check this on every Cloth Config generation.

### Notes for the person running the checks

- Record the exact loader versions and graphics backend from `latest.log`.
- Save any failing `latest.log`, screenshot or crash report and open an issue before changing public availability.
- `26.1.2` uses `pack_format: 64` in `pack.mcmeta`; that is intentional because 26.1.2 predates the `min_format`/`max_format` metadata fields used by 26.3/26.4.
- `26.2` is intentionally not a target.
- The `+26.4-neoforge` jar is compiled against 26.4 and declares `[26.4, 26.5)`; verify the same file on 26.4 and 26.4.1.
- The Cloth Config preview, aspect-ratio, preset and resolution-mode rows use custom Cloth entries; verify them on every Cloth generation listed in item 10 before release.
- Forge and NeoForge rewrite `%d`/`%f` in loaded language files to `%s`; Neoshot restores `%date%`, `%dimension%` and `%format%` for the filename tooltip after that rewrite.

## Earlier automated checks (1.0.1, 1.0.0, 0.3.0, 0.2.4, 0.2.3, 0.2.2, 0.2.1, 0.2.0 and 0.1.1)

- `1.0.1`: 48 common tests passed; all five builds and jar metadata checks passed.
- `1.0.0`: 47 common tests passed; all five builds and jar metadata checks passed.
- `0.3.0`: 39 common tests passed; all five builds and jar metadata checks passed.
- `0.2.4`: 39 common tests passed; all five builds and jar metadata checks passed.
- `0.2.3`: 39 common tests passed; all five builds and jar metadata checks passed.
- `0.2.2`: 39 common tests passed; all five builds and jar metadata checks passed.
- `0.2.1`: 39 common tests passed; all five builds and jar metadata checks passed.
- `0.2.0`: 25 common tests passed; all five builds and jar metadata checks passed. Release `v0.2.0` was later marked as a superseded prerelease.
- `0.1.1`: 24 common tests passed; all five builds and jar metadata checks passed.

## Earlier development-client checks (0.1.0 cycle, historical)

These checks were made in Gradle development clients on 0.1.0 and are the basis for the capture, format and screen code. They do not replace the production checks above.

| Target | Dev-client result |
| --- | --- |
| Forge 1.20.1 | 3840×2160 PNG; 1708×960 JPG with 2× window scale; F2 override; HUD hidden via F3 overlay; Cloth screen opened and saved |
| NeoForge 1.21.1 | 3840×2160 PNG; 1280×720 BMP; Cloth screen opened |
| NeoForge 26.1.2 | 3840×2160 PNG; 1920×1080 TGA; oversized custom size rejected with a chat message |
| NeoForge 26.3 | 3840×2160 PNG (OpenGL fallback on the dev laptop; Vulkan not tested) |
| NeoForge 26.4 | 3840×2160 PNG (OpenGL fallback) |
| NeoForge 26.4.1 | Same 26.4 jar loaded as a regular mod; 3840×2160 PNG (OpenGL fallback) |
