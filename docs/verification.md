# Verification

This file records what was checked for the `0.1.1` builds and what must still be checked on a real launcher before the store pages are opened.

## Automated checks (0.1.1)

| Check | Result |
| --- | --- |
| `:common:test` — config round-trip, broken-file backup, clamping, name sanitising and collision suffixes, resolution presets, per-side GPU limit and the 64-megapixel total limit | PASS |
| `forge-1.20.1:build` + `distJar` | PASS |
| `neoforge-1.21.1:build` + `distJar` | PASS |
| `26.1.2:neoforge:build` + `distJar` | PASS |
| `26.3:neoforge:build` + `distJar` | PASS |
| `26.4:neoforge:build` + `distJar` | PASS |
| Jar contents: loader metadata and version ranges, mixin configs, Forge refmap, icon, 19 language files, licence; no Cloth Config classes bundled | PASS |

Version ranges inside the built jars:

| Jar | Minecraft | Loader dependency |
| --- | --- | --- |
| `+1.20.1-forge` | `[1.20.1,1.20.2)` | Forge `[47,48)` |
| `+1.21.1-neoforge` | `[1.21.1,1.21.2)` | NeoForge `[21.1,21.2)` |
| `+26.1.2-neoforge` | `[26.1.2,26.2)` | NeoForge `[26.1.2,26.2)` |
| `+26.3-neoforge` | `[26.3,26.4)` | NeoForge `[26.3,26.4)` |
| `+26.4-neoforge` | `[26.4,26.5)` | NeoForge `[26.4,26.5)` |

NeoForge builds keep `loaderVersion = "[4,)"`, which is the FML loader version, not the NeoForge version. The NeoForge version range is in the `neoforge` dependency entry.

## Production verification — pending

The `0.1.1` jars have **not** been run in a real launcher or production client yet. Only unit tests and compilation were run for this version. The checks below must be completed on real clients before publishing to Modrinth/CurseForge and recorded here.

`docs/verification.md` from the `0.1.0` cycle only covers development clients; those runs are historical and do not replace the production checks, especially for Forge 1.20.1 (SRG names, reobfuscation and mixin refmap) and for 26.3/26.4 (Vulkan backend).

### Manual checklist per target

Targets: Forge 1.20.1, NeoForge 1.21.1, NeoForge 26.1.2, NeoForge 26.3, NeoForge 26.4 and NeoForge 26.4.1 (using the `+26.4-neoforge` jar).

Use the jars from `dist/` or the GitHub Release `v0.1.1`, not the Gradle `runClient` dev launch, except where a check explicitly needs a test harness.

1. **Launch and load.** Put the jar in a real instance's `mods/` folder (no dev classpath), start the client, confirm the mod is listed with version `0.1.1`, and check `logs/latest.log` for mixin, refmap, missing-dependency and loader errors.
   - Forge 1.20.1 is the priority: confirm there are no `Mixin` / refmap failures in the production SRG environment.
2. **Basic capture.** Press F9, wait for the chat message, open the file in `screenshots/`, confirm 3840×2160, correct orientation and colours, and no black frame.
3. **In-world HUD.** In a world, capture with `hideHud=true`: the HUD must be absent on the image and visible again in game after the capture. Repeat with `hideHud=false`.
4. **Screenshot-key override.** Enable `overrideScreenshotKey`: F2 must create one Neoshot file and no vanilla `yyyy-MM-dd_HH.mm.ss.png`. Check this on NeoForge 1.21.1 and 26.x as well as Forge.
5. **Repeated key.** Press F9 several times quickly: exactly one file and one capture event, no exception.
6. **Cloth and fallback.** With Cloth Config installed open **Mods → Neoshot → Configure**, change a value and save. Remove Cloth Config, restart, open the same button and confirm the fallback screen shows the path to `config/neoshot.json`.
7. **Formats.** Check JPG, TGA and BMP in addition to PNG (at least one real client per format is enough; all four were exercised in dev clients during the 0.1.0 cycle).
8. **`disableGuiScaling`.** With a fixed GUI scale (for example 2), compare captures with the option off and on on Forge 1.20.1 and on NeoForge 26.3/26.4: off should let the HUD grow with capture resolution, on should keep it at normal pixel size.
9. **Fullscreen during delay.** Set `delayFrames` to 120, press F9, then press F11 a few frames later. The capture must be cancelled without a file, the window and GUI must end up correct for the new fullscreen state, and a normal capture afterwards must work.
10. **Limits.** Set `width = 8192`, `height = 8193`: the capture must be refused with the megapixel message and no crash. Also try a side above the GPU limit (for example 20000) and check the existing per-side message.
11. **`saveFile=false` and events.** With a small test listener mod (not shipped), confirm that `ScreenshotCapturedEvent` fires with a valid image and `ScreenshotSavedEvent` does not, and that no file is written. With `saveFile=true` both events fire. Confirm that with `saveFile=false` Neoshot still closes the image after the event.
12. **Server compatibility.** NeoForge builds do not use `displayTest` (NeoForge 1.21.1 and 26.x have no such metadata key; Neoshot registers no network channels, so it should not be required on a server). Confirm: start a dedicated server, join it with Neoshot installed on the client, and join a server without Neoshot. Forge 1.20.1 already declares `displayTest = "IGNORE_ALL_VERSION"`; check that a client with Neoshot can join a server without it.
13. **Vulkan.** On a machine with a Vulkan 1.2-capable GPU, run NeoForge 26.3, 26.4 and 26.4.1 without forcing OpenGL (the dev laptop only has OpenGL fallback). Repeat basic capture and in-world HUD checks. Until this is done, treat the Vulkan path of the 26.3/26.4 builds as unverified.

### Notes for the person running the checks

- Record the exact loader versions and graphics backend from `latest.log`.
- Save any failing `latest.log`, screenshot or crash report and open an issue before changing store visibility.
- `26.1.2` uses `pack_format: 64` in `pack.mcmeta`; that is intentional because 26.1.2 predates the `min_format`/`max_format` metadata fields used by 26.3/26.4.
- `26.2` is intentionally not a target.
- The `+26.4-neoforge` jar is compiled against 26.4 and declares `[26.4, 26.5)`; verify the same file on 26.4 and 26.4.1.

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
