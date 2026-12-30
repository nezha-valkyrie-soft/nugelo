// Spike langkah 1: JS jalan di QuickJS (Rust), UI-nya native asli.
// Label dan Button di bawah dibuat dari JS lewat bridge, bukan WebView.

let hitung = 0;

console.log("Nugelo spike: main.js jalan");
nugelo.label("Halo dari JS — Label native ini dibuat QuickJS");
nugelo.toast("Nugelo: Toast native dari JS");

nugelo.button("Tambah", function () {
  hitung++;
  nugelo.label("Diklik " + hitung + " kali (state di JS, view native)");
  if (hitung === 5) {
    nugelo.toast("Sudah 5 kali — callback JS dari Button native jalan");
  }
});
