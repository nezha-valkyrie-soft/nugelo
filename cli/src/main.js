#!/usr/bin/env node
"use strict";
// nugelo new | run android | build android | add | doctor | dev | compile
const { execFileSync, spawnSync } = require("child_process");
const fs = require("fs");
const path = require("path");
const { bundleProject } = require("./bundler");
const { compileJsx } = require("./compiler");
const { startDevServer } = require("./devserver");
const ui = require("./ui");

const VERSION = "0.4.0";
const PORT = 8765;

function has(command) {
  return spawnSync(command, ["--version"], { stdio: "ignore" }).status === 0 ||
    spawnSync("which", [command], { stdio: "ignore" }).status === 0;
}

function adbDevice() {
  if (!has("adb")) return null;
  const out = spawnSync("adb", ["devices"], { encoding: "utf8" }).stdout || "";
  const line = out.split("\n").find((l) => /\tdevice$/.test(l.trim()));
  return line ? line.split("\t")[0] : null;
}

function copyTemplate(from, to, name) {
  fs.mkdirSync(to, { recursive: true });
  for (const entry of fs.readdirSync(from, { withFileTypes: true })) {
    const src = path.join(from, entry.name);
    const dst = path.join(to, entry.name);
    if (entry.isDirectory()) copyTemplate(src, dst, name);
    else fs.writeFileSync(dst, fs.readFileSync(src, "utf8").replaceAll("{{name}}", name));
  }
}

async function main(argv) {
  const [command, arg] = argv;
  ui.banner(VERSION);
  switch (command) {
    case "new": {
      if (!arg) throw new Error("Usage: nugelo new project-name");
      const target = path.resolve(arg);
      if (fs.existsSync(target)) throw new Error(`${arg} already exists`);
      copyTemplate(path.join(__dirname, "..", "template"), target, path.basename(arg));
      ui.ok("Project created");
      ui.ok("Template ready");
      ui.next(`cd ${arg} && nugelo run android`);
      break;
    }
    case "run": {
      if (arg !== "android") throw new Error("Only `nugelo run android` for now (iOS host later)");
      const project = process.cwd();
      const bundle = bundleProject(project);
      fs.mkdirSync(path.join(project, "build"), { recursive: true });
      fs.writeFileSync(path.join(project, "build", "main.js"), bundle);
      ui.ok("Bundle built");
      const device = adbDevice();
      if (device) {
        spawnSync("adb", ["reverse", `tcp:${PORT}`, `tcp:${PORT}`]);
        ui.ok(`Device ${device}, adb reverse tcp:${PORT}`);
      } else {
        ui.fail("No adb device; start the server anyway, connect the app manually");
      }
      console.log(`\n${ui.green("◆")} ${ui.bold("Nugelo Dev")}`);
      ui.status([
        ["Device", device || "none"],
        ["App", path.basename(project)],
        ["Status", `${ui.green("●")} Waiting for app`],
      ]);
      console.log("  Hot reload active — save a file, the UI updates, state is kept");
      console.log(`  ${ui.dim("q quit · r reload · d device")}\n`);
      await startDevServer(project, PORT, (event, detail) => {
        if (event === "connected") ui.ok("App connected, bundle sent");
        if (event === "reload") ui.ok(`Reloaded (${detail})`);
        if (event === "error") ui.fail(detail);
      });
      break;
    }
    case "build": {
      if (arg !== "android") throw new Error("Only `nugelo build android` for now");
      const project = process.cwd();
      fs.mkdirSync(path.join(project, "build"), { recursive: true });
      fs.writeFileSync(path.join(project, "build", "main.js"), bundleProject(project));
      ui.ok("Bundle built: build/main.js");
      const host = path.join(project, "android");
      if (fs.existsSync(host) && has("gradle")) {
        execFileSync("gradle", ["assembleDebug"], { cwd: host, stdio: "inherit" });
        ui.ok("APK built");
      } else {
        ui.next("No android/ host + gradle here; bundle only. Copy build/main.js into the host assets.");
      }
      break;
    }
    case "add": {
      if (!arg) throw new Error("Usage: nugelo add plugin-name");
      const dir = path.join(process.cwd(), "plugins", arg);
      fs.mkdirSync(dir, { recursive: true });
      fs.writeFileSync(path.join(dir, "index.js"),
        `// Nugelo plugin: ${arg}\n// Register native code in android/ and expose a JS API here.\n`);
      const configFile = path.join(process.cwd(), "nugelo.json");
      const config = fs.existsSync(configFile) ? JSON.parse(fs.readFileSync(configFile, "utf8")) : {};
      config.plugins = [...new Set([...(config.plugins || []), arg])];
      fs.writeFileSync(configFile, JSON.stringify(config, null, 2) + "\n");
      ui.ok(`Plugin ${arg} added`);
      break;
    }
    case "doctor": {
      ui.status([
        ["Node", process.version],
        ["adb", has("adb") ? "found" : "missing"],
        ["Device", adbDevice() || "none"],
        ["Java", has("java") ? "found" : "missing"],
        ["Gradle", has("gradle") ? "found" : "missing (CI builds the APK)"],
      ]);
      break;
    }
    case "compile": {
      const source = fs.readFileSync(path.resolve(arg), "utf8");
      process.stdout.write(compileJsx(source));
      break;
    }
    default:
      console.log("Usage: nugelo new <name> | run android | build android | add <plugin> | doctor");
  }
}

if (require.main === module) {
  main(process.argv.slice(2)).catch((error) => {
    ui.fail(error.message);
    process.exit(1);
  });
}
module.exports = { main };
