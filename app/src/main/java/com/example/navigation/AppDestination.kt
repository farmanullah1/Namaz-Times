package com.example.navigation

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class AppDestination(
    val route: String,
    @param:StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    TODAY("today", R.string.nav_today, Icons.Outlined.Schedule, Icons.Filled.Schedule),
    QIBLA("qibla", R.string.nav_qibla, Icons.Outlined.Explore, Icons.Filled.Explore),
    QURAN("quran", R.string.nav_quran, Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook),
    PLACES("places", R.string.nav_places, Icons.Outlined.Place, Icons.Filled.Place),
    MORE("more", R.string.nav_more, Icons.Outlined.MoreHoriz, Icons.Filled.MoreHoriz);

    companion object {
        fun fromRoute(route: String?): AppDestination? =
            entries.firstOrNull { it.route == route }
    }
}

object DetailRoutes {
    const val MOSQUE_LIST = "detail/mosques"
    const val MOSQUE_EDITOR = "detail/mosque_editor?mosqueId={mosqueId}"
    const val HISTORY = "detail/history"
    const val CALCULATION = "detail/calculation"
    const val NOTIFICATION = "detail/notification"
    const val HIJRI = "detail/hijri"
    const val LOCATION = "detail/location"
    const val RELIABILITY = "detail/reliability"
    const val TASBIH = "detail/tasbih"
    const val ADHKAR = "detail/adhkar"
    const val NAMES_99 = "detail/names_99"
    const val ZAKAT = "detail/zakat"
    const val BACKUP = "detail/backup"
    const val PRIVACY = "detail/privacy"
    const val APPEARANCE = "detail/appearance"
    const val ABOUT = "detail/about"
    const val ONBOARDING = "detail/onboarding"
    const val SEARCH = "detail/search"
    const val RAMADAN = "detail/ramadan"
    const val ROUTINES = "detail/routines"

    fun mosqueEditor(mosqueId: String? = null): String =
        if (mosqueId.isNullOrBlank()) "detail/mosque_editor"
        else "detail/mosque_editor?mosqueId=${Uri.encode(mosqueId)}"
}
