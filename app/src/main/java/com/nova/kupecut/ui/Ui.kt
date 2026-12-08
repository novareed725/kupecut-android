package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.nova.kupecut.R
import java.util.Locale

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

/** تقريب العرض بس: لحد رقمين عشري، ومن غير أصفار زيادة. */
fun fmt(v: Double): String {
    if (v.isNaN() || v.isInfinite()) return "-"
    val r = Math.round(v * 100.0) / 100.0
    if (r == Math.floor(r)) return r.toLong().toString()
    val two = String.format(Locale.US, "%.2f", r)
    return if (two.endsWith("0")) two.dropLast(1) else two
}

private val ARABIC = Regex("[\\u0600-\\u06FF]")

/** هل النص فيه حروف عربية؟ */
fun hasArabic(text: String): Boolean = ARABIC.containsMatchIn(text)

/** أمتار الشريط: ٣ منازل عشرية — ٢ منزلة بتضيع مليمترات على المشروع كله. */
/**
 * رقم للعرض على الشاشة بس: بيلفّه في عزل LTR لو سالب، عشان الإشارة تفضل قبل الرقم
 * في واجهة عربية بدل ما تطلع «2.6-». الـPDF بيستخدم fmt عادي.
 */
fun numText(s: String): String = if (s.startsWith("-")) "\u2066" + s + "\u2069" else s

fun fmtM(v: Double): String {
    if (v.isNaN() || v.isInfinite()) return "-"
    return String.format(Locale.US, "%.3f", v)
}

/** الهوية البصرية: أخضر مزرق غامق + كروت بيضاء بحدود ناعمة وزوايا مدورة. */
object Ui {

    fun rounded(ctx: Context, color: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = ctx.dp(radiusDp).toFloat()
        }

