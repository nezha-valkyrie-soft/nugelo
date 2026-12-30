// Nugelo JS runtime: components, reactive state, router, theme, widget.
// Components are plain functions returning node descriptors; render()
// walks the tree and creates real native views through the bridge.
// JSX compiles down to h() calls into this same API.

var mountedNodes = [];

function resolveThemeValue(value) {
  if (typeof value === "string" && value.charAt(0) === "$" && currentTheme) {
    var token = value.slice(1);
    if (currentTheme.colors && currentTheme.colors[token]) return currentTheme.colors[token];
    if (currentTheme.spacing && currentTheme.spacing[token] !== undefined) {
      return currentTheme.spacing[token];
    }
  }
  return value;
}

function resolveProps(raw) {
  var clean = {};
  Object.keys(raw).forEach(function (key) {
    var value = raw[key];
    if (value && value._isSignal) value = value.value;
    clean[key] = resolveThemeValue(value);
  });
  return clean;
}

function node(type, props, children) {
  var handlers = {};
  var raw = {};
  var bindings = [];
  props = props || {};
  Object.keys(props).forEach(function (key) {
    var value = props[key];
    if (key.indexOf("on") === 0 && typeof value === "function") {
      handlers[key.slice(2).toLowerCase()] = value;
    } else if (key === "style" && typeof value === "object" && value !== null) {
      Object.keys(value).forEach(function (styleKey) {
        raw[styleKey] = value[styleKey];
        if (value[styleKey] && value[styleKey]._isSignal) bindings.push(styleKey);
      });
    } else {
      raw[key] = value;
      if (value && value._isSignal) bindings.push(key);
    }
  });
  var flat = [];
  (children || []).forEach(function (child) {
    if (Array.isArray(child)) {
      child.forEach(function (c) { if (c) flat.push(c); });
    } else if (child) {
      flat.push(child);
    }
  });
  var self = {
    type: type,
    raw: raw,
    props: resolveProps(raw),
    handlers: handlers,
    bindings: bindings,
    children: flat,
    id: 0,
    // Update native props after render, e.g. label.update({ text: "Hi" }).
    update: function (next) {
      Object.keys(next || {}).forEach(function (key) { raw[key] = next[key]; });
      self.props = resolveProps(raw);
      if (self.id) nugelo._update(self.id, JSON.stringify(self.props));
    },
    setText: function (text) { self.update({ text: String(text) }); },
  };
  return self;
}

function component(type) {
  return function (props) {
    var children = Array.prototype.slice.call(arguments, 1);
    // Allow Label("Hello") as a shortcut for Label({ text: "Hello" }).
    if (typeof props === "string") props = { text: props };
    return node(type, props, children);
  };
}

var Page = component("Page");
var Stack = component("Stack");
var Grid = component("Grid");
var Scroll = component("Scroll");
var Absolute = component("Absolute");
var SafeArea = component("SafeArea");
var Label = component("Label");
var Button = component("Button");
var TextField = component("TextField");
var Switch = component("Switch");
var Image = component("Image");
var Card = component("Card");
var Divider = component("Divider");
var Progress = component("Progress");
var Spinner = component("Spinner");
var RichText = component("RichText");
var TextArea = component("TextArea");
var Checkbox = component("Checkbox");
var Radio = component("Radio");
var Slider = component("Slider");
var Picker = component("Picker");
var DatePicker = component("DatePicker");
var Icon = component("Icon");
var Badge = component("Badge");
var Avatar = component("Avatar");
var List = component("List");
var GridList = component("GridList");
var Header = component("Header");
var Sheet = component("Sheet");
var Dialog = component("Dialog");
var Menu = component("Menu");
var Video = component("Video");
var Audio = component("Audio");
var Map = component("Map");
var WebView = component("WebView");
var Canvas = component("Canvas");

