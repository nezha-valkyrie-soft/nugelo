package org.nezha.nugelo

import android.app.Activity
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.Toast

/**
 * Native side called by JS through the bridge.
 * Every view here is a real native Android view, not a WebView.
 */
class HostBridge(
    val activity: Activity,
) {
    val root: FrameLayout = FrameLayout(activity)
    val nativeApi = NativeApi(this)

    private val views = mutableMapOf<Int, View>()
    private val propsById = mutableMapOf<Int, Props>()
    private var nextId = 1

    fun toast(message: String) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
    }

    fun log(message: String) {
        Log.i("NugeloJS", message)
    }

    fun createView(
        type: String,
        propsJson: String,
    ): Int {
        val props = Props.parse(propsJson)
        val view = ViewFactory.create(activity, type, props)
        val id = nextId++
        views[id] = view
        propsById[id] = props
        view.tag = type
        return id
    }

    fun addChild(
        parentId: Int,
        childId: Int,
    ) {
        val parent = views[parentId] as? ViewGroup ?: return
        val child = views[childId] ?: return
        val target =
            if (parent is ScrollView) {
                (parent.getChildAt(0) as? LinearLayout) ?: LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    parent.addView(this)
                }
            } else {
                parent
            }
        applyGap(target, child, propsById[parentId])
        if (target is GridLayout) applyGridCell(target, child, propsById[childId])
        if (target is FrameLayout && target.tag == "Absolute") {
            applyAbsolute(child, propsById[childId])
        }
        target.addView(child)
    }

    fun setRoot(id: Int) {
        val view = views[id] ?: return
        root.removeAllViews()
        root.addView(
            view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
    }

    fun updateView(
        id: Int,
        propsJson: String,
    ) {
        val view = views[id] ?: return
        val props = Props.parse(propsJson)
        propsById[id] = props
        StyleApplier.apply(view, props)
        if (view is Switch && props.has("checked")) view.isChecked = props.bool("checked")
    }

    fun bindEvent(
        viewId: Int,
        event: String,
        callbackId: Int,
    ) {
        val view = views[viewId] ?: return
        when {
            event == "tap" || event == "click" ->
                view.setOnClickListener { NugeloEngine.dispatch(callbackId, "") }
            event == "change" && view is Switch ->
                view.setOnCheckedChangeListener { _, checked ->
                    NugeloEngine.dispatch(callbackId, checked.toString())
                }
            event == "change" && view is EditText ->
                view.addTextChangedListener(
                    object : TextWatcher {
                        override fun beforeTextChanged(
                            s: CharSequence?,
                            start: Int,
                            count: Int,
                            after: Int,
                        ) = Unit

                        override fun onTextChanged(
                            s: CharSequence?,
                            start: Int,
                            before: Int,
                            count: Int,
                        ) = Unit

                        override fun afterTextChanged(s: Editable?) {
                            NugeloEngine.dispatch(callbackId, s?.toString() ?: "")
                        }
                    },
                )
        }
    }

    /** Generic native API entry: nugelo._api(method, argsJson) -> JSON. */
    fun api(
        method: String,
        argsJson: String,
    ): String = nativeApi.call(method, Props.parse(argsJson), 0)

    /** Native API with a JS callback (sensors, camera, gallery, location). */
    fun apiOn(
        method: String,
        argsJson: String,
        callbackId: Int,
    ): String = nativeApi.call(method, Props.parse(argsJson), callbackId)

    private fun applyGap(
        parent: ViewGroup,
        child: View,
        parentProps: Props?,
    ) {
        val gap = parentProps?.double("gap", 0.0) ?: 0.0
        if (gap <= 0 || parent.childCount == 0) return
        val params =
            child.layoutParams as? ViewGroup.MarginLayoutParams
                ?: ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
        val horizontal = (parent as? LinearLayout)?.orientation == LinearLayout.HORIZONTAL
        if (horizontal) params.leftMargin = activity.dp(gap) else params.topMargin = activity.dp(gap)
        child.layoutParams = params
    }

    private fun applyGridCell(
        parent: GridLayout,
        child: View,
        childProps: Props?,
    ) {
        val span = childProps?.int("span", 1) ?: 1
        val params = GridLayout.LayoutParams()
        params.width = 0
        params.height = ViewGroup.LayoutParams.WRAP_CONTENT
        params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, span, 1f)
        child.layoutParams = params
    }

    private fun applyAbsolute(
        child: View,
        childProps: Props?,
    ) {
        val params =
            FrameLayout.LayoutParams(
                child.layoutParams?.width ?: ViewGroup.LayoutParams.WRAP_CONTENT,
                child.layoutParams?.height ?: ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        params.leftMargin = activity.dp(childProps?.double("x", 0.0) ?: 0.0)
        params.topMargin = activity.dp(childProps?.double("y", 0.0) ?: 0.0)
        child.layoutParams = params
    }
}
