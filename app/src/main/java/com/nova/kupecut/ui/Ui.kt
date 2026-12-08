package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.nova.kupecut.R
import com.nova.kupecut.engine.UnitTypes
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

/**
 * هوية KupeCut: كحلي #0B111B للخلفية، كروت #161F2E، تركواز #3EB4AA و#48C7BD للأرقام،
 * وخط Cairo. كل الأرقام بتتكتب بأرقام متساوية العرض (tnum) عشان ما تهزش وهي بتتغير.
 */
object Ui {

    /**
     * صيغة العدد بالعربي: ١ مفرد · ٢ مثنى · ٣–١٠ جمع · ١١+ مفرد.
     * مثال: 6 وحدات · 40 وحدة · 2 مشروعان.
     */
    fun plural(n: Int, one: String, two: String, few: String, many: String): String = when {
        n == 1 -> one
        n == 2 -> two
        n in 3..10 -> few
        else -> many
    }

    fun units(n: Int): String = plural(n, "وحدة", "وحدتان", "وحدات", "وحدة")

    fun pieces(n: Int): String = plural(n, "قطعة", "قطعتان", "قطع", "قطعة")

    fun projects(n: Int): String = plural(n, "مشروع", "مشروعان", "مشاريع", "مشروع")

    fun types(n: Int): String = plural(n, "نوع", "نوعين", "أنواع", "نوع")

    fun bold(ctx: Context): Typeface =
        ResourcesCompat.getFont(ctx, R.font.cairo_bold) ?: Typeface.DEFAULT_BOLD

    fun semi(ctx: Context): Typeface =
        ResourcesCompat.getFont(ctx, R.font.cairo_semibold) ?: Typeface.DEFAULT_BOLD

    fun regular(ctx: Context): Typeface =
        ResourcesCompat.getFont(ctx, R.font.cairo_regular) ?: Typeface.DEFAULT

    /** أرقام متساوية العرض — عشان المقاسات ما تتزحلقش. */
    fun tnum(tv: TextView): TextView {
        tv.fontFeatureSettings = "tnum"
        return tv
    }

    fun rounded(ctx: Context, color: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = ctx.dp(radiusDp).toFloat()
        }

    fun outline(ctx: Context, color: Int, radiusDp: Int, strokeDp: Int, stroke: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = ctx.dp(radiusDp).toFloat()
            setStroke(ctx.dp(strokeDp), stroke)
        }

