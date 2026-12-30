# Nugelo roadmap

Status: step 1 spike written (Rust + QuickJS engine + Kotlin host, CI
builds a universal APK). Physical-device verification comes next.

## Step 1 — JS runtime + bridge

- Embed QuickJS through Rust, thin Kotlin Android host.
- Bridge: JS objects ↔ native objects (reflection/metadata), method
  calls, native-to-JS callbacks, lifetime management (JS GC vs native
  objects).
- First proof: JS creates and shows an `android.widget.Toast`, plus a
  native Label and Button.
- Target: runs on `armeabi-v7a` + `arm64-v8a`, 3–5 MB empty APK.

## Step 2 — Core components

- `Label`, `Button`, `Stack`, `Grid`, `Scroll`, `Image`, `Input`.
- Each component is a real native view (TextView, Button, LinearLayout,
  and so on).
- Core props + events (`onTap`, `onChange`).
- Inline style objects + CSS classes translated to native properties.

## Step 3 — Reactive state + JSX compiler

- Built-in `state()` / `computed()`, dependency tracking on read/render.
- Build-time JSX compiler → component function calls, not React.
- Only components that read changed state update.

## Step 4 — CLI + template

- `nugelo new`, `run android`, `build android`, `add`, `doctor`
  (`run ios` after the Swift host).
- Minimal project template: `pages/`, `app.jsx`, configuration.
- Router: file-based `pages/` + manual `router.add`; manual wins.

## Step 5 — Hot reload

- Local dev server sends a new JS bundle to the app; re-render without
  reinstalling.
- Preserve state across reloads where possible.

## Step 6 — Native plugins

- Plugin format: native code (Kotlin/Swift) + JS API declarations.
- `nugelo add plugin-name` installs and registers a plugin.
- Built-in examples: sensors (`nugelo/sensors`), toast, vibrate.
