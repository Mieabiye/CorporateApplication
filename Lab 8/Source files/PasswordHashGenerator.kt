package org.example

import org.mindrot.jbcrypt.BCrypt

fun main() {
    val adminPassword = "AdminLab8!2026"
    val clerkPassword = "ClerkLab8!2026"

    val adminHash = BCrypt.hashpw(
        adminPassword,
        BCrypt.gensalt(12)
    )

    val clerkHash = BCrypt.hashpw(
        clerkPassword,
        BCrypt.gensalt(12)
    )

    println("ADMIN password hash:")
    println(adminHash)

    println()

    println("CLERK password hash:")
    println(clerkHash)

    println()

    println("ADMIN verification: ${BCrypt.checkpw(adminPassword, adminHash)}")
    println("CLERK verification: ${BCrypt.checkpw(clerkPassword, clerkHash)}")
}