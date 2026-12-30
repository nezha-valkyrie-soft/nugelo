# Nugelo roadmap

Status: full component set written (v0.3.0). v0.2.0 verified on a
physical Infinix (counter, input, switch, card, progress).

## Step 1 — JS runtime + bridge

- Embed QuickJS through Rust, thin Kotlin Android host.
- Bridge: JS objects ↔ native objects (reflection/metadata), method
  calls, native-to-JS callbacks, lifetime management (JS GC vs native
  objects).
- First proof: JS creates and shows an `android.widget.Toast`, plus a
  native Label and Button.
- Target: runs on `armeabi-v7a` + `arm64-v8a`, 3–5 MB empty APK.

## Step 2 — Core components + native APIs (v0.2.0)

- Done: `Page`, `Stack`, `Grid`, `Scroll`, `Absolute`, `SafeArea`,
  `Label`, `Button`, `TextField`, `Switch`, `Image`, `Card`, `Divider`,
  `Progress`, `Spinner`, `Toast` — each a real native view, with props,
  events (`onTap`, `onChange`) and inline style objects. See
  [components.md](components.md).
- Done (wrapped native APIs): sensors (full SensorManager list), GPS
  last location, camera, gallery, files, storage, notifications,
  vibrate, clipboard, share, permissions, network, bluetooth, NFC,
  biometric availability, audio beep, battery, contacts, device info,
  plus an `android.*` static-method reflection escape hatch. See
  [native-api.md](native-api.md) for what is implemented vs planned.
- Done (v0.3.0): remaining components RichText, TextArea, Checkbox,
  Radio, Slider, Picker, DatePicker, Icon, Badge, Avatar, List,
  GridList, Tabs, BottomNav, Header, Sheet, Dialog, Menu, Video,
  Audio, Map (honest placeholder; live maps need a provider API key),
  WebView, Canvas, plus basic theme tokens (`createTheme`/`setTheme`,
  `"$primary"` style values). See [components.md](components.md).
- Later: CSS classes, full `android.*` object graph, live map provider.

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
