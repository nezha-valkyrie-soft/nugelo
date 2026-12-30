package org.nezha.nugelo

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.RadioButton
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import org.json.JSONObject

/** Input and display components: real native Android views from JS props. */
object InputViews {
    fun create(
        activity: Activity,
        type: String,
        props: Props,
    ): View? =
        when (type) {
            "RichText" -> TextView(activity).also { applyRichText(it, props) }
            "TextArea" ->
                EditText(activity).apply {
                    minLines = props.int("rows", 4).coerceAtLeast(2)
                    gravity = Gravity.TOP or Gravity.START
                }
            "Checkbox" ->
                CheckBox(activity).apply {
                    text = props.string("text")
                    isChecked = props.bool("checked")
                }
            "Radio" ->
                RadioButton(activity).apply {
                    text = props.string("text")
                    isChecked = props.bool("checked")
                }
            "Slider" ->
                SeekBar(activity).apply {
                    max = props.int("max", 100).coerceAtLeast(1)
                    progress = props.int("value", 0).coerceIn(0, max)
                }
            "Picker" -> picker(activity, props)
            "DatePicker" ->
                Button(activity).apply {
                    text = props.string("value", props.string("text", "Pick a date"))
                    isAllCaps = false
                }
            "Icon" -> icon(activity, props)
            "Badge" -> badge(activity, props)
            "Avatar" -> avatar(activity, props)
            "List" -> list(activity, props, grid = false)
            "GridList" -> list(activity, props, grid = true)
            "Header" -> header(activity, props)
            else -> null
        }

    /** Re-apply props that StyleApplier does not know about. */
    fun applyProps(
        view: View,
        type: String,
        props: Props,
    ) {
        when {
            type == "RichText" && view is TextView -> applyRichText(view, props)
            type == "Checkbox" && view is CheckBox -> view.isChecked = props.bool("checked")
            type == "Radio" && view is RadioButton -> view.isChecked = props.bool("checked")
            type == "Slider" && view is SeekBar -> {
                view.max = props.int("max", 100).coerceAtLeast(1)
                view.progress = props.int("value", view.progress).coerceIn(0, view.max)
            }
            type == "DatePicker" && view is Button ->
                view.text = props.string("value", view.text.toString())
            type == "Badge" && view is TextView -> view.text = props.string("text")
        }
    }

