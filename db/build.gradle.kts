// Database migrations. The jar puts them on the backend's classpath;
// the Flyway tasks run them by hand.
buildscript {
    dependencies {
        classpath(libs.postgresql)
        classpath(libs.flyway.postgresql)
    }
}

plugins {
    `java-library`
    alias(libs.plugins.flyway)
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

// The defaults are for a local development database only.
fun env(name: String, devDefault: String) = System.getenv(name) ?: devDefault

flyway {
    url = env("DOGWORLD_DB_URL", "jdbc:postgresql://localhost:5432/dogworld")
    user = env("DOGWORLD_DB_USER", "dogworld")
    password = env("DOGWORLD_DB_PASSWORD", "dogworld")
    locations = arrayOf("filesystem:${file("src/main/resources/db/migration")}")
    // flywayClean deletes everything. Allow it only with -Pdogworld.allowClean=true
    cleanDisabled = providers.gradleProperty("dogworld.allowClean").orNull != "true"
}
