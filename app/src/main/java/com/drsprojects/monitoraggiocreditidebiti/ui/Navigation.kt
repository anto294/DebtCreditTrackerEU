package com.drsprojects.monitoraggiocreditidebiti.ui

import android.app.Activity
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.drsprojects.monitoraggiocreditidebiti.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.composables.icons.lucide.Bell
import com.composables.icons.lucide.Lucide
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType

private fun NavBackStackEntry.positionType(): PositionType =
    // An unknown value must not crash the screen: fall back to the default.
    PositionType.entries.firstOrNull { it.name == arguments?.getString("type") } ?: PositionType.DEBT

@Composable
fun AppNavigation(vm: LedgerViewModel) {
    val navController = rememberNavController()
    val positions by vm.positions.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()

    // Results of the writes: close the screen that asked for them, or tell that nothing was changed.
    val context = LocalContext.current
    val failedMessage = stringResource(R.string.operation_failed)
    LaunchedEffect(vm) {
        vm.events.collect { event ->
            val route = navController.currentDestination?.route.orEmpty()
            when (event) {
                LedgerEvent.SAVED -> if (route.startsWith("form/")) navController.popBackStack()
                LedgerEvent.ARCHIVED, LedgerEvent.DELETED ->
                    if (route.startsWith("detail/")) navController.popBackStack()
                LedgerEvent.FAILED -> Toast.makeText(context, failedMessage, Toast.LENGTH_LONG).show()
            }
        }
    }

    // Closes a screen only if it is still the current one: a double tap does not empty the stack.
    fun close(entry: NavBackStackEntry) {
        if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack()
    }

    // A double tap must not open the same screen twice.
    fun open(route: String) = navController.navigate(route) { launchSingleTop = true }

    NavHost(navController = navController, startDestination = "list/${PositionType.DEBT.name}") {

        composable("list/{type}") { entry ->
            val type = entry.positionType()
            ListScreen(
                type = type,
                positions = positions,
                payments = payments,
                today = today,
                onOpen = { id -> open("detail/$id") },
                onNew = { open("form/${type.name}/0") },
                onTypeChange = { newType ->
                    navController.navigate("list/${newType.name}") {
                        popUpTo("list/{type}") { inclusive = true }
                    }
                },
                onSettings = { open("settings") },
                onOverview = { open("overview") },
                onArchive = { open("archive") },
                onSubscriptions = { open("subscriptions") },
            )
        }

        composable("subscriptions") { entry ->
            val subscriptions by vm.subscriptions.collectAsStateWithLifecycle()
            SubscriptionsScreen(
                subscriptions = subscriptions,
                today = today,
                onSave = vm::saveSubscription,
                onDelete = vm::deleteSubscription,
                onBack = { close(entry) },
            )
        }

        composable("detail/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            DetailScreen(
                id = entry.arguments?.getLong("id") ?: 0L,
                vm = vm,
                payments = payments,
                onBack = { close(entry) },
                onEdit = { position -> open("form/${position.type.name}/${position.id}") },
            )
        }

        composable("form/{type}/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            FormScreen(
                type = entry.positionType(),
                id = entry.arguments?.getLong("id") ?: 0L,
                vm = vm,
                onDone = { close(entry) },
            )
        }

        composable("overview") { entry ->
            val incomes by vm.incomes.collectAsStateWithLifecycle()
            OverviewScreen(
                positions = positions,
                payments = payments,
                incomes = incomes,
                onSaveIncome = vm::saveIncome,
                onDeleteIncome = vm::deleteIncome,
                today = today,
                onOpen = { id -> open("detail/$id") },
                onBack = { close(entry) },
            )
        }

        composable("archive") { entry ->
            ArchiveScreen(
                positions = positions,
                payments = payments,
                today = today,
                onOpen = { id -> open("detail/$id") },
                onRestore = vm::restore,
                onDelete = vm::delete,
                onBack = { close(entry) },
            )
        }

        composable("notifications") { entry ->
            val reminders by vm.reminders.collectAsStateWithLifecycle()
            NotificationsScreen(reminders, onChange = vm::setReminders, onBack = { close(entry) })
        }

        composable("settings") { entry ->
            val backupMessage by vm.backupMessage.collectAsStateWithLifecycle()
            SettingsScreen(
                theme = theme,
                onModeChange = { vm.setThemeMode(it) },
                onPaletteChange = { vm.setPalette(it) },
                onBack = { close(entry) },
                sections = {
                    LanguageSection()
                    val currency by vm.currency.collectAsStateWithLifecycle()
                    CurrencySection(currency) {
                        vm.setCurrency(it)
                        // The screens format every amount while they are drawn: draw them again.
                        (context as? Activity)?.recreate()
                    }
                    NavigationRow(
                        icon = Lucide.Bell,
                        title = stringResource(R.string.notifications),
                        description = stringResource(R.string.notifications_description),
                        onClick = { open("notifications") },
                        tag = "open-notifications",
                    )
                    val lockEnabled by vm.lockEnabled.collectAsStateWithLifecycle()
                    LockSection(lockEnabled, onChange = vm::setLockEnabled)
                    val cloudBackup by vm.cloudBackup.collectAsStateWithLifecycle()
                    CloudBackupSection(cloudBackup, onChange = vm::setCloudBackup)
                    val passwordRequest by vm.passwordRequest.collectAsStateWithLifecycle()
                    BackupSection(
                        message = backupMessage,
                        onExport = vm::exportBackup,
                        onImport = { vm.importBackup(it) },
                        passwordRequest = passwordRequest,
                        onPassword = vm::importBackup,
                        onCancelPassword = vm::cancelPasswordRequest,
                    )
                },
            )
        }
    }
}
