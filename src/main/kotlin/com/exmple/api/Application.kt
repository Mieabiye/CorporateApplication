package com.exmple.api

import com.example.customers.application.CustomerService
import com.example.customers.infrastructure.ExposedCustomerRepository
import com.example.orders.application.CreateOrderRequest
import com.example.orders.application.ErrorResponse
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
import io.ktor.server.auth.authenticate
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.auth.principal
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.plugins.callid.CallId
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.callid.callIdMdc
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.ktor.server.metrics.micrometer.MicrometerMetrics
import org.slf4j.event.Level
import org.jetbrains.exposed.v1.jdbc.Database
import org.example.security.configureJwtAuthentication
import org.example.repository.AuditLogRepository
import org.flywaydb.core.Flyway
import org.flywaydb.database.postgresql.PostgreSQLConfigurationExtension
import java.math.BigDecimal
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private lateinit var appDataSource: HikariDataSource

private val prometheusRegistry =
    PrometheusMeterRegistry(PrometheusConfig.DEFAULT)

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
    val dbUrl = System.getenv("DB_URL")
        ?: "jdbc:postgresql://localhost:5432/corporate_flywave_lab7"

    val dbUser = System.getenv("DB_USER") ?: "gigaide"

    val dbPassword = System.getenv("DB_PASSWORD")
        ?: error("DB_PASSWORD environment variable is not configured")

    // Create the database connection pool first.
    val config = HikariConfig().apply {
        jdbcUrl = dbUrl
        username = dbUser
        password = dbPassword
        maximumPoolSize = 5
        driverClassName = "org.postgresql.Driver"
    }

    val dataSource = HikariDataSource(config)
    appDataSource = dataSource

    // Give Flyway the existing Hikari connection pool.
    val flywayConfiguration = Flyway.configure()

    flywayConfiguration
        .getConfigurationExtension(
            PostgreSQLConfigurationExtension::class.java
        )
        .setTransactionalLock(false)

    flywayConfiguration
        .dataSource(dataSource)
        .locations("classpath:db/migration")
        .load()
        .migrate()

    println("Flyway database migrations completed successfully!")

    // Connect Exposed using the same connection pool.
    Database.connect(dataSource)

    println("REST API database connection successful!")

    // Configure Ktor graceful shutdown.
    val server = embeddedServer(
        Netty,
        configure = {
            connectors.add(
                EngineConnectorBuilder().apply {
                    host = "0.0.0.0"
                    port = 8080
                }
            )

            shutdownGracePeriod = 7000
            shutdownTimeout = 15000
        }
    ) {
        configureApi()
    }

    try {
        server.start(wait = true)
    } finally {
        dataSource.close()
        println("HikariCP connection pool closed.")
    }
}

fun Application.configureApi() {

    install(CallId) {
        retrieveFromHeader("X-Request-ID")
        generate { UUID.randomUUID().toString() }
        verify { it.isNotBlank() }
        replyToHeader("X-Request-ID")
    }

    install(CallLogging) {
        level = Level.INFO
        callIdMdc("requestId")
        mdc("userId") { call ->
            call.principal<JWTPrincipal>()
                ?.payload
                ?.getClaim("userId")
                ?.asString()
        }
    }

    install(MicrometerMetrics) {
        registry = prometheusRegistry
        metricName = "http.server.requests"
    }

    configureJwtAuthentication()
    configureAuthRoutes()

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

        exception<Throwable> { call, cause ->
            call.application.log.error(
                "Unhandled request error: ${call.request.uri}",
                cause
            )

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
    val auditLogRepository = AuditLogRepository()

    routing {

        get("/metrics") {
            call.respondText(prometheusRegistry.scrape())
        }

        get("/health") {
            try {
                appDataSource.connection.use { connection ->
                    connection.prepareStatement("SELECT 1").use { statement ->
                        statement.executeQuery().use { result ->
                            if (result.next() && result.getInt(1) == 1) {
                                call.respond(
                                    HttpStatusCode.OK,
                                    mapOf("status" to "UP")
                                )
                            } else {
                                call.respond(
                                    HttpStatusCode.ServiceUnavailable,
                                    mapOf("status" to "DOWN")
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                call.respond(
                    HttpStatusCode.ServiceUnavailable,
                    mapOf("status" to "DOWN")
                )
            }
        }

        // Laboratory 10: Long-running request for graceful shutdown testing.
        get("/test/long-running") {

            withContext(Dispatchers.IO) {
                appDataSource.connection.use { connection ->
                    connection.prepareStatement("SELECT pg_sleep(5)").use { statement ->
                        statement.execute()
                    }
                }
            }

            call.respond(
                HttpStatusCode.OK,
                mapOf("message" to "Long-running request completed")
            )
        }

        // Existing Laboratory 4 endpoint.
        get("/") {
            call.respondText(
                "Corporate Application REST API is running."
            )
        }

        // Existing Laboratory 4 customer registration.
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

        // Existing Laboratory 4 order creation.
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

        // Existing Laboratory 4 order retrieval.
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

        // Laboratory 8: JWT-protected order endpoints.
        authenticate("auth-jwt") {

            route("/api/v1/orders") {

                // Create an order.
                post {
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
                // Retrieve an order by ID.
                get("/{id}") {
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

                // Retrieve all orders or filter by status.
                get {
                    val statusParameter =
                        call.request.queryParameters["status"]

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

                // Update order status.
                put("/{id}/status") {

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

                    // Laboratory 8: Role-Based Access Control.
                    val principal = call.principal<JWTPrincipal>()
                    val userRole = principal
                        ?.payload
                        ?.getClaim("role")
                        ?.asString()
                    if (
                        userRole == "CLERK" &&
                        requestedStatus == OrderStatus.CANCELLED
                    ) {
                        call.respond(
                            HttpStatusCode.Forbidden,
                            ErrorResponse(
                                error = "Access denied",
                                details = listOf(
                                    "CLERK users are not permitted to cancel orders"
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

                        // Laboratory 8: Record successful status change.
                        val authenticatedUserId = UUID.fromString(
                            principal?.payload?.getClaim("userId")?.asString()
                                ?: throw IllegalStateException(
                                    "Authenticated user ID is missing"
                                )
                        )

                        auditLogRepository.recordAction(
                            userId = authenticatedUserId,
                            action = when (requestedStatus) {
                                OrderStatus.CONFIRMED -> "ORDER_CONFIRMED"
                                OrderStatus.CANCELLED -> "ORDER_CANCELLED"
                                else -> "ORDER_STATUS_UPDATED"
                            },
                            orderId = id
                        )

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
    }
}