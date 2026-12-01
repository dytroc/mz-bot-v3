package io.github.dytroc.data.tables

import io.github.dytroc.data.points.PointReason
import io.github.dytroc.utils.JsonParser.appJson
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.datetime.timestamp
import org.jetbrains.exposed.v1.json.jsonb

object PointTransactions : Table("points_transactions") {
    val id = integer("id").autoIncrement()
    val userId = reference("user_id", Users.id, ReferenceOption.CASCADE)

    val amount = long("amount")
    val reason = varchar("reason", 3)
    val timestamp = timestamp("timestamp")
    val extra = jsonb<PointReason>("extra", appJson).nullable()

    override val primaryKey = PrimaryKey(id)

    val idxUserTimestamp = index(
        customIndexName = "idx_transactions_user_timestamp_desc",
        isUnique = false,
        columns = arrayOf(userId, timestamp)
    )

    val idxUserReason = index(
        customIndexName = "idx_transactions_user_reason",
        isUnique = false,
        columns = arrayOf(userId, reason)
    )
}