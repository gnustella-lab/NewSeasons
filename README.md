# NewSeasons

A realistic seasons plugin for Minecraft with temperature, a calendar, crop growth,
seasonal mobs and visual effects.

This repository contains the decompiled source of NewSeasons 2.1.1, cleaned up and
released as **version 2.1.2**. Behaviour is unchanged; only decompilation artifacts
were corrected so the project builds from source.

## Requirements

- JDK 21 or newer to build (the plugin targets Java 17 bytecode)
- Paper 1.21.1 (or compatible) server at runtime
- Maven 3.9+ for the standard build

## Building

```bash
mvn clean package
```

The plugin jar is written to `target/newseasons-2.1.2.jar`.

The build needs the Paper API, which is resolved from the PaperMC Maven repository
configured in `pom.xml`.

## Project layout

```
pom.xml                     Maven project (version 2.1.2)
src/main/java/              Plugin source code
src/main/resources/         plugin.yml and bundled configuration files
```

## Source notes

- Local variable names follow the conventions used by the CFR decompiler
  (`n`, `l`, `string2`, `map2`, ...); the original names are not present in bytecode.
- Minecraft section signs are written as Unicode escapes (`\u00a7`), which is the
  same content in a different encoding.
- Five decompilation artifacts were fixed in `NewSeasonsPlugin.java`,
  `SeasonManager.java`, `TemperatureManager.java` and `StatsCommand.java`
  (generic types and assignments that the decompiler placed in an invalid order).
- The source was verified by recompiling it with `javac --release 17`: 0 errors,
  38 class files, matching the original plugin.
