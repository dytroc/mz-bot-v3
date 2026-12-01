package io.github.dytroc.data.tables

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.datetime.datetime

object DailyChecks : Table("daily_checks") {
    val userId = reference("user_id", Users.id, ReferenceOption.CASCADE)
    val lastChecked = datetime("last_checked")

    override val primaryKey = PrimaryKey(userId)
}