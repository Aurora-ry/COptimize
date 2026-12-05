package com.copt.optimize.data

import dev.puitheme.SettingsCatalog

/**
 * StatusC17 的功能目录直接来自它自己的 SettingsCatalog（公开 API），
 * 不再靠正则猜键：标题、类型、取值范围、可选项都是上游的真实定义。
 *
 * 颜色项（type=color）也纳入目录：宿主按 `getInt(key)` + `getBoolean(key_custom_alpha)` 读，
 * 界面用取色对话框写同样的两个键。字体、图片走 C17 自己的素材库（导入/裁剪都在一起），
 * 本目录只标记类型，点击时打开它的外观编辑器，避免两套素材库互相打架。
 */
object C17Catalog {

    data class Entry(
        val key: String,
        val title: String,
        val description: String,
        val type: String,
        val groupId: String,
        val min: Float,
        val max: Float,
        val step: Float,
        val values: List<String>,
        val labels: List<String>,
        val defaultValue: String,
        /** 颜色项的出厂值（ARGB），非颜色项忽略 */
        val defaultColor: Int = 0,
        /** 颜色项是否跟随自定义透明度（键名固定是 key + "_custom_alpha"） */
        val alphaKey: String = "",
    )

    /** 颜色/字体/图片的标题重名（浅色与深色共用一套文案），区分一下才不会点错。 */
    private fun colorSuffix(key: String): String = when {
        key.endsWith("_light") || key.contains("_light_") -> " · 浅色"
        key.endsWith("_dark") || key.contains("_dark_") -> " · 深色"
        else -> ""
    }

    fun all(): List<Entry> = runCatching {
        SettingsCatalog.allItems()
            .map { item ->
                val type = item.type.orEmpty()
                Entry(
                    key = item.key,
                    title = item.title + if (type == "color") colorSuffix(item.key) else "",
                    description = item.description.orEmpty(),
                    type = type,
                    groupId = item.groupId.orEmpty(),
                    min = item.min,
                    max = item.max,
                    step = item.step,
                    values = item.values?.toList().orEmpty(),
                    labels = item.labels?.toList().orEmpty(),
                    defaultValue = item.defaultValue?.toString().orEmpty(),
                    defaultColor = (item.defaultValue as? Number)?.toInt()
                        ?: item.defaultValue?.toString()?.toLongOrNull()?.toInt()
                        ?: 0xFF000000.toInt(),
                    alphaKey = if (type == "color") item.key + "_custom_alpha" else "",
                )
            }
    }.getOrDefault(emptyList())
}