const dark = state("dark", true);

const darkTheme = createTheme({
  colors: { primary: "#10B981", background: "#0B0F0E", surface: "#16201C", text: "#FFFFFF", muted: "#9CA3AF" },
});
const lightTheme = createTheme({
  colors: { primary: "#0B6E4F", background: "#FFFFFF", surface: "#ECFDF5", text: "#111111", muted: "#6B7280" },
});

export default function SettingsPage() {
  return (
    <Stack gap={12} style={{ padding: 20 }}>
      <Label text="Settings" style={{ fontSize: 28, fontWeight: "bold", color: "$text" }} />
      <Stack style={{ flexDirection: "row" }}>
        <Label text="Dark theme" style={{ color: "$text" }} />
        <Switch
          checked={dark}
          onChange={(value) => {
            dark.value = value === "true";
            setTheme(dark.value ? darkTheme : lightTheme);
          }}
        />
      </Stack>
      <Label text="Switching restyles every mounted component." style={{ color: "$muted" }} />
      <Button text="Back" onTap={() => back()} />
    </Stack>
  );
}
