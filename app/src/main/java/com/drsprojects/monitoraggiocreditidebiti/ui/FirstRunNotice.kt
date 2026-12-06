package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.drsprojects.monitoraggiocreditidebiti.R

/** Remembers whether the user has read the first run notice. */
class NoticePreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("first_run_notice", Context.MODE_PRIVATE)

    var accepted: Boolean
        get() = prefs.getBoolean(KEY, false)
        set(value) {
            prefs.edit().putBoolean(KEY, value).apply()
        }

    private companion object {
        /** Bump the version to show the notice again when its text changes. */
        const val KEY = "accepted_v1"
    }
}

/** First run notice: it can only be closed with the confirmation button. */
@Composable
fun FirstRunNotice(onAccept: () -> Unit) {
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        icon = { Icon(Icons.Default.Warning, contentDescription = null) },
        title = { Text(stringResource(R.string.notice_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.notice_development))
                Text(stringResource(R.string.notice_liability))
                TextButton(onClick = { showPrivacy = true }, modifier = Modifier.testTag("notice-privacy")) {
                    Text(stringResource(R.string.privacy_title))
                }
            }
        },
        confirmButton = {
            Button(onClick = onAccept, modifier = Modifier.testTag("accept-notice")) {
                Text(stringResource(R.string.notice_confirm))
            }
        },
    )
    if (showPrivacy) PrivacyDialog(onClose = { showPrivacy = false })
}
