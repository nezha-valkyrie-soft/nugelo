package org.nezha.nugelo

import android.app.Activity
import android.os.Bundle
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val host = HostBridge(this)
        setContentView(host.root)

        val script = assets.open("main.js").bufferedReader().use { it.readText() }
        val result = NugeloEngine.eval(host, script)
        if (result != "ok") {
            Toast.makeText(this, result, Toast.LENGTH_LONG).show()
        }
    }
}
