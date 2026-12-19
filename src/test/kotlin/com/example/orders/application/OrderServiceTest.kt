package com.example.orders.application

import com.example.orders.domain.OrderStatus
import com.example.orders.domain.OrderItem
import java.math.BigDecimal
import java.util.UUID
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows

class OrderServiceTest {

    private val repository = InMemoryOrderRepository()
    private val service = OrderService(repository)

    private val customerId = UUID.randomUUID()

    private fun createItem(): OrderItem {
        return OrderItem(
            productId = UUID.randomUUID(),
            quantity = 2,
            unitPrice = BigDecimal("25.00")
        )
    }

    @Test
    fun placeOrderCreatesAndSavesValidOrder() {
        val order = service.placeOrder(
            customerId,
            listOf(createItem())
        )

        assertNotNull(repository.findById(order.id))
        assertEquals(customerId, order.customerId)
        assertEquals(OrderStatus.PENDING, order.status)
        assertEquals(1, order.items.size)
    }

    @Test
    fun confirmOrderChangesPendingToConfirmed() {
        val order = service.placeOrder(
            customerId,
            listOf(createItem())
        )

        val confirmedOrder = service.confirmOrder(order.id)

        assertEquals(OrderStatus.CONFIRMED, confirmedOrder.status)
    }

    @Test
    fun cancelOrderRejectsShippedOrders() {
        val order = service.placeOrder(
            customerId,
            listOf(createItem())
        )

        order.status = OrderStatus.SHIPPED
        repository.save(order)

        assertThrows(IllegalArgumentException::class.java) {
            service.cancelOrder(order.id)
        }

        assertEquals(OrderStatus.SHIPPED, order.status)
    }

    @Test
    fun placeOrderRejectsEmptyItemList() {
        assertThrows(IllegalArgumentException::class.java) {
            service.placeOrder(customerId, emptyList())
        }

        assertEquals(0, repository.findAll().size)
    }

    @Test
    fun confirmOrderRejectsUnknownOrder() {
        assertThrows(IllegalArgumentException::class.java) {
            service.confirmOrder(UUID.randomUUID())
        }
    }

    @Test
    fun cancelOrderChangesPendingToCancelled() {
        val order = service.placeOrder(
            customerId,
            listOf(createItem())
        )

        val cancelledOrder = service.cancelOrder(order.id)

        assertEquals(OrderStatus.CANCELLED, cancelledOrder.status)
    }

    @Test
    fun placeOrderCalculatesCorrectTotal() {
        val order = service.placeOrder(
            customerId,
            listOf(createItem())
        )

        assertEquals(
            BigDecimal("50.00"),
            order.getTotal()
        )
    }
}