// Tab carries a page node; BottomNav/Tabs lift pages beside the tabs so
// the native host can switch content. Custom Tab children are kept.
function Tab(props) {
  var children = Array.prototype.slice.call(arguments, 1);
  props = props || {};
  var page = props.page || null;
  var clean = {};
  Object.keys(props).forEach(function (key) { if (key !== "page") clean[key] = props[key]; });
  if (children.length) clean._custom = true;
  var tab = node("Tab", clean, children);
  tab.page = page;
  return tab;
}

function tabHost(type) {
  return function (props) {
    var tabs = Array.prototype.slice.call(arguments, 1);
    var children = [];
    var pages = [];
    tabs.forEach(function (tab) {
      if (!tab) return;
      children.push(tab);
      if (tab.page) {
        tab.page.props._tabPage = tab.props.name || "";
        pages.push(tab.page);
      }
    });
    return node(type, props || {}, children.concat(pages));
  };
}
var Tabs = tabHost("Tabs");
var BottomNav = tabHost("BottomNav");

// Theme tokens: style values like "$primary" resolve from the active
// theme. setTheme restyles every mounted node, not only new ones.
var currentTheme = null;
function createTheme(tokens) { return tokens || {}; }
function setTheme(theme) {
  currentTheme = theme;
  mountedNodes.slice().forEach(function (mounted) {
    if (mounted.id) mounted.update({});
  });
}

function Toast(message) {
  nugelo.toast(String(message));
}

function mount(current, parentId) {
  current.props = resolveProps(current.raw);
  current.id = nugelo._create(current.type, JSON.stringify(current.props));
  mountedNodes.push(current);
  Object.keys(current.handlers).forEach(function (event) {
    nugelo._on(current.id, event, current.handlers[event]);
  });
  current.bindings.forEach(function (key) {
    effect(function () {
      var value = current.raw[key];
      if (value && value._isSignal) value.value; // track dependency
      current.props = resolveProps(current.raw);
      if (current.id) nugelo._update(current.id, JSON.stringify(current.props));
    });
  });
  if (parentId) nugelo._addChild(parentId, current.id);
  current.children.forEach(function (child) { mount(child, current.id); });
  // RouterOutlet initial route: navigate synchronously now that the
  // outlet has a native id. This used to be deferred to a Promise
  // microtask, which QuickJS never ran (no job drain), so the first
  // page never mounted and the app showed a blank screen.
  if (current._initialRoute) {
    var initial = current._initialRoute;
    current._initialRoute = null;
    try {
      navigate(initial);
    } catch (error) {
      showError(error);
    }
  }
  return current.id;
}

function render(root) {
  nugelo._setRoot(mount(root, 0));
}

// Native APIs: wrapped cleanly, JSON in/out, real Android underneath.
function api(method, args) {
  return JSON.parse(nugelo._api(method, JSON.stringify(args || {})));
}
function apiOn(method, args, callback) {
  return JSON.parse(nugelo._apiOn(method, JSON.stringify(args || {}), function (payload) {
    var parsed = payload;
    try { parsed = JSON.parse(payload); } catch (e) { /* plain payload */ }
    callback(parsed);
  }));
}

