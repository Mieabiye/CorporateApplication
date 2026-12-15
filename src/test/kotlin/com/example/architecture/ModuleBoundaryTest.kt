package com.example.architecture

import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import kotlin.test.Test

class ModuleBoundaryTest {

    @Test
    fun customersInfrastructureMustNotDependOnOrdersDomain() {

        val importedClasses = ClassFileImporter()
            .importPackages("com.example")

        val rule = noClasses()
            .that()
            .resideInAPackage("com.example.customers.infrastructure..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("com.example.orders.domain..")

        rule.check(importedClasses)
    }
}