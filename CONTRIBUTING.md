# Contributing

Nugelo code standards — in force from the spike, not later.

## Structure

- Split code into the smallest reusable components/modules, one
  responsibility per file. No giant or mixed-up files.
- Rust engine: `engine/src/` per module (`host`, `callbacks`, `globals`,
  `engine`, `jni_api`). Android host: `host/android/` per Kotlin class.
- Naming conventions: standard English everywhere — code, files,
  folders, API, CLI output, and technical documentation. Rust
  `snake_case`, Kotlin `PascalCase`/`camelCase`, JS API `camelCase`.

## Quality

- Rust: `cargo fmt --check`, `cargo clippy -- -D warnings`, and
  `cargo test` must pass (run by CI).
- Kotlin: `ktlintCheck` must pass (run by CI).
- Core logic (pure functions/registries) must have unit tests.
- No throwaway code: no placeholders, dead functions, or claims of
  features that are not proven yet. README/docs must match the actual
  status.
- Commits: Conventional Commits in English
  (`feat(engine): ...`, `fix(ci): ...`, `docs: ...`).

## Build

See [engine/README.md](engine/README.md). CI builds a universal APK
(`armeabi-v7a` + `arm64-v8a`) and publishes it in the spike release.
