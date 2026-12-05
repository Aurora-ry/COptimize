package com.copt.optimize.ui

import androidx.compose.runtime.Composable
import com.copt.optimize.data.Feature
import com.mi.onextbox.ui.screens.FeaturePageMode

/**
 * 每条整合条目按「功能实际作用」归到 O 对应的详情页，而不是一律丢进「工具/更多」。
 *
 * 归类原则：看这个开关到底改的是哪个系统组件的行为——
 * 状态栏外观/图标/时钟/电池 → 状态栏各详情页；通知 → 通知中心；快捷开关 → 控制中心；
 * 桌面布局/图标 → 桌面详情页；锁屏/指纹 → 锁屏；小窗 → 小窗；音量 → 音量；
 * 应用安装与详情 → 设置·应用；各系统 App（相机/相册/游戏/浏览器/文件管理/天气/侧边栏/
 * 互传/主题商店/更新/键盘/截屏/画报/助手/工程模式/电池/手机管家/权限）→ 对应 App 页。
 */
private val COPT_GROUP_PAGE: Map<String, FeaturePageMode> = mapOf(
    // —— 状态栏 ——
    "" to FeaturePageMode.SystemUiIconOrder,
    "statusbar" to FeaturePageMode.SystemUiStatusBar,
    "statusbar_layout" to FeaturePageMode.SystemUiStatusBarLayout,
    "statusbar_clock" to FeaturePageMode.SystemUiClock,
    "statusbar_battery" to FeaturePageMode.SystemUiStatusBarBattery,
    "statusbar_icon" to FeaturePageMode.SystemUiIconOrder,
    "statusbar_network_speed" to FeaturePageMode.SystemUiStatusBarSpeed,
    "statusbar_tiles" to FeaturePageMode.SystemUiControlCenter,
    "statusbar_control_center" to FeaturePageMode.SystemUiControlCenter,
    "statusbar_notify" to FeaturePageMode.SystemUiNotificationCenter,
    "statusbar_notify_removal" to FeaturePageMode.NotificationRemoval,
    // —— 桌面 ——
    "launcher" to FeaturePageMode.DesktopLayout,
    "launcher_backup" to FeaturePageMode.DesktopLayout,
    "settings-launcher" to FeaturePageMode.DesktopIcons,
    // —— 系统界面 / 框架 / 对话框 / 音量 ——
    "systemui" to FeaturePageMode.SystemUiNative,
    "dialog_related" to FeaturePageMode.SystemUiNative,
    "sound_related" to FeaturePageMode.SystemUiVolume,
    "framework" to FeaturePageMode.AndroidSystem,
    "android_related" to FeaturePageMode.AndroidSystem,
    "core_patch" to FeaturePageMode.CorePatch,
    "floating_window" to FeaturePageMode.SystemUiSmallWindow,
    // —— 锁屏 / 息屏 / 指纹 ——
    "lock_screen" to FeaturePageMode.SystemUiLockScreen,
    "finger_print_related" to FeaturePageMode.SystemUiLockScreen,
    "aod" to FeaturePageMode.Aod,
    // —— 设置 / 应用安装与详情 ——
    "settings" to FeaturePageMode.SettingsAppearance,
    "oplus_settings" to FeaturePageMode.SettingsAppearance,
    "application" to FeaturePageMode.SettingsApps,
    "app" to FeaturePageMode.SettingsApps,
    "adm" to FeaturePageMode.SettingsApps,
    "alpha_backup_pro" to FeaturePageMode.SettingsApps,
    "claw" to FeaturePageMode.SettingsApps,
    "ks_web" to FeaturePageMode.SettingsApps,
    "gps_joy_stick" to FeaturePageMode.SettingsApps,
    "oplus_alarm_clock" to FeaturePageMode.SettingsApps,
    "oplus_calendar" to FeaturePageMode.SettingsApps,
    "oplus_cloud_service" to FeaturePageMode.SettingsApps,
    "oplus_health" to FeaturePageMode.SettingsApps,
    "oplus_my_devices" to FeaturePageMode.SettingsApps,
    "oplus_nfc" to FeaturePageMode.SettingsApps,
    "oplus_rider_mode" to FeaturePageMode.SettingsApps,
    "oplus_sound_recorder" to FeaturePageMode.SettingsApps,
    "oplus_beacon_link" to FeaturePageMode.SettingsApps,
    "oplus_linker" to FeaturePageMode.SettingsApps,
    "oplus_direct_ui" to FeaturePageMode.SettingsApps,
    "oplus_eye_protect" to FeaturePageMode.SettingsAppearance,
    "oplus_search_box" to FeaturePageMode.DesktopLayout,
    // —— 各系统 App ——
    "oplus_camera" to FeaturePageMode.Camera,
    "oplus_gallery" to FeaturePageMode.Gallery,
    "oplus_games" to FeaturePageMode.GameAssistant,
    "oplus_battery" to FeaturePageMode.Battery,
    "oplus_file_manager" to FeaturePageMode.FileManager,
    "oplus_gesture" to FeaturePageMode.SystemUiBackGesture,
    "oplus_keyboard" to FeaturePageMode.Keyboard,
    "oplus_screenshot" to FeaturePageMode.Screenshot,
    "oplus_smart_sidebar" to FeaturePageMode.SmartSidebar,
    "oplus_metis" to FeaturePageMode.Athena,
    "oplus_ota" to FeaturePageMode.SoftwareUpdate,
    "oplus_securityp_permission" to FeaturePageMode.SecurityPermission,
    "oplus_permission_controller" to FeaturePageMode.SecurityPermission,
    "oplus_phone_manager" to FeaturePageMode.PhoneManager,
    "oplus_weather" to FeaturePageMode.Weather,
    "oplus_browser" to FeaturePageMode.Browser,
    "oplus_market" to FeaturePageMode.AppMarket,
    "oplus_oshare" to FeaturePageMode.OShare,
    "oplus_pictorial" to FeaturePageMode.Pictorial,
    "oplus_mms" to FeaturePageMode.SystemMessages,
    "oplus_mcs" to FeaturePageMode.SystemMessages,
    "oplus_tele_service" to FeaturePageMode.MobileNetwork,
    "oplus_wireless_settings" to FeaturePageMode.MobileNetwork,
    "oplus_speech_assist" to FeaturePageMode.Assistant,
    "oplus_engineer_mode" to FeaturePageMode.EngineerMode,
    "theme_store" to FeaturePageMode.ThemeStore,
    "coui" to FeaturePageMode.Coui,
)

