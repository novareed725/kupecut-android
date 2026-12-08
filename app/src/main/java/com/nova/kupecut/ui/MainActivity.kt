package com.nova.kupecut.ui

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.nova.kupecut.R

class MainActivity : AppCompatActivity() {

    private lateinit var nav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        setContentView(R.layout.activity_main)
        nav = findViewById(R.id.nav)
        nav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dashboard -> showRoot(DashboardFragment())
                R.id.nav_projects -> showRoot(ProjectsFragment())
                R.id.nav_quick -> showRoot(SoonFragment.newInstance("تقطيع سريع"))
                R.id.nav_settings -> showRoot(SettingsFragment())
            }
            true
        }
        if (savedInstanceState == null) {
            nav.selectedItemId = R.id.nav_dashboard
        }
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
