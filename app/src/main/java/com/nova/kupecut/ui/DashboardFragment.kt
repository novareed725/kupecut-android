package com.nova.kupecut.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import com.nova.kupecut.R
import com.nova.kupecut.data.Data

/**
 * الرئيسية: اللوجو وأيقونة القائمة فوق، ومستطيل «مشروع جديد»، وبعده كل المشاريع ككروت.
 * مفيش عنوان ولا مربعات إجماليات ولا اختصارات — الشاشة كلها مشاريع.
 */
class DashboardFragment : BaseFragment() {

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)

        content.addView(header(ctx))
        content.addView(newProject(ctx))

        val projects = Data.projects.sortedByDescending { it.updatedAt }
        content.addView(Ui.sub(ctx, "المشاريع: " + projects.size))
        if (projects.isEmpty()) {
            content.addView(Ui.sub(ctx, "لسه مفيش مشاريع. اضغط «مشروع جديد» وابدأ."))
        } else {
            projects.forEach { p -> content.addView(projectCard(ctx, p)) }
        }
    }

    /** اللوجو + اسم التطبيق، وأيقونة القائمة على الطرف التاني. */
    private fun header(ctx: Context): View {
        val bar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, ctx.dp(6), 0, ctx.dp(14))
        }
        bar.addView(ImageView(ctx).apply {
            setImageResource(R.drawable.ic_logo)
            layoutParams = LinearLayout.LayoutParams(ctx.dp(36), ctx.dp(36))
        })
        bar.addView(TextView(ctx).apply {
            text = ctx.getString(R.string.app_name)
            textSize = 17f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Ui.bold(ctx)
            setPadding(ctx.dp(10), 0, 0, 0)
        })
        bar.addView(View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        })
        val menuBtn = Ui.iconButton(
            ctx, R.drawable.ic_menu, R.color.ink, R.color.surface_alt, R.color.line,
            sizeDp = 40, iconDp = 20
        ) {
            (activity as? MainActivity)?.openDrawer()
        }
        menuBtn.contentDescription = "القائمة"
        bar.addView(menuBtn)
        return bar
    }

    /** مستطيل صغير: «مشروع جديد» بعلامة +. */
    private fun newProject(ctx: Context): View = TextView(ctx).apply {
        text = "+  مشروع جديد"
        textSize = 15f
        setTextColor(ContextCompat.getColor(ctx, R.color.brand))
        typeface = Ui.bold(ctx)
        gravity = Gravity.CENTER
        background = Ui.outline(
            ctx, ContextCompat.getColor(ctx, R.color.surface_alt), 12, 1,
            ContextCompat.getColor(ctx, R.color.brand)
        )
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(46)
        ).apply { bottomMargin = ctx.dp(14) }
        isClickable = true
        setOnClickListener {
            (activity as? MainActivity)?.push(ProjectFormFragment.newInstance())
        }
    }

    /** كارت المشروع: الاسم، وتحته العميل وعدد الوحدات. الدوس بيفتح المشروع. */
    private fun projectCard(ctx: Context, p: com.nova.kupecut.model.Project): View {
        val card = MaterialCardView(ctx).apply {
            radius = ctx.dp(16).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface))
            strokeWidth = ctx.dp(1)
            strokeColor = ContextCompat.getColor(ctx, R.color.line)
            cardElevation = 0f
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(10) }
            setOnClickListener {
                (activity as? MainActivity)?.push(ProjectFragment.newInstance(p.id))
            }
        }
        val inner = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ctx.dp(16), ctx.dp(14), ctx.dp(16), ctx.dp(14))
        }
        inner.addView(TextView(ctx).apply {
            text = p.name.ifBlank { "من غير اسم" }
            textSize = 18f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Ui.bold(ctx)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        val sub = mutableListOf<String>()
        if (p.client.isNotBlank()) sub.add(p.client)
        sub.add("${p.units.size} ${Ui.units(p.units.size)}")
        inner.addView(TextView(ctx).apply {
            text = sub.joinToString(" · ")
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = Ui.regular(ctx)
            setPadding(0, ctx.dp(4), 0, 0)
        })
        card.addView(inner)
        return card
    }
}
