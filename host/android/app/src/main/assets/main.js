// Nugelo full components example.
// Every view below is a real native Android view created from JS.
// BottomNav switches real pages; every control reports into the status line.

setTheme(createTheme({
  colors: { primary: "#0B6E4F", accent: "#10B981", muted: "#555555" },
  spacing: { md: 16 },
}));

var status = Label({ text: "Try every control — all of them are native.", style: { color: "$muted" } });
function report(text) { status.setText(text); }

var info = device.info();
var count = 0;
var progress = Progress({ value: 25, max: 100 });
var nameField = TextField({
  hint: "Your name",
  style: { padding: 12, background: "#F2F2F2", cornerRadius: 12 },
  onChange: function (value) { storage.set("name", value); },
});

var sheet = Sheet({},
  Stack({ padding: 20, gap: 10 },
    Label({ text: "Native sheet", style: { fontSize: 20, fontWeight: "bold" } }),
    Label({ text: "This content lives in a real Android Dialog anchored to the bottom." }),
    Button({ text: "Close", onTap: function () { Toast("Sheet button works"); } })
  )
);
var dialog = Dialog({ title: "Native dialog" },
  Stack({ padding: 8, gap: 8 },
    Label({ text: "AlertDialog with Nugelo content inside." })
  )
);

var componentsPage = Scroll({},
  Stack({ padding: 20, gap: 14 },
    Header({ title: "Nugelo components" },
      Badge({ text: "v0.3" }),
      Icon({ name: "star", size: 22, color: "$primary" })
    ),
    status,
    Label({
      text: info.manufacturer + " " + info.model + " · Android " + info.android,
      style: { color: "#888888", fontSize: 13 },
    }),
    RichText({
      spans: [
        { text: "Rich", bold: true, color: "#0B6E4F", size: 1.3 },
        { text: " text with " },
        { text: "spans", italic: true, color: "#B45309" },
        { text: " and **markdown bold** fallback." },
      ],
    }),
    Divider({}),
    nameField,
    TextArea({
      hint: "Notes (multi-line native EditText)",
      rows: 3,
      style: { padding: 12, background: "#F2F2F2", cornerRadius: 12 },
      onChange: function (value) { report("TextArea: " + value.length + " chars"); },
    }),
    Switch({
      text: "Enable vibration",
      checked: true,
      onChange: function (value) { report("Switch is " + (value === "true" ? "on" : "off")); },
    }),
    Checkbox({
      text: "Checkbox (native)",
      checked: true,
      onChange: function (value) { report("Checkbox: " + value); },
    }),
    Stack({ orientation: "horizontal", gap: 8 },
      Radio({
        text: "Small", value: "small", group: "size", checked: true,
        onChange: function (value) { report("Radio: " + value); },
      }),
      Radio({
        text: "Large", value: "large", group: "size",
        onChange: function (value) { report("Radio: " + value); },
      })
    ),
    Label({ text: "Slider" }),
    Slider({
      value: 40, max: 100,
      onChange: function (value) {
        report("Slider: " + value);
        progress.update({ value: Number(value) });
      },
    }),
    Label({ text: "Picker" }),
    Picker({
      items: ["Emerald", "Navy", "Amber", "Violet"],
      selected: 0,
      onChange: function (value) { report("Picker: " + value); },
    }),
    DatePicker({
      text: "Pick a date",
      onChange: function (value) { report("Date: " + value); },
    }),
    Stack({ orientation: "horizontal", gap: 12 },
      Avatar({ text: "Nu", size: 48 }),
      Avatar({ src: "ic_dialog_info", size: 48, background: "#EAF7F0" }),
      Badge({ text: "New" }),
      Icon({ name: "home", size: 28, color: "$primary" }),
      Icon({ name: "search", size: 28, color: "#555555" })
    ),
    Card({ style: { padding: 16, background: "#EAF7F0", cornerRadius: 16 } },
      Label({ text: "Card with native views inside", style: { fontWeight: "bold" } }),
      Label({ text: "Progress moves with the slider and the button." }),
      progress
    ),
    Grid({ columns: 2, gap: 10 },
      Button({
        text: "Tap me",
        onTap: function () {
          count++;
          var name = storage.get("name");
          report("Tapped " + count + " times" + (name ? ", hello " + name : ""));
          progress.update({ value: (count * 25) % 125 });
          vibrate(60);
        },
      }),
      Button({
        text: "Save name",
        onTap: function () {
          Toast("Saved. Tap again to greet.");
          clipboard.set("Nugelo");
        },
      })
    ),
    Absolute({ style: { height: 64 } },
      Image({ src: "ic_dialog_info", style: { width: 40, height: 40, x: 0, y: 8 } }),
      Label({ text: "Absolute layout", style: { x: 52, y: 18 } })
    ),
    Spinner({ style: { width: 36, height: 36 } })
  )
);

