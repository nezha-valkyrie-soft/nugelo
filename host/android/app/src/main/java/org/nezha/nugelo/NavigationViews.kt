package org.nezha.nugelo

import android.app.Activity
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Tabs / BottomNav host: a tab bar plus a content area holding one page
 * per tab. Selecting a tab shows its page and hides the others.
 */
class TabHostLayout(
    activity: Activity,
    private val bottom: Boolean,
    private val props: Props,
) : LinearLayout(activity) {
    val content: FrameLayout = FrameLayout(activity)
    val bar: LinearLayout =
        LinearLayout(activity).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(props.color("background") ?: Color.WHITE)
        }
    private val pages = mutableMapOf<String, View>()
    private val tabs = mutableMapOf<String, View>()
    var active: String = props.string("active")
        private set

    init {
        orientation = VERTICAL
        val contentParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        val barParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        if (bottom) {
            addView(content, contentParams)
            addView(bar, barParams)
        } else {
            addView(bar, barParams)
            addView(content, contentParams)
        }
    }

    fun addTab(
        name: String,
        tab: View,
        onSelect: (String) -> Unit,
    ) {
        tabs[name] = tab
        tab.setOnClickListener {
            select(name)
            onSelect(name)
        }
        bar.addView(tab, LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (active.isEmpty()) active = name
        refresh()
    }

    fun addPage(
        name: String,
        page: View,
    ) {
        pages[name] = page
        content.addView(
            page,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        refresh()
    }

    fun select(name: String) {
        active = name
        refresh()
    }

    private fun refresh() {
        pages.forEach { (name, page) ->
            page.visibility = if (name == active) View.VISIBLE else View.GONE
        }
        val activeColor = props.color("activeColor") ?: Color.rgb(16, 185, 129)
        val inactiveColor = props.color("color") ?: Color.GRAY
        tabs.forEach { (name, tab) ->
            val color = if (name == active) activeColor else inactiveColor
            (tab.findViewWithTag<View>("tab-label") as? TextView)?.setTextColor(color)
            (tab.findViewWithTag<View>("tab-icon") as? ImageView)?.setColorFilter(color)
            tab.alpha = if (name == active) 1f else 0.75f
        }
    }
}

/** Builds one Tab view (icon + label + badge, or custom children). */
object NavigationViews {
    fun createTab(
        activity: Activity,
        props: Props,
    ): LinearLayout =
        LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val pad = activity.dp(6.0)
            setPadding(pad, pad, pad, pad)
            if (props.has("visible") && !props.bool("visible", true)) visibility = View.GONE
            if (!props.bool("_custom")) {
                val iconName = props.string("icon")
                if (iconName.isNotEmpty()) {
                    val icon =
                        ImageView(activity).apply {
                            tag = "tab-icon"
                            val id = InputViews.iconResource(activity, iconName)
                            if (id != 0) setImageResource(id)
                            layoutParams =
                                LinearLayout.LayoutParams(activity.dp(22.0), activity.dp(22.0))
                        }
                    addView(icon)
                }
                val label = props.string("label", props.string("name"))
                if (label.isNotEmpty()) {
                    addView(
                        TextView(activity).apply {
                            tag = "tab-label"
                            text = label
                            textSize = 11f
                            gravity = Gravity.CENTER
                        },
                    )
                }
                val badgeText = props.string("badge")
                if (badgeText.isNotEmpty()) {
                    addView(
                        TextView(activity).apply {
                            text = badgeText
                            textSize = 10f
                            setTextColor(Color.WHITE)
                            gravity = Gravity.CENTER
                            background =
                                android.graphics.drawable.GradientDrawable().apply {
                                    setColor(Color.rgb(220, 38, 38))
                                    cornerRadius = activity.dp(999.0).toFloat()
                                }
                            val padH = activity.dp(6.0)
                            setPadding(padH, 0, padH, 0)
                        },
                    )
                }
            }
        }
}
