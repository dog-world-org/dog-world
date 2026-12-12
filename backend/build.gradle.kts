import org.springframework.boot.gradle.plugin.SpringBootPlugin

plugins {
    java
    alias(libs.plugins.spring.boot)
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    implementation(platform(SpringBootPlugin.BOM_COORDINATES))
    implementation(platform(libs.spring.modulith.bom))

    implementation(project(":db"))
    implementation(libs.spring.boot.webmvc)
    implementation(libs.spring.boot.security)
    implementation(libs.spring.boot.resource.server)
    implementation(libs.spring.boot.data.jpa)
    implementation(libs.spring.boot.validation)
    implementation(libs.spring.boot.actuator)
    implementation(libs.spring.boot.flyway)
    implementation(libs.spring.modulith.core)
    implementation(libs.flyway.core)
    implementation(libs.flyway.postgresql)
    runtimeOnly(libs.postgresql)
    runtimeOnly(libs.bouncycastle)

    testImplementation(libs.spring.boot.test)
    testImplementation(libs.spring.boot.webmvc.test)
    testImplementation(libs.spring.boot.security.test)
    testImplementation(libs.spring.boot.testcontainers)
    testImplementation(libs.testcontainers.junit)
    testImplementation(libs.testcontainers.postgresql)
    testImplementation(libs.spring.modulith.test)
    testRuntimeOnly(libs.junit.launcher)
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-parameters")
}

tasks.test {
    useJUnitPlatform()
}

tasks.bootRun {
    systemProperty("spring.profiles.active", "dev")
}

// One runnable jar with the React build inside it.
tasks.bootJar {
    archiveBaseName = "dogworld"
    dependsOn(":frontend:frontendBuild")
    from(project(":frontend").layout.projectDirectory.dir("dist")) {
        into("BOOT-INF/classes/static")
    }
}

// Only the bootJar is needed.
tasks.jar {
    enabled = false
}
