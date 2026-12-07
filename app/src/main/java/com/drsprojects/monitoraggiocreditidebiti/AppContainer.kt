package com.drsprojects.monitoraggiocreditidebiti

import android.content.Context
import com.drsprojects.monitoraggiocreditidebiti.data.AppDatabase
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerDao
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerRepository
import com.drsprojects.monitoraggiocreditidebiti.ui.AppSettings

/**
 * The objects shared by the whole process, created once and by hand: the screens, the reminder worker, the
 * notification receiver and the widget all get the same database and repository from here instead of building
 * their own. Everything is lazy, so a process started for a receiver opens only what it uses.
 *
 * It is a plain class on purpose: the dependencies are already passed through constructors, so moving to a
 * dependency injection framework later only means replacing this class.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.get(appContext) }
    val dao: LedgerDao by lazy { database.dao() }
    val repository: LedgerRepository by lazy { LedgerRepository.create(database) }
    val settings: AppSettings by lazy { AppSettings(appContext) }
}

/** The [AppContainer] of the running application. */
val Context.container: AppContainer
    get() = (applicationContext as? LedgerApplication)?.container
        ?: error("The application is not a LedgerApplication: declare it in the manifest")