var vibrate = function (ms) { return api("vibrate", { ms: ms || 200 }); };
var clipboard = {
  set: function (text) { return api("clipboard.set", { text: String(text) }); },
  get: function () { return api("clipboard.get").text || ""; },
};
var share = function (title, text) { return api("share", { title: title, text: text }); };
var storage = {
  set: function (key, value) { return api("storage.set", { key: key, value: String(value) }); },
  get: function (key) { return api("storage.get", { key: key }).value || ""; },
  remove: function (key) { return api("storage.remove", { key: key }); },
};
var file = {
  write: function (name, text) { return api("file.write", { name: name, text: String(text) }); },
  read: function (name) { return api("file.read", { name: name }); },
  list: function () { return api("file.list"); },
  remove: function (name) { return api("file.delete", { name: name }); },
};
var device = { info: function () { return api("device.info"); } };
var battery = function () { return api("battery"); };
var network = function () { return api("network"); };
var notify = function (title, text) { return api("notification", { title: title, text: text }); };
var permission = {
  check: function (name) { return api("permission.check", { name: name }).granted === true; },
  request: function (name) { return api("permission.request", { name: name }); },
};
var location = { last: function () { return api("location.last"); } };
var camera = { open: function (cb) { return apiOn("camera", {}, cb); } };
var gallery = { open: function (cb) { return apiOn("gallery", {}, cb); } };
var bluetooth = function () { return api("bluetooth"); };
var nfc = function () { return api("nfc"); };
var biometric = function () { return api("biometric"); };
var contacts = function (limit) { return api("contacts", { limit: limit || 20 }); };
var audio = { beep: function (ms) { return api("audio.beep", { ms: ms || 200 }); } };
var sensors = {
  list: function () { return api("sensors.list"); },
  on: function (name, cb) { return apiOn("sensors.on", { sensor: name }, cb); },
};
// Direct android.* escape hatch (static methods via reflection).
var androidCall = function (className, method) {
  return api("android.call", { class: className, method: method });
};

// Reactive state: signals with dependency tracking. Named state lives in
// a store on globalThis, so hot reload (re-evaluating the bundle in the
// same engine) keeps values instead of resetting them.
var activeEffect = null;
var stateStore = globalThis.__nugeloStateStore || (globalThis.__nugeloStateStore = {});

function track(signal) {
  if (activeEffect) {
    signal._subscribers.add(activeEffect);
    activeEffect._deps.add(signal);
  }
}

function notifySignal(signal) {
  Array.from(signal._subscribers).forEach(function (run) { run(); });
}

function state(nameOrInitial, maybeInitial) {
  var named = typeof nameOrInitial === "string";
  if (named && stateStore[nameOrInitial]) return stateStore[nameOrInitial];
  var signal = {
    _isSignal: true,
    _value: named ? maybeInitial : nameOrInitial,
    _subscribers: new Set(),
  };
  Object.defineProperty(signal, "value", {
    get: function () { track(signal); return signal._value; },
    set: function (next) {
      if (signal._value === next) return;
      signal._value = next;
      notifySignal(signal);
    },
  });
  if (named) stateStore[nameOrInitial] = signal;
  return signal;
}

function computed(fn) {
  var signal = { _isSignal: true, _value: undefined, _subscribers: new Set(), _dirty: true };
  var runner = function () {
    signal._dirty = true;
    notifySignal(signal);
  };
  runner._deps = new Set();
  Object.defineProperty(signal, "value", {
    get: function () {
      track(signal);
      if (signal._dirty) {
        runner._deps.forEach(function (dep) { dep._subscribers.delete(runner); });
        runner._deps.clear();
        var previous = activeEffect;
        activeEffect = runner;
        try { signal._value = fn(); } finally { activeEffect = previous; }
        signal._dirty = false;
      }
      return signal._value;
    },
  });
  return signal;
}

function effect(fn) {
  var runner = function () {
    runner._deps.forEach(function (dep) { dep._subscribers.delete(runner); });
    runner._deps.clear();
    var previous = activeEffect;
    activeEffect = runner;
    try { fn(); } finally { activeEffect = previous; }
  };
  runner._deps = new Set();
  runner();
  return runner;
}

// Router: file-based pages (registered by the bundler from pages/) plus
// manual routes. Manual routes win over file routes with the same name.
var fileRoutes = {};
var manualRoutes = {};
var routerOutlet = null;
var routeHistory = [];
var currentRoute = state("nugelo.route", "");

function navigate(name, params) {
  var page = manualRoutes[name] || fileRoutes[name];
  if (!page) throw new Error("Unknown route: " + name);
  if (!routerOutlet || !routerOutlet.id) throw new Error("No RouterOutlet mounted");
  routeHistory.push(name);
  currentRoute.value = name;
  api("view.clear", { id: routerOutlet.id });
  mount(page(params || {}), routerOutlet.id);
  return name;
}

