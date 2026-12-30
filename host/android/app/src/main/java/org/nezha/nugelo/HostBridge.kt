package org.nezha.nugelo

import android.app.Activity
import android.util.Log
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Sisi native yang dipanggil JS lewat bridge.
 * Semua view di sini native asli Android, bukan WebView.
 */
class HostBridge(private val activity: Activity) {
    val root: LinearLayout = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(48, 48, 48, 48)
    }

    private val label: TextView = TextView(activity).apply {
        textSize = 24f
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
    }

    init {
        root.addView(label)
    }

    /** nugelo.toast("...") -> android.widget.Toast asli */
    fun toast(message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }

    /** nugelo.label("...") -> TextView native */
    fun setLabel(text: String) {
        label.text = text
    }

    /** nugelo.button("...", cb) -> Button native; klik memanggil callback JS */
    fun addButton(text: String, id: Int) {
        val button = Button(activity).apply {
            this.text = text
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            setOnClickListener { NugeloEngine.dispatch(id) }
        }
        root.addView(button)
    }

    /** console.log("...") -> Logcat */
    fun log(message: String) {
        Log.i("NugeloJS", message)
    }
}
