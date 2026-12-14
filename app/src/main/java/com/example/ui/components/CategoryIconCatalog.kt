package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryIconCatalog {
    val options: List<CategoryIconOption> = listOf(
        CategoryIconOption("folder", "پوشه", Icons.Rounded.Folder),
        CategoryIconOption("car", "خودرو", Icons.Rounded.DirectionsCar),
        CategoryIconOption("home", "املاک و خانه", Icons.Rounded.Home),
        CategoryIconOption("work", "کسب‌وکار", Icons.Rounded.Work),
        CategoryIconOption("document", "اسناد", Icons.Rounded.Description),
        CategoryIconOption("receipt", "فاکتور", Icons.Rounded.ReceiptLong),
        CategoryIconOption("payments", "مالی", Icons.Rounded.Payments),
        CategoryIconOption("bank", "بانکی", Icons.Rounded.AccountBalance),
        CategoryIconOption("repair", "تعمیرات", Icons.Rounded.Build),
        CategoryIconOption("fuel", "سوخت", Icons.Rounded.LocalGasStation),
        CategoryIconOption("medical", "پزشکی", Icons.Rounded.MedicalServices),
        CategoryIconOption("school", "آموزش", Icons.Rounded.School),
        CategoryIconOption("person", "شخصی", Icons.Rounded.Person),
        CategoryIconOption("business", "شرکت", Icons.Rounded.Business),
        CategoryIconOption("shopping", "خرید", Icons.Rounded.ShoppingBag),
        CategoryIconOption("archive", "بایگانی", Icons.Rounded.Archive),
        CategoryIconOption("star", "مهم", Icons.Rounded.Star),
        CategoryIconOption("favorite", "علاقه‌مندی", Icons.Rounded.Favorite)
    )

    fun resolve(key: String): ImageVector =
        options.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Folder
}
