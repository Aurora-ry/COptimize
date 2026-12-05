package com.mi.onextbox.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.ThemeController

/**
 * 整合版用的外观外壳：直接套 ONextBox 自己的 COUITheme + ColorOS 17 卡片风格，
 * 保证列表、开关、分组卡片和原版设置页是同一套材质，而不是另写一套配色。
 * 深浅色跟随系统，主色取系统的动态取色，和 ColorOS 上 ONextBox 的表现一致。
 */
@Composable
fun CoptOTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val controller = remember(dark) {
        ThemeController(colorSchemeMode = ColorSchemeMode.System, isDark = dark)
    }
    COUITheme(controller = controller) {
        ColorOs17AppTheme(nativeAccent = false) {
            AppUiStyleAppTheme(
                style = AppUiStyle.ColorOs,
                mode = if (dark) AppThemeMode.Dark else AppThemeMode.Light,
                keyColor = null,
            ) {
                Box(Modifier.fillMaxSize().background(COUITheme.colorScheme.background)) {
                    content()
                }
            }
        }
    }
}