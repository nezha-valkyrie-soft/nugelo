# Nugelo

Project open source dari organisasi **Nezha Valkyrie Soft**
([github.com/nezha-valkyrie-soft](https://github.com/nezha-valkyrie-soft)).

Framework pembuat aplikasi **native** pakai JavaScript — serupa NativeScript,
tapi bener-bener native: UI-nya komponen native asli Android/iOS, **bukan WebView**.

> Status: spike langkah 1 — engine Rust + QuickJS sudah bisa menjalankan JS
> yang membuat Label + Button native dan Toast `android.widget.Toast`
> lewat bridge JNI (host Android Kotlin di `host/android`). Belum framework
> penuh: JSX/state/router/CLI menyusul; lihat [roadmap](docs/roadmap.md).
> APK spike universal (`armeabi-v7a` + `arm64-v8a`) dibangun CI dan
> diterbitkan di release `spike-v0.1.0`.

## Konsep

- **Engine**: Rust + [QuickJS](https://bellard.org/quickjs/) — runtime JS kecil
  yang ditanam di app, bridge menghubungkan objek JS ke API native.
- **Host**: Android Kotlin tipis; iOS Swift menyusul.
- **Target ukuran**: APK kosong 3–5 MB, jalan di HP 32-bit (`armeabi-v7a`).
- **Sintaks**: JSX yang mudah, komponennya native asli.
- **State management bawaan** sendiri (bukan React): `state()` / `computed()`.
- **Router bawaan**: otomatis file-based dari folder `pages/` **dan** manual
  `router.add(...)`; yang manual menang bila nama sama.

## Contoh

```jsx
import { state } from "nugelo"

export default function App() {
  const hitung = state(0)
  return (
    <Page>
      <Stack>
        <Label text={hitung} />
        <Button text="Tambah" onTap={() => hitung.value++} />
      </Stack>
    </Page>
  )
}
```

Komponen yang membaca `hitung.value` otomatis update saat state berubah.
Global state cukup ditaruh di satu file, semua halaman bisa pakai.

### Layout

`Stack` (LinearLayout), `Grid`, `Scroll`, `Absolute` — di bawahnya tetap
layout native asli.

### Styling

CSS-like, nempel ke komponen native:

```jsx
<Label text="Halo" style={{ color: "#E8C476", fontSize: 24, fontWeight: "bold", margin: 16 }} />
<Label text="Halo" class="judul" />
```

```css
.judul { color: gold; font-size: 24; }
```

### Akses native API

Dibungkus rapi:

```js
import { toast, vibrate } from "nugelo"
import { accelerometer } from "nugelo/sensors"

toast("Halo")
vibrate(200)
accelerometer.onChange(({ x, y, z }) => console.log(x, y, z))
```

Atau akses langsung API Android:

```js
const toast = android.widget.Toast
toast.makeText(context, "Halo", toast.LENGTH_SHORT).show()
```

### Navigation / router

Otomatis: file di folder `pages/` jadi halaman. Manual juga bisa:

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

## Struktur repo

```
engine/     inti Rust + QuickJS + bridge native
cli/        perintah nugelo
template/   template project hasil `nugelo new`
examples/   contoh app
docs/       konsep, arsitektur, roadmap
```

## Roadmap

1. Runtime JS + bridge
2. Komponen dasar: Label, Button, Stack, Grid, Scroll, Image, Input
3. State reaktif + JSX compiler
4. CLI + template
5. Hot reload
6. Plugin native

Detail: [docs/roadmap.md](docs/roadmap.md) · [docs/architecture.md](docs/architecture.md)

## Lisensi

MIT — lihat [LICENSE](LICENSE).
