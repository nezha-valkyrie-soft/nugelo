//! Nugelo engine: QuickJS runtime + native host bridge.
//!
//! Step 2 adds core components. JS builds a tree with component
//! functions and renders it to real native views:
//!
//! ```js
//! var title = Label({ text: "Hello", style: { fontSize: 24 } });
//! render(Page({}, Stack({ padding: 16, gap: 12 },
//!   title,
//!   Button({ text: "Tap", onTap: function () { title.setText("Tapped"); } })
//! )));
//! ```
//!
//! Components: Page, Stack, Grid, Scroll, Absolute, SafeArea, Label,
//! Button, TextField, Switch, Image, Card, Divider, Progress, Spinner,
//! Toast. Every view is a real native Android view. Not a WebView.
//!
//! Limits: one runtime, main (UI) thread only, no JSX/state/router
//! yet — those are the next roadmap steps.
//!
//! Module structure (small, one responsibility per file):
//! - [`host`] — handle to the native host over JNI
//! - [`callbacks`] — event callback registry (unit-tested)
//! - [`globals`] — JS globals `nugelo`/`console` + component runtime
//! - [`engine`] — QuickJS runtime + eval/dispatch
//! - [`jni_api`] — JNI surface for the Kotlin host

mod callbacks;
mod engine;
mod globals;
mod host;
mod jni_api;
