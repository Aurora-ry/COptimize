package com.copt.optimize.ui

import android.content.Context
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.mi.onextbox.ui.settings.SettingsCardRow
import com.mi.onextbox.ui.settings.SettingsGroup
import com.mi.onextbox.ui.settings.SettingsSection
import com.mi.onextbox.ui.settings.SettingsToggleRow
import dev.puitheme.SettingsCatalog
import dev.puitheme.StatusBarSettings

/**
 * StatusC17 的条目（原 StatusBar / 通知 / 控制中心 / 锁屏 / 其它），
 * 直接按 [SettingsCatalog] 的组分类并入整合页，读写走 [StatusBarSettings.preferences]。
 */
private val c17CategoryByGroup = mapOf(
    "statusbar" to 0,
    "notification" to 2,
    "control_center" to 2,
    "lockscreen" to 4,
    "other" to 3,
)

private val c17GroupTitles = mapOf(
    "statusbar" to "状态栏",
    "notification" to "通知栏",
    "control_center" to "控制中心",
    "lockscreen" to "锁屏",
    "other" to "其他增强",
)

@Composable
fun CoptC17Section(category: Int) {
    val context = LocalContext.current
    val groups = remember(category) {
        SettingsCatalog.allItems()
            .filter { c17CategoryByGroup[it.groupId] == category }
            .groupBy { it.groupId }
    }
    if (groups.isEmpty()) return
    groups.forEach { (groupId, items) ->
        SettingsSection("C17 · ${c17GroupTitles[groupId] ?: groupId}")
        SettingsGroup {
            items.forEachIndexed { index, item ->
                C17Row(
                    item = item,
                    hasDividerAbove = index > 0,
                    hasDividerBelow = index < items.lastIndex,
                )
            }
        }
    }
}

@Composable
private fun C17Row(item: SettingsCatalog.Item, hasDividerAbove: Boolean, hasDividerBelow: Boolean) {
    val context = LocalContext.current
    val prefs = remember { StatusBarSettings.preferences(context) }
    var reload by remember { mutableStateOf(0) }
    val current = remember(item.key, reload) { prefs.all[item.key] }

    if (item.type == SettingsCatalog.BOOLEAN) {
        var checked by remember(item.key, current) { mutableStateOf(current as? Boolean ?: false) }
        SettingsToggleRow(
            title = item.title.orEmpty(),
            summary = item.description.orEmpty(),
            checked = checked,
            onCheckedChange = { value ->
                checked = value
                c17Write(context, item.key, value)
            },
            hasDividerAbove = hasDividerAbove,
            hasDividerBelow = hasDividerBelow,
        )
        return
    }

    var editing by remember { mutableStateOf(false) }
    val text = when (val value = current) {
        null -> ""
        is Float -> if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
        else -> value.toString()
    }
    SettingsCardRow(
        title = item.title.orEmpty(),
        summary = buildString {
            append(item.description.orEmpty())
            if (text.isNotEmpty()) {
                if (isNotEmpty()) append(" · ")
                append("当前 ").append(text)
                if (item.unit.orEmpty().isNotEmpty()) append(item.unit)
            }
        },
        showArrow = item.type != SettingsCatalog.COLOR && item.type != SettingsCatalog.FONT &&
            item.type != SettingsCatalog.IMAGE,
        hasDividerAbove = hasDividerAbove,
        hasDividerBelow = hasDividerBelow,
        onClick = { if (item.type != SettingsCatalog.COLOR) editing = true },
    )
    if (editing) {
        var input by remember { mutableStateOf(text) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(item.title) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    label = { Text("取值") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = input.trim()
                    when {
                        item.type == SettingsCatalog.NUMERIC -> {
                            val number = trimmed.toFloatOrNull()
                            if (number != null) {
                                if (current is Int && number == number.toInt().toFloat()) {
                                    c17Write(context, item.key, number.toInt())
                                } else {
                                    c17Write(context, item.key, number)
                                }
                                reload++
                            }
                        }
                        trimmed.isNotEmpty() -> {
                            c17Write(context, item.key, trimmed)
                            reload++
                        }
                    }
                    editing = false
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("取消") } },
        )
    }
}

private fun c17Write(context: Context, key: String, value: Any) {
    val editor = StatusBarSettings.preferences(context).edit()
    when (value) {
        is Boolean -> editor.putBoolean(key, value)
        is Int -> editor.putInt(key, value)
        is Float -> editor.putFloat(key, value)
        is Long -> editor.putLong(key, value)
        is String -> editor.putString(key, value)
        else -> return
    }
    editor.apply()
}