package com.mi.onextbox.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mi.onextbox.R
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme

/** C优化 · 赞助页：只保留赞赏码与说明，不再展示赞助榜单。 */
@Composable
internal fun AboutDonationPage() {
    SettingsSection(stringResource(R.string.about_donation_responsible))
    SettingsGroup {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.wechat_appreciation_code),
                contentDescription = stringResource(R.string.about_donation_wechat_code),
                modifier = Modifier.widthIn(max = 172.dp).fillMaxWidth().aspectRatio(1f),
            )
            Text(
                text = stringResource(R.string.about_donation_wechat_note),
                style = COUITheme.textStyles.body1,
                color = COUITheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SettingsDivider()
        Text(
            text = stringResource(R.string.about_donation_instructions),
            style = COUITheme.textStyles.body1,
            color = COUITheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        )
    }
}