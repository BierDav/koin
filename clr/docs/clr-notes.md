# DotKt notes (koin workstream)

- koin-core 4.2.2 `commonMain` (≈6k lines) compiles unchanged with DotKt 0.9.41 on the first try once the
  CLR actuals exist (Monitor-based `Lockable`, `System.Threading.ThreadLocal`, lock-guarded maps).
- `System.Threading.Thread({ ... })`: a zero-argument Kotlin lambda is reported as an overload resolution
  ambiguity between `ThreadStart` and `ParameterizedThreadStart` (kotc error G003FE484), and the failure then
  cascades into "cannot infer type parameter" errors on the surrounding code. A typed one-argument lambda
  `Thread({ _: Any? -> ... })` resolves.
- **Boolean to string**: in string concatenation the Compose smoke test printed `getKoin single=True`, where
  Kotlin prints `true`. DotKt seems to lower `String + Boolean` to CLR `Boolean.ToString()`. Minimal repro:
  `val b = Any() === Any(); println("x=" + b)` (expected `x=false`). `tests/koin-smoke` prints a probe line
  for the concatenation, template and `toString()` forms.
- koin-compose `commonMain` compiles unchanged against `DotKtX.AndroidX.Compose.Runtime` 0.1.6 from the
  DotKt feed, and in CI against the newest build of BierDav/dotktx.compose, like the view model packages. The Compose compiler plugin comes in through the package, so the project needs no plugin
  wiring. `KoinApplication { }`, `getKoin()` and `koinInject` with parameters and qualifiers work in a composition
  driven by `Recomposer` and `BroadcastFrameClock`.
- On this fork, `GITHUB_TOKEN` (`permissions: contents: write`) got HTTP 403 "Resource not accessible by
  integration" when it created the release, so `ci-clr-dotkt` was created once from the CLI. CI only uploads.
- **A composable's enum parameter with a default value, or a nullable one, is compared wrongly** (DotKt 0.9.41): the Compose
  compiler reads `ordinal` without a cast from the nullable parameter, and DotKt compares whether there is a value instead
  of the value. A change of only that parameter does not recompose. `KoinApplication` and `KoinMultiplatformApplication`
  had such a `logLevel`; they have an overload without it instead of the default. `scripts/check-il.py` (ILVerify) finds
  these places, and CI fails on any finding.
