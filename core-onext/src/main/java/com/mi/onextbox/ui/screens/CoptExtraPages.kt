package com.mi.onextbox.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.mi.onextbox.R
import com.mi.onextbox.ui.settings.SettingsGroup
import com.mi.onextbox.ui.settings.SettingsSection

/**
 * C优化：整合自 LuckyTool 与 StatusC17 的功能条目。
 *
 * - [inline]：挂到 O 各个详情页底部的追加内容（按功能语义归类，由 app 模块决定每个条目去哪个页）。
 * - [c17]：StatusC17 的独立入口页（状态栏/通知栏/控制中心/锁屏/其它）。
 */
object CoptExtraPageHost {
    /** 注入到 O 原生详情页底部的追加内容，参数为该页的 [FeaturePageMode]。 */
    var inline: (@Composable (FeaturePageMode) -> Unit)? = null

    /** StatusC17 独立入口页的整页内容。 */
    var c17: (@Composable () -> Unit)? = null
}

/** StatusC17 独立入口页。 */
@Composable
internal fun CoptC17FeaturesPage() {
    val host = CoptExtraPageHost.c17
    if (host != null) {
        host()
    } else {
        SettingsSection(title = stringResource(R.string.copt_c17_title))
        SettingsGroup { }
    }
}