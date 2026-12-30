package com.irrumpe.app

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Switch
import android.widget.TextView
import com.irrumpe.app.ui.WRAP
import com.irrumpe.app.ui.dp
import com.irrumpe.app.ui.label
import com.irrumpe.app.ui.linear
import com.irrumpe.app.ui.padToBars
import com.irrumpe.app.ui.ripple
import com.irrumpe.app.ui.rounded
import com.irrumpe.app.ui.themedSwitch
import com.irrumpe.app.ui.vertical
import java.text.Collator
import kotlin.concurrent.thread

/** Qué apps pueden invadir la pantalla. */
class AppsActivity : Activity() {

    private class Entry(val packageName: String, val label: String, val icon: Drawable)

    private val prefs by lazy { Prefs(this) }
    private var all: List<Entry> = emptyList()
    private var shown: List<Entry> = emptyList()
    private var query = ""
    private val adapter = AppsAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = vertical()
        root.setBackgroundColor(getColor(R.color.bg))
        root.setOnApplyWindowInsetsListener { view, insets ->
            view.padToBars(insets)
            insets
        }

        val toolbar = LinearLayout(this)
        toolbar.gravity = Gravity.CENTER_VERTICAL
        toolbar.setPadding(dp(8), dp(8), dp(20), dp(8))
        val back = ImageButton(this)
        back.setImageResource(R.drawable.ic_back)
        back.imageTintList = ColorStateList.valueOf(getColor(R.color.text))
        back.background = ripple(null, 24)
        back.contentDescription = getString(R.string.back)
        back.setOnClickListener { finish() }
        toolbar.addView(back, linear(dp(48), dp(48)))
        toolbar.addView(
            label(21f, getColor(R.color.text), bold = true, text = getString(R.string.apps_title)),
            linear(0, start = 8, weight = 1f),
        )
        root.addView(toolbar)

        val search = EditText(this)
        search.hint = getString(R.string.search)
        search.setHintTextColor(getColor(R.color.text_muted))
        search.setTextColor(getColor(R.color.text))
        search.textSize = 15f
        search.isSingleLine = true
        search.background = rounded(getColor(R.color.surface), 24, getColor(R.color.outline))
        search.setPadding(dp(18), 0, dp(18), 0)
        search.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_search, 0, 0, 0)
        search.compoundDrawableTintList = ColorStateList.valueOf(getColor(R.color.text_muted))
        search.compoundDrawablePadding = dp(10)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString().orEmpty().trim()
                filter()
            }
        })
        val searchParams = linear(height = dp(48))
        searchParams.setMargins(dp(20), 0, dp(20), 0)
        root.addView(search, searchParams)

        val actions = LinearLayout(this)
        actions.gravity = Gravity.END
        actions.setPadding(dp(12), dp(4), dp(12), dp(4))
        actions.addView(textButton(R.string.allow_all) { setAll(allowed = true) }, linear(WRAP, dp(48)))
        actions.addView(textButton(R.string.block_all) { setAll(allowed = false) }, linear(WRAP, dp(48), start = 4))
        root.addView(actions)

        val list = ListView(this)
        list.adapter = adapter
        list.divider = null
        list.selector = ripple(null, 16)
        list.setOnItemClickListener { _, _, position, _ -> toggle(shown[position]) }
        val empty = label(15f, getColor(R.color.text_muted), text = getString(R.string.loading))
        empty.gravity = Gravity.CENTER
        root.addView(empty, linear(height = dp(120)))
        list.emptyView = empty
        root.addView(list, linear(height = 0, weight = 1f))
        setContentView(root)

        loadApps(empty)
    }

    private fun loadApps(empty: TextView) {
        thread {
            val packages = packageManager
            val launchers = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val collator = Collator.getInstance()
            @Suppress("DEPRECATION")
            val apps = packages.queryIntentActivities(launchers, 0)
                .map { it.activityInfo.applicationInfo }
                .distinctBy { it.packageName }
                .filter { it.packageName != packageName }
                .map {
                    Entry(it.packageName, packages.getApplicationLabel(it).toString(), packages.getApplicationIcon(it))
                }
                .sortedWith { a, b -> collator.compare(a.label, b.label) }
            runOnUiThread {
                all = apps
                empty.setText(R.string.no_apps)
                filter()
            }
        }
    }

    private fun filter() {
        shown = if (query.isEmpty()) all else all.filter { it.label.contains(query, ignoreCase = true) }
        adapter.notifyDataSetChanged()
    }

    private fun toggle(entry: Entry) {
        val blocked = prefs.blockedApps
        prefs.blockedApps = if (entry.packageName in blocked) blocked - entry.packageName else blocked + entry.packageName
        adapter.notifyDataSetChanged()
    }

    /** Actúa sobre las apps visibles: con una búsqueda, solo sobre sus resultados. */
    private fun setAll(allowed: Boolean) {
        val names = shown.map { it.packageName }.toSet()
        prefs.blockedApps = if (allowed) prefs.blockedApps - names else prefs.blockedApps + names
        adapter.notifyDataSetChanged()
    }

    private fun textButton(textRes: Int, onClick: () -> Unit): TextView {
        val button = label(14f, getColor(R.color.accent_alt), bold = true, text = getString(textRes))
        button.gravity = Gravity.CENTER
        button.setPadding(dp(12), 0, dp(12), 0)
        button.background = ripple(null, 24)
        button.setOnClickListener { onClick() }
        return button
    }

    private inner class Row(val view: LinearLayout, val icon: ImageView, val name: TextView, val toggle: Switch)

    private inner class AppsAdapter : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(position: Int): Any = shown[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = convertView?.tag as? Row ?: newRow()
            val entry = shown[position]
            row.icon.setImageDrawable(entry.icon)
            row.name.text = entry.label
            row.toggle.isChecked = entry.packageName !in prefs.blockedApps
            row.toggle.jumpDrawablesToCurrentState()
            return row.view
        }

        private fun newRow(): Row {
            val view = LinearLayout(this@AppsActivity)
            view.gravity = Gravity.CENTER_VERTICAL
            view.setPadding(dp(20), dp(10), dp(20), dp(10))
            val icon = ImageView(this@AppsActivity)
            view.addView(icon, linear(dp(42), dp(42)))
            val name = label(15f, getColor(R.color.text))
            view.addView(name, linear(0, start = 16, weight = 1f))
            val toggle = themedSwitch(true) {}
            // El toque lo gestiona la fila completa.
            toggle.isClickable = false
            toggle.isFocusable = false
            view.addView(toggle, linear(WRAP, start = 10))
            return Row(view, icon, name, toggle).also { view.tag = it }
        }
    }
}
