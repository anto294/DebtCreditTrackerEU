package com.drsprojects.monitoraggiocreditidebiti.ui

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.Lucide
import com.drsprojects.monitoraggiocreditidebiti.R
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType
import kotlinx.serialization.Serializable

/** The screens of the app. Their arguments are checked by the compiler and by the navigation library. */
@Serializable
data class ListRoute(val type: PositionType = PositionType.DEBT)

@Serializable
data class DetailRoute(val id: Long)

/** [id] 0 = a new position. */
@Serializable
data class FormRoute(val type: PositionType, val id: Long)

@Serializable
data object OverviewRoute

@Serializable
data object ArchiveRoute

@Serializable
data object SubscriptionsRoute

@Serializable
data object NotificationsRoute

@Serializable
data object SettingsRoute

@Composable
fun AppNavigation(vm: LedgerViewModel, settings: SettingsViewModel) {
    val navController = rememberNavController()
    val backup: BackupViewModel = viewModel(factory = BackupViewModel.Factory)
    val loadedPositions by vm.positions.collectAsStateWithLifecycle()
    val loadedPayments by vm.payments.collectAsStateWithLifecycle()
    val theme by settings.theme.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()

    // Results of the writes: close the screen that asked for them, or tell that nothing was changed.
    val context = LocalContext.current
    val failedMessage = stringResource(R.string.operation_failed)
    LaunchedEffect(vm) {
        vm.events.collect { event ->
            val destination = navController.currentDestination
            when (event) {
                LedgerEvent.SAVED -> if (destination?.hasRoute<FormRoute>() == true) navController.popBackStack()
                LedgerEvent.ARCHIVED, LedgerEvent.DELETED ->
                    if (destination?.hasRoute<DetailRoute>() == true) navController.popBackStack()
                LedgerEvent.FAILED -> Toast.makeText(context, failedMessage, Toast.LENGTH_LONG).show()
            }
        }
    }

    // Nothing is drawn before the first read of the database, a moment after the start: the list said "no debts" and
    // a balance of zero to whoever has them.
    val positions = loadedPositions ?: return
    val payments = loadedPayments ?: return

    // Closes a screen only if it is still the current one: a double tap does not empty the stack.
    fun close(entry: NavBackStackEntry) {
        if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack()
    }

    // A double tap must not open the same screen twice.
    fun <T : Any> open(route: T) = navController.navigate(route) { launchSingleTop = true }

    NavHost(navController = navController, startDestination = ListRoute()) {

        composable<ListRoute> { entry ->
            val type = entry.toRoute<ListRoute>().type
            ListScreen(
                type = type,
                positions = positions,
                payments = payments,
                today = today,
                onOpen = { id -> open(DetailRoute(id)) },
                onNew = { open(FormRoute(type, 0)) },
                onTypeChange = { newType ->
                    navController.navigate(ListRoute(newType)) {
                        popUpTo<ListRoute> { inclusive = true }
                    }
                },
                onSettings = { open(SettingsRoute) },
                onOverview = { open(OverviewRoute) },
                onArchive = { open(ArchiveRoute) },
                onSubscriptions = { open(SubscriptionsRoute) },
            )
        }

        composable<SubscriptionsRoute> { entry ->
            val subscriptions by vm.subscriptions.collectAsStateWithLifecycle()
            SubscriptionsScreen(
                subscriptions = subscriptions,
                today = today,
                onSave = vm::saveSubscription,
                onDelete = vm::deleteSubscription,
                onBack = { close(entry) },
            )
        }

        composable<DetailRoute> { entry ->
            DetailScreen(
                id = entry.toRoute<DetailRoute>().id,
                vm = vm,
                payments = payments,
                onBack = { close(entry) },
                onEdit = { position -> open(FormRoute(position.type, position.id)) },
            )
        }

        composable<FormRoute> { entry ->
            val route = entry.toRoute<FormRoute>()
            FormScreen(
                type = route.type,
                id = route.id,
                vm = vm,
                onDone = { close(entry) },
            )
        }

        composable<OverviewRoute> { entry ->
            val incomes by vm.incomes.collectAsStateWithLifecycle()
            OverviewScreen(
                positions = positions,
                payments = payments,
                incomes = incomes,
                onSaveIncome = vm::saveIncome,
                onDeleteIncome = vm::deleteIncome,
                today = today,
                onOpen = { id -> open(DetailRoute(id)) },
                onBack = { close(entry) },
            )
        }

        composable<ArchiveRoute> { entry ->
            ArchiveScreen(
                positions = positions,
                payments = payments,
                today = today,
                onOpen = { id -> open(DetailRoute(id)) },
                onRestore = vm::restore,
                onDelete = vm::delete,
                onBack = { close(entry) },
            )
        }

        composable<NotificationsRoute> { entry ->
            val reminders by settings.reminders.collectAsStateWithLifecycle()
            NotificationsScreen(reminders, onChange = settings::setReminders, onBack = { close(entry) })
        }

        composable<SettingsRoute> { entry ->
            val backupMessage by backup.backupMessage.collectAsStateWithLifecycle()
            SettingsScreen(
                theme = theme,
                onModeChange = { settings.setThemeMode(it) },
                onPaletteChange = { settings.setPalette(it) },
                onBack = { close(entry) },
                sections = {
                    LanguageSection()
                    val currency by settings.currency.collectAsStateWithLifecycle()
                    // The amounts are formatted while the screens are drawn and read the currency from snapshot
                    // state: they are drawn again by themselves.
                    CurrencySection(currency, onChange = settings::setCurrency)
                    NavigationRow(
                        icon = Lucide.Bell,
                        title = stringResource(R.string.notifications),
                        description = stringResource(R.string.notifications_description),
                        onClick = { open(NotificationsRoute) },
                        tag = "open-notifications",
                    )
                    val lockEnabled by settings.lockEnabled.collectAsStateWithLifecycle()
                    LockSection(lockEnabled, onChange = settings::setLockEnabled)
                    val cloudBackup by settings.cloudBackup.collectAsStateWithLifecycle()
                    CloudBackupSection(cloudBackup, onChange = settings::setCloudBackup)
                    val passwordRequest by backup.passwordRequest.collectAsStateWithLifecycle()
                    val exportDestination by backup.exportDestination.collectAsStateWithLifecycle()
                    val backupBusy by backup.busy.collectAsStateWithLifecycle()
                    BackupSection(
                        message = backupMessage,
                        onExportPassword = backup::chooseExportPassword,
                        onExport = backup::exportTo,
                        exportDestination = exportDestination,
                        onCancelExport = backup::cancelExport,
                        onImport = { backup.importBackup(it) },
                        passwordRequest = passwordRequest,
                        onPassword = backup::importBackup,
                        onCancelPassword = backup::cancelPasswordRequest,
                        busy = backupBusy,
                    )
                },
            )
        }
    }
}
