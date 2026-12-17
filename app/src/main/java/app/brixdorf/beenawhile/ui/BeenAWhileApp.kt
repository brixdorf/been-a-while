// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.brixdorf.beenawhile.AnalyticsEvent
import app.brixdorf.beenawhile.BeenAWhileApplication
import app.brixdorf.beenawhile.NotificationTap
import app.brixdorf.beenawhile.R
import app.brixdorf.beenawhile.data.SetupRepository
import app.brixdorf.beenawhile.reminders.Opens
import app.brixdorf.beenawhile.ui.people.PeopleRoute
import app.brixdorf.beenawhile.ui.person.PersonRoute
import app.brixdorf.beenawhile.ui.picker.PickerRoute
import app.brixdorf.beenawhile.ui.settings.AboutRoute
import app.brixdorf.beenawhile.ui.settings.BackupRoute
import app.brixdorf.beenawhile.ui.settings.BatteryHelpRoute
import app.brixdorf.beenawhile.ui.settings.FeedbackRoute
import app.brixdorf.beenawhile.ui.settings.LicenceRoute
import app.brixdorf.beenawhile.ui.settings.PrivacyScreen
import app.brixdorf.beenawhile.ui.settings.SettingsLinks
import app.brixdorf.beenawhile.ui.settings.SettingsRoute
import app.brixdorf.beenawhile.ui.settings.YourTimesRoute
import app.brixdorf.beenawhile.ui.setup.ContactsAskRoute
import app.brixdorf.beenawhile.ui.setup.NotificationsAskRoute
import app.brixdorf.beenawhile.ui.setup.OneByOneRoute
import app.brixdorf.beenawhile.ui.setup.RemindersRoute
import app.brixdorf.beenawhile.ui.setup.WelcomeScreen
import app.brixdorf.beenawhile.ui.setup.mayReadContacts
import app.brixdorf.beenawhile.ui.stats.MilestoneOverlay
import app.brixdorf.beenawhile.ui.stats.StatsRoute
import app.brixdorf.beenawhile.ui.today.ReachOutUndo
import app.brixdorf.beenawhile.ui.today.TodayRoute
import app.brixdorf.beenawhile.ui.today.TodayViewModel
import app.brixdorf.beenawhile.ui.today.UndoSnackbar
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

@Serializable
data object WelcomeKey : NavKey

@Serializable
data object ContactsAskKey : NavKey

/** [ticked]: contacts to start ticked, unsaved (lookup key to number), from the one-by-one screen. */
@Serializable
data class PickerKey(val inSetup: Boolean, val ticked: Map<String, String> = emptyMap()) : NavKey

@Serializable
data class OneByOneKey(val inSetup: Boolean) : NavKey

/** Setup step 2: how reminders are timed. */
@Serializable
data object RemindersKey : NavKey

/** Setup step 3: allowing notifications. */
@Serializable
data object NotificationsAskKey : NavKey

/** The battery help, from Today's banner or Settings. */
@Serializable
data object BatteryHelpKey : NavKey

/** Someone's page, from Your people. */
@Serializable
data class PersonKey(val id: Long) : NavKey

/** The tabs with the bottom bar. */
@Serializable
data object HomeKey : NavKey

@Serializable
data object SettingsKey : NavKey

/** [switching]: opened by picking I choose, which Save then turns on. */
@Serializable
data class YourTimesKey(val switching: Boolean) : NavKey

@Serializable
data object BackupKey : NavKey

@Serializable
data object FeedbackKey : NavKey

@Serializable
data object PrivacyKey : NavKey

@Serializable
data object AboutKey : NavKey

/** The licence of what has this [name], or the app's own. */
@Serializable
data class LicenceKey(val name: String?) : NavKey

/**
 * The launch screen, then first-time setup until it is done, then the tabs. Each new [tap] on a
 * notification brings what it opens to the front.
 */
@Composable
fun BeenAWhileApp(setupRepository: SetupRepository, tap: NotificationTap? = null) {
    val setupDone by setupRepository.setupDone.collectAsStateWithLifecycle(initialValue = null)
    // Once each time the app starts, not after rotating.
    var launching by rememberSaveable { mutableStateOf(true) }
    AnimatedContent(launching, transitionSpec = { fadeThrough() }, label = "launch") { showLaunch ->
        if (showLaunch) {
            LaunchScreen(onDone = { launching = false })
        } else {
            Box(Modifier.fillMaxSize()) {
                setupDone?.let { done -> AppNavigation(startInSetup = !done, tap) }
            }
        }
    }
}

