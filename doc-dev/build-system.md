# Build system

## Overview

| Part | Build system | Why |
|---|---|---|
| `i18n4k-core` | Kotlin Toolchain 0.15.0 (`kmp/lib`) | Multiplatform library |
| `i18n4k-cldr-plural-rules` | Kotlin Toolchain 0.15.0 (`kmp/lib`) | Multiplatform library |
| `i18n4k-generator` | Kotlin Toolchain 0.15.0 (`jvm/lib`, `layout: maven-like`) | JVM library |
| `i18n4k-gradle-plugin` | **Gradle** (nested build) | The Toolchain has no product type for Gradle plugins |
| `examples-gradle/*` | **Gradle** | Consumer samples for the Gradle plugin — do not modify |
| `examples-kotlin-toolchain/*` | Kotlin Toolchain, one standalone project each | Consumer samples for the Kotlin Toolchain plugin |

The Kotlin Toolchain is JetBrains' declarative `kotlin` CLI (formerly Amper). Configuration is
YAML, not Gradle Kotlin DSL.

```
project.yaml                     # Toolchain module list
libs.versions.toml               # dependency catalog (read by the Toolchain and by Gradle)
kotlin / kotlin.bat              # Toolchain wrapper (pins the Toolchain version)
templates/
  kmp-build.module-template.yaml # shared KMP settings (JDK 17, JVM release 8, Android, JUnit 4)
  publish.module-template.yaml   # shared Maven Central publishing settings
i18n4k-core/module.yaml
i18n4k-cldr-plural-rules/module.yaml
i18n4k-generator/module.yaml
examples-kotlin-toolchain/         # standalone projects (own project.yaml/wrapper)
  example-mpp/                     # full multiplatform app; consumes published artifacts
    project.yaml                   # NOT part of the root project
    kotlin, kotlin.bat             # own wrapper
    plugins/i18n4k/                # Kotlin Toolchain plugin (jvm/amper-plugin)
      module.yaml
      plugin.yaml                  # tasks, generated.sources/resources, commands
      src/                         # settings schema and @TaskAction functions
    shared/                        # kmp/lib with the i18n4k plugin enabled
    jvm-app/, js-app/              # JVM (Swing) and JS apps
    windows-app/, linux-app/, macos-app/
  example-compose/                 # Compose Multiplatform app, port of examples-gradle/example-compose
    project.yaml, kotlin, kotlin.bat
    plugins/i18n4k/                # same local plugin wrapper
    shared/                        # Compose UI, i18n bundles, composeResources
    desktopApp/, webApp/           # jvm/app and wasm-js/app
    androidApp/, iosApp/           # android/app and ios/app
i18n4k-gradle-plugin/              # nested, self-contained Gradle build
```

The root `project.yaml` contains only the three libraries. The Kotlin Toolchain examples are
standalone projects, exactly like the Gradle examples in `examples-gradle/`: each has its own
`project.yaml`, its own `kotlin`/`kotlin.bat` wrapper and depends on the **published** artifacts
(Maven Central, or Maven Local after `./kotlin publish mavenLocal`), never on the modules here.

The wrapper pins **Kotlin Toolchain 0.15.0**. The
`kotlin_cli_version` / `kotlin_cli_sha256` lines in `kotlin` and `kotlin.bat` must stay in sync.
To bump the version, run `./kotlin update`; do not hand-edit the checksum. The two standalone
examples have their own wrappers, update them from the repository root with
`./kotlin update --target-dir examples-kotlin-toolchain/<example> --target-version <version>`.

## Everyday commands

```sh
./kotlin build                     # compile everything for host-supported platforms
./kotlin test                      # run all tests
./kotlin publish mavenLocal        # install the libraries into ~/.m2
./kotlin show modules              # list modules
./kotlin show settings -m i18n4k-core
./kotlin show dependencies -m i18n4k-core
./kotlin show tasks
```

Scoping:

```sh
./kotlin build -p jvm -p android
./kotlin test  -p jvm
./kotlin build -m i18n4k-core -p js -p wasmJs -p wasmWasi
./kotlin publish mavenLocal -m i18n4k-generator --transitive
```

The example projects have their own wrappers and are run from their directories:

