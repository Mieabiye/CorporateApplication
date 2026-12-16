package org.example.repository

import org.example.TestDatabaseFactory
import org.example.database.Customers
import org.example.database.DatabaseSchema
import org.example.database.Products
import org.example.database.OrderItems
import org.example.database.Orders
import org.example.database.DaoCustomers
import org.example.model.Order
import org.example.model.OrderItem
import org.example.model.OrderStatus
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.deleteAll
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith

class OrderRepositoryIntegrationTest {

    private val database = TestDatabaseFactory.database

    private lateinit var customerId: UUID
    private lateinit var productId: UUID

    companion object {
        @JvmStatic
        @AfterAll
        fun closeDatabase() {
            TestDatabaseFactory.close()
        }
    }

    @BeforeEach
    fun setUp() {

        DatabaseSchema.createTables(database)

        transaction(database) {

            OrderItems.deleteAll()
            Orders.deleteAll()
            Products.deleteAll()
            Customers.deleteAll()
            DaoCustomers.deleteAll()

            customerId = UUID.randomUUID()
            productId = UUID.randomUUID()

            Customers.insert {
                it[id] = customerId
                it[name] = "Integration Test Customer"
                it[email] = "integration.${customerId}@example.com"
            }

            Products.insert {
                it[id] = productId
                it[name] = "Integration Test Laptop"
                it[price] = BigDecimal("850.00")
            }
        }
    }

    @Test
    fun `should create order with items successfully` () {
        val orderId = UUID.randomUUID()

        val order = Order(
            id = orderId,
            customerId = customerId,
            items = listOf(
                OrderItem(
                    id = UUID.randomUUID(),
                    orderId = orderId,
                    productId = productId,
                    quantity = 2,
                    unitPrice = BigDecimal("850.00")
                )
            ),
            status = OrderStatus.PENDING,
            createdAt = LocalDateTime.now()
        )

        OrderRepository.create(order)

        val retrievedOrder = OrderRepository.findWithItems(orderId)

        assertNotNull(retrievedOrder)
        assertEquals(orderId, retrievedOrder.id)
        assertEquals(1, retrievedOrder.items.size)
        assertEquals(
            BigDecimal("1700.00"),
            retrievedOrder.getTotal()
        )
    }

    @Test
    fun `should rollback order creation when product does not exist` () {
        val orderId = UUID.randomUUID()

        val order = Order(
            id = orderId,
            customerId = customerId,
            items = listOf(
                OrderItem(
                    id = UUID.randomUUID(),
                    orderId = orderId,
                    productId = UUID.randomUUID(),
                    quantity = 1,
                    unitPrice = BigDecimal("500.00")
                )
            ),
            status = OrderStatus.PENDING,
            createdAt = LocalDateTime.now()
        )

        assertFailsWith<Exception> {
            OrderRepository.create(order)
        }

        val retrievedOrder = OrderRepository.findWithItems(orderId)

        assertNull(retrievedOrder)
    }

    @Test
    fun `should detect optimistic locking conflict` () {
        val orderId = UUID.randomUUID()
        val order = Order(
            id = orderId,
            customerId = customerId,
            items = listOf(
                OrderItem(
                    id = UUID.randomUUID(),
                    orderId = orderId,
                    productId = productId,
                    quantity = 1,
                    unitPrice = BigDecimal("850.00")
                )
            ),
            status = OrderStatus.PENDING,
            createdAt = LocalDateTime.now()
        )

        OrderRepository.create(order)

        // First update succeeds using version 0
        val firstUpdate = OrderRepository.updateStatus(
            orderId,
            OrderStatus.CONFIRMED,
            0
        )

        assertTrue(firstUpdate)

        // Second update uses stale version 0 and must fail
        assertFailsWith<OptimisticLockException> {
            OrderRepository.updateStatus(
                orderId,
                OrderStatus.SHIPPED,
                0
            )
        }

        val retrievedOrder = OrderRepository.findWithItems(orderId)

        assertNotNull(retrievedOrder)
        assertEquals(OrderStatus.CONFIRMED, retrievedOrder.status)
    }
}