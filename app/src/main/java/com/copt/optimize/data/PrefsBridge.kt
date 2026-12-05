package com.copt.optimize.data

import android.content.Context
import com.copt.optimize.CoptOnextBridge
import com.luckyzyx.luckytool.utils.getBoolean
import com.luckyzyx.luckytool.utils.putBoolean

/**
 * 统一配置读写：三个上游模块各自保留自己的偏好文件与键名（宿主 Hook 按原样读取），
 * 界面上它们是一份列表。写入即 commit，宿主进程下一次读取立刻可见。
 */
object PrefsBridge {

    fun readBool(context: Context, feature: Feature): Boolean = when (feature.src) {
        "L" -> context.getBoolean(feature.prefs, feature.key, feature.default == "true")
        "O" -> CoptOnextBridge.getBool(context, feature.key, false)
        else -> c17Prefs(context)?.getBoolean(feature.key, feature.default == "true") ?: false
    }

    fun writeBool(context: Context, feature: Feature, value: Boolean): Boolean = when (feature.src) {
        "L" -> context.putBoolean(feature.prefs, feature.key, value)
        "O" -> CoptOnextBridge.setBool(context, feature.key, value)
        else -> c17Write(context) { it.putBoolean(feature.key, value) }
    }

    private fun c17Prefs(context: Context): android.content.SharedPreferences? =
        runCatching { dev.puitheme.StatusBarSettings.preferences(context) }.getOrNull()

    private fun c17Write(
        context: Context,
        block: (android.content.SharedPreferences.Editor) -> android.content.SharedPreferences.Editor,
    ): Boolean = runCatching {
        val prefs = c17Prefs(context) ?: return false
        block(prefs.edit()).commit()
    }.getOrDefault(false)
}