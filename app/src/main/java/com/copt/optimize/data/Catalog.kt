package com.copt.optimize.data

import android.content.Context
import org.json.JSONArray

/** 单条功能项：来自三个上游模块之一，键名与偏好文件保持上游原样，写进去就能被对应 Hook 读到。 */
data class Feature(
    val src: String,      // L / O / C17
    val group: String,    // 上游页面或作用域
    val pkg: String,      // 作用包
    val prefs: String,    // 偏好文件
    val type: String,     // switch / list / slider / string / number
    val key: String,
    val title: String,
    val default: String,
    val values: List<String> = emptyList(),
    val labels: List<String> = emptyList(),
    val min: Float = 0f,
    val max: Float = 100f,
)

object Catalog {

    private var cache: List<Feature>? = null

    fun load(context: Context): List<Feature> {
        cache?.let { return it }
        val text = runCatching {
            context.assets.open("copt_catalog.json").bufferedReader().use { it.readText() }
        }.getOrNull().orEmpty()
        val list = ArrayList<Feature>(1024)
        if (text.isNotBlank()) {
            runCatching {
                val array = JSONArray(text)
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    list += Feature(
                        src = o.optString("s"),
                        group = o.optString("g"),
                        pkg = o.optString("p"),
                        prefs = o.optString("f"),
                        type = o.optString("t", "switch"),
                        key = o.optString("k"),
                        title = o.optString("n").ifBlank { o.optString("k") },
                        default = o.optString("d"),
                        values = splitList(o.optString("v")),
                        labels = splitList(o.optString("l")),
                        min = o.optString("mn").toFloatOrNull() ?: 0f,
                        max = o.optString("mx").toFloatOrNull() ?: 100f,
                    )
                }
            }
        }
        cache = list
        return list
    }

    private fun splitList(raw: String): List<String> =
        if (raw.isBlank()) emptyList() else raw.split('|')

    /** 作用包的中文名，用于分组标题。 */
    fun packageLabel(pkg: String): String = when (pkg.substringBefore(',')) {
        "com.android.systemui" -> "状态栏与系统界面"
        "com.android.settings" -> "系统设置"
        "com.android.launcher" -> "桌面"
        "com.android.phone" -> "电话与网络"
        "system" -> "系统框架"
        "com.oplus.battery" -> "电池"
        "com.oplus.games" -> "游戏助手"
        "com.oplus.screenshot" -> "截屏"
        "com.oplus.securitypermission" -> "权限管理"
        "com.coloros.phonemanager" -> "手机管家"
        "com.heytap.browser" -> "浏览器"
        "com.heytap.themestore" -> "主题商店"
        "com.oplus.aod" -> "息屏显示"
        "com.oplus.euicc" -> "eSIM"
        else -> pkg.substringBefore(',')
    }

    fun sourceLabel(src: String): String = when (src) {
        "L" -> "LuckyTool"
        "O" -> "ONextBox"
        else -> "StatusC17"
    }
}