package com.mi.onextbox.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mi.onextbox.ui.layout.ColorOs17BottomNavigationBar
import io.github.suqi8.coui.kmp.basic.NavigationItem

/**
 * 外壳用的底部导航：直接复用 ONextBox 的 ColorOs17BottomNavigationBar（它是 internal，
 * 只能在 core-onext 内部调用，所以在这里包一层给 app 用），顺序与 O 一致：功能 · 首页 · 关于。
 */
@Composable
fun CoptBottomBar(
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labels = listOf("功能", "首页", "关于")
    val selectedIcons = listOf(AppIcons.Widgets, AppIcons.HomeFilled, AppIcons.InfoFilled)
    val unselectedIcons = listOf(AppIcons.WidgetsOutline, AppIcons.HomeOutline, AppIcons.InfoOutline)
    val index = selectedIndex.coerceIn(labels.indices)

    ColorOs17BottomNavigationBar(
        items = labels.mapIndexed { i, label ->
            NavigationItem(label = label, icon = if (i == index) selectedIcons[i] else unselectedIcons[i])
        },
        selectedIndex = index,
        onItemSelected = onSelected,
        modifier = modifier,
        selectedIcons = selectedIcons,
        unselectedIcons = unselectedIcons,
    )
}