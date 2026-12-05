package com.copt.optimize.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.copt.optimize.BuildConfig
import com.copt.optimize.data.C17Catalog
import com.copt.optimize.data.Catalog
import com.copt.optimize.data.Feature
import com.copt.optimize.data.PrefsBridge
import kotlinx.coroutines.delay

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
)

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

@Composable
fun CoptScreen() {
    val context = LocalContext.current
    var showSplash by remember { mutableStateOf(true) }
    var tab by remember { mutableStateOf(0) }

    val items = remember {
        val lucky = Catalog.load(context).map {
            UiItem(it.src, it.title, it.key, it.key, it.prefs, it.pkg, it.type, default = it.default)
        }
        val c17 = C17Catalog.all().map {
            UiItem(
                src = "C17",
                title = it.title,
                desc = it.description,
                key = it.key,
                prefs = "c17",
                pkg = "com.android.systemui",
                type = when (it.type) {
                    "boolean" -> "switch"
                    "options" -> "list"
                    "numeric" -> "number"
                    else -> "text"
                },
                values = it.values,
                labels = it.labels,
                min = it.min,
                max = it.max,
                default = it.defaultValue,
            )
        }
        lucky + c17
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
                if (tab == 0) FeatureList(items) else AboutPage()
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
                Modifier.size(96.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Accent, Accent2))),
                contentAlignment = Alignment.Center,
            ) {
                Text("C", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Color.White)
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

    val filtered = remember(query, source, all) {
        all.filter { item ->
            (source == "ALL" || item.src == source) &&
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
        Row(
            Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SourceChip("全部", "ALL", source) { source = it }
            SourceChip("LuckyTool", "L", source) { source = it }
            SourceChip("ONextBox", "O", source) { source = it }
            SourceChip("StatusC17", "C17", source) { source = it }
        }
        Spacer(Modifier.height(6.dp))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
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
                    FeatureRow(item)
                }
            }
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

@Composable
private fun FeatureRow(item: UiItem) {
    val context = LocalContext.current
    var enabled by remember(item.key) {
        mutableStateOf(
            if (item.type != "switch") false
            else if (item.src == "C17") c17Read(context, item.key, item.default == "true")
            else PrefsBridge.readBool(context, item.toFeature()),
        )
    }

    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp)).background(Card)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.title, fontSize = 14.sp, color = TextMain, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(
                "${Catalog.sourceLabel(item.src)} · ${item.key}",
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
                    val ok = if (item.src == "C17") c17Write(context, item.key, it)
                    else PrefsBridge.writeBool(context, item.toFeature(), it)
                    if (!ok) Toast.makeText(context, "写入失败", Toast.LENGTH_SHORT).show()
                },
                colors = SwitchDefaults.colors(checkedTrackColor = Accent),
            )
        } else {
            Text("›", fontSize = 18.sp, color = Sub)
        }
    }
}

private fun c17Read(context: android.content.Context, key: String, fallback: Boolean): Boolean =
    runCatching { dev.puitheme.StatusBarSettings.preferences(context)?.getBoolean(key, fallback) ?: fallback }
        .getOrDefault(fallback)

private fun c17Write(context: android.content.Context, key: String, value: Boolean): Boolean = runCatching {
    dev.puitheme.StatusBarSettings.preferences(context)?.edit()?.putBoolean(key, value)?.commit() ?: false
}.getOrDefault(false)

private fun UiItem.toFeature() = Feature(
    src = src, group = "", pkg = pkg, prefs = prefs, type = type, key = key, title = title, default = default,
)

@Composable
private fun BottomBar(tab: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(20.dp)).background(CardAlt).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf("功能", "关于").forEachIndexed { index, label ->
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