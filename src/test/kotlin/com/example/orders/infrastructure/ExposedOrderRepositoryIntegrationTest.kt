package com.example.orders.infrastructure

import com.example.orders.domain.Order
import com.example.orders.domain.OrderItem
import com.example.orders.domain.OrderStatus
import com.example.orders.domain.OptimisticLockException
import org.example.database.Customers
import org.example.database.Products
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.util.UUID

class ExposedOrderRepositoryIntegrationTest : DatabaseTest() {

    private val repository = ExposedOrderRepository()

    private fun createCustomer(): UUID {
        val customerId = UUID.randomUUID()

        transaction {
            Customers.insert {
                it[id] = customerId
                it[name] = "Test Customer"
                it[email] = "test-$customerId@example.com"
            }
        }

        return customerId
    }

    private fun createProduct(): UUID {
        val productId = UUID.randomUUID()

        transaction {
            Products.insert {
                it[id] = productId
                it[name] = "Test Product"
                it[price] = BigDecimal("25.00")
            }
        }

        return productId
    }

    private fun createOrder(
        customerId: UUID,
        productId: UUID
    ): Order {
        val item = OrderItem(
            productId = productId,
            quantity = 2,
            unitPrice = BigDecimal("25.00")
        )

        return Order(
            customerId = customerId,
            items = listOf(item)
        )
    }

    @Test
    fun saveOrderInsertsOrderAndItems() {
        val customerId = createCustomer()
        val productId = createProduct()
        val order = createOrder(customerId, productId)

        val savedOrder = repository.save(order)

        assertNotNull(repository.findById(savedOrder.id))
        assertEquals(1, repository.findById(savedOrder.id)?.items?.size)
        assertEquals(0, savedOrder.version)
    }

    @Test
    fun findByIdReturnsOrderWithItems() {
        val customerId = createCustomer()
        val productId = createProduct()
        val order = createOrder(customerId, productId)

        repository.save(order)

        val retrievedOrder = repository.findById(order.id)

        assertNotNull(retrievedOrder)
        assertEquals(order.id, retrievedOrder?.id)
        assertEquals(1, retrievedOrder?.items?.size)
        assertEquals(
            BigDecimal("50.00"),
            retrievedOrder?.getTotal()
        )
    }

    @Test
    fun failedItemInsertRollsBackOrder() {
        val customerId = createCustomer()
        val invalidProductId = UUID.randomUUID()
        val order = createOrder(customerId, invalidProductId)

        assertThrows(Exception::class.java) {
            repository.save(order)
        }

        assertNull(repository.findById(order.id))
    }

    @Test
    fun staleOrderUpdateThrowsOptimisticLockException() {
        val customerId = createCustomer()
        val productId = createProduct()
        val order = createOrder(customerId, productId)

        repository.save(order)

        val firstCopy = repository.findById(order.id)!!
        val secondCopy = repository.findById(order.id)!!

        firstCopy.status = OrderStatus.CONFIRMED
        repository.save(firstCopy)

        secondCopy.status = OrderStatus.CANCELLED

        assertThrows(OptimisticLockException::class.java) {
            repository.save(secondCopy)
        }

        val finalOrder = repository.findById(order.id)

        assertEquals(OrderStatus.CONFIRMED, finalOrder?.status)
        assertEquals(1, finalOrder?.version)
    }

    @Test
    fun findPendingOrdersReturnsOnlyPendingOrders() {
        val customerId = createCustomer()
        val productId = createProduct()
        val pendingOrder = createOrder(customerId, productId)
        val confirmedOrder = createOrder(customerId, productId).apply {
            status = OrderStatus.CONFIRMED
        }

        repository.save(pendingOrder)
        repository.save(confirmedOrder)

        val pendingOrders = repository.findPendingOrders()

        assertEquals(1, pendingOrders.size)
        assertEquals(pendingOrder.id, pendingOrders.first().id)
    }
}