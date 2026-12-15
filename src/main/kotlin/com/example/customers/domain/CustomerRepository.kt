package com.example.customers.domain

import java.util.UUID

interface CustomerRepository {

    fun save(customer: Customer): Customer

    fun findById(id: UUID): Customer?

    fun findByEmail(email: String): Customer?
}