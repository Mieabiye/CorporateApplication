package com.example.orders.infrastructure

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.exmple.api.configureApi
import org.example.database.Customers
import org.example.database.Products
import org.example.security.JwtConfig
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.server.testing.*
import java.math.BigDecimal
import java.util.Date
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OrderApiTest : DatabaseTest() {

    private fun createCustomer(): UUID {
        val id = UUID.randomUUID()

        transaction {
            Customers.insert {
                it[Customers.id] = id
                it[Customers.name] = "API Test Customer"
                it[Customers.email] = "api-$id@example.com"
            }
        }

        return id
    }

    private fun createProduct(): UUID {
        val id = UUID.randomUUID()

        transaction {
            Products.insert {
                it[Products.id] = id
                it[Products.name] = "API Test Product"
                it[Products.price] = BigDecimal("25.00")
            }
        }

        return id
    }

    private fun generateAdminToken(): String {
        val userId = UUID.randomUUID()

        return JWT.create()
            .withIssuer(JwtConfig.ISSUER)
            .withAudience(JwtConfig.AUDIENCE)
            .withClaim("userId", userId.toString())
            .withClaim("username", "api-test-admin")
            .withClaim("role", "ADMIN")
            .withIssuedAt(Date())
            .withExpiresAt(
                Date(System.currentTimeMillis() + JwtConfig.EXPIRATION_TIME)
            )
            .sign(Algorithm.HMAC256(JwtConfig.secret()))
    }

    @Test
    fun createOrderWithValidJwtReturns201() {
        val customerId = createCustomer()
        val productId = createProduct()
        val token = generateAdminToken()

        testApplication {
            application {
                configureApi()
            }

            val response = client.post("/api/v1/orders") {
                header(
                    HttpHeaders.Authorization,
                    "Bearer $token"
                )
                contentType(ContentType.Application.Json)

                setBody(
                    """
                    {
                        "customerId": "$customerId",
                        "items": [
                            {
                                "productId": "$productId",
                                "quantity": 2,
                                "unitPrice": 25.00
                            }
                        ]
                    }
                    """.trimIndent()
                )
            }

            assertEquals(
                HttpStatusCode.Created,
                response.status
            )

            val responseBody = response.bodyAsText()

            assertTrue(responseBody.contains("PENDING"))
            assertTrue(responseBody.contains(customerId.toString()))
        }
    }

    @Test
    fun createOrderWithEmptyItemsReturns400() {
        val customerId = UUID.randomUUID()
        val token = generateAdminToken()

        testApplication {
            application {
                configureApi()
            }

            val response = client.post("/api/v1/orders") {
                header(
                    HttpHeaders.Authorization,
                    "Bearer $token"
                )
                contentType(ContentType.Application.Json)

                setBody(
                    """
                    {
                        "customerId": "$customerId",
                        "items": []
                    }
                    """.trimIndent()
                )
            }

            assertEquals(
                HttpStatusCode.BadRequest,
                response.status
            )
            val responseBody = response.bodyAsText()

            assertTrue(
                responseBody.contains(
                    "An order must contain at least one item"
                )
            )
        }
    }
}