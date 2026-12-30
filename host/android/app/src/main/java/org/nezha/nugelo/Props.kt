package org.nezha.nugelo

import android.content.Context
import android.graphics.Color
import org.json.JSONObject

/** Typed access to component props JSON sent from JS. */
class Props(
    private val json: JSONObject,
) {
    fun string(
        key: String,
        fallback: String = "",
    ): String = json.optString(key, fallback)

    fun has(key: String): Boolean = json.has(key)

    fun double(
        key: String,
        fallback: Double = 0.0,
    ): Double = json.optDouble(key, fallback)

    fun int(
        key: String,
        fallback: Int = 0,
    ): Int = json.optInt(key, fallback)

    fun bool(
        key: String,
        fallback: Boolean = false,
    ): Boolean = json.optBoolean(key, fallback)

    fun color(key: String): Int? {
        val raw = json.optString(key, "")
        if (raw.isEmpty()) return null
        return parseColor(raw)
    }

    companion object {
        fun parse(text: String): Props =
            try {
                Props(JSONObject(text))
            } catch (e: Exception) {
                Props(JSONObject())
            }

        fun parseColor(raw: String): Int? =
            try {
                when (raw.lowercase()) {
                    "black" -> Color.BLACK
                    "white" -> Color.WHITE
                    "gold" -> Color.rgb(232, 196, 118)
                    "emerald" -> Color.rgb(16, 185, 129)
                    "transparent" -> Color.TRANSPARENT
                    else -> Color.parseColor(raw)
                }
            } catch (e: Exception) {
                null
            }
    }
}

/** Convert density-independent pixels from JS props to device pixels. */
fun Context.dp(value: Double): Int = (value * resources.displayMetrics.density).toInt()
