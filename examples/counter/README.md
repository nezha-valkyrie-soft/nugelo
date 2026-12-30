# Contoh: counter

Target contoh pertama setelah langkah 1–3 roadmap:

```jsx
import { state } from "nugelo"

export default function App() {
  const hitung = state(0)
  return (
    <Page>
      <Stack>
        <Label text={hitung} />
        <Button text="Tambah" onTap={() => hitung.value++} />
      </Stack>
    </Page>
  )
}
```
