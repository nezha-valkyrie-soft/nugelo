# Components example

Full component set proof app (v0.3.0): BottomNav with three real pages —
Components (RichText, TextField, TextArea, Switch, Checkbox, Radio,
Slider, Picker, DatePicker, Avatar, Badge, Icon, Card, Progress, Grid,
Absolute, Spinner), Lists (List, GridList, Tabs), Media (Video, Audio,
Map placeholder, Canvas, WebView, Sheet, Dialog, Menu) — all real
native Android views created from JS, plus native APIs (device info,
storage, clipboard, vibrate). Map is an honest placeholder: live maps
need a provider API key, which is not bundled yet.

`main.js` is copied into the Android host assets by hand for now;
the CLI/template step will automate this.
