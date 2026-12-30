# Nugelo architecture

## Overview

```
┌────────────────────────────────────────────┐
│  App code (JS/JSX)                          │
│  components · state · router · styling      │
├────────────────────────────────────────────┤
│  JS runtime (QuickJS)                       │
│  runs JS, reactive state, compiled JSX      │
├────────────────────────────────────────────┤
│  Bridge (Rust)                              │
│  JS objects ↔ native objects, callbacks,    │
│  lifetime/GC                                │
├────────────────────────────────────────────┤
│  Thin native host                           │
│  Android: Kotlin · iOS: Swift (later)       │
│  real native views: TextView, Button,       │
│  LinearLayout, SensorManager, Toast, ...    │
└────────────────────────────────────────────┘
```

No WebView: `<Button>` in JSX really creates a native button.

## Initial decisions

| Area | Choice | Reason |
|---|---|---|
| Engine | Rust + QuickJS | small, fast, runs on 32-bit |
| Android host | thin Kotlin | direct Android API access |
| iOS host | Swift, later | Android first |
| Syntax | JSX | familiar, easy |
| State | built-in `state()`/`computed()` | lightweight, no React |
| Router | file-based `pages/` + manual | both automatic and manual |
| Styling | style objects + CSS classes | CSS-like, applied to native |
| Empty APK target | 3–5 MB | far below React Native |
| Naming | standard English everywhere | code, files, API, CLI, docs |

## Native API access

Two paths:

1. **Wrapped cleanly** — `import { toast, vibrate } from "nugelo"`,
   `import { accelerometer } from "nugelo/sensors"`.
2. **Direct** — `android.widget.Toast` and other platform APIs through
   the bridge.

## Open decisions

- How the bridge maps native APIs (generated metadata vs runtime
  reflection).
- JS bundle format and hot reload.
- Native plugin format.
- TypeScript support (target: yes, through the same compiler).
