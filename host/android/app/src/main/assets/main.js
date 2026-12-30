// Nugelo core components example (step 2).
// Every view below is a real native Android view created from JS.

var title = Label({
  text: "Nugelo components",
  style: { fontSize: 26, fontWeight: "bold", color: "#111111" },
});
var status = Label({ text: "Type something, flip the switch, tap the button.", style: { color: "#555555" } });
var nameField = TextField({
  hint: "Your name",
  style: { padding: 12, background: "#F2F2F2", cornerRadius: 12 },
  onChange: function (value) { storage.set("name", value); },
});
var progress = Progress({ value: 25, max: 100 });
var count = 0;

var info = device.info();
var deviceLabel = Label({
  text: info.manufacturer + " " + info.model + " · Android " + info.android,
  style: { color: "#888888", fontSize: 13 },
});

render(Page({ style: { background: "#FFFFFF" } },
  SafeArea({},
    Scroll({},
      Stack({ padding: 20, gap: 14 },
        title,
        status,
        deviceLabel,
        Divider({}),
        nameField,
        Switch({
          text: "Enable vibration",
          checked: true,
          onChange: function (value) {
            status.setText("Switch is " + (value === "true" ? "on" : "off"));
          },
        }),
        Card({ style: { padding: 16, background: "#EAF7F0", cornerRadius: 16 } },
          Label({ text: "Card with native views inside", style: { fontWeight: "bold" } }),
          Label({ text: "Progress below moves when you tap." }),
          progress
        ),
        Grid({ columns: 2, gap: 10 },
          Button({
            text: "Tap me",
            onTap: function () {
              count++;
              var name = storage.get("name");
              status.setText("Tapped " + count + " times" + (name ? ", hello " + name : ""));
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
    )
  )
));

