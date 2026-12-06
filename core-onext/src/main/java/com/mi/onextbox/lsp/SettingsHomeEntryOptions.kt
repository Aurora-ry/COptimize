package com.mi.onextbox.lsp

internal enum class SettingsEntryPosition(val value: Int) {
    Disabled(0), Top(1), Middle(2), Bottom(3);
}

internal enum class SettingsEntryIconStyle(val value: Int) {
    System(0), App(1);
}

internal data class SettingsHomeEntryOptions(val position: SettingsEntryPosition, val iconStyle: SettingsEntryIconStyle) {
    val enabled: Boolean get() = position != SettingsEntryPosition.Disabled

    companion object {
        fun resolve(position: Int?, legacyEnabled: Boolean, iconStyle: Int?): SettingsHomeEntryOptions =
            SettingsHomeEntryOptions(
                // 整合版默认就在设置首页放一个「C优化」入口：上游 O 的默认值是不显示，
                // 用户装好模块后压根找不到进设置界面的路，所以这里把默认改成 Top。
                if (position == null) SettingsEntryPosition.Top
                else SettingsEntryPosition.entries.firstOrNull { it.value == position } ?: SettingsEntryPosition.Disabled,
                SettingsEntryIconStyle.entries.firstOrNull { it.value == iconStyle } ?: SettingsEntryIconStyle.System,
            )
    }
}
