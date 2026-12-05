// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.ui.people.PeopleRoute
import kotlinx.serialization.Serializable

@Serializable
data object TodayKey : NavKey

@Serializable
data object PeopleKey : NavKey

@Serializable
data object StatsKey : NavKey

private enum class Tab(
    val key: NavKey,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int
) {
    Today(TodayKey, R.string.tab_today, R.drawable.ic_sun, R.drawable.ic_sun_filled),
    People(PeopleKey, R.string.tab_people, R.drawable.ic_heart, R.drawable.ic_heart_filled),
    Stats(StatsKey, R.string.tab_stats, R.drawable.ic_chart_pie, R.drawable.ic_chart_pie_filled)
}

/** The bottom bar and the screen above it. Today and Stats stay blank until they are built. */
@Composable
fun BeenAWhileApp() {
    // Holds one tab's key; picking a tab swaps it.
    val backStack = rememberNavBackStack(PeopleKey)

    Scaffold(
        bottomBar = {
            BottomBar(current = backStack.last(), onSelect = {
                backStack[backStack.lastIndex] =
                    it
            })
        }
    ) { padding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.padding(padding),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            transitionSpec = { fadeThrough() },
            entryProvider = entryProvider {
                entry<TodayKey> {}
                entry<PeopleKey> { PeopleRoute(onAdd = {}) }
                entry<StatsKey> {}
            }
        )
    }
}

/**
 * Material's fade-through, for screens that aren't related, like tabs: the old screen fades
 * out quickly, then the new one fades in while growing from 92%.
 */
private fun fadeThrough(): ContentTransform {
    val outMillis = 90
    val inMillis = 210
    return (
        fadeIn(tween(inMillis, delayMillis = outMillis)) +
            scaleIn(tween(inMillis, delayMillis = outMillis), initialScale = 0.92f)
        ) togetherWith fadeOut(tween(outMillis))
}

/** A floating bar on paper (raised in dark mode), as in the spec. */
@Composable
private fun BottomBar(current: NavKey, onSelect: (NavKey) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(Modifier.height(80.dp)) {
            Tab.entries.forEach { tab ->
                val selected = tab.key == current
                NavigationBarItem(
                    selected = selected,
                    onClick = { if (!selected) onSelect(tab.key) },
                    icon = {
                        Icon(
                            painterResource(if (selected) tab.selectedIcon else tab.icon),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                    },
                    label = {
                        Text(
                            stringResource(tab.label),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.primary,
                        selectedTextColor = colors.primary,
                        unselectedIconColor = colors.onSurfaceVariant,
                        unselectedTextColor = colors.onSurfaceVariant,
                        indicatorColor = Color.Transparent
                    )
                )
            }
        }
    }
}
