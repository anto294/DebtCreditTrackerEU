package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/** Below this height the buttons of a [FormDialog] would leave no room for the field being written in. */
private val MIN_HEIGHT_FOR_FIXED_BUTTONS = 300.dp

/**
 * A dialog where the user writes. It looks like an AlertDialog, which on a phone in landscape with the keyboard open
 * went under the keyboard and the status bar, or left no room to see the field, depending on the version of Android.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormDialog(
    title: String,
    onDismissRequest: () -> Unit,
    fields: @Composable ColumnScope.() -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit = {},
) {
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        // As tall as the screen: a window as tall as its content is told only about the part of the keyboard over
        // itself, moves up by half of it, and from Android 11 stops before its buttons are out.
        modifier = Modifier.fillMaxHeight(),
        properties = DialogProperties(decorFitsSystemWindows = false),
    ) {
        DialogSystemBars()
        Box(contentAlignment = Alignment.Center) {
            // Above and below the dialog it is still the window: a touch there closes it, as it does beside it.
            Box(Modifier.matchParentSize().pointerInput(onDismissRequest) { detectTapGestures { onDismissRequest() } })
            // The dialog itself stays clear of the system bars, of the cutout and of the keyboard.
            Box(Modifier.safeDrawingPadding().fillMaxWidth(), propagateMinConstraints = true) {
                FormDialogContent(title, fields, confirmButton, dismissButton)
            }
        }
    }
}

/** The title scrolls with the fields. So do the buttons, when the keyboard leaves little room. */
@Composable
internal fun FormDialogContent(
    title: String,
    fields: @Composable ColumnScope.() -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit = {},
) {
    val buttons: @Composable (Modifier) -> Unit = { modifier ->
        FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            dismissButton()
            confirmButton()
        }
    }
    Surface(
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        contentColor = AlertDialogDefaults.textContentColor,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        BoxWithConstraints {
            val fixedButtons = maxHeight >= MIN_HEIGHT_FOR_FIXED_BUTTONS
            Column {
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(PaddingValues(24.dp, 24.dp, 24.dp, bottom = if (fixedButtons) 0.dp else 24.dp)),
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = AlertDialogDefaults.titleContentColor,
                        modifier = Modifier.padding(bottom = 16.dp),
                    )
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = fields)
                    }
                    if (!fixedButtons) buttons(Modifier.align(Alignment.End).padding(top = 24.dp))
                }
                if (fixedButtons) buttons(Modifier.align(Alignment.End).padding(24.dp))
            }
        }
    }
}
