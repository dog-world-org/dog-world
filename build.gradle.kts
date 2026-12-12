import com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask

plugins {
    base
    alias(libs.plugins.versions)
}

allprojects {
    group = "org.dogworld"
    version = "0.1.0-SNAPSHOT"
}

// `gradle dependencyUpdates` should only suggest stable releases.
val unstableVersion = Regex("(?i)(alpha|beta|rc|cr|m\\d+|milestone|snapshot|preview|eap|dev)([.\\-]?\\d+)*$")

tasks.withType<DependencyUpdatesTask>().configureEach {
    rejectVersionIf { unstableVersion.containsMatchIn(candidate.version) }
}
