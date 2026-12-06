java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
// Keep the published Java client package names while the server uses dev.ori.
val legacyV3Records by tasks.registering(Sync::class) {
    from(project(":core").layout.projectDirectory.dir("src/dev/ori/core/v3")) {
        include("*.java")
        filter { line -> line.replace("package dev.ori.core.v3;", "package dev.blot.core.v3;") }
    }
    into(layout.buildDirectory.dir("generated/legacyV3"))
}
sourceSets.main { java.srcDir(legacyV3Records) }
sourceSets.test { resources.srcDir(rootProject.file("../fixtures/v3")) }
dependencies {
    api(libs.jackson)
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.20.0")
}
