package com.copt.optimize.ui

import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.copt.optimize.BuildConfig
import com.copt.optimize.R
import com.copt.optimize.data.C17Catalog
import com.copt.optimize.data.Catalog
import com.copt.optimize.data.Feature
import com.copt.optimize.data.PrefsBridge
import com.copt.optimize.ksu.KsuModuleInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val Bg = Color(0xFF0B0D12)
private val Card = Color(0xFF151922)
private val CardAlt = Color(0xFF1B2130)
private val Accent = Color(0xFF7C9CFF)
private val Accent2 = Color(0xFFB388FF)
private val Sub = Color(0xFF8E96A8)
private val TextMain = Color(0xFFEDEFF5)

/** 界面条目：三个模块的功能在这里是同一种东西。 */
private data class UiItem(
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
    /** 同一个功能在别的模块里也有一份时，写在同一行、一起写下去。 */
    val aliases: List<UiItem> = emptyList(),
) {
    val all: List<UiItem> get() = listOf(this) + aliases
    val sourceText: String get() = all.map { it.src }.distinct().joinToString(" + ") { Catalog.sourceLabel(it) }
}

@Composable
fun CoptTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            background = Bg,
            surface = Card,
            onBackground = TextMain,
            onSurface = TextMain,
        ),
        content = content,
    )
}

/** 同名开关按标题归一化合并：一个功能只出现一行，写的时候两边一起写。 */
private fun mergeSameFeature(list: List<UiItem>): List<UiItem> {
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

@Composable
fun CoptScreen() {
    val context = LocalContext.current
    var showSplash by remember { mutableStateOf(true) }
    var tab by remember { mutableStateOf(0) }

    val items = remember {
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
                    else -> "text"
                },
                values = it.values, labels = it.labels, min = it.min, max = it.max,
                default = it.defaultValue,
            )
        }
        mergeSameFeature(fromCatalog + fromC17)
    }

    LaunchedEffect(Unit) {
        delay(1500)
        showSplash = false
    }

    Box(Modifier.fillMaxSize().background(Bg)) {
        AnimatedVisibility(
            visible = !showSplash,
            enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 14 },
        ) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Header(count = items.size)
                when (tab) {
                    0 -> FeatureList(items)
                    1 -> ModulePage()
                    else -> AboutPage()
                }
                BottomBar(tab) { tab = it }
            }
        }
        AnimatedVisibility(visible = showSplash, exit = fadeOut(tween(360))) {
            SplashScreen()
        }
    }
}

@Composable
private fun SplashScreen() {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val scale by animateFloatAsState(if (started) 1f else 0.72f, tween(900), label = "splash")

    Box(Modifier.fillMaxSize().background(Bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(104.dp).clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF10151F), Color(0xFF070910)))),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_copt_fg),
                    contentDescription = null,
                    modifier = Modifier.size(104.dp),
                )
            }
            Spacer(Modifier.height(22.dp))
            Text("C优化", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = TextMain, modifier = Modifier.alpha(scale))
            Spacer(Modifier.height(10.dp))
            Text("LuckyTool · ONextBox · StatusC17 三合一", fontSize = 13.sp, color = Sub)
            Spacer(Modifier.height(6.dp))
            Text("一套权限 · 一份功能列表 · 一个界面", fontSize = 12.sp, color = Sub.copy(alpha = 0.75f))
        }
    }
}

@Composable
private fun Header(count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(Accent, Accent2))),
            contentAlignment = Alignment.Center,
        ) { Text("C", color = Color.White, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(10.dp))
        Column {
            Text("C优化", fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = TextMain)
            Text("$count 项功能 · 已合并三个模块", fontSize = 11.sp, color = Sub)
        }
    }
}

