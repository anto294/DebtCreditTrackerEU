package com.drsprojects.monitoraggiocreditidebiti.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.drsprojects.monitoraggiocreditidebiti.data.PositionType

private fun NavBackStackEntry.positionType(): PositionType =
    PositionType.valueOf(arguments?.getString("type") ?: PositionType.DEBT.name)

@Composable
fun AppNavigation(vm: LedgerViewModel) {
    val navController = rememberNavController()
    val positions by vm.positions.collectAsState()
    val payments by vm.payments.collectAsState()
    val theme by vm.theme.collectAsState()
    val today by vm.today.collectAsState()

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
            val subscriptions by vm.subscriptions.collectAsState()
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
            val incomes by vm.incomes.collectAsState()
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
                onDelete = { vm.delete(it) {} },
                onBack = { close(entry) },
            )
        }

        composable("settings") { entry ->
            val backupMessage by vm.backupMessage.collectAsState()
            SettingsScreen(
                theme = theme,
                onModeChange = { vm.setThemeMode(it) },
                onPaletteChange = { vm.setPalette(it) },
                onBack = { close(entry) },
                sections = {
                    LanguageSection()
                    val reminders by vm.reminders.collectAsState()
                    ReminderSection(reminders, onChange = vm::setReminders)
                    val lockEnabled by vm.lockEnabled.collectAsState()
                    LockSection(lockEnabled, onChange = vm::setLockEnabled)
                    val passwordRequest by vm.passwordRequest.collectAsState()
                    BackupSection(
                        message = backupMessage,
                        onExport = vm::exportBackup,
                        onImport = { vm.importBackup(it) },
                        passwordRequest = passwordRequest,
                        onPassword = vm::importBackup,
                        onCancelPassword = vm::cancelPasswordRequest,
                    )
                    PrivacySection()
                },
            )
        }
    }
}
