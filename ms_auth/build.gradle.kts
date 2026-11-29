plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.kotlin.jpa)
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dep.mgmt)
}

group = "com.rateio"
version = "1.0.0-SNAPSHOT"
description = "ms_auth"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.spring.boot.starter.web)
//    implementation(libs.spring.boot.starter.data.jpa)
//    implementation(libs.spring.boot.starter.security)
    implementation(libs.spring.boot.starter.validation)
//    implementation(libs.spring.boot.starter.actuator)

    implementation(libs.kotlin.reflect)
    implementation(libs.jackson.module.kotlin)

//    runtimeOnly(libs.micrometer.registry.otlp)
//    runtimeOnly(libs.micrometer.registry.prometheus)

    runtimeOnly(libs.postgresql)
    implementation(libs.flyway.core)
    implementation(libs.flyway.postgres)

//    implementation(libs.jjwt.api)
//    runtimeOnly(libs.jjwt.impl)
//    runtimeOnly(libs.jjwt.jackson)

    implementation("org.springframework.security:spring-security-crypto")

    // Testes
    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.mockk)
    testImplementation(libs.springmockk)
    testRuntimeOnly(libs.junit.platform.launcher)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict", "-Xemit-jvm-type-annotations")
    }
}

allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}

tasks.withType<Test> {
    useJUnitPlatform()
}