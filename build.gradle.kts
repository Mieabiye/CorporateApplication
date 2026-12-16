plugins {
    kotlin("jvm") version "2.4.0"
}

group = "org.example"
version = "1.0-SNAPSHOT"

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

    // Ktor REST API
    implementation("io.ktor:ktor-server-core:3.6.2")
    implementation("io.ktor:ktor-server-netty:3.6.2")
    implementation("io.ktor:ktor-server-content-negotiation:3.6.2")
    implementation("io.ktor:ktor-serialization-jackson:3.6.2")
    implementation("io.ktor:ktor-server-status-pages:3.6.2")

    // Jackson support
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.20.1")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.20.1")

    // PostgreSQL JDBC driver
    implementation("org.postgresql:postgresql:42.7.4")

    // HikariCP connection pooling
    implementation("com.zaxxer:HikariCP:6.2.1")

    // Testing with Kotlin and JUnit 5
    testImplementation(kotlin("test-junit5"))
    testImplementation("com.tngtech.archunit:archunit-junit5:1.4.1")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.12.2")
}

kotlin {
    jvmToolchain(17)
}

// Laboratory 4 REST API task
tasks.register<JavaExec>("runApi") {
    group = "application"
    description = "Runs the REST API"

    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.exmple.api.ApplicationKt")

    environment(
        "DB_PASSWORD",
        System.getenv("DB_PASSWORD")
            ?: error("DB_PASSWORD environment variable is not set")
    )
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

    environment(
        "DB_PASSWORD",
        System.getenv("DB_PASSWORD")
            ?: error("DB_PASSWORD environment variable is not set")
    )
}

// JUnit 5 test configuration
tasks.test {
    useJUnitPlatform()
}