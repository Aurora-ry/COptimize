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

    /**
     * 和 ONextBox 原生条目**同一件事**的 LuckyTool 条目。
     *
     * 三套模块合到一起之后，同一个功能会从两个来源各出一条：O 的原生页里有一条（O 自己的
     * Hook 真正在跑），我们追加的区块里又有一条（L 的键、L 的 Hook）。用户看到的就是
     * 「一样的功能出现两遍、还来自不同的软件」。这里把重复的那条隐藏掉，只保留 O 那条，
     * 分类和计数也一起按合并后的结果算。
     *
     * 判断标准只有一条：两边的开关改的是同一个系统行为。
     */
    private val mergedIntoOnext: Set<String> = setOf(
        // 安装包校验 / 核心破解（L 的 core_patch 与 O 的 framework.corepatch 一一对应）
        "bypass_verification",
        "bypass_digest",
        "bypass_exact_sig_match",
        "bypass_shared_user",
        "bypass_resource_arsc_restrictions",
        "allow_hidden_apis_for_system_apps",
        "disable_verification_agent",
        "downgrade",
        "allow_downgrade_install",
        "disable_malicious_app_intercept",
        // 通知清理
        "remove_statusbar_top_notification",
        "remove_vpn_active_notification",
        "remove_statusbar_devmode",
        "remove_charging_completed",
        "remove_flashlight_open_notification",
        "remove_app_high_battery_consumption_warning",
        "remove_high_performance_mode_notifications",
        "remove_do_not_disturb_mode_notification",
        "remove_gt_mode_notification",
        "remove_notifications_for_mute_notifications",
        "remove_notification_cleanup_button",
        // 状态栏
        "statusbar_icon_order_enabled",
        "hide_icon_when_bluetooth_not_connected",
        "remove_wifi_data_inout",
        "remove_mobile_data_inout",
        "hide_non_network_card_icon",
        // 控制中心
        "enable_control_center_progress_percent_display",
        "remove_control_center_edit_button",
        "remove_control_center_settings_button",
        "remove_control_center_more_button",
        "remove_control_center_carriers",
        // 音量
        "enable_volume_bar_percent_display",
        "disable_volume_bar_thickness_effect",
        "disable_headphone_high_volume_warning",
        "disable_high_volume_warning_notifications",
        // 桌面
        "disable_auto_switch_last_task",
        "long_press_app_icon_open_app_details",
        "remove_app_shortcut_badge",
        "remove_app_work_badge",
        "remove_app_clone_badge",
        "remove_folder_name_input_limit",
        "enable_display_app_update_dot",
        "remove_recent_task_list_clear_button",
        "force_enable_recent_task_memory_display",
        "disable_long_press_app_icon_secondary_menu",
        "enable_docker_background",
        "force_enable_docker_background_blur",
        "launcher_layout_enable",
        // 设置
        "force_display_process_management",
        "auto_unlock_restricted_settings",
        "force_display_auto_launch_jump_option",
        "force_display_bottom_google_settings",
        "remove_top_account_display",
        "disable_cn_special_edition_setting",
        "enable_extra_brightness",
        "remove_settings_bottom_laboratory",
    )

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
                    val src = o.optString("s")
                    val key = o.optString("k")
                    // 和 O 原生条目重复的 L 条目不再单独出现，避免一件事两个开关。
                    if (src == "L" && key in mergedIntoOnext) continue
                    list += Feature(
                        src = src,
                        group = o.optString("g"),
                        pkg = o.optString("p"),
                        prefs = o.optString("f"),
                        type = o.optString("t", "switch"),
                        key = key,
                        title = o.optString("n").ifBlank { key },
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