# Koin on the CLR (DotKt)

CLR port of Koin **4.2.2** built with [DotKt](https://github.com/tmyt/dotkt) (`DotKt.Sdk.Mpp` 0.9.42-bierdav.5),
following the pattern of `tmyt/dotktx.compose`: upstream `commonMain` sources are compiled **unchanged**
(straight from `../projects`), and `clrMain/` adds the CLR `actual`s.

| Directory | Upstream module | Assembly / package |
|---|---|---|
| `src/Core` | `projects/core/koin-core` | `DotKtX.Koin.Core` |
| `src/Compose` | `projects/compose/koin-compose` | `DotKtX.Koin.Compose` |
| `src/CoreViewModel` | `projects/core/koin-core-viewmodel` | `DotKtX.Koin.Core.ViewModel` |
| `src/ComposeViewModel` | `projects/compose/koin-compose-viewmodel` | `DotKtX.Koin.Compose.ViewModel` |

The view-model modules use the androidx.lifecycle port of BierDav/dotktx.compose (release `ci-clr-compose-ui-88`), which
`scripts/fetch-lifecycle.sh` downloads.

## CLR actuals (koin-core)

| File | CLR implementation |
|---|---|
| `mp/ThreadLocal.clr.kt` | `Lockable` over `System.Threading.Monitor` (reentrant); `ThreadLocal` over `System.Threading.ThreadLocal` |
| `mp/SafeCollections.clr.kt` | lock-guarded `HashMap`/`HashSet` for `safeHashMap`/`safeSet` (views are snapshots) |
| `mp/KoinPlatformTools.clr.kt` | `SYNCHRONIZED` lazy mode, `PrintLogger`, `qualifiedName` class names |
| `mp/KoinPlatformTools.generateId.clr.kt` | `System.Guid.NewGuid()` |
| `core/context/GlobalContext.kt` | Native's `MutableGlobalContext` with a Monitor lock |
| `core/module/ModuleExt.kt`, `core/logger/PrintLogger.kt` | copied from `nativeMain` |

No reflection is used; the stately dependency of the Native targets is replaced by `System.Threading`.

## Build

CI: `.github/workflows/clr.yml` builds, runs the three tests in `tests/` and publishes the packages (`-bierdav.<run>`)
to the rolling prerelease `ci-clr-dotkt`. Then it runs the same tests as NativeAOT executables (`scripts/aot-smoke.sh`).
Locally: `dotnet run --project tests/koin-smoke/koin-smoke.ktproj` (needs .NET 10 and Java 21).

See `docs/clr-notes.md` for DotKt findings.
