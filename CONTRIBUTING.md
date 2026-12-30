# Contributing

Standar kode Nugelo — berlaku sejak spike, bukan nanti.

## Struktur

- Kode dipecah ke komponen/modul terkecil yang reusable, satu tanggung
  jawab tiap file. Tidak ada file raksasa atau campur aduk.
- Engine Rust: `engine/src/` per modul (`host`, `callbacks`, `globals`,
  `engine`, `jni_api`). Host Android: `host/android/` per kelas Kotlin.
- Penamaan konsisten: Rust `snake_case`, Kotlin `PascalCase`/`camelCase`,
  JS API `camelCase`.

## Kualitas

- Rust: `cargo fmt --check`, `cargo clippy -- -D warnings`, `cargo test`
  harus hijau (dijalankan CI).
- Kotlin: `ktlintCheck` harus hijau (dijalankan CI).
- Bagian inti (logika murni) wajib punya unit test.
- Tidak ada kode asal jadi: tidak ada placeholder, fungsi mati, atau
  klaim fitur yang belum terbukti. README/docs harus akurat dengan
  status sebenarnya.
- Commit: Conventional Commits, bahasa Inggris
  (`feat(engine): ...`, `fix(ci): ...`, `docs: ...`).

## Build

Lihat [engine/README.md](engine/README.md). CI membangun APK universal
`armeabi-v7a` + `arm64-v8a` dan menerbitkannya di release spike.
