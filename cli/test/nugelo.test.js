"use strict";
const assert = require("node:assert");
const fs = require("fs");
const path = require("path");
const test = require("node:test");
const vm = require("vm");
const { compileJsx } = require("../src/compiler");
const { bundleProject } = require("../src/bundler");
const { encodeFrame } = require("../src/devserver");

// Load runtime.js with a stub native bridge, like the Android host.
function loadRuntime() {
  const created = [];
  const updates = [];
  const apis = [];
  let nextId = 1;
  const context = {
    console,
    nugelo: {
      toast() {},
      _create(type, props) { created.push({ type, props: JSON.parse(props) }); return nextId++; },
      _addChild() {},
      _setRoot() {},
      _update(id, props) { updates.push({ id, props: JSON.parse(props) }); },
      _on() {},
      _api(method, args) { apis.push({ method, args: JSON.parse(args) }); return '{"ok":true}'; },
      _apiOn() { return '{"ok":true}'; },
    },
  };
  vm.createContext(context);
  const runtime = fs.readFileSync(
    path.join(__dirname, "..", "..", "engine", "src", "runtime.js"), "utf8");
  vm.runInContext(runtime, context);
  return { context, created, updates, apis };
}

test("JSX compiles elements, attrs, text and expressions", () => {
  const code = compileJsx(
    'const x = <Stack gap={8}><Label text={count} />Hello<Button text="Tap" onTap={tap} /></Stack>;');
  assert.match(code, /h\(Stack, \{ gap: 8 \}/);
  assert.match(code, /h\(Label, \{ text: count \}\)/);
  assert.match(code, /Label\(\{ text: "Hello" \}\)/);
  assert.match(code, /onTap: tap/);
});

test("state/computed update bound components only", () => {
  const { context, updates } = loadRuntime();
  vm.runInContext(`
    var count = state("count", 0);
    var doubled = computed(() => count.value * 2);
    render(Page(null, Label({ text: computed(() => "n=" + doubled.value) })));
    count.value = 3;
  `, context);
  assert.ok(updates.some((u) => u.props.text === "n=6"));
});

test("named state survives bundle re-evaluation (hot reload)", () => {
  const { context } = loadRuntime();
  const bundle = `(function(){ var c = state("count", 0); c.value++; globalThis.__seen = c.value; })();`;
  vm.runInContext(bundle, context);
  vm.runInContext(bundle, context);
  assert.strictEqual(context.__seen, 2);
});

test("router: manual route wins, initial route mounts synchronously", () => {
  // Regression v0.4.0 blank screen: initial navigation was deferred
  // to a Promise microtask that QuickJS never executed. It must
  // mount during render(), with no await/microtask involved.
  const { context, created, apis } = loadRuntime();
  vm.runInContext(`
    router.files({ home: () => Label({ text: "file home" }) });
    router.add("home", () => Label({ text: "manual home" }));
    render(Page(null, RouterOutlet({ initial: "home" })));
  `, context);
  assert.ok(created.some((c) => c.props.text === "manual home"));
  assert.ok(apis.some((a) => a.method === "view.clear"));
});

test("example app bundle renders home synchronously (not blank)", () => {
  const { context, created } = loadRuntime();
  const bundle = fs.readFileSync(
    path.join(__dirname, "..", "..", "host", "android", "app", "src",
      "main", "assets", "main.js"), "utf8");
  vm.runInContext(bundle, context);
  const texts = created.map((c) => c.props.text);
  assert.ok(texts.includes("Nugelo"), "home title must mount during eval");
  assert.ok(texts.includes("Tap me"), "home button must mount during eval");
});

test("unknown initial route shows a visible error, not blank", () => {
  const { context, created } = loadRuntime();
  vm.runInContext(
    `render(Page(null, RouterOutlet({ initial: "missing" })));`, context);
  const texts = created.map((c) => String(c.props.text || ""));
  assert.ok(texts.some((t) => t.includes("Nugelo error")));
  assert.ok(texts.some((t) => t.includes("Unknown route: missing")));
});

test("setTheme restyles mounted nodes", () => {
  const { context, updates } = loadRuntime();
  vm.runInContext(`
    setTheme(createTheme({ colors: { primary: "#111111" } }));
    render(Page(null, Label({ text: "Hi", style: { color: "$primary" } })));
    setTheme(createTheme({ colors: { primary: "#222222" } }));
  `, context);
  assert.ok(updates.some((u) => u.props.color === "#222222"));
});

test("Widget sends RemoteViews payload through the bridge", () => {
  const { context, apis } = loadRuntime();
  vm.runInContext(`
    render(Widget({ size: "2x2" },
      Stack(null, Label({ text: "Next prayer" }), Label({ text: "Dzuhur 11:51" }),
        Button({ text: "Refresh" }))));
  `, context);
  const call = apis.find((a) => a.method === "widget.update");
  assert.deepStrictEqual(
    { size: call.args.size, title: call.args.title, button: call.args.button },
    { size: "2x2", title: "Next prayer", button: "Refresh" });
});

test("bundler registers pages/ as file routes and wraps an IIFE", () => {
  const dir = fs.mkdtempSync(path.join(require("os").tmpdir(), "nugelo-"));
  fs.mkdirSync(path.join(dir, "pages"));
  fs.writeFileSync(path.join(dir, "pages", "home.jsx"),
    "export default function HomePage() { return <Label text=\"Hi\" />; }");
  fs.writeFileSync(path.join(dir, "app.jsx"),
    "render(<Page><RouterOutlet initial=\"home\" /></Page>);");
  const bundle = bundleProject(dir);
  assert.match(bundle, /router\.files\(\{ "home": HomePage \}\)/);
  assert.match(bundle, /^\(function \(\) \{/);
});

test("WebSocket frame encoding for hot reload", () => {
  const small = encodeFrame("hi");
  assert.deepStrictEqual([...small.subarray(0, 2)], [0x81, 2]);
  const large = encodeFrame("x".repeat(300));
  assert.strictEqual(large[1], 126);
  assert.strictEqual(large.readUInt16BE(2), 300);
});
