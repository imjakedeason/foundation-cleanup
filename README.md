# Foundation: Cleanup

Removes lag sources from Minecraft worlds: scheduled cleanup of dropped items, XP and selected mobs, plus performance monitoring and diagnostics.

Status: **phase 1 (setup)**. Nothing is released yet.

## Layout

| Module | Purpose | State |
|---|---|---|
| `core` | Platform-independent rules and ports. Must not import Bukkit, Paper or Minecraft classes (enforced by `NoPlatformImportsTest`). | in progress |
| `paper` | Paper plugin | phase 3 |
| `fabric` | Fabric mod, works in singleplayer | phase 4 |

The full plan is in the project spec.

## Build

Requires JDK 25. The Gradle wrapper downloads the right Gradle version itself:

```bash
./gradlew build        # Linux and macOS
gradlew.bat build      # Windows
```

## Licence

[MIT](LICENSE)

## Clean-room note

This project is a new codebase. It contains no code, class layout, configuration keys or message text from ClearLag.
