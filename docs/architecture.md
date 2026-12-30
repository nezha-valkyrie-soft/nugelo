# Arsitektur Nugelo

## Gambaran

```
┌────────────────────────────────────────────┐
│  Kode app (JS/JSX)                          │
│  komponen · state · router · styling        │
├────────────────────────────────────────────┤
│  Runtime JS (QuickJS)                       │
│  menjalankan JS, state reaktif, JSX hasil   │
│  compile                                    │
├────────────────────────────────────────────┤
│  Bridge (Rust)                              │
│  objek JS ↔ objek native, callback,         │
│  lifetime/GC                                │
├────────────────────────────────────────────┤
│  Host native tipis                          │
│  Android: Kotlin · iOS: Swift (menyusul)    │
│  view native asli: TextView, Button,        │
│  LinearLayout, SensorManager, Toast, dst    │
└────────────────────────────────────────────┘
```

Tanpa WebView: `<Button>` di JSX benar-benar membuat tombol native asli.

## Keputusan awal

| Hal | Pilihan | Alasan |
|---|---|---|
| Engine | Rust + QuickJS | kecil, cepat, jalan di 32-bit |
| Host Android | Kotlin tipis | akses API Android langsung |
| Host iOS | Swift, menyusul | fokus Android dulu |
| Sintaks | JSX | familiar, mudah |
| State | bawaan `state()`/`computed()` | ringan, tanpa React |
| Router | file-based `pages/` + manual | otomatis dan manual dua-duanya |
| Styling | style object + class CSS | CSS-like, nempel ke native |
| Target APK kosong | 3–5 MB | jauh di bawah React Native |

## Akses native API

Dua jalur:

1. **Dibungkus rapi** — `import { toast, vibrate } from "nugelo"`,
   `import { accelerometer } from "nugelo/sensors"`.
2. **Langsung** — `android.widget.Toast` dan API platform lain lewat bridge.

## Yang belum diputuskan

- Cara bridge memetakan API native (metadata hasil generate vs refleksi runtime).
- Format bundle JS dan hot reload.
- Format plugin native.
- Dukungan TypeScript (target: bisa, lewat compiler yang sama).
