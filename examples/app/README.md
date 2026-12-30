# Nugelo app example

JSX + reactive `state()`/`computed()` + file-based `pages/` router +
manual `router.add` route + runtime theme + home-screen `Widget`,
compiled by the Nugelo CLI bundler into `host/android` assets
(`main.js`). Regenerate with:

```bash
node cli/src/main.js build android   # from examples/app
cp build/main.js ../../host/android/app/src/main/assets/main.js
```

Hot reload: `nugelo run android` in this folder, with the debug APK
installed and `adb reverse tcp:8765 tcp:8765` (the CLI sets it up).
Saving a `.jsx` file re-evaluates the bundle in the same engine;
named state such as `state("count", 0)` keeps its value.
