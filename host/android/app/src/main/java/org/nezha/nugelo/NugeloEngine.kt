package org.nezha.nugelo

/** Bridge to the Rust + QuickJS engine (libnugelo_engine.so). */
object NugeloEngine {
    init {
        System.loadLibrary("nugelo_engine")
    }

    /** Run a JS script; return "ok" or an error message. */
    external fun eval(
        host: HostBridge,
        script: String,
    ): String

    /** Native Button click -> JS callback with this id. */
    external fun dispatch(id: Int)
}
