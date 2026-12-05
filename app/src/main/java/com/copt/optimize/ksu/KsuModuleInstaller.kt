package com.copt.optimize.ksu

import android.content.Context
import com.topjohnwu.superuser.Shell

/**
 * 内置的 KernelSU / APatch 附属模块。
 *
 * 模块本体（module.prop、service.sh、bin/c17cached-* 等）就是 StatusC17 随包带的那一份，
 * 安装在 `/data/adb/modules/c17_performance`，由 [dev.puitheme.RootPerformanceModule]
 * 走 root shell 释放，所以这里不再自己拼一份资产：资源只有一份，升级也不会两边版本对不上。
 */
object KsuModuleInstaller {

    data class Result(val ok: Boolean, val message: String)

    fun isRootAvailable(): Boolean = runCatching { Shell.isAppGrantedRoot() == true }.getOrDefault(false)

    /** 重启 SystemUI，让刚写进偏好的开关立刻生效。 */
    fun restartSystemUi(): Result {
        if (!isRootAvailable()) return Result(false, "没有 root 授权")
        val result = Shell.cmd(
            "killall com.android.systemui 2>/dev/null || pkill -f com.android.systemui 2>/dev/null || pidof com.android.systemui | xargs -r kill"
        ).exec()
        return if (result.isSuccess) Result(true, "已重启系统界面") else Result(false, "重启失败，请手动重启")
    }

    /** 模块发布名，安装/移除都交给 C17 自己的安装器，避免两套逻辑打架。 */
    const val MODULE_ID = "c17_performance"

    /** 模块目录是否已经在 /data/adb/modules 下（有 root 才有意义）。 */
    fun isModuleInstalled(): Boolean = runCatching {
        Shell.cmd("test -d /data/adb/modules/$MODULE_ID && echo copt_yes").exec()
            .out.any { it.trim() == "copt_yes" }
    }.getOrDefault(false)
}