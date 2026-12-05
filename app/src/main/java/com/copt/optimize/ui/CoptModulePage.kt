package com.copt.optimize.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.copt.optimize.ksu.KsuModuleInstaller
import com.mi.onextbox.ui.settings.SettingsCardRow
import com.mi.onextbox.ui.settings.SettingsGroup
import com.mi.onextbox.ui.settings.SettingsSection
import dev.puitheme.RootPerformanceModule

/** C优化 · 模块与自检：Root / LSPosed / 作用域 / 内置 KSU 模块的真实状态与操作。 */
@Composable
fun CoptModulePage() {
    val context = LocalContext.current
    var rootState by remember { mutableStateOf(KsuModuleInstaller.isRootAvailable()) }
    var moduleState by remember { mutableStateOf(KsuModuleInstaller.isModuleInstalled()) }
    var busy by remember { mutableStateOf(false) }
    var lastResult by remember { mutableStateOf("") }
    val managerInstalled = remember {
        listOf("org.lsposed.manager", "io.github.libxposed.manager").any { pkg ->
            runCatching {
                context.packageManager.getPackageInfo(pkg, 0)
                true
            }.getOrDefault(false)
        }
    }
    val scopeCount = remember {
        runCatching {
            // scope.list 打在 APK 根目录的 META-INF/xposed 下（java resources），不在 assets 里，
            // 用 assets.open 永远读不到，这里走类加载器的资源流。
            context.classLoader?.getResourceAsStream("META-INF/xposed/scope.list")
                ?.bufferedReader()
                ?.useLines { lines -> lines.count { it.isNotBlank() } } ?: 0
        }.getOrDefault(0)
    }
    // 真正决定“开关有没有效果”的是这条通道：模块与 LSPosed 框架的 service 没连上时，
    // 写入只能落在本应用的本地配置里，宿主进程（系统界面/桌面等）读不到，表现就是点了没反应。
    var serviceBound by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        serviceBound = runCatching {
            com.luckyzyx.luckytool.ui.service.XposedServiceBridge.isAvailable
        }.getOrDefault(false)
    }

    // 宿主页已经是可滚动 Column，这里不再嵌套 LazyColumn / verticalScroll。
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsSection("权限自检")
        SettingsGroup {
            SettingsCardRow(
                title = "Root 权限",
                summary = if (rootState) "已授权" else "未授权 · 请在 Root 管理器中允许本应用",
                hasDividerBelow = true,
            )
            SettingsCardRow(
                title = "LSPosed 管理器",
                summary = if (managerInstalled) "已安装" else "未检测到，请在 LSPosed 中安装并启用本模块",
                hasDividerAbove = true,
                hasDividerBelow = true,
            )
            SettingsCardRow(
                title = "模块作用域",
                summary = "已声明 $scopeCount 个应用，需在 LSPosed 中勾选后生效",
                hasDividerAbove = true,
                hasDividerBelow = true,
            )
            SettingsCardRow(
                title = "配置同步通道",
                summary = if (serviceBound) {
                    "已连接 · 开关改动会直接推给宿主进程"
                } else {
                    "未连接 · 改动只写在本应用里，宿主读不到（在 LSPosed 启用「C优化」并勾选作用域后重启应用）"
                },
                hasDividerAbove = true,
            )
        }

        SettingsSection("内置 KSU / APatch 附属模块")
        SettingsGroup {
            SettingsCardRow(
                title = "安装状态",
                summary = when {
                    busy -> "正在处理…"
                    moduleState -> "已安装到 /data/adb/modules/${KsuModuleInstaller.MODULE_ID}"
                    else -> "未安装"
                },
                hasDividerBelow = true,
            )
            SettingsCardRow(
                title = if (moduleState) "重新释放模块" else "安装模块到 /data/adb/modules",
                summary = "使用内置的 StatusC17 附属模块，重启后生效",
                showArrow = true,
                hasDividerAbove = true,
                hasDividerBelow = true,
                enabled = !busy,
                onClick = {
                    busy = true
                    RootPerformanceModule.submit(context, RootPerformanceModule.Action.INSTALL) { result ->
                        busy = false
                        lastResult = result.message
                        moduleState = KsuModuleInstaller.isModuleInstalled()
                        Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                    }
                },
            )
            SettingsCardRow(
                title = "卸载模块",
                summary = "标记卸载，重启后移除",
                showArrow = true,
                hasDividerAbove = true,
                hasDividerBelow = true,
                enabled = !busy && moduleState,
                onClick = {
                    busy = true
                    RootPerformanceModule.submit(context, RootPerformanceModule.Action.REMOVE) { result ->
                        busy = false
                        lastResult = result.message
                        moduleState = KsuModuleInstaller.isModuleInstalled()
                        Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                    }
                },
            )
            SettingsCardRow(
                title = "重启系统界面",
                summary = "让写入的开关立即生效",
                showArrow = true,
                hasDividerAbove = true,
                onClick = {
                    val result = KsuModuleInstaller.restartSystemUi()
                    lastResult = result.message
                    Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                },
            )
        }

        if (lastResult.isNotEmpty()) {
            SettingsSection("最近一次操作")
            SettingsGroup {
                SettingsCardRow(title = lastResult, summary = "", hasDividerBelow = false)
            }
        }

        SettingsSection("诊断")
        SettingsGroup {
            SettingsCardRow(
                title = "刷新状态",
                summary = "重新读取 Root 与模块安装状态",
                showArrow = true,
                hasDividerBelow = true,
                onClick = {
                    rootState = KsuModuleInstaller.isRootAvailable()
                    moduleState = KsuModuleInstaller.isModuleInstalled()
                },
            )
            SettingsCardRow(
                title = "模块目录",
                summary = "/data/adb/modules/${KsuModuleInstaller.MODULE_ID}",
                hasDividerAbove = true,
            )
        }
    }
}