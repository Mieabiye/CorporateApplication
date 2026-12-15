package com.example.customers.application

import com.example.shared.OrderEventBus
import com.example.shared.OrderPlaced

class OrderPlacedEventHandler {

    fun startListening() {
        OrderEventBus.subscribe { event ->
            handle(event)
        }
    }

    private fun handle(event: OrderPlaced) {
        println(
            "Customers module received OrderPlaced event: " +
                    "Order ID = ${event.orderId}, " +
                    "Customer ID = ${event.customerId}"
        )
    }
}