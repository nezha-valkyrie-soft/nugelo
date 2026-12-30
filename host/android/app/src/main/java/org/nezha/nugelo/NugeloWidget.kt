package org.nezha.nugelo

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

/**
 * Home-screen widget rendered from JS `<Widget>` via RemoteViews.
 * Content is stored in SharedPreferences so the provider can redraw
 * after reboot without the JS engine running.
 */
class NugeloWidget : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
    ) {
        ids.forEach { manager.updateAppWidget(it, views(context)) }
    }

    companion object {
        fun update(
            context: Context,
            title: String,
            text: String,
            button: String,
        ) {
            context
                .getSharedPreferences("nugelo_widget", Context.MODE_PRIVATE)
                .edit()
                .putString("title", title)
                .putString("text", text)
                .putString("button", button)
                .apply()
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NugeloWidget::class.java))
            ids.forEach { manager.updateAppWidget(it, views(context)) }
        }

        private fun views(context: Context): RemoteViews {
            val prefs = context.getSharedPreferences("nugelo_widget", Context.MODE_PRIVATE)
            val remote = RemoteViews(context.packageName, R.layout.widget_nugelo)
            remote.setTextViewText(R.id.widget_title, prefs.getString("title", "Nugelo"))
            remote.setTextViewText(R.id.widget_text, prefs.getString("text", ""))
            val button = prefs.getString("button", "") ?: ""
            remote.setTextViewText(R.id.widget_button, button)
            remote.setViewVisibility(R.id.widget_button, if (button.isEmpty()) View.GONE else View.VISIBLE)
            val intent = Intent(context, MainActivity::class.java)
            val pending =
                PendingIntent.getActivity(
                    context,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            remote.setOnClickPendingIntent(R.id.widget_button, pending)
            remote.setOnClickPendingIntent(R.id.widget_root, pending)
            return remote
        }
    }
}