    fun applyRichText(
        view: TextView,
        props: Props,
    ) {
        val spans = props.array("spans")
        if (spans == null || spans.length() == 0) {
            view.text = markdownLite(props.string("text"))
            return
        }
        val builder = SpannableStringBuilder()
        for (i in 0 until spans.length()) {
            val span = spans.optJSONObject(i) ?: JSONObject()
            val text = span.optString("text")
            val start = builder.length
            builder.append(text)
            if (span.optBoolean("bold")) {
                builder.setSpan(StyleSpan(Typeface.BOLD), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (span.optBoolean("italic")) {
                builder.setSpan(StyleSpan(Typeface.ITALIC), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            Props.parseColor(span.optString("color"))?.let {
                builder.setSpan(ForegroundColorSpan(it), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            val size = span.optDouble("size", 0.0)
            if (size > 0) {
                builder.setSpan(RelativeSizeSpan(size.toFloat()), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        view.text = builder
    }

    /** Minimal **bold** support when no spans array is given. */
    private fun markdownLite(raw: String): CharSequence {
        val builder = SpannableStringBuilder()
        var rest = raw
        while (rest.isNotEmpty()) {
            val open = rest.indexOf("**")
            val close = if (open >= 0) rest.indexOf("**", open + 2) else -1
            if (open < 0 || close < 0) {
                builder.append(rest)
                break
            }
            builder.append(rest.substring(0, open))
            val start = builder.length
            builder.append(rest.substring(open + 2, close))
            builder.setSpan(StyleSpan(Typeface.BOLD), start, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            rest = rest.substring(close + 2)
        }
        return builder
    }

    private fun picker(
        activity: Activity,
        props: Props,
    ): Spinner {
        val items = props.strings("items").ifEmpty { listOf("") }
        return Spinner(activity).apply {
            adapter =
                ArrayAdapter(activity, android.R.layout.simple_spinner_dropdown_item, items)
            val selected = props.int("selected", 0).coerceIn(0, items.lastIndex)
            setSelection(selected, false)
        }
    }

    fun iconResource(
        activity: Activity,
        name: String,
    ): Int {
        val mapped =
            when (name.lowercase()) {
                "home" -> "ic_menu_myplaces"
                "book" -> "ic_menu_agenda"
                "grid", "more" -> "ic_menu_more"
                "user", "profile" -> "ic_menu_my_calendar"
                "search" -> "ic_menu_search"
                "settings" -> "ic_menu_preferences"
                "star" -> "btn_star_big_on"
                "heart" -> "ic_menu_love"
                "play" -> "ic_media_play"
                "pause" -> "ic_media_pause"
                "info" -> "ic_dialog_info"
                "calendar" -> "ic_menu_my_calendar"
                "clock" -> "ic_menu_recent_history"
                else -> name
            }
        val androidId = activity.resources.getIdentifier(mapped, "drawable", "android")
        if (androidId != 0) return androidId
        return activity.resources.getIdentifier(mapped, "drawable", activity.packageName)
    }

    private fun icon(
        activity: Activity,
        props: Props,
    ): ImageView =
        ImageView(activity).apply {
            val id = iconResource(activity, props.string("name", "info"))
            if (id != 0) setImageResource(id)
            props.color("color")?.let { setColorFilter(it) }
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            contentDescription = props.string("name")
        }

    private fun badge(
        activity: Activity,
        props: Props,
    ): TextView =
        TextView(activity).apply {
            text = props.string("text")
            setTextColor(props.color("color") ?: Color.WHITE)
            textSize = props.double("fontSize", 11.0).toFloat()
            gravity = Gravity.CENTER
            val padH = activity.dp(8.0)
            val padV = activity.dp(2.0)
            setPadding(padH, padV, padH, padV)
            background =
                GradientDrawable().apply {
                    setColor(props.color("background") ?: Color.rgb(16, 185, 129))
                    cornerRadius = activity.dp(999.0).toFloat()
                }
        }

    private fun avatar(
        activity: Activity,
        props: Props,
    ): View {
        val size = activity.dp(props.double("size", 44.0))
        val src = props.string("src")
        val id = if (src.isNotEmpty()) iconResource(activity, src) else 0
        val view: View =
            if (id != 0) {
                ImageView(activity).apply {
                    setImageResource(id)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                }
            } else {
                TextView(activity).apply {
                    text = props.string("text", "?").take(2).uppercase()
                    setTextColor(Color.WHITE)
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                }
            }
        view.background =
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(props.color("background") ?: Color.rgb(11, 110, 79))
            }
        view.layoutParams = ViewGroup.LayoutParams(size, size)
        return view
    }

    private fun list(
        activity: Activity,
        props: Props,
        grid: Boolean,
    ): View {
        val items = props.strings("items")
        val adapter = ArrayAdapter(activity, android.R.layout.simple_list_item_1, items)
        val height = activity.dp(props.double("height", 240.0))
        return if (grid) {
            GridView(activity).apply {
                numColumns = props.int("columns", 2).coerceAtLeast(1)
                this.adapter = adapter
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height)
            }
        } else {
            ListView(activity).apply {
                this.adapter = adapter
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height)
            }
        }
    }

    private fun header(
        activity: Activity,
        props: Props,
    ): LinearLayout =
        LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val title =
                TextView(activity).apply {
                    text = props.string("title", props.string("text"))
                    textSize = props.double("fontSize", 20.0).toFloat()
                    typeface = Typeface.DEFAULT_BOLD
                    props.color("color")?.let { setTextColor(it) }
                    layoutParams =
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }
            addView(title)
        }
}
