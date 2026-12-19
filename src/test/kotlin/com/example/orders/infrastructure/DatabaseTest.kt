package com.example.orders.infrastructure

import org.flywaydb.core.Flyway
import org.flywaydb.database.postgresql.PostgreSQLConfigurationExtension
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

@Testcontainers
abstract class DatabaseTest {

    companion object {

        @Container
        @JvmStatic
        val postgres = PostgreSQLContainer<Nothing>("postgres:14.8").apply {
            withDatabaseName("corporate_test")
            withUsername("test")
            withPassword("test")
        }

        @JvmStatic
        @BeforeAll
        fun setUpDatabase() {

            Database.connect(
                url = postgres.jdbcUrl,
                driver = "org.postgresql.Driver",
                user = postgres.username,
                password = postgres.password
            )

            val flywayConfiguration = Flyway.configure()

            flywayConfiguration
                .getConfigurationExtension(
                    PostgreSQLConfigurationExtension::class.java
                )
                .setTransactionalLock(false)

            flywayConfiguration
                .dataSource(
                    postgres.jdbcUrl,
                    postgres.username,
                    postgres.password
                )
                .locations("classpath:db/migration")
                .load()
                .migrate()
        }
    }

    @BeforeEach
    fun cleanDatabase() {
        transaction {
            exec("DELETE FROM order_items")
            exec("DELETE FROM orders")
            exec("DELETE FROM products")
            exec("DELETE FROM customers")
        }
    }
}