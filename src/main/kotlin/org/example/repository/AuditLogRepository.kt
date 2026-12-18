package org.example.repository

import org.example.database.AuditLogs
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.LocalDateTime
import java.util.UUID

class AuditLogRepository {

    fun recordAction(
        userId: UUID,
        action: String,
        orderId: UUID
    ) {
        transaction {
            AuditLogs.insert {
                it[id] = UUID.randomUUID()
                it[AuditLogs.userId] = userId
                it[AuditLogs.action] = action
                it[AuditLogs.orderId] = orderId
                it[createdAt] = LocalDateTime.now()
            }
        }
    }
}