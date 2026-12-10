# BetterTell: notes for working on this repo

## Standing rule: every change goes to every version

The owner asked that **every update be applied to all versions in the repo**. A change is not done until it is in:

- every Fabric version under `fabric/versions/*` (1.21.1, 1.21.11, 26.3, 26.4), and
- every Paper version under `paper/versions/*` (same list).

If a new version folder is added, it joins the list.

Put logic in the shared code whenever you can, so one edit covers every version:

- `fabric/common/`: detection, conversations, config, languages, and the whole window (`gui/WhisperView`, drawn through `Canvas`/`WidgetHost`).
- `fabric/versions/<mc>/`: only what the Minecraft API forces to differ (`BetterTellClient`, `PlatformImpl`, `gui/WhisperScreen`, `gui/CanvasImpl`, `gui/WhisperToast`, `gui/Skins`).
- `paper/common/`: the plugin logic, commands, messages and `lang/*.json`.
- `paper/ui/dialog/` (1.21.11+) and `paper/ui/book/` (1.21.1): the two window styles. Each version picks one with `paper_ui` in its `gradle.properties`.

When a change touches per-version files, edit every copy, then build all of them.

## Building

```bash
./gradlew buildAll
```

This builds and tests every version and refreshes `releases/fabric` and `releases/paper`. Commit the updated jars along with the code. It needs JDK 25.

## Version notes

- 26.x uses Loom without remapping and Java 25. 1.21.x uses `fabric-loom-remap` with Mojang mappings and Java 21.
- Language files must stay in sync:
  - Fabric: `fabric/common/src/main/resources/assets/bettertell/lang/*.json`
  - Paper: `paper/common/src/main/resources/lang/{en,pt,es}.json`

  A new key goes into every file.
- User-facing text is Portuguese first, plus English and Spanish.
