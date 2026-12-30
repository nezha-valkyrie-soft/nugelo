// Nugelo example: JSX, reactive state, file-based pages/ routes plus a
// manual route (manual wins), runtime theme, home-screen Widget.
setTheme(createTheme({
  colors: { primary: "#10B981", background: "#0B0F0E", surface: "#16201C", text: "#FFFFFF", muted: "#9CA3AF" },
  spacing: { sm: 8, md: 16, lg: 24 },
}));

router.add("about", () => (
  <Stack gap={12} style={{ padding: 20 }}>
    <Label text="About" style={{ fontSize: 28, fontWeight: "bold", color: "$text" }} />
    <Label text="Manual router.add route. Hot reload keeps named state." style={{ color: "$muted" }} />
    <Button text="Back" onTap={() => back()} />
  </Stack>
));

render(
  <Page style={{ background: "$background" }}>
    <SafeArea>
      <RouterOutlet initial="home" />
    </SafeArea>
  </Page>
);

// Declaring the widget updates RemoteViews; it is not the app root.
const homeWidget = (
  <Widget size="2x2">
    <Stack>
      <Label text="Nugelo" />
      <Label text="Tap count lives in the app" />
      <Button text="Open" />
    </Stack>
  </Widget>
);
