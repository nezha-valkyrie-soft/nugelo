# engine

The Nugelo core: Rust + QuickJS + native bridge, thin Kotlin Android
host (Swift iOS host later).

## Status: step 1 spike

First code is in (`src/`, split into small modules):

- `host.rs` — handle to the native host over JNI
- `callbacks.rs` — JS callback registry for native events (unit-tested)
- `globals.rs` — JS globals `nugelo` and `console`
- `engine.rs` — QuickJS runtime, `eval`/`dispatch`
- `jni_api.rs` — JNI surface called by the Kotlin host
- `lib.rs` — crate documentation and module wiring only

The QuickJS runtime is embedded through Rust (`rquickjs`) and exposed
to Kotlin over JNI: `NugeloEngine.eval(host, script)` and
`dispatch(id)`. JS gets a global `nugelo` object:

- `nugelo.label(text)` — native TextView
- `nugelo.button(text, callback)` — native Button; clicks call the JS
  callback
- `nugelo.toast(message)` — native `android.widget.Toast`
- `console.log(message)` — Logcat

Example Android host: [`../host/android`](../host/android); example
script: `host/android/app/src/main/assets/main.js` (copy:
[`../examples/spike/main.js`](../examples/spike/main.js)).

Not yet: JSX, `state()`/`computed()`, Stack/Grid/Scroll/Absolute
layouts, styling, router, CLI — steps 2–6 in the
[roadmap](../docs/roadmap.md). One runtime, main thread only.

## Build

GitHub Actions CI (`.github/workflows/android.yml`) runs
rustfmt/clippy/tests, builds the engine for `armeabi-v7a` + `arm64-v8a`
with `cargo-ndk`, then a universal APK with Gradle (including
`ktlintCheck`). Locally:

```bash
cd engine
cargo fmt --check && cargo clippy --all-targets -- -D warnings && cargo test
cargo ndk --target armeabi-v7a --target arm64-v8a --platform 24 \
  --output-dir ../host/android/app/src/main/jniLibs build --release
cd ../host/android
gradle ktlintCheck assembleDebug
# APK: app/build/outputs/apk/debug/nugelo-spike.apk
```
