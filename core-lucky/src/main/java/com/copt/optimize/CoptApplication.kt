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
        installCrashLogger()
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

    /** 记录未捕获异常，便于用户把崩溃堆栈直接发回来（外部私有目录，文件管理器可读取）。 */
    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { writeCrashLog(throwable) }
            previous?.uncaughtException(thread, throwable)
        }
    }

    private fun writeCrashLog(throwable: Throwable) {
        val stamp = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
            .format(java.util.Date())
        val text = buildString {
            appendLine("time=$stamp")
            appendLine("package=$packageName")
            appendLine(android.util.Log.getStackTraceString(throwable))
        }
        val external = runCatching { getExternalFilesDir(null) }.getOrNull()
        if (external != null) {
            runCatching { java.io.File(external, "crash-last.txt").writeText(text) }
        }
        runCatching { java.io.File(filesDir, "crash-last.txt").writeText(text) }
    }
}