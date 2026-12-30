# Native API

Wrapped cleanly in JS, real Android APIs underneath. Every call
returns `{ ok: true, ... }` or `{ ok: false, error }` unless noted.
Callback APIs deliver parsed JSON payloads.

## Implemented in the host (CI-compiled, device proof pending)

| JS API | Android underneath |
|---|---|
| `Toast(msg)` | `android.widget.Toast` |
| `vibrate(ms)` | Vibrator / VibratorManager |
| `clipboard.set(text)` / `clipboard.get()` | ClipboardManager |
| `share(title, text)` | ACTION_SEND chooser |
| `storage.set/get/remove` | SharedPreferences |
| `file.write/read/list/remove` | app-private filesDir |
| `device.info()` | Build manufacturer/model/Android/ABI |
| `battery()` | ACTION_BATTERY_CHANGED sticky intent |
| `network()` | ConnectivityManager + transports |
| `notify(title, text)` | NotificationManager + channel |
| `permission.check(name)` / `permission.request(name)` | runtime permissions |
| `location.last()` | LocationManager last known (GPS/network) |
| `camera.open(cb)` / `gallery.open(cb)` | ACTION_IMAGE_CAPTURE / ACTION_PICK, result URI |
| `sensors.list()` / `sensors.on(name, cb)` | SensorManager: accelerometer, gyroscope, magnetometer, light, proximity, pressure, gravity, linear acceleration, rotation vector, step counter, heart rate, temperature, humidity |
| `bluetooth()` | BluetoothManager adapter state |
| `nfc()` | NfcAdapter state |
| `biometric()` | BiometricManager availability |
| `contacts(limit)` | ContactsContract display names |
| `audio.beep(ms)` | ToneGenerator |
| `androidCall(className, method)` | direct `android.*` static-method reflection escape hatch |

## Planned, not yet implemented

- Full `android.*` object graph: construct native objects from JS,
  instance methods, fields, subclassing/listeners (metadata-driven
  bridge). `androidCall` only covers no-arg static methods today.
- Location streaming, geofencing; camera capture to file + preview;
  gallery multi-pick; file picker (SAF); downloads.
- Bluetooth LE scan/connect, NFC read/write, biometric prompt UI.
- Audio record/play files, media session; contacts write; calendar;
  SMS/telephony; alarms/work manager; in-app purchases; maps.
- iOS equivalents through the Swift host.

Do not claim a planned API works until it is implemented and proven
on a device.
