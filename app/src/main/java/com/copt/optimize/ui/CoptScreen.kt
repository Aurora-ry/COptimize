package com.copt.optimize.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.copt.optimize.BuildConfig
import com.copt.optimize.R
import com.copt.optimize.data.C17Catalog
import com.copt.optimize.data.Catalog
import com.copt.optimize.data.Feature
import com.copt.optimize.data.PrefsBridge
import com.copt.optimize.ksu.KsuModuleInstaller
import com.mi.onextbox.ui.common.AppIcons
import com.mi.onextbox.ui.common.CoptBottomBar
import com.mi.onextbox.ui.common.CoptCard
import com.mi.onextbox.ui.common.CoptOTheme
import com.mi.onextbox.ui.common.CoptSlider
import com.mi.onextbox.ui.common.coptPalette
import com.mi.onextbox.ui.settings.SettingsCardRow
import com.mi.onextbox.ui.settings.SettingsDivider
import com.mi.onextbox.ui.settings.SettingsGroup
import com.mi.onextbox.ui.settings.SettingsSection
import com.mi.onextbox.ui.settings.SettingsToggleRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** 界面条目：三个模块的功能在这里是同一种东西。 */
internal data class UiItem(
    val src: String,
    val title: String,
    val desc: String,
    val key: String,
    val prefs: String,
    val pkg: String,
    val type: String,
    val values: List<String> = emptyList(),
    val labels: List<String> = emptyList(),
    val min: Float = 0f,
    val max: Float = 100f,
    val default: String = "",
    /** 颜色项的出厂 ARGB 与自定义透明度键（只有 C17 的颜色项用） */
    val defaultColor: Int = 0,
    val alphaKey: String = "",
    /** 同一个功能在别的模块里也有一份时，写在同一行、一起写下去。 */
    val aliases: List<UiItem> = emptyList(),
) {
    val all: List<UiItem> get() = listOf(this) + aliases
    val sourceText: String get() = all.map { it.src }.distinct().joinToString(" + ") { Catalog.sourceLabel(it) }
}

/** 同名开关按标题归一化合并：一个功能只出现一行，写的时候两边一起写。 */
internal fun mergeSameFeature(list: List<UiItem>): List<UiItem> {
    val merged = ArrayList<UiItem>(list.size)
    val slot = HashMap<String, Int>()
    for (item in list) {
        if (item.type != "switch") {
            merged.add(item)
            continue
        }
        val norm = item.title.replace(Regex("[\\s　]"), "").lowercase()
        val at = slot[norm]
        if (at == null) {
            slot[norm] = merged.size
            merged.add(item)
        } else {
            val host = merged[at]
            if (host.src == item.src) {
                merged.add(item)
            } else {
                merged[at] = host.copy(aliases = host.aliases + item)
            }
        }
    }
    return merged
}

/** 上一次选中的分页、引导是否看过之类的小状态。 */
private object UiPrefs {
    private const val NAME = "copt_ui"
    fun guideDone(context: android.content.Context): Boolean = context
        .getSharedPreferences(NAME, android.content.Context.MODE_PRIVATE)
        .getBoolean("guide_done", false)

    fun markGuideDone(context: android.content.Context) {
        context.getSharedPreferences(NAME, android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("guide_done", true).apply()
    }

    fun resetGuide(context: android.content.Context) {
        context.getSharedPreferences(NAME, android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("guide_done", false).apply()
    }
}

private fun loadItems(context: android.content.Context): List<UiItem> {
    val fromCatalog = Catalog.load(context).map {
        UiItem(
            src = it.src, title = it.title, desc = it.key, key = it.key, prefs = it.prefs,
            pkg = it.pkg, type = it.type, values = it.values, labels = it.labels,
            min = it.min, max = it.max, default = it.default,
        )
    }
    val fromC17 = C17Catalog.all().map {
        UiItem(
            src = "C17", title = it.title, desc = it.description, key = it.key, prefs = "c17",
            pkg = "com.android.systemui",
            type = when (it.type) {
                "boolean" -> "switch"
                "options" -> "list"
                "numeric" -> "number"
                "color", "font", "image" -> it.type
                else -> "text"
            },
            values = it.values, labels = it.labels, min = it.min, max = it.max,
            default = it.defaultValue, defaultColor = it.defaultColor, alphaKey = it.alphaKey,
        )
    }
    return mergeSameFeature(fromCatalog + fromC17)
}

/** 一个分类：图标 + 中文名 + 归属规则。功能按「作用包 + 键名」落到这里。 */
private data class Category(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val items: List<UiItem>,
)

private val CATEGORY_RULES: List<Triple<String, ImageVector, (String) -> Boolean>> = listOf(
    Triple("状态栏", AppIcons.Tune) { t ->
        t.contains("statusbar") || t.contains("status_bar") || t.contains("battery_icon") || t.contains("clock") ||
            t.contains("carrier") || t.contains("signal") || t.contains("network_speed")
    },
    Triple("控制中心", AppIcons.Widgets) { t ->
        t.contains("qs_") || t.contains("quick") || t.contains("tile") || t.contains("controlcenter") ||
            t.contains("control_center") || t.contains("slider")
    },
    Triple("通知", AppIcons.Event) { t ->
        t.contains("notification") || t.contains("notify") || t.contains("headsup") || t.contains("heads_up")
    },
    Triple("锁屏与息屏", AppIcons.LightMode) { t ->
        t.contains("keyguard") || t.contains("lockscreen") || t.contains("aod") || t.contains("ambient")
    },
    Triple("桌面", AppIcons.HomeFilled) { t -> t.contains("launcher") || t.contains("desktop") || t.contains("dock") },
    Triple("系统框架", AppIcons.ToolsFilled) { t ->
        t.contains("system") || t.contains("framework") || t.contains("systemui")
    },
    Triple("设置", AppIcons.Filter) { t -> t.contains("settings") },
    Triple("电池与充电", AppIcons.Droplet) { t ->
        t.contains("battery") || t.contains("charg") || t.contains("power")
    },
    Triple("电话与网络", AppIcons.Phone) { t ->
        t.contains("phone") || t.contains("telephony") || t.contains("network") || t.contains("wifi") ||
            t.contains("sim") || t.contains("euicc") || t.contains("carrier") || t.contains("traffic")
    },
    Triple("相机与相册", AppIcons.Palette) { t ->
        t.contains("camera") || t.contains("gallery") || t.contains("photo") || t.contains("media")
    },
    Triple("时钟日历", AppIcons.Event) { t ->
        t.contains("alarmclock") || t.contains("calendar") || t.contains("clock")
    },
    Triple("声音与按键", AppIcons.FloatingBar) { t ->
        t.contains("volume") || t.contains("sound") || t.contains("sidekey") || t.contains("side_key") ||
            t.contains("key")
    },
    Triple("视觉与动画", AppIcons.BlurDots) { t ->
        t.contains("blur") || t.contains("glass") || t.contains("motion") || t.contains("anim") ||
            t.contains("appearance") || t.contains("color") || t.contains("font") || t.contains("image")
    },
)

private fun buildCategories(items: List<UiItem>): List<Category> {
    val buckets = LinkedHashMap<String, MutableList<UiItem>>()
    for (item in items) {
        val hay = (item.pkg + " " + item.key + " " + item.prefs).lowercase()
        val rule = CATEGORY_RULES.firstOrNull { it.third(hay) }
        val name = rule?.first ?: "其他"
        buckets.getOrPut(name) { ArrayList() }.add(item)
    }
    val order = CATEGORY_RULES.map { it.first } + "其他"
    return order.mapNotNull { name ->
        val list = buckets[name] ?: return@mapNotNull null
        val icon = CATEGORY_RULES.firstOrNull { it.first == name }?.second ?: AppIcons.Extension
        Category(id = name, title = name, icon = icon, items = list)
    }
}

@Composable
fun CoptScreen() {
    val context = LocalContext.current
    var guideDone by remember { mutableStateOf(UiPrefs.guideDone(context)) }

    CoptOTheme {
        Box(Modifier.fillMaxSize().background(coptPalette().background)) {
            if (guideDone) {
                MainShell()
            } else {
                OnboardingPage(onFinish = {
                    UiPrefs.markGuideDone(context)
                    guideDone = true
                })
            }
        }
    }
}

@Composable
private fun MainShell() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(1) }
    var category by remember { mutableStateOf<Category?>(null) }
    var moduleOpen by remember { mutableStateOf(false) }
    val items = remember { loadItems(context) }
    val categories = remember(items) { buildCategories(items) }

