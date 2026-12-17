# DotKt notes (koin workstream)

- koin-core 4.2.2 `commonMain` (≈6k lines) compiles unchanged with DotKt 0.9.37 on the first try once the
  CLR actuals exist (Monitor-based `Lockable`, `System.Threading.ThreadLocal`, lock-guarded maps).
- `System.Threading.Thread({ ... })`: a zero-argument Kotlin lambda is reported as an overload resolution
  ambiguity between `ThreadStart` and `ParameterizedThreadStart` (kotc error G003FE484), and the failure then
  cascades into "cannot infer type parameter" errors on the surrounding code. A typed one-argument lambda
  `Thread({ _: Any? -> ... })` resolves.
