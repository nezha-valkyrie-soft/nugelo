# Nugelo

An open source project by **Nezha Valkyrie Soft**
([github.com/nezha-valkyrie-soft](https://github.com/nezha-valkyrie-soft)).

A framework for building **native** apps with JavaScript — similar to
NativeScript, but truly native: the UI is real native Android/iOS
components, **not a WebView**.

> Status: full component set (v0.3.0) — JS builds Page, Stack, Grid,
> Scroll, Absolute, SafeArea, Label, RichText, Button, TextField,
> TextArea, Switch, Checkbox, Radio, Slider, Picker, DatePicker, Image,
> Icon, Badge, Avatar, Card, Divider, Progress, Spinner, List, GridList,
> Tabs, BottomNav, Header, Sheet, Dialog, Menu, Video, Audio, Map
> (honest placeholder; live maps need an API key), WebView, Canvas and
> Toast as real native Android views,
> with wrapped native APIs (sensors, GPS, camera, gallery, storage,
> files, notifications, vibrate, clipboard, share, permissions,
> network, bluetooth, NFC, biometric, audio, battery, contacts).
> Not a full framework yet: JSX/state/router/CLI come next; see the
> [roadmap](docs/roadmap.md), [components](docs/components.md) and
> [native API](docs/native-api.md) and
> [syntax decisions](docs/syntax.md). CI builds a universal APK
> (`armeabi-v7a` + `arm64-v8a`) and publishes it in the
> `components-v0.3.0` release.

## Concept

- **Engine**: Rust + [QuickJS](https://bellard.org/quickjs/) — a small JS
  runtime embedded in the app; the bridge connects JS objects to native
  APIs.
- **Host**: thin Kotlin on Android; Swift on iOS later.
- **Size target**: 3–5 MB empty APK, runs on 32-bit phones
  (`armeabi-v7a`).
- **Syntax**: easy JSX, with truly native components.
- **Built-in state management** (not React): `state()` / `computed()`.
- **Built-in router**: automatic file-based routing from `pages/` **and**
  manual `router.add(...)`; manual routes win on name conflicts.

## Example

```jsx
import { state } from "nugelo"

export default function App() {
  const count = state(0)
  return (
    <Page>
      <Stack>
        <Label text={count} />
        <Button text="Increment" onTap={() => count.value++} />
      </Stack>
    </Page>
  )
}
```

Components that read `count.value` update automatically when the state
changes. Global state can live in a single file shared by every page.

### Layout

`Stack` (LinearLayout), `Grid`, `Scroll`, `Absolute` — native layouts
underneath.

### Styling

CSS-like, applied to native components:

```jsx
<Label text="Hello" style={{ color: "#E8C476", fontSize: 24, fontWeight: "bold", margin: 16 }} />
<Label text="Hello" class="title" />
```

```css
.title { color: gold; font-size: 24; }
```

### Native API access

Wrapped cleanly:

```js
import { toast, vibrate } from "nugelo"
import { accelerometer } from "nugelo/sensors"

toast("Hello")
vibrate(200)
accelerometer.onChange(({ x, y, z }) => console.log(x, y, z))
```

Or direct Android API access:

```js
const toast = android.widget.Toast
toast.makeText(context, "Hello", toast.LENGTH_SHORT).show()
```

### Navigation / router

Automatic: files in `pages/` become pages. Manual routing also works:

```js
import { navigate, router } from "nugelo/router"

router.add("detail", DetailPage)
navigate("detail", { id: 5 })
```

## CLI

```bash
nugelo new project-name
nugelo run android
nugelo run ios
nugelo build android
nugelo add plugin-name
nugelo doctor
```

## Repository structure

```
engine/     Rust + QuickJS core and native bridge
host/       native hosts (Android Kotlin; iOS Swift later)
cli/        the nugelo command
template/   project template created by `nugelo new`
examples/   example apps
docs/       concept, architecture, roadmap
```

## Roadmap

1. JS runtime + bridge
2. Core components + native APIs (done in v0.2.0, device proof pending)
3. Reactive state + JSX compiler
4. CLI + template
5. Hot reload
6. Native plugins

Details: [docs/roadmap.md](docs/roadmap.md) ·
[docs/architecture.md](docs/architecture.md) ·
[CONTRIBUTING.md](CONTRIBUTING.md)

## License

MIT — see [LICENSE](LICENSE).
