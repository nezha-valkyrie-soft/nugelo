# Roadmap Nugelo

Status: spike langkah 1 tertulis (engine Rust + QuickJS + host Kotlin,
CI membangun APK universal). Verifikasi di HP fisik menyusul.

## Langkah 1 — Runtime JS + bridge

- Embed QuickJS lewat Rust, host Android Kotlin tipis.
- Bridge: objek JS ↔ objek native (refleksi/metadata), pemanggilan method,
  callback dari native ke JS, manajemen lifetime (GC JS vs objek native).
- Bukti pertama: JS bisa bikin `android.widget.Toast` dan menampilkannya.
- Target: jalan di `armeabi-v7a` + `arm64-v8a`, APK kosong 3–5 MB.

## Langkah 2 — Komponen dasar

- `Label`, `Button`, `Stack`, `Grid`, `Scroll`, `Image`, `Input`.
- Tiap komponen = view native asli (TextView, Button, LinearLayout, dst).
- Props dasar + event (`onTap`, `onChange`).
- Styling inline style object + class CSS diterjemahkan ke properti native.

## Langkah 3 — State reaktif + JSX compiler

- `state()` / `computed()` bawaan, tracking dependensi saat render/baca.
- JSX compiler (build-time) → panggilan fungsi komponen, bukan React.
- Update hanya komponen yang membaca state yang berubah.

## Langkah 4 — CLI + template

- `nugelo new`, `run android`, `build android`, `add`, `doctor`
  (`run ios` menyusul setelah host Swift).
- Template project minimal: `pages/`, `app.jsx`, konfigurasi.
- Router: file-based `pages/` + manual `router.add`, manual menang.

## Langkah 5 — Hot reload

- Dev server lokal, kirim bundle JS baru ke app, re-render tanpa install ulang.
- State dipertahankan sebisa mungkin saat reload.

## Langkah 6 — Plugin native

- Format plugin: kode native (Kotlin/Swift) + deklarasi API JS.
- `nugelo add plugin-name` memasang dan mendaftarkan plugin.
- Contoh bawaan: sensor (`nugelo/sensors`), toast, vibrate.
