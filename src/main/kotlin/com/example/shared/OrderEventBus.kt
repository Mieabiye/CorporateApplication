package com.example.shared

import java.util.concurrent.CopyOnWriteArrayList

object OrderEventBus {

    private val listeners =
        CopyOnWriteArrayList<(OrderPlaced) -> Unit>()

    fun subscribe(listener: (OrderPlaced) -> Unit) {
        listeners.add(listener)
    }

    fun publish(event: OrderPlaced) {
        listeners.forEach { listener ->
            listener(event)
        }
    }
}