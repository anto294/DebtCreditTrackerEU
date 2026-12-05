package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import com.drsprojects.monitoraggiocreditidebiti.data.CategoriaPosizione

/** Icona associata a ogni categoria di posizione. */
fun CategoriaPosizione.icona(): ImageVector = when (this) {
    CategoriaPosizione.MUTUO -> Icons.Default.Home
    CategoriaPosizione.PRESTITO_PERSONALE -> Icons.Default.Person
    CategoriaPosizione.ACQUISTO_RATEALE -> Icons.Default.ShoppingCart
    CategoriaPosizione.PRESTITO_FAMILIARE -> Icons.Default.Favorite
    CategoriaPosizione.ALTRO -> Icons.Default.List
}
