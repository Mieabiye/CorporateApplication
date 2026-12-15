package org.example

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.example.database.DatabaseSchema
import org.example.dao.DaoCustomerRepository
import org.example.repository.CustomerRepository
import org.example.repository.ProductRepository
import org.example.repository.OrderRepository
import org.example.repository.OrderItemRepository
import org.example.repository.CustomerOrderRepository
import org.example.repository.TransactionCheck
import org.example.model.Customer
import org.example.model.Product
import org.example.model.Order
import org.example.model.OrderItem
import org.example.model.OrderStatus
import org.jetbrains.exposed.v1.jdbc.Database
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
    val config = HikariConfig().apply {
        jdbcUrl = "jdbc:postgresql://localhost:5432/corporate_dev"
        driverClassName = "org.postgresql.Driver"
        username = "gigaide"
        password = System.getenv("DB_PASSWORD")
        maximumPoolSize = 5
    }

    val dataSource = HikariDataSource(config)

    try {
        Database.connect(dataSource)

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

        // CREATE: Create a new order for the original customer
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

        // Save the order
        OrderRepository.create(order)
        println("Order created successfully!")
        println("Order ID: ${order.id}")
        println("Order Status: ${order.status}")

        // UPDATE: Change order status from PENDING to CONFIRMED
        val orderUpdated = OrderRepository.updateStatus(
            order.id,
            OrderStatus.CONFIRMED
        )

        if (orderUpdated) {
            println("Order status updated successfully!")

            // READ: Verify the updated status
            val updatedOrders = OrderRepository.findByCustomerId(
                customer.id
            )
            val updatedOrder = updatedOrders.find {
                it.id == order.id
            }

            println("Updated Order Status: ${updatedOrder?.status}")
        } else {
            println("Order status update failed!")
        }

        // CREATE: Save order items
        order.items.forEach { item ->
            OrderItemRepository.create(item)
        }

        println("Order items saved successfully!")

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

        // Create temporary customer
        CustomerRepository.create(temporaryCustomer)
        println("Temporary customer created successfully!")

        // Delete temporary customer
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
        dataSource.close()
    }
}