package com.sena.erpcafearoma.presentation

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import com.sena.erpcafearoma.R
import com.sena.erpcafearoma.data.text
import com.sena.erpcafearoma.domain.Option
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import org.json.JSONObject

class Views(private val activity: Activity) {
    fun dp(value: Int) = (value * activity.resources.displayMetrics.density + 0.5f).toInt()
    fun color(id: Int) = activity.getColor(id)

    fun column(): LinearLayout = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

    fun label(value: String, size: Float = 15f, tone: Int = R.color.espresso, bold: Boolean = false): TextView =
        TextView(activity).apply {
            text = value
            textSize = size
            setTextColor(color(tone))
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    fun add(parent: LinearLayout, view: View, top: Int = 0) {
        parent.addView(view, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(top) })
    }

    fun detail(parent: LinearLayout, text: String, gap: Int = 8) =
        add(parent, label(text, 14f, R.color.text_muted), gap)

    fun heading(parent: LinearLayout, title: String) = add(parent, label(title, 19f, bold = true), 14)

    fun button(parent: LinearLayout, title: String, primary: Boolean = true, onClick: () -> Unit): Button =
        Button(activity).apply {
            text = title
            setAllCaps(false)
            textSize = 15f
            isFocusable = true
            minHeight = dp(48)
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setBackgroundResource(if (primary) R.drawable.bg_primary_button else R.drawable.bg_secondary_button)
            backgroundTintList = null
            setTextColor(color(if (primary) R.color.cream else R.color.espresso))
            stateListAnimator = null
            setOnClickListener { onClick() }
            add(parent, this, 10)
        }

    fun card(parent: LinearLayout, title: String, vararg lines: String): LinearLayout = column().apply {
        setBackgroundResource(R.drawable.bg_module)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        add(this, label(title, 16f, bold = true))
        lines.filter { it.isNotBlank() }.forEach { detail(this, it, 5) }
        add(parent, this, 10)
    }

    fun notice(parent: LinearLayout, text: String) = add(parent, label(text, 14f, R.color.success_text, true).apply {
        setBackgroundColor(color(R.color.success_surface))
        setPadding(dp(12), dp(10), dp(12), dp(10))
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }, 10)

    fun field(parent: LinearLayout, name: String, value: String = "", hint: String = "",
              input: Int = InputType.TYPE_CLASS_TEXT): EditText {
        val view = EditText(activity).apply {
            id = View.generateViewId()
            inputType = input
            setSingleLine(true)
            setText(value)
            this.hint = hint
            setTextColor(color(R.color.espresso))
            setHintTextColor(color(R.color.text_muted))
            textSize = 16f
            minHeight = dp(48)
            setBackgroundResource(R.drawable.bg_input)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        add(parent, label(name, 14f, bold = true).apply { labelFor = view.id }, 13)
        add(parent, view, 4)
        return view
    }

    fun <T> choice(parent: LinearLayout, name: String, options: List<Option<T>>, initial: T? = null): Choice<T> {
        val view = Spinner(activity).apply {
            id = View.generateViewId()
            prompt = name
            minimumHeight = dp(48)
            adapter = ArrayAdapter(activity, android.R.layout.simple_spinner_item, options).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            val selected = options.indexOfFirst { it.value == initial }
            if (selected >= 0) setSelection(selected)
        }
        add(parent, label(name, 14f, bold = true).apply { labelFor = view.id }, 14)
        add(parent, view, 4)
        return Choice(view, options)
    }

    fun check(parent: LinearLayout, title: String, value: Boolean): CheckBox = CheckBox(activity).apply {
        text = title
        textSize = 15f
        setTextColor(color(R.color.espresso))
        buttonTintList = ColorStateList.valueOf(color(R.color.terracotta))
        isChecked = value
        minHeight = dp(48)
        add(parent, this, 5)
    }

    fun toolbar(parent: LinearLayout, name: String, goBack: () -> Unit) {
        val bar = column().apply {
            setBackgroundColor(color(R.color.espresso))
            setPadding(dp(18), dp(10), dp(18), dp(15))
        }
        val back = Button(activity).apply {
            text = "Volver"
            setAllCaps(false)
            minHeight = dp(48)
            setTextColor(color(R.color.cream))
            background = null
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(0, 0, dp(16), 0)
            setOnClickListener { goBack() }
        }
        bar.addView(back, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)))
        add(bar, label(name, 24f, R.color.cream, true))
        add(parent, bar)
    }
}

class Choice<T>(private val view: Spinner, private val options: List<Option<T>>) {
    fun value(): T? = options.getOrNull(view.selectedItemPosition)?.value
}

val EditText.value: String get() = text.toString()

private val colombia = Locale("es", "CO")
fun number(value: String): String = runCatching {
    NumberFormat.getNumberInstance(colombia).apply { maximumFractionDigits = 2 }.format(BigDecimal(value))
}.getOrDefault(value)

fun money(value: String) = "COP ${number(value.ifBlank { "0" })}"
fun localTime(value: String) = value.replace('T', ' ').take(16)
fun active(value: Boolean) = if (value) "Activo" else "Inactivo"
fun JSONObject.quantity(key: String): String = number(text(key))
