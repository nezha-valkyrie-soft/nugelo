//! Nugelo engine spike (langkah 1): QuickJS runtime + bridge ke host native.
//!
//! JS yang jalan di QuickJS bisa memanggil host Android (Kotlin) lewat
//! objek global `nugelo`:
//!
//! ```js
//! nugelo.label("Halo dari JS")          // TextView native
//! nugelo.button("Klik", () => { ... })  // Button native + callback JS
//! nugelo.toast("Halo")                  // android.widget.Toast native
//! console.log("...")                    // Logcat
//! ```
//!
//! Semua panggilan itu menyeberang JNI ke `org.nezha.nugelo.HostBridge`
//! di sisi Kotlin, yang membuat view native asli. Bukan WebView.
//!
//! Batasan spike: satu runtime, hanya thread utama (UI thread), belum ada
//! JSX/state/router — itu langkah berikutnya di roadmap.
//!
//! Struktur modul (kecil, satu tanggung jawab tiap file):
//! - [`host`] — pegangan host native lewat JNI
//! - [`callbacks`] — registry callback event (teruji unit test)
//! - [`globals`] — objek global JS `nugelo`/`console`
//! - [`engine`] — runtime QuickJS + eval/dispatch
//! - [`jni_api`] — permukaan JNI untuk host Kotlin

mod callbacks;
mod engine;
mod globals;
mod host;
mod jni_api;
