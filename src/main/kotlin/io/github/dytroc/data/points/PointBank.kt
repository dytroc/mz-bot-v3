package io.github.dytroc.data.points

import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.UserBehavior
import io.github.dytroc.data.AltManager
import io.github.dytroc.data.DatabaseHandler.runDb
import io.github.dytroc.data.points.VirtualMoneyManager.virtual
import io.github.dytroc.data.tables.PointTransactions
import io.github.dytroc.data.tables.Users
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.singleOrNull
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.r2dbc.Query
import org.jetbrains.exposed.v1.r2dbc.insert
import org.jetbrains.exposed.v1.r2dbc.select
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.upsert
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

object PointBank {
    val reasonMap by lazy { PointReason::class.sealedSubclasses.mapNotNull {
        val instance = it.objectInstance ?: return@mapNotNull null

        instance.id to instance
    }.toMap() }

    suspend fun UserBehavior.points() = get(this.id)

    suspend operator fun get(userId: Snowflake): Long {
        return Users.select(Users.id, Users.points)
            .where { Users.id eq AltManager.resolve(userId).value }
            .singleOrNull()?.get(Users.points) ?: 0
    }

    suspend fun UserBehavior.hasPoints(amount: Long = 1) = has(id, amount)
    suspend fun UserBehavior.hasVirtual(amount: Long = 1) = hasVirtual(id, amount)
    suspend fun has(userId: Snowflake, amount: Long = 1) = get(userId) >= amount
    suspend fun hasVirtual(userId: Snowflake, amount: Long = 1) = runDb {
        (get(AltManager.resolve(userId)) + userId.virtual) >= amount
    }

    suspend fun addPoints(userId: Snowflake, amount: Long, reason: PointReason) {
        Users.upsert(Users.id, onUpdate = {
            it[Users.points] = Users.points + insertValue(Users.points)
        }) {
            it[Users.id] = userId.value
            it[Users.points] = amount
        }

        PointTransactions.insert {
            it[PointTransactions.userId] = userId.value
            it[PointTransactions.amount] = amount
            it[PointTransactions.timestamp] = Clock.System.now()
            it[PointTransactions.reason] = reason.id
            it[PointTransactions.extra] = reason
        }
    }

    data class RankQuery(
        val rankExpression: ExpressionWithColumnTypeAlias<Long>,
        val pointExpression: Expression<Long>,
        val rankTable: Query,
    )

    fun createRank(
        startDate: Instant? = null
    ): RankQuery {
        val pointsSum = coalesce(PointTransactions.amount.sum(), longLiteral(0L))
        val rankExpression = rank()
            .over()
            .orderBy(pointsSum, SortOrder.DESC)
            .alias("rank")

        val source = if (startDate != null) {
            Users.join(
                otherTable = PointTransactions,
                joinType = JoinType.LEFT,
                onColumn = Users.id,
                otherColumn = PointTransactions.userId,
                additionalConstraint = { PointTransactions.timestamp greaterEq startDate }
            )
        } else {
            Users.join(
                otherTable = PointTransactions,
                joinType = JoinType.LEFT,
                onColumn = Users.id,
                otherColumn = PointTransactions.userId
            )
        }

        val rankTable = source
            .select(Users.id, pointsSum, rankExpression)
            .groupBy(Users.id)

        return RankQuery(rankExpression, pointsSum, rankTable)
    }

    suspend fun getMyRank(userId: Snowflake, startDate: Instant? = null): Pair<Int, Long> {
        val (rankExpression, pointExpression, rankTable) = createRank(startDate)
        val table = rankTable.alias("rank_table")
        val row = table.select(table[pointExpression], table[rankExpression])
            .where { table[Users.id] eq AltManager.resolve(userId).value }
            .singleOrNull()

        return if (row == null) {
            val rankCount = table.select(table[pointExpression]).where {
                table[pointExpression] greater longLiteral(0L)
            }.count()
            rankCount.toInt() + 1 to 0L
        } else row[table[rankExpression]].toInt() to row[table[pointExpression]]
    }

    fun getRecentTransactions(userId: Snowflake, duration: Duration): Flow<TransactionLogs> {
        val previousInstant = Clock.System.now() - duration
        val transactions = PointTransactions.selectAll()
            .where { PointTransactions.userId eq userId.value and PointTransactions.timestamp.greaterEq(previousInstant) }
            .map {
                TransactionLogs(
                reasonMap[it[PointTransactions.reason]] ?: PointReason.Unset,
                it[PointTransactions.amount])
            }

        return transactions
    }

    fun getTransactionsAfter(
        userId: Snowflake, from: Instant, filter: String? = null
    ): Flow<TransactionLogs> {
        val conditions = PointTransactions.userId eq userId.value and PointTransactions.timestamp.greaterEq(from)
        val transactions = PointTransactions.selectAll()
            .where { if (filter == null) conditions else conditions and (PointTransactions.reason eq filter) }
            .map {
                TransactionLogs(
                    reasonMap[it[PointTransactions.reason]] ?: PointReason.Unset,
                    it[PointTransactions.amount])
            }

        return transactions
    }
}