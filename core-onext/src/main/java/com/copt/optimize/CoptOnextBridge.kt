package com.copt.optimize

import android.app.Application

/** 供整合版 Application 调用的 ONextBox 初始化桥（内部对象无法跨模块直接访问）。 */
object CoptOnextBridge {

    fun init(app: Application) {
        runCatching {
            com.mi.onextbox.diagnostics.RuntimeDiagnostics.event("startup_begin", "CoptApplication")
            com.mi.onextbox.diagnostics.DeveloperDiagnostics.install(app)
            com.mi.onextbox.ui.common.AppLogStore.initialize(app)
            com.mi.onextbox.lsp.ModernXposedPreferenceSync.initialize(app.applicationContext)
            com.mi.onextbox.boot.BootSyncReceiver.migrateDisplayDensity(app)
        }
    }
}