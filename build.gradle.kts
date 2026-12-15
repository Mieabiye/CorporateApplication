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

    // Ktor REST API
    implementation("io.ktor:ktor-server-core:3.6.2")
    implementation("io.ktor:ktor-server-netty:3.6.2")
    implementation("io.ktor:ktor-server-content-negotiation:3.6.2")
    implementation("io.ktor:ktor-serialization-jackson:3.6.2")

    // Jackson support
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.20.1")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.20.1")

    // PostgreSQL JDBC driver
    implementation("org.postgresql:postgresql:42.7.4")

    // HikariCP connection pooling
    implementation("com.zaxxer:HikariCP:6.2.1")

    // Testing
    testImplementation(kotlin("test"))
    testImplementation("com.tngtech.archunit:archunit-junit5:1.4.1")
}

kotlin {
    jvmToolchain(17)
}

// Laboratory 4 REST API task
tasks.register<JavaExec>("runApi") {
    group = "application"
    description = "Runs the Laboratory 4 REST API"

    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.exmple.api.ApplicationKt")
}

tasks.test {
    useJUnitPlatform()
}