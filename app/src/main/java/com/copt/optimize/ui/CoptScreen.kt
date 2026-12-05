package com.copt.optimize.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.copt.optimize.data.CoptFeature
import com.copt.optimize.data.CoptPrefs
import com.copt.optimize.data.FeatureCatalog
import com.copt.optimize.data.FeatureGroup
import com.copt.optimize.data.FeatureSource

private val Accent = Color(0xFF8B7CF6)
private val CardBg = Color(0xFF1C1B1F)

/** 已接入的模块入口：类名固定自各个上游库模块。 */
private data class ModuleEntry(
    val title: String,
    val summary: String,
    val source: FeatureSource,
    val activityClass: String,
)

private val Modules = listOf(
    ModuleEntry(
        title = "状态栏与下拉",
        summary = "液态玻璃、控制中心编辑、图标与字体",
        source = FeatureSource.C17,
        activityClass = "dev.puitheme.ModernMainActivity",
    ),
    ModuleEntry(
        title = "系统工具箱",
        summary = "COUI 界面与系统增强",
        source = FeatureSource.ONEXT,
        activityClass = "com.mi.onextbox.MainActivity",
    ),
    ModuleEntry(
        title = "系统框架",
        summary = "框架、桌面与应用增强",
        source = FeatureSource.LUCKY,
        activityClass = "com.luckyzyx.luckytool.ui.activity.MainActivity",
    ),
)

@Composable
fun CoptTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            background = Color(0xFF0F0F12),
            surface = CardBg,
        ),
        content = content,
    )
}

private fun openModule(context: Context, entry: ModuleEntry) {
    val intent = Intent().apply {
        setClassName(context.packageName, entry.activityClass)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
        .onFailure {
            Toast.makeText(
                context,
                "${entry.source.fullName} 尚未接入",
                Toast.LENGTH_SHORT
            ).show()
        }
}

@Composable
fun CoptScreen() {
    val context = LocalContext.current
    val states = remember {
        mutableStateMapOf<String, Boolean>().apply {
            FeatureCatalog.all.forEach { put(it.id, CoptPrefs.isEnabled(context, it.id)) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "C优化",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "ColorOS 系统优化 · 三源整合",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            item {
                Text(
                    text = "模块入口",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Accent.copy(alpha = 0.9f),
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                )
            }

            items(Modules) { entry ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openModule(context, entry) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(entry.title, fontSize = 15.sp, color = Color.White)
                                Spacer(Modifier.width(8.dp))
                                SourceBadge(entry.source)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = entry.summary,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.45f),
                            )
                        }
                        Text("›", fontSize = 20.sp, color = Color.White.copy(alpha = 0.3f))
                    }
                }
            }

            items(FeatureCatalog.groups) { group ->
                GroupSection(
                    group = group,
                    states = states,
                    onToggle = { id, value ->
                        states[id] = value
                        CoptPrefs.setEnabled(context, id, value)
                    }
                )
            }

            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "功能来源：L = LuckyTool · O = ONextBox · C17 = Status C17\n" +
                        "三个上游项目均以 GPL-3.0 发布，完整版权与许可见仓库 LICENSE 与 CREDITS。",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.35f),
                )
            }
        }
    }
}

@Composable
private fun GroupSection(
    group: FeatureGroup,
    states: Map<String, Boolean>,
    onToggle: (String, Boolean) -> Unit,
) {
    Column {
        Text(
            text = group.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Accent.copy(alpha = 0.9f),
            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 6.dp),
        )
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                group.features.forEachIndexed { index, feature ->
                    FeatureRow(
                        feature = feature,
                        checked = states[feature.id] == true,
                        onCheckedChange = { onToggle(feature.id, it) },
                    )
                    if (index != group.features.lastIndex) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp)
                                .height(0.5.dp)
                                .background(Color.White.copy(alpha = 0.06f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(
    feature: CoptFeature,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = feature.title, fontSize = 15.sp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                SourceBadge(feature.source)
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = feature.summary,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.45f),
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SourceBadge(source: FeatureSource) {
    val color = when (source) {
        FeatureSource.LUCKY -> Color(0xFF6FA8FF)
        FeatureSource.ONEXT -> Color(0xFF8B7CF6)
        FeatureSource.C17 -> Color(0xFF52C9A0)
    }
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = source.label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}