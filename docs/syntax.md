# Syntax decisions

Decided with Dadan on 2026-12-30. Core components (step 2) come
first; these decisions guide the JSX/state/router steps that follow.
BottomNav/Tab and basic theme tokens are implemented in v0.3.0
(function-call form; JSX compiles to the same calls later). Widget
is not implemented yet.

## Widget

Home-screen widgets are declared with the same component syntax.
The engine translates the tree to Android `RemoteViews` and updates
it from JS.

```jsx
<Widget size="2x2">
  <Stack>
    <Label text="Next prayer" />
    <Button text="Refresh" onTap={refresh} />
  </Stack>
</Widget>
```

## Theme / style management

Custom themes, not a fixed design system. Style objects read theme
tokens; switching the theme at runtime restyles every component.

```js
const theme = createTheme({
  colors: { primary: "#10B981", background: "#FFFFFF", text: "#111111" },
  spacing: { sm: 8, md: 16, lg: 24 },
});

const styles = {
  title: { color: theme.colors.text, fontSize: 24, margin: theme.spacing.md },
};

setTheme(darkTheme); // every component follows
```

## BottomNav

```jsx
<BottomNav active="home" background="#FFFFFF" color="#888888" activeColor="#10B981">
  <Tab name="home" label="Home" icon="home" page={HomePage} />
  <Tab name="quran" label="Qur'an" icon="book" page={QuranPage} badge="3" />
  <Tab name="more" label="More" icon="grid" page={MorePage} visible={true} onSelect={track} />
</BottomNav>
```

- `Tab` properties: `name`, `label`, `icon`, `page`, `badge`,
  `visible`, `onSelect`, `style`.
- `BottomNav` properties: `active`, `background`, `color`,
  `activeColor`.
- A custom `Tab` can take its own component children instead of
  `label`/`icon`:

```jsx
<Tab name="profile" page={ProfilePage}>
  <Avatar src="me.png" />
  <Label text="Me" />
</Tab>
```

## Native API

As wide as Android allows: wrapped APIs first (see
[native-api.md](native-api.md)), plus direct `android.*` access for
anything not wrapped yet.
