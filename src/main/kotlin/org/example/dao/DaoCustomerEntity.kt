package org.example.dao

import org.example.database.DaoCustomers
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.dao.java.UUIDEntity
import org.jetbrains.exposed.v1.dao.java.UUIDEntityClass
import java.util.UUID

class DaoCustomerEntity(id: EntityID<UUID>) : UUIDEntity(id) {

    companion object : UUIDEntityClass<DaoCustomerEntity>(DaoCustomers)

    var name by DaoCustomers.name
    var email by DaoCustomers.email
}