package org.example.repository

import org.example.database.Users
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.core.eq
import java.util.UUID

data class UserRecord(
    val id: UUID,
    val username: String,
    val passwordHash: String,
    val role: String
)

class UserRepository(
    private val database: Database? = null
) {

    fun findByUsername(username: String): UserRecord? {

        return if (database == null) {
            transaction {
                findUser(username)
            }
        } else {
            transaction(database) {
                findUser(username)
            }
        }
    }

    private fun findUser(username: String): UserRecord? {

        return Users
            .selectAll()
            .where { Users.username eq username }
            .singleOrNull()
            ?.let { row ->
                UserRecord(
                    id = row[Users.id],
                    username = row[Users.username],
                    passwordHash = row[Users.passwordHash],
                    role = row[Users.role]
                )
            }
    }
}