package com.mi.onextbox.lsp

import android.content.Context
import io.github.libxposed.service.XposedService
import java.lang.reflect.Method

/**
 * 和 StatusC17（`dev.puitheme`）之间的一个小桥。
 *
 * core-onext 编译期看不到 core-c17 的类（两个 library 模块互不依赖），但它们最后打进同一个
 * APK、共用同一个 ClassLoader，所以运行时用反射调用最稳，也不用为了互相引用去改模块依赖图。
 *
 * 用途只有一个：让 C17 的 SettingsFrameworkMirror 也能拿到框架 service。
 * `XposedServiceHelper` 只有一个静态监听槽，整合后由 [ModernXposedPreferenceSync] 统一持有，
 * C17 再自己注册就会把别人顶掉——这正是「C17 的开关拨了没反应」的一半原因。
 */
internal object C17FrameworkBridge {

    private const val CLASS_NAME = "dev.puitheme.AppFrameworkStatus"

    fun attachMirror(context: Context) {
        invoke("attachMirror", Context::class.java, context)
    }

    fun onServiceBind(service: XposedService) {
        invoke("onExternalBind", XposedService::class.java, service)
    }

    fun onServiceDied(service: XposedService) {
        invoke("onExternalDied", XposedService::class.java, service)
    }

    private fun invoke(name: String, type: Class<*>, arg: Any) {
        val method: Method = runCatching {
            Class.forName(CLASS_NAME, false, C17FrameworkBridge::class.java.classLoader)
                .getMethod(name, type)
        }.getOrNull() ?: return
        runCatching { method.invoke(null, arg) }
    }
}