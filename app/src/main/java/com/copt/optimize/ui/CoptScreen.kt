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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
        delay(1400)
        showSplash = false
    }

    CoptOTheme {
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = !showSplash,
                enter = fadeIn(tween(360)) + slideInVertically(tween(360)) { it / 18 },
            ) {
                Column(Modifier.fillMaxSize()) {
                    when (tab) {
                        0 -> FeatureList(items)
                        1 -> ModulePage()
                        else -> AboutPage()
                    }
                    BottomBar(tab) { tab = it }
                }
            }
            AnimatedVisibility(visible = showSplash, exit = fadeOut(tween(320))) {
                SplashScreen()
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val appear by animateFloatAsState(if (started) 1f else 0.86f, tween(760), label = "splash")
    val colors = coptPalette()

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ic_copt_fg),
                contentDescription = null,
                modifier = Modifier.size(112.dp),
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "C优化", fontSize = 30.sp, fontWeight = FontWeight.SemiBold,
                color = colors.onBackground, modifier = Modifier.alpha(appear),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "LuckyTool · ONextBox · StatusC17 三合一", fontSize = 13.sp,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "一套权限 · 一份功能列表 · 一个界面", fontSize = 12.sp,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AppHeader(count: Int) {
    val colors = coptPalette()
    Box(
        Modifier.fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
            .height(132.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(colors.primary, colors.primary.copy(alpha = 0.68f)),
                ),
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(
                "C优化", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (count > 0) "v${BuildConfig.VERSION_NAME} · $count 项功能" else "v${BuildConfig.VERSION_NAME} · 三个模块合一",
                fontSize = 13.sp, color = Color.White.copy(alpha = 0.92f),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "LuckyTool · ONextBox · StatusC17", fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.72f),
            )
        }
        Image(
            painter = painterResource(R.drawable.ic_copt_fg),
            contentDescription = null,
            modifier = Modifier.align(Alignment.TopEnd).size(40.dp),
        )
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit) {
    val colors = coptPalette()
    CoptCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text("搜索功能或键名", fontSize = 15.sp, color = colors.onSurfaceVariant)
                }
                inner()
            },
        )
    }
}

@Composable
private fun SourceChip(label: String, value: String, current: String, onClick: (String) -> Unit) {
    val colors = coptPalette()
    val selected = value == current
    Box(
        Modifier.clip(RoundedCornerShape(50))
            .background(if (selected) colors.primary.copy(alpha = 0.16f) else colors.containerHigh)
            .clickable { onClick(value) }
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            label, fontSize = 12.sp, color = if (selected) colors.primary else colors.onSurfaceVariant,
        )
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
        AppHeader(all.size)
        SearchField(query, { query = it })
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SourceChip("全部", "ALL", source) { source = it }
            SourceChip("LuckyTool", "L", source) { source = it }
            SourceChip("ONextBox", "O", source) { source = it }
            SourceChip("StatusC17", "C17", source) { source = it }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)) {
            if (grouped.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("没有匹配的功能", fontSize = 15.sp, color = coptPalette().onSurface)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "换个关键词，或把上方来源切回「全部」",
                            fontSize = 12.sp, color = coptPalette().onSurfaceVariant,
                        )
                    }
                }
            }
            grouped.forEach { (group, groupItems) ->
                item(key = "h-${group.first}-${group.second}") {
                    SettingsSection("${Catalog.sourceLabel(group.first)} · ${group.second}")
                }
                item(key = "g-${group.first}-${group.second}") {
                    SettingsGroup(bottomPadding = 14.dp) {
                        groupItems.forEachIndexed { index, item ->
                            FeatureRow(item, hasDividerBelow = index < groupItems.lastIndex) { editing = item }
                        }
                    }
                }
            }
        }
    }

    editing?.let { item ->
        when (item.type) {
            // 上游有极少数下拉项在运行时才决定候选（例如目标浏览器按已安装应用生成），
            // 这种在目录里没有固定选项，退回成直接填值，避免弹出空列表。
            "list" -> if (item.values.isEmpty()) TextDialog(item) { editing = null } else OptionDialog(item) { editing = null }
            "number", "slider" -> NumberDialog(item) { editing = null }
            "text", "string" -> TextDialog(item) { editing = null }
            else -> editing = null
        }
    }
}

