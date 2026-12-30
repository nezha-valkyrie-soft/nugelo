//! Nugelo engine spike (step 1): QuickJS runtime + native host bridge.
//!
//! JS running in QuickJS calls the Android host (Kotlin) through the
//! global `nugelo` object:
//!
//! ```js
//! nugelo.label("Hello from JS")         // native TextView
//! nugelo.button("Tap", () => { ... })   // native Button + JS callback
//! nugelo.toast("Hello")                 // native android.widget.Toast
//! console.log("...")                    // Logcat
//! ```
//!
//! Every call crosses JNI to `org.nezha.nugelo.HostBridge` on the
//! Kotlin side, which creates real native views. Not a WebView.
//!
//! Spike limits: one runtime, main (UI) thread only, no JSX/state/
//! router yet — those are the next roadmap steps.
//!
//! Module structure (small, one responsibility per file):
//! - [`host`] — handle to the native host over JNI
//! - [`callbacks`] — event callback registry (unit-tested)
//! - [`globals`] — JS globals `nugelo`/`console`
//! - [`engine`] — QuickJS runtime + eval/dispatch
//! - [`jni_api`] — JNI surface for the Kotlin host

mod callbacks;
mod engine;
mod globals;
mod host;
mod jni_api;
