// Step 1 spike: JS runs in QuickJS (Rust), the UI is truly native.
// The Label and Button below are created from JS through the bridge,
// not a WebView.

let count = 0;

console.log("Nugelo spike: main.js running");
nugelo.label("Hello from JS — this native Label was created by QuickJS");
nugelo.toast("Nugelo: native Toast from JS");

nugelo.button("Increment", function () {
  count++;
  nugelo.label("Clicked " + count + " times (state in JS, native view)");
  if (count === 5) {
    nugelo.toast("5 clicks — JS callback from a native Button works");
  }
});
