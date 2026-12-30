const count = state("count", 0);
const doubled = computed(() => count.value * 2);

export default function HomePage() {
  return (
    <Stack gap={12} style={{ padding: 20 }}>
      <Label text="Hello Nugelo" style={{ fontSize: 28, fontWeight: "bold" }} />
      <Label text={computed(() => `Tapped ${count.value} times, doubled ${doubled.value}`)} />
      <Button text="Tap me" onTap={() => count.value++} />
      <Button text="About" onTap={() => navigate("about")} />
    </Stack>
  );
}
