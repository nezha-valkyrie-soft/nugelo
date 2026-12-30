// {{name}} entry: file-based pages/ plus a manual route that wins.
router.add("about", () => (
  <Page>
    <Stack gap={12} style={{ padding: 20 }}>
      <Label text="About" style={{ fontSize: 28, fontWeight: "bold" }} />
      <Button text="Back" onTap={() => back()} />
    </Stack>
  </Page>
));

render(
  <Page>
    <RouterOutlet initial="home" />
  </Page>
);
