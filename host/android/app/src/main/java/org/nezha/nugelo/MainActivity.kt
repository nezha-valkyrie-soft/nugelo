package org.nezha.nugelo

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var host: HostBridge
    private var devClient: DevClient? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        host = HostBridge(this)
        setContentView(host.root)

        val script = assets.open("main.js").bufferedReader().use { it.readText() }
        val result = NugeloEngine.eval(host, script)
        if (result != "ok") {
            Toast.makeText(this, result, Toast.LENGTH_LONG).show()
        }
        if (BuildConfig.DEBUG) {
            devClient =
                DevClient { bundle ->
                    runOnUiThread {
                        val reload = NugeloEngine.eval(host, bundle)
                        val message = if (reload == "ok") "Hot reload" else reload
                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                    }
                }
            devClient?.start()
        }
    }

    override fun onDestroy() {
        devClient?.stop()
        super.onDestroy()
    }

    @Deprecated("Host forwards camera/gallery results to the native API")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        super.onActivityResult(requestCode, resultCode, data)
        host.nativeApi.onActivityResult(requestCode, resultCode, data)
    }
}
