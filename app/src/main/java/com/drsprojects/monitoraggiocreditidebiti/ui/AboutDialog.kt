package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.drsprojects.monitoraggiocreditidebiti.R

internal const val WEBSITE_HOST = "drsprojects.app"
internal const val WEBSITE_URL = "https://$WEBSITE_HOST"
internal const val SOURCE_URL = "https://github.com/anto294/DebtCreditTrackerEU"

/** App name, version and the links of the developer. The links open in the browser: the app has no Internet access. */
@Composable
fun AboutDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val version = remember { versionName(context) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.about)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.about_version, stringResource(R.string.app_name), version),
                    modifier = Modifier.testTag("about-version"),
                )
                OutlinedButton(
                    onClick = { openLink(context, WEBSITE_URL) },
                    modifier = Modifier.fillMaxWidth().testTag("about-website"),
                ) { Text(stringResource(R.string.about_website, WEBSITE_HOST)) }
                OutlinedButton(
                    onClick = { openLink(context, SOURCE_URL) },
                    modifier = Modifier.fillMaxWidth().testTag("about-source"),
                ) { Text(stringResource(R.string.about_source)) }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.close)) } },
    )
}

private fun versionName(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
} catch (_: PackageManager.NameNotFoundException) {
    ""
}

private fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No browser installed: nothing to open.
    }
}
