plugins {
    kotlin("jvm") version "2.4.0"
    kotlin("plugin.spring") version "2.4.0"
    id("org.springframework.boot") version "4.1.1"
    id("io.spring.dependency-management") version "1.1.7"
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0"
    id("info.solidsoft.pitest") version "1.19.0"
    jacoco
}

group = "com.pingsaju"
version = "0.0.1"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    runtimeOnly("org.xerial:sqlite-jdbc:3.55.0.0")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict")
    }
}

val coverageTargets = listOf("common", "saju", "reading", "share", "ratelimit", "notify").map { "com/pingsaju/server/$it/**" }

tasks.test {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    reports {
        xml.required = true
    }
    classDirectories.setFrom(files(classDirectories.files.map { fileTree(it) { include(coverageTargets) } }))
}

tasks.jacocoTestCoverageVerification {
    classDirectories.setFrom(tasks.jacocoTestReport.get().classDirectories)
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = "0.95".toBigDecimal()
            }
            limit {
                counter = "BRANCH"
                minimum = "0.90".toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.jacocoTestCoverageVerification)
}

pitest {
    junit5PluginVersion = "1.2.3"
    pitestVersion = "1.31.1"
    targetClasses =
        setOf(
            "com.pingsaju.server.common.*",
            "com.pingsaju.server.saju.*",
            "com.pingsaju.server.reading.*",
            "com.pingsaju.server.share.*",
            "com.pingsaju.server.ratelimit.*",
            "com.pingsaju.server.notify.*",
        )
    excludedClasses =
        setOf(
            "com.pingsaju.server.common.CorsConfig*",
            "com.pingsaju.server.common.TimeConfig*",
            "com.pingsaju.server.notify.DiscordConfig*",
        )
    excludedTestClasses = setOf("com.pingsaju.server.ratelimit.ForwardedAddressTest")
    avoidCallsTo = setOf("kotlin.jvm.internal")
    threads = 3
    mutationThreshold = 80
    outputFormats = setOf("HTML", "XML")
    timestampedReports = false
}
