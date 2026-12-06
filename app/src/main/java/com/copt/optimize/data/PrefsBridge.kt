package com.copt.optimize.data

import android.content.Context
import android.content.SharedPreferences
import com.copt.optimize.CoptOnextBridge
import com.luckyzyx.luckytool.utils.getBoolean
import com.luckyzyx.luckytool.utils.getInt
import com.luckyzyx.luckytool.utils.putBoolean
import com.luckyzyx.luckytool.utils.putInt
import com.luckyzyx.luckytool.utils.putString
import com.luckyzyx.luckytool.utils.getString as luckyGetString
import com.mi.onextbox.lsp.LspFrameworkService
import kotlin.math.roundToInt

/**
 * 统一配置读写：三个上游模块各自保留自己的偏好文件与键名（宿主 Hook 按原样读取），
 * 界面上它们是一份列表。
 *
 * 关键点：宿主的 Hook 读的是 **框架 remote prefs**，不是模块自己的本地 SP。
 *  - LuckyTool：YukiHook 的 remote prefs（合并后 YukiHook 的服务监听可能被顶掉，
 *    所以优先直接走 [LspFrameworkService.remotePreferences]，拿不到才回落 YukiHook 门面）；
 *  - ONextBox：本地 lsp_features → 由 ModernXposedPreferenceSync 镜像到 remote；
 *  - StatusC17：本地 statusbar_settings → 由 SettingsSnapshot/SettingsFrameworkMirror 镜像，
 *    所以必须走 [dev.puitheme.StatusBarSettings.writeFromUi] 而不是直接 commit。
 */
object PrefsBridge {

    fun readBool(context: Context, feature: Feature): Boolean = when (feature.src) {
        "L" -> luckyRead(context, feature.prefs) { it.getBoolean(feature.key, feature.default == "true") }
            ?: context.getBoolean(feature.prefs, feature.key, feature.default == "true")
        "O" -> CoptOnextBridge.getBool(context, feature.key, false)
        else -> c17Prefs(context)?.getBoolean(feature.key, feature.default == "true") ?: false
    }

    fun writeBool(context: Context, feature: Feature, value: Boolean): Boolean = when (feature.src) {
        "L" -> luckyWrite(context, feature.prefs) { it.putBoolean(feature.key, value) }
        "O" -> CoptOnextBridge.setBool(context, feature.key, value)
        else -> dev.puitheme.StatusBarSettings.writeFromUi(context, feature.key, value)
    }

    fun readString(context: Context, feature: Feature): String = when (feature.src) {
        "L" -> luckyRead(context, feature.prefs) { it.getString(feature.key, feature.default) }
            ?: context.luckyGetString(feature.prefs, feature.key, feature.default)
        "O" -> ""
        else -> c17Prefs(context)?.getString(feature.key, feature.default) ?: feature.default
    }

    fun writeString(context: Context, feature: Feature, value: String): Boolean = when (feature.src) {
        "L" -> luckyWrite(context, feature.prefs) { it.putString(feature.key, value) }
        else -> dev.puitheme.StatusBarSettings.writeFromUi(context, feature.key, value)
    }

    fun readNumber(context: Context, feature: Feature, fallback: Float): Float = when (feature.src) {
        "L" -> luckyRead(context, feature.prefs) { it.getInt(feature.key, fallback.toInt()).toFloat() }
            ?: context.getInt(feature.prefs, feature.key, fallback.toInt()).toFloat()
        else -> c17Prefs(context)?.let { prefs ->
            // C17 的数值项按 Float 存，历史版本也可能写成 Int，两种都要能读回来
            runCatching { prefs.getFloat(feature.key, fallback) }
                .getOrElse { runCatching { prefs.getInt(feature.key, fallback.toInt()).toFloat() }.getOrDefault(fallback) }
        } ?: fallback
    }

    fun writeNumber(context: Context, feature: Feature, value: Float): Boolean = when (feature.src) {
        "L" -> luckyWrite(context, feature.prefs) { it.putInt(feature.key, value.roundToInt()) }
        // C17 宿主用 getFloat 读取，写 Int 会读不到（或直接类型转换失败）
        else -> dev.puitheme.StatusBarSettings.writeFromUi(context, feature.key, value)
    }

    /** 宿主进程读取的那份 prefs；service 没连上时为 null。 */
    fun luckyRemote(prefsName: String): SharedPreferences? =
        runCatching { LspFrameworkService.remotePreferences(prefsName) }.getOrNull()

    private inline fun <T> luckyRead(
        context: Context,
        prefsName: String,
        block: (SharedPreferences) -> T,
    ): T? = runCatching { luckyRemote(prefsName)?.let(block) }.getOrNull()

    /**
     * 先写框架 remote prefs（宿主立即可见）；框架没连上时退回 LuckyTool 原来的本地写法，
     * 返回值沿用上游语义：只有真的写进了宿主那侧才算成功，界面据此提示「未激活」。
     */
    private inline fun luckyWrite(
        context: Context,
        prefsName: String,
        block: (SharedPreferences.Editor) -> SharedPreferences.Editor,
    ): Boolean {
        val remote = luckyRemote(prefsName)
        if (remote != null) {
            runCatching { block(remote.edit()).commit() }.getOrDefault(false).let { if (it) return true }
        }
        val local = runCatching { block(context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()).commit() }
            .getOrDefault(false)
        return local && luckyChannelReady()
    }

    /** LuckyTool 侧 YukiHook 门面是否可用（remote prefs 的兜底判据）。 */
    private fun luckyChannelReady(): Boolean =
        runCatching { com.luckyzyx.luckytool.ui.service.XposedServiceBridge.isAvailable }.getOrDefault(false)

    private fun c17Prefs(context: Context): SharedPreferences? =
        runCatching { dev.puitheme.StatusBarSettings.preferences(context) }.getOrNull()
}