var listsPage = Scroll({},
  Stack({ padding: 20, gap: 14 },
    Header({ title: "Lists & tabs" }),
    Label({ text: "List (native ListView)" }),
    List({
      items: ["Al-Fatihah", "Al-Baqarah", "Ali 'Imran", "An-Nisa", "Al-Ma'idah", "Al-An'am"],
      height: 220,
      onSelect: function (item) { Toast("List: " + item); },
    }),
    Label({ text: "GridList (native GridView)" }),
    GridList({
      items: ["One", "Two", "Three", "Four", "Five", "Six"],
      columns: 3,
      height: 160,
      onSelect: function (item) { Toast("GridList: " + item); },
    }),
    Label({ text: "Tabs (native tab bar + pages)" }),
    Tabs({ active: "first", activeColor: "#0B6E4F" },
      Tab({
        name: "first", label: "First",
        page: Stack({ padding: 16, gap: 8 },
          Label({ text: "First tab page", style: { fontWeight: "bold" } }),
          Label({ text: "Switching hides the other page natively." })
        ),
      }),
      Tab({
        name: "second", label: "Second", badge: "2",
        page: Stack({ padding: 16, gap: 8 },
          Label({ text: "Second tab page", style: { fontWeight: "bold" } }),
          Button({ text: "Toast from tab", onTap: function () { Toast("Tab button works"); } })
        ),
      })
    )
  )
);

var mediaPage = Scroll({},
  Stack({ padding: 20, gap: 14 },
    Header({ title: "Media & overlays" }),
    Label({ text: "Video (native VideoView + controls)" }),
    Video({
      src: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
      height: 200,
    }),
    Label({ text: "Audio (native MediaPlayer)" }),
    Audio({ text: "Play audio" }),
    Label({ text: "Map (honest placeholder — live maps need an API key)" }),
    Map({
      latitude: -6.9175,
      longitude: 107.6191,
      height: 180,
      onTap: function () { Toast("Map tapped: Bandung"); },
    }),
    Label({ text: "Canvas (android.graphics shapes)" }),
    Canvas({
      height: 180,
      background: "#F7FAF8",
      shapes: [
        { type: "circle", x: 60, y: 60, radius: 36, color: "#10B981" },
        { type: "rect", x: 120, y: 30, width: 70, height: 50, color: "#0B6E4F" },
        { type: "line", x: 20, y: 150, x2: 300, y2: 110, color: "#B45309", strokeWidth: 4 },
        { type: "text", x: 120, y: 120, text: "Canvas", fontSize: 22, color: "#111111" },
      ],
      onTap: function () { Toast("Canvas tapped"); },
    }),
    Label({ text: "WebView (native, inline HTML)" }),
    WebView({
      height: 160,
      html: "<html><body style='font-family:sans-serif'>" +
        "<h3>Nugelo WebView</h3><p>Real android.webkit.WebView.</p></body></html>",
    }),
    Divider({}),
    Grid({ columns: 3, gap: 8 },
      Button({
        text: "Sheet",
        onTap: function () { sheet.update({ visible: true }); },
      }),
      Button({
        text: "Dialog",
        onTap: function () { dialog.update({ visible: true }); },
      }),
      Menu({
        text: "Menu",
        items: ["Share", "Copy", "Settings"],
        onSelect: function (item) { Toast("Menu: " + item); },
      })
    ),
    sheet,
    dialog
  )
);

render(Page({ style: { background: "#FFFFFF" } },
  SafeArea({},
    BottomNav({
      active: "components",
      background: "#FFFFFF",
      color: "#888888",
      activeColor: "#0B6E4F",
    },
      Tab({ name: "components", label: "Components", icon: "grid", page: componentsPage }),
      Tab({ name: "lists", label: "Lists", icon: "book", badge: "3", page: listsPage }),
      Tab({ name: "media", label: "Media", icon: "play", page: mediaPage })
    )
  )
));