    BackHandler(enabled = category != null || moduleOpen) {
        if (category != null) category = null else moduleOpen = false
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            val open = category
            when {
                open != null -> CategoryPage(open, onBack = { category = null })
                moduleOpen -> ModulePage(onBack = { moduleOpen = false })
                tab == 0 -> FeaturesPage(items, categories) { category = it }
                tab == 1 -> HomePage(items.size, onOpenTab = { tab = it }, onOpenModule = { moduleOpen = true })
                else -> AboutPage(
                    onReplayGuide = {
                        UiPrefs.resetGuide(context)
                        Toast.makeText(context, "已重置引导，重开应用即可再次看到", Toast.LENGTH_SHORT).show()
                    },
                )
            }
        }
        CoptBottomBar(
            selectedIndex = tab,
            onSelected = {
                if (it != tab) {
                    category = null
                    moduleOpen = false
                    tab = it
                }
            },
        )
    }
}

// ---------------- 引导 ----------------

private enum class CheckState { OK, BAD, WAIT }

private data class CheckRow(val title: String, val summary: String, val state: CheckState)

@Composable
private fun OnboardingPage(onFinish: () -> Unit) {
    val context = LocalContext.current
    val palette = coptPalette()
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(0) }
    var agreed by remember { mutableStateOf(false) }
    var checks by remember { mutableStateOf<List<CheckRow>>(emptyList()) }
    var checking by remember { mutableStateOf(false) }

    suspend fun refresh() {
        checking = true
        val rows = withContext(Dispatchers.IO) { probeEnvironment(context) }
        checks = rows
        checking = false
    }

    LaunchedEffect(step) { if (step == 2 && checks.isEmpty()) refresh() }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(36.dp))
        Image(
            painter = painterResource(R.drawable.ic_copt_fg),
            contentDescription = null,
            modifier = Modifier.size(72.dp),
        )
        Spacer(Modifier.height(18.dp))

        when (step) {
            0 -> {
                Text("C优化", fontSize = 34.sp, fontWeight = FontWeight.SemiBold, color = palette.onBackground)
                Spacer(Modifier.height(10.dp))
                Text(
                    "把 LuckyTool、ONextBox、StatusC17 三套系统增强收进一个应用：一套 LSPosed 激活、一套 root 授权、一份功能列表。",
                    fontSize = 14.sp, color = palette.onSurfaceVariant, lineHeight = 22.sp,
                )
                Spacer(Modifier.height(24.dp))
                SettingsGroup {
                    SettingsCardRow(
                        title = "只改你自己的设备",
                        summary = "所有开关都由本机 root 写入，不联网、不上传、不改动他人设备",
                        hasDividerBelow = true,
                    )
                    SettingsCardRow(
                        title = "先看说明再动手",
                        summary = "下一步是使用须知与权限自检，两分钟走完",
                    )
                }
            }
            1 -> {
                Text("使用须知", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = palette.onBackground)
                Spacer(Modifier.height(14.dp))
                LazyColumn(Modifier.weight(1f)) {
                    item {
                        SettingsGroup {
                            SettingsCardRow(
                                title = "这是什么",
                                summary = "一个把三个开源 LSPosed 模块的功能合并到一起的本地工具，功能实现全部来自上游开源项目（GPL-3.0），本应用只做整合与界面。",
                                hasDividerBelow = true,
                            )
                            SettingsCardRow(
                                title = "不会做的事",
                                summary = "不提供绕过他人账号、付费、版权保护的功能；不收集你的数据；不在你不知情时修改系统。所有改动只在你自己的设备上、由你手动触发。",
                                hasDividerBelow = true,
                            )
                            SettingsCardRow(
                                title = "风险提示",
                                summary = "改系统状态栏、桌面、设置等行为存在风险：可能出现界面异常、耗电变化或系统界面崩溃。出问题可在 LSPosed 里停用本模块，或用模块页移除内置性能模块。",
                                hasDividerBelow = true,
                            )
                            SettingsCardRow(
                                title = "署名与许可",
                                summary = "界面风格与大量特性来自 LuckyTool、ONextBox、StatusC17，作者与许可信息保留在关于页与仓库 CREDITS.md。",
                            )
                        }
                    }
                }
                SettingsToggleRow(
                    title = "我已阅读并理解以上内容",
                    summary = "继续前需要确认",
                    checked = agreed,
                    onCheckedChange = { agreed = it },
                )
            }
            2 -> {
                Text("权限自检", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = palette.onBackground)
                Spacer(Modifier.height(6.dp))
                Text(
                    "以下几项决定功能能不能真的生效，缺哪一项按提示补齐即可。",
                    fontSize = 13.sp, color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                LazyColumn(Modifier.weight(1f)) {
                    item {
                        SettingsGroup {
                            val rows = checks.ifEmpty {
                                listOf(
                                    CheckRow("Root 授权", "正在检查…", CheckState.WAIT),
                                    CheckRow("LSPosed 框架", "正在检查…", CheckState.WAIT),
                                    CheckRow("模块已激活", "正在检查…", CheckState.WAIT),
                                    CheckRow("通知权限", "正在检查…", CheckState.WAIT),
                                )
                            }
                            rows.forEachIndexed { index, row ->
                                SettingsCardRow(
                                    title = row.title,
                                    summary = row.summary,
                                    trailing = when (row.state) {
                                        CheckState.OK -> "正常"
                                        CheckState.BAD -> "待处理"
                                        CheckState.WAIT -> "检查中"
                                    },
                                    hasDividerBelow = index < rows.lastIndex,
                                )
                            }
                        }
                    }
                    item {
                        SettingsCardRow(
                            title = if (checking) "正在检查…" else "重新检查",
                            summary = "改完权限回来点一次",
                            showArrow = true,
                            onClick = { scope.launch { refresh() } },
                        )
                    }
                }
            }
            else -> {
                Text("准备就绪", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = palette.onBackground)
                Spacer(Modifier.height(12.dp))
                Text(
                    "功能页按类别分好了，点进分类就能改；模块页可以随时安装或更新内置性能模块；关于页有署名和风险说明。",
                    fontSize = 14.sp, color = palette.onSurfaceVariant, lineHeight = 22.sp,
                )
                Spacer(Modifier.height(20.dp))
                SettingsGroup {
                    SettingsCardRow(
                        title = "改完记得生效",
                        summary = "部分开关需要重启系统界面，模块页有一键重启",
                        hasDividerBelow = true,
                    )
                    SettingsCardRow(
                        title = "随时可以重看引导",
                        summary = "关于页底部有「重新查看使用引导」",
                    )
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(4) { i ->
                    Box(
                        Modifier.size(width = if (i == step) 20.dp else 7.dp, height = 7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (i == step) palette.primary else palette.containerHigh),
                    )
                }
            }
            if (step > 0) {
                Text(
                    "上一步", fontSize = 15.sp, color = palette.onSurfaceVariant,
                    modifier = Modifier.clickable { step -= 1 }.padding(10.dp),
                )
            }
            val canNext = when (step) {
                1 -> agreed
                else -> true
            }
            Box(
                Modifier.clip(RoundedCornerShape(50))
                    .background(if (canNext) palette.primary else palette.containerHigh)
                    .clickable(enabled = canNext) {
                        if (step >= 3) onFinish() else step += 1
                    }
                    .padding(horizontal = 22.dp, vertical = 11.dp),
            ) {
                Text(
                    if (step >= 3) "开始使用" else "下一步",
                    fontSize = 15.sp,
                    color = if (canNext) Color.White else palette.onSurfaceVariant,
                )
            }
        }
    }
}

