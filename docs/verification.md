# Verification

This file records what was checked for the `0.1.0` builds. CI builds and unit-tests every jar, but the GPU checks are done locally in development clients because GitHub runners do not have a GPU suitable for Minecraft.

Local environment: Windows 10, Intel Core i5-4200M, 6 GB RAM, Intel HD Graphics 4600 (OpenGL 4.3, no Vulkan 1.2). On 26.3, 26.4 and 26.4.1 the game therefore falls back to its OpenGL backend; the Vulkan probe errors in those logs come from the GPU and are not related to Neoshot.

## Automated checks

| Check | Result |
| --- | --- |
| `:common:test` — config round-trip, broken-file backup, clamping, name sanitising and collision suffixes, resolution presets and GPU limit | PASS |
| `forge-1.20.1:build` + `distJar` | PASS |
| `neoforge-1.21.1:build` + `distJar` | PASS |
| `26.1.2:neoforge:build` + `distJar` | PASS |
| `26.3:neoforge:build` + `distJar` | PASS |
| `26.4:neoforge:build` + `distJar` | PASS |
| Jar contents: loader metadata and version ranges, mixin config, Forge refmap, icon, 19 language files, licence; no Cloth Config classes bundled | PASS |

`dist/` after the final build contains:

- `neoshot-0.1.0+1.20.1-forge.jar` (79 KB)
- `neoshot-0.1.0+1.21.1-neoforge.jar` (78 KB)
- `neoshot-0.1.0+26.1.2-neoforge.jar` (76 KB)
- `neoshot-0.1.0+26.3-neoforge.jar` (77 KB)
- `neoshot-0.1.0+26.4-neoforge.jar` (77 KB)

## Development client checks

Every capture below was triggered with a real key press in a development client. The resulting file was opened with GDI+ (PNG/JPG/BMP) or its TGA header was parsed, its size was compared with the configured size, and the image was inspected as a downscaled preview for orientation and colour.

| Target | Client starts | Capture from main menu | Size and pixels | Alternate formats | UI / options | Log |
| --- | --- | --- | --- | --- | --- | --- |
| Forge 1.20.1 | PASS | PASS — F9, 3840×2160 PNG, 3.6 MB | PASS | JPG 1708×960 PASS | Window scale 2x, `%world%` → `no_world`, F2 override (no vanilla file), F3 debug overlay hidden by `hideHud`, Cloth screen opened, hideHud toggled to No and saved through **Save & Quit** | No Neoshot errors; the only mixin line is the usual dev-only "refmap could not be read" warning |
| NeoForge 1.21.1 | PASS | PASS — F9, 3840×2160 PNG, 3.1 MB | PASS | BMP 1280×720 PASS | Cloth Config 15.0.140 loaded; **Mods → Neoshot → Configure** opened and rendered the settings screen | No errors |
| NeoForge 26.1.2 | PASS | PASS — F9, 3840×2160 PNG, 5.3 MB | PASS | TGA 1920×1080 PASS (32-bit RLE, correct header) | Cloth Config 26.1.170 loaded; invalid size 70000 was clamped to 65535 in the config, then rejected at capture with chat message `Cannot take a 65535x1080 screenshot: the limit on this GPU is 8192 pixels per side.` and no crash | No errors; `pack.mcmeta` warning from the first build was fixed before the final jar |
| NeoForge 26.3 | PASS (OpenGL fallback) | PASS — F9, 3840×2160 PNG, 3.9 MB | PASS | — | Cloth Config 26.3.172 loaded by the client | No Neoshot errors; OSHI/SystemReport warnings are startup noise |
| NeoForge 26.4 | PASS (OpenGL fallback) | PASS — F9, 3840×2160 PNG, 2.5 MB | PASS | — | Cloth Config 26.4.162 loaded by the client | No Neoshot errors; Vulkan probe fails on this GPU and the game continues with OpenGL |
| NeoForge 26.4.1 | PASS (OpenGL fallback) | PASS — the **same** 26.4 jar in `mods/`, 3840×2160 PNG, 4.1 MB | PASS | — | Loaded as a regular mod jar in a NeoForge 26.4.1.8-beta client; main menu reports "NeoForge 26.4.1.8-beta (3 mods)" | No Neoshot errors |

### Notes

- Captures came from the main menu (title/onboarding panorama), not from a loaded world. This exercises the full resize, render, grab, restore, filename, chat-message and encoder paths, and the HUD flag was checked with the F3 debug overlay. An in-world HUD screenshot was not part of this run.
- All four encoders were exercised at least once: PNG and JPG on Forge 1.20.1, BMP on NeoForge 1.21.1, TGA on NeoForge 26.1.2. The encoder code is the same in every module apart from how the image pointer is obtained.
- The Cloth Config screen was opened and interacted with on Forge 1.20.1 and NeoForge 1.21.1 (the two Cloth API generations used by the legacy modules). On 26.x Cloth Config was loaded by the client but the screen was not clicked through; its builders compile against the exact Cloth version of each target. The no-Cloth fallback screen compiles on every target but was not opened separately in this run.
- `saveFile=false` / event listeners, fullscreen toggling during the delay, and repeated F9 presses in the same session were not separately exercised; the single-capture guard and event call sites are in the shared capture paths covered above.
- The 26.4.1 check used the final `dist/neoshot-0.1.0+26.4-neoforge.jar` built against Minecraft 26.4 / NeoForge 26.4.0.34-beta and loaded it unchanged into a NeoForge 26.4.1.8-beta client.

## Manual checklist for later releases

1. Start the client with `./gradlew :neoshot-module:runClient` and a clean `run/` directory.
2. Confirm the main menu appears and `config/neoshot.json` was created with defaults.
3. Press **F9** once. Wait for the chat message with a clickable file name.
4. Open the new file in `screenshots/` and confirm it matches the requested size, is correctly oriented, and is not black.
5. Press F9 twice quickly; only one capture should run.
6. Set `resolutionMode` to `WINDOW_SCALE` and `windowScale` to 2, restart, capture again and compare with twice the framebuffer size.
7. Test `format` PNG, JPG, TGA and BMP.
8. In a world, capture with `hideHud` true and confirm the HUD is absent in the image and visible again in game. Capture with a menu open.
9. Enable `overrideScreenshotKey`: vanilla F2 produces one Neoshot file and no vanilla `yyyy-MM-dd_HH.mm.ss.png`.
10. With Cloth Config installed, open **Mods → Neoshot → Configure**, change a value, save, reopen and check `config/neoshot.json`. Remove Cloth Config, start again and confirm the fallback screen shows the config path.
11. Set an impossible size (above the GPU limit) in `neoshot.json`, capture, and confirm a readable chat error instead of a crash.
12. Check `run/logs/latest.log` for `ERROR`, `Exception`, mixin failures and OpenGL errors involving Neoshot.
