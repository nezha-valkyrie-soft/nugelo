package org.nezha.nugelo

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.widget.ScrollView
import android.widget.TextView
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
            showError(result)
        }
        if (BuildConfig.DEBUG) {
            devClient =
                DevClient { bundle ->
                    runOnUiThread {
                        val reload = NugeloEngine.eval(host, bundle)
                        if (reload == "ok") {
                            Toast.makeText(this, "Hot reload", Toast.LENGTH_SHORT).show()
                        } else {
                            showError(reload)
                        }
                    }
                }
            devClient?.start()
        }
    }

    /**
     * A JS failure must be visible on screen, never a silent blank
     * page (v0.4.0 shipped exactly that failure mode).
     */
    private fun showError(message: String) {
        Log.e("NugeloJS", message)
        val text =
            TextView(this).apply {
                text = "Nugelo error\n\n$message"
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.rgb(31, 17, 19))
                textSize = 16f
                val pad = (20 * resources.displayMetrics.density).toInt()
                setPadding(pad, pad, pad, pad)
            }
        setContentView(ScrollView(this).apply { addView(text) })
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
