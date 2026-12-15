package org.example.repository

import org.example.database.Products
import org.example.model.Product
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object ProductRepository {

    // CREATE: Add a new product
    fun create(product: Product): Product {
        transaction {
            Products.insert {
                it[Products.id] = product.id
                it[Products.name] = product.name
                it[Products.price] = product.price
            }
        }

        return product
    }

    // READ: Find a product by name
    fun findByName(name: String): Product? {
        return transaction {
            Products.selectAll()
                .where { Products.name eq name }
                .singleOrNull()
                ?.let { row ->
                    Product(
                        id = row[Products.id],
                        name = row[Products.name],
                        price = row[Products.price]
                    )
                }
        }
    }
}