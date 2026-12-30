package org.nezha.nugelo

import android.app.Activity
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

/** Creates real native Android views for Nugelo core components. */
object ViewFactory {
    fun create(
        activity: Activity,
        type: String,
        props: Props,
    ): View {
        val view: View =
            when (type) {
                "Page", "Absolute", "SafeArea" -> FrameLayout(activity)
                "Stack", "Card" ->
                    LinearLayout(activity).apply {
                        orientation =
                            if (props.string("orientation") == "horizontal") {
                                LinearLayout.HORIZONTAL
                            } else {
                                LinearLayout.VERTICAL
                            }
                    }
                "Grid" ->
                    GridLayout(activity).apply {
                        columnCount = props.int("columns", 2).coerceAtLeast(1)
                    }
                "Scroll" -> ScrollView(activity)
                "Label" -> TextView(activity)
                "Button" -> Button(activity)
                "TextField" -> EditText(activity)
                "Switch" -> Switch(activity)
                "Image" -> image(activity, props)
                "Divider" ->
                    View(activity).apply {
                        setBackgroundColor(props.color("background") ?: Color.LTGRAY)
                    }
                "Progress" ->
                    ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal)
                "Spinner" -> ProgressBar(activity)
                else -> TextView(activity).apply { text = "Unknown component: $type" }
            }
        if (type == "Divider" && !props.has("height")) {
            view.layoutParams =
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    activity.dp(1.0),
                )
        }
        if (type == "Switch") {
            (view as Switch).isChecked = props.bool("checked")
            if (props.has("text")) view.text = props.string("text")
        }
        StyleApplier.apply(view, props)
        if (type == "SafeArea") applySafeArea(view)
        return view
    }

    private fun image(
        activity: Activity,
        props: Props,
    ): ImageView {
        val view = ImageView(activity)
        val src = props.string("src")
        if (src.isNotEmpty()) {
            val id =
                activity.resources
                    .getIdentifier(src, "drawable", "android")
                    .takeIf { it != 0 }
                    ?: activity.resources.getIdentifier(src, "drawable", activity.packageName)
            if (id != 0) view.setImageResource(id)
        }
        view.scaleType = ImageView.ScaleType.CENTER_CROP
        return view
    }

    private fun applySafeArea(view: View) {
        view.setOnApplyWindowInsetsListener { target, insets ->
            target.setPadding(
                insets.systemWindowInsetLeft,
                insets.systemWindowInsetTop,
                insets.systemWindowInsetRight,
                insets.systemWindowInsetBottom,
            )
            insets
        }
    }
}
