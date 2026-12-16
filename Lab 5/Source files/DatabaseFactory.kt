package org.example

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.v1.jdbc.Database

object DatabaseFactory {

    private val dataSource: HikariDataSource by lazy {
        val config = HikariConfig().apply {
            jdbcUrl = System.getenv("DB_URL")
                ?: "jdbc:postgresql://localhost:5432/corporate_dev"

            username = System.getenv("DB_USER") ?: "gigaide"

            password = System.getenv("DB_PASSWORD")
                ?: error("DB_PASSWORD environment variable is not set")

            driverClassName = "org.postgresql.Driver"

            maximumPoolSize = 10
            minimumIdle = 2

            isAutoCommit = false

            transactionIsolation = "TRANSACTION_READ_COMMITTED"

            poolName = "CorporateApplicationPool"
        }

        HikariDataSource(config)
    }

    val database: Database by lazy {
        Database.connect(dataSource)
    }

    fun close() {
        if (dataSource.isClosed.not()) {
            dataSource.close()
        }
    }
}