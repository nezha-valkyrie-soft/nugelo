// Nugelo JS runtime: core components (step 2).
// Components are plain functions returning node descriptors; render()
// walks the tree and creates real native views through the bridge.
// JSX/state/router arrive in later steps; this API is what JSX will
// compile down to.

function node(type, props, children) {
  var handlers = {};
  var clean = {};
  props = props || {};
  Object.keys(props).forEach(function (key) {
    if (key.indexOf("on") === 0 && typeof props[key] === "function") {
      handlers[key.slice(2).toLowerCase()] = props[key];
    } else if (key === "style" && typeof props[key] === "object") {
      Object.keys(props[key]).forEach(function (styleKey) {
        clean[styleKey] = props[key][styleKey];
      });
    } else {
      clean[key] = props[key];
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
  return {
    type: type,
    props: clean,
    handlers: handlers,
    children: flat,
    id: 0,
    // Update native props after render, e.g. label.update({ text: "Hi" }).
    update: function (next) {
      Object.keys(next || {}).forEach(function (key) { clean[key] = next[key]; });
      if (this.id) nugelo._update(this.id, JSON.stringify(clean));
    },
    setText: function (text) { this.update({ text: String(text) }); },
  };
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

function Toast(message) {
  nugelo.toast(String(message));
}

function mount(current, parentId) {
  current.id = nugelo._create(current.type, JSON.stringify(current.props));
  Object.keys(current.handlers).forEach(function (event) {
    nugelo._on(current.id, event, current.handlers[event]);
  });
  if (parentId) nugelo._addChild(parentId, current.id);
  current.children.forEach(function (child) { mount(child, current.id); });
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
