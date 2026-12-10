# BetterTell: notes for working on this repo

## Standing rule: every change goes to every version

The owner asked that **every update be applied to all versions in the repo**. A change is not done until it is in:

- every Fabric version under `fabric/versions/*` (1.21, 1.21.1 to 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4), and
- every Paper version under `paper/versions/*` (the same list without 1.21.2 and 26.1, which Paper never released).

If a new version folder is added, it joins the list.

Put logic in the shared code whenever you can, so one edit covers every version:

- `fabric/common/`: detection, conversations, config, languages, and the whole window (`gui/WhisperView`, drawn through `Canvas`/`WidgetHost`).
- `fabric/versions/<mc>/`: only what the Minecraft API forces to differ (`BetterTellClient`, `PlatformImpl`, `gui/WhisperScreen`, `gui/CanvasImpl`, `gui/WhisperToast`, `gui/Skins`).
- `paper/common/`: the plugin logic, commands, messages and `lang/*.json`.
- `paper/ui/dialog/` (1.21.7+, Paper's dialog API) and `paper/ui/book/` (1.21 to 1.21.6): the two window styles. Each version picks one with `paper_ui` in its `gradle.properties`.

When a change touches per-version files, edit every copy, then build all of them.

## Building

```bash
./gradlew buildAll
```

This builds and tests every version and refreshes `releases/fabric` and `releases/paper`. Commit the updated jars along with the code. It needs JDK 25.

When `mod_version` changes, `buildAll` moves the previous jars to `releases/old/<version>/` instead of deleting them, so every released version stays in the repo. Add a line for the new version to `releases/old/README.md`.

## Version notes

- 26.x uses Loom without remapping and Java 25. 1.21.x uses `fabric-loom-remap` with Mojang mappings and Java 21.
- Per-version code comes in groups that share the same API:
  - 1.21 and 1.21.1: old toasts. `Screen.render` draws the background itself, so `WhisperScreen` draws it first and skips it in `super.render`.
  - 1.21.2 to 1.21.5: new toasts (`ToastManager`), `blitSprite(RenderType::guiTextured, ...)`, plus the same background fix.
  - 1.21.6 to 1.21.8: `RenderPipelines`, `HudElementRegistry`, still the old `mouseClicked(double, double, int)`.
  - 1.21.9 and 1.21.10: input events (`MouseButtonEvent`, `KeyEvent`), no `renderOutline`, `ResourceLocation`.
  - 1.21.11: `Identifier`.
  - 26.1 to 26.1.2: unobfuscated, `GuiGraphicsExtractor`, screen still on `Minecraft` (`mc.screen`).
  - 26.2 and later: screen on `mc.gui`.
- Mouse buttons are numbered differently (26.x: left 1, right 3), so screens pass `InputConstants.MOUSE_BUTTON_RIGHT` checks to the shared view, never raw numbers.
- Language files must stay in sync:
  - Fabric: `fabric/common/src/main/resources/assets/bettertell/lang/*.json`
  - Paper: `paper/common/src/main/resources/lang/{en,pt,es}.json`

  A new key goes into every file.
- User-facing text is Portuguese first, plus English and Spanish.
