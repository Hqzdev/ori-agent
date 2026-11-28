java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
sourceSets.main { java.srcDir("../core/src/dev/blot/core/v3") }
sourceSets.test { resources.srcDir(rootProject.file("../fixtures/v3")) }
dependencies {
    api(libs.jackson)
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.20.0")
}
