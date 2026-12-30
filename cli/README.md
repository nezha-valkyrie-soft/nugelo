# cli

The `nugelo` command (Node, zero dependencies):

```bash
nugelo new project-name   # scaffold from template/
nugelo run android        # bundle + dev server + hot reload (WebSocket)
nugelo build android      # production bundle to build/main.js
nugelo add plugin-name    # scaffold plugins/<name>, register in nugelo.json
nugelo doctor             # node / adb / device / java / gradle checks
```

UI: `◆ Nugelo`, checklist, device status, hot-reload status line.
Hot reload needs the debug APK installed and `adb reverse tcp:8765`
(the CLI sets it up when a device is present); saving a `.jsx` file
re-evaluates the bundle in the same engine and named `state()` values
are preserved. `run ios` arrives with the Swift host.

Tests: `node --test cli/test/nugelo.test.js` (JSX compiler, state,
router manual-wins, theme restyle, widget payload, bundler, WS frames).
