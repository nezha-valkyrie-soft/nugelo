package org.nezha.nugelo

import android.app.Activity
import android.util.Log
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Native side called by JS through the bridge.
 * Every view here is a real native Android view, not a WebView.
 */
class HostBridge(
    private val activity: Activity,
) {
    val root: LinearLayout =
        LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

    private val label: TextView =
        TextView(activity).apply {
            textSize = 24f
            layoutParams =
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
        }

    init {
        root.addView(label)
    }

    /** nugelo.toast("...") -> real android.widget.Toast */
    fun toast(message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }

    /** nugelo.label("...") -> native TextView */
    fun setLabel(text: String) {
        label.text = text
    }

    /** nugelo.button("...", cb) -> native Button; clicks call the JS callback */
    fun addButton(
        text: String,
        id: Int,
    ) {
        val button =
            Button(activity).apply {
                this.text = text
                layoutParams =
                    LinearLayout.LayoutParams(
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
