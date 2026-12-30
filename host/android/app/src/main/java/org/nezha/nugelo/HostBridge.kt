package org.nezha.nugelo

import android.app.Activity
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.RadioButton
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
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
    private val callbacks = mutableMapOf<String, Int>()
    private val radioGroups = mutableMapOf<String, MutableList<RadioButton>>()

    /** Remove all children (router outlet page swap). */
    fun clearChildren(id: Int) {
        val view = views[id] as? ViewGroup ?: return
        if (view is ScrollView) {
            (view.getChildAt(0) as? ViewGroup)?.removeAllViews()
        } else {
            view.removeAllViews()
        }
    }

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
        if (parent is TabHostLayout) {
            val childProps = propsById[childId]
            if (child.tag == "Tab") {
                val name = childProps?.string("name") ?: ""
                parent.addTab(name, child) {
                    callbacks["$childId:select"]?.let { NugeloEngine.dispatch(it, name) }
                }
            } else {
                parent.addPage(childProps?.string("_tabPage") ?: "", child)
            }
            return
        }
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
        val type = view.tag as? String ?: ""
        if ((type == "Sheet" || type == "Dialog") && props.bool("visible")) {
            OverlayViews.show(activity, type, view, props) {
                callbacks["$id:dismiss"]?.let { NugeloEngine.dispatch(it, "") }
            }
            return
        }
        StyleApplier.apply(view, props)
        InputViews.applyProps(view, type, props)
        if (view is Switch && props.has("checked")) view.isChecked = props.bool("checked")
    }

    fun bindEvent(
        viewId: Int,
        event: String,
        callbackId: Int,
    ) {
        val view = views[viewId] ?: return
        callbacks["$viewId:$event"] = callbackId
        val props = propsById[viewId]
        when {
            event == "select" && view.tag == "Menu" ->
                view.setOnClickListener {
                    OverlayViews.showMenu(activity, view, props ?: Props.parse("{}")) { item ->
                        NugeloEngine.dispatch(callbackId, item)
                    }
                }
            event == "tap" && view.tag == "Menu" ->
                view.setOnClickListener {
                    OverlayViews.showMenu(activity, view, props ?: Props.parse("{}")) { item ->
                        callbacks["$viewId:select"]?.let { NugeloEngine.dispatch(it, item) }
                    }
                }
            event == "change" && view.tag == "DatePicker" && view is Button ->
                view.setOnClickListener {
                    val now = java.util.Calendar.getInstance()
                    android.app
                        .DatePickerDialog(
                            activity,
                            { _, year, month, day ->
                                val value = "%04d-%02d-%02d".format(year, month + 1, day)
                                view.text = value
                                NugeloEngine.dispatch(callbackId, value)
                            },
                            now.get(java.util.Calendar.YEAR),
                            now.get(java.util.Calendar.MONTH),
                            now.get(java.util.Calendar.DAY_OF_MONTH),
                        ).show()
                }
            event == "change" && view is CheckBox ->
                view.setOnCheckedChangeListener { _, checked ->
                    NugeloEngine.dispatch(callbackId, checked.toString())
                }
            event == "change" && view is RadioButton -> {
                val group = props?.string("group", "default") ?: "default"
                radioGroups.getOrPut(group) { mutableListOf() }.add(view)
                view.setOnCheckedChangeListener { _, checked ->
                    if (checked) {
                        radioGroups[group]?.forEach { if (it !== view) it.isChecked = false }
                        NugeloEngine.dispatch(callbackId, props?.string("value", view.text.toString()) ?: "")
                    }
                }
            }
            event == "change" && view is SeekBar ->
                view.setOnSeekBarChangeListener(
                    object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(
                            seekBar: SeekBar?,
                            progress: Int,
                            fromUser: Boolean,
                        ) {
                            if (fromUser) NugeloEngine.dispatch(callbackId, progress.toString())
                        }

                        override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit

                        override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
                    },
                )
            event == "change" && view is Spinner -> {
                var first = true
                view.onItemSelectedListener =
                    object : AdapterView.OnItemSelectedListener {
                        override fun onItemSelected(
                            parent: AdapterView<*>?,
                            selected: View?,
                            position: Int,
                            id: Long,
                        ) {
                            if (first) {
                                first = false
                                return
                            }
                            NugeloEngine.dispatch(
                                callbackId,
                                parent?.getItemAtPosition(position)?.toString() ?: "",
                            )
                        }

                        override fun onNothingSelected(parent: AdapterView<*>?) = Unit
                    }
            }
            event == "select" && view is ListView ->
                view.setOnItemClickListener { parent, _, position, _ ->
                    NugeloEngine.dispatch(
                        callbackId,
                        parent.getItemAtPosition(position)?.toString() ?: "",
                    )
                }
            event == "select" && view is GridView ->
                view.setOnItemClickListener { parent, _, position, _ ->
                    NugeloEngine.dispatch(
                        callbackId,
                        parent.getItemAtPosition(position)?.toString() ?: "",
                    )
                }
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