```sh
cd examples-kotlin-toolchain/example-mpp
./kotlin build
./kotlin test -m shared -p jvm
./kotlin run -m jvm-app
./kotlin do clearI18n4kFiles -m shared

cd ../example-compose
./kotlin build
./kotlin test -m shared -p jvm
./kotlin run -m desktopApp
```

`build` and `test` automatically restrict themselves to platforms that can be handled on the
current host. Apple targets are cross-compiled to klibs for publishing, but Apple **tests and
binaries** still require macOS; they are covered by the macOS entry in `run_checks.yml`.

`-m` with a module that has local dependencies requires `--transitive` or `--non-transitive`.

## Source layout

The Toolchain does not use `src/commonMain/kotlin`. Sources live in platform-qualified
directories and the `kotlin` level is dropped:

| Gradle | Kotlin Toolchain |
|---|---|
| `src/commonMain/kotlin` | `src` |
| `src/commonTest/kotlin` | `test` |
| `src/commonTest/resources` | `testResources` |
| `src/jvmMain/kotlin` | `src@jvm` |
| `src/jvmAndroidMain/kotlin` | `src@jvmAndroid` (alias in `i18n4k-core/module.yaml`) |
| `src/androidMain/kotlin` | `src@android` |
| `src/jsMain/kotlin` | `src@js` |
| `src/jsTest/kotlin` | `test@js` |
| `src/wasmJsMain/kotlin` | `src@wasmJs` |
| `src/wasmWasiMain/kotlin` | `src@wasmWasi` |
| `src/nativeMain/kotlin` | `src@native` |
| `src/androidNativeMain/kotlin` | `src@androidNative` |
| `src/androidNativeMain/cinterop` | `cinterop@androidNative` (`.def` files) |
| `src/appleMain/kotlin` | `src@apple` |
| `src/linuxMain/kotlin` | `src@linux` |
| `src/mingwMain/kotlin` | `src@mingw` |

`i18n4k-generator` is JVM-only and keeps `layout: maven-like`, so
`src/main/kotlin`, `src/test/kotlin` and `src/test/files` are unchanged.

`i18n4k-kotlin-toolchain-plugin` does not live in the root project. It is the local plugin of
the standalone examples, at `examples-kotlin-toolchain/example-{mpp,compose}/plugins/i18n4k`. It
uses the default Toolchain layout: the settings schema and the `@TaskAction` functions live in
`src/`, the task registration and the `generated.sources`/`generated.resources` contributions in
`plugin.yaml`. Its `module.yaml` depends on the published `i18n4k-generator` /
`i18n4k-core-jvm` / `slf4j-api` artifacts. Message bundles are build inputs, so they live in
`i18n/` at the module root (the default `plugins.i18n4k.inputDirectory`), not under `src/`.

`jvmAndroidMain` / `jvmAndroidTest` were custom intermediate Gradle source sets. They are
expressed with `aliases: - jvmAndroid: [jvm, android]` in `i18n4k-core/module.yaml` (the
Toolchain rejects `aliases:` in templates).

## Dependency catalog

Dependencies and versions live in `libs.versions.toml` and are referenced from YAML as `$libs.<key>`:

```yaml
dependencies:
  - $libs.kotlinxAtomicfu
  - //i18n4k-core            # local module dependency
  - $libs.kotlinxCoroutinesCore: compile-only
```

`[bundles]` are not supported by the Toolchain. The `[plugins]` section is only for the nested
Gradle build.

## Kotlin / JVM / Android settings

- Kotlin `2.4.21` is pinned per module (`settings.kotlin.version`).
- JVM: `settings.jvm.jdk.version: 17` + `settings.jvm.release: 8` reproduce the old
  `jvmTarget = 1.8` / `sourceCompatibility = 1.8`.
- Android: `minSdk = 21`, `compileSdk = 37` (pinned explicitly; the Toolchain 0.15 default is
  37.2).
- The Android-only dependency `androidx.core:core-ktx` is pinned to `1.17.0` in
  `libs.versions.toml`: `1.19.x` declares `minCompileSdk 37` / AGP 9.1 in its AAR metadata and
  would break consumers on AGP 8 (`examples-gradle/example-android-agp8`). The library only
  uses `ConfigurationCompat.getLocales()`, which is available in every version.
- Tests use JUnit 4 (`settings.junit: junit-4`), matching the old Gradle setup.

