package com.drsprojects.monitoraggiocreditidebiti.data

import androidx.room.RoomDatabase
import androidx.room.withTransaction

/**
 * Runs several database operations as one unit: either all of them are applied or none.
 * It is an interface so that the repository can be tested without a database.
 */
interface Transactor {
    suspend fun <R> run(block: suspend () -> R): R
}

/** For tests and for code that already runs inside a transaction. */
object NoTransaction : Transactor {
    override suspend fun <R> run(block: suspend () -> R): R = block()
}

class RoomTransactor(private val database: RoomDatabase) : Transactor {
    override suspend fun <R> run(block: suspend () -> R): R = database.withTransaction { block() }
}
