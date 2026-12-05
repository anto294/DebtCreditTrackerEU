package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R

import android.os.Build
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImpostazioniScreen(
    impostazioni: ImpostazioniTema,
    onModalita: (ModalitaTema) -> Unit,
    onPalette: (PaletteColore) -> Unit,
    onIndietro: () -> Unit,
    sezioni: @Composable () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.impostazioni)) },
                navigationIcon = {
                    IconButton(onClick = onIndietro) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.indietro))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.modalita), style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                ModalitaTema.entries.forEachIndexed { indice, m ->
                    SegmentedButton(
                        selected = impostazioni.modalita == m,
                        onClick = { onModalita(m) },
                        shape = SegmentedButtonDefaults.itemShape(indice, ModalitaTema.entries.size),
                        label = { Text(stringResource(m.testo)) },
                        modifier = Modifier.testTag("modalita-${m.name}"),
                    )
                }
            }

            Text(stringResource(R.string.colore), style = MaterialTheme.typography.titleMedium)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                PaletteColore.entries
                    .filter { !it.dinamico || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
                    .forEach { p ->
                    ColorePalette(
                        palette = p,
                        selezionata = impostazioni.palette == p,
                        onClick = { onPalette(p) },
                    )
                }
            }
            sezioni()
        }
    }
}

/** Sfondo del cerchio: la palette Dinamico è mostrata come sfumatura di tutti i colori. */
private fun pennello(palette: PaletteColore): Brush =
    if (palette.dinamico) {
        Brush.sweepGradient(
            listOf(
                Color(0xFF1F5FAD),
                Color(0xFF00675B),
                Color(0xFF9A4B00),
                Color(0xFF6750A4),
                Color(0xFF1F5FAD),
            )
        )
    } else {
        SolidColor(palette.coloreAnteprima())
    }

@Composable
private fun ColorePalette(
    palette: PaletteColore,
    selezionata: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("palette-${palette.name}"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(pennello(palette))
                .then(
                    if (selezionata) {
                        Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                    } else {
                        Modifier
                    }
                ),
        ) {
            if (selezionata) {
                Icon(Icons.Default.Check, contentDescription = stringResource(R.string.selezionata), tint = androidx.compose.ui.graphics.Color.White)
            }
        }
        Text(stringResource(palette.testo), style = MaterialTheme.typography.bodySmall)
    }
}
