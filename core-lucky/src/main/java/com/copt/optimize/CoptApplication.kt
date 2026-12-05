package com.copt.optimize

import android.app.Application
import com.luckyzyx.luckytool.ui.App

/**
 * C优化 的统一 Application：
 * 继承 LuckyTool 的 ModuleApplication（YukiHook / libxposed 模块生命周期），
 * 再串行初始化 ONextBox 的诊断、日志与偏好同步，避免三方各自声明 Application 冲突。
 */
class CoptApplication : App() {

    override fun onCreate() {
        super.onCreate()
        val process = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 28) Application.getProcessName() else null
        }.getOrNull()
        if (process != null && (
                process.endsWith(":diagnostics") ||
                    process.endsWith(":native_5ga_bridge") ||
                    process.endsWith(":guide_haptics")
                )
        ) {
            return
        }
        runCatching { CoptOnextBridge.init(this) }
    }
}