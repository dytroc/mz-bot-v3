package io.github.dytroc.data

import io.github.dytroc.data.tables.DailyChecks
import io.github.dytroc.data.tables.PointTransactions
import io.github.dytroc.data.tables.Users
import io.github.dytroc.utils.SystemHelper.env
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase
import org.jetbrains.exposed.v1.r2dbc.SchemaUtils
import org.jetbrains.exposed.v1.r2dbc.transactions.suspendTransaction

object DatabaseHandler {
    val db = R2dbcDatabase.connect(
        url = "r2dbc:postgresql://localhost:${env("MZ_DB_PORT")}/${env("MZ_DB_NAME")}",
        driver = "postgresql",
        user = env("MZ_DB_USER"),
        password = env("MZ_DB_PASSWORD")
    )

    suspend inline fun <T> runDb(crossinline block: suspend () -> T): T = withContext(Dispatchers.IO) {
        suspendTransaction(db = db) {
            block()
        }
    }

    suspend fun initTable() = runDb {
        SchemaUtils.create(DailyChecks, Users, PointTransactions)
    }
}