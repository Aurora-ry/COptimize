package com.mi.onextbox.ui.screens

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mi.onextbox.BuildConfig
import com.mi.onextbox.R
import com.mi.onextbox.ui.common.ColorOsTopBarButton
import com.mi.onextbox.ui.settings.AppUpdatePreferences
import com.mi.onextbox.ui.settings.SettingsCardRow
import com.mi.onextbox.ui.settings.SettingsGroup
import com.mi.onextbox.ui.settings.SettingsListGroup
import com.mi.onextbox.ui.settings.SettingsPageSurface
import com.mi.onextbox.ui.settings.SettingsSection
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.blur.LayerBackdrop
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Update
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
internal fun FeatureUpdatesAction(onClick: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { AppUpdatePreferences.preferences(context) }
    val edition = remember(context) { CoptUpdateNotes.edition(context, BuildConfig.VERSION_NAME) }
    var unread by remember(prefs, edition) {
        mutableStateOf(!AppUpdatePreferences.hasSeenFeatureUpdates(context, edition))
    }
    DisposableEffect(prefs, edition) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            unread = !AppUpdatePreferences.hasSeenFeatureUpdates(context, edition)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    FeatureUpdatesButton(unread, onClick)
}

@Composable
internal fun FeatureUpdatesButton(unread: Boolean, onClick: () -> Unit) {
    ColorOsTopBarButton(onClick = onClick, modifier = Modifier.testTag("featureUpdatesAction")) {
        Icon(
            COUIIcons.Update,
            stringResource(R.string.feature_updates_title),
            tint = COUITheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp),
        )
        AnimatedVisibility(
            visible = unread,
            modifier = Modifier.align(Alignment.TopEnd),
            enter = fadeIn(tween(180)) + scaleIn(tween(180)),
            exit = fadeOut(tween(140)) + scaleOut(tween(140)),
        ) {
            Box(
                Modifier.padding(top = 7.dp, end = 7.dp)
                    .size(5.dp).background(COUITheme.colorScheme.primary, CircleShape)
                    .testTag("featureUpdatesUnread"),
            )
        }
    }
}

/**
 * 更新内容页：数据来自随包的 [CoptUpdateNotes]（发版时同步），不再读写死的原版列表。
 * 组件、排版沿用 O 的卡片样式，只是内容源换成 C优化 自己的发布记录。
 */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun FeatureUpdatesPage(
    modifier: Modifier,
    bottomPadding: Dp,
    blurBackdrop: LayerBackdrop?,
    transitionScrollState: ScrollState?,
    onBack: () -> Unit,
    onOpen: (FeaturePageMode) -> Unit,
) {
    val context = LocalContext.current
    val notes = remember(context) { CoptUpdateNotes.load(context) }
    LaunchedEffect(notes.edition) {
        AppUpdatePreferences.markFeatureUpdatesSeen(context, notes.edition.ifBlank { BuildConfig.VERSION_NAME })
    }
    SettingsPageSurface(
        title = stringResource(R.string.feature_updates_title),
        modifier = modifier.fillMaxSize(),
        showBack = true,
        onBack = onBack,
        bottomContentPadding = bottomPadding,
        blurBackdrop = blurBackdrop,
        externalScrollState = transitionScrollState,
    ) {
        // 更新记录是按版本写成的文字，不再做功能跳转；onOpen 只是保留调用方签名。
        val focus = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        CoptUpdateNotesContent(notes) {
            focus.clearFocus()
            keyboard?.hide()
        }
    }
}

@Composable
private fun ColumnScope.CoptUpdateNotesContent(
    notes: CoptUpdateNotes.Snapshot,
    onRowClick: () -> Unit,
) {
    val search = rememberTextFieldState()
    val query = search.text.toString()
    val entries = remember(notes, query) {
        if (query.isBlank()) {
            notes.entries
        } else {
            val matcher = FeatureSearchQuery(query)
            notes.entries.mapNotNull { entry ->
                val matched = entry.items.filter { item ->
                    matcher.score(FeatureSearchDocument(item, item.title, item.summary)) > 0
                }
                if (matched.isEmpty()) null else entry.copy(items = matched)
            }
        }
    }

    SettingsGroup {
        SettingsCardRow(
            title = stringResource(R.string.feature_updates_version, BuildConfig.VERSION_NAME),
            summary = stringResource(R.string.copt_updates_source) + "\n" +
                stringResource(R.string.copt_updates_entry_count, notes.entries.size),
        )
    }
    FeatureSearchBar(search)
    if (entries.isEmpty()) {
        SettingsGroup {
            SettingsCardRow(stringResource(R.string.feature_updates_empty), "")
        }
        return
    }
    entries.forEach { entry ->
        val heading = if (entry.date.isBlank()) entry.version else "${entry.version} · ${entry.date}"
        SettingsSection(heading)
        SettingsListGroup(entry.items, key = { "${entry.version}#${it.title}" }) { index, item ->
            SettingsCardRow(
                title = item.title,
                summary = item.summary,
                showArrow = false,
                onClick = onRowClick,
                hasDividerAbove = index > 0,
                hasDividerBelow = index < entry.items.lastIndex,
            )
        }
    }
}