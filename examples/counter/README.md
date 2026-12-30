# Example: counter

Target first example after roadmap steps 1–3:

```jsx
import { state } from "nugelo"

export default function App() {
  const count = state(0)
  return (
    <Page>
      <Stack>
        <Label text={count} />
        <Button text="Increment" onTap={() => count.value++} />
      </Stack>
    </Page>
  )
}
```
