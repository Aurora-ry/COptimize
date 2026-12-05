package com.copt.optimize.lsp

import android.content.Intent
import android.os.Bundle
import android.util.Log
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import java.lang.reflect.Executable

/**
 * C优化 统一入口（libxposed API 102）。
 *
 * 职责：
 *  1. 在 ColorOS 设置首页注入「C优化」入口（无桌面图标方案）；
 *  2. 拦截本应用内的外部跳转（网页 / Telegram / 邮件 / 应用市场），彻底屏蔽对外的链接出入口。
 *
 * 三个来源模块的 Hook 分别由 java_init.list 里的 StatusBarModule / C17Module / LuckyTool Entry 承担。
 */
class CoptEntry : XposedModule() {

    private var classLoader: ClassLoader? = null

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        Log.i(TAG, "C优化 已加载: ${param.processName}, api=$apiVersion")
    }

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        classLoader = param.classLoader
        when (param.packageName) {
            SETTINGS_PACKAGE -> installSettingsEntry(param.classLoader)
            APP_PACKAGE -> installLinkGuard(param.classLoader)
        }
    }

    // ---------------- 设置页入口 ----------------

    private fun installSettingsEntry(cl: ClassLoader) {
        // ColorOS / AOSP 一级设置页
        val targets = listOf(
            "com.android.settings.homepage.TopLevelSettings",
            "com.android.settings.Settings\$TopLevelSettings",
        )
        var hooked = false
        for (name in targets) {
            val cls = runCatching { Class.forName(name, false, cl) }.getOrNull() ?: continue
            val method = runCatching {
                cls.getDeclaredMethod("onCreatePreferences", Bundle::class.java, String::class.java)
            }.getOrNull() ?: continue
            runCatching {
                hookExecutable(method).intercept { chain ->
                    val result = chain.proceed()
                    runCatching { injectEntry(chain.getThisObject(), cl) }
                        .onFailure { Log.w(TAG, "注入设置入口失败", it) }
                    result
                }
            }.onSuccess {
                hooked = true
                Log.i(TAG, "已挂接设置入口: $name")
            }
        }
        if (!hooked) Log.w(TAG, "未找到设置首页类，入口注入跳过")
    }

    private fun injectEntry(fragment: Any?, cl: ClassLoader) {
        if (fragment == null) return
        val context = runCatching {
            fragment.javaClass.getMethod("requireContext").invoke(fragment)
        }.getOrNull() as? android.content.Context ?: return

        val screen = runCatching {
            fragment.javaClass.getMethod("getPreferenceScreen").invoke(fragment)
        }.getOrNull() ?: return
        val screenCls = screen.javaClass

        val exists = runCatching {
            screenCls.getMethod("findPreference", CharSequence::class.java).invoke(screen, KEY_ENTRY) != null
        }.getOrDefault(false)
        if (exists) return

        val prefCls = runCatching { Class.forName("androidx.preference.Preference", false, cl) }.getOrNull() ?: return
        val pref = runCatching {
            prefCls.getConstructor(android.content.Context::class.java).newInstance(context)
        }.getOrNull() ?: return

        runCatching { prefCls.getMethod("setKey", String::class.java).invoke(pref, KEY_ENTRY) }
        runCatching { prefCls.getMethod("setTitle", CharSequence::class.java).invoke(pref, APP_LABEL) }
        runCatching {
            prefCls.getMethod("setSummary", CharSequence::class.java)
                .invoke(pref, "状态栏 · 控制中心 · 系统增强")
        }
        // 不要占图标位、不要把值写回偏好，否则一行普通的跳转项会被撑成奇形怪状
        runCatching { prefCls.getMethod("setIconSpaceReserved", Boolean::class.javaPrimitiveType).invoke(pref, false) }
        runCatching { prefCls.getMethod("setPersistent", Boolean::class.javaPrimitiveType).invoke(pref, false) }

        val intent = Intent(Intent.ACTION_MAIN).apply {
            setClassName(APP_PACKAGE, "com.copt.optimize.ui.MainActivity")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { prefCls.getMethod("setIntent", Intent::class.java).invoke(pref, intent) }

        // 直接用 Preference 塞进一级页会和上面的「账户」卡片贴在一起（没有分类标题，也不带卡片间距）。
        // 这里套一个 PreferenceCategory：标题自带小节间距，行落在自己的卡片里，和账户区彻底分开。
        val catCls = runCatching { Class.forName("androidx.preference.PreferenceCategory", false, cl) }.getOrNull()
        val category = catCls?.let {
            runCatching {
                it.getConstructor(android.content.Context::class.java).newInstance(context)
            }.getOrNull()
        }

        if (category != null && catCls != null) {
            runCatching { catCls.getMethod("setKey", String::class.java).invoke(category, KEY_CATEGORY) }
            runCatching { catCls.getMethod("setTitle", CharSequence::class.java).invoke(category, APP_LABEL) }
            runCatching {
                catCls.getMethod("setOrder", Int::class.javaPrimitiveType)
                    .invoke(category, nextOrder(screen, screenCls))
            }
            runCatching { prefCls.getMethod("setOrder", Int::class.javaPrimitiveType).invoke(pref, 0) }
            val added = runCatching {
                screenCls.getMethod("addPreference", prefCls).invoke(screen, category)
            }.isSuccess
            val inner = runCatching {
                catCls.getMethod("addPreference", prefCls).invoke(category, pref)
            }.isSuccess
            Log.i(TAG, "设置入口注入（分类）: $added / $inner")
            if (added && inner) return
        }

        // 老 ROM 没有 PreferenceCategory 时退回平铺，但仍然放到最后，避免压住账户卡片
        runCatching {
            prefCls.getMethod("setOrder", Int::class.javaPrimitiveType).invoke(pref, nextOrder(screen, screenCls))
        }
        val added = runCatching {
            screenCls.getMethod("addPreference", prefCls).invoke(screen, pref)
        }.isSuccess
        Log.i(TAG, "设置入口注入（平铺）: $added")
    }

    /** 取现有条目里最大的 order，再往后排，保证我们的入口永远在最后、不和账户区挤在一起。 */
    private fun nextOrder(screen: Any, screenCls: Class<*>): Int {
        val count = runCatching {
            screenCls.getMethod("getPreferenceCount").invoke(screen) as? Int
        }.getOrNull() ?: 0
        var max = 0
        for (i in 0 until count) {
            val item = runCatching {
                screenCls.getMethod("getPreference", Int::class.javaPrimitiveType).invoke(screen, i)
            }.getOrNull() ?: continue
            val order = runCatching {
                item.javaClass.getMethod("getOrder").invoke(item) as? Int
            }.getOrNull() ?: continue
            if (order > max) max = order
        }
        return max + 1
    }

    // ---------------- 外链拦截 ----------------

    private fun installLinkGuard(cl: ClassLoader) {
        val activityCls = runCatching { Class.forName("android.app.Activity", false, cl) }.getOrNull() ?: return
        val signatures = listOf(
            arrayOf<Class<*>>(Intent::class.java),
            arrayOf<Class<*>>(Intent::class.java, Int::class.javaPrimitiveType!!),
            arrayOf<Class<*>>(Intent::class.java, Bundle::class.java),
        )
        for (sig in signatures) {
            val method = runCatching { activityCls.getDeclaredMethod("startActivity", *sig) }.getOrNull() ?: continue
            runCatching {
                hookExecutable(method).intercept { chain ->
                    val intent = chain.args.firstOrNull() as? Intent
                    if (intent != null && isBlocked(intent)) {
                        Log.i(TAG, "已拦截外部跳转: ${intent.action} ${intent.dataString}")
                        null
                    } else {
                        chain.proceed()
                    }
                }
            }
        }
    }

    private fun isBlocked(intent: Intent): Boolean {
        val scheme = intent.data?.scheme?.lowercase()
        val action = intent.action
        if (action == Intent.ACTION_VIEW && scheme in BLOCKED_SCHEMES) return true
        if (action == Intent.ACTION_SENDTO) return true
        if (scheme in BLOCKED_SCHEMES) return true
        // 指向浏览器的隐式跳转一律拦截
        val component = intent.component
        if (component == null && action == Intent.ACTION_VIEW) return true
        return false
    }

    private fun hookExecutable(method: Executable): XposedInterface.HookBuilder {
        return hook(method).setExceptionMode(XposedInterface.ExceptionMode.PASSTHROUGH)
    }

    private companion object {
        const val TAG = "COptimize"
        const val APP_PACKAGE = "com.copt.optimize"
        const val SETTINGS_PACKAGE = "com.android.settings"
        const val APP_LABEL = "C优化"
        const val KEY_ENTRY = "copt_optimize_entry"
        const val KEY_CATEGORY = "copt_optimize_category"
        val BLOCKED_SCHEMES = setOf(
            "http", "https", "tg", "telegram", "mailto", "market", "mqqapi", "weixin",
        )
    }
}