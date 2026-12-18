package org.example.database

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.datetime

object AuditLogs : Table("audit_log") {

    val id = javaUUID("id")

    val userId = javaUUID("user_id")

    val action = varchar("action", 100)

    val orderId = javaUUID("order_id")

    val createdAt = datetime("created_at")

    override val primaryKey = PrimaryKey(id)
}