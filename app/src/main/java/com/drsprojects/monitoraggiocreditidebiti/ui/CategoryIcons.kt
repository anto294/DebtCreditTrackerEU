package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.Briefcase
import com.composables.icons.lucide.Banknote
import com.composables.icons.lucide.Car
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.GraduationCap
import com.composables.icons.lucide.Hammer
import com.composables.icons.lucide.HandHeart
import com.composables.icons.lucide.HeartPulse
import com.composables.icons.lucide.House
import com.composables.icons.lucide.KeyRound
import com.composables.icons.lucide.Landmark
import com.composables.icons.lucide.Laptop
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plane
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.ShoppingCart
import com.composables.icons.lucide.Sofa
import com.composables.icons.lucide.Tag
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.Wallet
import com.drsprojects.monitoraggiocreditidebiti.data.Category

/** Icon of each position category. */
@Suppress("CyclomaticComplexMethod") // A lookup table: the exhaustive when catches a missing icon.
fun Category.icon(): ImageVector = when (this) {
    Category.MORTGAGE -> Lucide.House
    Category.CAR -> Lucide.Car
    Category.PERSONAL_LOAN -> Lucide.Wallet
    Category.SALARY_BACKED_LOAN -> Lucide.Banknote
    Category.CREDIT_CARD -> Lucide.CreditCard
    Category.INSTALLMENT_PURCHASE -> Lucide.ShoppingCart
    Category.FURNITURE -> Lucide.Sofa
    Category.ELECTRONICS -> Lucide.Laptop
    Category.TRAVEL -> Lucide.Plane
    Category.FAMILY_LOAN -> Lucide.HandHeart
    Category.EDUCATION -> Lucide.GraduationCap
    Category.HEALTH -> Lucide.HeartPulse
    Category.HOME_IMPROVEMENT -> Lucide.Hammer
    Category.BUSINESS -> Lucide.Briefcase
    Category.TAXES -> Lucide.Landmark
    Category.FRIEND_LOAN -> Lucide.Users
    Category.INSTALLMENT_SALE -> Lucide.Tag
    Category.RENT -> Lucide.KeyRound
    Category.ADVANCED_EXPENSES -> Lucide.ReceiptText
    Category.OTHER -> Lucide.Ellipsis
}
