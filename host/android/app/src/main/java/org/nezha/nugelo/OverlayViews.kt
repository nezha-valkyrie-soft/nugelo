package org.nezha.nugelo

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.PopupMenu

/**
 * Sheet / Dialog / Menu. Sheet and Dialog nodes are hidden placeholders
 * holding their content children; update({ visible: true }) shows them.
 * Menu renders a real button that opens a native PopupMenu.
 */
object OverlayViews {
    fun create(
        activity: Activity,
        type: String,
        props: Props,
    ): View? =
        when (type) {
            "Sheet", "Dialog" ->
                LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    visibility = View.GONE
                    layoutParams = ViewGroup.LayoutParams(0, 0)
                }
            "Menu" ->
                Button(activity).apply {
                    text = props.string("text", "Menu")
                    isAllCaps = false
                }
            else -> null
        }

    fun show(
        activity: Activity,
        type: String,
        placeholder: View,
        props: Props,
        onDismiss: () -> Unit,
    ) {
        val content = placeholder as? LinearLayout ?: return
        // Detach content from the placeholder so the dialog can host it;
        // it is put back on dismiss so the sheet can reopen.
        val parent = content.parent as? ViewGroup
        parent?.removeView(content)
        content.visibility = View.VISIBLE
        content.layoutParams =
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        val restore = {
            (content.parent as? ViewGroup)?.removeView(content)
            content.visibility = View.GONE
            parent?.addView(content, ViewGroup.LayoutParams(0, 0))
            onDismiss()
        }
        if (type == "Sheet") {
            val dialog = Dialog(activity)
            dialog.setContentView(content)
            dialog.window?.apply {
                setGravity(Gravity.BOTTOM)
                setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
            }
            dialog.setOnDismissListener { restore() }
            dialog.show()
        } else {
            val builder = AlertDialog.Builder(activity)
            val title = props.string("title")
            if (title.isNotEmpty()) builder.setTitle(title)
            builder.setView(content)
            builder.setPositiveButton(props.string("confirmText", "OK")) { dialog, _ ->
                dialog.dismiss()
            }
            builder.setOnDismissListener { restore() }
            builder.show()
        }
    }

    fun showMenu(
        activity: Activity,
        anchor: View,
        props: Props,
        onSelect: (String) -> Unit,
    ) {
        val items = props.strings("items")
        if (items.isEmpty()) return
        val popup = PopupMenu(activity, anchor)
        items.forEachIndexed { index, item -> popup.menu.add(0, index, index, item) }
        popup.setOnMenuItemClickListener { item ->
            onSelect(items[item.itemId])
            true
        }
        popup.show()
    }
}
