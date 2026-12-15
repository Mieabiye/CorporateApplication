package org.example.database

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID

object OrderItems : Table("order_items") {

    val id = javaUUID("id")

    val orderId = reference(
        "order_id",
        Orders.id,
        onDelete = ReferenceOption.CASCADE
    )

    val productId = reference(
        "product_id",
        Products.id,
        onDelete = ReferenceOption.RESTRICT
    )

    val quantity = integer("quantity")

    val unitPrice = decimal("unit_price", 12, 2)

    override val primaryKey = PrimaryKey(id)
}