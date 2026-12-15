package org.example.database

import org.example.model.OrderStatus
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.datetime

object Orders : Table("orders") {

    val id = javaUUID("id")

    val customerId = reference(
        "customer_id",
        Customers.id,
        onDelete = ReferenceOption.CASCADE
    )

    val status = enumerationByName(
        "status",
        20,
        OrderStatus::class
    )

    val createdAt = datetime("created_at")

    override val primaryKey = PrimaryKey(id)
}