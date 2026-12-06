// Настраивает общие правила для всех Java-модулей: toolchain, репозитории, проверку зависимостей, форматирование и тесты.

plugins {
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.spotless) apply false
}
subprojects {
    apply(plugin = "java-library")
    apply(plugin = "com.diffplug.spotless")
    repositories { mavenCentral() }
    configure<JavaPluginExtension> { toolchain.languageVersion.set(JavaLanguageVersion.of(25)) }
    configure<SourceSetContainer> {
        named("main") {
            java.setSrcDirs(listOf("src"))
            java.exclude("main/resources/**", "test/resources/**")
            resources.exclude("README.md")
        }
        named("test") { java.setSrcDirs(listOf("test")) }
    }
    dependencies {
        "testImplementation"(platform(rootProject.libs.junit.bom))
        "testImplementation"("org.junit.jupiter:junit-jupiter")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }
    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        if (project.name in listOf("infrastructure", "api", "cloud")) {
            jvmArgs("--enable-native-access=ALL-UNNAMED")
        }
        systemProperty("ori.httpFixtures", rootProject.file("../.build/http-fixtures").absolutePath)
        systemProperty("ori.fixtures", rootProject.file("../fixtures/contracts").absolutePath)
    }
    configure<com.diffplug.gradle.spotless.SpotlessExtension> {
        java {
            target("src/**/*.java", "test/**/*.java")
            targetExclude("src/main/resources/**", "src/test/resources/**")
            googleJavaFormat("1.28.0")
        }
    }
    dependencyLocking { lockAllConfigurations() }
}
