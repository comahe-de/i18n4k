# doc-dev — developer & agent documentation

This directory contains the **internal** documentation for developing, testing and releasing
i18n4k. User-facing documentation (formatters, message syntax, …) lives in [`../doc`](../doc)
and [`../readme.md`](../readme.md).

The build was migrated from Gradle to the **Kotlin Toolchain** (formerly Amper), currently
0.15.0.
`examples-gradle/*` and the `i18n4k-gradle-plugin` intentionally remain Gradle builds.

## Start here

| If you want to… | Read |
|---|---|
| Build, test, or understand the repository layout | [`build-system.md`](build-system.md) |
| Release to Maven Central / the Gradle Plugin Portal | [`deployment.md`](deployment.md) |
| Understand what changed during the Gradle → Toolchain migration | [`migration-from-gradle.md`](migration-from-gradle.md) |
| Work as / with an AI agent | [`../agent.md`](../agent.md) and [`agent-skills.md`](agent-skills.md) |
| Refresh the vendored Kotlin agent skills | [`agent-skills.md`](agent-skills.md); monthly via [`../.github/workflows/update_agent_skills.yml`](../.github/workflows/update_agent_skills.yml) or `./update-skills.sh` / `./update-skills.ps1` |

## Quick commands

```sh
./kotlin build                    # build the library modules (host-supported platforms)
./kotlin test                     # run the tests
./kotlin publish mavenLocal       # install the libraries to ~/.m2 (needed by the Gradle builds)
./kotlin show modules             # inspect the Toolchain project model

# Gradle plugin (nested Gradle build)
cd i18n4k-gradle-plugin
./gradlew build                   # validate + test the plugin
```

On Windows use `./kotlin.bat` and `.\gradlew.bat`.

## Regenerating CLDR number formatting data

`i18n4k-core/src/de/comahe/i18n4k/strings/NumberFormattingInfoData.kt` is generated from
[`cldr-json`](https://github.com/unicode-org/cldr-json) by the Kotlin script
[`generate-number-formatting-info.main.kts`](generate-number-formatting-info.main.kts).

The Kotlin Toolchain wrapper (`./kotlin`) cannot run standalone `.main.kts` scripts. Use the
`kotlinc` from a [standalone Kotlin compiler distribution](https://github.com/JetBrains/kotlin/releases)
instead (the script declares its only dependency, Gson, via `@file:DependsOn`):

```sh
kotlinc -script doc-dev/generate-number-formatting-info.main.kts
kotlinc -script doc-dev/generate-number-formatting-info.main.kts -- --check
```

With the classic Kotlin runner (also part of the compiler distribution):

```sh
kotlin doc-dev/generate-number-formatting-info.main.kts -- --check
```

Useful options:

- `--cldr-version 49.0.0` — CLDR release to read
- `--cldr-dir PATH` — read from a local `cldr-json` checkout instead of GitHub
  (the repository root or its nested `cldr-json` directory)
- `--out PATH` — output file
- `--check` — verify that the committed file is up to date
- `--help` — show the usage text

## Rules of thumb

- **Never** add Gradle build files to `i18n4k-core`, `i18n4k-cldr-plural-rules` or
  `i18n4k-generator`; they are Kotlin Toolchain modules.
- **Never** change `examples-gradle/*`; they are consumer samples for the Gradle plugin.
- Keep `i18n4k-gradle-plugin` on Gradle; the Toolchain has no Gradle-plugin product type.
- The Kotlin Toolchain publishes **all** platforms from **one** host. Do not publish from
  several CI hosts (Maven Central rejects duplicates).