## Windows: Web-target workaround

Kotlin's IR backend derives the klib name from `group:artifact`
(`de.comahe.i18n4k:i18n4k-core`). On Windows `:` is illegal in paths, and the compiler uses that
name as a temp-directory prefix. Without a workaround, `js` / `wasmJs` / `wasmWasi` compilation
fails with:

```
java.nio.file.InvalidPathException: Illegal char <:> at index 16: de.comahe.i18n4k:i18n4k-core…
```

Both KMP `module.yaml` files therefore pass `-Xir-module-name` per web platform, plus a
distinct `_test` name:

```yaml
settings@js:
  kotlin:
    freeCompilerArgs: [ -Xir-module-name=i18n4k-core ]
test-settings@js:
  kotlin:
    freeCompilerArgs: [ -Xir-module-name=i18n4k-core_test ]
# …repeated for wasmJs and wasmWasi
```

The warning `-Xir-module-name is passed multiple times` during test compilation is expected.
Do **not** use `-module-name`: the Wasm compiler rejects it.

## Windows / Unix wrappers

- Linux/macOS: `./kotlin`
- Windows CI and PowerShell: `./kotlin.bat` (the shell wrapper cannot run under PowerShell)
- The Gradle wrapper is `./gradlew` (Git Bash/Linux/macOS) or `.\gradlew.bat` (PowerShell).

## CI (`.github/workflows/run_checks.yml`)

The Windows runner image ships some Android SDK packages (observed: `platforms;android-36` and
`build-tools;37.0.0`) for which sdklib reports a *legacy* license id (observed: `license-2802B623`,
`license-2AB95129`) and hashes a license text that does not match a hash derived from the raw
`package.xml` bytes. The legacy id is derived from the package's `source.properties`. No accepted
license file exists for those ids, so the Kotlin Toolchain (and AGP) abort with
`Some licenses have not been accepted in the Android SDK`. `sdkmanager --licenses` only covers
*remote* packages, so it cannot accept those ids.

Before the first Android build (`Install to local maven`) the workflow therefore **accepts the
licenses in place**. On Windows it does not try to recompute the expected hash: sdklib's parsing of
the metadata is too subtle (XML/JAXB trimming, entity decoding, `Properties` escapes), so a hash
computed from the raw files can miss the text sdklib actually hashes. Instead
`.github/scripts/AcceptAndroidSdkLicenses.java` is compiled with the JDK 21 from `setup-java`
against the `lib` directory of the Kotlin Toolchain that `./kotlin.bat --version` just installed
(the Toolchain jars target Java 21) and run with that classpath. It

- resolves the SDK root with the Toolchain's own `AndroidSdkDetector` (`ANDROID_HOME`, then
  `ANDROID_SDK_ROOT`),
- asks sdklib for the local packages of `platforms` and `build-tools`,
- prints `License.getLicenseHash()` for every unaccepted one, appends it to `<sdk>/licenses/<id>`
  (extra hashes are harmless: `License.checkAccepted` accepts the file when *any* line matches), and
- re-checks the license, printing `ACCEPT`/`FAIL` for every package.

Linux/macOS keep a small hash-union fallback (all hashes already present in `<sdk>/licenses/*`, the
two known SHA-1 hashes of the Android SDK license text, and the hashes of the package's own
`package.xml` license text). It is a no-op on images whose licenses are complete, but it keeps an
updated image from breaking the job if a legacy id shows up there too.

The packages stay installed. This matters because the later Gradle builds use exactly the versions
from the runner image (`build-tools;37.0.0`, platform `android-36`); deleting them makes AGP fail to
install them again (`Failed to install the following SDK components`).

The steps are no-ops when all license files exist (Linux/macOS, or an updated Windows image). They
affect every Android build in the job, not only the Kotlin Toolchain Compose example.

The workflow intentionally uses only GitHub-owned actions, as the repository does not allow
third-party actions.

## Tests

```sh
./kotlin test -p jvm          # fastest useful subset
./kotlin test                 # all host-supported targets
```

Verified: 112 JVM tests pass, including `i18n4k-generator` tests that read
`src/test/files/...` relative to the module directory (the Toolchain runs tests with the module
directory as CWD).

### macOS: restricting platforms

