package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import com.drsprojects.monitoraggiocreditidebiti.data.Category

/** Icon of each position category. */
fun Category.icon(): ImageVector = when (this) {
    Category.MORTGAGE -> Icons.Default.Home
    Category.PERSONAL_LOAN -> Icons.Default.Person
    Category.INSTALLMENT_PURCHASE -> Icons.Default.ShoppingCart
    Category.FAMILY_LOAN -> Icons.Default.Favorite
    Category.OTHER -> Icons.AutoMirrored.Filled.List
}
