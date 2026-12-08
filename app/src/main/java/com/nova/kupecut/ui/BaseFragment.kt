package com.nova.kupecut.ui

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.nova.kupecut.R

/** كل الشاشات بتستخدم نفس الحاوية: سكرول وفيه عمود. */
abstract class BaseFragment : Fragment(R.layout.fragment_scroll) {

    protected lateinit var content: LinearLayout
    private var built = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        content = view.findViewById(R.id.content)
        // مسافة تحت آخر عنصر عشان مفيش حاجة تتقطع تحت شريط التنقل
        val scroll = view.findViewById<View>(R.id.scroll)
        val floor = (48 * resources.displayMetrics.density).toInt()
        scroll.setPadding(0, 0, 0, floor)
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { v, insets ->
            val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            v.setPadding(0, 0, 0, maxOf(floor, nav + floor / 2))
            insets
        }
        build()
        built = true
    }

    override fun onResume() {
        super.onResume()
        if (built) {
            content.removeAllViews()
            build()
        }
    }

    protected abstract fun build()

    protected fun rerender() {
        if (::content.isInitialized) {
            content.removeAllViews()
            build()
        }
    }
}
