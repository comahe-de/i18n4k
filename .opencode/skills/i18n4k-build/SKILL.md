---
name: i18n4k build
description: Load when building, testing, changing the build configuration, or troubleshooting i18n4k. Covers the Kotlin Toolchain layout, the nested Gradle plugin build, examples, Windows specifics and known pitfalls.
---

# i18n4k build

Repository-specific build knowledge. Full details: [`doc-dev/build-system.md`](../../../doc-dev/build-system.md).

## Non-negotiable rules

- `i18n4k-core`, `i18n4k-cldr-plural-rules`, `i18n4k-generator` are **Kotlin Toolchain**
  modules. Never add `build.gradle.kts`/`settings.gradle.kts` there; never run Gradle for them.
- Use `./kotlin` on Linux/macOS and `./kotlin.bat` on Windows (the shell wrapper cannot run
  under PowerShell). Same for `./gradlew` vs `.\gradlew.bat`.
- **Never modify `examples-gradle/*`** — they are consumer samples for the Gradle plugin.
- `i18n4k-gradle-plugin` stays a **nested Gradle build**; it needs the libraries in
  `~/.m2` first (`./kotlin publish mavenLocal`).
- Do not publish from several CI hosts. The Toolchain publishes all platforms from one host;
  Maven Central rejects duplicates.

## Common tasks

```sh
./kotlin show modules
./kotlin build                          # host-supported platforms
./kotlin test
./kotlin test -p jvm                    # fast feedback
./kotlin publish mavenLocal
./kotlin build -m i18n4k-core -p js -p wasmJs -p wasmWasi

cd i18n4k-gradle-plugin
./gradlew build                         # compile + validatePlugins
./gradlew publishToMavenLocal
```

On Windows replace `./kotlin` with `./kotlin.bat` and `./gradlew` with `.\gradlew.bat`.

## Layout facts

- Sources: `src` (common), `test`, `src@jvm`, `src@android`, `src@js`, `src@wasmJs`,
  `src@androidNative`, `cinterop@androidNative`, … (no `src/commonMain/kotlin`).
- `i18n4k-generator` uses `layout: maven-like`: `src/main/kotlin`, `src/test/kotlin`.
- Dependencies: `$libs.<key>` from `libs.versions.toml`; local modules as `//i18n4k-core`.
- Templates must not contain `product:`, `apply:`, `aliases:` or `description:`.

## Known pitfalls

| Symptom | Cause / fix |
|---|---|
| `InvalidPathException: Illegal char <:>` on JS/Wasm (Windows) | Missing `-Xir-module-name` workaround in the KMP `module.yaml`; see `doc-dev/build-system.md` |
| `argument -Xir-module-name is passed multiple times` | Expected on test compilations; harmless |
| `Selected modules have dependencies on … local modules` | Add `--transitive` or `--non-transitive` |
| `Could not find de.comahe.i18n4k:i18n4k-core-jvm` in the plugin build | Run `./kotlin publish mavenLocal` |
| `validatePlugins` fails | Task input/output annotations need fixing in `i18n4k-gradle-plugin/src` |
| `./kotlin` does nothing on Windows | Use `./kotlin.bat` |
| `Failed to install Playwright for module …` (Wasm tests) | After a Toolchain upgrade the pnpm major version changes: `build/tasks/_<module>_testWasmJsDebug/playwright-project` still links the old store (`ERR_PNPM_UNEXPECTED_STORE`). Delete that directory and rerun |
| `Couldn't find a valid JDK home in …extract.cache` or `NoSuchFileException` on a klib in `…/.m2.cache` | Toolchain cache entry corrupted by an interrupted/killed run (Toolchain ≥ 0.15 uses `download.cache`/`extract.cache`). Delete the broken entry or run `./kotlin clean`, then rerun |
| `kotlin test`/`build` exits 1 under PowerShell although all tests pass | PowerShell turns Node/pnpm warnings on stderr into `NativeCommandError`. Capture the real exit code, e.g. `cmd /v:on /c ".\kotlin.bat test > out.log 2>&1 & echo EXITCODE=!ERRORLEVEL!"` |
| Kotlin/JS or Wasm build crashes in the backend (`RETURNABLE_BLOCK ... is missing in the map`, `CompilationException` in Compose's `ui-text`) | Stale KMP root artifacts in `~/.m2/repository/org/jetbrains/kotlinx/…` (e.g. `atomicfu`, `kotlinx-coroutines-core`) without Gradle `.module` metadata; `mavenLocal()` shadows the real variants. Delete those directories (or the stale artifacts) and rerun |
| `kotlinStoreYarnLock` fails with "Lock file was changed" | Stale git-ignored `kotlin-js-store/` (old pnpm/yarn state). Delete it and rerun; CI starts without it |
| `wasmJsBrowserTest` fails with `Cannot find node module "kotlin-web-helpers/..."` (Windows) | Known Kotlin issue KT-81818 (Karma cannot resolve the test helper). The Windows CI job skips the task with `-x :composeApp:wasmJsBrowserTest` |

## Before claiming success

Run `./kotlin test` (or at least `-p jvm`) and `cd i18n4k-gradle-plugin && ./gradlew build`.
Report which OS/targets were actually exercised; Apple binaries/tests require macOS.
