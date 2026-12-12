import com.github.gradle.node.npm.task.NpmTask

plugins {
    base
    alias(libs.plugins.node)
}

node {
    // Use the Node.js installed on this computer.
    download = false
    // `npm ci` installs exactly what package-lock.json lists.
    npmInstallCommand = if (file("package-lock.json").exists()) "ci" else "install"
}

fun npmScript(name: String, script: String) = tasks.register<NpmTask>(name) {
    dependsOn(tasks.npmInstall)
    args = listOf("run", script)
}

val sources = fileTree(projectDir) {
    exclude("node_modules", "dist", "build", "test-results", "playwright-report")
}

val frontendBuild = npmScript("frontendBuild", "build")
frontendBuild {
    inputs.files(sources)
    outputs.dir("dist")
}

val frontendTest = npmScript("frontendTest", "test")
val lint = npmScript("lint", "lint")
npmScript("format", "format")
npmScript("dev", "dev")

tasks.register<NpmTask>("outdated") {
    args = listOf("outdated")
    // npm returns an error code when something is outdated; that is not a build failure.
    ignoreExitValue = true
}

tasks.assemble {
    dependsOn(frontendBuild)
}

tasks.check {
    dependsOn(frontendTest, lint)
}
