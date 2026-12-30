package com.drsprojects.monitoraggiocreditidebiti.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.drsprojects.monitoraggiocreditidebiti.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    theme: ThemeSettings,
    onModeChange: (ThemeMode) -> Unit,
    onPaletteChange: (ColorPalette) -> Unit,
    onBack: () -> Unit,
    sections: @Composable () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.mode), style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().segmentRow()) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = theme.mode == mode,
                        onClick = { onModeChange(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                        label = { Text(stringResource(mode.labelRes)) },
                        modifier = Modifier.segment().testTag("mode-${mode.name}"),
                    )
                }
            }

            Text(stringResource(R.string.color), style = MaterialTheme.typography.titleMedium)
            // Wraps, with a gap: in a plain row the names touched each other with large text.
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ColorPalette.entries
                    .filter { !it.isDynamic || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
                    .forEach { palette ->
                        PaletteSwatch(palette, selected = theme.palette == palette, onClick = { onPaletteChange(palette) })
                    }
            }
            sections()
        }
    }
}

/** Circle background: the dynamic palette is shown as a gradient of all colors. */
private fun swatchBrush(palette: ColorPalette): Brush =
    if (palette.isDynamic) {
        Brush.sweepGradient(
            listOf(Color(0xFF1F5FAD), Color(0xFF00675B), Color(0xFF9A4B00), Color(0xFF6750A4), Color(0xFF1F5FAD)),
        )
    } else {
        SolidColor(palette.previewColor())
    }

@Composable
private fun PaletteSwatch(palette: ColorPalette, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .testTag("palette-${palette.name}"),
    ) {
        val ring = if (selected) {
            Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
        } else {
            Modifier
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(56.dp).clip(CircleShape).background(swatchBrush(palette)).then(ring),
        ) {
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = stringResource(R.string.option_selected), tint = Color.White)
            }
        }
        Text(stringResource(palette.labelRes), style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}
