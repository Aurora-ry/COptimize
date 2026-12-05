package com.copt.optimize.data

/** 功能来源，用于界面标注与开源许可说明。 */
enum class FeatureSource(val label: String, val fullName: String, val license: String) {
    LUCKY("L", "LuckyTool", "GPL-3.0"),
    ONEXT("O", "ONextBox", "GPL-3.0"),
    C17("C17", "Status C17", "GPL-3.0"),
}

data class CoptFeature(
    val id: String,
    val title: String,
    val summary: String,
    val source: FeatureSource,
    val enabledByDefault: Boolean = false,
)

data class FeatureGroup(
    val title: String,
    val features: List<CoptFeature>,
)

object FeatureCatalog {

    val groups: List<FeatureGroup> = listOf(
        FeatureGroup(
            title = "系统框架",
            features = listOf(
                CoptFeature(
                    id = "sys_volume_steps",
                    title = "自定义音量阶数",
                    summary = "调整媒体/通话音量的级数",
                    source = FeatureSource.LUCKY,
                ),
                CoptFeature(
                    id = "sys_keep_alive",
                    title = "应用保活",
                    summary = "避免后台应用被系统清理",
                    source = FeatureSource.LUCKY,
                ),
            ),
        ),
        FeatureGroup(
            title = "状态栏",
            features = listOf(
                CoptFeature(
                    id = "sb_clock_custom",
                    title = "自定义状态栏时钟",
                    summary = "时钟格式、双排时钟与字体",
                    source = FeatureSource.C17,
                ),
                CoptFeature(
                    id = "sb_network_speed",
                    title = "网速显示",
                    summary = "状态栏实时网速与上下行箭头",
                    source = FeatureSource.C17,
                ),
            ),
        ),
        FeatureGroup(
            title = "控制中心",
            features = listOf(
                CoptFeature(
                    id = "cc_edit",
                    title = "控制中心编辑增强",
                    summary = "磁贴行列、圆角与布局调整",
                    source = FeatureSource.C17,
                ),
                CoptFeature(
                    id = "cc_glass",
                    title = "玻璃效果",
                    summary = "控制中心与通知面板的毛玻璃质感",
                    source = FeatureSource.ONEXT,
                ),
            ),
        ),
        FeatureGroup(
            title = "应用增强",
            features = listOf(
                CoptFeature(
                    id = "app_browser_purify",
                    title = "浏览器净化",
                    summary = "去除浏览器广告与推荐位",
                    source = FeatureSource.ONEXT,
                ),
                CoptFeature(
                    id = "app_core_patch",
                    title = "核心破解",
                    summary = "降级安装、签名校验相关开关",
                    source = FeatureSource.LUCKY,
                ),
            ),
        ),
    )

    val all: List<CoptFeature> = groups.flatMap { it.features }
}