# Components

Step 2 core + step 3 full component set,, all real native Android views created from JS.
JSX (step 3) will compile down to these same function calls.

```js
var title = Label({ text: "Hello", style: { fontSize: 24, fontWeight: "bold" } });

render(Page({ style: { background: "#FFFFFF" } },
  SafeArea({},
    Stack({ padding: 20, gap: 12 },
      title,
      TextField({ hint: "Your name", onChange: function (value) { storage.set("name", value); } }),
      Switch({ text: "Vibration", checked: true, onChange: function (value) { Toast(value); } }),
      Button({ text: "Tap", onTap: function () { title.setText("Tapped"); } })
    )
  )
));
```

| Component | Native Android view | Notes |
|---|---|---|
| `Page` | FrameLayout | root container |
| `Stack` | LinearLayout | `orientation: "horizontal"`, `gap` |
| `Grid` | GridLayout | `columns`, child `span` |
| `Scroll` | ScrollView + LinearLayout | vertical scrolling |
| `Absolute` | FrameLayout | child `x` / `y` in dp |
| `SafeArea` | FrameLayout | system window insets as padding |
| `Label` | TextView | `text`, `title.setText(...)` |
| `Button` | Button | `text`, `onTap` |
| `TextField` | EditText | `hint`, `value`, `onChange(value)` |
| `Switch` | Switch | `text`, `checked`, `onChange("true"/"false")` |
| `Image` | ImageView | `src`: Android drawable name |
| `Card` | LinearLayout | style it with background/cornerRadius |
| `Divider` | View | 1dp line by default |
| `Progress` | ProgressBar (horizontal) | `value`, `max`, `update({value})` |
| `Spinner` | ProgressBar | indeterminate |
| `Toast` | android.widget.Toast | `Toast("Hello")` |

Style props on every component: `color`, `background`, `fontSize`,
`fontWeight`, `margin`, `padding`, `cornerRadius`, `borderColor`,
`borderWidth`, `width`, `height` (dp). Pass them flat or under
`style: { ... }`. Update after render with `node.update({ ... })`.

## Full component set (v0.3.0)

| Component | Native Android view | Notes |
|---|---|---|
| `RichText` | TextView + spans | `spans: [{text,bold,italic,color,size}]` or `**bold**` |
| `TextArea` | EditText (multi-line) | `rows`, `hint`, `onChange(value)` |
| `Checkbox` | CheckBox | `text`, `checked`, `onChange("true"/"false")` |
| `Radio` | RadioButton | `text`, `value`, `group`, `checked`, `onChange(value)` |
| `Slider` | SeekBar | `value`, `max`, `onChange(value)` |
| `Picker` | Spinner | `items`, `selected`, `onChange(item)` |
| `DatePicker` | Button + DatePickerDialog | `onChange("YYYY-MM-DD")` |
| `Icon` | ImageView | `name` (home/book/grid/search/star/... or drawable), `size`, `color` |
| `Badge` | TextView (pill) | `text`, `background`, `color` |
| `Avatar` | ImageView/TextView (oval) | `src` drawable or `text` initials, `size` |
| `List` | ListView | `items`, `height`, `onSelect(item)` |
| `GridList` | GridView | `items`, `columns`, `height`, `onSelect(item)` |
| `Tabs` | tab bar + FrameLayout pages | `Tab` children with `page`, see below |
| `BottomNav` | bottom tab bar + pages | `active`, `background`, `color`, `activeColor` |
| `Tab` | LinearLayout | `name`, `label`, `icon`, `page`, `badge`, `visible`, `onSelect(name)`, `style`; custom children replace icon/label |
| `Header` | LinearLayout + title | `title`; children are trailing actions |
| `Sheet` | Dialog (bottom) | children are content; `sheet.update({visible:true})` |
| `Dialog` | AlertDialog | `title`, children; `dialog.update({visible:true})` |
| `Menu` | Button + PopupMenu | `text`, `items`, `onSelect(item)` |
| `Video` | VideoView + MediaController | `src` URL, `height`, `autoplay` |
| `Audio` | Button + MediaPlayer | `src` URL or default notification sound |
| `Map` | native placeholder view | `latitude`, `longitude`, `onTap`; **honest placeholder** — live maps need a provider API key, not bundled yet |
| `WebView` | android.webkit.WebView | `src`/`url` or inline `html`, `height` |
| `Canvas` | custom View (android.graphics) | `shapes: [{type:circle/rect/line/text,...}]`, `onTap` |

Theme tokens: `setTheme(createTheme({ colors: { primary: "#0B6E4F" } }))`,
then style values like `color: "$primary"` resolve from the active theme
for newly created nodes. Runtime restyle of existing nodes comes with
the state step.

Not yet: JSX compiler, `state()`/`computed()`, router, CLI, hot reload,
Widget/RemoteViews, live map provider, CSS classes.