@Composable
private fun AppNavigation(startInSetup: Boolean, tap: NotificationTap?) {
    val backStack = rememberNavBackStack(if (startInSetup) WelcomeKey else HomeKey)
    val context = LocalContext.current
    val container = (context.applicationContext as BeenAWhileApplication).container
    val slide = with(LocalDensity.current) { 30.dp.roundToPx() }

    /** After people are picked: in setup, on to step 2; otherwise back to Your people. */
    fun done(inSetup: Boolean) {
        if (inSetup) backStack.add(RemindersKey) else backStack.removeLastOrNull()
    }

    /** Setup is over: the tabs replace every setup screen, so Back leaves the app. */
    fun finishSetup() {
        backStack.add(HomeKey)
        backStack.subList(0, backStack.lastIndex).clear()
    }

    // Coming back to the tabs must not repeat a tap.
    var handled by remember { mutableStateOf<NotificationTap?>(null) }
    LaunchedEffect(tap) {
        // Screens opened over the tabs (the picker, say) close.
        val home = backStack.indexOf(HomeKey)
        if (tap != null && home >= 0) backStack.subList(home + 1, backStack.size).clear()
    }

    // The screen's background, and the theme's text colour for every screen on it.
    Surface(color = MaterialTheme.colorScheme.background) {
        NavDisplay(
            backStack = backStack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            transitionSpec = { sharedAxisX(slide, forward = true) },
            popTransitionSpec = { sharedAxisX(slide, forward = false) },
            predictivePopTransitionSpec = { sharedAxisX(slide, forward = false) },
            entryProvider = entryProvider {
                entry<WelcomeKey> {
                    WelcomeScreen(
                        onNext = {
                            container.analytics.track(AnalyticsEvent.SetupStarted)
                            backStack.add(ContactsAskKey)
                        }
                    )
                }
                entry<ContactsAskKey> {
                    ContactsAskRoute(
                        onBack = { backStack.removeLastOrNull() },
                        onContactsAllowed = { backStack.add(PickerKey(inSetup = true)) },
                        onContactsRefused = { backStack.add(OneByOneKey(inSetup = true)) },
                        onOneByOne = { backStack.add(OneByOneKey(inSetup = true)) }
                    )
                }
                entry<PickerKey> { key ->
                    PickerRoute(
                        inSetup = key.inSetup,
                        ticked = key.ticked,
                        onBack = { backStack.removeLastOrNull() },
                        onDone = { done(key.inSetup) }
                    )
                }
                entry<OneByOneKey> { key ->
                    OneByOneRoute(
                        inSetup = key.inSetup,
                        onBack = { backStack.removeLastOrNull() },
                        onDone = { done(key.inSetup) },
                        onContactsAllowed = { added ->
                            backStack[backStack.lastIndex] = PickerKey(
                                key.inSetup,
                                added.associate { it.lookupKey to it.phoneNumber }
                            )
                        }
                    )
                }
                entry<RemindersKey> {
                    RemindersRoute(
                        onBack = { backStack.removeLastOrNull() },
                        onNext = { backStack.add(NotificationsAskKey) }
                    )
                }
                entry<NotificationsAskKey> {
                    NotificationsAskRoute(
                        onBack = { backStack.removeLastOrNull() },
                        onDone = { finishSetup() }
                    )
                }
                entry<BatteryHelpKey> {
                    BatteryHelpRoute(onBack = { backStack.removeLastOrNull() })
                }
                entry<PersonKey> { key ->
                    // Only itself: closed by Back and by Remove, which can come together.
                    PersonRoute(key.id, onBack = { backStack.remove(key) })
                }
                entry<SettingsKey> {
                    SettingsRoute(
                        onBack = { backStack.removeLastOrNull() },
                        links = SettingsLinks(
                            yourTimes = { backStack.add(YourTimesKey(it)) },
                            batteryHelp = { backStack.add(BatteryHelpKey) },
                            backup = { backStack.add(BackupKey) },
                            feedback = { backStack.add(FeedbackKey) },
                            privacy = { backStack.add(PrivacyKey) },
                            about = { backStack.add(AboutKey) }
                        )
                    )
                }
                entry<YourTimesKey> { key ->
                    YourTimesRoute(key.switching, onBack = { backStack.removeLastOrNull() })
                }
                entry<BackupKey> { BackupRoute(onBack = { backStack.removeLastOrNull() }) }
                entry<FeedbackKey> { FeedbackRoute(onBack = { backStack.removeLastOrNull() }) }
                entry<PrivacyKey> {
                    PrivacyScreen(
                        onBack = { backStack.removeLastOrNull() },
                        onFullPolicy = { context.openPage(PRIVACY_POLICY_URL) }
                    )
                }
                entry<AboutKey> {
                    AboutRoute(
                        onBack = { backStack.removeLastOrNull() },
                        onLicence = { backStack.add(LicenceKey(it)) }
                    )
                }
                entry<LicenceKey> { key ->
                    LicenceRoute(key.name, onBack = { backStack.removeLastOrNull() })
                }
                // Setup ending and the tabs are unrelated screens, so they fade through.
                entry<HomeKey>(metadata = NavDisplay.transitionSpec { fadeThrough() }) {
                    HomeScreen(
                        tap = tap.takeIf { it != handled },
                        onTapHandled = { handled = tap },
                        onAdd = {
                            backStack.add(
                                if (context.mayReadContacts()) {
                                    PickerKey(inSetup = false)
                                } else {
                                    OneByOneKey(inSetup = false)
                                }
                            )
                        },
                        onPerson = {
                            // Not twice for a double tap.
                            if (backStack.last() == HomeKey) backStack.add(PersonKey(it))
                        },
                        onSettings = { backStack.add(SettingsKey) },
                        onBatteryHelp = { backStack.add(BatteryHelpKey) }
                    )
                }
            }
        )
    }
}

