package com.example.customers.application

import com.example.customers.domain.Customer
import com.example.customers.domain.CustomerRepository
import java.util.UUID

class CustomerService(
    private val customerRepository: CustomerRepository
) {

    fun registerCustomer(name: String, email: String): Customer {
        require(customerRepository.findByEmail(email) == null) {
            "A customer with this email already exists"
        }

        val customer = Customer(
            name = name,
            email = email
        )

        return customerRepository.save(customer)
    }

    fun findCustomer(id: UUID): Customer? {
        return customerRepository.findById(id)
    }
}