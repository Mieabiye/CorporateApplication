package com.exmple.api

import com.example.customers.application.CustomerService
import com.example.customers.infrastructure.ExposedCustomerRepository
import com.example.orders.application.CreateOrderRequest
import com.example.orders.application.ErrorResponse
import com.example.orders.application.OrderResponse
import com.example.orders.application.OrderService
import com.example.orders.application.UpdateOrderStatusRequest
import com.example.orders.application.toResponse
import com.example.orders.application.validateCreateOrder
import com.example.orders.domain.OrderItem
import com.example.orders.domain.OrderStatus
import com.example.orders.infrastructure.ExposedOrderRepository
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.http.*
import io.ktor.serialization.jackson.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.example.database.DatabaseSchema
import org.jetbrains.exposed.v1.jdbc.Database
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

    install(StatusPages) {

        exception<BadRequestException> { call, cause ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(
                    error = "Invalid request",
                    details = listOfNotNull(cause.message)
                )
            )
        }

        exception<Throwable> { call, _ ->
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(
                    error = "An internal server error occurred"
                )
            )
        }
    }

    val customerRepository = ExposedCustomerRepository()
    val customerService = CustomerService(customerRepository)

    val orderRepository = ExposedOrderRepository()
    val orderService = OrderService(orderRepository)

    routing {

        // Existing Laboratory 4 endpoint
        get("/") {
            call.respondText(
                "Corporate Application REST API is running."
            )
        }

        // Existing Laboratory 4 customer registration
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
                    mapOf(
                        "error" to
                                (e.message ?: "Invalid customer details")
                    )
                )
            }
        }

        // Existing Laboratory 4 order creation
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
                    mapOf(
                        "error" to
                                (e.message ?: "Invalid order details")
                    )
                )
            }
        }

        // Existing Laboratory 4 order retrieval
        get("/orders/{id}") {
            try {
                val orderId = UUID.fromString(
                    call.parameters["id"]
                        ?: throw IllegalArgumentException(
                            "Order ID is required"
                        )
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
                    mapOf(
                        "error" to (e.message ?: "Invalid order ID")
                    )
                )
            }
        }

        // LABORATORY 6: Create an order
        post("/api/v1/orders") {

            val request = call.receive<CreateOrderRequest>()

            val validationErrors = validateCreateOrder(request)

            if (validationErrors.isNotEmpty()) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        error = "Order validation failed",
                        details = validationErrors
                    )
                )
                return@post
            }

            val customerId = UUID.fromString(request.customerId)

            val items = request.items.map { item ->
                OrderItem(
                    productId = UUID.fromString(item.productId),
                    quantity = item.quantity,
                    unitPrice = item.unitPrice
                )
            }

            val order = orderService.placeOrder(
                customerId = customerId,
                items = items
            )

            call.respond(
                HttpStatusCode.Created,
                order.toResponse()
            )
        }

        // LABORATORY 6: Retrieve an order by ID
        get("/api/v1/orders/{id}") {

            val id = try {
                UUID.fromString(call.parameters["id"])
            } catch (e: IllegalArgumentException) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        error = "A valid order UUID is required"
                    )
                )
                return@get
            }

            val order = orderRepository.findById(id)
            if (order == null) {
                call.respond(
                    HttpStatusCode.NotFound,
                    ErrorResponse(error = "Order not found")
                )
            } else {
                call.respond(
                    HttpStatusCode.OK,
                    order.toResponse()
                )
            }
        }

        // LABORATORY 6: Retrieve all orders or filter by status
        get("/api/v1/orders") {

            val statusParameter = call.request.queryParameters["status"]

            val orders = if (statusParameter.isNullOrBlank()) {
                orderRepository.findAll()
            } else {
                val status = try {
                    OrderStatus.valueOf(statusParameter.uppercase())
                } catch (e: IllegalArgumentException) {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse(
                            error = "Invalid order status",
                            details = listOf(
                                "Allowed values: PENDING, CONFIRMED, SHIPPED, CANCELLED"
                            )
                        )
                    )
                    return@get
                }

                orderRepository.findByStatus(status)
            }

            call.respond(
                HttpStatusCode.OK,
                orders.map { it.toResponse() }
            )
        }

        // LABORATORY 6: Update order status
        put("/api/v1/orders/{id}/status") {

            val id = try {
                UUID.fromString(call.parameters["id"])
            } catch (e: IllegalArgumentException) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        error = "A valid order UUID is required"
                    )
                )
                return@put
            }

            val request = call.receive<UpdateOrderStatusRequest>()

            val requestedStatus = try {
                OrderStatus.valueOf(request.status.uppercase())
            } catch (e: IllegalArgumentException) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        error = "Invalid order status",
                        details = listOf(
                            "Allowed values: CONFIRMED, CANCELLED"
                        )
                    )
                )
                return@put
            }

            val existingOrder = orderRepository.findById(id)

            if (existingOrder == null) {
                call.respond(
                    HttpStatusCode.NotFound,
                    ErrorResponse(error = "Order not found")
                )
                return@put
            }

            try {
                val updatedOrder = when (requestedStatus) {
                    OrderStatus.CONFIRMED ->
                        orderService.confirmOrder(id)

                    OrderStatus.CANCELLED ->
                        orderService.cancelOrder(id)

                    else -> {
                        call.respond(
                            HttpStatusCode.BadRequest,
                            ErrorResponse(
                                error = "Unsupported status transition",
                                details = listOf(
                                    "Only CONFIRMED and CANCELLED can be requested through this endpoint"
                                )
                            )
                        )
                        return@put
                    }
                }

                call.respond(
                    HttpStatusCode.OK,
                    updatedOrder.toResponse()
                )
            } catch (e: IllegalArgumentException) {
                call.respond(
                    HttpStatusCode.Conflict,
                    ErrorResponse(
                        error = "Invalid order state transition",
                        details = listOfNotNull(e.message)
                    )
                )
            }
        }
    }
}