@Composable
private fun FeatureList(all: List<UiItem>) {
    var query by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("ALL") }
    var editing by remember { mutableStateOf<UiItem?>(null) }

    val filtered = remember(query, source, all) {
        all.filter { item ->
            (source == "ALL" || item.all.any { it.src == source }) &&
                (query.isBlank() ||
                    item.title.contains(query, true) ||
                    item.key.contains(query, true) ||
                    item.desc.contains(query, true))
        }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { it.src to Catalog.packageLabel(it.pkg) }.toList()
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("搜索功能或键名", color = Sub, fontSize = 14.sp) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            shape = RoundedCornerShape(16.dp),
        )
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SourceChip("全部", "ALL", source) { source = it }
            SourceChip("LuckyTool", "L", source) { source = it }
            SourceChip("ONextBox", "O", source) { source = it }
            SourceChip("StatusC17", "C17", source) { source = it }
        }
        Spacer(Modifier.height(6.dp))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            grouped.forEach { (group, groupItems) ->
                item(key = "h-${group.first}-${group.second}") {
                    Text(
                        "${Catalog.sourceLabel(group.first)} · ${group.second}",
                        fontSize = 12.sp,
                        color = Sub,
                        modifier = Modifier.padding(start = 22.dp, top = 14.dp, bottom = 6.dp),
                    )
                }
                items(groupItems, key = { it.src + "|" + it.prefs + "|" + it.key }) { item ->
                    FeatureRow(item) { editing = item }
                }
            }
        }
    }

    editing?.let { item ->
        when (item.type) {
            "list" -> OptionDialog(item) { editing = null }
            "number", "slider" -> NumberDialog(item) { editing = null }
            "text", "string" -> TextDialog(item) { editing = null }
            else -> editing = null
        }
    }
}

@Composable
private fun SourceChip(label: String, value: String, current: String, onClick: (String) -> Unit) {
    val selected = value == current
    Box(
        Modifier.clip(RoundedCornerShape(50))
            .background(if (selected) Accent.copy(alpha = 0.22f) else Card)
            .clickable { onClick(value) }
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(label, fontSize = 12.sp, color = if (selected) Accent else Sub)
    }
}

private fun readSwitch(context: android.content.Context, item: UiItem): Boolean = item.all.any { unit ->
        if (unit.src == "C17") c17Read(context, unit.key, unit.default == "true")
        else PrefsBridge.readBool(context, unit.toFeature())
    }

private fun writeSwitch(context: android.content.Context, item: UiItem, value: Boolean): Boolean =
    item.all.map { unit ->
        if (unit.src == "C17") c17Write(context, unit.key, value)
        else PrefsBridge.writeBool(context, unit.toFeature(), value)
    }.all { it }