/** 引导页的权限探测：root、LSPosed 是否安装、模块是否已经在本进程生效、通知权限。 */
private fun probeEnvironment(context: android.content.Context): List<CheckRow> {
    val rootOk = runCatching { KsuModuleInstaller.isRootAvailable() }.getOrDefault(false)

    val lspInstalled = runCatching {
        com.topjohnwu.superuser.Shell.cmd("pm list packages org.lsposed.manager").exec()
            .out.any { it.contains("org.lsposed.manager") }
    }.getOrDefault(false)

    val moduleActive = runCatching {
        Class.forName("de.robv.android.xposed.XposedBridge", false, context.classLoader)
        true
    }.getOrDefault(false)

    val notifOk = runCatching {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }.getOrDefault(true)

    return listOf(
        CheckRow(
            "Root 授权",
            if (rootOk) "已授权，模块可以写入 /data/adb/modules" else "未授权：在 KernelSU / APatch / Magisk 里给本应用放行",
            if (rootOk) CheckState.OK else CheckState.BAD,
        ),
        CheckRow(
            "LSPosed 框架",
            if (lspInstalled) "已安装管理器" else "未检测到 LSPosed：状态栏、控制中心等 Hook 需要它",
            if (lspInstalled) CheckState.OK else CheckState.BAD,
        ),
        CheckRow(
            "模块已激活",
            if (moduleActive) "本进程已被框架加载，Hook 可用" else "未激活：在 LSPosed 里启用本模块并勾选系统界面等作用域，然后重启",
            if (moduleActive) CheckState.OK else CheckState.BAD,
        ),
        CheckRow(
            "通知权限",
            if (notifOk) "已允许" else "未允许：安装结果提示会看不到",
            if (notifOk) CheckState.OK else CheckState.BAD,
        ),
    )
}

// ---------------- 首页 ----------------

