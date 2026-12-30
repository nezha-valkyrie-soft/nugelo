"use strict";
// Hot-reload dev server: watches the project, rebundles on save and
// pushes the new bundle to the app over WebSocket. The app re-evaluates
// it in the same engine, so named state() values are preserved.
const crypto = require("crypto");
const fs = require("fs");
const http = require("http");
const { bundleProject } = require("./bundler");

function encodeFrame(text) {
  const payload = Buffer.from(text, "utf8");
  let header;
  if (payload.length < 126) {
    header = Buffer.from([0x81, payload.length]);
  } else if (payload.length < 65536) {
    header = Buffer.alloc(4);
    header[0] = 0x81;
    header[1] = 126;
    header.writeUInt16BE(payload.length, 2);
  } else {
    header = Buffer.alloc(10);
    header[0] = 0x81;
    header[1] = 127;
    header.writeBigUInt64BE(BigInt(payload.length), 2);
  }
  return Buffer.concat([header, payload]);
}

function startDevServer(projectDir, port, onEvent) {
  const clients = new Set();
  const server = http.createServer((req, res) => {
    res.writeHead(200, { "Content-Type": "text/plain" });
    res.end("Nugelo dev server\n");
  });
  server.on("upgrade", (req, socket) => {
    const key = req.headers["sec-websocket-key"];
    if (!key) return socket.destroy();
    const accept = crypto
      .createHash("sha1")
      .update(key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11")
      .digest("base64");
    socket.write(
      "HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\n" +
        `Connection: Upgrade\r\nSec-WebSocket-Accept: ${accept}\r\n\r\n`
    );
    clients.add(socket);
    socket.on("close", () => clients.delete(socket));
    socket.on("error", () => clients.delete(socket));
    onEvent("connected");
    send(socket, projectDir, onEvent);
  });

  let timer = null;
  const watcher = fs.watch(projectDir, { recursive: true }, (event, file) => {
    if (!file || !/\.jsx?$/.test(file)) return;
    clearTimeout(timer);
    timer = setTimeout(() => {
      clients.forEach((socket) => send(socket, projectDir, onEvent));
      onEvent("reload", file);
    }, 80);
  });

  return new Promise((resolve) => {
    server.listen(port, () => resolve({ server, watcher, clients, port }));
  });
}

function send(socket, projectDir, onEvent) {
  try {
    const bundle = bundleProject(projectDir);
    socket.write(encodeFrame(JSON.stringify({ type: "reload", bundle })));
  } catch (error) {
    onEvent("error", error.message);
    socket.write(encodeFrame(JSON.stringify({ type: "error", message: error.message })));
  }
}

module.exports = { startDevServer, encodeFrame };
