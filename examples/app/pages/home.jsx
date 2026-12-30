const count = state("count", 0);
const doubled = computed(() => count.value * 2);

export default function HomePage() {
  return (
    <Stack gap={12} style={{ padding: 20 }}>
      <Label text="Nugelo" style={{ fontSize: 30, fontWeight: "bold", color: "$text" }} />
      <Label text="JSX + state + router, real native views" style={{ color: "$muted" }} />
      <Card style={{ background: "$surface", padding: 16 }}>
        <Stack gap={8}>
          <Label text={computed(() => `Tapped ${count.value} times`)} style={{ color: "$text" }} />
          <Label text={computed(() => `Doubled: ${doubled.value}`)} style={{ color: "$muted" }} />
          <Progress value={computed(() => Math.min(count.value * 10, 100))} />
        </Stack>
      </Card>
      <Button text="Tap me" onTap={() => count.value++} />
      <Button text="Settings" onTap={() => navigate("settings")} />
      <Button text="About (manual route)" onTap={() => navigate("about")} />
    </Stack>
  );
}
