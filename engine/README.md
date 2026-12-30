# engine

Inti Nugelo: Rust + QuickJS + bridge ke native, host Android Kotlin tipis
(iOS Swift menyusul).

## Status: spike langkah 1

Sudah ada kode pertama (`src/lib.rs`):

- Runtime QuickJS ditanam lewat Rust (`rquickjs`), diekspos ke Kotlin
  lewat JNI: `NugeloEngine.eval(host, script)` dan `dispatch(id)`.
- JS mendapat objek global `nugelo`:
  - `nugelo.label(text)` — TextView native
  - `nugelo.button(text, callback)` — Button native, klik memanggil
    callback JS
  - `nugelo.toast(message)` — `android.widget.Toast` native
  - `console.log(message)` — Logcat
- Host Android contoh ada di [`../host/android`](../host/android),
  script contoh di `host/android/app/src/main/assets/main.js`
  (salinan: [`../examples/spike/main.js`](../examples/spike/main.js)).

Belum ada: JSX, `state()`/`computed()`, layout Stack/Grid/Scroll/Absolute,
styling, router, CLI — itu langkah 2–6 di [roadmap](../docs/roadmap.md).
Satu runtime, thread utama saja.

## Build

CI GitHub Actions (`.github/workflows/android.yml`) membangun engine untuk
`armeabi-v7a` + `arm64-v8a` dengan `cargo-ndk`, lalu APK universal dengan
Gradle. Lokal:

```bash
cd engine
cargo ndk --target armeabi-v7a --target arm64-v8a --platform 24 \
  --output-dir ../host/android/app/src/main/jniLibs build --release
cd ../host/android
gradle assembleDebug
# APK: app/build/outputs/apk/debug/nugelo-spike.apk
```
