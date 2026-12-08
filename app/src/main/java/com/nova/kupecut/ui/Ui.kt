package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Typeface
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.nova.kupecut.R
import java.util.Locale

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

/** تقريب العرض بس: لحد رقمين عشريين، ومن غير أصفار زيادة. */
fun fmt(v: Double): String {
    if (v.isNaN() || v.isInfinite()) return "-"
    val r = Math.round(v * 100.0) / 100.0
    return if (r == Math.floor(r)) r.toLong().toString() else String.format(Locale.US, "%.2f", r)
}

object Ui {

    fun heading(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 24f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink))
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, ctx.dp(6), 0, ctx.dp(4))
    }

    fun sub(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 18f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
        setPadding(0, 0, 0, ctx.dp(12))
    }

    fun label(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 17f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
        setPadding(0, ctx.dp(8), 0, ctx.dp(4))
    }

    fun value(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 20f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink))
        typeface = Typeface.DEFAULT_BOLD
    }

    fun card(ctx: Context, block: LinearLayout.() -> Unit): MaterialCardView {
        val card = MaterialCardView(ctx).apply {
            radius = ctx.dp(16).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface))
            strokeWidth = 0
            cardElevation = 0f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(12) }
        }
        val inner = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ctx.dp(14), ctx.dp(14), ctx.dp(14), ctx.dp(14))
        }
        inner.block()
        card.addView(inner)
        return card
    }

    fun kv(ctx: Context, k: String, v: String): LinearLayout {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, ctx.dp(4), 0, ctx.dp(4))
        }
        val kt = TextView(ctx).apply {
            text = k
            textSize = 18f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
        }
        val vt = TextView(ctx).apply {
            text = v
            textSize = 17f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        row.addView(kt)
        row.addView(vt)
        return row
    }

    fun field(
        ctx: Context,
        label: String,
        value: String,
        numeric: Boolean = true,
        onChange: (String) -> Unit
    ): TextInputLayout {
        val til = TextInputLayout(ctx).apply {
            hint = label
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setPadding(0, ctx.dp(6), 0, ctx.dp(6))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val et = TextInputEditText(ctx).apply {
            setText(value)
            inputType = if (numeric) InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL else InputType.TYPE_CLASS_TEXT
            textSize = 18f
        }
        et.doAfterTextChanged { onChange(it?.toString() ?: "") }
        til.addView(et)
        return til
    }

    fun chips(
        ctx: Context,
        label: String,
        options: List<Pair<String, String>>,
        selected: String,
        onPick: (String) -> Unit
    ): LinearLayout {
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(label(ctx, label))
        val group = ChipGroup(ctx).apply {
            isSingleSelection = true
            isSelectionRequired = false
        }
        options.forEach { (key, text) ->
            val chip = Chip(ctx).apply {
                this.text = text
                isCheckable = true
                isChecked = key == selected
                tag = key
            }
            chip.setOnClickListener { onPick(key) }
            group.addView(chip)
        }
        wrap.addView(group)
        return wrap
    }

    fun button(ctx: Context, text: String, primary: Boolean = true, onClick: () -> Unit): MaterialButton =
        MaterialButton(ctx).apply {
            this.text = text
            minHeight = ctx.dp(52)
            textSize = 17f
            if (!primary) {
                setBackgroundColor(ContextCompat.getColor(ctx, R.color.brand_soft))
                setTextColor(ContextCompat.getColor(ctx, R.color.brand_dark))
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = ctx.dp(8) }
            setOnClickListener { onClick() }
        }

    fun tableRow(ctx: Context, cells: List<String>, weights: FloatArray, header: Boolean): LinearLayout {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, ctx.dp(6), 0, ctx.dp(6))
            if (header) setBackgroundColor(ContextCompat.getColor(ctx, R.color.brand_soft))
        }
        cells.forEachIndexed { i, c ->
            val tv = TextView(ctx).apply {
                text = c
                textSize = if (header) 14f else 15f
                setTextColor(ContextCompat.getColor(ctx, if (header) R.color.brand_dark else R.color.ink))
                if (header) typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weights[i])
            }
            row.addView(tv)
        }
        return row
    }

    fun warn(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 14f
        setTextColor(ContextCompat.getColor(ctx, R.color.warn))
        setPadding(ctx.dp(8), ctx.dp(2), 0, ctx.dp(6))
    }

    fun space(ctx: Context, h: Int): android.view.View = android.view.View(ctx).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(h))
    }
}