@Composable
private fun HomePage(count: Int, onOpenTab: (Int) -> Unit, onOpenModule: () -> Unit) {
    val context = LocalContext.current
    val palette = coptPalette()
    var rootOk by remember { mutableStateOf<Boolean?>(null) }
    var lspOk by remember { mutableStateOf<Boolean?>(null) }
    var moduleOk by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val checks = probeEnvironment(context)
            withContext(Dispatchers.Main) {
                rootOk = checks[0].state == CheckState.OK
                lspOk = checks[1].state == CheckState.OK && checks[2].state == CheckState.OK
                moduleOk = runCatching { KsuModuleInstaller.isModuleInstalled() }.getOrDefault(false)
            }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item {
            Box(
                Modifier.fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                    .height(176.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(palette.primary, palette.primary.copy(alpha = 0.62f))))
                    .padding(horizontal = 22.dp, vertical = 20.dp),
            ) {
                Column(Modifier.align(Alignment.BottomStart)) {
                    Text("C优化", fontSize = 32.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "v${BuildConfig.VERSION_NAME} · $count 项功能",
                        fontSize = 13.sp, color = Color.White.copy(alpha = 0.92f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "LuckyTool · ONextBox · StatusC17",
                        fontSize = 12.sp, color = Color.White.copy(alpha = 0.72f),
                    )
                }
                Image(
                    painter = painterResource(R.drawable.ic_copt_fg),
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.TopEnd).size(46.dp),
                )
            }
        }

        item { SettingsSection("运行状态") }
        item {
            SettingsGroup {
                SettingsCardRow(
                    title = "Root 授权",
                    summary = if (rootOk == null) "检查中…" else if (rootOk == true) "已授权" else "未授权，模块与部分开关不可用",
                    trailing = if (rootOk == true) "正常" else if (rootOk == false) "待处理" else "…",
                    hasDividerBelow = true,
                )
                SettingsCardRow(
                    title = "LSPosed 与模块",
                    summary = if (lspOk == null) "检查中…" else if (lspOk == true) "已激活，Hook 生效中" else "未激活：到 LSPosed 里启用本模块并勾选作用域",
                    trailing = if (lspOk == true) "正常" else if (lspOk == false) "待处理" else "…",
                    hasDividerBelow = true,
                )
                SettingsCardRow(
                    title = "内置性能模块",
                    summary = if (moduleOk == null) "检查中…" else if (moduleOk == true) "已释放到 /data/adb/modules/${KsuModuleInstaller.MODULE_ID}" else "未安装，可在模块页一键释放",
                    trailing = if (moduleOk == true) "已装" else if (moduleOk == false) "未装" else "…",
                )
            }
        }

        item { SettingsSection("入口") }
        item {
            SettingsGroup {
                SettingsCardRow(
                    title = "功能",
                    summary = "按类别浏览 $count 项开关、下拉与数值",
                    showArrow = true,
                    hasDividerBelow = true,
                    onClick = { onOpenTab(0) },
                )
                SettingsCardRow(
                    title = "模块与生效",
                    summary = "安装内置模块、一键重启系统界面",
                    showArrow = true,
                    onClick = onOpenModule,
                )
            }
        }

        if (rootOk == false || lspOk == false) {
            item { SettingsSection("还需要处理") }
            item {
                SettingsGroup {
                    if (rootOk == false) {
                        SettingsCardRow(
                            title = "给本应用 root 授权",
                            summary = "在 KernelSU / APatch / Magisk 管理器里放行后回到首页重新检查",
                            hasDividerBelow = lspOk == false,
                        )
                    }
                    if (lspOk == false) {
                        SettingsCardRow(
                            title = "在 LSPosed 里启用模块",
                            summary = "勾选「系统界面（com.android.systemui）」等作用域，再重启系统界面",
                        )
                    }
                }
            }
        }
    }
}

// ---------------- 功能：分类网格 + 详情 ----------------