/**
 * Material's shared axis on X, for steps of one task: the old screen fades out quickly while
 * both slide [slide] pixels, then the new one fades in. [forward] slides to the left. A little
 * slower than Material's 300 ms, so the slide is noticed.
 */
private fun sharedAxisX(slide: Int, forward: Boolean): ContentTransform {
    val millis = 400
    val outMillis = 120
    val direction = if (forward) 1 else -1
    return (
        slideInHorizontally(tween(millis, easing = FastOutSlowInEasing)) { slide * direction } +
            fadeIn(
                tween(millis - outMillis, delayMillis = outMillis, easing = LinearOutSlowInEasing)
            )
        ) togetherWith (
        slideOutHorizontally(tween(millis, easing = FastOutSlowInEasing)) { -slide * direction } +
            fadeOut(tween(outMillis, easing = FastOutLinearInEasing))
        )
}

/**
 * The bottom bar and the screen above it, and a milestone over both when one is reached. A new
 * [tap] shows what it opens, with Today ready to reveal.
 */
@Composable
private fun HomeScreen(
    tap: NotificationTap?,
    onTapHandled: () -> Unit,
    onAdd: () -> Unit,
    onPerson: (id: Long) -> Unit,
    onSettings: () -> Unit,
    onBatteryHelp: () -> Unit
) {
    // Holds one tab's key; picking a tab swaps it.
    val backStack = rememberNavBackStack(TodayKey)
    // Kept here rather than by the Today tab, so who was picked stays through tab switches.
    val todayViewModel: TodayViewModel = viewModel(factory = TodayViewModel.Factory)
    val share = rememberShareApp()
    LaunchedEffect(tap) {
        when (tap?.opens) {
            Opens.TODAY -> {
                backStack[backStack.lastIndex] = TodayKey
                todayViewModel.readyToReveal()
            }

            Opens.PEOPLE -> backStack[backStack.lastIndex] = PeopleKey

            Opens.STATS -> backStack[backStack.lastIndex] = StatsKey

            Opens.SHARE -> share()

            null -> return@LaunchedEffect
        }
        onTapHandled()
    }
    val snackbars = remember { SnackbarHostState() }
    ReachOutUndo(todayViewModel, snackbars, mayInterrupt = { backStack.last() == TodayKey })
    val milestone by todayViewModel.milestone.collectAsStateWithLifecycle()

    Box {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbars) { UndoSnackbar(it) } },
            bottomBar = {
                BottomBar(current = backStack.last(), onSelect = {
                    backStack[backStack.lastIndex] = it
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
                    entry<TodayKey> {
                        TodayRoute(todayViewModel, onAdd, onSettings, onBatteryHelp)
                    }
                    entry<PeopleKey> { PeopleRoute(onAdd = onAdd, onOpen = onPerson) }
                    entry<StatsKey> {
                        StatsRoute(
                            // Debug app only.
                            onMilestone = { todayViewModel.showMilestone(50) }
                        )
                    }
                }
            )
        }
        MilestoneOverlay(milestone, todayViewModel::closeMilestone, share)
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