    fun heading(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 24f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink))
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, ctx.dp(4), 0, ctx.dp(4))
    }

    fun section(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 15f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, ctx.dp(10), 0, ctx.dp(8))
    }

    fun sub(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 15f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
        setPadding(0, 0, 0, ctx.dp(12))
    }

    fun label(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 14f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
        setPadding(0, ctx.dp(8), 0, ctx.dp(4))
    }

    fun value(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 19f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink))
        typeface = Typeface.DEFAULT_BOLD
    }

    fun card(ctx: Context, block: LinearLayout.() -> Unit): MaterialCardView {
        val card = MaterialCardView(ctx).apply {
            radius = ctx.dp(18).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface))
            strokeWidth = ctx.dp(1)
            strokeColor = ContextCompat.getColor(ctx, R.color.line)
            cardElevation = 0f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(12) }
        }
        val inner = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ctx.dp(16), ctx.dp(16), ctx.dp(16), ctx.dp(16))
        }
        inner.block()
        card.addView(inner)
        return card
    }

    /** كارت غامق للهوية (زي الشريط الجانبي في الموقع) — للوحة التحكم. */
    fun hero(ctx: Context, title: String, subtitle: String): MaterialCardView {
        val card = MaterialCardView(ctx).apply {
            radius = ctx.dp(20).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.brand))
            strokeWidth = 0
            cardElevation = 0f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(14) }
        }
        val inner = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ctx.dp(18), ctx.dp(18), ctx.dp(18), ctx.dp(18))
        }
        inner.addView(TextView(ctx).apply {
            text = title
            textSize = 22f
            setTextColor(ContextCompat.getColor(ctx, R.color.white))
            typeface = Typeface.DEFAULT_BOLD
        })
        inner.addView(TextView(ctx).apply {
            text = subtitle
            textSize = 14.5f
            setTextColor(Color.parseColor("#CFE3E2"))
            setPadding(0, ctx.dp(6), 0, 0)
        })
        card.addView(inner)
        return card
    }

    fun kv(ctx: Context, k: String, v: String): LinearLayout {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, ctx.dp(7), 0, ctx.dp(7))
            gravity = Gravity.CENTER_VERTICAL
        }
        val kt = TextView(ctx).apply {
            text = k
            textSize = 15f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            setPadding(0, 0, ctx.dp(10), 0)
        }
        val vt = TextView(ctx).apply {
            text = v
            textSize = 16f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.END
            // القيم اللاتينية/الأرقام بس بتتكتب LTR عشان متلزقش في العنوان
            textDirection = if (hasArabic(v)) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        row.addView(kt)
        row.addView(vt)
        return row
    }

    /** سطر إحصائية كبيرة: رقم فوقه عنوان. */
    fun stat(ctx: Context, title: String, value: String, tint: Int = R.color.accent): LinearLayout {
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ctx.dp(12), ctx.dp(12), ctx.dp(12), ctx.dp(12))
            background = rounded(ctx, ContextCompat.getColor(ctx, R.color.bg), 14)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        col.addView(TextView(ctx).apply {
            text = value
            textSize = 22f
            setTextColor(ContextCompat.getColor(ctx, tint))
            typeface = Typeface.DEFAULT_BOLD
        })
        col.addView(TextView(ctx).apply {
            text = title
            textSize = 13.5f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            setPadding(0, ctx.dp(2), 0, 0)
        })
        return col
    }

    fun statRow(ctx: Context, vararg cells: View): LinearLayout {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, ctx.dp(4), 0, ctx.dp(8))
        }
        cells.forEachIndexed { i, v ->
            if (i > 0) {
                val gap = View(ctx)
                gap.layoutParams = LinearLayout.LayoutParams(ctx.dp(8), 1)
                row.addView(gap)
            }
            row.addView(v)
        }
        return row
    }

    fun pill(ctx: Context, text: String, color: Int = R.color.accent_soft, textColor: Int = R.color.brand): TextView =
        TextView(ctx).apply {
            this.text = text
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, textColor))
            typeface = Typeface.DEFAULT_BOLD
            setPadding(ctx.dp(10), ctx.dp(5), ctx.dp(10), ctx.dp(5))
            background = rounded(ctx, ContextCompat.getColor(ctx, color), 20)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = ctx.dp(2); bottomMargin = ctx.dp(2) }
        }

    fun field(
        ctx: Context,
        label: String,
        value: String,
        numeric: Boolean = true,
        onChange: (String) -> Unit
    ): LinearLayout {
        val wrap = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = ctx.dp(6); bottomMargin = ctx.dp(6) }
        }
        wrap.addView(TextView(ctx).apply {
            text = label
            textSize = 13.5f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            setPadding(ctx.dp(2), 0, ctx.dp(2), ctx.dp(4))
        })
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(ctx, R.color.surface))
                cornerRadius = ctx.dp(12).toFloat()
                setStroke(ctx.dp(1), ContextCompat.getColor(ctx, R.color.line))
            }
            setPadding(ctx.dp(12), ctx.dp(4), ctx.dp(12), ctx.dp(4))
        }
        val et = android.widget.EditText(ctx).apply {
            setText(value)
            // الأرقام اتجاهها LTR عشان المؤشر والكتابة يبقوا طبيعيين جوه واجهة RTL
            textDirection = View.TEXT_DIRECTION_LTR
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            textSize = 18f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            setBackgroundColor(Color.TRANSPARENT)
            inputType = if (numeric) InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL else InputType.TYPE_CLASS_TEXT
            setPadding(0, ctx.dp(8), 0, ctx.dp(8))
            minHeight = ctx.dp(44)
        }
        et.doAfterTextChanged { onChange(it?.toString() ?: "") }
        box.addView(et)
        wrap.addView(box)
        return wrap
    }

    fun chips(
        ctx: Context,
        label: String,
        options: List<Pair<String, String>>,
        selected: String,
        onPick: (String) -> Unit
    ): LinearLayout {
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        if (label.isNotBlank()) wrap.addView(label(ctx, label))
        val group = ChipGroup(ctx).apply {
            isSingleSelection = true
            isSelectionRequired = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        options.forEach { (key, text) ->
            val chip = Chip(ctx).apply {
                this.text = text
                isCheckable = true
                isChecked = key == selected
                tag = key
                textSize = 15f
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
            textSize = 17f
            minHeight = ctx.dp(52)
            cornerRadius = ctx.dp(14)
            isAllCaps = false
            if (primary) {
                setBackgroundColor(ContextCompat.getColor(ctx, R.color.accent))
                setTextColor(ContextCompat.getColor(ctx, R.color.white))
            } else {
                setBackgroundColor(ContextCompat.getColor(ctx, R.color.brand_soft))
                setTextColor(ContextCompat.getColor(ctx, R.color.brand))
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
            setPadding(ctx.dp(6), ctx.dp(8), ctx.dp(6), ctx.dp(8))
            if (header) background = rounded(ctx, ContextCompat.getColor(ctx, R.color.brand_soft), 10)
        }
        cells.forEachIndexed { i, c ->
            val tv = TextView(ctx).apply {
                text = c
                textSize = if (header) 14f else 15f
                setTextColor(ContextCompat.getColor(ctx, if (header) R.color.brand else R.color.ink))
                if (header) typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weights[i])
            }
            row.addView(tv)
        }
        return row
    }

    fun divider(ctx: Context): View = View(ctx).apply {
        setBackgroundColor(ContextCompat.getColor(ctx, R.color.line))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(1)).apply {
            topMargin = ctx.dp(6); bottomMargin = ctx.dp(6)
        }
    }

    fun warn(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 14f
        setTextColor(ContextCompat.getColor(ctx, R.color.warn))
        setPadding(ctx.dp(8), ctx.dp(2), 0, ctx.dp(6))
    }

    fun space(ctx: Context, h: Int): View = View(ctx).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(h))
    }
}
