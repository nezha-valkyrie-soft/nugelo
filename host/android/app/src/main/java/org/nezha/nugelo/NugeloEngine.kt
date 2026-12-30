package org.nezha.nugelo

/** Jembatan ke engine Rust + QuickJS (libnugelo_engine.so). */
object NugeloEngine {
    init {
        System.loadLibrary("nugelo_engine")
    }

    /** Jalankan script JS; kembalikan "ok" atau pesan error. */
    external fun eval(host: HostBridge, script: String): String

    /** Klik Button native -> callback JS dengan id ini. */
    external fun dispatch(id: Int)
}