@Composable
private fun FeaturesPage(all: List<UiItem>, categories: List<Category>, onOpenCategory: (Category) -> Unit) {
    val palette = coptPalette()
    var query by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("ALL") }

    val visible = remember(query, source, categories) {
        categories.mapNotNull { cat ->
            val filtered = cat.items.filter { item ->
                (source == "ALL" || item.all.any { it.src == source }) &&
                    (query.isBlank() ||
                        item.title.contains(query, true) ||
                        item.key.contains(query, true) ||
                        item.desc.contains(query, true))
            }
            if (filtered.isEmpty()) null else cat.copy(items = filtered)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
    ) {
        item(span = { GridItemSpan(2) }) {
            Column {
                Text(
                    "功能", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = palette.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${all.size} 项 · ${visible.size} 个分类",
                    fontSize = 13.sp, color = palette.onSurfaceVariant,
                )
            }
        }
        item(span = { GridItemSpan(2) }) {
            CoptCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = palette.onSurface, fontSize = 15.sp),
                    cursorBrush = SolidColor(palette.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text("搜索功能或键名", fontSize = 15.sp, color = palette.onSurfaceVariant)
                        }
                        inner()
                    },
                )
            }
        }
        item(span = { GridItemSpan(2) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("全部" to "ALL", "LuckyTool" to "L", "ONextBox" to "O", "StatusC17" to "C17").forEach { (label, value) ->
                    val selected = value == source
                    Box(
                        Modifier.clip(RoundedCornerShape(50))
                            .background(if (selected) palette.primary.copy(alpha = 0.16f) else palette.containerHigh)
                            .clickable { source = value }
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                    ) {
                        Text(
                            label, fontSize = 12.sp,
                            color = if (selected) palette.primary else palette.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (visible.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("没有匹配的功能", fontSize = 15.sp, color = palette.onSurface)
                    Spacer(Modifier.height(6.dp))
                    Text("换个关键词，或把来源切回「全部」", fontSize = 12.sp, color = palette.onSurfaceVariant)
                }
            }
        }

        items(visible, key = { it.id }) { cat -> CategoryCard(cat) { onOpenCategory(cat) } }

        if (query.isBlank() && (source == "ALL" || source == "L")) {
            item(span = { GridItemSpan(2) }) { SettingsSection("LuckyTool · 极暗模式") }
            item(span = { GridItemSpan(2) }) { ExtraDimGroup() }
        }
    }
}

@Composable
private fun CategoryCard(cat: Category, onClick: () -> Unit) {
    val palette = coptPalette()
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.containerHigh)
            .clickable { onClick() }
            .padding(16.dp),
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                .background(palette.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.Image(
                imageVector = cat.icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(palette.primary),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(cat.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = palette.onSurface)
        Spacer(Modifier.height(2.dp))
        Text("${cat.items.size} 项", fontSize = 12.sp, color = palette.onSurfaceVariant)
    }
}

@Composable
private fun CategoryPage(cat: Category, onBack: () -> Unit) {
    val context = LocalContext.current
    val palette = coptPalette()
    var editing by remember { mutableStateOf<UiItem?>(null) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(50))
                    .background(palette.containerHigh)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                Text("‹", fontSize = 22.sp, color = palette.onSurface)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(cat.title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                Text("${cat.items.size} 项", fontSize = 12.sp, color = palette.onSurfaceVariant)
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                SettingsGroup(bottomPadding = 14.dp) {
                    cat.items.forEachIndexed { index, item ->
                        FeatureRow(item, hasDividerBelow = index < cat.items.lastIndex) {
                            if (item.type == "font" || item.type == "image") {
                                openC17AppearanceEditor(context)
                            } else {
                                editing = item
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { item ->
        when (item.type) {
            "color" -> ColorDialog(item) { editing = null }
            "list" -> if (item.values.isEmpty()) TextDialog(item) { editing = null } else OptionDialog(item) { editing = null }
            "number", "slider" -> NumberDialog(item) { editing = null }
            "text", "string" -> TextDialog(item) { editing = null }
            else -> editing = null
        }
    }
}

// ---------------- 模块页 ----------------

@Composable
private fun ModulePage(onBack: () -> Unit) {
    val context = LocalContext.current
    val palette = coptPalette()
    var snapshot by remember { mutableStateOf<dev.puitheme.RootPerformanceModule.Snapshot?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    fun run(action: dev.puitheme.RootPerformanceModule.Action) {
        busy = true
        dev.puitheme.RootPerformanceModule.submit(context, action) { result ->
            busy = false
            message = result.message
            result.snapshot?.let { snapshot = it }
            Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(Unit) {
        dev.puitheme.RootPerformanceModule.submit(
            context,
            dev.puitheme.RootPerformanceModule.Action.CHECK,
        ) { result -> result.snapshot?.let { snapshot = it } }
    }

    val snap = snapshot
    val rootOk = snap?.root ?: KsuModuleInstaller.isRootAvailable()
    val installed = snap?.let { it.installed || it.pending } ?: false
    val status = dev.puitheme.RootPerformanceModule.homeStatus(snap, busy, message.isNotBlank() && snap == null, null)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(50))
                        .background(palette.containerHigh)
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center,
                ) { Text("‹", fontSize = 22.sp, color = palette.onSurface) }
                Spacer(Modifier.width(12.dp))
                Text("模块与生效", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
            }
        }
        item { SettingsSection("内置性能模块") }
        item {
            SettingsGroup {
                SettingsCardRow(
                    title = "状态：$status",
                    summary = when {
                        !rootOk -> "没有 root 授权，无法写入 /data/adb/modules"
                        busy -> "正在处理…"
                        message.isNotBlank() -> message
                        snap != null -> buildString {
                            append(snap.manager.ifBlank { "未知管理器" })
                            if (snap.moduleVersion.isNotBlank()) append(" · 模块 v").append(snap.moduleVersion)
                            append(" · 目标 /data/adb/modules/${KsuModuleInstaller.MODULE_ID}")
                        }
                        else -> "随包内置，安装时按需释放到 /data/adb/modules"
                    },
                    hasDividerBelow = true,
                )
                SettingsCardRow(
                    title = if (installed) "重新安装模块" else "安装模块",
                    summary = "重启后生效，解包与权限由模块自己的脚本处理",
                    showArrow = true,
                    enabled = !busy,
                    hasDividerBelow = installed,
                    onClick = { run(dev.puitheme.RootPerformanceModule.Action.INSTALL) },
                )
                if (installed) {
                    SettingsCardRow(
                        title = "移除模块",
                        summary = "删除 /data/adb/modules/${KsuModuleInstaller.MODULE_ID}",
                        showArrow = true,
                        enabled = !busy,
                        hasDividerBelow = true,
                        onClick = { run(dev.puitheme.RootPerformanceModule.Action.REMOVE) },
                    )
                    SettingsCardRow(
                        title = "立即优化一次",
                        summary = "手动触发一次系统界面预编译，不等息屏与充电条件",
                        showArrow = true,
                        enabled = !busy,
                        onClick = { run(dev.puitheme.RootPerformanceModule.Action.RUN) },
                    )
                }
            }
        }
        if (snap != null && snap.installed) {
            item { SettingsSection("模块运行情况") }
            item {
                SettingsGroup {
                    SettingsCardRow(title = "本机状态", summary = snap.homeStatus(), hasDividerBelow = true)
                    SettingsCardRow(title = "核对进度", summary = snap.verificationMessage(), hasDividerBelow = true)
                    SettingsCardRow(
                        title = "常驻缓存",
                        summary = snap.cacheMessage(),
                        hasDividerBelow = snap.errorMessage().isNotBlank(),
                    )
                    if (snap.errorMessage().isNotBlank()) {
                        SettingsCardRow(title = "上次未完成的原因", summary = snap.errorMessage())
                    }
                }
            }
        }
        item { SettingsSection("外观与生效") }
        item {
            SettingsGroup {
                SettingsCardRow(
                    title = "控制中心与液态玻璃编辑",
                    summary = "在同一个应用内打开",
                    showArrow = true,
                    hasDividerBelow = true,
                    onClick = { openC17AppearanceEditor(context) },
                )
                SettingsCardRow(
                    title = "重启系统界面",
                    summary = "让刚改的开关立刻生效",
                    showArrow = true,
                    enabled = !busy,
                    onClick = {
                        busy = true
                        Thread {
                            val result = KsuModuleInstaller.restartSystemUi()
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                busy = false
                                message = result.message
                                Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                            }
                        }.start()
                    },
                )
            }
        }
    }
}

// ---------------- 关于 ----------------

@Composable
private fun AboutPage(onReplayGuide: () -> Unit) {
    val context = LocalContext.current
    val palette = coptPalette()

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("关于", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = palette.onBackground)
                Spacer(Modifier.height(4.dp))
                Text("C优化 v${BuildConfig.VERSION_NAME}", fontSize = 13.sp, color = palette.onSurfaceVariant)
            }
        }
        item { SettingsSection("说明") }
        item {
            SettingsGroup {
                SettingsCardRow(
                    title = "三个模块，一个应用",
                    summary = "LuckyTool、ONextBox、StatusC17 的功能合并到同一份列表：一套 LSPosed 激活、一套 root 授权、一个界面。",
                    hasDividerBelow = true,
                )
                SettingsCardRow(
                    title = "配置写回各模块原本的键",
                    summary = "三个模块的 Hook 一行没改，只把它们的配置项放到同一页，所以任意一边原本生效的功能，这里改完照样生效。",
                    hasDividerBelow = true,
                )
                SettingsCardRow(
                    title = "许可",
                    summary = "GPL-3.0，源码与构建脚本随仓库提供。",
                )
            }
        }
        item { SettingsSection("鸣谢") }
        item {
            SettingsGroup {
                SettingsCardRow(
                    title = "LuckyTool",
                    summary = "luckyzyx · GPL-3.0 · 状态栏、控制中心、系统应用等大量 Hook",
                    hasDividerBelow = true,
                )
                SettingsCardRow(
                    title = "ONextBox",
                    summary = "MiToverG422 · GPL-3.0 · 界面风格与 ColorOS 16/17 特性实现",
                    hasDividerBelow = true,
                )
                SettingsCardRow(
                    title = "StatusC17",
                    summary = "SANWU5 · GPL-3.0 · 状态栏图标、布局与液态玻璃观感",
                )
            }
        }
        item { SettingsSection("使用与风险") }
        item {
            SettingsGroup {
                SettingsCardRow(
                    title = "会改什么",
                    summary = "只写本机偏好与 /data/adb/modules 下的模块目录；不联网、不上传、不修改他人设备。",
                    hasDividerBelow = true,
                )
                SettingsCardRow(
                    title = "出问题怎么办",
                    summary = "在 LSPosed 里停用本模块，或用模块页移除内置性能模块；系统界面异常可用音量键方式进安全模式。",
                    hasDividerBelow = true,
                )
                SettingsCardRow(
                    title = "重新查看使用引导",
                    summary = "重看免责说明与权限自检",
                    showArrow = true,
                    onClick = onReplayGuide,
                )
            }
        }
        item {
            SettingsGroup(bottomPadding = 16.dp) {
                SettingsCardRow(
                    title = "重启系统界面",
                    summary = "改完开关后让系统界面重新加载",
                    showArrow = true,
                    onClick = {
                        Thread {
                            val result = KsuModuleInstaller.restartSystemUi()
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                            }
                        }.start()
                    },
                )
            }
        }
    }
}

