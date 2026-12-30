"use strict";
// Bundle a Nugelo project: pages/*.jsx become file-based routes,
// app.jsx is the entry. The bundle is wrapped in an IIFE so hot reload
// can re-evaluate it in the same engine without redeclaration errors;
// named state() values survive in the runtime store.
const fs = require("fs");
const path = require("path");
const { compileJsx } = require("./compiler");

function pageName(file) {
  return path.basename(file).replace(/\.jsx?$/, "");
}

function stripModuleSyntax(source, fallbackName) {
  let name = fallbackName;
  let code = source
    .replace(/^\s*import[\s\S]*?;\s*$/gm, "")
    .replace(/export\s+default\s+function\s+([A-Za-z_$][\w$]*)/, (m, fn) => {
      name = fn;
      return `function ${fn}`;
    })
    .replace(/export\s+default\s+([A-Za-z_$][\w$]*)\s*;?/, (m, fn) => {
      name = fn;
      return "";
    })
    .replace(/export\s+(function|const|let|var)/g, "$1");
  return { code, name };
}

function bundleProject(projectDir) {
  const pagesDir = path.join(projectDir, "pages");
  const parts = [];
  const routes = [];
  if (fs.existsSync(pagesDir)) {
    for (const file of fs.readdirSync(pagesDir).filter((f) => /\.jsx?$/.test(f)).sort()) {
      const source = fs.readFileSync(path.join(pagesDir, file), "utf8");
      const { code, name } = stripModuleSyntax(source, pageName(file));
      parts.push(compileJsx(code));
      routes.push(`${JSON.stringify(pageName(file))}: ${name}`);
    }
  }
  if (routes.length) parts.push(`router.files({ ${routes.join(", ")} });`);
  const appFile = ["app.jsx", "app.js", "main.jsx", "main.js"]
    .map((f) => path.join(projectDir, f))
    .find((f) => fs.existsSync(f));
  if (!appFile) throw new Error("No app.jsx entry found in " + projectDir);
  const app = stripModuleSyntax(fs.readFileSync(appFile, "utf8"), "App");
  parts.push(compileJsx(app.code));
  return `(function () {\n"use strict";\n${parts.join("\n")}\n})();\n`;
}

module.exports = { bundleProject, stripModuleSyntax, pageName };
