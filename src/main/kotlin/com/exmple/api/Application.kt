package com.exmple.api

import com.example.customers.application.CustomerService
import com.example.customers.infrastructure.ExposedCustomerRepository
import com.example.orders.application.OrderService
import com.example.orders.domain.OrderItem
import com.example.orders.infrastructure.ExposedOrderRepository
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import org.jetbrains.exposed.v1.jdbc.Database
import org.example.database.DatabaseSchema
import io.ktor.http.*
import io.ktor.serialization.jackson.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.math.BigDecimal
import java.util.UUID

data class RegisterCustomerRequest(
    val name: String,
    val email: String
)

data class PlaceOrderRequest(
    val customerId: UUID,
    val items: List<PlaceOrderItemRequest>
)

data class PlaceOrderItemRequest(
    val productId: UUID,
    val quantity: Int,
    val unitPrice: BigDecimal
)

fun main() {
    val config = HikariConfig().apply {
        jdbcUrl = "jdbc:postgresql://localhost:5432/corporate_dev"
        username = "gigaide"
        password = System.getenv("DB_PASSWORD")
        maximumPoolSize = 5
        driverClassName = "org.postgresql.Driver"
    }

    val dataSource = HikariDataSource(config)

    Database.connect(dataSource)
    DatabaseSchema.createTables()

    println("REST API database connection successful!")

    embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        configureApi()
    }.start(wait = true)
}

fun Application.configureApi() {
    install(ContentNegotiation) {
        jackson {
            registerKotlinModule()
            registerModule(JavaTimeModule())
        }
    }

    val customerRepository = ExposedCustomerRepository()
    val customerService = CustomerService(customerRepository)

    val orderRepository = ExposedOrderRepository()
    val orderService = OrderService(orderRepository)

    routing {
        get("/") {
            call.respondText(
                "Corporate Application REST API is running."
            )
        }

        post("/customers") {
            try {
                val request = call.receive<RegisterCustomerRequest>()

                val customer = customerService.registerCustomer(
                    name = request.name,
                    email = request.email
                )

                call.respond(HttpStatusCode.Created, customer)

            } catch (e: IllegalArgumentException) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    mapOf("error" to (e.message ?: "Invalid customer details"))
                )
            }
        }

        post("/orders") {
            try {
                val request = call.receive<PlaceOrderRequest>()

                val items = request.items.map { item ->
                    OrderItem(
                        productId = item.productId,
                        quantity = item.quantity,
                        unitPrice = item.unitPrice
                    )
                }

                val order = orderService.placeOrder(
                    customerId = request.customerId,
                    items = items
                )

                call.respond(HttpStatusCode.Created, order)

            } catch (e: IllegalArgumentException) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    mapOf("error" to (e.message ?: "Invalid order details"))
                )
            }
        }

        get("/orders/{id}") {
            try {
                val orderId = UUID.fromString(
                    call.parameters["id"]
                        ?: throw IllegalArgumentException("Order ID is required")
                )

                val order = orderRepository.findById(orderId)

                if (order == null) {
                    call.respond(
                        HttpStatusCode.NotFound,
                        mapOf("error" to "Order not found")
                    )
                } else {
                    call.respond(HttpStatusCode.OK, order)
                }

            } catch (e: IllegalArgumentException) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    mapOf("error" to (e.message ?: "Invalid order ID"))
                )
            }
        }
    }
}