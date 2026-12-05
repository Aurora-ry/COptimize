package com.copt.optimize.ui

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mi.onextbox.ui.settings.SettingsCardRow
import com.mi.onextbox.ui.settings.SettingsGroup
import com.mi.onextbox.ui.settings.SettingsSection
import com.mi.onextbox.ui.settings.SettingsToggleRow
import dev.puitheme.SettingsCatalog
import dev.puitheme.StatusBarSettings

/**
 * StatusC17（原 c17-statusbar）独立入口页。
 *
 * 条目直接取自 [SettingsCatalog] 的原始分组（状态栏 / 通知栏 / 控制中心 / 锁屏 / 其它），
 * 读写走 [StatusBarSettings.preferences]，也就是 C17 模块自己用的那份 SharedPreferences，
 * 所以这里改完 C17 那边立刻生效。
 */
@Composable
fun CoptC17Page() {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    val groups = remember { SettingsCatalog.groups().filter { it.items.isNotEmpty() } }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        singleLine = true,
        label = { Text("搜索 C17 功能") },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    )

    groups.forEach { group ->
        val items = group.items.filter { item ->
            query.isBlank() ||
                item.title.orEmpty().contains(query, true) ||
                item.key.contains(query, true) ||
                item.section.orEmpty().contains(query, true)
        }
        if (items.isEmpty()) return@forEach
        SettingsSection("C17 · " + group.title.orEmpty())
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

    if (item.type == SettingsCatalog.BOOLEAN) {
        val current = remember(item.key, reload) { prefs.all[item.key] as? Boolean ?: false }
        SettingsToggleRow(
            title = item.title.orEmpty(),
            summary = item.description.orEmpty(),
            checked = current,
            onCheckedChange = { value ->
                c17Write(context, item.key, value)
                reload++
            },
            hasDividerAbove = hasDividerAbove,
            hasDividerBelow = hasDividerBelow,
        )
        return
    }

    val value = remember(item.key, reload) { prefs.all[item.key] }
    val text = when (val raw = value) {
        null -> ""
        is Float -> if (raw == raw.toInt().toFloat()) raw.toInt().toString() else raw.toString()
        else -> raw.toString()
    }
    val editable = item.type != SettingsCatalog.COLOR &&
        item.type != SettingsCatalog.FONT &&
        item.type != SettingsCatalog.IMAGE
    var editing by remember { mutableStateOf(false) }

    SettingsCardRow(
        title = item.title.orEmpty(),
        summary = buildString {
            if (!item.description.isNullOrEmpty()) append(item.description)
            if (text.isNotEmpty()) {
                if (isNotEmpty()) append(" · ")
                append("当前 ").append(text)
                if (!item.unit.isNullOrEmpty()) append(item.unit)
            }
        },
        showArrow = editable,
        hasDividerAbove = hasDividerAbove,
        hasDividerBelow = hasDividerBelow,
        onClick = {
            if (!editable) return@SettingsCardRow
            if (item.type == SettingsCatalog.OPTIONS && item.values.isNotEmpty()) {
                val index = item.values.indexOf(text)
                val next = item.values[(index + 1).mod(item.values.size)]
                c17Write(context, item.key, next)
                reload++
            } else {
                editing = true
            }
        },
    )

    if (editing) {
        var input by remember { mutableStateOf(text) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(item.title.orEmpty()) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    label = {
                        Text(
                            if (item.type == SettingsCatalog.NUMERIC) {
                                "数值 ${trimNumber(item.min)} ~ ${trimNumber(item.max)}"
                            } else {
                                "取值"
                            },
                        )
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = input.trim()
                    when {
                        item.type == SettingsCatalog.NUMERIC -> {
                            val number = trimmed.toFloatOrNull()
                            if (number != null) {
                                if (value is Int && number == number.toInt().toFloat()) {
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

private fun trimNumber(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()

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
    editor.commit()
    // C17 的宿主进程是靠 SettingsProvider 的变更通知刷新的：只写 prefs 不 notify，
    // 开关看起来“存住了”但系统界面不会重新读。这里补一次通知，改动立刻生效。
    runCatching {
        context.contentResolver.notifyChange(
            android.net.Uri.parse(StatusBarSettings.CONTENT_URI),
            null,
        )
    }
}