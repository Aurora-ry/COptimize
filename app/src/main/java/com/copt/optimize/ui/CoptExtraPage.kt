package com.copt.optimize.ui

import androidx.compose.foundation.layout.Column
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
import com.copt.optimize.data.Catalog
import com.copt.optimize.data.Feature
import com.copt.optimize.data.PrefsBridge
import com.mi.onextbox.ui.settings.SettingsCardRow
import com.mi.onextbox.ui.settings.SettingsGroup
import com.mi.onextbox.ui.settings.SettingsSection
import com.mi.onextbox.ui.settings.SettingsToggleRow

/**
 * C优化整合页：LuckyTool + StatusC17 的条目，按 O 的卡片样式渲染。
 * category 与 core-onext 的 CoptExtraPages 分类顺序一致：
 * 0 状态栏/快捷开关，1 桌面/最近任务，2 系统界面/通知，3 系统设置/权限，4 锁屏/息屏，5 应用/游戏/相机
 *
 * inline = true 时以「追加到 O 详情页底部」的形式渲染：不显示搜索框，改为一个 C优化 分组标题。
 */
@Composable
fun CoptExtraPage(category: Int, inline: Boolean = false) {
    if (category == 6) {
        if (inline) {
            SettingsSection("C优化 · 模块与自检")
        }
        CoptModulePage()
        return
    }
    val context = LocalContext.current
    val all = remember { Catalog.load(context) }
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(all, category, query) {
        all.filter { feature ->
            coptCategoryOf(feature) == category &&
                (query.isBlank() ||
                    feature.title.contains(query, true) ||
                    feature.key.contains(query, true))
        }
    }
    val sections = remember(filtered) {
        filtered.groupBy { it.group }
            .toList()
            .sortedWith(compareBy({ it.first }, { -it.second.size }))
    }
    // 宿主页本身已经是可垂直滚动的 Column，这里必须用普通 Column，
    // 再套 LazyColumn 会因为无限高度约束直接抛 IllegalStateException。
    Column(modifier = Modifier.fillMaxWidth()) {
        if (inline) {
            SettingsSection("C优化 · ${coptCategoryTitle(category)}")
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                label = { Text("搜索功能") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        sections.forEach { (group, features) ->
            SettingsSection(coptGroupTitle(group))
            SettingsGroup {
                features.forEachIndexed { index, feature ->
                    CoptFeatureRow(
                        feature = feature,
                        hasDividerAbove = index > 0,
                        hasDividerBelow = index < features.lastIndex,
                    )
                }
            }
        }
        CoptC17Section(category)
    }
}

private fun coptCategoryTitle(category: Int): String = when (category) {
    0 -> "状态栏与快捷开关"
    1 -> "桌面与最近任务"
    2 -> "系统界面与通知"
    3 -> "系统设置与权限"
    4 -> "锁屏与息屏"
    5 -> "应用、游戏与相机"
    else -> "功能"
}

@Composable
private fun CoptFeatureRow(feature: Feature, hasDividerAbove: Boolean, hasDividerBelow: Boolean) {
    val context = LocalContext.current
    if (feature.type == "switch") {
        var checked by remember(feature.key, feature.prefs) {
            mutableStateOf(PrefsBridge.readBool(context, feature))
        }
        SettingsToggleRow(
            title = feature.title,
            summary = coptSourceLabel(feature),
            checked = checked,
            onCheckedChange = { value ->
                checked = value
                PrefsBridge.writeBool(context, feature, value)
            },
            hasDividerAbove = hasDividerAbove,
            hasDividerBelow = hasDividerBelow,
        )
        return
    }

    var current by remember(feature.key, feature.prefs) {
        mutableStateOf(currentValueText(context, feature))
    }
    var editing by remember { mutableStateOf(false) }
    SettingsCardRow(
        title = feature.title,
        summary = if (current.isBlank()) coptSourceLabel(feature) else "$current · ${coptSourceLabel(feature)}",
        showArrow = true,
        hasDividerAbove = hasDividerAbove,
        hasDividerBelow = hasDividerBelow,
        onClick = {
            if (feature.values.isNotEmpty()) {
                val next = nextListValue(feature, current)
                PrefsBridge.writeString(context, feature, next)
                current = next
            } else {
                editing = true
            }
        },
    )
    if (editing) {
        CoptValueDialog(
            feature = feature,
            initial = current,
            onDismiss = { editing = false },
            onConfirm = { text ->
                if (feature.type == "number" || feature.type == "slider") {
                    val number = text.toFloatOrNull()
                    if (number != null) {
                        PrefsBridge.writeNumber(context, feature, number)
                        current = formatNumber(number)
                    }
                } else {
                    PrefsBridge.writeString(context, feature, text)
                    current = text
                }
                editing = false
            },
        )
    }
}

@Composable
private fun CoptValueDialog(
    feature: Feature,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(feature.title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = {
                    Text(
                        if (feature.type == "number" || feature.type == "slider") {
                            "数值 ${formatNumber(feature.min)} ~ ${formatNumber(feature.max)}"
                        } else {
                            "取值"
                        },
                    )
                },
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text.trim()) }) { Text("保存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

private fun currentValueText(context: android.content.Context, feature: Feature): String =
    when (feature.type) {
        "number", "slider" -> formatNumber(PrefsBridge.readNumber(context, feature, feature.default.toFloatOrNull() ?: 0f))
        else -> PrefsBridge.readString(context, feature)
    }

private fun nextListValue(feature: Feature, current: String): String {
    val values = feature.values
    if (values.isEmpty()) return current
    val index = values.indexOf(current)
    return values[(index + 1).mod(values.size)]
}

private fun formatNumber(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString() else String.format("%.2f", value)

private fun coptSourceLabel(feature: Feature): String = when (feature.src) {
    "L" -> "LuckyTool"
    "O" -> "ONextBox"
    else -> "StatusC17"
}

/** 与 CoptExtraPages 的顺序严格一致。 */
private fun coptCategoryOf(feature: Feature): Int {
    val group = feature.group
    return when {
        group.startsWith("statusbar") -> 0
        group == "launcher" || group == "settings-launcher" ||
            group == "floating_window" || group == "launcher_backup" -> 1
        group == "systemui" || group == "framework" || group == "dialog_related" ||
            group == "sound_related" || group == "core_patch" -> 2
        group == "settings" || group == "oplus_settings" || group == "app" ||
            group == "application" || group == "android_related" -> 3
        group == "lock_screen" || group == "aod" || group == "finger_print_related" -> 4
        else -> 5
    }
}

private val COPT_GROUP_TITLES = mapOf(
    "statusbar" to "状态栏",
    "statusbar_layout" to "状态栏 · 布局与边距",
    "statusbar_clock" to "状态栏 · 时钟",
    "statusbar_battery" to "状态栏 · 电池",
    "statusbar_icon" to "状态栏 · 图标",
    "statusbar_network_speed" to "状态栏 · 网速",
    "statusbar_tiles" to "快捷开关",
    "statusbar_control_center" to "控制中心",
    "statusbar_notify" to "通知增强",
    "statusbar_notify_removal" to "通知清除与悬浮",
    "launcher" to "桌面",
    "settings-launcher" to "桌面 · 图标与布局",
    "launcher_backup" to "桌面 · 备份",
    "floating_window" to "小窗",
    "systemui" to "系统界面",
    "framework" to "系统框架",
    "dialog_related" to "对话框",
    "sound_related" to "声音与振动",
    "core_patch" to "核心修补",
    "settings" to "系统设置",
    "oplus_settings" to "系统设置 · 增强",
    "app" to "应用增强",
    "application" to "应用行为",
    "android_related" to "Android 组件",
    "lock_screen" to "锁屏",
    "aod" to "息屏显示",
    "finger_print_related" to "指纹",
    "oplus_games" to "游戏助手",
    "oplus_gallery" to "相册",
    "oplus_camera" to "相机",
    "oplus_battery" to "电池与充电",
    "oplus_file_manager" to "文件管理",
    "oplus_gesture" to "手势",
    "oplus_keyboard" to "输入法",
    "oplus_screenshot" to "截屏录屏",
    "oplus_smart_sidebar" to "智能侧边栏",
    "oplus_metis" to "智能服务",
    "oplus_ota" to "系统更新",
    "oplus_securityp_permission" to "权限管理",
    "oplus_permission_controller" to "权限控制器",
    "oplus_phone_manager" to "手机管家",
    "oplus_weather" to "天气",
    "oplus_browser" to "浏览器",
    "oplus_market" to "应用商店",
    "oplus_calendar" to "日历",
    "oplus_alarm_clock" to "闹钟",
    "oplus_oshare" to "互传",
    "oplus_search_box" to "全局搜索",
    "oplus_pictorial" to "画报",
    "oplus_eye_protect" to "护眼",
    "oplus_direct_ui" to "直达服务",
    "oplus_mms" to "短信",
    "oplus_my_devices" to "我的设备",
    "oplus_nfc" to "NFC",
    "oplus_tele_service" to "电话服务",
    "oplus_sound_recorder" to "录音",
    "oplus_speech_assist" to "语音助手",
    "oplus_wireless_settings" to "无线设置",
    "oplus_cloud_service" to "云服务",
    "oplus_beacon_link" to "设备互联",
    "oplus_rider_mode" to "骑行模式",
    "oplus_health" to "健康",
    "oplus_linker" to "跨端互联",
    "oplus_mcs" to "推送服务",
    "oplus_engineer_mode" to "工程模式",
    "theme_store" to "主题商店",
    "coui" to "界面材质",
    "miscellaneous" to "其他",
)

private fun coptGroupTitle(group: String): String = COPT_GROUP_TITLES[group] ?: if (group.isBlank()) "其他" else group