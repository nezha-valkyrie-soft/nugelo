package org.nezha.nugelo

import android.util.Base64
import android.util.Log
import org.json.JSONObject
import java.io.BufferedInputStream
import java.net.Socket
import kotlin.concurrent.thread

/**
 * Hot-reload client: connects to the CLI dev server over WebSocket
 * (adb reverse tcp:8765), receives new bundles and re-evaluates them in
 * the same engine, so named state() values survive. Debug builds only.
 */
class DevClient(
    private val onBundle: (String) -> Unit,
) {
    @Volatile private var running = true

    fun start() {
        thread(name = "nugelo-dev", isDaemon = true) {
            while (running) {
                try {
                    connectOnce()
                } catch (e: Exception) {
                    Log.i("NugeloDev", "dev server unreachable: ${e.message}")
                }
                Thread.sleep(RETRY_MS)
            }
        }
    }

    fun stop() {
        running = false
    }

    private fun connectOnce() {
        Socket(HOST, PORT).use { socket ->
            val input = BufferedInputStream(socket.getInputStream())
            val key = Base64.encodeToString(ByteArray(16) { it.toByte() }, Base64.NO_WRAP)
            socket.getOutputStream().write(
                (
                    "GET / HTTP/1.1\r\nHost: $HOST:$PORT\r\nUpgrade: websocket\r\n" +
                        "Connection: Upgrade\r\nSec-WebSocket-Key: $key\r\n" +
                        "Sec-WebSocket-Version: 13\r\n\r\n"
                    ).toByteArray(),
            )
            readHeaders(input)
            Log.i("NugeloDev", "connected to dev server")
            while (running) {
                val message = readFrame(input) ?: return
                val json = JSONObject(message)
                if (json.optString("type") == "reload") onBundle(json.getString("bundle"))
            }
        }
    }

    private fun readHeaders(input: BufferedInputStream) {
        val buffer = StringBuilder()
        while (!buffer.endsWith("\r\n\r\n")) {
            val byte = input.read()
            if (byte == -1) error("dev server closed during handshake")
            buffer.append(byte.toChar())
        }
        check(buffer.contains("101")) { "websocket upgrade refused" }
    }

    /** Read one (possibly fragmented) text frame; null when closed. */
    private fun readFrame(input: BufferedInputStream): String? {
        val payload = StringBuilder()
        while (true) {
            val first = input.read()
            if (first == -1) return null
            val fin = first and 0x80 != 0
            val opcode = first and 0x0F
            val second = input.read()
            if (second == -1) return null
            var length = (second and 0x7F).toLong()
            if (length == 126L) length = readLong(input, 2)
            if (length == 127L) length = readLong(input, 8)
            val masked = second and 0x80 != 0
            val mask = if (masked) readBytes(input, 4) else null
            val bytes = readBytes(input, length.toInt())
            if (mask != null) {
                for (i in bytes.indices) bytes[i] = (bytes[i].toInt() xor mask[i % 4].toInt()).toByte()
            }
            if (opcode == 8) return null
            if (opcode == 1 || opcode == 0) payload.append(String(bytes, Charsets.UTF_8))
            if (fin) return payload.toString()
        }
    }

    private fun readLong(
        input: BufferedInputStream,
        count: Int,
    ): Long {
        var value = 0L
        repeat(count) { value = (value shl 8) or input.read().toLong() }
        return value
    }

    private fun readBytes(
        input: BufferedInputStream,
        count: Int,
    ): ByteArray {
        val bytes = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val read = input.read(bytes, offset, count - offset)
            if (read == -1) error("dev server closed mid-frame")
            offset += read
        }
        return bytes
    }

    companion object {
        private const val HOST = "127.0.0.1"
        private const val PORT = 8765
        private const val RETRY_MS = 3000L
    }
}
