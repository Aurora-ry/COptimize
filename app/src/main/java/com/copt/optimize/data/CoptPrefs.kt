package com.copt.optimize.data

import android.content.Context

/** 模块配置读写，供设置界面与 Hook 进程共同使用。 */
object CoptPrefs {

    private const val FILE = "copt_config"

    fun get(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isEnabled(context: Context, id: String): Boolean {
        val feature = FeatureCatalog.all.firstOrNull { it.id == id } ?: return false
        return get(context).getBoolean(id, feature.enabledByDefault)
    }

    fun setEnabled(context: Context, id: String, value: Boolean) {
        get(context).edit().putBoolean(id, value).apply()
    }
}