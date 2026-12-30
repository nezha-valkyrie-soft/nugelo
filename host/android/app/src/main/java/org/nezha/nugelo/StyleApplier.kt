package org.nezha.nugelo

import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

/** Applies JS style props (color, fontSize, margin, padding, background,
 * cornerRadius, width, height) to a real native view. */
object StyleApplier {
    fun apply(
        view: View,
        props: Props,
    ) {
        val context = view.context
        if (props.has("padding")) {
            val padding = context.dp(props.double("padding"))
            view.setPadding(padding, padding, padding, padding)
        }
        val background = props.color("background")
        if (background != null || props.has("cornerRadius")) {
            val drawable = GradientDrawable()
            drawable.setColor(background ?: android.graphics.Color.TRANSPARENT)
            drawable.cornerRadius = context.dp(props.double("cornerRadius")).toFloat()
            props.color("borderColor")?.let {
                drawable.setStroke(context.dp(props.double("borderWidth", 1.0)), it)
            }
            view.background = drawable
        }
        if (props.has("opacity")) view.alpha = props.double("opacity", 1.0).toFloat()
        if (props.has("visible")) {
            view.visibility = if (props.bool("visible", true)) View.VISIBLE else View.GONE
        }
        if (view is TextView) {
            props.color("color")?.let { view.setTextColor(it) }
            if (props.has("fontSize")) view.textSize = props.double("fontSize").toFloat()
            if (props.string("fontWeight") == "bold") {
                view.setTypeface(view.typeface, android.graphics.Typeface.BOLD)
            }
            if (props.has("text") && view !is EditText && view.tag != "RichText") {
                view.text = props.string("text")
            }
            when (props.string("textAlign")) {
                "center" -> view.gravity = android.view.Gravity.CENTER
                "end", "right" -> view.gravity = android.view.Gravity.END
                "start", "left" -> view.gravity = android.view.Gravity.START
            }
        }
        if (view is EditText) {
            if (props.has("hint")) view.hint = props.string("hint")
            if (props.has("value") && view.text.toString() != props.string("value")) {
                view.setText(props.string("value"))
            }
        }
        if (view is ProgressBar && !view.isIndeterminate) {
            view.max = props.int("max", 100)
            view.progress = props.int("value", 0)
        }
        applyLayout(view, props)
    }

    private fun applyLayout(
        view: View,
        props: Props,
    ) {
        val context = view.context
        val width =
            if (props.has("width")) {
                context.dp(props.double("width"))
            } else {
                ViewGroup.LayoutParams.MATCH_PARENT
            }
        val height =
            if (props.has("height")) {
                context.dp(props.double("height"))
            } else {
                ViewGroup.LayoutParams.WRAP_CONTENT
            }
        val params = view.layoutParams ?: ViewGroup.MarginLayoutParams(width, height)
        params.width = width
        params.height = height
        if (params is ViewGroup.MarginLayoutParams && props.has("margin")) {
            val margin = context.dp(props.double("margin"))
            params.setMargins(margin, margin, margin, margin)
        }
        view.layoutParams = params
        if (view is Button) view.isAllCaps = false
        if (view.parent is LinearLayout) {
            // LinearLayout children keep match-parent width by default.
        }
    }
}
