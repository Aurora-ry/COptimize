package com.copt.optimize.ksu

import android.content.Context
import com.topjohnwu.superuser.Shell
import java.io.File

/**
 * 把随包内置的 KernelSU / APatch 模块释放到 /data/adb/modules。
 * 走 libsu：先解到应用缓存目录，再用 root 复制过去并修正权限，
 * 不做任何「自动重启」，由用户自己决定何时重启生效。
 */
object KsuModuleInstaller {

    private const val MODULE_ID = "copt_performance"
    private const val TARGET = "/data/adb/modules/$MODULE_ID"
    private const val ASSET_ROOT = "performance-module"

    data class Result(val ok: Boolean, val message: String)

    fun isRootAvailable(): Boolean = runCatching { Shell.isAppGrantedRoot() == true }.getOrDefault(false)

    fun isInstalled(): Boolean = runCatching {
        Shell.cmd("test -d $TARGET && test -f $TARGET/module.prop").exec().isSuccess
    }.getOrDefault(false)

    fun version(): String = runCatching {
        val out = Shell.cmd("cat $TARGET/module.prop 2>/dev/null").exec().out
        out.firstOrNull { it.startsWith("version=") }?.substringAfter('=')?.trim().orEmpty()
    }.getOrDefault("")

    fun install(context: Context): Result {
        if (!isRootAvailable()) return Result(false, "没有拿到 root 授权")

        val payload = File(context.cacheDir, "ksu-payload").apply { deleteRecursively(); mkdirs() }
        runCatching { copyAssets(context, ASSET_ROOT, payload) }
            .onFailure { return Result(false, "解包失败：${it.message}") }

        val script = buildString {
            append("rm -rf $TARGET; ")
            append("mkdir -p $TARGET; ")
            append("cp -rf ${payload.absolutePath}/. $TARGET/; ")
            append("chown -R 0:0 $TARGET; ")
            append("chmod -R 0755 $TARGET; ")
            append("chmod 0644 $TARGET/module.prop 2>/dev/null; ")
            append("touch $TARGET/update; ")
            append("test -f $TARGET/module.prop")
        }
        val result = Shell.cmd(script).exec()
        return if (result.isSuccess) {
            Result(true, "已安装到 $TARGET，重启后生效")
        } else {
            Result(false, "安装失败：${result.err.joinToString(" ").ifBlank { "退出码 ${result.code}" }}")
        }
    }

    /** 重启 SystemUI，让写进偏好里的开关立刻生效。 */
    fun restartSystemUi(): Result {
        if (!isRootAvailable()) return Result(false, "没有拿到 root 授权")
        val result = Shell.cmd(
            "killall com.android.systemui 2>/dev/null || pkill -f com.android.systemui 2>/dev/null || pidof com.android.systemui | xargs -r kill"
        ).exec()
        return if (result.isSuccess) Result(true, "已重启系统界面") else Result(false, "重启失败")
    }

    fun uninstall(): Result {
        if (!isRootAvailable()) return Result(false, "没有拿到 root 授权")
        val result = Shell.cmd("rm -rf $TARGET").exec()
        return if (result.isSuccess) Result(true, "已移除，重启后彻底卸载") else Result(false, "移除失败")
    }

    private fun copyAssets(context: Context, assetPath: String, target: File) {
        val children = context.assets.list(assetPath).orEmpty()
        if (children.isEmpty()) {
            context.assets.open(assetPath).use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            return
        }
        target.mkdirs()
        for (child in children) {
            val childAsset = "$assetPath/$child"
            val childTarget = File(target, child)
            val grandChildren = context.assets.list(childAsset).orEmpty()
            if (grandChildren.isEmpty()) {
                context.assets.open(childAsset).use { input ->
                    childTarget.outputStream().use { output -> input.copyTo(output) }
                }
            } else {
                copyAssets(context, childAsset, childTarget)
            }
        }
    }
}