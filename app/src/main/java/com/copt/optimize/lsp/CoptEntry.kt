package com.copt.optimize.lsp

import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface

/**
 * C优化 统一入口（libxposed API 102）。
 *
 * 只做一件事：把「哪些进程真的被注入了」记进日志，给诊断包用。
 *
 * 设置首页的入口已经合并到 ONextBox 自己的 [com.mi.onextbox.lsp.SettingsHomeEntryHooker]：
 * 之前这里另外注入过一个同名的 Preference，和 O 内置的那条各走一条路，
 * 两个 key 不同、点下去还指向一个不存在的组件（包名改成 com.copt.optimize 之后
 * 「$MODULE.MainActivity」就失效了），所以看起来就是「入口点了没反应」。
 * 现在只有一条入口，见 SettingsHomeEntryHooker。
 *
 * 外链拦截也一并去掉了：它在自身进程里无条件拦掉一切 http/https/tg/mailto/market 跳转，
 * 把「检查更新」「打开项目主页」这类正常按钮一起掐死，表现同样是「点了没反应」。
 *
 * 三个来源模块的 Hook 分别由 java_init.list 里的 StatusBarModule / C17Module / LuckyTool Entry 承担。
 */
class CoptEntry : XposedModule() {

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        Log.i(TAG, "C优化 已加载: ${param.processName}, api=$apiVersion")
    }

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        Log.i(TAG, "C优化 已就绪: ${param.packageName}")
    }

    private companion object {
        const val TAG = "COptimize"
    }
}