// ---------------- 行与对话框 ----------------

@Composable
internal fun FeatureRow(item: UiItem, hasDividerBelow: Boolean = false, onOpen: () -> Unit) {
    val context = LocalContext.current
    if (item.type == "switch") {
        var enabled by remember(item.key) { mutableStateOf(readSwitch(context, item)) }
        SettingsToggleRow(
            title = item.title,
            summary = item.sourceText,
            checked = enabled,
            hasDividerBelow = hasDividerBelow,
            onCheckedChange = {
                enabled = it
                if (!writeSwitch(context, item, it)) {
                    Toast.makeText(context, "写入失败", Toast.LENGTH_SHORT).show()
                }
            },
        )
    } else {
        val tail = when (item.type) {
            "list" -> currentOptionLabel(context, item)
            "number", "slider" -> currentNumber(context, item)
            "color" -> currentColorHex(context, item)
            "font" -> "选择字体"
            "image" -> "选择图片"
            else -> currentText(context, item)
        }
        SettingsCardRow(
            title = item.title,
            summary = item.sourceText,
            trailing = tail,
            showArrow = true,
            hasDividerBelow = hasDividerBelow,
            onClick = onOpen,
        )
    }
}

internal fun readSwitch(context: android.content.Context, item: UiItem): Boolean = item.all.any { unit ->
    if (unit.src == "C17") c17Read(context, unit.key, unit.default == "true")
    else PrefsBridge.readBool(context, unit.toFeature())
}

internal fun writeSwitch(context: android.content.Context, item: UiItem, value: Boolean): Boolean =
    item.all.map { unit ->
        if (unit.src == "C17") c17Write(context, unit.key, value)
        else PrefsBridge.writeBool(context, unit.toFeature(), value)
    }.all { it }

/**
 * 极暗模式（AOSP 额外调暗）：三个 Secure 键由 LuckyTool 的 ExtraDimUtils 走 root 直接写，
 * 系统设置页在部分 ROM 上会因「不受支持」被判空，所以在这里单独给入口。
 */
