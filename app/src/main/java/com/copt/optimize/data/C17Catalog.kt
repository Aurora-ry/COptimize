package com.copt.optimize.data

import dev.puitheme.SettingsCatalog

/**
 * StatusC17 的功能目录直接来自它自己的 SettingsCatalog（公开 API），
 * 不再靠正则猜键：标题、类型、取值范围、可选项都是上游的真实定义。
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
    )

    fun all(): List<Entry> = runCatching {
        SettingsCatalog.allItems()
            .filter { it.type !in setOf("color", "font", "image") }
            .map { item ->
            Entry(
                key = item.key,
                title = item.title,
                description = item.description.orEmpty(),
                type = item.type.orEmpty(),
                groupId = item.groupId.orEmpty(),
                min = item.min,
                max = item.max,
                step = item.step,
                values = item.values?.toList().orEmpty(),
                labels = item.labels?.toList().orEmpty(),
                defaultValue = item.defaultValue?.toString().orEmpty(),
            )
        }
    }.getOrDefault(emptyList())
}