@Composable
private fun FeatureRow(item: UiItem, hasDividerBelow: Boolean = false, onOpen: () -> Unit) {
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
private fun OptionDialog(item: UiItem, onDismiss: () -> Unit) {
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
                    trailing = if (value == current) "✓" else null,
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
private fun NumberDialog(item: UiItem, onDismiss: () -> Unit) {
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
            Text(
                formatNumber(item, value), fontSize = 15.sp, color = palette.primary,
            )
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
private fun TextDialog(item: UiItem, onDismiss: () -> Unit) {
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

private fun readNumberValue(context: android.content.Context, item: UiItem): Float {
    val fallback = item.default.toFloatOrNull() ?: 0f
    if (item.src == "C17") {
        // C17 的数值项一律按 Float 存，读的时候兼容历史的 Int
        return runCatching { c17ReadFloat(context, item.key, fallback) }.getOrDefault(fallback)
    }
    return PrefsBridge.readNumber(context, item.toFeature(), fallback)
}

/** 小数步长的项（C17 的偏移、字距等）保留一位小数，整数项照旧显示整数。 */
private fun formatNumber(item: UiItem, value: Float): String =
    if (item.src == "C17" && value != value.roundToInt().toFloat()) {
        String.format(java.util.Locale.US, "%.1f", value)
    } else {
        value.roundToInt().toString()
    }

private fun currentOptionLabel(context: android.content.Context, item: UiItem): String {
    val stored = currentText(context, item)
    val index = item.values.indexOf(stored)
    return if (index >= 0) item.labels.getOrElse(index) { stored } else stored
}

private fun currentNumber(context: android.content.Context, item: UiItem): String =
    formatNumber(item, readNumberValue(context, item))

private fun currentText(context: android.content.Context, item: UiItem): String =
    if (item.src == "C17") c17ReadString(context, item.key, item.default)
    else PrefsBridge.readString(context, item.toFeature())

private fun c17Read(context: android.content.Context, key: String, fallback: Boolean): Boolean =
    runCatching { dev.puitheme.StatusBarSettings.preferences(context).getBoolean(key, fallback) }
        .getOrDefault(fallback)

private fun c17Write(context: android.content.Context, key: String, value: Boolean): Boolean = runCatching {
    dev.puitheme.StatusBarSettings.preferences(context).edit().putBoolean(key, value).commit()
}.getOrDefault(false)

private fun c17ReadString(context: android.content.Context, key: String, fallback: String): String =
    runCatching { dev.puitheme.StatusBarSettings.preferences(context).getString(key, fallback) }
        .getOrDefault(fallback) ?: fallback

private fun c17WriteString(context: android.content.Context, key: String, value: String): Boolean = runCatching {
    dev.puitheme.StatusBarSettings.preferences(context).edit().putString(key, value).commit()
}.getOrDefault(false)

private fun c17ReadInt(context: android.content.Context, key: String, fallback: Int): Int =
    runCatching { dev.puitheme.StatusBarSettings.preferences(context).getInt(key, fallback) }
        .getOrDefault(fallback)

private fun c17ReadFloat(context: android.content.Context, key: String, fallback: Float): Float {
    val prefs = dev.puitheme.StatusBarSettings.preferences(context)
    return runCatching { prefs.getFloat(key, fallback) }.getOrElse {
        runCatching { prefs.getInt(key, fallback.toInt()).toFloat() }.getOrDefault(fallback)
    }
}

private fun c17WriteInt(context: android.content.Context, key: String, value: Int): Boolean = runCatching {
    dev.puitheme.StatusBarSettings.preferences(context).edit().putInt(key, value).commit()
}.getOrDefault(false)

private fun c17WriteFloat(context: android.content.Context, key: String, value: Float): Boolean = runCatching {
    dev.puitheme.StatusBarSettings.preferences(context).edit().putFloat(key, value).commit()
}.getOrDefault(false)

private fun UiItem.toFeature() = Feature(
    src = src, group = "", pkg = pkg, prefs = prefs, type = type, key = key, title = title, default = default,
    values = values, labels = labels, min = min, max = max,
)

@Composable
private fun BottomBar(tab: Int, onChange: (Int) -> Unit) {
    val colors = coptPalette()
    CoptCard(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        cornerRadius = 26.dp,
        insideMargin = PaddingValues(6.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            listOf("功能", "模块", "关于").forEachIndexed { index, label ->
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                        .background(if (tab == index) colors.primary.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onChange(index) }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label, fontSize = 13.sp,
                        color = if (tab == index) colors.primary else colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModulePage() {
    val context = LocalContext.current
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

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item { AppHeader(0) }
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
                    onClick = {
                        val intent = android.content.Intent()
                            .setClassName(context.packageName, "dev.puitheme.ModernMainActivity")
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                            .onFailure { Toast.makeText(context, "无法打开外观编辑", Toast.LENGTH_SHORT).show() }
                    },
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

@Composable
private fun AboutPage() {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item { AppHeader(0) }
        item { SettingsSection("关于") }
        item {
            SettingsGroup {
                SettingsCardRow(
                    title = "C优化 ${BuildConfig.VERSION_NAME}",
                    summary = "LuckyTool、ONextBox、StatusC17 三个模块的功能合并成一个应用：一套 LSPosed 激活、一套 root 授权、一份功能列表、一个界面。",
                    hasDividerBelow = true,
                )
                SettingsCardRow(
                    title = "配置写回各模块原本的键",
                    summary = "三个模块的 Hook 一行没改，只把它们的配置项放到同一页，所以任意一边原本生效的功能，这里改完照样生效。",
                    hasDividerBelow = true,
                )
                SettingsCardRow(
                    title = "许可",
                    summary = "GPL-3.0，源码与构建脚本随包提供。",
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
        item {
            SettingsGroup {
                SettingsCardRow(
                    title = "整合说明",
                    summary = "功能实现全部来自上面三个开源项目，本应用只做整合与界面；原作者信息不在应用内展示，署名保留在关于页与仓库 CREDITS.md。",
                )
            }
        }
    }
}