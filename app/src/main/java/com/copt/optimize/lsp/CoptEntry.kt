package com.copt.optimize.lsp

import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface

/**
 * C优化 统一入口（libxposed API 102）。
 *
 * 整合版保留三套来源实现，各自挂在自己的入口类上，由 java_init.list 统一注册：
 *  - CoptEntry       本工程外壳 / 设置页注入
 *  - 后续接入：LuckyTool、ONextBox、Status C17 的入口
 */
class CoptEntry : XposedModule() {

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        Log.i(TAG, "C优化 已注入: ${param.processName}, api=$apiVersion")
    }

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        Log.d(TAG, "C优化 就绪: ${param.packageName}")
    }

    private companion object {
        const val TAG = "COptimize"
    }
}