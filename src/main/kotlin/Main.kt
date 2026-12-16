package org.example

import org.example.database.DatabaseSchema
import org.example.dao.DaoCustomerRepository
import org.example.repository.CustomerRepository
import org.example.repository.ProductRepository
import org.example.repository.OrderRepository
import org.example.repository.OrderItemRepository
import org.example.repository.CustomerOrderRepository
import org.example.repository.TransactionCheck
import org.example.repository.OptimisticLockException
import org.example.model.Customer
import org.example.model.Product
import org.example.model.Order
import org.example.model.OrderItem
import org.example.model.OrderStatus
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.util.UUID
import java.math.BigDecimal
import java.time.LocalDateTime

// LABORATORY 4 IMPORTS
import com.example.customers.application.CustomerService
import com.example.customers.application.OrderPlacedEventHandler
import com.example.customers.infrastructure.ExposedCustomerRepository
import com.example.orders.application.OrderService
import com.example.orders.infrastructure.ExposedOrderRepository
import com.example.orders.domain.OrderItem as Lab4OrderItem

fun main() {

    try {
        // LABORATORY 5: Initialize database through DatabaseFactory
        DatabaseFactory.database

        // Create database tables
        DatabaseSchema.createTables()

        println("Database tables created successfully!")

        // DAO: Create or retrieve a customer
        val daoCustomer = DaoCustomerRepository.findByEmail(
            "dao.customer@example.com"
        ) ?: DaoCustomerRepository.create(
            name = "DAO Test Customer",
            email = "dao.customer@example.com"
        )

        println("\nEXPOSED DAO TEST")
        println("DAO Customer ID: ${daoCustomer.id.value}")
        println("DAO Customer Name: ${daoCustomer.name}")
        println("DAO Customer Email: ${daoCustomer.email}")

        // TRANSACTION: Demonstrate atomicity and rollback
        println("\nTRANSACTION AND ROLLBACK TEST")
        TransactionCheck.demonstrateRollback()

        // CREATE: Find an existing customer or create a new one
        val customer = CustomerRepository.findByEmail(
            "mieabiyegeorge@gmail.com"
        ) ?: Customer(
            id = UUID.randomUUID(),
            name = "George David",
            email = "mieabiyegeorge@gmail.com"
        ).also {
            CustomerRepository.create(it)
            println("Customer created successfully!")
        }

        println("Customer ID: ${customer.id}")
        println("Customer Name: ${customer.name}")
        println("Customer Email: ${customer.email}")

        // READ: Retrieve customer by email
        val retrievedCustomer = CustomerRepository.findByEmail(
            "mieabiyegeorge@gmail.com"
        )

        if (retrievedCustomer != null) {
            println("Customer retrieved successfully!")
            println("Retrieved name: ${retrievedCustomer.name}")
            println("Retrieved email: ${retrievedCustomer.email}")
        } else {
            println("Customer not found!")
        }

        // CREATE: Find an existing product or create a new one
        val product = ProductRepository.findByName("Laptop")
            ?: Product(
                id = UUID.randomUUID(),
                name = "Laptop",
                price = BigDecimal("850.00")
            ).also {
                ProductRepository.create(it)
                println("Product created successfully!")
            }

        println("Product ID: ${product.id}")
        println("Product Name: ${product.name}")
        println("Product Price: ${product.price}")

        // LABORATORY 4: MODULAR MONOLITH TEST
        println("\n===================================")
        println("LABORATORY 4: MODULAR MONOLITH")
        println("===================================")

        // Initialize Customers module
        val lab4CustomerRepository = ExposedCustomerRepository()
        val customerService = CustomerService(lab4CustomerRepository)
        // Register or retrieve a test customer
        val lab4Customer = lab4CustomerRepository.findByEmail(
            "lab4.customer@example.com"
        ) ?: customerService.registerCustomer(
            name = "Laboratory 4 Customer",
            email = "lab4.customer@example.com"
        )

        println("Lab 4 customer registered/retrieved: ${lab4Customer.name}")
        println("Lab 4 customer ID: ${lab4Customer.id}")

        // Start listening for order events
        val eventHandler = OrderPlacedEventHandler()
        eventHandler.startListening()

        // Initialize Orders module
        val lab4OrderRepository = ExposedOrderRepository()
        val orderService = OrderService(lab4OrderRepository)

        // Place an order using the existing Laptop product
        val lab4Order = orderService.placeOrder(
            customerId = lab4Customer.id,
            items = listOf(
                Lab4OrderItem(
                    productId = product.id,
                    quantity = 2,
                    unitPrice = product.price
                )
            )
        )

        println("Lab 4 order placed successfully!")
        println("Lab 4 Order ID: ${lab4Order.id}")
        println("Lab 4 Order Total: ${lab4Order.getTotal()}")
        println("Lab 4 Order Status: ${lab4Order.status}")

        // Confirm the order
        val confirmedLab4Order = orderService.confirmOrder(lab4Order.id)

        println("Lab 4 Order confirmed: ${confirmedLab4Order.status}")

        // LABORATORY 5: ATOMIC ORDER CREATION
        println("\n===================================")
        println("LABORATORY 5: DATA ACCESS LAYER")
        println("===================================")

        val orderId = UUID.randomUUID()

        val order = Order(
            id = orderId,
            customerId = customer.id,
            items = listOf(
                OrderItem(
                    id = UUID.randomUUID(),
                    orderId = orderId,
                    productId = product.id,
                    quantity = 1,
                    unitPrice = product.price
                )
            ),
            status = OrderStatus.PENDING,
            createdAt = LocalDateTime.now()
        )

        // Save order and items atomically
        OrderRepository.create(order)

        println("Order and order items saved successfully!")
        println("Order ID: ${order.id}")
        println("Order Status: ${order.status}")

        // LABORATORY 5: OPTIMISTIC LOCKING
        println("\nOPTIMISTIC LOCKING TEST")

        try {
            // New orders begin with version 0
            val orderUpdated = OrderRepository.updateStatus(
                order.id,
                OrderStatus.CONFIRMED,
                0
            )

            if (orderUpdated) {
                println("Order status updated successfully!")
                println("Order version changed from 0 to 1.")
            }

            // Simulate a stale update using the old version
            try {
                OrderRepository.updateStatus(
                    order.id,
                    OrderStatus.SHIPPED,
                    0
                )
            } catch (e: OptimisticLockException) {
                println("Optimistic locking conflict detected!")
                println(e.message)
            }

        } catch (e: OptimisticLockException) {
            println("Optimistic locking failed: ${e.message}")
        }

        // READ: Retrieve the complete order with its items
        println("\nORDER WITH ITEMS")

        val retrievedOrder = OrderRepository.findWithItems(order.id)

        if (retrievedOrder != null) {
            println("Order retrieved successfully!")
            println("Order ID: ${retrievedOrder.id}")
            println("Order Status: ${retrievedOrder.status}")
            println("Order Total: ${retrievedOrder.getTotal()}")
            println("Number of items: ${retrievedOrder.items.size}")
        } else {
            println("Order not found!")
        }
        // JOIN: Retrieve customer details together with their orders
        println("\nCUSTOMER AND ORDER JOIN RESULTS")
        CustomerOrderRepository.findCustomerOrders()

        // READ: Retrieve orders belonging to the customer
        val customerOrders = OrderRepository.findByCustomerId(customer.id)

        println("Total orders for customer: ${customerOrders.size}")

        customerOrders.forEach {
            println("Retrieved Order ID: ${it.id}")
            println("Retrieved Order Status: ${it.status}")
        }

        // READ: Retrieve items belonging to the new order
        val retrievedItems = OrderItemRepository.findByOrderId(order.id)

        println("Total items in this order: ${retrievedItems.size}")

        retrievedItems.forEach {
            println("Product ID: ${it.productId}")
            println("Quantity: ${it.quantity}")
            println("Unit Price: ${it.unitPrice}")
            println("Subtotal: ${it.getSubtotal()}")
        }

        // LABORATORY 5: FIND OLD PENDING ORDERS
        println("\nPENDING ORDERS OLDER THAN 7 DAYS")

        val oldPendingOrders = OrderRepository.findPendingOlderThan(7)

        println("Number of old pending orders: ${oldPendingOrders.size}")

        oldPendingOrders.forEach {
            println("Order ID: ${it.id}")
            println("Created At: ${it.createdAt}")
        }

        // UPDATE: Change customer's name
        val updateSuccessful = CustomerRepository.updateName(
            "mieabiyegeorge@gmail.com",
            "George David Updated"
        )

        if (updateSuccessful) {
            println("Customer name updated successfully!")

            val updatedCustomer = CustomerRepository.findByEmail(
                "mieabiyegeorge@gmail.com"
            )

            println("Updated name: ${updatedCustomer?.name}")
        } else {
            println("Customer update failed!")
        }

        // DELETE: Test deleting a temporary customer
        val temporaryCustomer = Customer(
            id = UUID.randomUUID(),
            name = "Temporary Customer",
            email = "temporary.customer@example.com"
        )

        CustomerRepository.create(temporaryCustomer)
        println("Temporary customer created successfully!")

        val deleteSuccessful = CustomerRepository.deleteByEmail(
            "temporary.customer@example.com"
        )

        if (deleteSuccessful) {
            println("Temporary customer deleted successfully!")
        } else {
            println("Customer deletion failed!")
        }

        // Verify deletion
        val deletedCustomer = CustomerRepository.findByEmail(
            "temporary.customer@example.com"
        )

        if (deletedCustomer == null) {
            println("Deletion verified: Customer no longer exists!")
        } else {
            println("Deletion verification failed!")
        }

        // Test database connection
        transaction {
            val result = exec("SELECT 1") {
                it.next()
                it.getInt(1)
            }

            println("Database connection successful!")
            println("Query result: $result")
        }

    } catch (e: Exception) {
        println("Database operation failed: ${e.message}")
        e.printStackTrace()
    } finally {
        // Close HikariCP connection pool
        DatabaseFactory.close()
    }
}