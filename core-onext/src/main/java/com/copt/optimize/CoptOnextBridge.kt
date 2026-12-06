package com.copt.optimize

import android.app.Application
import android.content.Context

/** 供整合版 Application 调用的 C优化 初始化桥（内部对象无法跨模块直接访问）。 */
object CoptOnextBridge {

    fun init(app: Application) {
        runCatching {
            com.mi.onextbox.diagnostics.RuntimeDiagnostics.event("startup_begin", "CoptApplication")
            com.mi.onextbox.diagnostics.DeveloperDiagnostics.install(app)
            com.mi.onextbox.ui.common.AppLogStore.initialize(app)
            com.mi.onextbox.lsp.ModernXposedPreferenceSync.initialize(app.applicationContext)
            // C17 的镜像层要在启动时就挂上，否则它的开关只写本地、宿主读不到。
            com.mi.onextbox.lsp.C17FrameworkBridge.attachMirror(app.applicationContext)
            com.mi.onextbox.boot.BootSyncReceiver.migrateDisplayDensity(app)
        }
    }

    /** 统一设置界面读取 C优化 的开关。 */
    fun getBool(context: Context, key: String, defaultValue: Boolean): Boolean =
        runCatching { com.mi.onextbox.lsp.LspPreferenceStore.readBoolean(context, key, defaultValue) }
            .getOrDefault(defaultValue)

    /** 统一设置界面写入 C优化 的开关，commit 后宿主侧下一次读取即可见。 */
    fun setBool(context: Context, key: String, value: Boolean): Boolean = runCatching {
        com.mi.onextbox.lsp.LspPreferenceStore.prefs(context).edit().putBoolean(key, value).commit()
    }.getOrDefault(false)
}