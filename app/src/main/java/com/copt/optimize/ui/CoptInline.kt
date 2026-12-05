package com.copt.optimize.ui

import androidx.compose.runtime.Composable
import com.mi.onextbox.ui.screens.FeaturePageMode

/**
 * C优化 条目追加规则：把整合条目挂到 O 对应的详情页底部，不再单开分类页。
 * 只挂一处，避免同一批开关在多个页面重复出现。
 */
@Composable
fun CoptInlineAppend(mode: FeaturePageMode) {
    when (mode) {
        FeaturePageMode.SystemUiStatusBar -> CoptExtraPage(0, inline = true)
        FeaturePageMode.Desktop -> CoptExtraPage(1, inline = true)
        FeaturePageMode.SystemUiNotificationCenter -> CoptExtraPage(2, inline = true)
        FeaturePageMode.Settings -> CoptExtraPage(3, inline = true)
        FeaturePageMode.SystemUiLockScreen -> CoptExtraPage(4, inline = true)
        FeaturePageMode.Tools -> {
            CoptExtraPage(5, inline = true)
            CoptExtraPage(6, inline = true)
        }
        else -> Unit
    }
}