package com.example.orders.domain

class OptimisticLockException (
    message: String
) : RuntimeException (message)