@Composable
private fun FeatureRow(item: UiItem, onOpen: () -> Unit) {
    val context = LocalContext.current
    var enabled by remember(item.key) {
        mutableStateOf(if (item.type == "switch") readSwitch(context, item) else false)
    }

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp)).background(Card)
            .clickable { if (item.type != "switch") onOpen() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.title, fontSize = 14.sp, color = TextMain, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            val tail = when (item.type) {
                "switch" -> item.key
                "list" -> "${item.key} · ${currentOptionLabel(context, item)}"
                "number", "slider" -> "${item.key} · ${currentNumber(context, item)}"
                else -> "${item.key} · ${currentText(context, item)}"
            }
            Text(
                "${item.sourceText} · $tail",
                fontSize = 10.sp,
                color = Sub,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (item.type == "switch") {
            Switch(
                checked = enabled,
                onCheckedChange = {
                    enabled = it
                    if (!writeSwitch(context, item, it)) {
                        Toast.makeText(context, "写入失败", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = SwitchDefaults.colors(checkedTrackColor = Accent),
            )
        } else {
            Text("›", fontSize = 18.sp, color = Sub)
        }
    }
}

@Composable
private fun OptionDialog(item: UiItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val current = currentOptionValue(context, item)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.title, fontSize = 16.sp) },
        text = {
            LazyColumn(Modifier.height(if (item.values.size > 6) 320.dp else 56.dp * item.values.size.coerceAtLeast(1))) {
                items(item.values.indices.toList()) { index ->
                    val value = item.values[index]
                    val label = item.labels.getOrNull(index) ?: value
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            PrefsBridge.writeString(context, item.toFeature(), value)
                            onDismiss()
                        }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == current, onClick = {
                            PrefsBridge.writeString(context, item.toFeature(), value)
                            onDismiss()
                        })
                        Text(label, fontSize = 14.sp, color = TextMain)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
    )
}

@Composable
private fun NumberDialog(item: UiItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val upper = if (item.max > item.min) item.max else item.min + 100f
    var value by remember { mutableStateOf(readNumberValue(context, item)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.title, fontSize = 16.sp) },
        text = {
            Column {
                Text(value.roundToInt().toString(), fontSize = 14.sp, color = Accent)
                Slider(
                    value = value.coerceIn(item.min, upper),
                    onValueChange = { value = it.roundToInt().toFloat() },
                    valueRange = item.min..upper,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                PrefsBridge.writeNumber(context, item.toFeature(), value.roundToInt())
                onDismiss()
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun TextDialog(item: UiItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var value by remember { mutableStateOf(currentText(context, item)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.title, fontSize = 16.sp) },
        text = {
            OutlinedTextField(value = value, onValueChange = { value = it }, singleLine = true)
        },
        confirmButton = {
            TextButton(onClick = {
                PrefsBridge.writeString(context, item.toFeature(), value)
                onDismiss()
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

private fun readNumberValue(context: android.content.Context, item: UiItem): Float {
    val fallback = item.default.toFloatOrNull()?.roundToInt() ?: item.min.roundToInt()
    return if (item.src == "C17") {
        runCatching { dev.puitheme.StatusBarSettings.preferences(context)?.getInt(item.key, fallback) ?: fallback }
            .getOrDefault(fallback).toFloat()
    } else {
        PrefsBridge.readNumber(context, item.toFeature(), fallback).toFloat()
    }
}

private fun currentOptionValue(context: android.content.Context, item: UiItem): String {
    val stored = currentText(context, item)
    return if (stored in item.values) stored else item.values.firstOrNull().orEmpty()
}

private fun currentOptionLabel(context: android.content.Context, item: UiItem): String {
    val value = currentOptionValue(context, item)
    val index = item.values.indexOf(value)
    return if (index >= 0) item.labels.getOrNull(index) ?: value else value
}

private fun currentNumber(context: android.content.Context, item: UiItem): String =
    readNumberValue(context, item).roundToInt().toString()

private fun currentText(context: android.content.Context, item: UiItem): String =
    if (item.src == "C17") {
        runCatching {
            dev.puitheme.StatusBarSettings.preferences(context)?.getString(item.key, item.default) ?: item.default
        }.getOrDefault(item.default)
    } else {
        PrefsBridge.readString(context, item.toFeature())
    }

private fun c17Read(context: android.content.Context, key: String, fallback: Boolean): Boolean =
    runCatching { dev.puitheme.StatusBarSettings.preferences(context)?.getBoolean(key, fallback) ?: fallback }
        .getOrDefault(fallback)

private fun c17Write(context: android.content.Context, key: String, value: Boolean): Boolean = runCatching {
    dev.puitheme.StatusBarSettings.preferences(context)?.edit()?.putBoolean(key, value)?.commit() ?: false
}.getOrDefault(false)

private fun UiItem.toFeature() = Feature(
    src = src, group = "", pkg = pkg, prefs = prefs, type = type, key = key, title = title, default = default,
    values = values, labels = labels, min = min, max = max,
)

@Composable
private fun BottomBar(tab: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(20.dp)).background(CardAlt).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf("功能", "模块", "关于").forEachIndexed { index, label ->
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(if (tab == index) Accent.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable { onChange(index) }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, fontSize = 13.sp, color = if (tab == index) Accent else Sub)
            }
        }
    }
}

@Composable
private fun ModulePage() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var installed by remember { mutableStateOf(false) }
    var version by remember { mutableStateOf("") }
    var rootOk by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    fun refresh() {
        scope.launch(Dispatchers.IO) {
            val hasRoot = KsuModuleInstaller.isRootAvailable()
            val isIn = if (hasRoot) KsuModuleInstaller.isInstalled() else false
            val ver = if (isIn) KsuModuleInstaller.version() else ""
            withContext(Dispatchers.Main) {
                rootOk = hasRoot
                installed = isIn
                version = ver
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp)) {
        item {
            Text("性能模块", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextMain)
            Spacer(Modifier.height(8.dp))
            Text(
                "随包内置的 KernelSU / APatch 模块，用于 SystemUI 渲染缓存。安装即释放到 /data/adb/modules/copt_performance，重启后生效。",
                fontSize = 12.sp,
                color = Sub,
            )
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(16.dp),
            ) {
                Text(if (installed) "已安装 ${version.ifBlank { "" }}" else "未安装", fontSize = 14.sp, color = TextMain)
                Spacer(Modifier.height(6.dp))
                Text(
                    when {
                        !rootOk -> "当前没有 root 授权，无法写入 /data/adb/modules"
                        busy -> "正在处理…"
                        message.isNotBlank() -> message
                        else -> "root 正常"
                    },
                    fontSize = 11.sp,
                    color = Sub,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.clip(RoundedCornerShape(14.dp))
                            .background(Accent.copy(alpha = if (busy) 0.1f else 0.2f))
                            .clickable(enabled = !busy) {
                                busy = true
                                scope.launch(Dispatchers.IO) {
                                    val result = KsuModuleInstaller.install(context)
                                    withContext(Dispatchers.Main) {
                                        busy = false
                                        message = result.message
                                        Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                                    }
                                    refresh()
                                }
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) { Text(if (installed) "重新安装" else "安装模块", fontSize = 13.sp, color = Accent) }

                    if (installed) {
                        Box(
                            Modifier.clip(RoundedCornerShape(14.dp)).background(CardAlt)
                                .clickable(enabled = !busy) {
                                    busy = true
                                    scope.launch(Dispatchers.IO) {
                                        val result = KsuModuleInstaller.uninstall()
                                        withContext(Dispatchers.Main) {
                                            busy = false
                                            message = result.message
                                            Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                                        }
                                        refresh()
                                    }
                                }
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                        ) { Text("移除", fontSize = 13.sp, color = Sub) }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(22.dp))
            Text("外观与生效", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextMain)
            Spacer(Modifier.height(8.dp))
            Text(
                "控制中心编辑、液态玻璃等重交互界面在同一个应用内打开；改完开关后可一键重启系统界面让设置立即生效。",
                fontSize = 12.sp,
                color = Sub,
            )
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Card).padding(16.dp)) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardAlt)
                        .clickable {
                            val intent = android.content.Intent()
                                .setClassName(context.packageName, "dev.puitheme.ModernMainActivity")
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(intent) }
                                .onFailure { Toast.makeText(context, "无法打开外观编辑", Toast.LENGTH_SHORT).show() }
                        }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                ) {
                    Text("控制中心与液态玻璃编辑", fontSize = 13.sp, color = TextMain)
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardAlt)
                        .clickable(enabled = !busy) {
                            busy = true
                            scope.launch(Dispatchers.IO) {
                                val result = KsuModuleInstaller.restartSystemUi()
                                withContext(Dispatchers.Main) {
                                    busy = false
                                    message = result.message
                                    Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                ) {
                    Text("重启系统界面", fontSize = 13.sp, color = TextMain)
                }
            }
        }
    }
}

@Composable
private fun AboutPage() {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp)) {
        item {
            Text("C优化 ${BuildConfig.VERSION_NAME}", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = TextMain)
            Spacer(Modifier.height(6.dp))
            Text(
                "三个 ColorOS 增强模块的功能合并为一个应用：一套权限、一份功能列表、一个界面。",
                fontSize = 13.sp,
                color = Sub,
            )
            Spacer(Modifier.height(22.dp))
            Text("鸣谢", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextMain)
            Spacer(Modifier.height(10.dp))
        }
        items(
            listOf(
                "LuckyTool" to "luckyzyx · GPL-3.0",
                "ONextBox" to "MiToverG422 · GPL-3.0",
                "StatusC17" to "SANWU5 · GPL-3.0",
            )
        ) { pair ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp)).background(Card)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(pair.first, fontSize = 14.sp, color = TextMain, modifier = Modifier.weight(1f))
                Text(pair.second, fontSize = 11.sp, color = Sub)
            }
        }
        item {
            Spacer(Modifier.height(18.dp))
            Text(
                "功能实现来自以上三个开源项目，界面与整合由 C优化 项目组完成。按 GPL-3.0 分发，源码随包提供。",
                fontSize = 12.sp,
                color = Sub,
            )
        }
    }
}