# Core components

Step 2 components, all real native Android views created from JS.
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

Not yet: RichText, TextArea, Checkbox, Radio, Slider, Picker,
DatePicker, Icon, Badge, Avatar, List, GridList, Tabs, BottomNav,
Header, Sheet, Dialog, Menu, Video, Audio, Map, WebView, Canvas.
