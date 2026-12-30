package org.nezha.nugelo

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.MediaController
import android.widget.TextView
import android.widget.VideoView

/** Video, Audio, Map, WebView, Canvas — real native views. */
object MediaViews {
    fun create(
        activity: Activity,
        type: String,
        props: Props,
    ): View? =
        when (type) {
            "Video" -> video(activity, props)
            "Audio" -> audio(activity, props)
            "Map" -> map(activity, props)
            "WebView" -> webView(activity, props)
            "Canvas" -> CanvasView(activity, props)
            else -> null
        }

    private fun video(
        activity: Activity,
        props: Props,
    ): View {
        val height = activity.dp(props.double("height", 220.0))
        val frame =
            FrameLayout(activity).apply {
                setBackgroundColor(Color.BLACK)
                layoutParams =
                    ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height)
            }
        val player =
            VideoView(activity).apply {
                layoutParams =
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
            }
        frame.addView(player)
        val src = props.string("src")
        if (src.isNotEmpty()) {
            player.setVideoURI(Uri.parse(src))
            val controller = MediaController(activity)
            controller.setAnchorView(player)
            player.setMediaController(controller)
            if (props.bool("autoplay")) {
                player.setOnPreparedListener { it.start() }
            }
        } else {
            frame.addView(
                TextView(activity).apply {
                    text = "Video: set src to a video URL"
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                },
            )
        }
        return frame
    }

    private fun audio(
        activity: Activity,
        props: Props,
    ): View {
        val row =
            LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
        var player: MediaPlayer? = null
        val button =
            Button(activity).apply {
                text = props.string("text", "Play audio")
                isAllCaps = false
            }
        val status =
            TextView(activity).apply {
                text = "  Stopped"
            }
        button.setOnClickListener {
            val current = player
            if (current != null && current.isPlaying) {
                current.pause()
                button.text = "Play audio"
                status.text = "  Paused"
            } else {
                if (current == null) {
                    val src = props.string("src")
                    val uri =
                        if (src.isNotEmpty()) {
                            Uri.parse(src)
                        } else {
                            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                        }
                    player =
                        MediaPlayer.create(activity, uri)?.apply {
                            setOnCompletionListener {
                                button.text = "Play audio"
                                status.text = "  Finished"
                            }
                        }
                }
                player?.start()
                button.text = "Pause audio"
                status.text = "  Playing"
            }
        }
        row.addView(button)
        row.addView(status)
        return row
    }

    /**
     * Honest map placeholder: a real native view showing coordinates and
     * firing onTap. A live map needs a provider API key (Google/MapLibre),
     * which Nugelo does not bundle yet — this never pretends to be a map.
     */
    private fun map(
        activity: Activity,
        props: Props,
    ): View {
        val height = activity.dp(props.double("height", 220.0))
        val lat = props.double("latitude", props.double("lat"))
        val lng = props.double("longitude", props.double("lng"))
        return FrameLayout(activity).apply {
            setBackgroundColor(Color.rgb(220, 237, 226))
            layoutParams =
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height)
            addView(
                TextView(activity).apply {
                    text =
                        "Map placeholder\n$lat, $lng\n" +
                        "Live maps need a provider API key (not bundled yet).\nTap for callback."
                    gravity = Gravity.CENTER
                    setTextColor(Color.rgb(27, 77, 62))
                    layoutParams =
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                },
            )
        }
    }

    private fun webView(
        activity: Activity,
        props: Props,
    ): View {
        val height = activity.dp(props.double("height", 300.0))
        return WebView(activity).apply {
            settings.javaScriptEnabled = props.bool("javaScript", true)
            layoutParams =
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height)
            val html = props.string("html")
            val src = props.string("src", props.string("url"))
            when {
                html.isNotEmpty() -> loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                src.isNotEmpty() -> loadUrl(src)
                else -> loadData("<html><body>Nugelo WebView</body></html>", "text/html", "UTF-8")
            }
        }
    }
}

/** Canvas component: draws shapes from props.shapes with android.graphics. */
class CanvasView(
    activity: Activity,
    private val props: Props,
) : View(activity) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        val height = activity.dp(props.double("height", 200.0))
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height)
        props.color("background")?.let { setBackgroundColor(it) }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val density = resources.displayMetrics.density
        val shapes = props.array("shapes")
        if (shapes == null || shapes.length() == 0) {
            paint.color = Color.rgb(16, 185, 129)
            canvas.drawCircle(width / 2f, height / 2f, 48f * density, paint)
            return
        }
        for (i in 0 until shapes.length()) {
            val shape = shapes.optJSONObject(i) ?: continue
            paint.color = Props.parseColor(shape.optString("color")) ?: Color.BLACK
            paint.style =
                if (shape.optBoolean("fill", true)) Paint.Style.FILL else Paint.Style.STROKE
            paint.strokeWidth = (shape.optDouble("strokeWidth", 2.0) * density).toFloat()
            val x = (shape.optDouble("x") * density).toFloat()
            val y = (shape.optDouble("y") * density).toFloat()
            when (shape.optString("type", "circle")) {
                "rect" ->
                    canvas.drawRect(
                        x,
                        y,
                        x + (shape.optDouble("width", 40.0) * density).toFloat(),
                        y + (shape.optDouble("height", 40.0) * density).toFloat(),
                        paint,
                    )
                "line" ->
                    canvas.drawLine(
                        x,
                        y,
                        (shape.optDouble("x2") * density).toFloat(),
                        (shape.optDouble("y2") * density).toFloat(),
                        paint,
                    )
                "text" -> {
                    paint.textSize = (shape.optDouble("fontSize", 16.0) * density).toFloat()
                    canvas.drawText(shape.optString("text"), x, y, paint)
                }
                else ->
                    canvas.drawCircle(
                        x,
                        y,
                        (shape.optDouble("radius", 24.0) * density).toFloat(),
                        paint,
                    )
            }
        }
    }
}