/** 个别条目单独指路（分组里混了不同组件的情况）。 */
private val COPT_KEY_PAGE: Map<String, FeaturePageMode> = mapOf(
    "statusbar_icon_order_enabled" to FeaturePageMode.SystemUiIconOrder,
    "show_charging_ripple" to FeaturePageMode.Battery,
    "remove_storage_limit" to FeaturePageMode.FileManager,
    "force_enable_systemui_blur_feature" to FeaturePageMode.SystemUiNative,
    "show_manual_lock_button_power_menu" to FeaturePageMode.SystemUiStatusBarPower,
    "remove_power_menu_sos_button" to FeaturePageMode.SystemUiStatusBarPower,
)

fun coptPageOf(feature: Feature): FeaturePageMode {
    COPT_KEY_PAGE[feature.key]?.let { return it }
    return when (feature.group) {
        // 安装/卸载相关的放安装器净化，其余应用详情项放设置·应用
        "application" -> if (feature.title.hasAny("安装", "卸载", "APK", "ADB", "安装器", "安装包")) {
            FeaturePageMode.AppInstaller
        } else {
            FeaturePageMode.SettingsApps
        }
        // 系统设置一大把，按内容拆到设置的四个详情页，避免一页堆 40 多条
        "oplus_settings" -> when {
            feature.title.hasAny("权限", "授权", "风险", "拦截", "隐私") ->
                FeaturePageMode.SettingsPermissions
            feature.title.hasAny("关于", "版本", "型号", "设备名称", "序列号", "参数") ->
                FeaturePageMode.SettingsAboutDevice
            feature.title.hasAny("区域", "国家", "谷歌", "Google", "海外", "国际", "本地化") ->
                FeaturePageMode.SettingsRegion
            else -> FeaturePageMode.SettingsAppearance
        }
        // 桌面：图标类进桌面·图标，布局类进桌面·布局
        "launcher" -> if (feature.title.hasAny("图标", "网格", "名称", "大小", "角标", "抽屉", "文件夹")) {
            FeaturePageMode.DesktopIcons
        } else {
            FeaturePageMode.DesktopLayout
        }
        else -> COPT_GROUP_PAGE[feature.group] ?: FeaturePageMode.SettingsApps
    }
}

private fun String.hasAny(vararg words: String): Boolean = words.any { contains(it, true) }

/** 注入到 O 详情页底部的追加内容。 */
@Composable
fun CoptInlineAppend(mode: FeaturePageMode) {
    CoptExtraPage(mode)
}