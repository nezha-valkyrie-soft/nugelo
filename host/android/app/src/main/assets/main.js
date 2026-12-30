(function () {
"use strict";
const count = state("count", 0);
const doubled = computed(() => count.value * 2);

function HomePage() {
  return (
    h(Stack, { gap: 12, style: { padding: 20 } }, h(Label, { text: "Nugelo", style: { fontSize: 30, fontWeight: "bold", color: "$text" } }), h(Label, { text: "JSX + state + router, real native views", style: { color: "$muted" } }), h(Card, { style: { background: "$surface", padding: 16 } }, h(Stack, { gap: 8 }, h(Label, { text: computed(() => `Tapped ${count.value} times`), style: { color: "$text" } }), h(Label, { text: computed(() => `Doubled: ${doubled.value}`), style: { color: "$muted" } }), h(Progress, { value: computed(() => Math.min(count.value * 10, 100)) }))), h(Button, { text: "Tap me", onTap: () => count.value++ }), h(Button, { text: "Settings", onTap: () => navigate("settings") }), h(Button, { text: "About (manual route)", onTap: () => navigate("about") }))
  );
}

const dark = state("dark", true);

const darkTheme = createTheme({
  colors: { primary: "#10B981", background: "#0B0F0E", surface: "#16201C", text: "#FFFFFF", muted: "#9CA3AF" },
});
const lightTheme = createTheme({
  colors: { primary: "#0B6E4F", background: "#FFFFFF", surface: "#ECFDF5", text: "#111111", muted: "#6B7280" },
});

function SettingsPage() {
  return (
    h(Stack, { gap: 12, style: { padding: 20 } }, h(Label, { text: "Settings", style: { fontSize: 28, fontWeight: "bold", color: "$text" } }), h(Stack, { style: { flexDirection: "row" } }, h(Label, { text: "Dark theme", style: { color: "$text" } }), h(Switch, { checked: dark, onChange: (value) => {
            dark.value = value === "true";
            setTheme(dark.value ? darkTheme : lightTheme);
          } })), h(Label, { text: "Switching restyles every mounted component.", style: { color: "$muted" } }), h(Button, { text: "Back", onTap: () => back() }))
  );
}

router.files({ "home": HomePage, "settings": SettingsPage });
// Nugelo example: JSX, reactive state, file-based pages/ routes plus a
// manual route (manual wins), runtime theme, home-screen Widget.
setTheme(createTheme({
  colors: { primary: "#10B981", background: "#0B0F0E", surface: "#16201C", text: "#FFFFFF", muted: "#9CA3AF" },
  spacing: { sm: 8, md: 16, lg: 24 },
}));

router.add("about", () => (
  h(Stack, { gap: 12, style: { padding: 20 } }, h(Label, { text: "About", style: { fontSize: 28, fontWeight: "bold", color: "$text" } }), h(Label, { text: "Manual router.add route. Hot reload keeps named state.", style: { color: "$muted" } }), h(Button, { text: "Back", onTap: () => back() }))
));

render(
  h(Page, { style: { background: "$background" } }, h(SafeArea, null, h(RouterOutlet, { initial: "home" })))
);

// Declaring the widget updates RemoteViews; it is not the app root.
const homeWidget = (
  h(Widget, { size: "2x2" }, h(Stack, null, h(Label, { text: "Nugelo" }), h(Label, { text: "Tap count lives in the app" }), h(Button, { text: "Open" })))
);

})();