function back() {
  if (routeHistory.length < 2) return false;
  routeHistory.pop();
  var name = routeHistory.pop();
  navigate(name);
  return true;
}

var router = {
  add: function (name, page) { manualRoutes[name] = page; },
  files: function (pages) {
    Object.keys(pages || {}).forEach(function (name) { fileRoutes[name] = pages[name]; });
  },
  navigate: navigate,
  back: back,
  current: currentRoute,
};

function RouterOutlet(props) {
  var outlet = node("Stack", props || {}, []);
  routerOutlet = outlet;
  // mount() navigates to this route synchronously once the outlet
  // has a native id; never defer first render to a microtask.
  outlet._initialRoute = (props && props.initial) || null;
  return outlet;
}

// QuickJS has no timers in this host yet; run on next microtask.
// The engine drains pending jobs after eval/dispatch, and errors
// are shown on screen instead of becoming a silent blank page.
function setTimeoutSafe(fn) {
  Promise.resolve().then(fn).catch(showError);
}

// Visible error surface: a JS failure must never be a blank screen.
var errorShown = false;
function showError(error) {
  var message = String((error && error.stack) || error);
  try { console.log("Nugelo error: " + message); } catch (ignored) {}
  if (errorShown) return;
  errorShown = true;
  try {
    render(node("Stack", { style: { padding: 20, background: "#1F1113" } }, [
      node("Label", {
        text: "Nugelo error",
        style: { fontSize: 24, fontWeight: "bold", color: "#FCA5A5" },
      }, []),
      node("Label", { text: message, style: { color: "#FFFFFF" } }, []),
    ]));
  } catch (ignored) {
    try { Toast("Nugelo error: " + message); } catch (alsoIgnored) {}
  }
}

// Widget: same component syntax, translated to Android RemoteViews.
// Label texts become widget title/body, first Button becomes its action.
function Widget(props) {
  var children = Array.prototype.slice.call(arguments, 1);
  var texts = [];
  var button = "";
  (function walk(items) {
    items.forEach(function (item) {
      if (!item || typeof item !== "object") return;
      if (item.type === "Label" && item.props.text) texts.push(String(item.props.text));
      if (item.type === "Button" && item.props.text && !button) button = String(item.props.text);
      walk(item.children || []);
    });
  })(children);
  api("widget.update", {
    size: (props && props.size) || "2x2",
    title: texts[0] || "Nugelo",
    text: texts.slice(1).join("\n"),
    button: button,
  });
  return node("Stack", {}, children);
}

// JSX compiles to h(): string types resolve to components, functions
// are user components receiving (props, ...children).
var componentTypes = {
  Page: Page, Stack: Stack, Grid: Grid, Scroll: Scroll, Absolute: Absolute,
  SafeArea: SafeArea, Label: Label, Button: Button, TextField: TextField,
  Switch: Switch, Image: Image, Card: Card, Divider: Divider,
  Progress: Progress, Spinner: Spinner, RichText: RichText,
  TextArea: TextArea, Checkbox: Checkbox, Radio: Radio, Slider: Slider,
  Picker: Picker, DatePicker: DatePicker, Icon: Icon, Badge: Badge,
  Avatar: Avatar, List: List, GridList: GridList, Header: Header,
  Sheet: Sheet, Dialog: Dialog, Menu: Menu, Video: Video, Audio: Audio,
  Map: Map, WebView: WebView, Canvas: Canvas, Tab: Tab, Tabs: Tabs,
  BottomNav: BottomNav, Widget: Widget, RouterOutlet: RouterOutlet,
};

function h(type, props) {
  var children = Array.prototype.slice.call(arguments, 2);
  var fn = typeof type === "function" ? type : componentTypes[type];
  if (!fn) throw new Error("Unknown component: " + type);
  return fn.apply(null, [props || {}].concat(children));
}
