package com.mi.onextbox.ui.screens

import android.content.Context
import org.json.JSONObject

/**
 * C优化 自己的更新记录，随安装包一起发布（assets/copt_updates.json）。
 *
 * 之前「功能更新 / 更新内容」读的是 FeatureUpdatesCatalog 里写死的 ONextBox 原版列表
 * （EDITION 2026-10-29-r1、基线 17.0.0.96），发多少版都不会变，看起来就是「一直显示旧的原版」。
 * 现在统一从这里读：发版时只改这份 JSON，界面本版、历史版都跟着变。
 */
internal object CoptUpdateNotes {

    data class Item(val title: String, val summary: String)

    data class Entry(val version: String, val date: String, val items: List<Item>) {
        /** 纯文本形式，给「更新说明」页在网络上取不到时兜底。 */
        fun toPlainText(): String = buildString {
            append("版本 ")
            append(version)
            if (date.isNotBlank()) {
                append("（")
                append(date)
                append("）")
            }
            append('\n')
            items.forEach {
                append("\n• ")
                append(it.title)
                if (it.summary.isNotBlank()) {
                    append('\n')
                    append(it.summary)
                }
            }
        }
    }

    data class Snapshot(val edition: String, val entries: List<Entry>) {
        val totalItems: Int get() = entries.sumOf { it.items.size }

        fun entryOf(version: String): Entry? {
            val wanted = normalize(version)
            return entries.firstOrNull { normalize(it.version) == wanted }
        }

        private fun normalize(value: String): String =
            value.trim().trimStart('v', 'V', 'c', 'C').replace(' ', '-')
    }

    private val empty = Snapshot(edition = "", entries = emptyList())

    @Volatile
    private var cache: Snapshot? = null

    fun load(context: Context): Snapshot {
        cache?.let { return it }
        val text = runCatching {
            context.assets.open(ASSET).bufferedReader().use { it.readText() }
        }.getOrNull().orEmpty()
        val snapshot = if (text.isBlank()) empty else runCatching { parse(text) }.getOrDefault(empty)
        cache = snapshot
        return snapshot
    }

    /** 未读角标按 edition 判定：每次发版换 edition，角标就会重新出现一次。 */
    fun edition(context: Context, fallback: String): String =
        load(context).edition.ifBlank { fallback }

    private fun parse(text: String): Snapshot {
        val root = JSONObject(text)
        val array = root.optJSONArray("entries") ?: return empty
        val entries = ArrayList<Entry>(array.length())
        for (index in 0 until array.length()) {
            val entry = array.optJSONObject(index) ?: continue
            val version = entry.optString("v").trim()
            if (version.isEmpty()) continue
            val itemArray = entry.optJSONArray("items")
            val items = ArrayList<Item>(itemArray?.length() ?: 0)
            for (position in 0 until (itemArray?.length() ?: 0)) {
                val item = itemArray?.optJSONObject(position) ?: continue
                val title = item.optString("t").trim()
                if (title.isEmpty()) continue
                items += Item(title, item.optString("s").trim())
            }
            entries += Entry(version, entry.optString("d").trim(), items)
        }
        val edition = root.optString("edition").trim().ifBlank { entries.firstOrNull()?.version.orEmpty() }
        return Snapshot(edition, entries)
    }

    private const val ASSET = "copt_updates.json"
}