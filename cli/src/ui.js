"use strict";
// CLI look decided with Dadan: ◆ Nugelo, checklist, device status.
const green = (s) => `\x1b[32m${s}\x1b[0m`;
const dim = (s) => `\x1b[2m${s}\x1b[0m`;
const bold = (s) => `\x1b[1m${s}\x1b[0m`;

function banner(version) {
  console.log(`\n${green("◆")} ${bold("Nugelo")} ${dim(version)}\n`);
}
function ok(message) {
  console.log(`  ${green("✓")} ${message}`);
}
function fail(message) {
  console.log(`  \x1b[31m✗\x1b[0m ${message}`);
}
function next(message) {
  console.log(`  ${dim("→")} ${message}`);
}
function status(rows) {
  for (const [label, value] of rows) {
    console.log(`  ${label.padEnd(12)}${value}`);
  }
}
module.exports = { banner, ok, fail, next, status, green, dim, bold };
