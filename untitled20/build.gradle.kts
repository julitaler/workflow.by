plugins {
    id("java")
    application
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // Встроенная БД статусов
    implementation("com.h2database:h2:2.2.224")

    // JSON для дашборда и формирования пакета
    implementation("com.google.code.gson:gson:2.11.0")

    // Реальный IMAP-приём (используется вне demo-режима)
    implementation("jakarta.mail:jakarta.mail-api:2.1.3")
    runtimeOnly("org.eclipse.angus:angus-mail:2.0.3")

    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

application {
    mainClass = "org.example.gateway.GatewayApp"
}

tasks.test {
    useJUnitPlatform()
}
