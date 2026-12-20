buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath("org.flywaydb:flyway-database-postgresql:13.15.0")
    }
}

plugins {
    kotlin("jvm") version "2.4.0"
    id("org.flywaydb.flyway") version "13.15.0"
    id("com.gradleup.shadow") version "9.6.1"
    application
}

group = "org.example"
version = "1.0-SNAPSHOT"

tasks.named<JavaExec>("run") {
    mainClass.set("com.exmple.api.ApplicationKt")
}

repositories {
    mavenCentral()
}

dependencies {
    // Exposed ORM dependencies
    implementation("org.jetbrains.exposed:exposed-core:1.0.0")
    implementation("org.jetbrains.exposed:exposed-dao:1.0.0")
    implementation("org.jetbrains.exposed:exposed-jdbc:1.0.0")
    implementation("org.jetbrains.exposed:exposed-java-time:1.0.0")

    // Kotlin Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")

    // Logging
    runtimeOnly("ch.qos.logback:logback-classic:1.5.18")
    runtimeOnly("net.logstash.logback:logstash-logback-encoder:8.1")

    // Ktor REST API
    implementation("io.ktor:ktor-server-core:3.6.2")
    implementation("io.ktor:ktor-server-netty:3.6.2")
    implementation("io.ktor:ktor-server-content-negotiation:3.6.2")
    implementation("io.ktor:ktor-serialization-jackson:3.6.2")
    implementation("io.ktor:ktor-server-status-pages:3.6.2")
    implementation("io.ktor:ktor-server-call-id:3.6.2")
    implementation("io.ktor:ktor-server-call-logging:3.6.2")
    implementation("io.ktor:ktor-server-metrics-micrometer:3.6.2")

    // Laboratory 8: Authentication and JWT
    implementation("io.ktor:ktor-server-auth:3.6.2")
    implementation("io.ktor:ktor-server-auth-jwt:3.6.2")

    // BCrypt password hashing
    implementation("org.mindrot:jbcrypt:0.4")

    // Jackson support
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.20.1")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.20.1")

    // PostgreSQL JDBC driver
    implementation("org.postgresql:postgresql:42.7.4")

    // Flyway
    implementation("org.flywaydb:flyway-core:13.15.0")
    implementation("org.flywaydb:flyway-database-postgresql:13.15.0")

    // HikariCP
    implementation("com.zaxxer:HikariCP:6.2.1")

    // Laboratory 10: Health Checks and Prometheus Metrics
    implementation("io.micrometer:micrometer-core:1.15.5")
    implementation("io.micrometer:micrometer-registry-prometheus:1.15.5")

    // Existing testing dependencies
    testImplementation(kotlin("test-junit5"))
    testImplementation("com.tngtech.archunit:archunit-junit5:1.4.1")

    // Laboratory 9: Ktor API testing
    testImplementation("io.ktor:ktor-server-test-host:3.6.2")

    // Laboratory 9: Testcontainers
    testImplementation("org.testcontainers:junit-jupiter:1.21.4")
    testImplementation("org.testcontainers:postgresql:1.21.4")

    // JUnit 5
    testImplementation("org.junit.jupiter:junit-jupiter:5.12.2")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.12.2")
}

// Laboratory 7 Flyway configuration
flyway {
    url = "jdbc:postgresql://localhost:5432/corporate_flywave_lab7"
    user = "gigaide"
    password = System.getenv("DB_PASSWORD") ?: ""
    locations = arrayOf("filesystem:src/main/resources/db/migration")
}

kotlin {
    jvmToolchain(17)
}

// Configure executable Shadow JAR
tasks.named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar") {
    duplicatesStrategy = DuplicatesStrategy.INCLUDE

    mergeServiceFiles()

    manifest {
        attributes["Main-Class"] = "com.exmple.api.ApplicationKt"
    }
}

// Laboratory 4 REST API task
tasks.register<JavaExec>("runApi") {
    group = "application"
    description = "Runs the REST API"

    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.exmple.api.ApplicationKt")

    System.getenv("DB_PASSWORD")?.let {
        environment("DB_PASSWORD", it)
    }
}

// Laboratory 5 HikariCP load test
tasks.register<JavaExec>("runHikariLoadTest") {
    group = "application"
    description = "Runs the HikariCP connection pool load test"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("org.example.HikariLoadTest")

    environment(
        "DB_URL",
        System.getenv("DB_URL")
            ?: "jdbc:postgresql://localhost:5432/corporate_dev"
    )

    environment("DB_USER", System.getenv("DB_USER") ?: "gigaide")

    System.getenv("DB_PASSWORD")?.let {
        environment("DB_PASSWORD", it)
    }

    System.getenv("JWT_SECRET")?.let {
        environment("JWT_SECRET", it)
    }
}

// JUnit 5
tasks.test {
    useJUnitPlatform()
}