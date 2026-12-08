package com.nova.kupecut.data

import android.content.Context

/** حفظ وقراءة إعدادات التقطيع على الجهاز (من غير نت). */
object SettingsStore {

    private const val PREFS = "kupecut_settings"

    fun load(ctx: Context): AppSettings {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val d = AppSettings()
        if (!p.contains("assemblyMethod")) return d
        return AppSettings(
            assemblyMethod = p.getString("assemblyMethod", d.assemblyMethod)!!,
            handleType = p.getString("handleType", d.handleType)!!,
            handleProfileHeight = p.getFloat("handleProfileHeight", d.handleProfileHeight.toFloat()).toDouble(),
            chassisHandleDrop = p.getFloat("chassisHandleDrop", d.chassisHandleDrop.toFloat()).toDouble(),
            counterThickness = p.getFloat("counterThickness", d.counterThickness.toFloat()).toDouble(),
            mirrorWidth = p.getFloat("mirrorWidth", d.mirrorWidth.toFloat()).toDouble(),
            backDeduction = p.getFloat("backDeduction", d.backDeduction.toFloat()).toDouble(),
            backClearance = p.getFloat("backClearance", d.backClearance.toFloat()).toDouble(),
            shelfDepthDeduction = p.getFloat("shelfDepthDeduction", d.shelfDepthDeduction.toFloat()).toDouble(),
            doorWidthDeduction = p.getFloat("doorWidthDeduction", d.doorWidthDeduction.toFloat()).toDouble(),
            groundDoorHeightDeduction = p.getFloat("groundDoorHeightDeduction", d.groundDoorHeightDeduction.toFloat()).toDouble(),
            upperDoorHeightDeduction = p.getFloat("upperDoorHeightDeduction", d.upperDoorHeightDeduction.toFloat()).toDouble(),
            edgeBandingWastePerSize = p.getFloat("edgeBandingWastePerSize", d.edgeBandingWastePerSize.toFloat()).toDouble(),
            edgeOverlap = p.getFloat("edgeOverlap", d.edgeOverlap.toFloat()).toDouble(),
            routerThickness = p.getFloat("routerThickness", d.routerThickness.toFloat()).toDouble(),
            routerDistance = p.getFloat("routerDistance", d.routerDistance.toFloat()).toDouble(),
            routerDepth = p.getFloat("routerDepth", d.routerDepth.toFloat()).toDouble(),
            boardThicknessDefault = p.getFloat("boardThicknessDefault", d.boardThicknessDefault.toFloat()).toDouble(),
            kerfMm = p.getFloat("kerfMm", d.kerfMm.toFloat()).toDouble(),
            minRemnantCm = p.getFloat("minRemnantCm", d.minRemnantCm.toFloat()).toDouble(),
            trimCm = p.getFloat("trimCm", d.trimCm.toFloat()).toDouble(),
            sheetSizeM2 = p.getFloat("sheetSizeM2", d.sheetSizeM2.toFloat()).toDouble(),
            rabwaEnabled = p.getBoolean("rabwaEnabled", d.rabwaEnabled),
            codeBasic = p.getString("codeBasic", d.codeBasic)!!,
            codeAdd1 = p.getString("codeAdd1", d.codeAdd1)!!,
            codeAdd2 = p.getString("codeAdd2", d.codeAdd2)!!,
            edgeMapGroundBase = p.getString("edgeMapGroundBase", d.edgeMapGroundBase)!!,
            edgeMapWallBase = p.getString("edgeMapWallBase", d.edgeMapWallBase)!!,
            edgeMapFrontMirror = p.getString("edgeMapFrontMirror", d.edgeMapFrontMirror)!!,
            edgeMapBackMirror = p.getString("edgeMapBackMirror", d.edgeMapBackMirror)!!,
            edgeMapGroundSides = p.getString("edgeMapGroundSides", d.edgeMapGroundSides)!!,
            edgeMapWallSides = p.getString("edgeMapWallSides", d.edgeMapWallSides)!!,
            edgeMapDoor = p.getString("edgeMapDoor", d.edgeMapDoor)!!,
            edgeMapDummySide = p.getString("edgeMapDummySide", d.edgeMapDummySide)!!,
            edgeMapShelf = p.getString("edgeMapShelf", d.edgeMapShelf)!!,
            edgeMapDrawerWidth = p.getString("edgeMapDrawerWidth", d.edgeMapDrawerWidth)!!,
            edgeMapDrawerDepth = p.getString("edgeMapDrawerDepth", d.edgeMapDrawerDepth)!!
        )
    }

    fun save(ctx: Context, s: AppSettings) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            putString("assemblyMethod", s.assemblyMethod)
            putString("handleType", s.handleType)
            putFloat("handleProfileHeight", s.handleProfileHeight.toFloat())
            putFloat("chassisHandleDrop", s.chassisHandleDrop.toFloat())
            putFloat("counterThickness", s.counterThickness.toFloat())
            putFloat("mirrorWidth", s.mirrorWidth.toFloat())
            putFloat("backDeduction", s.backDeduction.toFloat())
            putFloat("backClearance", s.backClearance.toFloat())
            putFloat("shelfDepthDeduction", s.shelfDepthDeduction.toFloat())
            putFloat("doorWidthDeduction", s.doorWidthDeduction.toFloat())
            putFloat("groundDoorHeightDeduction", s.groundDoorHeightDeduction.toFloat())
            putFloat("upperDoorHeightDeduction", s.upperDoorHeightDeduction.toFloat())
            putFloat("edgeBandingWastePerSize", s.edgeBandingWastePerSize.toFloat())
            putFloat("edgeOverlap", s.edgeOverlap.toFloat())
            putFloat("routerThickness", s.routerThickness.toFloat())
            putFloat("routerDistance", s.routerDistance.toFloat())
            putFloat("routerDepth", s.routerDepth.toFloat())
            putFloat("boardThicknessDefault", s.boardThicknessDefault.toFloat())
            putFloat("kerfMm", s.kerfMm.toFloat())
            putFloat("minRemnantCm", s.minRemnantCm.toFloat())
            putFloat("trimCm", s.trimCm.toFloat())
            putFloat("sheetSizeM2", s.sheetSizeM2.toFloat())
            putBoolean("rabwaEnabled", s.rabwaEnabled)
            putString("codeBasic", s.codeBasic)
            putString("codeAdd1", s.codeAdd1)
            putString("codeAdd2", s.codeAdd2)
            putString("edgeMapGroundBase", s.edgeMapGroundBase)
            putString("edgeMapWallBase", s.edgeMapWallBase)
            putString("edgeMapFrontMirror", s.edgeMapFrontMirror)
            putString("edgeMapBackMirror", s.edgeMapBackMirror)
            putString("edgeMapGroundSides", s.edgeMapGroundSides)
            putString("edgeMapWallSides", s.edgeMapWallSides)
            putString("edgeMapDoor", s.edgeMapDoor)
            putString("edgeMapDummySide", s.edgeMapDummySide)
            putString("edgeMapShelf", s.edgeMapShelf)
            putString("edgeMapDrawerWidth", s.edgeMapDrawerWidth)
            putString("edgeMapDrawerDepth", s.edgeMapDrawerDepth)
            apply()
        }
    }

    fun reset(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
