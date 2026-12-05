package com.mi.onextbox.ui.settings

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mi.onextbox.R
import com.mi.onextbox.ui.common.CouiConfirmDialog

/**
 * C优化 启动计数：每累计打开 8 次，在主界面弹一次赞助提示。
 * 用户选择「不再提醒」后永久关闭；选择「以后再说」只关掉本次，计数继续累计。
 */
internal object SponsorPromptPrefs {
    private const val PREFS_NAME = "copt_sponsor_prompt"
    private const val KEY_LAUNCH_COUNT = "launch_count"
    private const val KEY_DISABLED = "disabled"
    private const val PROMPT_EVERY = 8

    fun noteLaunch(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_DISABLED, false)) return false
        val count = prefs.getInt(KEY_LAUNCH_COUNT, 0) + 1
        if (count < PROMPT_EVERY) {
            prefs.edit().putInt(KEY_LAUNCH_COUNT, count).apply()
            return false
        }
        prefs.edit().putInt(KEY_LAUNCH_COUNT, 0).apply()
        return true
    }

    fun disable(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DISABLED, true)
            .apply()
    }
}

@Composable
internal fun SponsorPromptDialog(
    show: Boolean,
    onDismiss: () -> Unit,
    onDisable: () -> Unit,
) {
    CouiConfirmDialog(
        show = show,
        title = "请作者喝杯咖啡",
        summary = "C优化 一直在免费更新。如果它帮你省下了折腾的时间，欢迎扫码支持一下。",
        negativeText = "以后再说",
        positiveText = "不再提醒",
        onDismissRequest = onDismiss,
        onNegative = onDismiss,
        onPositive = onDisable,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.wechat_appreciation_code),
                    contentDescription = stringResource(R.string.about_donation_wechat_code),
                    modifier = Modifier.widthIn(max = 180.dp).fillMaxWidth().aspectRatio(1f),
                )
            }
        },
    )
}