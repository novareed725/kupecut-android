package com.nova.kupecut.data

import android.content.Context
import com.nova.kupecut.model.Project
import com.nova.kupecut.model.UnitSpec
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** حفظ المشاريع والوحدات في ملف على الجهاز — التطبيق بيشتغل من غير نت. */
object ProjectStore {

    private const val FILE = "projects.json"

    fun load(ctx: Context): MutableList<Project> {
        val f = File(ctx.filesDir, FILE)
        if (!f.exists()) return mutableListOf()
        return try {
            val arr = JSONArray(f.readText())
            val out = mutableListOf<Project>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val units = mutableListOf<UnitSpec>()
                val ua = o.optJSONArray("units") ?: JSONArray()
                for (j in 0 until ua.length()) {
                    val u = ua.getJSONObject(j)
                    units.add(
                        UnitSpec(
                            type = u.optString("type", "ground"),
                            copies = u.optInt("copies", 1),
                            width = u.optDouble("width", 0.0),
                            height = u.optDouble("height", 0.0),
                            depth = u.optDouble("depth", 0.0),
                            shelfCount = u.optInt("shelfCount", 0),
                            doorCount = u.optInt("doorCount", 0),
                            fixedPart = u.optDouble("fixedPart", 0.0),
                            drawerCount = u.optInt("drawerCount", 0),
                            drawerHeight = u.optDouble("drawerHeight", 0.0),
                            ovenHeight = u.optDouble("ovenHeight", 0.0),
                            microwaveHeight = u.optDouble("microwaveHeight", 0.0),
                            ventHeight = u.optDouble("ventHeight", 0.0),
                            flipHeight = u.optDouble("flipHeight", 0.0),
                            width2 = u.optDouble("width2", 0.0),
                            depth2 = u.optDouble("depth2", 0.0),
                            shelfCount2 = u.optInt("shelfCount2", 0),
                            verticalCutDepth = u.optDouble("verticalCutDepth", 0.0),
                            horizontalCutDepth = u.optDouble("horizontalCutDepth", 0.0),
                            drawerUnitCount = u.optInt("drawerUnitCount", 0),
                            fillerWidth = u.optDouble("fillerWidth", 0.0),
                            verticalPartitionDepth = u.optDouble("verticalPartitionDepth", 0.0),
                            verticalPartitionHeight = u.optDouble("verticalPartitionHeight", 0.0),
                            horizontalPartitionDepth = u.optDouble("horizontalPartitionDepth", 0.0),
                            smallShelfWidth = u.optDouble("smallShelfWidth", 0.0),
                            smallShelfCount = u.optInt("smallShelfCount", 0),
                            largeShelfCount = u.optInt("largeShelfCount", 0),
                            upperDoorHeight = u.optDouble("upperDoorHeight", 0.0),
                            tandemLength = u.optDouble("tandemLength", 50.0),
                            faceHeight1 = u.optDouble("faceHeight1", 20.0),
                            faceHeight2 = u.optDouble("faceHeight2", 20.0),
                            faceHeight3 = u.optDouble("faceHeight3", 20.0),
                            slideLength = u.optDouble("slideLength", 50.0),
                            slideWidthDeduction = u.optDouble("slideWidthDeduction", 0.0),
                            doorType = u.optString("doorType", "hinged"),
                            chassisBoardType = u.optString("chassisBoardType", "basic"),
                            doorBoardType = u.optString("doorBoardType", "basic"),
                            backBoardType = u.optString("backBoardType", "basic"),
                            // ترقية: الوحدات القديمة اللي قبل ميزة السمك بتتختم ١٨ مم
                            boardThicknessMm = if (u.has("boardThicknessMm")) u.optDouble("boardThicknessMm", 18.0) else 18.0,
                            hasSink = u.optBoolean("hasSink", false),
                            cutMarks = readMarks(u.optJSONObject("cutMarks"))
                        )
                    )
                }
                out.add(
                    Project(
                        id = o.optString("id", ""),
                        name = o.optString("name", ""),
                        client = o.optString("client", ""),
                        description = o.optString("description", ""),
                        createdAt = o.optLong("createdAt", 0L),
                        updatedAt = o.optLong("updatedAt", 0L),
                        status = o.optString("status", "new"),
                        units = units
                    )
                )
            }
            out
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    private fun readMarks(o: JSONObject?): MutableMap<Int, Boolean> {
        val out = mutableMapOf<Int, Boolean>()
        if (o == null) return out
        o.keys().forEach { k ->
            k.toIntOrNull()?.let { if (o.optBoolean(k, false)) out[it] = true }
        }
        return out
    }

    fun save(ctx: Context, projects: List<Project>) {
        val arr = JSONArray()
        projects.forEach { p ->
            val o = JSONObject()
            o.put("id", p.id)
            o.put("name", p.name)
            o.put("client", p.client)
            o.put("description", p.description)
            o.put("createdAt", p.createdAt)
            o.put("updatedAt", p.updatedAt)
            o.put("status", p.status)
            val ua = JSONArray()
            p.units.forEach { u ->
                val uo = JSONObject()
                uo.put("type", u.type)
                uo.put("copies", u.copies)
                uo.put("width", u.width)
                uo.put("height", u.height)
                uo.put("depth", u.depth)
                uo.put("shelfCount", u.shelfCount)
                uo.put("doorCount", u.doorCount)
                uo.put("fixedPart", u.fixedPart)
                uo.put("drawerCount", u.drawerCount)
                uo.put("drawerHeight", u.drawerHeight)
                uo.put("ovenHeight", u.ovenHeight)
                uo.put("microwaveHeight", u.microwaveHeight)
                uo.put("ventHeight", u.ventHeight)
                uo.put("flipHeight", u.flipHeight)
                uo.put("width2", u.width2)
                uo.put("depth2", u.depth2)
                uo.put("shelfCount2", u.shelfCount2)
                uo.put("verticalCutDepth", u.verticalCutDepth)
                uo.put("horizontalCutDepth", u.horizontalCutDepth)
                uo.put("drawerUnitCount", u.drawerUnitCount)
                uo.put("fillerWidth", u.fillerWidth)
                uo.put("verticalPartitionDepth", u.verticalPartitionDepth)
                uo.put("verticalPartitionHeight", u.verticalPartitionHeight)
                uo.put("horizontalPartitionDepth", u.horizontalPartitionDepth)
                uo.put("smallShelfWidth", u.smallShelfWidth)
                uo.put("smallShelfCount", u.smallShelfCount)
                uo.put("largeShelfCount", u.largeShelfCount)
                uo.put("upperDoorHeight", u.upperDoorHeight)
                uo.put("tandemLength", u.tandemLength)
                uo.put("faceHeight1", u.faceHeight1)
                uo.put("faceHeight2", u.faceHeight2)
                uo.put("faceHeight3", u.faceHeight3)
                uo.put("slideLength", u.slideLength)
                uo.put("slideWidthDeduction", u.slideWidthDeduction)
                uo.put("doorType", u.doorType)
                uo.put("chassisBoardType", u.chassisBoardType)
                uo.put("doorBoardType", u.doorBoardType)
                uo.put("backBoardType", u.backBoardType)
                u.boardThicknessMm?.let { uo.put("boardThicknessMm", it) }
                uo.put("hasSink", u.hasSink)
                val marks = JSONObject()
                u.cutMarks.forEach { (k, v) -> if (v) marks.put(k.toString(), true) }
                uo.put("cutMarks", marks)
                ua.put(uo)
            }
            o.put("units", ua)
            arr.put(o)
        }
        try {
            File(ctx.filesDir, FILE).writeText(arr.toString())
        } catch (e: Exception) {
            // مفيش حاجة تتعمل — التطبيق بيفضل شغال في الذاكرة
        }
    }
}
