package com.mi.onextbox.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** 桌面图标开关。
 *
 * 合并成 C优化 后整个应用只有一个桌面图标，由清单里的 `.LauncherAlias` 承担；C17 那套“恢复旧名称”
 * 还会用到 `.LauncherAliasLegacy`，两者最多只有一个 enabled。所以：
 * - 判断“已隐藏”必须两个入口都不启用，否则切到旧名称时这里会误报成已隐藏；
 * - 恢复显示时不能无脑启用 `.LauncherAlias`，否则会和旧名称入口同时启用，桌面出现两个图标。
 *
 * 这两个 alias 必须真实存在于清单里：setComponentEnabledSetting 对不存在的组件会抛
 * IllegalArgumentException，表现就是开关一点就提示失败。 */
internal object ModuleLauncherIcon {
    private fun component(context: Context) =
        ComponentName(context.packageName, "${context.packageName}.LauncherAlias")

    private fun legacyComponent(context: Context) =
        ComponentName(context.packageName, "${context.packageName}.LauncherAliasLegacy")

    private fun enabled(context: Context, component: ComponentName): Boolean =
        when (context.packageManager.getComponentEnabledSetting(component)) {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> false
            else -> true
        }

    fun hidden(context: Context): Boolean =
        !enabled(context, component(context)) && !enabled(context, legacyComponent(context))

    fun setHidden(context: Context, hidden: Boolean) {
        val manager = context.packageManager
        val launcher = component(context)
        val legacy = legacyComponent(context)
        if (hidden) {
            manager.setComponentEnabledSetting(
                launcher,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
            manager.setComponentEnabledSetting(
                legacy,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
            return
        }
        // 旧名称入口正启用时就恢复它，否则恢复主入口，保证桌面始终只有一个图标。
        val target = if (enabled(context, legacy)) legacy else launcher
        manager.setComponentEnabledSetting(
            target,
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
            PackageManager.DONT_KILL_APP,
        )
    }
}