`./kotlin test` runs every platform the host supports. On the macOS CI runner the tvOS/watchOS
simulator tests abort (`SIGABRT`, exit 134) or are OOM-killed (`SIGKILL`, exit 137), and the
Playwright-based `wasmJs` browser tests time out (30 s navigating to `test.html`) while those run in
parallel. The macOS job therefore runs

```sh
./kotlin test -p jvm -p macosArm64
```

There is no `src@ios`/`test@ios` in the library modules, so `macosArm64` exercises the whole
`src@apple` source set. Web tests and the remaining native targets run in the Linux and Windows
jobs, which do not have this limitation.

`./kotlin build` has the same problem, only worse: it links the *test* binaries of every platform.
On macOS that took **2 h 50 m** (measured in CI run `46309133778`) because the linux/mingw cross
toolchains are downloaded first and then ~40 binaries are linked on 3 cores. The macOS job
therefore also restricts the build:

```sh
./kotlin build -p jvm -p macosArm64
```

Production code for *all* platforms is still compiled and published on every host by
`Install to local maven` (`publish mavenLocal`), and the Linux/Windows `build` steps compile the
test sources for every platform. On macOS only the host-runnable binaries are built.

The Kotlin Toolchain Compose example is built with `-p jvm -p wasmJs` on macOS: linking its iOS
frameworks (`iosArm64` + `iosSimulatorArm64`, debug + release) took ~28 m. The Apple frameworks of
that project are built on the other hosts, and the library's own Apple targets are covered by the
`macosArm64` build above.

The Gradle Compose-Multiplatform example (`examples-gradle/example-compose`) cannot use a platform filter like
`kotlin build -p`: Gradle runs whatever tasks you ask for. The workflow therefore requests only the
tasks of each host's platform:

| Host | Tasks |
| --- | --- |
| Linux | `:shared:jvmTest :composeApp:jvmTest` |
| macOS | `:composeApp:linkDebugFrameworkIosSimulatorArm64 :shared:iosSimulatorArm64Test :composeApp:jvmTest` |
| Windows | `build` (all targets, including Android, JS and Wasm) |

Invoking the full `build` everywhere was the problem: it hangs on Linux (the browser tests) and takes
~1 h 20 m on macOS (K/N framework linking, webpack for the JS/Wasm bundles, browser and
iOS-simulator tests, Android lint). The per-host task sets keep the relevant validation — the
Gradle plugin's code generation for the JVM/desktop target on Linux, the iOS framework link and iOS
tests on macOS, and everything on Windows — while staying in the minutes range.

## API documentation / Javadoc

There is **no Dokka integration** in this repository. The Kotlin Toolchain always adds an
**almost empty** `-javadoc.jar` (a single `README.md`) to every publication; Maven Central
requires the JAR to exist, but its content cannot be replaced because the Toolchain exposes no
hook for it.

Generating API documentation for the Toolchain source layout with Dokka was tried and removed:
Dokka 2.3 crashes on the combination of multiplatform source sets and the compiled module
classpath (`KaFirDefaultPropertyGetterSymbol`), and its Javadoc output format cannot represent
multiple source sets. If real API docs are needed, either publish them as a separate (non
`-javadoc.jar`) artifact or move publishing back to Gradle.

## Verification status

Verified on Windows with Kotlin Toolchain 0.15.0:

| Command | Result |
|---|---|
| `./kotlin show modules` | 3 modules |
| `./kotlin build` | all host-supported targets |
| `./kotlin test` | all host-supported targets (112 JVM tests) |
| `./kotlin publish mavenLocal` | all publishing modules, all platforms (incl. Apple klibs) |
| `examples-kotlin-toolchain/example-mpp`: `./kotlin build`, `./kotlin test`, `./kotlin run -m jvm-app` | OK |
| `examples-kotlin-toolchain/example-compose`: `./kotlin build`, `./kotlin test -m shared -p jvm`, `./kotlin run --no-compose-hot-reload -m desktopApp` | OK on Windows (desktop/web/Android; iOS skipped) |
| `i18n4k-gradle-plugin/gradlew build` | OK |
| `i18n4k-gradle-plugin/gradlew publishToMavenLocal` | OK |

See [`migration-from-gradle.md`](migration-from-gradle.md) for the full list of differences from
the old Gradle build.
