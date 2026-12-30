# Nugelo roadmap

Status: state/JSX/router/CLI/hot reload/widget/theme runtime written
(v0.4.0). v0.2.0 verified on a physical Infinix (counter, input,
switch, card, progress); v0.4.0 not yet phone-verified.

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

## Step 3 — Reactive state + JSX compiler (v0.4.0, done)

- Built-in `state()` / `computed()` / `effect()` signals with
  dependency tracking; a component prop bound to a signal updates
  only itself. Named state (`state("count", 0)`) is global and
  survives hot reload.
- JSX compiler (`cli/src/compiler.js`) → `h()` component calls, not
  React. Elements, string/{expression}/boolean attributes, text and
  {expression} children, fragments.

## Step 4 — CLI + template + router (v0.4.0, done)

- `nugelo new`, `run android`, `build android`, `add`, `doctor`
  (`run ios` after the Swift host), with the ◆ Nugelo checklist UI.
- Template: `pages/`, `app.jsx`, `nugelo.json`.
- Router: file-based `pages/` + manual `router.add`; manual wins.
  `navigate(name, params)`, `back()`, `RouterOutlet`.
- Widget: `<Widget size="2x2">` → Android RemoteViews, updated from
  JS, content persisted for redraw after reboot.
- Theme runtime: `setTheme` restyles every mounted component.

## Step 5 — Hot reload (v0.4.0, done)

- CLI dev server watches the project, rebundles on save and pushes
  the bundle over WebSocket (`adb reverse tcp:8765`); the debug host
  re-evaluates it in the same engine, so named state is preserved.
- Verified locally (server + WebSocket client + file change);
  not yet verified on a physical phone.

## Step 6 — Native plugins

- Plugin format: native code (Kotlin/Swift) + JS API declarations.
- `nugelo add plugin-name` installs and registers a plugin.
- Built-in examples: sensors (`nugelo/sensors`), toast, vibrate.
