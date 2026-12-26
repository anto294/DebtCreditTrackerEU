package com.drsprojects.monitoraggiocreditidebiti.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.security.AppLock
import com.drsprojects.monitoraggiocreditidebiti.security.Authentication

private tailrec fun Context.findActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Shown instead of the data until the user authenticates. */
@Composable
fun LockScreen(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val title = stringResource(R.string.unlock_data)
    var unavailable by remember { mutableStateOf(false) }
    // What the system says when it refuses (e.g. too many attempts), until the next try.
    var refusal by remember { mutableStateOf<String?>(null) }
    val authenticate = {
        val activity = context.findActivity()
        when (Authentication.status(context)) {
            // The screen lock was removed from the phone: the user must not be locked out.
            AppLock.Availability.NOT_SET_UP -> onUnlocked()
            // A temporary state (hardware busy, update pending) must not open the app: try again.
            AppLock.Availability.TEMPORARILY_UNAVAILABLE -> unavailable = true
            AppLock.Availability.READY -> {
                unavailable = false
                refusal = null
                if (activity != null) {
                    Authentication.request(activity, title, onError = { refusal = it.toString() }, onSuccess = onUnlocked)
                }
            }
        }
    }
    LaunchedEffect(Unit) { authenticate() }

    Column(
        // Scrolls: in landscape with large text the button to unlock did not fit.
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(64.dp))
        Text(stringResource(R.string.app_locked), style = MaterialTheme.typography.headlineSmall)
        if (unavailable) {
            Text(
                stringResource(R.string.lock_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        refusal?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        Button(onClick = authenticate) { Text(stringResource(R.string.unlock)) }
    }
}

@Composable
fun LockSection(enabled: Boolean, onChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    var available by remember { mutableStateOf(Authentication.isAvailable(context)) }
    // The user may set a screen lock in the system settings, as the text asks, and come back here.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { available = Authentication.isAvailable(context) }
    val confirmTitle = stringResource(R.string.confirm_identity)

    ToggleRow(
        title = stringResource(R.string.app_lock),
        description = stringResource(
            if (available || enabled) R.string.app_lock_description else R.string.app_lock_unavailable,
        ),
        checked = enabled,
        enabled = available || enabled,
        onCheckedChange = { wanted ->
            // Authentication is required both to enable and to disable.
            val activity = context.findActivity()
            if (!available) {
                onChange(false)
            } else if (activity != null) {
                Authentication.request(activity, confirmTitle) { onChange(wanted) }
            }
        },
        tag = "app-lock",
    )
}
