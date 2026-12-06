package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector
import com.drsprojects.monitoraggiocreditidebiti.data.Category

/** Icon of each position category. */
fun Category.icon(): ImageVector = when (this) {
    Category.MORTGAGE -> Icons.Default.Home
    Category.CAR -> CarIcon
    Category.PERSONAL_LOAN -> Icons.Default.Person
    Category.INSTALLMENT_PURCHASE -> Icons.Default.ShoppingCart
    Category.ELECTRONICS -> Icons.Default.Phone
    Category.TRAVEL -> PlaneIcon
    Category.FAMILY_LOAN -> Icons.Default.Favorite
    Category.EDUCATION -> Icons.Default.Star
    Category.HEALTH -> Icons.Default.Add
    Category.HOME_IMPROVEMENT -> Icons.Default.Build
    Category.BUSINESS -> Icons.Default.AccountBox
    Category.OTHER -> Icons.AutoMirrored.Filled.List
}

private val CarIcon: ImageVector by lazy {
    materialIcon(name = "Car") {
        materialPath {
            moveTo(18.92f, 6.01f)
            curveTo(18.72f, 5.42f, 18.16f, 5.0f, 17.5f, 5.0f)
            horizontalLineToRelative(-11.0f)
            curveToRelative(-0.66f, 0.0f, -1.21f, 0.42f, -1.42f, 1.01f)
            lineTo(3.0f, 12.0f)
            verticalLineToRelative(8.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(1.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(-1.0f)
            horizontalLineToRelative(12.0f)
            verticalLineToRelative(1.0f)
            curveToRelative(0.0f, 0.55f, 0.45f, 1.0f, 1.0f, 1.0f)
            horizontalLineToRelative(1.0f)
            curveToRelative(0.55f, 0.0f, 1.0f, -0.45f, 1.0f, -1.0f)
            verticalLineToRelative(-8.0f)
            lineToRelative(-2.08f, -5.99f)
            close()
            moveTo(6.5f, 16.0f)
            curveToRelative(-0.83f, 0.0f, -1.5f, -0.67f, -1.5f, -1.5f)
            reflectiveCurveTo(5.67f, 13.0f, 6.5f, 13.0f)
            reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
            reflectiveCurveTo(7.33f, 16.0f, 6.5f, 16.0f)
            close()
            moveTo(17.5f, 16.0f)
            curveToRelative(-0.83f, 0.0f, -1.5f, -0.67f, -1.5f, -1.5f)
            reflectiveCurveToRelative(0.67f, -1.5f, 1.5f, -1.5f)
            reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
            reflectiveCurveToRelative(-0.67f, 1.5f, -1.5f, 1.5f)
            close()
            moveTo(5.0f, 11.0f)
            lineToRelative(1.5f, -4.5f)
            horizontalLineToRelative(11.0f)
            lineTo(19.0f, 11.0f)
            lineTo(5.0f, 11.0f)
            close()
        }
    }
}

private val PlaneIcon: ImageVector by lazy {
    materialIcon(name = "Plane") {
        materialPath {
            moveTo(21.0f, 16.0f)
            verticalLineToRelative(-2.0f)
            lineToRelative(-8.0f, -5.0f)
            lineTo(13.0f, 3.5f)
            curveToRelative(0.0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
            reflectiveCurveTo(10.0f, 2.67f, 10.0f, 3.5f)
            lineTo(10.0f, 9.0f)
            lineToRelative(-8.0f, 5.0f)
            verticalLineToRelative(2.0f)
            lineToRelative(8.0f, -2.5f)
            lineTo(10.0f, 19.0f)
            lineToRelative(-2.0f, 1.5f)
            lineTo(8.0f, 22.0f)
            lineToRelative(3.5f, -1.0f)
            lineToRelative(3.5f, 1.0f)
            verticalLineToRelative(-1.5f)
            lineTo(13.0f, 19.0f)
            verticalLineToRelative(-5.5f)
            lineToRelative(8.0f, 2.5f)
            close()
        }
    }
}