    /** كارت فاضي بحواف متقطعة — لحالة «لسه مفيش وحدات». */
    fun dashed(ctx: Context, stroke: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.TRANSPARENT)
            cornerRadius = ctx.dp(radiusDp).toFloat()
            setStroke(ctx.dp(2), stroke, ctx.dp(6).toFloat(), ctx.dp(5).toFloat())
        }

    fun heading(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 22f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink))
        typeface = bold(ctx)
        setPadding(0, ctx.dp(6), 0, ctx.dp(2))
    }

    fun section(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 14f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
        typeface = semi(ctx)
        letterSpacing = 0.02f
        setPadding(0, ctx.dp(14), 0, ctx.dp(8))
    }

    fun sub(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 14f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
        typeface = regular(ctx)
        setPadding(0, 0, 0, ctx.dp(10))
    }

    fun label(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 13f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
        typeface = regular(ctx)
        setPadding(0, ctx.dp(8), 0, ctx.dp(4))
    }

    fun value(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 18f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink))
        typeface = bold(ctx)
    }

    /** عنوان كارت: 18sp عريض أبيض. */
    fun cardTitle(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 18f
        setTextColor(ContextCompat.getColor(ctx, R.color.ink))
        typeface = bold(ctx)
    }

    fun card(ctx: Context, block: LinearLayout.() -> Unit): MaterialCardView {
        val card = MaterialCardView(ctx).apply {
            radius = ctx.dp(20).toFloat()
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

    /** كارت غامق للهوية — للوحة التحكم. */
    fun hero(ctx: Context, title: String, subtitle: String): MaterialCardView {
        val card = MaterialCardView(ctx).apply {
            radius = ctx.dp(20).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_alt))
            strokeWidth = ctx.dp(1)
            strokeColor = ContextCompat.getColor(ctx, R.color.line)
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
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = bold(ctx)
        })
        inner.addView(TextView(ctx).apply {
            text = subtitle
            textSize = 14f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = regular(ctx)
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
            textSize = 14f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = regular(ctx)
            setPadding(0, 0, ctx.dp(10), 0)
        }
        val vt = TextView(ctx).apply {
            text = v
            textSize = 16f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = bold(ctx)
            gravity = Gravity.END
            fontFeatureSettings = "tnum"
            // القيم اللاتينية/الأرقام بس بتتكتب LTR عشان متلزقش في العنوان
            textDirection = if (hasArabic(v)) View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_LTR
            setPadding(ctx.dp(12), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        // مسافة مرنة في النص بين الليبل والرقم — الرقم بيقف على الطرف التاني
        val gap = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f).apply { marginStart = ctx.dp(12) }
        }
        row.addView(kt)
        row.addView(gap)
        row.addView(vt)
        return row
    }

    /** مربع إحصائية: رقم كبير فوقه عنوان، وكل مربع بلمسة لون مختلفة (تركواز · كحلي · عنبري). */
    fun stat(
        ctx: Context,
        title: String,
        value: String,
        tint: Int = R.color.stat_teal_ink,
        bgTint: Int = R.color.stat_teal_bg
    ): LinearLayout {
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ctx.dp(12), ctx.dp(14), ctx.dp(12), ctx.dp(12))
            background = rounded(ctx, ContextCompat.getColor(ctx, bgTint), 14)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        col.addView(TextView(ctx).apply {
            text = value
            textSize = 22f
            setTextColor(ContextCompat.getColor(ctx, tint))
            typeface = bold(ctx)
            fontFeatureSettings = "tnum"
        })
        col.addView(TextView(ctx).apply {
            text = title
            textSize = 12f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = regular(ctx)
            setPadding(0, ctx.dp(3), 0, 0)
        })
        return col
    }

    /** كارت آخر مشروع: الاسم كبير، اسم العميل بخط صغير تحته، وعدد الوحدات على نفس السطر الناحية التانية. */
    fun projectLine(ctx: Context, name: String, client: String, unitsText: String): LinearLayout {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val texts = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(TextView(ctx).apply {
            text = name
            textSize = 20f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = bold(ctx)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        if (client.isNotBlank()) texts.addView(TextView(ctx).apply {
            text = client
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = regular(ctx)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, ctx.dp(2), 0, 0)
        })
        row.addView(texts)
        row.addView(TextView(ctx).apply {
            text = unitsText
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.brand_light))
            typeface = semi(ctx)
            fontFeatureSettings = "tnum"
            setPadding(ctx.dp(12), 0, 0, 0)
        })
        return row
    }

    /** لون هادي لكل نوع وحدة — بيتعرض كشريط رفيع في كارت الوحدة. */
    fun typeAccent(key: String): Int = when (key) {
        UnitTypes.GROUND -> R.color.type_ground
        UnitTypes.GROUND_FIXED -> R.color.type_ground_fixed
        UnitTypes.SINK -> R.color.type_sink
        UnitTypes.SINK_FIXED -> R.color.type_sink_fixed
        UnitTypes.WALL -> R.color.type_wall
        UnitTypes.WALL_FIXED -> R.color.type_wall_fixed
        UnitTypes.DRAWERS -> R.color.type_drawers
        else -> R.color.brand
    }

    fun statRow(ctx: Context, vararg cells: View): LinearLayout {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, ctx.dp(4), 0, ctx.dp(10))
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

    fun pill(
        ctx: Context,
        text: String,
        color: Int = R.color.surface_alt,
        textColor: Int = R.color.brand_light
    ): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 12f
        setTextColor(ContextCompat.getColor(ctx, textColor))
        typeface = semi(ctx)
        setPadding(ctx.dp(10), ctx.dp(5), ctx.dp(10), ctx.dp(5))
        background = rounded(ctx, ContextCompat.getColor(ctx, color), 20)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = ctx.dp(2); bottomMargin = ctx.dp(2) }
    }

    /** شارة تحذير عنبرية: أيقونة + نص، مش لون لوحده. */
    fun badgeWarn(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = "⚠ $text"
        textSize = 12f
        setTextColor(ContextCompat.getColor(ctx, R.color.on_brand))
        typeface = semi(ctx)
        setPadding(ctx.dp(10), ctx.dp(4), ctx.dp(10), ctx.dp(4))
        background = rounded(ctx, ContextCompat.getColor(ctx, R.color.warn), 20)
    }

    fun field(
        ctx: Context,
        label: String,
        value: String,
        numeric: Boolean = true,
        hint: String? = null,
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
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = regular(ctx)
            setPadding(ctx.dp(2), 0, ctx.dp(2), ctx.dp(6))
        })
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = outline(
                ctx,
                ContextCompat.getColor(ctx, R.color.surface_alt),
                12,
                1,
                ContextCompat.getColor(ctx, R.color.line)
            )
            setPadding(ctx.dp(12), ctx.dp(4), ctx.dp(12), ctx.dp(4))
        }
        val et = android.widget.EditText(ctx).apply {
            setText(value)
            // الأرقام اتجاهها LTR عشان المؤشر والكتابة يبقوا طبيعيين جوه واجهة RTL
            textDirection = View.TEXT_DIRECTION_LTR
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            textSize = 18f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = bold(ctx)
            fontFeatureSettings = "tnum"
            setBackgroundColor(Color.TRANSPARENT)
            inputType = if (numeric) InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL else InputType.TYPE_CLASS_TEXT
            setPadding(0, ctx.dp(8), 0, ctx.dp(8))
            minHeight = ctx.dp(44)
            if (!hint.isNullOrBlank()) {
                setHint(hint)
                setHintTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            }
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
        if (label.isNotBlank()) wrap.addView(this.label(ctx, label))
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
                textSize = 14f
                typeface = semi(ctx)
                setTextColor(ContextCompat.getColor(ctx, R.color.ink))
                chipBackgroundColor = android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(ctx, if (key == selected) R.color.brand else R.color.surface_alt)
                )
                setTextColor(android.content.res.ColorStateList(
                    arrayOf(
                        intArrayOf(android.R.attr.state_checked),
                        intArrayOf()
                    ),
                    intArrayOf(
                        ContextCompat.getColor(ctx, R.color.on_brand),
                        ContextCompat.getColor(ctx, R.color.ink)
                    )
                ))
                isCheckedIconVisible = false
                minHeight = ctx.dp(44)
            }
            chip.setOnClickListener { onPick(key) }
            group.addView(chip)
        }
        wrap.addView(group)
        return wrap
    }

    /**
     * زر قايمة منسدلة: بيعرض الاختيار الحالي وبعده سهم لتحت، وبيفتح القايمة عند اللمس.
     * نفس حواف وخلفية خانات الإدخال عشان يبان إنه حقل بيتفتح، مش زرار تنفيذ.
     */
    fun dropdown(ctx: Context, value: String, onClick: () -> Unit): LinearLayout {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = outline(
                ctx,
                ContextCompat.getColor(ctx, R.color.surface_alt),
                12,
                1,
                ContextCompat.getColor(ctx, R.color.line)
            )
            setPadding(ctx.dp(14), ctx.dp(14), ctx.dp(14), ctx.dp(14))
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            contentDescription = "اختر نوع الوحدة"
        }
        row.addView(TextView(ctx).apply {
            text = value
            textSize = 17f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = semi(ctx)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(TextView(ctx).apply {
            text = "▾"
            textSize = 16f
            setTextColor(ContextCompat.getColor(ctx, R.color.brand_light))
            setPadding(ctx.dp(8), 0, 0, 0)
        })
        row.setOnClickListener { onClick() }
        return row
    }

    /**
     * قايمة أنواع الوحدة المنسدلة: عنوان واضح لكل قسم، وكل نوع تحت قسمه،
     * والاختيار الحالي معلّم بلون وخط أوضح وبعلامة صح.
     */
    fun typePicker(ctx: Context, current: String, onPick: (String) -> Unit): AlertDialog {
        lateinit var dlg: AlertDialog
        val list = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            // مسافة تحت آخر نوع عشان مايتقطعش عند حد الشاشة
            setPadding(0, 0, 0, ctx.dp(18))
        }

        UnitTypes.pickerSections.forEach { (title, keys) ->
            list.addView(TextView(ctx).apply {
                text = title
                textSize = 12f
                setTextColor(ContextCompat.getColor(ctx, R.color.brand_light))
                typeface = semi(ctx)
                letterSpacing = 0.06f
                setPadding(ctx.dp(4), ctx.dp(14), ctx.dp(4), ctx.dp(6))
            })
            keys.forEach { key ->
                val picked = key == current
                list.addView(LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(ctx.dp(12), ctx.dp(12), ctx.dp(12), ctx.dp(12))
                    if (picked) background =
                        rounded(ctx, ContextCompat.getColor(ctx, R.color.brand_soft), 12)
                    isClickable = true
                    isFocusable = true
                    addView(TextView(ctx).apply {
                        text = UnitTypes.labelOf(key)
                        textSize = 16f
                        setTextColor(
                            ContextCompat.getColor(
                                ctx,
                                if (picked) R.color.brand_light else R.color.ink
                            )
                        )
                        typeface = if (picked) semi(ctx) else regular(ctx)
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1f
                        )
                    })
                    if (picked) addView(TextView(ctx).apply {
                        text = "✓"
                        textSize = 16f
                        setTextColor(ContextCompat.getColor(ctx, R.color.brand_light))
                        typeface = semi(ctx)
                        // مسافة بين العلامة واسم النوع
                        setPadding(ctx.dp(10), 0, 0, 0)
                    })
                    setOnClickListener {
                        dlg.dismiss()
                        onPick(key)
                    }
                })
            }
        }

        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(ctx, ContextCompat.getColor(ctx, R.color.surface), 20)
            setPadding(ctx.dp(18), ctx.dp(16), ctx.dp(18), ctx.dp(12))
            addView(TextView(ctx).apply {
                text = "اختر نوع الوحدة"
                textSize = 18f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink))
                typeface = bold(ctx)
                setPadding(0, 0, 0, ctx.dp(2))
            })
            addView(ScrollView(ctx).apply {
                addView(list)
                clipToPadding = false
                // ارتفاع محدود: القايمة تتسكرول جوه النافذة بدل ما آخرها يطلع بره الشاشة
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (ctx.resources.displayMetrics.heightPixels * 0.52f).toInt()
                )
            })
        }

        dlg = AlertDialog.Builder(ctx).setView(box).create()
        dlg.setOnShowListener {
            dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val w = (ctx.resources.displayMetrics.widthPixels * 0.88f).toInt()
            dlg.window?.setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        return dlg
    }

    fun button(ctx: Context, text: String, primary: Boolean = true, onClick: () -> Unit): MaterialButton =
        MaterialButton(ctx).apply {
            this.text = text
            textSize = 16f
            minHeight = ctx.dp(52)
            cornerRadius = ctx.dp(14)
            isAllCaps = false
            typeface = semi(ctx)
            if (primary) {
                setBackgroundColor(ContextCompat.getColor(ctx, R.color.brand))
                setTextColor(ContextCompat.getColor(ctx, R.color.on_brand))
            } else {
                setBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_alt))
                setTextColor(ContextCompat.getColor(ctx, R.color.brand_light))
                strokeWidth = ctx.dp(1)
                strokeColor = android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(ctx, R.color.line)
                )
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = ctx.dp(8) }
            setOnClickListener { onClick() }
        }

    /** مربع أيقونة 48×48dp بحواف 12dp — قلم التعديل أو سلة الحذف. */
    fun iconButton(
        ctx: Context,
        icon: Int,
        tint: Int,
        bg: Int,
        border: Int? = null,
        sizeDp: Int = 48,
        iconDp: Int = 22,
        onClick: () -> Unit
    ): FrameLayout {
        val size = ctx.dp(sizeDp)
        val box = FrameLayout(ctx)
        box.layoutParams = LinearLayout.LayoutParams(size, size).apply { marginStart = ctx.dp(6) }
        box.background = if (border == null) {
            rounded(ctx, ContextCompat.getColor(ctx, bg), if (sizeDp < 40) 9 else 12)
        } else {
            outline(ctx, ContextCompat.getColor(ctx, bg), if (sizeDp < 40) 9 else 12, 1, ContextCompat.getColor(ctx, border))
        }
        box.isClickable = true
        box.addView(ImageView(ctx).apply {
            setImageResource(icon)
            setColorFilter(ContextCompat.getColor(ctx, tint))
            layoutParams = FrameLayout.LayoutParams(ctx.dp(iconDp), ctx.dp(iconDp), Gravity.CENTER)
        })
        box.setOnClickListener { onClick() }
        return box
    }

    fun tableRow(ctx: Context, cells: List<String>, weights: FloatArray, header: Boolean): LinearLayout {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(ctx.dp(6), ctx.dp(8), ctx.dp(6), ctx.dp(8))
            if (header) background = rounded(ctx, ContextCompat.getColor(ctx, R.color.surface_alt), 10)
        }
        cells.forEachIndexed { i, c ->
            val tv = TextView(ctx).apply {
                text = c
                textSize = if (header) 13f else 15f
                setTextColor(
                    ContextCompat.getColor(
                        ctx,
                        if (header) R.color.brand_light else R.color.ink
                    )
                )
                typeface = if (header) semi(ctx) else regular(ctx)
                gravity = Gravity.CENTER
                fontFeatureSettings = "tnum"
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weights[i])
            }
            row.addView(tv)
        }
        return row
    }

    fun divider(ctx: Context): View = View(ctx).apply {
        setBackgroundColor(ContextCompat.getColor(ctx, R.color.line))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(1)).apply {
            topMargin = ctx.dp(8); bottomMargin = ctx.dp(8)
        }
    }

    fun warn(ctx: Context, text: String): TextView = TextView(ctx).apply {
        this.text = "⚠ $text"
        textSize = 13f
        setTextColor(ContextCompat.getColor(ctx, R.color.warn))
        typeface = regular(ctx)
        setPadding(ctx.dp(2), ctx.dp(2), ctx.dp(2), ctx.dp(6))
    }

    fun space(ctx: Context, h: Int): View = View(ctx).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(h))
    }
}
