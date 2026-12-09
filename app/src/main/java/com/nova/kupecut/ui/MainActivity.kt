package com.nova.kupecut.ui

import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.nova.kupecut.R
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.DemoData
import com.nova.kupecut.data.Prefs
import com.nova.kupecut.data.ProjectStatus
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec

class MainActivity : AppCompatActivity() {

    private lateinit var drawer: androidx.drawerlayout.widget.DrawerLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        setContentView(R.layout.activity_main)
        drawer = findViewById(R.id.drawer)

        // زرار الرجوع: يقفل القايمة لو مفتوحة، وبعدها يرجّع خطوة واحدة، وبعدها يرجع
        // للوحة التحكم، وبعدها بس يقفل التطبيق
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    drawer.isDrawerOpen(androidx.core.view.GravityCompat.END) -> drawer.closeDrawers()
                    supportFragmentManager.backStackEntryCount > 0 -> supportFragmentManager.popBackStack()
                    else -> {
                        val current = supportFragmentManager.findFragmentById(R.id.container)
                        if (current !is DashboardFragment) showRoot(DashboardFragment()) else {
                            isEnabled = false
                            onBackPressedDispatcher.onBackPressed()
                            isEnabled = true
                        }
                    }
                }
            }
        })

        // سطور القايمة بتفتح الشاشة فوق اللي إحنا فيها، فالرجوع بيرجّع خطوة واحدة بس
        fun row(id: Int, f: () -> Unit) {
            findViewById<View>(id).setOnClickListener {
                drawer.closeDrawers()
                f()
            }
        }
        row(R.id.rowProjects) { open(ProjectsFragment()) }
        row(R.id.rowCutting) {
            // الأولوية لمشروع «تقطيع جاهز للتجربة» اللي في البيانات التجريبية
            val p = Data.projects.firstOrNull { it.name == DemoData.CUTTING_PROJECT }
                ?: Data.projects.firstOrNull()
            if (p == null) open(SoonFragment.newInstance("التقطيع"))
            else open(CutFragment.forProject(p.id))
        }
        row(R.id.rowDesigner) { open(DesignerFragment()) }
        row(R.id.rowSettings) { open(SettingsFragment()) }

        // بيانات تجريبية جاهزة (مفتاح واحد في DemoData.ENABLED) — مش بتلمس مشاريع المستخدم
        DemoData.seedIfNeeded(this)

        if (savedInstanceState == null) {
            if (intent.getBooleanExtra("seed", false)) seedDemo()
            showRoot(DashboardFragment())
        }
    }

    /**
     * بيانات تجريبية للتصوير والاختبار بس — بتشتغل في نسخة الـdebug فقط.
     */
    private fun seedDemo() {
        val debuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!debuggable) return
        Data.ensure(this)
        val p = Data.newProject("مطبخ تجريبي", "عميل تجريبي", "بيانات تجريبية للتصوير")
        p.status = ProjectStatus.CUTTING
        p.units.add(UnitSpec(type = UnitTypes.GROUND, width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2))
        p.units.add(UnitSpec(type = UnitTypes.WALL_FIXED, width = 70.0, height = 70.0, depth = 35.0, shelfCount = 1, doorCount = 2, fixedPart = 30.0))
        p.units.add(UnitSpec(type = UnitTypes.DRAWERS, width = 100.0, height = 80.0, depth = 60.0, drawerCount = 3, drawerHeight = 20.0))
        p.units.add(UnitSpec(type = UnitTypes.GROUND, width = 1.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2))
        p.units.add(UnitSpec(type = UnitTypes.SINK, width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2))
        p.units.add(UnitSpec(type = UnitTypes.SINK_FIXED, width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2, fixedPart = 0.0))
        // وحدة من كل نوع محسوب — عشان الصور توري إن لكل نوع صفحة وجدول ورسمة وPDF
        val allTypes = Data.newProject("كل الأنواع", "فحص", "وحدة من كل نوع محسوب")
        UnitTypes.supported.forEach { key ->
            val c = UnitTypes.fixedCounts(key)
            allTypes.units.add(
                UnitSpec(
                    type = key,
                    width = 100.0,
                    height = 80.0,
                    depth = 60.0,
                    shelfCount = if (UnitTypes.hasShelves(key)) 2 else (c?.first ?: 0),
                    doorCount = if (UnitTypes.hasDoors(key)) 2 else (c?.second ?: 0),
                    drawerCount = if (UnitTypes.hasDrawers(key)) 3 else (c?.third ?: 0),
                    fixedPart = 30.0,
                    drawerHeight = if (key.startsWith("dressing")) 20.0 else 15.0,
                    ovenHeight = 55.0,
                    microwaveHeight = 35.0,
                    ventHeight = 75.0,
                    flipHeight = 30.0
                )
            )
        }
        val big = Data.newProject("مشروع كبير للاختبار", "اختبار", "اختبار تصدير PDF على أكتر من صفحة")
        for (i in 1..40) {
            big.units.add(UnitSpec(type = UnitTypes.GROUND, width = 60.0 + i, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2))
        }
        Data.save(this)
        Prefs.setLastProjectId(this, p.id)
    }

    /**
     * فتح شاشة من القايمة الجانبية: بتتحط فوق اللي إحنا فيه،
     * فالرجوع بيرجّع للشاشة اللي قبلها مش بيقفل التطبيق.
     */
    fun open(f: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, f)
            .addToBackStack(null)
            .commit()
    }

    fun showRoot(f: Fragment) {
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        supportFragmentManager.beginTransaction().replace(R.id.container, f).commit()
    }

    fun openDrawer() {
        drawer.openDrawer(androidx.core.view.GravityCompat.END)
    }

    fun closeDrawer() {
        drawer.closeDrawers()
    }

    fun push(f: Fragment) {
        supportFragmentManager.beginTransaction().replace(R.id.container, f).addToBackStack(null).commit()
    }

    fun back() {
        if (supportFragmentManager.backStackEntryCount > 0) supportFragmentManager.popBackStack()
    }
}
