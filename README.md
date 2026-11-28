# NewSeasons

A realistic seasons plugin for Minecraft with temperature, a calendar, crop growth,
seasonal mobs and visual effects.

**Version 3.0.0** targets **Paper 26.3** and **Java 25**. It is built from the cleaned-up
decompiled source of NewSeasons 2.1.1.

## Requirements

- Paper 26.3 (or a compatible 26.3 build) at runtime
- Java 25 or newer on the server
- JDK 25 and Maven 3.9+ to build locally

## Building

```bash
mvn clean package
```

The plugin jar is written to `target/newseasons-3.0.0.jar`. The Paper API is resolved
from the PaperMC Maven repository configured in `pom.xml`.

## Continuous integration

`.github/workflows/build.yml` builds the plugin with JDK 25 on every push and pull
request. Builds triggered by a `v*` tag also attach the jar to that GitHub release.

## Changes in 3.0.0

- Upgraded the target platform from Paper 1.21.1 / Java 17 to Paper 26.3 / Java 25.
- Set `api-version` to `26.3` in `plugin.yml`.
- Replaced the deprecated Bungee Chat action bar with Paper's native Adventure
  `Player#sendActionBar`, preserving legacy color codes through
  `LegacyComponentSerializer`.
- Added a GitHub Actions build and release workflow.

## Project layout

```
pom.xml                     Maven project (version 3.0.0)
.github/workflows/          GitHub Actions build workflow
src/main/java/              Plugin source code
src/main/resources/         plugin.yml and bundled configuration files
```

## Source notes

- Local variable names follow the conventions used by the CFR decompiler
  (`n`, `l`, `string2`, `map2`, ...); the original names are not present in bytecode.
- Minecraft section signs are written as Unicode escapes (`\u00a7`), which is the
  same content in a different encoding.
- Five decompilation artifacts were fixed in `NewSeasonsPlugin.java`,
  `SeasonManager.java`, `TemperatureManager.java` and `StatsCommand.java`.
