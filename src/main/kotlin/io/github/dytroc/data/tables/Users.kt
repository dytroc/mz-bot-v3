package io.github.dytroc.data.tables

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.datetime.date

object Users : Table("users") {
    val id = ulong("id")
    val points = long("points").default(0)
    val birthday = date("birthday").nullable()

    override val primaryKey = PrimaryKey(id)
}