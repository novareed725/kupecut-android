package com.nova.kupecut.ui

import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.nova.kupecut.R
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.Prefs
import com.nova.kupecut.data.ProjectStatus
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec

class MainActivity : AppCompatActivity() {

    private lateinit var nav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        setContentView(R.layout.activity_main)
        nav = findViewById(R.id.nav)
        nav.itemActiveIndicatorColor = android.content.res.ColorStateList.valueOf(
            androidx.core.content.ContextCompat.getColor(this, R.color.accent_soft)
        )
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        val colors = intArrayOf(
            androidx.core.content.ContextCompat.getColor(this, R.color.brand),
            androidx.core.content.ContextCompat.getColor(this, R.color.ink_soft)
        )
        nav.itemIconTintList = android.content.res.ColorStateList(states, colors)
        nav.itemTextColor = android.content.res.ColorStateList(states, colors)
        nav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dashboard -> showRoot(DashboardFragment())
                R.id.nav_projects -> showRoot(ProjectsFragment())
                R.id.nav_quick -> showRoot(SoonFragment.newInstance("تقطيع سريع"))
                R.id.nav_designer -> showRoot(DesignerFragment())
                R.id.nav_settings -> showRoot(SettingsFragment())
            }
            true
        }
        if (savedInstanceState == null) {
            if (intent.getBooleanExtra("seed", false)) seedDemo()
            nav.selectedItemId = R.id.nav_dashboard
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

    fun showRoot(f: Fragment) {
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        supportFragmentManager.beginTransaction().replace(R.id.container, f).commit()
    }

    fun selectTab(itemId: Int) {
        nav.selectedItemId = itemId
    }

    fun push(f: Fragment) {
        supportFragmentManager.beginTransaction().replace(R.id.container, f).addToBackStack(null).commit()
    }

    fun back() {
        if (supportFragmentManager.backStackEntryCount > 0) supportFragmentManager.popBackStack()
    }
}