@Composable
internal fun ExtraDimGroup() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activated by remember { mutableStateOf(false) }
    var persist by remember { mutableStateOf(false) }
    var level by remember { mutableStateOf(50f) }
    var supported by remember { mutableStateOf(true) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val ok = runCatching { com.luckyzyx.luckytool.utils.ExtraDimUtils.isSupported(context) }.getOrDefault(false)
            val a = runCatching { com.luckyzyx.luckytool.utils.ExtraDimUtils.readActivated() }.getOrNull() ?: false
            val p = runCatching { com.luckyzyx.luckytool.utils.ExtraDimUtils.readPersist() }.getOrNull() ?: false
            val l = runCatching { com.luckyzyx.luckytool.utils.ExtraDimUtils.readLevel() }.getOrNull() ?: 50
            withContext(Dispatchers.Main) {
                supported = ok
                activated = if (ok) a else false
                persist = p
                level = l.toFloat()
                loaded = true
            }
        }
    }

    SettingsGroup(bottomPadding = 14.dp) {
        SettingsToggleRow(
            title = "启用极暗模式",
            summary = if (!loaded) "读取中…" else if (!supported) "当前设备不支持颜色变换加速，已禁用" else "用颜色矩阵把屏幕压得更暗",
            checked = activated,
            enabled = supported && loaded,
            hasDividerBelow = true,
            onCheckedChange = { want ->
                activated = want
                scope.launch(Dispatchers.IO) {
                    val ok = runCatching {
                        com.luckyzyx.luckytool.utils.ExtraDimUtils.writeActivated(context, want)
                    }.getOrDefault(false)
                    if (!ok) withContext(Dispatchers.Main) {
                        activated = !want
                        Toast.makeText(context, "写入失败（需要 root）", Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
        SettingsToggleRow(
            title = "重启后保留",
            summary = "关闭时开机会自动复位",
            checked = persist,
            enabled = loaded,
            hasDividerBelow = true,
            onCheckedChange = { want ->
                persist = want
                scope.launch(Dispatchers.IO) {
                    runCatching { com.luckyzyx.luckytool.utils.ExtraDimUtils.writePersist(want) }
                }
            },
        )
        SettingsCardRow(
            title = "强度",
            summary = "${level.roundToInt()}%",
            showArrow = false,
        )
        CoptSlider(
            value = level,
            onValueChange = { level = (it / 5f).roundToInt() * 5f },
            onValueChangeFinished = {
                val v = level.roundToInt()
                scope.launch(Dispatchers.IO) {
                    runCatching { com.luckyzyx.luckytool.utils.ExtraDimUtils.writeLevel(v) }
                }
            },
            valueRange = 0f..100f,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        )
    }
}

internal fun openC17AppearanceEditor(context: android.content.Context) {
    val intent = android.content.Intent().apply {
        setClassName(context.packageName, "dev.puitheme.ModernMainActivity")
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, "打不开外观编辑器", Toast.LENGTH_SHORT).show() }
}

@Composable
internal fun OptionDialog(item: UiItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val palette = coptPalette()
    var current by remember { mutableStateOf(currentText(context, item)) }
    val labels = if (item.labels.size == item.values.size) item.labels else item.values
    Dialog(onDismissRequest = onDismiss) {
        CoptCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            cornerRadius = 26.dp,
            insideMargin = PaddingValues(vertical = 16.dp, horizontal = 0.dp),
        ) {
            Text(
                item.title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp),
            )
            item.values.forEachIndexed { index, value ->
                if (index > 0) SettingsDivider()
                SettingsCardRow(
                    title = labels.getOrElse(index) { value },
                    summary = "",
                    trailing = if (value == current) "已选" else null,
                    onClick = {
                        current = value
                        val ok = if (item.src == "C17") c17WriteString(context, item.key, value)
                        else PrefsBridge.writeString(context, item.toFeature(), value)
                        if (!ok) Toast.makeText(context, "写入失败", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
internal fun NumberDialog(item: UiItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val palette = coptPalette()
    var value by remember { mutableStateOf(readNumberValue(context, item)) }
    val min = item.min
    val max = if (item.max > item.min) item.max else item.min + 100f
    Dialog(onDismissRequest = onDismiss) {
        CoptCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            cornerRadius = 26.dp,
            insideMargin = PaddingValues(20.dp),
        ) {
            Text(
                item.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            Text(formatNumber(item, value), fontSize = 15.sp, color = palette.primary)
            CoptSlider(
                value = value.coerceIn(min, max),
                onValueChange = {
                    // C17 的数值项步长普遍是 0.01，界面上按 0.1 吸附，避免滑出一串小数
                    value = if (item.src == "C17") (it * 10f).roundToInt() / 10f else it.roundToInt().toFloat()
                },
                valueRange = min..max,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "保存",
                    fontSize = 15.sp,
                    color = palette.primary,
                    modifier = Modifier.clickable {
                        val ok = if (item.src == "C17") c17WriteFloat(context, item.key, value)
                        else PrefsBridge.writeNumber(context, item.toFeature(), value)
                        if (!ok) Toast.makeText(context, "写入失败", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }.padding(8.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    "取消", fontSize = 15.sp, color = palette.onSurfaceVariant,
                    modifier = Modifier.clickable { onDismiss() }.padding(8.dp),
                )
            }
        }
    }
}

@Composable
internal fun TextDialog(item: UiItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val palette = coptPalette()
    var value by remember { mutableStateOf(currentText(context, item)) }
    Dialog(onDismissRequest = onDismiss) {
        CoptCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            cornerRadius = 26.dp,
            insideMargin = PaddingValues(20.dp),
        ) {
            Text(
                item.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(palette.containerHigh)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = { value = it },
                    textStyle = TextStyle(color = palette.onSurface, fontSize = 14.sp),
                    cursorBrush = SolidColor(palette.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "保存", fontSize = 15.sp, color = palette.primary,
                    modifier = Modifier.clickable {
                        val ok = if (item.src == "C17") c17WriteString(context, item.key, value)
                        else PrefsBridge.writeString(context, item.toFeature(), value)
                        if (!ok) Toast.makeText(context, "写入失败", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }.padding(8.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    "取消", fontSize = 15.sp, color = palette.onSurfaceVariant,
                    modifier = Modifier.clickable { onDismiss() }.padding(8.dp),
                )
            }
        }
    }
}

/**
 * C17 的颜色项：宿主读 `getInt(key)` 当 ARGB，`getBoolean(key_custom_alpha)` 决定是否用自带透明度。
 * 这里两边一起写：颜色值带 alpha，布尔键只在「不是全不透明」时为 true。
 */
@Composable
internal fun ColorDialog(item: UiItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val palette = coptPalette()
    val initial = readColorValue(context, item)
    var rgb by remember { mutableStateOf(String.format(java.util.Locale.US, "%06X", initial and 0xFFFFFF)) }
    var alpha by remember { mutableStateOf(((initial ushr 24) and 0xFF).toFloat()) }

    val parsed = rgb.filter { it.isDigit() || it in 'A'..'F' || it in 'a'..'f' }.take(6).uppercase()
    val colorInt = (alpha.roundToInt() shl 24) or (parsed.padEnd(6, '0').toLongOrNull(16)?.toInt() ?: 0)

    Dialog(onDismissRequest = onDismiss) {
        CoptCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            cornerRadius = 26.dp,
            insideMargin = PaddingValues(20.dp),
        ) {
            Text(
                item.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(item.sourceText, fontSize = 12.sp, color = palette.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color(colorInt)),
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                        .background(palette.containerHigh)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("#", fontSize = 15.sp, color = palette.onSurfaceVariant)
                        BasicTextField(
                            value = parsed,
                            onValueChange = { rgb = it.take(6) },
                            singleLine = true,
                            textStyle = TextStyle(color = palette.onSurface, fontSize = 15.sp),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("不透明度 ${alpha.roundToInt()}", fontSize = 13.sp, color = palette.onSurfaceVariant)
            CoptSlider(
                value = alpha,
                onValueChange = { alpha = it.roundToInt().toFloat() },
                valueRange = 0f..255f,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "保存", fontSize = 15.sp, color = palette.primary,
                    modifier = Modifier.clickable {
                        val ok = c17WriteInt(context, item.key, colorInt) &&
                            c17Write(context, item.alphaKey, alpha.roundToInt() != 255)
                        if (!ok) Toast.makeText(context, "写入失败", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }.padding(8.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    "取消", fontSize = 15.sp, color = palette.onSurfaceVariant,
                    modifier = Modifier.clickable { onDismiss() }.padding(8.dp),
                )
            }
        }
    }
}

internal fun readColorValue(context: android.content.Context, item: UiItem): Int =
    c17ReadInt(context, item.key, item.defaultColor)

internal fun currentColorHex(context: android.content.Context, item: UiItem): String {
    val value = readColorValue(context, item)
    return "#" + String.format(java.util.Locale.US, "%08X", value)
}

internal fun readNumberValue(context: android.content.Context, item: UiItem): Float {
    val fallback = item.default.toFloatOrNull() ?: 0f
    if (item.src == "C17") {
        // C17 的数值项一律按 Float 存，读的时候兼容历史的 Int
        return runCatching { c17ReadFloat(context, item.key, fallback) }.getOrDefault(fallback)
    }
    return PrefsBridge.readNumber(context, item.toFeature(), fallback)
}

/** 小数步长的项（C17 的偏移、字距等）保留一位小数，整数项照旧显示整数。 */
internal fun formatNumber(item: UiItem, value: Float): String =
    if (item.src == "C17" && value != value.roundToInt().toFloat()) {
        String.format(java.util.Locale.US, "%.1f", value)
    } else {
        value.roundToInt().toString()
    }

internal fun currentOptionLabel(context: android.content.Context, item: UiItem): String {
    val stored = currentText(context, item)
    val index = item.values.indexOf(stored)
    return if (index >= 0) item.labels.getOrElse(index) { stored } else stored
}

internal fun currentNumber(context: android.content.Context, item: UiItem): String =
    formatNumber(item, readNumberValue(context, item))

internal fun currentText(context: android.content.Context, item: UiItem): String =
    if (item.src == "C17") c17ReadString(context, item.key, item.default)
    else PrefsBridge.readString(context, item.toFeature())

internal fun c17Read(context: android.content.Context, key: String, fallback: Boolean): Boolean =
    runCatching { dev.puitheme.StatusBarSettings.preferences(context).getBoolean(key, fallback) }
        .getOrDefault(fallback)

internal fun c17Write(context: android.content.Context, key: String, value: Boolean): Boolean = runCatching {
    dev.puitheme.StatusBarSettings.preferences(context).edit().putBoolean(key, value).commit()
}.getOrDefault(false)

internal fun c17ReadString(context: android.content.Context, key: String, fallback: String): String =
    runCatching { dev.puitheme.StatusBarSettings.preferences(context).getString(key, fallback) }
        .getOrDefault(fallback) ?: fallback

internal fun c17WriteString(context: android.content.Context, key: String, value: String): Boolean = runCatching {
    dev.puitheme.StatusBarSettings.preferences(context).edit().putString(key, value).commit()
}.getOrDefault(false)

internal fun c17ReadInt(context: android.content.Context, key: String, fallback: Int): Int =
    runCatching { dev.puitheme.StatusBarSettings.preferences(context).getInt(key, fallback) }
        .getOrDefault(fallback)

internal fun c17ReadFloat(context: android.content.Context, key: String, fallback: Float): Float {
    val prefs = dev.puitheme.StatusBarSettings.preferences(context)
    return runCatching { prefs.getFloat(key, fallback) }.getOrElse {
        runCatching { prefs.getInt(key, fallback.toInt()).toFloat() }.getOrDefault(fallback)
    }
}

internal fun c17WriteInt(context: android.content.Context, key: String, value: Int): Boolean = runCatching {
    dev.puitheme.StatusBarSettings.preferences(context).edit().putInt(key, value).commit()
}.getOrDefault(false)

internal fun c17WriteFloat(context: android.content.Context, key: String, value: Float): Boolean = runCatching {
    dev.puitheme.StatusBarSettings.preferences(context).edit().putFloat(key, value).commit()
}.getOrDefault(false)

internal fun UiItem.toFeature() = Feature(
    src = src, group = "", pkg = pkg, prefs = prefs, type = type, key = key, title = title, default = default,
    values = values, labels = labels, min = min, max = max,
)