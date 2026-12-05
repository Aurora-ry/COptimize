package com.mi.onextbox.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.mi.onextbox.R
import com.mi.onextbox.ui.settings.SettingsGroup
import com.mi.onextbox.ui.settings.SettingsSection

/**
 * C优化：整合自 LuckyTool 与 StatusC17 的功能条目，按 O 的分类方式挂在功能页上。
 * 真正的列表内容由整合层的 app 模块提供，这里只负责路由与占位。
 */
object CoptExtraPageHost {
    /** app 模块在 Application 启动时注入：参数为分类序号（见 [coptExtraCategoryIndex]）。 */
    var content: (@Composable (Int) -> Unit)? = null

    /** 注入到 O 原生详情页底部的追加内容，参数为该页的 [FeaturePageMode]。 */
    var inline: (@Composable (FeaturePageMode) -> Unit)? = null
}

internal val coptExtraModes: List<FeaturePageMode> = listOf(
    FeaturePageMode.CoptExtStatusBar,
    FeaturePageMode.CoptExtLauncher,
    FeaturePageMode.CoptExtSystem,
    FeaturePageMode.CoptExtSettings,
    FeaturePageMode.CoptExtLock,
    FeaturePageMode.CoptExtApps,
    FeaturePageMode.CoptExtModule,
)

internal fun coptExtraCategoryIndex(mode: FeaturePageMode): Int? =
    coptExtraModes.indexOf(mode).takeIf { it >= 0 }

internal fun coptExtraPageTitleRes(mode: FeaturePageMode): Int? = when (mode) {
    FeaturePageMode.CoptExtStatusBar -> R.string.copt_ext_statusbar
    FeaturePageMode.CoptExtLauncher -> R.string.copt_ext_launcher
    FeaturePageMode.CoptExtSystem -> R.string.copt_ext_system
    FeaturePageMode.CoptExtSettings -> R.string.copt_ext_settings
    FeaturePageMode.CoptExtLock -> R.string.copt_ext_lock
    FeaturePageMode.CoptExtApps -> R.string.copt_ext_apps
    FeaturePageMode.CoptExtModule -> R.string.copt_ext_module
    else -> null
}

@Composable
internal fun CoptExtraFeaturesPage(mode: FeaturePageMode) {
    val index = coptExtraCategoryIndex(mode) ?: return
    val host = CoptExtraPageHost.content
    if (host != null) {
        host(index)
    } else {
        val title = coptExtraPageTitleRes(mode)?.let { stringResource(it) } ?: ""
        SettingsSection(title = title)
        SettingsGroup { }
    }
}
